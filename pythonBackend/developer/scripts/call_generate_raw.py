import argparse
import json
import uuid
from urllib import request


def build_payload(args: argparse.Namespace) -> dict:
    return {
        "schemaVersion": "v1",
        "traceId": f"raw-{uuid.uuid4().hex[:8]}",
        "userId": args.user_id,
        "skillId": args.skill_id,
        "kbScope": args.kb_scope,
        "stylePrompt": args.style_prompt,
        "abilitySnapshot": {
            "coding": args.coding,
            "ai": args.ai,
            "systemDesign": args.system_design,
            "theory": args.theory,
        },
        "constraints": {
            "questionTypeCounts": {
                "choice": args.choice_count,
                "ordering": args.ordering_count,
                "code_fill": args.code_fill_count,
                "subjective": args.subjective_count,
            }
        },
        "debug": True,
    }


def print_summary(body: dict) -> None:
    meta = body.get("meta") or {}
    knowledge = body.get("knowledge") or {}
    questions = knowledge.get("questions") or []

    print("\n=== Raw Generate Response ===")
    print(json.dumps(body, ensure_ascii=False, indent=2))

    print("\n=== Quick Check: answer fields ===")
    for item in questions:
        qtype = str(item.get("type", "")).lower()
        qid = item.get("id")
        if qtype == "choice":
            print(f"Q{qid} choice correct={item.get('correct')!r}")
        elif qtype == "ordering":
            print(f"Q{qid} ordering correctOrder={item.get('correctOrder')!r}")
        elif qtype == "code_fill":
            code = str(item.get("code", ""))
            print(f"Q{qid} code_fill answer={item.get('answer')!r} placeholder={'___' in code}")
        elif qtype == "subjective":
            rubric = item.get("rubric") or {}
            print(f"Q{qid} subjective rubric={rubric!r}")

    debug = meta.get("debug") if isinstance(meta.get("debug"), dict) else {}
    raw = str(debug.get("llmRawContent") or "")
    if raw:
        print("\n=== meta.debug.llmRawContent ===")
        print(raw)


def main() -> None:
    parser = argparse.ArgumentParser(description="Call running developer app /generate and print raw AI JSON.")
    parser.add_argument("--url", default="http://127.0.0.1:8001/developer/knowledge/generate")
    parser.add_argument("--user-id", type=int, default=1)
    parser.add_argument("--skill-id", default="python")
    parser.add_argument("--kb-scope", default="knowledge_python")
    parser.add_argument("--style-prompt", default="实战导向，强调边界条件和调试")
    parser.add_argument("--coding", type=int, default=45)
    parser.add_argument("--ai", type=int, default=35)
    parser.add_argument("--system-design", type=int, default=30)
    parser.add_argument("--theory", type=int, default=40)
    parser.add_argument("--choice-count", type=int, default=5)
    parser.add_argument("--ordering-count", type=int, default=5)
    parser.add_argument("--code-fill-count", type=int, default=2)
    parser.add_argument("--subjective-count", type=int, default=2)
    args = parser.parse_args()

    payload = build_payload(args)
    req = request.Request(
        args.url,
        data=json.dumps(payload).encode("utf-8"),
        headers={"Content-Type": "application/json"},
        method="POST",
    )

    with request.urlopen(req, timeout=120) as resp:
        raw = resp.read().decode("utf-8")
        body = json.loads(raw)

    print_summary(body)


if __name__ == "__main__":
    main()

