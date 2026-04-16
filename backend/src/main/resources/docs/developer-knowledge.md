# Developer Knowledge API 文档（Spring Boot）

本文档用于当前 `developer` 身份下的 **knowledge 模块后端联调**，覆盖已实现接口、请求响应结构、状态语义、幂等规则，以及 Python Agent 侧后续工作清单。

## 1. 基本约定

- Base Path（兼容两套）：
  - `/api/knowledge/*`
  - `/api/developer/knowledge/*`
- 身份要求：`DEVELOPER`
- 所有接口均要求 `userId`（query 或 body，见各接口定义）
- 返回时间格式（部分字段）：`yyyy-MM-dd HH:mm`

## 2. 接口总览

### 2.1 知识配置与会话

1. `GET /api/knowledge/{knowledgeId}`
2. `GET /api/knowledge/{knowledgeId}/session`
3. `POST /api/knowledge/answer`
4. `POST /api/knowledge/session-complete`
5. `POST /api/knowledge/subjective-evaluate`

### 2.2 知识副本（M3 最小版）

1. `POST /api/knowledge/copies/generate`
2. `GET /api/knowledge/copies`
3. `DELETE /api/knowledge/copies/{copyId}`
4. `POST /api/knowledge/copies/{copyId}/reference`

---

## 3. 详细接口定义

## 3.1 获取知识配置

`GET /api/knowledge/{knowledgeId}?userId={userId}`

### 功能

- 加载知识副本配置（题目、题型、溯源引用）。
- 若 DB 未找到配置，返回 placeholder（空题列表）。

### 响应（`KnowledgeConfigResponse`）

```json
{
  "id": "fastapi_copy_1",
  "title": "FastAPI 训练副本",
  "description": "...",
  "source": {
    "type": "copy",
    "generatedBy": "knowledge-copy-service",
    "files": [],
    "documents": {}
  },
  "questions": [
    {
      "id": 1,
      "type": "choice",
      "title": "...",
      "description": "...",
      "options": ["A", "B"],
      "correct": "A",
      "items": [],
      "correctOrder": [],
      "code": "",
      "language": "",
      "answer": "",
      "rubricHint": "",
      "rubric": {},
      "references": []
    }
  ]
}
```

> 说明：`correct/correctOrder/answer` 当前仍会返回，后续可按安全策略隐藏。

---

## 3.2 获取知识会话详情（恢复进度）

`GET /api/knowledge/{knowledgeId}/session?userId={userId}`

### 功能

- 返回该用户在该 knowledge 下最近会话状态。
- 用于前端恢复题号、作答、评估结果。

### 响应（`KnowledgeSessionDetailResponse`）

```json
{
  "ok": true,
  "knowledgeId": "kcopy_2_1743152",
  "sessionId": 101,
  "status": "in_progress",
  "currentQuestionNo": 3,
  "passedCount": 2,
  "totalCount": 5,
  "score": 2.0,
  "answers": [
    {
      "questionId": 1,
      "passed": true,
      "score": 1.0,
      "answer": {"selected": "A"},
      "feedback": "选择正确",
      "suggestions": [],
      "evaluatedAt": "2026-03-28 21:40"
    }
  ]
}
```

---

## 3.3 提交单题答案（后端权威判分）

`POST /api/knowledge/answer`

### 请求体（`KnowledgeAnswerRequest`）

```json
{
  "userId": 2,
  "knowledgeId": "kcopy_2_1743152",
  "questionId": 1,
  "passed": true,
  "answer": {
    "selected": "A",
    "order": [],
    "input": "",
    "subjectiveAnswer": ""
  },
  "evaluation": {}
}
```

### 说明

- `passed` 为兼容字段，**后端不信任**该值。
- 客观题由后端基于 `answer_key_json` 判分。
- 主观题当前走 rule-based 占位评分。

### 响应（`ApiAckResponse`）

```json
{
  "ok": true,
  "message": "Knowledge answer graded by backend",
  "data": {
    "sessionId": 101,
    "knowledgeId": "kcopy_2_1743152",
    "questionId": 1,
    "questionType": "choice",
    "passed": true,
    "score": 1.0,
    "feedback": "选择正确。",
    "suggestions": ["保持当前答题思路"]
  }
}
```

---

## 3.4 提交会话（聚合 + 奖励幂等）

`POST /api/knowledge/session-complete`

### 请求体（`KnowledgeSessionCompleteRequest`）

