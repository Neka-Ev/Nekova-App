# Developer Module Phase 2 (Knowledge Minimal Delivery)

本文件定义 **Knowledge Phase2 最小可落地范围**，用于在当前 Phase1 placeholder 基础上完成后端可联调闭环，并为 Python Agent 接入预留稳定契约。

## 1. Phase2 Goal

在不大改现有前端结构的前提下，完成以下闭环：

1. 知识题目评估以后端为准（objective authoritative grading）。
2. 知识会话状态真实可恢复（not_started / in_progress / completed）。
3. 知识完成奖励写入统一账本（`reward_ledger` + `xp_logs` + profile/ability）。
4. 知识副本（copy）具备最小管理接口（生成占位、查询、删除、引用）。
5. Java 与 Python 之间有明确知识任务契约（先占位可跑，后续替换真实 Agent）。

## 2. Scope / Non-Goals

### In Scope (必须完成)

- 保留并增强现有 `GET /api/knowledge/{knowledgeId}`、`POST /api/knowledge/answer`、`POST /api/knowledge/session-complete`。
- 新增知识会话详情查询接口（用于回放、恢复进度）。
- 新增 knowledge copy 管理最小 API。
- 奖励结算并保证幂等。
- 预留 Python 知识任务调用接口（可先 stub）。

### Non-Goals (本阶段不做)

- 不做复杂工作流引擎（调度中心、消息队列）。
- 不做多轮人工审核系统。
- 不做大规模异步任务平台（可先同步实现）。

## 3. Milestones

## M1 - Authoritative Knowledge Session

- [x] `POST /api/knowledge/answer` 后端根据 `answer_key_json` 判分（choice/order/code_fill）。
- [x] `subjective` 仍允许占位评分，但由后端统一出结果结构。
- [x] `user_knowledge_answers` 落库字段完整（answer/is_correct/score/feedback/suggestions/evaluation_meta）。
- [x] `user_knowledge_sessions.current_question_no/last_interacted_at/status` 正确推进。

**Done 标准**

- 同一题重复提交时，数据库只更新当前题最新记录，不产生脏状态。
- 前端不再信任本地 `passed` 作为最终结果。

## M2 - Reward Integration + Session Detail

- [x] 新增 `GET /api/knowledge/{knowledgeId}/session?userId=...` 返回最近会话详情。
- [x] `POST /api/knowledge/session-complete` 完成后，写入奖励账本：
  - `reward_ledger` (idempotency key)
  - `xp_logs`
  - `developer_profiles`
  - `developer_abilities`（按规则映射）
- [x] 防重复奖励（session 完成重复提交不重复发奖励）。

**Done 标准**

- 完成同一 knowledge session 多次提交，`reward_ledger` 仅一条有效奖励记录。
- Dashboard XP/能力值变化与知识完成状态一致。

## M3 - Copy Management + Agent Contract Stub

- [x] 新增 copy 管理 API（见第 4 节）。
- [x] 新增 Java orchestration stub（拼 Prompt + 返回 traceId / requestId）。
- [x] 打通 Python 占位接口（可先 deterministic 返回 JSON）。

**Done 标准**

- 前端配置面板可完整走通：生成 -> 查询 -> 引用 -> 删除。
- 即使 Python 不可用，Java 仍可返回 fallback 结果，不阻塞流程。

## 4. Backend API Checklist

## 4.1 Existing APIs to Upgrade

1. `GET /api/knowledge/{knowledgeId}?userId={id}`
   - 返回题目配置 + source + references。
   - 增加可选 session 摘要（当前题号、状态）或由 session API 单独提供。

2. `POST /api/knowledge/answer`
   - 输入：`knowledgeId/questionId/answer`。
   - 输出：后端 authoritative `passed/score/feedback`。

3. `POST /api/knowledge/session-complete`
   - 输入：`knowledgeId/completed/score/total`。
   - 输出：会话聚合 + 奖励是否发放。

4. `POST /api/knowledge/subjective-evaluate`
   - Phase2 先保留 deterministic/rule-based。
   - 结构保持与未来 Agent 评估兼容。

## 4.2 New APIs (Minimal)

1. `GET /api/knowledge/{knowledgeId}/session?userId={id}`
   - 最近会话状态、答题进度、每题结果摘要。

2. `POST /api/knowledge/copies/generate`
   - 输入：`skillId/stylePrompt/referenceCopyId(optional)`。
   - 输出：`copyId/status/payload(或占位)`。

3. `GET /api/knowledge/copies?userId={id}&skillId={skillId}&name=&status=&page=&size=`
   - 输出：分页列表，状态仅 `not_started/in_progress/completed`（会话态）。

4. `DELETE /api/knowledge/copies/{copyId}?userId={id}`

5. `POST /api/knowledge/copies/{copyId}/reference`
   - 用于标记“作为后续生成参考”。

## 5. Data / State Semantics

## 5.1 状态分层（必须保持）

- 节点状态（`locked/unlocked/completed`）由 `user_skill_progress` 驱动。
- 知识副本卡片状态（已解锁/未解锁）由节点状态映射。
- 副本内部进度状态（`not_started/in_progress/completed`）由 `user_knowledge_sessions` 驱动。

## 5.2 表与字段（最小要求）

- `knowledge_playgrounds`：副本元信息。
- `knowledge_questions`：题目定义。
- `knowledge_question_references`：溯源引用。
- `user_knowledge_sessions`：会话聚合（current_question_no/status/score/passed_count/total_count/session_state_json）。
- `user_knowledge_answers`：逐题答案与评估。
- `reward_ledger` / `xp_logs`：奖励与审计。

## 5.3 幂等键建议

