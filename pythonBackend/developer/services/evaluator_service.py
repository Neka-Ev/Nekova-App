import json
import os
import re
from typing import Any, Dict, List


def _extract_json_object(raw: str) -> Dict[str, Any]:
    if not raw:
        return {}
    content = raw.strip()
    if content.startswith("```"):
        content = content.strip("`")
        if content.lower().startswith("json"):
            content = content[4:].strip()
    try:
        parsed = json.loads(content)
        return parsed if isinstance(parsed, dict) else {}
    except Exception:
        pass
    start = content.find("{")
    end = content.rfind("}")
    if start >= 0 and end > start:
        try:
            parsed = json.loads(content[start : end + 1])
            return parsed if isinstance(parsed, dict) else {}
        except Exception:
            return {}
    return {}


def _safe_int(value: Any, default: int) -> int:
    try:
        return int(value)
    except Exception:
        return default


def _normalize_answer_parts(value: Any) -> List[str]:
    if isinstance(value, list):
        return [str(item or "").strip() for item in value]
    if isinstance(value, dict):
        if "answers" in value:
            return _normalize_answer_parts(value.get("answers"))
        if "input" in value:
            return _normalize_answer_parts(value.get("input"))
        if "answer" in value:
            return _normalize_answer_parts(value.get("answer"))
        return []

    text = str(value or "").strip()
    if not text:
        return []

    trimmed = text
    if (trimmed.startswith("[") and trimmed.endswith("]")) or (trimmed.startswith("(") and trimmed.endswith(")")):
        trimmed = trimmed[1:-1].strip()

    for delimiter in ["||", "|", ";", ","]:
        if delimiter in trimmed:
            items = [item.strip(" '\"`") for item in trimmed.split(delimiter)]
            items = [item for item in items if item]
            if len(items) > 1:
                return items

    return [text]


def _normalize_code_text(text: str) -> str:
    compact = re.sub(r"\s+", "", str(text or ""))
    return compact.lower()


def evaluate_subjective(answer: str, rubric: Dict[str, Any] | None) -> Dict[str, Any]:
    if os.getenv("DEVELOPER_AGENT_ENABLE_LLM", "1") != "1":
        return _rule_based_evaluate(answer, rubric)

    try:
        return _llm_evaluate(answer, rubric)
    except Exception:
        return _rule_based_evaluate(answer, rubric)


def evaluate_code_fill(
    question: str,
    code_template: str,
    answer: Any,
    expected: Any,
    rubric: Dict[str, Any] | None,
) -> Dict[str, Any]:
    if os.getenv("DEVELOPER_AGENT_ENABLE_LLM", "1") != "1":
        return _code_fill_fallback(answer, expected)

    try:
        return _llm_code_fill_evaluate(question, code_template, answer, expected, rubric)
    except Exception:
        return _code_fill_fallback(answer, expected)


def _rule_based_evaluate(answer: str, rubric: Dict[str, Any] | None) -> Dict[str, Any]:
    rubric = rubric or {}
    min_length = _safe_int(rubric.get("minLength"), 16)

    text = (answer or "").strip()
    length_score = min(1.0, len(text) / max(1, min_length))
    score = round(length_score, 2)
    passed = score >= 0.40

    feedback = "Answer covers core points." if passed else "Answer is too brief, add core ideas."

    return {
        "passed": passed,
        "score": score,
        "feedback": feedback,
        "suggestions": [] if passed else ["Explain key steps in simple order"],
        "references": [],
        "answerLength": len(text),
        "minLength": min_length,
        "gradingSource": "python_rule_based",
    }


def _code_fill_fallback(answer: Any, expected: Any) -> Dict[str, Any]:
    actual_parts = _normalize_answer_parts(answer)
    expected_parts = _normalize_answer_parts(expected)

    if not actual_parts and not expected_parts:
        passed = True
    elif len(actual_parts) != len(expected_parts):
        passed = False
    else:
        passed = all(_normalize_code_text(a) == _normalize_code_text(b) for a, b in zip(actual_parts, expected_parts))

    score = 1.0 if passed else 0.0
    return {
        "passed": passed,
        "score": score,
        "feedback": "Code fill accepted." if passed else "Code fill does not satisfy expected intent.",
        "suggestions": [] if passed else ["Adjust completion to match placeholder semantics"],
        "references": [],
        "gradingSource": "python_codefill_fallback",
        "normalizedAnswer": actual_parts,
        "normalizedExpected": expected_parts,
    }