```json
{
  "userId": 2,
  "knowledgeId": "kcopy_2_1743152",
  "completed": true,
  "score": 4,
  "total": 5
}
```

### 响应（`ApiAckResponse`）

```json
{
  "ok": true,
  "message": "Knowledge session updated",
  "data": {
    "sessionId": 101,
    "status": "evaluated",
    "score": 4,
    "total": 5,
    "rewardApplied": true,
    "rewardReason": "applied",
    "idempotencyKey": "knowledge_session:2:kcopy_2_1743152:101",
    "rewardAbility": "theory",
    "actualXp": 8,
    "level": 2,
    "totalXp": 108
  }
}
```

### 幂等规则

- 幂等键：`knowledge_session:{userId}:{knowledgeId}:{sessionId}`
- 重复提交同一会话，不重复发奖励：`rewardApplied=false, rewardReason=already_applied`

---

## 3.5 主观题独立评估（占位）

`POST /api/knowledge/subjective-evaluate`

### 请求体（`KnowledgeSubjectiveEvaluateRequest`）

```json
{
  "userId": 2,
  "knowledgeId": "kcopy_2_1743152",
  "questionId": 4,
  "answer": "...",
  "rubric": {
    "minLength": 40,
    "requiredKeywords": ["state", "session"]
  },
  "references": []
}
```

### 响应（`KnowledgeSubjectiveEvaluateResponse`）

```json
{
  "ok": true,
  "result": {
    "passed": true,
    "score": 0.82,
    "feedback": "回答覆盖了关键要点，可进入下一轮训练。",
    "suggestions": ["补充具体案例"],
    "references": []
  }
}
```

---

## 3.6 生成知识副本（M3 最小版）

`POST /api/knowledge/copies/generate`

### 请求体（`KnowledgeCopyGenerateRequest`）

```json
{
  "userId": 2,
  "skillId": "fastapi",
  "stylePrompt": "偏实战，强调排错",
  "referenceCopyId": "kcopy_2_1743152",
  "name": "FastAPI 副本 A",
  "questionTypeCounts": {
    "choice": 6,
    "ordering": 6,
    "code_fill": 4,
    "subjective": 4
  }
}
```

### 题型配比规则

- 总题数上限：`20`
- 总题数下限：`14`（由最低配比约束决定）
- 最低配比：`choice>=5`、`ordering>=5`、`code_fill>=2`、`subjective>=2`
- 后端会校验 `questionTypeCounts` 总和必须在 `14~20`，不满足返回 `400`

### 响应

```json
{
  "ok": true,
  "message": "Knowledge copy generated",
  "data": {
    "copyId": "kcopy_2_1743160000000",
    "traceId": "kgen_20260328230501_ab12cd34",
    "orchestrationStatus": "python_live",
    "skillId": "fastapi",
    "name": "FastAPI 副本 A",
    "status": "not_started"
  }
}
```

### Python 编排入参（服务内部）

Spring Boot 在调用 Python `POST /developer/knowledge/generate` 时，会附加以下字段：

- `kbScope`：按 `skillId` 规范化得到（如 `knowledge_fastapi`），用于 RAG 强过滤。
- `abilitySnapshot`：当前用户能力快照 `{coding, ai, systemDesign, theory}`，用于题目难度适配。

说明：Python 侧检索已按 `kb_scope + doc_type=knowledge` 过滤，避免与系统手册等共享库内容混检。

---

## 3.7 查询知识副本列表

`GET /api/knowledge/copies?userId=2&skillId=fastapi&name=&status=&page=1&size=10`

### 说明

- 仅返回当前 `userId` 拥有的 copy。
- `status` 来自该 copy 最近会话映射：
  - `not_started`
  - `in_progress`
  - `completed`

### 响应（`KnowledgeCopyListResponse`）

```json
{
  "ok": true,
  "page": 1,
  "size": 10,
  "total": 2,
  "items": [
    {
      "copyId": "kcopy_2_1743160000000",
      "skillId": "fastapi",
      "name": "FastAPI 副本 A",
      "status": "not_started",
      "stylePrompt": "偏实战，强调排错",
      "referenceCopyId": "",
      "referenced": false,
      "createdAt": "2026-03-28 23:05"
    }
  ]
}
```

---

## 3.8 删除知识副本

`DELETE /api/knowledge/copies/{copyId}?userId={userId}`

