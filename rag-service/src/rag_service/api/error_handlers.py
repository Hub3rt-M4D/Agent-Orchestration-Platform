"""Maps domain exceptions to HTTP responses.

Application and storage layers raise domain exceptions (see
`rag_service.exceptions`). API handlers don't raise HTTPException for
domain errors — they let the exception propagate, and these handlers
do the mapping in one place.
"""

from __future__ import annotations

from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse

from rag_service.exceptions import (
    DocumentDuplicateError,
    DocumentNotFoundError,
    EmbeddingProviderError,
    IngestionFailedError,
    LLMProviderError,
)


def register_exception_handlers(app: FastAPI) -> None:
    @app.exception_handler(DocumentNotFoundError)
    async def _not_found(_: Request, exc: DocumentNotFoundError) -> JSONResponse:
        return JSONResponse(
            status_code=404,
            content={"error": "not_found", "message": str(exc)},
        )

    @app.exception_handler(DocumentDuplicateError)
    async def _duplicate(_: Request, exc: DocumentDuplicateError) -> JSONResponse:
        return JSONResponse(
            status_code=409,
            content={"error": "conflict", "message": str(exc)},
        )

    @app.exception_handler(IngestionFailedError)
    async def _ingestion_failed(_: Request, exc: IngestionFailedError) -> JSONResponse:
        return JSONResponse(
            status_code=422,
            content={"error": "ingestion_failed", "message": str(exc)},
        )

    @app.exception_handler(EmbeddingProviderError)
    async def _embedding(_: Request, exc: EmbeddingProviderError) -> JSONResponse:
        return JSONResponse(
            status_code=502,
            content={"error": "embedding_failed", "message": str(exc)},
        )

    @app.exception_handler(LLMProviderError)
    async def _llm(_: Request, exc: LLMProviderError) -> JSONResponse:
        return JSONResponse(
            status_code=502,
            content={"error": "llm_failed", "message": str(exc)},
        )
