import json
import os
import re
from pathlib import Path
from typing import Any, Dict, List, Tuple


QUESTION_DISTRIBUTION_DEFAULT: List[Tuple[str, int]] = [
    ("choice", 5),
    ("ordering", 5),
    ("code_fill", 5),
    ("subjective", 5),
]
QUESTION_TYPE_MINIMUMS: Dict[str, int] = {
    "choice": 5,
    "ordering": 5,
    "code_fill": 2,
    "subjective": 2,
}
TARGET_QUESTION_COUNT = 20
PLAN_POINT_COUNT = 6
RETRIEVE_PER_POINT = 3
MAX_EVIDENCE_REFS = 16
MIN_TOTAL_QUESTION_COUNT = sum(QUESTION_TYPE_MINIMUMS.values())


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


def _extract_json_array(raw: str) -> List[Any]:
    if not raw:
        return []

    content = raw.strip()
    if content.startswith("```"):
        content = content.strip("`")
        if content.lower().startswith("json"):
            content = content[4:].strip()

    try:
        parsed = json.loads(content)
        return parsed if isinstance(parsed, list) else []
    except Exception:
        pass

    start = content.find("[")
    end = content.rfind("]")
    if start >= 0 and end > start:
        try:
            parsed = json.loads(content[start : end + 1])
            return parsed if isinstance(parsed, list) else []
        except Exception:
            return []
    return []


def _choice_question() -> Dict[str, Any]:
    return {
        "id": 1,
        "type": "choice",
        "title": "What should be validated first in a debugging workflow?",
        "description": "This is a deterministic fallback/stub question for integration testing.",
        "options": ["Input assumptions", "Code style", "Package logo color"],
        "correct": "Input assumptions",
        "references": [],
    }


def _ordering_question() -> Dict[str, Any]:
    return {
        "id": 3,
        "type": "ordering",
        "title": "Arrange the troubleshooting flow",
        "description": "Order the steps from first to last.",
        "items": ["Validate assumptions", "Reproduce issue", "Inspect logs", "Verify fix"],
        "correctOrder": ["Validate assumptions", "Reproduce issue", "Inspect logs", "Verify fix"],
        "references": [],
    }


def _code_fill_question() -> Dict[str, Any]:
    return {
        "id": 2,
        "type": "code_fill",
        "title": "Fill in the missing code for status check",
        "description": "Use HTTP status checks before processing payload.",
        "code": "if response.status_code == ___:\n    data = response.json()",
        "language": "python",
        "answer": "200",
        "references": [],
    }


def _subjective_question() -> Dict[str, Any]:
    return {
        "id": 4,
        "type": "subjective",
        "title": "Explain your diagnosis strategy",
        "description": "Describe how you identify root cause and validate the fix.",
        "rubricHint": "Include reproducibility, evidence, and validation.",
        "rubric": {
            "minLength": 60,
            "requiredKeywords": ["reproduce", "evidence", "validate"],
        },
        "references": [],
    }


def _new_default_question(qtype: str, index: int) -> Dict[str, Any]:
    if qtype == "choice":
        question = _choice_question()
    elif qtype == "ordering":
        question = _ordering_question()
    elif qtype == "code_fill":
        question = _code_fill_question()
    else:
        question = _subjective_question()
    question["id"] = index
    return question


def _resolve_distribution(constraints: Dict[str, Any] | None) -> List[Tuple[str, int]]:
    constraints = constraints or {}
    raw = constraints.get("questionTypeCounts")
    default_map = {k: v for k, v in QUESTION_DISTRIBUTION_DEFAULT}
    working = dict(default_map)

    if isinstance(raw, dict):
        for key in working.keys():
            if key in raw:
                try:
                    working[key] = int(raw.get(key) or 0)
                except Exception:
                    working[key] = default_map[key]

    for key, minimum in QUESTION_TYPE_MINIMUMS.items():
        if working.get(key, 0) < minimum:
            working[key] = minimum

    total = sum(working.values())
    if total < MIN_TOTAL_QUESTION_COUNT or total > TARGET_QUESTION_COUNT:
        return QUESTION_DISTRIBUTION_DEFAULT

    return [("choice", working["choice"]), ("ordering", working["ordering"]), ("code_fill", working["code_fill"]), ("subjective", working["subjective"])]


