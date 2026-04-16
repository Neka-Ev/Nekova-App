import argparse
import json
import os
import sys
import uuid
from pathlib import Path
from typing import Any, Dict

from fastapi.testclient import TestClient


# Allow running script directly from pythonBackend/developer/scripts.
CURRENT_DIR = Path(__file__).resolve().parent
PYTHON_BACKEND_ROOT = CURRENT_DIR.parents[1]
if str(PYTHON_BACKEND_ROOT) not in sys.path:
    sys.path.insert(0, str(PYTHON_BACKEND_ROOT))

from developer.app import app


def _build_generate_payload(args: argparse.Namespace) -> Dict[str, Any]:
    question_type_counts = {
        "choice": args.choice_count,
        "ordering": args.ordering_count,
        "code_fill": args.code_fill_count,
        "subjective": args.subjective_count,
    }

    return {
        "schemaVersion": "v1",
        "traceId": f"dev-test-{uuid.uuid4().hex[:8]}",
        "userId": args.user_id,
        "skillId": args.skill_id,
        "kbScope": args.kb_scope,
        "stylePrompt": args.style_prompt,
        "abilitySnapshot": {
            "coding": args.ability_coding,
            "ai": args.ability_ai,
            "systemDesign": args.ability_system_design,
            "theory": args.ability_theory,
        },
        "referenceCopy": {
            "copyId": args.reference_copy_id,
            "copyName": args.reference_copy_name,
            "reason": "functional-test",
        },
        "constraints": {
            "questionTypeCounts": question_type_counts,
        },
        "debug": args.debug,
    }


def _build_eval_payload() -> Dict[str, Any]:
    return {
        "schemaVersion": "v1",
        "traceId": f"dev-eval-{uuid.uuid4().hex[:8]}",
        "question": "Explain how to validate API responses safely.",
        "answer": "First verify status code and schema, then assert required fields and edge cases. Keep logs and evidence.",
        "rubric": {
            "minLength": 40,
            "requiredKeywords": ["status", "schema", "fields", "evidence"],
        },
        "references": [],
    }


def _assert_question_counts(questions: list, expected: Dict[str, int]) -> None:
    actual = {"choice": 0, "ordering": 0, "code_fill": 0, "subjective": 0}
    for question in questions:
        qtype = str(question.get("type", "")).strip().lower()
        if qtype in actual:
            actual[qtype] += 1

    if actual != expected:
        raise AssertionError(f"Question type distribution mismatch. expected={expected}, actual={actual}")


def _print_generate_summary(body: Dict[str, Any]) -> None:
    meta = body.get("meta") or {}
    knowledge = body.get("knowledge") or {}
    questions = knowledge.get("questions") or []

    counts = {"choice": 0, "ordering": 0, "code_fill": 0, "subjective": 0}
    refs_total = 0
    for item in questions:
        qtype = str(item.get("type", "")).strip().lower()
        if qtype in counts:
            counts[qtype] += 1
        refs_total += len(item.get("references") or [])

    print("\n=== Generate Result ===")
    print(f"ok: {body.get('ok')}")
    print(f"mode: {meta.get('mode')}")
    print(f"kbScope: {meta.get('kbScope')}")
    print(f"model: {meta.get('model')}")
    print(f"latencyMs: {meta.get('latencyMs')}")
    print(f"title: {knowledge.get('title')}")
    print(f"questionCount: {len(questions)}")
    print(f"typeCounts: {json.dumps(counts, ensure_ascii=False)}")
    print(f"referencesAttached: {refs_total}")

    if questions:
        sample = questions[0]
        print("sampleQuestion:")
        print(json.dumps({
            "id": sample.get("id"),
            "type": sample.get("type"),
            "title": sample.get("title"),
            "references": sample.get("references")[:1] if isinstance(sample.get("references"), list) else [],
        }, ensure_ascii=False, indent=2))

    debug = meta.get("debug") if isinstance(meta.get("debug"), dict) else None
    if debug:
        print("debug.parsedPayload:")
        print(json.dumps(debug.get("parsedPayload") or {}, ensure_ascii=False, indent=2))
        raw_content = str(debug.get("llmRawContent") or "")
        if raw_content:
            print("debug.llmRawContent:")
            print(raw_content)


