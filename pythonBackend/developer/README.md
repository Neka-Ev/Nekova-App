# Developer Knowledge Agent (pythonBackend/developer)

This service is isolated from the existing chat agent in `pythonBackend/main.py`.
It provides endpoints for developer knowledge copy generation and subjective evaluation.

Current behavior:

- Generation: uses multi-stage LLM + RAG (plan points -> multi-retrieve -> synthesize), falls back to deterministic payload when unavailable.
- Subjective evaluation: tries LLM first, falls back to rubric rule-based scoring.
- Response `meta.mode` indicates which path was used.
- Environment flag `DEVELOPER_AGENT_ENABLE_LLM` controls LLM path (`1` default, `0` forces fallback).
- Retrieval for generation now uses strict metadata filtering by `kb_scope` and `doc_type=knowledge`.
- Final question references are grounded from retrieved evidence and attached per question.

## Endpoints

- `GET /health`
- `POST /developer/knowledge/generate`
- `POST /developer/knowledge/evaluate-subjective`

## Generate Request Notes

`POST /developer/knowledge/generate` now accepts:

- `kbScope`: retrieval scope key, e.g. `knowledge_python`, `knowledge_fastapi`
- `abilitySnapshot`: `{ coding, ai, systemDesign, theory }` for difficulty adaptation
- `constraints.questionTypeCounts`: configurable question distribution (total must be between 14 and 20)

Current minimum constraints enforced by backend contract:

- `choice >= 5`
- `ordering >= 5`
- `code_fill >= 2`
- `subjective >= 2`

If `kbScope` is empty, service derives it from `skillId` as `knowledge_{skillId}`.

## How To Add Retrievable Resources (Scoped)

To make documents retrievable for a specific training copy theme, each stored chunk must include:

- `kb_scope`: e.g. `knowledge_python`
- `doc_type`: must be `knowledge`

Recommended metadata example per chunk:

```json
{
  "source": "python_basics.md",
  "kb_scope": "knowledge_python",
  "doc_type": "knowledge",
  "title": "Python Basics",
  "line_start": 10,
  "line_end": 22
}
```

Important:

- Chunks without `kb_scope` or with non-`knowledge` `doc_type` will not be recalled by developer generation.
- Keep website manual chunks as non-knowledge docs (e.g. `doc_type=system_instruction`) to avoid cross-retrieval.

## Web Integration (Frontend -> SpringBoot -> Python)

Current online path for knowledge generation/evaluation:

1. Frontend calls SpringBoot API (`/api/knowledge/...`) via `frontend/src/services/developerKnowledgeService.js`.
2. SpringBoot `DeveloperKnowledgeService` orchestrates business data and calls Python service through `DeveloperKnowledgePythonClient`.
3. Python service exposes:
   - `POST /developer/knowledge/generate`
   - `POST /developer/knowledge/evaluate-subjective`
4. SpringBoot persists/merges result and returns normalized response to frontend.

### SpringBoot-facing routes currently used by Web

- `POST /api/knowledge/copies/generate` (trigger generation orchestration)
- `GET /api/knowledge/copies` (list generated copies)
- `DELETE /api/knowledge/copies/{copyId}` (delete one copy)
- `POST /api/knowledge/copies/{copyId}/reference` (set/unset reference style)
- `GET /api/knowledge/{knowledgeId}` (load question config)
- `GET /api/knowledge/{knowledgeId}/session` (load answer/session progress)
- `POST /api/knowledge/answer` (submit one answer)
- `POST /api/knowledge/subjective-evaluate` (subjective grading)
- `POST /api/knowledge/session-complete` (final submit)

### Python generate payload fields (forwarded by SpringBoot)

```json
{
  "schemaVersion": "v1",
  "traceId": "trace-xxx",
  "userId": 1,
  "skillId": "python",
  "stylePrompt": "实战导向",
  "referenceCopy": {},
  "kbScope": "knowledge_python",
  "abilitySnapshot": {
    "coding": 45,
    "ai": 35,
    "systemDesign": 30,
    "theory": 40
  },
  "constraints": {
    "questionTypeCounts": {
      "choice": 5,
      "ordering": 5,
      "code_fill": 2,
      "subjective": 2
    }
  }
}
```

### Frontend panel placeholders already reserved for DB persistence

The web panel now keeps API placeholders for copy management persistence:

- rename copy (`/api/knowledge/copies/{copyId}/rename`)
- batch delete (`/api/knowledge/copies/batch-delete`)
- reference toggle (`/api/knowledge/copies/{copyId}/reference`, with `referenced` flag)

If these endpoints are not implemented in SpringBoot yet, frontend still keeps local interaction and shows failure hints.

## Run

```bash
cd pythonBackend
python -m pip install -r developer/requirements.txt
python -m uvicorn developer.app:app --host 0.0.0.0 --port 8001
```

## Smoke Test

```bash
cd pythonBackend
python -m pytest developer/tests/test_smoke.py
```

## Functional Test Script (Simulate Web Payload)

Use this script to test only the Python service behavior by posting payloads that mirror current web fields (`skillId`, `kbScope`, `abilitySnapshot`, `constraints.questionTypeCounts`, etc.).

```bash
cd pythonBackend
python developer/scripts/test_knowledge_agent.py --run-subjective-eval --expect-mode fallback_stub
```

Enable LLM path (requires valid model config + scoped KB data):

```bash
cd pythonBackend
python developer/scripts/test_knowledge_agent.py --enable-llm --run-subjective-eval --expect-mode llm_rag
```

Notes:

- If scoped evidence for `kbScope` is missing, generation will fallback to `fallback_stub`.
- You can override scope and ratio in script args, e.g. `--kb-scope knowledge_ml --choice-count 6`.

## Scoped Ingest Script

Use the script below to ingest markdown/pdf into the shared vector DB with strict `kb_scope` metadata:

```bash
cd pythonBackend
python developer/scripts/ingest_scoped_docs.py --input data/pdfs --kb-scope knowledge_ml --recursive
python developer/scripts/ingest_scoped_docs.py --input data/website_manual.md --kb-scope knowledge_python --dry-run
```

Behavior:

- Supports `.md/.markdown/.pdf` files.
- Auto-adds metadata: `kb_scope`, `doc_type=knowledge`, `source`, `title`, `chunk_index`, `path`.
- Before insert, removes old chunks for same `source + kb_scope` to avoid duplicates.

## Notes

- If model/vector dependencies are missing, service still works through fallback paths.
- To force fallback during debugging, make model call unavailable (e.g., unset API key) and check `meta.mode`.