def _distribution_prompt_text(distribution: List[Tuple[str, int]]) -> str:
    return ", ".join([f"{qtype}={count}" for qtype, count in distribution])


def _distribution_total(distribution: List[Tuple[str, int]]) -> int:
    return sum(max(0, int(count or 0)) for _, count in distribution)


def _enforce_question_distribution(questions: List[Dict[str, Any]], distribution: List[Tuple[str, int]]) -> List[Dict[str, Any]]:
    pools: Dict[str, List[Dict[str, Any]]] = {"choice": [], "ordering": [], "code_fill": [], "subjective": []}
    for item in questions:
        qtype = str(item.get("type", "")).strip().lower()
        if qtype in pools:
            pools[qtype].append(item)

    result: List[Dict[str, Any]] = []
    next_id = 1
    for qtype, required_count in distribution:
        selected = pools.get(qtype, [])[:required_count]
        while len(selected) < required_count:
            selected.append(_new_default_question(qtype, next_id))
            next_id += 1

        for question in selected:
            question = _ensure_required_answer_fields(question, qtype)
            question["id"] = len(result) + 1
            question["type"] = qtype
            result.append(question)

    return result


def _fallback_payload(
    skill_id: str,
    style_prompt: str,
    reference_copy: Dict[str, Any] | None,
    distribution: List[Tuple[str, int]],
) -> Dict[str, Any]:
    style = (style_prompt or "").strip()
    title = f"{skill_id.upper()} Training Copy"
    description = "Developer agent fallback payload (local deterministic)."
    if style:
        description += f" Style: {style}"

    base_questions: List[Dict[str, Any]] = [
        _choice_question(),
        _ordering_question(),
        _code_fill_question(),
        _subjective_question(),
    ]
    questions = _enforce_question_distribution(base_questions, distribution)

    if reference_copy and reference_copy.get("copyId"):
        description += f" Referenced copy: {reference_copy.get('copyId')}"

    return {
        "title": title,
        "description": description,
        "questions": questions,
    }


def _normalize_type(raw: Any) -> str:
    qtype = str(raw or "choice").strip().lower()
    if qtype in {"choice", "ordering", "code_fill", "subjective"}:
        return qtype
    if qtype == "order":
        return "ordering"
    return "choice"


def _normalize_references(raw: Any) -> List[Dict[str, Any]]:
    if not isinstance(raw, list):
        return []

    refs: List[Dict[str, Any]] = []
    for item in raw:
        if not isinstance(item, dict):
            continue
        refs.append(
            {
                "title": str(item.get("title", "")),
                "file": str(item.get("file", "")),
                "anchor": str(item.get("anchor", "")),
                "lineStart": int(item.get("lineStart", 0) or 0),
                "lineEnd": int(item.get("lineEnd", 0) or 0),
                "snippet": str(item.get("snippet", "")),
                "url": str(item.get("url", "")),
            }
        )
    return refs


def _tokenize(text: str) -> List[str]:
    if not text:
        return []
    return re.findall(r"[a-zA-Z_]{2,}|[\u4e00-\u9fff]{1,}", text.lower())


def _match_score(query_text: str, candidate_text: str) -> float:
    q_tokens = set(_tokenize(query_text))
    c_tokens = set(_tokenize(candidate_text))
    if not q_tokens or not c_tokens:
        return 0.0
    overlap = len(q_tokens & c_tokens)
    return overlap / max(1, len(q_tokens))


def _normalize_scope(scope: str) -> str:
    normalized = (scope or "").strip().lower()
    if not normalized:
        return "knowledge_general"
    normalized = re.sub(r"[^a-z0-9_\-]", "_", normalized)
    normalized = re.sub(r"_+", "_", normalized).strip("_")
    if not normalized:
        return "knowledge_general"
    if not normalized.startswith("knowledge_"):
        normalized = f"knowledge_{normalized}"
    return normalized


