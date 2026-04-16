from datetime import datetime, timezone

from fastapi import APIRouter

from developer.models import (
    CodeFillEvaluateRequest,
    CodeFillEvaluateResponse,
    GenerateRequest,
    GenerateResponse,
    SubjectiveEvaluateRequest,
    SubjectiveEvaluateResponse,
)
from developer.services.evaluator_service import evaluate_code_fill, evaluate_subjective
from developer.services.generator_service import build_knowledge_payload_with_debug_v2

router = APIRouter()


@router.post("/generate", response_model=GenerateResponse)
def generate_knowledge_copy(request: GenerateRequest) -> GenerateResponse:
    started = datetime.now(timezone.utc)
    resolved_scope = request.kbScope or request.skillId
    knowledge, mode, debug_info = build_knowledge_payload_with_debug_v2(
        skill_id=request.skillId,
        style_prompt=request.stylePrompt or "",
        reference_copy=request.referenceCopy,
        kb_scope=resolved_scope,
        ability_snapshot=request.abilitySnapshot or {},
        constraints=request.constraints or {},
    )
    latency_ms = int((datetime.now(timezone.utc) - started).total_seconds() * 1000)

    meta = {
        "mode": mode,
        "latencyMs": latency_ms,
        "model": "deepseek-chat" if mode == "llm_rag" else "none",
        "kbScope": resolved_scope,
    }
    if request.debug:
        meta["debug"] = debug_info

    return GenerateResponse(
        ok=True,
        schemaVersion=request.schemaVersion,
        traceId=request.traceId,
        knowledge=knowledge,
        meta=meta,
    )


@router.post("/evaluate-subjective", response_model=SubjectiveEvaluateResponse)
def evaluate_subjective_answer(request: SubjectiveEvaluateRequest) -> SubjectiveEvaluateResponse:
    started = datetime.now(timezone.utc)
    result = evaluate_subjective(request.answer, request.rubric)
    grading_source = str(result.get("gradingSource", "python_rule_based"))
    mode = "llm_eval" if grading_source == "python_llm" else "fallback_rule"
    latency_ms = int((datetime.now(timezone.utc) - started).total_seconds() * 1000)

    return SubjectiveEvaluateResponse(
        ok=True,
        schemaVersion=request.schemaVersion,
        traceId=request.traceId,
        result=result,
        meta={
            "mode": mode,
            "latencyMs": latency_ms,
            "model": "deepseek-chat" if mode == "llm_eval" else "none",
            "gradingSource": grading_source,
        },
    )


@router.post("/evaluate-code-fill", response_model=CodeFillEvaluateResponse)
def evaluate_code_fill_answer(request: CodeFillEvaluateRequest) -> CodeFillEvaluateResponse:
    started = datetime.now(timezone.utc)
    result = evaluate_code_fill(
        question=request.question,
        code_template=request.codeTemplate,
        answer=request.answer,
        expected=request.expected,
        rubric=request.rubric,
    )
    grading_source = str(result.get("gradingSource", "python_codefill_fallback"))
    mode = "llm_eval" if grading_source == "python_codefill_llm" else "fallback_rule"
    latency_ms = int((datetime.now(timezone.utc) - started).total_seconds() * 1000)

    return CodeFillEvaluateResponse(
        ok=True,
        schemaVersion=request.schemaVersion,
        traceId=request.traceId,
        result=result,
        meta={
            "mode": mode,
            "latencyMs": latency_ms,
            "model": "deepseek-chat" if mode == "llm_eval" else "none",
            "gradingSource": grading_source,
        },
    )


