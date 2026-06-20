"""POST /v1/retrieve — semantic search endpoint."""

from __future__ import annotations

import time

from fastapi import APIRouter, Depends

from rag_service.api.scope import get_viewer_scope
from rag_service.application.audit import write_audit_event
from rag_service.application.retrieval import retrieve
from rag_service.config import Settings, get_settings
from rag_service.domain.models import RetrieveRequest, RetrieveResult
from rag_service.storage.base import StorageSession, ViewerScope
from rag_service.storage.dependencies import get_storage_session

router = APIRouter(prefix="/v1", tags=["retrieve"])


@router.post("/retrieve", response_model=RetrieveResult)
async def retrieve_endpoint(
    request: RetrieveRequest,
    session: StorageSession = Depends(get_storage_session),
    settings: Settings = Depends(get_settings),
    viewer_scope: ViewerScope = Depends(get_viewer_scope),
) -> RetrieveResult:
    start = time.monotonic()
    result = await retrieve(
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
        viewer_scope=viewer_scope,
    )
    elapsed_ms = int((time.monotonic() - start) * 1000)
    await write_audit_event(
        session=session,
        endpoint="retrieve",
        query=request.query,
        viewer_scope=viewer_scope,
        chunks=result.chunks,
        latency_ms=elapsed_ms,
        extra={"embedding_tokens": result.embedding_tokens},
    )
    return result