def _resolve_kb_scope(skill_id: str, kb_scope: str) -> str:
    if kb_scope and str(kb_scope).strip():
        return _normalize_scope(str(kb_scope))
    return _normalize_scope(skill_id)


def _scoped_where_filter(kb_scope: str) -> Dict[str, Any]:
    # Chroma where filter in current versions expects exactly one top-level operator.
    return {"$and": [{"kb_scope": kb_scope}, {"doc_type": "knowledge"}]}


def _ability_profile_text(ability_snapshot: Dict[str, Any] | None) -> str:
    snapshot = ability_snapshot or {}
    coding = int(snapshot.get("coding", 0) or 0)
    ai = int(snapshot.get("ai", 0) or 0)
    system_design = int(snapshot.get("systemDesign", snapshot.get("system_design", 0)) or 0)
    theory = int(snapshot.get("theory", 0) or 0)
    avg = max(0, min(100, int(round((coding + ai + system_design + theory) / 4))))
    if avg < 30:
        level = "beginner"
    elif avg < 65:
        level = "intermediate"
    else:
        level = "advanced"
    return (
        f"level={level}, coding={coding}, ai={ai}, systemDesign={system_design}, theory={theory}. "
        "Adapt difficulty, wording, and distractor quality to this profile."
    )


def _default_plan_points(skill_id: str) -> List[str]:
    return [
        f"{skill_id} fundamentals",
        f"{skill_id} execution flow",
        f"{skill_id} common pitfalls",
        f"{skill_id} debugging strategy",
        f"{skill_id} best practices",
        f"{skill_id} practical coding tasks",
    ]


def _normalize_plan_points(raw: Any, skill_id: str) -> List[str]:
    points: List[str] = []
    if isinstance(raw, list):
        for item in raw:
            if isinstance(item, dict):
                text = str(item.get("point", "")).strip() or str(item.get("name", "")).strip()
            else:
                text = str(item).strip()
            if text:
                points.append(text)
    elif isinstance(raw, dict):
        for key in ("points", "topics", "items"):
            nested = raw.get(key)
            if isinstance(nested, list):
                return _normalize_plan_points(nested, skill_id)

    dedup: List[str] = []
    seen = set()
    for point in points:
        key = point.lower()
        if key in seen:
            continue
        seen.add(key)
        dedup.append(point)

    if not dedup:
        dedup = _default_plan_points(skill_id)
    return dedup[:PLAN_POINT_COUNT]


def _project_root() -> Path:
    return Path(__file__).resolve().parents[3]


def _estimate_line_range(source: str, snippet: str) -> Tuple[int, int]:
    if not source or not snippet:
        return 0, 0

    if source != "website_manual":
        return 0, 0

    manual_path = _project_root() / "pythonBackend" / "data" / "website_manual.md"
    if not manual_path.exists():
        return 0, 0

    try:
        full_text = manual_path.read_text(encoding="utf-8")
        probe = snippet[:120].strip()
        if not probe:
            return 0, 0

        pos = full_text.find(probe)
        if pos < 0:
            return 0, 0

        line_start = full_text[:pos].count("\n") + 1
        line_end = line_start + max(1, snippet.count("\n"))
        return line_start, line_end
    except Exception:
        return 0, 0