### 说明

- 仅 owner 可删除。
- 当前为逻辑删除（`is_active=false`）。

---

## 3.9 引用知识副本

`POST /api/knowledge/copies/{copyId}/reference`

### 请求体（`KnowledgeCopyReferenceRequest`）

```json
{
  "userId": 2,
  "note": "作为下一次同风格生成参考"
}
```

### 说明

- 仅 owner 可引用。
- 写入 `source_documents_json._copyMeta` 的 `referenced/referencedAt/referencedBy/referenceNote`。

---

## 4. 状态语义（前后端对齐）

## 4.1 节点状态

- `user_skill_progress`：`locked/unlocked/completed`
- 用于控制知识卡片是否可进入。

## 4.2 副本会话状态

- `user_knowledge_sessions`：`not_started/in_progress/submitted/evaluated`
- 前端副本状态映射：
  - `in_progress -> in_progress`
  - `evaluated/completed -> completed`
  - 其余 -> `not_started`

## 5. 快速联调命令（示例）

```bash
# 1) 生成 copy
curl -X POST http://localhost:8080/api/knowledge/copies/generate \
  -H "Content-Type: application/json" \
  -d '{"userId":2,"skillId":"fastapi","stylePrompt":"偏实战"}'

# 2) 查询 copy 列表
curl "http://localhost:8080/api/knowledge/copies?userId=2&skillId=fastapi&page=1&size=10"

# 3) 提交单题（后端判分）
curl -X POST http://localhost:8080/api/knowledge/answer \
  -H "Content-Type: application/json" \
  -d '{"userId":2,"knowledgeId":"kcopy_2_xxx","questionId":1,"answer":{"selected":"A"}}'

# 4) 提交会话（奖励幂等）
curl -X POST http://localhost:8080/api/knowledge/session-complete \
  -H "Content-Type: application/json" \
  -d '{"userId":2,"knowledgeId":"kcopy_2_xxx","completed":true,"score":4,"total":5}'
```

## 6. Python Agent 端仍需完成的工作（重点）

当前 Python 端已提供独立 developer-agent stub 服务（不影响原 chat agent）：

- `POST /developer/knowledge/generate`
- `POST /developer/knowledge/evaluate-subjective`

SpringBoot 当前行为：

- 生成副本会真实 HTTP 调用 Python；成功且有题目时 `orchestrationStatus=python_live`
- Python 不可用/返回异常时自动降级本地占位题，`orchestrationStatus=fallback_stub`
- 主观题评估走 Python 优先，失败回退 Java rule-based（兼容联调）

要进入真实 Agent 联调，还需要以下工作：

1. **生成能力真实化（高优先）**
   - 用 RAG/LLM 根据 `skillId/stylePrompt/referenceCopy` 真实生成题目 JSON。
   - 题型需覆盖 `choice/order/code_fill/subjective`。
   - 输出结构与 SpringBoot `KnowledgeConfigResponse.QuestionItem` 保持一致。

2. **主观评估真实化（高优先）**
   - 使用模型评估答案质量，而非仅长度/关键词规则。
   - 返回可解释指标：命中点、遗漏点、建议清单。

3. **契约稳定化（高优先）**
   - 固定 request/response schema（建议版本字段：`schemaVersion`）。
   - 明确错误码与降级语义（timeout/model unavailable/invalid prompt）。

4. **可观测性（中优先）**
   - 全链路传递 `traceId`，日志可按 `traceId` 追踪。
   - 返回 `meta.model/meta.latencyMs/meta.tokenUsage` 等指标。

5. **鲁棒性（中优先）**
   - 设定超时、重试、断路策略。
   - 生成结果 JSON 校验（字段缺失/类型不符时给可恢复错误）。

6. **与 Java 的调用打通（中优先）**
   - 已打通最小链路（Java -> Python developer service）。
   - 下一步聚焦错误码规范与真实模型接入，不再是 stub-only dispatch。

## 7. 建议的下一步调试顺序

1. 固定 Python `/developer/knowledge/*` 的正式 JSON 契约（包含 `schemaVersion/errorCode/meta`）。
2. 在 `pythonBackend/developer` 中替换 deterministic 逻辑为真实 LLM/RAG 出题与评判。
3. 前端配置面板联调“生成后即刷新列表并可进入答题”。
4. 为 Python 侧补充超时、重试、结构化错误码，并在 Java 侧映射展示。