def _print_eval_summary(body: Dict[str, Any]) -> None:
    meta = body.get("meta") or {}
    result = body.get("result") or {}

    print("\n=== Evaluate Result ===")
    print(f"ok: {body.get('ok')}")
    print(f"mode: {meta.get('mode')}")
    print(f"gradingSource: {meta.get('gradingSource')}")
    print(f"score: {result.get('score')}")
    print(f"passed: {result.get('passed')}")
    print(f"feedback: {result.get('feedback')}")


def run_test(args: argparse.Namespace) -> None:
    os.environ["DEVELOPER_AGENT_ENABLE_LLM"] = "1" if args.enable_llm else "0"

    client = TestClient(app)

    health = client.get("/health")
    if health.status_code != 200:
        raise RuntimeError(f"Health check failed: {health.status_code} {health.text}")

    generate_payload = _build_generate_payload(args)
    generate_response = client.post("/developer/knowledge/generate", json=generate_payload)
    if generate_response.status_code != 200:
        raise RuntimeError(f"Generate API failed: {generate_response.status_code} {generate_response.text}")

    generate_body = generate_response.json()
    if not generate_body.get("ok"):
        raise RuntimeError(f"Generate API returned non-ok payload: {generate_body}")

    questions = (generate_body.get("knowledge") or {}).get("questions") or []
    expected_counts = {
        "choice": args.choice_count,
        "ordering": args.ordering_count,
        "code_fill": args.code_fill_count,
        "subjective": args.subjective_count,
    }
    _assert_question_counts(questions, expected_counts)

    mode = str((generate_body.get("meta") or {}).get("mode", ""))
    if args.expect_mode and mode != args.expect_mode:
        raise AssertionError(f"Expected mode={args.expect_mode}, got mode={mode}")

    _print_generate_summary(generate_body)

    if args.run_subjective_eval:
        eval_response = client.post("/developer/knowledge/evaluate-subjective", json=_build_eval_payload())
        if eval_response.status_code != 200:
            raise RuntimeError(f"Evaluate API failed: {eval_response.status_code} {eval_response.text}")
        eval_body = eval_response.json()
        if not eval_body.get("ok"):
            raise RuntimeError(f"Evaluate API returned non-ok payload: {eval_body}")
        _print_eval_summary(eval_body)


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(description="Functional test for developer knowledge agent APIs.")
    parser.add_argument("--enable-llm", action="store_true", help="Enable LLM path for generation/evaluation.")
    parser.add_argument("--expect-mode", default="", help="Assert expected generate meta.mode (e.g. llm_rag/fallback_stub).")
    parser.add_argument("--run-subjective-eval", action="store_true", help="Also call evaluate-subjective endpoint.")
    parser.add_argument("--debug", action="store_true", help="Request debug payload with raw/parsed AI JSON.")

    parser.add_argument("--user-id", type=int, default=1)
    parser.add_argument("--skill-id", default="python")
    parser.add_argument("--kb-scope", default="knowledge_python")
    parser.add_argument("--style-prompt", default="实战导向，偏向调试与边界条件")

    parser.add_argument("--ability-coding", type=int, default=45)
    parser.add_argument("--ability-ai", type=int, default=35)
    parser.add_argument("--ability-system-design", type=int, default=30)
    parser.add_argument("--ability-theory", type=int, default=40)

    parser.add_argument("--reference-copy-id", default="copy_seed_001")
    parser.add_argument("--reference-copy-name", default="Python Debug Style Seed")

    parser.add_argument("--choice-count", type=int, default=5)
    parser.add_argument("--ordering-count", type=int, default=5)
    parser.add_argument("--code-fill-count", type=int, default=2)
    parser.add_argument("--subjective-count", type=int, default=2)

    return parser


if __name__ == "__main__":
    cli_args = build_parser().parse_args()
    run_test(cli_args)
    print("\nFunctional test passed.")