def _build_reference_item(doc: Any, idx: int) -> Tuple[Dict[str, Any], str]:
    content = (getattr(doc, "page_content", "") or "").strip()
    metadata = getattr(doc, "metadata", {}) or {}

    source = str(metadata.get("source", "")).strip()
    page = metadata.get("page")
    source_type = str(metadata.get("type", "")).strip()
    title = str(metadata.get("title", "")).strip()

    if not title:
        if source == "website_manual":
            title = "Website Manual"
        elif source:
            title = source
        else:
            title = f"Reference {idx}"

    line_start = int(metadata.get("line_start", 0) or 0)
    line_end = int(metadata.get("line_end", 0) or 0)
    if line_start <= 0 and line_end <= 0:
        est_start, est_end = _estimate_line_range(source, content[:220])
        line_start = est_start
        line_end = est_end

    anchor = str(metadata.get("anchor", "")).strip()
    if not anchor and page is not None:
        anchor = f"page-{int(page) + 1}"
    elif not anchor and line_start > 0:
        anchor = f"line-{line_start}"

    file_value = source
    if source == "website_manual":
        file_value = "pythonBackend/data/website_manual.md"

    ref = {
        "title": title,
        "file": file_value,
        "anchor": anchor,
        "lineStart": line_start,
        "lineEnd": line_end,
        "snippet": content[:320],
        "url": str(metadata.get("url", "")),
    }
    if source_type:
        ref["type"] = source_type

    return ref, content


def _llm_plan_points(
    skill_id: str,
    style_prompt: str,
    reference_copy: Dict[str, Any] | None,
    ability_snapshot: Dict[str, Any] | None,
) -> List[str]:
    from core.llm import get_llm
    from langchain_core.messages import HumanMessage, SystemMessage

    ability_summary = _ability_profile_text(ability_snapshot)
    reference_summary = json.dumps(reference_copy or {}, ensure_ascii=False)[:1500]

    system_prompt = (
        "你是一名训练规划助手。仅输出一个由简洁主题字符串组成的 JSON 数组。"
        "不要使用 markdown，不要添加解释。"
    )
    human_prompt = (
        f"skillId={skill_id}\n"
        f"stylePrompt={style_prompt}\n"
        f"abilityProfile={ability_summary}\n"
        f"referenceCopy={reference_summary}\n"
        f"请生成 {PLAN_POINT_COUNT} 个覆盖评估范围且多样化的主题点。"
    )

    llm = get_llm()
    response = llm.invoke([SystemMessage(content=system_prompt), HumanMessage(content=human_prompt)])
    parsed = _extract_json_array(str(response.content))
    return _normalize_plan_points(parsed, skill_id)


def _normalize_questions(raw: Any) -> List[Dict[str, Any]]:
    if not isinstance(raw, list):
        return []

    normalized: List[Dict[str, Any]] = []
    for index, item in enumerate(raw, start=1):
        if not isinstance(item, dict):
            continue

        qtype = _normalize_type(item.get("type"))
        question: Dict[str, Any] = {
            "id": int(item.get("id", index) or index),
            "type": qtype,
            "title": str(item.get("title", "")).strip() or f"Question {index}",
            "description": str(item.get("description", "")).strip(),
            "references": _normalize_references(item.get("references")),
        }

        if qtype == "choice":
            options = item.get("options") if isinstance(item.get("options"), list) else []
            question["options"] = [str(opt) for opt in options][:6]
            question["correct"] = str(item.get("correct", ""))
        elif qtype == "ordering":
            items = item.get("items") if isinstance(item.get("items"), list) else []
            question["items"] = [str(opt) for opt in items][:8]
            order = item.get("correctOrder") if isinstance(item.get("correctOrder"), list) else []
            question["correctOrder"] = [str(opt) for opt in order]
        elif qtype == "code_fill":
            question["code"] = str(item.get("code", ""))
            question["language"] = str(item.get("language", "python"))
            question["answer"] = str(item.get("answer", ""))
        elif qtype == "subjective":
            rubric = item.get("rubric") if isinstance(item.get("rubric"), dict) else {}
            question["rubricHint"] = str(item.get("rubricHint", ""))
            question["rubric"] = {
                "minLength": int(rubric.get("minLength", 40) or 40),
                "requiredKeywords": [str(k) for k in (rubric.get("requiredKeywords") or [])],
            }

        normalized.append(_ensure_required_answer_fields(question, qtype))

    return normalized


