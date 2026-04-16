# Developer Module Phase 1 (No Agent)

This phase wires frontend developer dashboard and project progression to Spring Boot without Python Agent calls.

## Implemented APIs

- `GET /api/developer/identity?userId={id}`
- `GET /api/developer/dashboard?userId={id}`
- `POST /api/developer/developer_db_initialize?userId={id}`
- `GET /api/developer/projects/{skillId}/config?userId={id}`
- `GET /api/projects/{skillId}?userId={id}`
- `POST /api/developer/projects/step-completion`
- `POST /api/projects/step-completion`
- `POST /api/developer/projects/step-reward`
- `POST /api/projects/step-reward`
- `GET /api/knowledge/{knowledgeId}?userId={id}` (placeholder landed)
- `POST /api/knowledge/answer` (placeholder landed)
- `POST /api/knowledge/session-complete` (placeholder landed)
- `POST /api/knowledge/subjective-evaluate` (placeholder landed)

## Identity Guard

All APIs above require user role `DEVELOPER`. This is checked in `DeveloperIdentityService` and `DeveloperDbInitializeService`.

## developer_db_initialize

`developer_db_initialize` is encapsulated in `DeveloperDbInitializeService` and can be reused when user identity switches to `DEVELOPER` in future.

What it does (idempotent):

1. Ensure base skill seeds exist (`skill_nodes`).
2. Ensure base skill dependency graph exists (`skill_dependencies`).
3. Ensure base project cards exist (`projects`).
4. Ensure per-user profile exists (`developer_profiles`).
5. Ensure per-user ability row exists (`developer_abilities`).
6. Ensure per-user skill progress rows exist (`user_skill_progress`).

### Auto Trigger

- Called automatically after register when role is `DEVELOPER`.
- Called automatically in GitHub login path for developer users.
- Called before dashboard aggregation to prevent empty `skillNodes/projects` responses.

## Dashboard Return Strategy

To keep frontend `SkillTree` / `ProjectPanel` visible, backend returns **full skill/project list** and drives lock state using status fields:

- skill: `locked | unlocked | completed`
- project: `locked | not_started`

> `project=not_started` in right panel means “已解锁，可进入知识训练”。
> 知识训练的真正完成状态由知识会话体系独立维护。

## Knowledge Placeholder Status (Landed)

Current behavior:

- `GET /api/knowledge/{knowledgeId}`
  - load from `knowledge_playgrounds`, `knowledge_questions`, `knowledge_question_references`
  - if no DB config, return placeholder config with empty questions
- `POST /api/knowledge/answer`
  - upsert `user_knowledge_answers`
  - ensure latest `user_knowledge_sessions` exists
- `POST /api/knowledge/session-complete`
  - update session aggregate (`status/score/passed_count/total_count`)
- `POST /api/knowledge/subjective-evaluate`
  - deterministic backend placeholder scoring, no Python Agent call yet

Frontend (`developerKnowledgeService.js`) is already wired to these APIs with mock fallback.

## Agent Placeholders

- Project config response currently returns `placeholder=true` and empty steps list.
- Agent-driven step schema / generated JSON is not wired in phase 1.

## Current Work Snapshot

### Frontend already completed

- Developer dashboard, skill tree, project panel UI flow.
- Project playground interaction and reward submission flow.
- Knowledge playground UI (choice/order/code_fill/subjective), source trace and document locator.
- Knowledge copy generation config modal (style prompt, list, search/filter/pagination) as frontend placeholder.

### Backend already completed (Phase 1)

- Developer identity check and role guard.
- `developer_db_initialize` baseline seed + per-user initialization.
- Dashboard aggregate data API.
- Project config placeholder API.
- Step completion / step reward APIs with reward idempotency and XP logs.
- Knowledge placeholder APIs and persistence stubs.

## TODO (Next Session Handoff)

### A. Knowledge backend completion (after placeholder)

1. Objective grading authority move fully to backend:
   - compare submitted answer against `answer_key_json`
   - persist authoritative correctness/score per question
2. Knowledge completion reward integration:
   - write `reward_ledger` and `xp_logs` for knowledge milestones
   - update `developer_profiles` / `developer_abilities`
3. Session detail query API:
   - latest session retrieval and answer review endpoint for replay

### B. Agent orchestration (planned)

1. Add orchestration stub service (Java side):
   - prompt assembly using `stylePrompt`, `referenceCopyId`, skill context
   - async job / trace id design
2. Add copy-management APIs:
   - `POST /api/knowledge/copies/generate`
   - `GET /api/knowledge/copies`
   - `DELETE /api/knowledge/copies/{copyId}`
   - `POST /api/knowledge/copies/{copyId}/reference`
3. Integrate Python Agent dispatch:
   - actual call chain and timeout/retry/observability

### C. Data semantics alignment

1. Keep project-panel status and knowledge completion decoupled.
2. Persist project completion in `user_project_sessions.status=completed` and expose if needed.
3. Gradually remove frontend local fallback after backend data becomes authoritative.
