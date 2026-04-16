from typing import Any, Dict, List, Optional

from pydantic import BaseModel, Field


class GenerateRequest(BaseModel):
    schemaVersion: str = "v1"
    traceId: str
    userId: int
    skillId: str
    stylePrompt: Optional[str] = ""
    referenceCopy: Optional[Dict[str, Any]] = None
    kbScope: Optional[str] = ""
    abilitySnapshot: Optional[Dict[str, Any]] = None
    constraints: Optional[Dict[str, Any]] = None
    debug: Optional[bool] = False


class GenerateResponse(BaseModel):
    ok: bool = True
    schemaVersion: str = "v1"
    traceId: str
    knowledge: Dict[str, Any]
    meta: Dict[str, Any] = Field(default_factory=dict)


class SubjectiveEvaluateRequest(BaseModel):
    schemaVersion: str = "v1"
    traceId: str
    question: str
    answer: str
    rubric: Optional[Dict[str, Any]] = None
    references: Optional[List[Dict[str, Any]]] = None


class SubjectiveEvaluateResponse(BaseModel):
    ok: bool = True
    schemaVersion: str = "v1"
    traceId: str
    result: Dict[str, Any]
    meta: Dict[str, Any] = Field(default_factory=dict)


class CodeFillEvaluateRequest(BaseModel):
    schemaVersion: str = "v1"
    traceId: str
    question: str
    codeTemplate: str
    answer: Any
    expected: Any
    rubric: Optional[Dict[str, Any]] = None


class CodeFillEvaluateResponse(BaseModel):
    ok: bool = True
    schemaVersion: str = "v1"
    traceId: str
    result: Dict[str, Any]
    meta: Dict[str, Any] = Field(default_factory=dict)