- knowledge session reward：`knowledge_session:{userId}:{knowledgeId}:{sessionId}`
- knowledge question reward（若按题发放）：`knowledge_question:{userId}:{knowledgeId}:{questionId}`

## 6. Java <-> Python Contract (Stub First)

## 6.1 Java -> Python 生成请求（建议）

`POST /knowledge/generate`

```json
{
  "traceId": "uuid",
  "userId": 12,
  "skillId": "fastapi",
  "stylePrompt": "偏实战，强调排错",
  "referenceCopy": {
    "copyId": "kcopy_1001",
    "questionSummary": []
  },
  "constraints": {
    "questionCount": 6,
    "types": ["choice", "ordering", "code_fill", "subjective"]
  }
}
```

## 6.2 Python -> Java 返回（建议）

```json
{
  "ok": true,
  "traceId": "uuid",
  "knowledge": {
    "title": "FastAPI 训练副本",
    "description": "...",
    "questions": []
  },
  "meta": {
    "model": "xxx",
    "latencyMs": 1500
  }
}
```

## 6.3 Python 评估接口（可选，Phase2 可先 stub）

- `POST /knowledge/evaluate-subjective`
- 输入：question/rubric/answer/reference
- 输出：passed/score/feedback/suggestions

## 7. Validation Checklist (QA)

- [ ] 未登录或非 DEVELOPER 调用被正确拒绝。
- [ ] 知识题 objective 判分结果由后端独立给出。
- [ ] session 可恢复：刷新后仍能定位当前题号。
- [ ] 提交完成后奖励只发一次。
- [ ] copy 列表筛选（name/status）和分页可用。
- [ ] Python down 时 fallback 生效，接口不 500。

## 8. 联调顺序建议

1. 先完成 M1（后端判分权威化）。
2. 再做 M2（奖励 + 会话详情）。
3. 最后做 M3（copy 管理 + Python stub 契约）。

建议每个里程碑单独 PR，避免一次性改动过大。

## 9. Handoff Notes

- 前端当前已经具备 knowledge UI（含基础溯源展示），后端完成上述最小 API 后即可进入连续联调。
- 进入 Phase3 前，应逐步移除前端 mock fallback，让后端成为唯一数据源。

## 10. M1 Backend Refactor Checklist (Started)

### Controller

- [x] 复用现有 `POST /api/knowledge/answer`，接口路径不变（前端无感升级）。
- [ ] （可选）增加 `gradedBy`/`authoritative` 字段到统一响应模型（当前放在 `data.gradingSource`）。

### Service

- [x] `submitKnowledgeAnswer` 改为后端权威判分：
  - choice：比较 `answer.selected` 与 `answer_key_json`
  - ordering：比较 `answer.order` 与 `answer_key_json`
  - code_fill：比较 `answer.input` 与 `answer_key_json`
- [x] `subjective` 评分走后端 rule-based 统一流程，不再信任前端 `passed`。
- [x] 统一落库 `user_knowledge_answers` 的 `is_correct/score/feedback/suggestions/evaluation_meta`。
- [x] 返回 authoritative 结果：`passed/score/feedback/suggestions/questionType`。

### Repository

- [x] 复用现有查询能力已满足 M1：
  - `KnowledgeQuestionRepository.findByKnowledgeIdAndQuestionNo`
  - `UserKnowledgeAnswerRepository.findBySessionIdAndQuestionId`（upsert 场景）
  - `UserKnowledgeSessionRepository.findTopByUserIdAndKnowledgeIdOrderByIdDesc`
- [ ] M2 再补会话详情查询所需聚合查询接口。

### Compatibility

- [x] 保持 request/response 基本结构兼容，前端可先不改继续联调。
- [x] 前端改造为优先消费后端返回 `passed/score`，仅在无后端数据时 fallback 本地判分。

## 11. M2 Backend Refactor Checklist (Started)

### Controller

- [x] 新增 `GET /api/knowledge/{knowledgeId}/session`。

### Service

- [x] 新增 `loadKnowledgeSessionDetail`，聚合最近会话与逐题答案。
- [x] `submitKnowledgeSession` 增加奖励结算与结果回传。
- [x] 奖励幂等键：`knowledge_session:{userId}:{knowledgeId}:{sessionId}`。

### Repository

- [x] 新增 `UserKnowledgeAnswerRepository.findBySessionIdOrderByQuestionIdAsc`。

### Frontend Integration

- [x] 初始化时拉取 session detail，恢复 `currentIndex/questionValues/questions.status/submitted`。
- [x] `session-complete` 后显示奖励发放结果（已发放/重复提交）。

## 12. M3 Backend Refactor Checklist (Started)

### Controller

- [x] 新增 copy APIs：
  - `POST /api/knowledge/copies/generate`
  - `GET /api/knowledge/copies`
  - `DELETE /api/knowledge/copies/{copyId}`
  - `POST /api/knowledge/copies/{copyId}/reference`

### Service

- [x] 基于 `knowledge_playgrounds` 实现最小 copy 持久化（`sourceType=copy`）。
- [x] list 接口支持 `skillId/name/status/page/size` 过滤分页。
- [x] copy 状态由 `user_knowledge_sessions` 最近记录映射 `not_started/in_progress/completed`。
- [x] Java orchestration stub（Prompt assemble + traceId）已实现。

### Frontend Service

- [x] 新增 `developerKnowledgeService.js` 对应 copy API 调用封装。
- [x] 配置面板 UI 主链路已切到 copy API（list/generate/delete/reference）。

### Python Stub

- [x] 新增 `/knowledge/generate` deterministic stub 返回。
- [x] 新增 `/knowledge/evaluate-subjective` deterministic stub 返回。

