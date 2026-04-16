# 定义接口模型
from pydantic import BaseModel
from typing import List, Optional

class HistoryItem(BaseModel):
    role: str  # "human" or "ai"
    content: str

class ChatRequest(BaseModel):
    query: str
    agent_name: str
    history: List[HistoryItem]
    conversation_id: Optional[str] = None
    mode: Optional[str] = "fast"

class ChatResponse(BaseModel):
    response: str
    sources: List[str] = []

class IngestRequest(BaseModel):
    source_type: str # "pdf", "web_local", "web_url"
    path: str # file path or url


class KnowledgeGenerateRequest(BaseModel):
    traceId: str
    userId: int
    skillId: str
    stylePrompt: Optional[str] = ""
    referenceCopy: Optional[dict] = None
    constraints: Optional[dict] = None


class KnowledgeGenerateResponse(BaseModel):
    ok: bool
    traceId: str
    knowledge: dict
    meta: dict


class SubjectiveEvaluateRequest(BaseModel):
    traceId: Optional[str] = None
    question: str
    answer: str
    rubric: Optional[dict] = None
    references: Optional[List[dict]] = None


class SubjectiveEvaluateResponse(BaseModel):
    ok: bool
    result: dict