def _ensure_required_answer_fields(question: Dict[str, Any], qtype: str) -> Dict[str, Any]:
    patched = dict(question)

    if qtype == "choice":
        options = patched.get("options") if isinstance(patched.get("options"), list) else []
        options = [str(item) for item in options if str(item).strip()]
        if len(options) < 2:
            options = _choice_question().get("options", [])
        patched["options"] = options
        correct = str(patched.get("correct", "")).strip()
        if not correct or correct not in options:
            patched["correct"] = str(options[0])

    elif qtype == "ordering":
        items = patched.get("items") if isinstance(patched.get("items"), list) else []
        items = [str(item) for item in items if str(item).strip()]
        if len(items) < 2:
            items = _ordering_question().get("items", [])
        patched["items"] = items
        order = patched.get("correctOrder") if isinstance(patched.get("correctOrder"), list) else []
        order = [str(item) for item in order if str(item).strip()]
        if len(order) != len(items) or set(order) != set(items):
            patched["correctOrder"] = list(items)

    elif qtype == "code_fill":
        code = str(patched.get("code", "")).strip()
        if not code:
            patched["code"] = _code_fill_question().get("code", "")
        answer = str(patched.get("answer", "")).strip()
        if not answer:
            patched["answer"] = str(_code_fill_question().get("answer", "200"))
            answer = str(patched.get("answer", "")).strip()
        normalized_code, normalized_answer = _ensure_code_fill_placeholder(str(patched.get("code", "")), answer)
        patched["code"] = normalized_code
        patched["answer"] = normalized_answer
        language = str(patched.get("language", "")).strip()
        if not language:
            patched["language"] = "python"

    elif qtype == "subjective":
        rubric = patched.get("rubric") if isinstance(patched.get("rubric"), dict) else {}
        min_length = int(rubric.get("minLength", 40) or 40)
        required_keywords = rubric.get("requiredKeywords") if isinstance(rubric.get("requiredKeywords"), list) else []
        if not required_keywords:
            required_keywords = ["concept", "example"]
        patched["rubric"] = {
            "minLength": min_length,
            "requiredKeywords": [str(item) for item in required_keywords],
        }

    return patched


def _infer_code_fill_answer_candidate(code: str) -> str:
    source = str(code or "")
    patterns = [
        r"=\s*([^\n#]+)",
        r"return\s+([^\n#]+)",
        r"==\s*([^\n#]+)",
    ]
    for pattern in patterns:
        match = re.search(pattern, source)
        if match:
            candidate = str(match.group(1)).strip()
            if candidate:
                return candidate
    return ""


def _ensure_code_fill_placeholder(code: str, answer: str) -> Tuple[str, str]:
    source = str(code or "")
    expected = str(answer or "").strip()

    if "___" in source:
        return source, expected or str(_code_fill_question().get("answer", "200"))

    if expected:
        replaced, count = re.subn(re.escape(expected), "___", source, count=1)
        if count > 0:
            return replaced, expected

    inferred = _infer_code_fill_answer_candidate(source)
    if inferred:
        replaced, count = re.subn(re.escape(inferred), "___", source, count=1)
        if count > 0:
            return replaced, expected or inferred

    fallback = _code_fill_question()
    return str(fallback.get("code", "")), expected or str(fallback.get("answer", "200"))


def _query_for_point(skill_id: str, point: str) -> str:
    return (
        f"skill={skill_id}; point={point}; include definitions, behavior, examples, "
        "pitfalls, and verification details."
    )


def _reference_fingerprint(ref: Dict[str, Any]) -> str:
    return "|".join(
        [
            str(ref.get("file", "")).strip().lower(),
            str(ref.get("anchor", "")).strip().lower(),
            str(ref.get("snippet", "")).strip()[:120].lower(),
        ]
    )