def _llm_evaluate(answer: str, rubric: Dict[str, Any] | None) -> Dict[str, Any]:
    from core.llm import get_llm
    from langchain_core.messages import HumanMessage, SystemMessage

    rubric = rubric or {}
    min_length = _safe_int(rubric.get("minLength"), 16)

    system_prompt = (
        "你是开发者训练主观题评估器。"
        "仅返回 JSON 对象，键必须为：passed(boolean), score(0..1), feedback(string), suggestions(list[string])。"
    )
    human_prompt = (
        f"rubric.minLength={min_length}\n"
        f"answer={answer}\n\n"
        "请从核心要点覆盖度、正确性和清晰度进行评估。"
    )

    llm = get_llm()
    response = llm.invoke([SystemMessage(content=system_prompt), HumanMessage(content=human_prompt)])
    payload = _extract_json_object(str(response.content))

    score = float(payload.get("score", 0.0) or 0.0)
    score = max(0.0, min(1.0, round(score, 2)))
    passed = bool(payload.get("passed", score >= 0.40))
    feedback = str(payload.get("feedback", "Subjective evaluation finished.")).strip()
    raw_suggestions = payload.get("suggestions") if isinstance(payload.get("suggestions"), list) else []
    suggestions = [str(item) for item in raw_suggestions][:5]

    if not feedback:
        raise ValueError("LLM subjective result missing feedback")

    return {
        "passed": passed,
        "score": score,
        "feedback": feedback,
        "suggestions": suggestions,
        "references": [],
        "answerLength": len((answer or "").strip()),
        "minLength": min_length,
        "gradingSource": "python_llm",
    }


def _llm_code_fill_evaluate(
    question: str,
    code_template: str,
    answer: Any,
    expected: Any,
    rubric: Dict[str, Any] | None,
) -> Dict[str, Any]:
    from core.llm import get_llm
    from langchain_core.messages import HumanMessage, SystemMessage

    actual_parts = _normalize_answer_parts(answer)
    expected_parts = _normalize_answer_parts(expected)
    rubric = rubric or {}

    system_prompt = (
        "你是代码填空题评估器。"
        "请根据占位符上下文与语法可接受性判断答案语义是否正确，而不只做字面完全匹配。"
        "仅返回 JSON 对象，键必须为：passed(boolean), score(0..1), feedback(string), suggestions(list[string])。"
    )
    human_prompt = (
        f"question={question}\n"
        f"codeTemplate={code_template}\n"
        f"candidateAnswer={actual_parts}\n"
        f"referenceAnswer={expected_parts}\n"
        f"rubric={rubric}\n\n"
        "请判断候选答案在每个空位上是否可接受。"
    )

    llm = get_llm()
    response = llm.invoke([SystemMessage(content=system_prompt), HumanMessage(content=human_prompt)])
    payload = _extract_json_object(str(response.content))

    score = float(payload.get("score", 0.0) or 0.0)
    score = max(0.0, min(1.0, round(score, 2)))
    passed = bool(payload.get("passed", score >= 0.6))
    feedback = str(payload.get("feedback", "Code fill evaluation finished.")).strip()
    raw_suggestions = payload.get("suggestions") if isinstance(payload.get("suggestions"), list) else []
    suggestions = [str(item) for item in raw_suggestions][:5]

    if not feedback:
        raise ValueError("LLM code_fill result missing feedback")

    return {
        "passed": passed,
        "score": score,
        "feedback": feedback,
        "suggestions": suggestions,
        "references": [],
        "gradingSource": "python_codefill_llm",
        "normalizedAnswer": actual_parts,
        "normalizedExpected": expected_parts,
    }
