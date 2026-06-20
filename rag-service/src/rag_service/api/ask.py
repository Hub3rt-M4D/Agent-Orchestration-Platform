"""POST /v1/ask — full RAG loop (retrieve + LLM answer in one call)."""

from __future__ import annotations

import time

from fastapi import APIRouter, Depends

from rag_service.api.scope import get_viewer_scope
from rag_service.application.ask import ask
from rag_service.application.audit import write_audit_event
from rag_service.config import Settings, get_settings
from rag_service.domain.models import AskRequest, AskResponse
from rag_service.storage.base import StorageSession, ViewerScope
from rag_service.storage.dependencies import get_storage_session

router = APIRouter(prefix="/v1", tags=["ask"])


@router.post("/ask", response_model=AskResponse)
async def ask_endpoint(
    request: AskRequest,
    session: StorageSession = Depends(get_storage_session),
    settings: Settings = Depends(get_settings),
    viewer_scope: ViewerScope = Depends(get_viewer_scope),
) -> AskResponse:
    start = time.monotonic()
    result = await ask(
        session=session,
        query=request.query,
        top_k=request.top_k if request.top_k is not None else settings.default_top_k,
        similarity_threshold=(
            request.similarity_threshold
            if request.similarity_threshold is not None
            else settings.default_similarity_threshold
        ),
        max_context_tokens=(
            request.max_context_tokens
            if request.max_context_tokens is not None
            else settings.max_context_tokens
        ),
        max_response_tokens=(
            request.max_response_tokens
            if request.max_response_tokens is not None
            else settings.llm_max_response_tokens
        ),
        temperature=(
            request.temperature
            if request.temperature is not None
            else settings.llm_temperature
        ),
        viewer_scope=viewer_scope,
    )
    elapsed_ms = int((time.monotonic() - start) * 1000)
    await write_audit_event(
        session=session,
        endpoint="ask",
        query=request.query,
        viewer_scope=viewer_scope,
        chunks=result.cited_chunks,
        latency_ms=elapsed_ms,
        extra={
            "embedding_tokens": result.token_usage.embedding_tokens,
            "prompt_tokens": result.token_usage.prompt_tokens,
            "response_tokens": result.token_usage.response_tokens,
            "total_tokens": result.token_usage.total_tokens,
        },
    )
    return result