def _retrieve_evidence_for_points(
    skill_id: str,
    plan_points: List[str],
    kb_scope: str,
    per_point_k: int = RETRIEVE_PER_POINT,
    max_refs: int = MAX_EVIDENCE_REFS,
) -> Tuple[str, List[Dict[str, Any]], Dict[str, List[int]]]:
    try:
        from core.rag import rag_manager
    except Exception:
        return "", [], {}

    references: List[Dict[str, Any]] = []
    coverage_map: Dict[str, List[int]] = {}
    seen = set()

    for point in plan_points:
        query = _query_for_point(skill_id, point)
        docs = rag_manager.vector_store.similarity_search(
            query,
            k=max(1, per_point_k),
            filter=_scoped_where_filter(kb_scope),
        )
        point_ref_ids: List[int] = []
        for doc in docs:
            ref_item, ref_text = _build_reference_item(doc, idx=0)
            ref_item["_text"] = ref_text
            ref_item["_point"] = point
            fingerprint = _reference_fingerprint(ref_item)
            if fingerprint in seen:
                continue
            seen.add(fingerprint)
            references.append(ref_item)
            point_ref_ids.append(len(references))
            if len(references) >= max_refs:
                break

        if point_ref_ids:
            coverage_map[point] = point_ref_ids
        if len(references) >= max_refs:
            break

    context_chunks: List[str] = []
    for idx, ref in enumerate(references, start=1):
        ref["_refId"] = idx
        point = ref.get("_point", "")
        context_chunks.append(f"[REF-{idx}] [POINT:{point}]\n{ref.get('_text', '')}")

    return "\n\n".join(context_chunks), references, coverage_map


def _best_refs_for_question(
    question: Dict[str, Any],
    references: List[Dict[str, Any]],
    expected_point: str,
    top_n: int = 2,
) -> List[Dict[str, Any]]:
    query_text = f"{question.get('title', '')} {question.get('description', '')}"
    ranked = sorted(
        references,
        key=lambda ref: _match_score(query_text, str(ref.get("_text", ""))) + (
            0.25 if expected_point and str(ref.get("_point", "")).lower() == expected_point.lower() else 0.0
        ),
        reverse=True,
    )
    best = ranked[:top_n] if ranked else references[:top_n]
    return [
        {
            "title": ref.get("title", ""),
            "file": ref.get("file", ""),
            "anchor": ref.get("anchor", ""),
            "lineStart": int(ref.get("lineStart", 0) or 0),
            "lineEnd": int(ref.get("lineEnd", 0) or 0),
            "snippet": ref.get("snippet", ""),
            "url": ref.get("url", ""),
        }
        for ref in best
    ]


def _attach_grounded_references(
    questions: List[Dict[str, Any]],
    references: List[Dict[str, Any]],
    plan_points: List[str],
) -> List[Dict[str, Any]]:
    if not questions or not references:
        return questions

    result: List[Dict[str, Any]] = []
    for idx, question in enumerate(questions):
        expected_point = plan_points[idx % len(plan_points)] if plan_points else ""
        question["references"] = _best_refs_for_question(question, references, expected_point, top_n=2)
        result.append(question)
    return result


def _llm_generate_from_evidence(
    skill_id: str,
    style_prompt: str,
    reference_copy: Dict[str, Any] | None,
    ability_snapshot: Dict[str, Any] | None,
    plan_points: List[str],
    context_text: str,
    distribution: List[Tuple[str, int]],
) -> Tuple[Dict[str, Any], Dict[str, Any]]:
    from core.llm import get_llm
    from langchain_core.messages import HumanMessage, SystemMessage

    ability_summary = _ability_profile_text(ability_snapshot)
    reference_summary = json.dumps(reference_copy or {}, ensure_ascii=False)[:1800]
    plan_summary = json.dumps(plan_points, ensure_ascii=False)

    system_prompt = (
        "你是一名资深训练内容代理。仅返回一个有效 JSON 对象，键必须为：title、description、questions。"
        "不要使用 markdown 代码块，不要写注释，不要输出 schema 之外的额外键。"
        "题目类型必须是以下之一：choice、ordering、code_fill、subjective。"
        "\n\n严格的 Schema 要求（必须遵守）："
        "\n- choice: 必需键 -> type,title,description,options,correct。"
        "  correct 必须且只能是 options 中的一个元素，且不能为空。"
        "\n- ordering: 必需键 -> type,title,description,items,correctOrder。"
        "  correctOrder 必须按正确顺序包含全部 items，且不能为空。"
        "\n- code_fill: 必需键 -> type,title,description,code,language,answer。"
        "  code 必须包含一个或多个 '___' 占位符。answer 必须是该空位对应的精确隐藏 token/文本，且不能为空。"
        "\n- subjective: 必需键 -> type,title,description,rubricHint,rubric。"
        "  rubric 必须包含 minLength 与 requiredKeywords。"
        "\n\n关键要求：对所有客观题（choice/ordering/code_fill），答案字段由你（生成器）产出，"
        "不是由学习者填写。严禁输出空字符串、null、[] 或占位文本作为 correct/correctOrder/answer。"
    )
    human_prompt = (
        f"skillId: {skill_id}\n"
        f"stylePrompt: {style_prompt}\n"
        f"abilityProfile: {ability_summary}\n"
        f"referenceCopy: {reference_summary}\n"
        f"planPoints: {plan_summary}\n\n"
        f"evidence:\n{context_text}\n\n"
        f"请严格生成 {_distribution_total(distribution)} 道题，并覆盖尽可能广的 plan 点。"
        f"题型分布必须严格为：{_distribution_prompt_text(distribution)}。"
        "每道题都要提供清晰的 title/description，并补全该题型要求的全部字段。"
        "客观题必须能够立即被系统侧自动评估。"
        "这意味着："
        "choice.correct 为必填且必须匹配某个选项；"
        "ordering.correctOrder 为必填且必须与 items 构成完整排列；"
        "code_fill.answer 为必填，且 code 中必须可见 ___ 空位。"
        "不要输出没有空位的完整代码作为 code_fill。"
        "最终输出前请自检：每道客观题的答案键都必须非空。"
    )

    llm = get_llm()
    response = llm.invoke([SystemMessage(content=system_prompt), HumanMessage(content=human_prompt)])
    raw_content = str(response.content)
    payload = _extract_json_object(raw_content)
    title = str(payload.get("title", "")).strip() or f"{skill_id.upper()} Training Copy"
    description = str(payload.get("description", "")).strip() or "Generated by developer knowledge agent."
    questions = _normalize_questions(payload.get("questions"))
    result = {
        "title": title,
        "description": description,
        "questions": questions,
    }
    debug = {
        "llmRawContent": raw_content,
        "parsedPayload": payload,
        "normalizedQuestionCount": len(questions),
    }
    return result, debug


def _retrieve_context(query: str, kb_scope: str, k: int = 4) -> Tuple[str, List[Dict[str, Any]]]:
    try:
        from core.rag import rag_manager

        docs = rag_manager.vector_store.similarity_search(
            query,
            k=k,
            filter=_scoped_where_filter(kb_scope),
        )
        context_chunks: List[str] = []
        references: List[Dict[str, Any]] = []
        ref_texts: List[str] = []

        for idx, doc in enumerate(docs[:k], start=1):
            content = (doc.page_content or "").strip()
            if not content:
                continue
            context_chunks.append(f"[REF-{idx}]\n{content}")

            ref_item, ref_text = _build_reference_item(doc, idx)
            ref_item["_refId"] = idx
            references.append(ref_item)
            ref_texts.append(ref_text)

        for idx, item in enumerate(references):
            item["_text"] = ref_texts[idx] if idx < len(ref_texts) else ""

        return "\n\n".join(context_chunks), references
    except Exception:
        return "", []


def _llm_generate(
    skill_id: str,
    style_prompt: str,
    reference_copy: Dict[str, Any] | None,
    kb_scope: str,
    ability_snapshot: Dict[str, Any] | None,
    constraints: Dict[str, Any] | None,
) -> Tuple[Dict[str, Any], Dict[str, Any]]:
    distribution = _resolve_distribution(constraints)
    plan_points = _llm_plan_points(skill_id, style_prompt, reference_copy, ability_snapshot)
    context_text, retrieved_refs, _coverage_map = _retrieve_evidence_for_points(
        skill_id=skill_id,
        plan_points=plan_points,
        kb_scope=kb_scope,
        per_point_k=RETRIEVE_PER_POINT,
        max_refs=MAX_EVIDENCE_REFS,
    )

    if not retrieved_refs:
        # Keep fallback behavior deterministic when scoped KB has no data.
        raise ValueError(f"No scoped evidence found for kb_scope={kb_scope}")

    payload, debug = _llm_generate_from_evidence(
        skill_id=skill_id,
        style_prompt=style_prompt,
        reference_copy=reference_copy,
        ability_snapshot=ability_snapshot,
        plan_points=plan_points,
        context_text=context_text,
        distribution=distribution,
    )

    questions = payload.get("questions") if isinstance(payload.get("questions"), list) else []
    questions = _enforce_question_distribution(questions, distribution)
    questions = _attach_grounded_references(questions, retrieved_refs, plan_points)
    if not questions:
        raise ValueError("LLM returned empty/invalid questions")

    payload["questions"] = questions
    debug["enforcedQuestionCount"] = len(questions)
    return payload, debug


def build_knowledge_payload_with_mode(skill_id: str, style_prompt: str, reference_copy: Dict[str, Any] | None) -> Tuple[Dict[str, Any], str]:
    return build_knowledge_payload_with_mode_v2(
        skill_id=skill_id,
        style_prompt=style_prompt,
        reference_copy=reference_copy,
        kb_scope="",
        ability_snapshot={},
        constraints={},
    )


def build_knowledge_payload_with_mode_v2(
    skill_id: str,
    style_prompt: str,
    reference_copy: Dict[str, Any] | None,
    kb_scope: str,
    ability_snapshot: Dict[str, Any] | None,
    constraints: Dict[str, Any] | None,
) -> Tuple[Dict[str, Any], str]:
    payload, mode, _ = build_knowledge_payload_with_debug_v2(
        skill_id=skill_id,
        style_prompt=style_prompt,
        reference_copy=reference_copy,
        kb_scope=kb_scope,
        ability_snapshot=ability_snapshot,
        constraints=constraints,
    )
    return payload, mode


def build_knowledge_payload_with_debug_v2(
    skill_id: str,
    style_prompt: str,
    reference_copy: Dict[str, Any] | None,
    kb_scope: str,
    ability_snapshot: Dict[str, Any] | None,
    constraints: Dict[str, Any] | None,
) -> Tuple[Dict[str, Any], str, Dict[str, Any]]:
    resolved_scope = _resolve_kb_scope(skill_id, kb_scope)
    distribution = _resolve_distribution(constraints)
    if os.getenv("DEVELOPER_AGENT_ENABLE_LLM", "1") != "1":
        return (
            _fallback_payload(skill_id, style_prompt, reference_copy, distribution),
            "fallback_stub",
            {"reason": "DEVELOPER_AGENT_ENABLE_LLM!=1", "kbScope": resolved_scope},
        )

    try:
        payload, debug = _llm_generate(
            skill_id,
            style_prompt,
            reference_copy,
            kb_scope=resolved_scope,
            ability_snapshot=ability_snapshot,
            constraints=constraints,
        )
        debug["kbScope"] = resolved_scope
        return payload, "llm_rag", debug
    except Exception as ex:
        return (
            _fallback_payload(skill_id, style_prompt, reference_copy, distribution),
            "fallback_stub",
            {
                "reason": "llm_generate_failed",
                "errorType": ex.__class__.__name__,
                "errorMessage": str(ex),
                "kbScope": resolved_scope,
            },
        )


def build_knowledge_payload(skill_id: str, style_prompt: str, reference_copy: Dict[str, Any] | None) -> Dict[str, Any]:
    payload, _ = build_knowledge_payload_with_mode(skill_id, style_prompt, reference_copy)
    return payload

