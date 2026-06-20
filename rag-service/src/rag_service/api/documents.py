"""Document endpoints.

POST /v1/documents       — multipart upload (browser/admin UI)
POST /v1/documents/json  — JSON+base64 (workflow nodes, webhooks)
GET  /v1/documents/{id}  — status
GET  /v1/documents       — paginated list
DELETE /v1/documents/{id}

All POST endpoints return 202 Accepted with a document_id immediately.
Heavy processing (parse, split, embed, persist) runs in BackgroundTasks
after the response is sent, so the client never blocks on Ollama.

Phase 1: every ingestion must carry a scope (office/department/
classification/groups). Multipart uploads put it inside the `metadata`
JSON form field; JSON uploads put it at the top level. Missing scope
returns 422 — there is no default.
"""

from __future__ import annotations

import base64
import json
from typing import Any
from uuid import UUID

from fastapi import (
    APIRouter,
    BackgroundTasks,
    Depends,
    File,
    Form,
    HTTPException,
    Query,
    UploadFile,
    status,
)
from pydantic import ValidationError

from rag_service.application.ingestion import process_document, register_document
from rag_service.domain.models import (
    Document as DocumentModel,
)
from rag_service.domain.models import (
    DocumentScopeModel,
    DocumentStatus,
    DocumentStatusEnum,
    IngestRequest,
    IngestResponse,
)
from rag_service.exceptions import DocumentNotFoundError
from rag_service.ingestion.detection import detect_format
from rag_service.storage.base import StorageSession
from rag_service.storage.dependencies import get_storage_session

router = APIRouter(prefix="/v1/documents", tags=["documents"])


@router.post(
    "",
    status_code=status.HTTP_202_ACCEPTED,
    response_model=IngestResponse,
    summary="Upload a document (multipart)",
)
async def upload_multipart(
    background_tasks: BackgroundTasks,
    file: UploadFile = File(...),
    metadata: str | None = Form(default=None),
    session: StorageSession = Depends(get_storage_session),
) -> IngestResponse:
    content = await file.read()
    if not content:
        raise HTTPException(status_code=400, detail="Empty file")

    _verify_format(content, file.filename)
    parsed_metadata = _parse_metadata(metadata)
    scope_model = _extract_scope(parsed_metadata)
    # `extra` keeps everything *except* the scope so the original metadata
    # blob isn't duplicated; scope lives on its own structured column.
    extra = {k: v for k, v in parsed_metadata.items() if k != "scope"}

    doc, created = await register_document(
        documents=session.documents,
        filename=file.filename or "upload",
        content=content,
        content_type=file.content_type,
        extra=extra,
        scope=scope_model.to_domain(),
    )
    await session.commit()

    if created:
        background_tasks.add_task(process_document, doc.id)

    return IngestResponse(
        document_id=doc.id, status=DocumentStatusEnum(doc.status)
    )


@router.post(
    "/json",
    status_code=status.HTTP_202_ACCEPTED,
    response_model=IngestResponse,
    summary="Upload a document (JSON + base64 content)",
)
async def upload_json(
    payload: IngestRequest,
    background_tasks: BackgroundTasks,
    session: StorageSession = Depends(get_storage_session),
) -> IngestResponse:
    try:
        content = base64.b64decode(payload.content_base64, validate=True)
    except (ValueError, base64.binascii.Error) as e:
        raise HTTPException(status_code=400, detail=f"Invalid base64: {e}") from e
    if not content:
        raise HTTPException(status_code=400, detail="Empty content")

    _verify_format(content, payload.filename)

    doc, created = await register_document(
        documents=session.documents,
        filename=payload.filename,
        content=content,
        content_type=payload.content_type,
        extra=payload.extra,
        scope=payload.scope.to_domain(),
    )
    await session.commit()

    if created:
        background_tasks.add_task(process_document, doc.id)

    return IngestResponse(
        document_id=doc.id, status=DocumentStatusEnum(doc.status)
    )


@router.get("/{document_id}", response_model=DocumentStatus)
async def get_status(
    document_id: UUID,
    session: StorageSession = Depends(get_storage_session),
) -> DocumentStatus:
    doc = await session.documents.get(document_id)
    if doc is None:
        raise DocumentNotFoundError(f"Document {document_id} not found")

    chunks_count: int | None = None
    if doc.status == DocumentStatusEnum.ready.value:
        chunks_count = await session.chunks.count_by_document(document_id)

    return DocumentStatus(
        id=doc.id,
        status=DocumentStatusEnum(doc.status),
        filename=doc.filename,
        chunks_count=chunks_count,
        error_message=doc.error_message,
    )


@router.get("", response_model=list[DocumentModel])
async def list_documents(
    limit: int = Query(default=50, ge=1, le=500),
    offset: int = Query(default=0, ge=0),
    session: StorageSession = Depends(get_storage_session),
) -> list[DocumentModel]:
    docs = await session.documents.list(limit=limit, offset=offset)
    return [DocumentModel.model_validate(d) for d in docs]


@router.delete("/{document_id}", status_code=status.HTTP_204_NO_CONTENT)
async def delete_document(
    document_id: UUID,
    session: StorageSession = Depends(get_storage_session),
) -> None:
    deleted = await session.documents.delete(document_id)
    await session.commit()
    if not deleted:
        raise DocumentNotFoundError(f"Document {document_id} not found")


def _verify_format(content: bytes, filename: str | None) -> None:
    """Reject uploads whose detected format is outside the allowlist.

    415 is returned before persistence so unsupported uploads never
    occupy a documents row. Detection is magic-byte based — Content-Type
    and filename extension are ignored except as a tiebreaker between
    txt and md.
    """
    if detect_format(content, filename=filename) is None:
        raise HTTPException(
            status_code=status.HTTP_415_UNSUPPORTED_MEDIA_TYPE,
            detail=(
                "Unsupported file format. Accepted: pdf, docx, xlsx, "
                "txt, md, html (detection is magic-byte based — "
                "renaming an unsupported file does not bypass this check)."
            ),
        )


def _parse_metadata(raw: str | None) -> dict[str, Any]:
    if not raw:
        return {}
    try:
        parsed = json.loads(raw)
    except json.JSONDecodeError as e:
        raise HTTPException(status_code=400, detail=f"metadata is not valid JSON: {e}") from e
    if not isinstance(parsed, dict):
        raise HTTPException(status_code=400, detail="metadata must be a JSON object")
    return parsed


def _extract_scope(metadata: dict[str, Any]) -> DocumentScopeModel:
    """Pull and validate the scope sub-object from metadata.

    Phase 1 / Option B: scope is required. Absent or invalid scope
    yields a 422 — there is no default fallback.
    """
    scope_raw = metadata.get("scope")
    if scope_raw is None:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_CONTENT,
            detail=(
                "metadata.scope is required: provide "
                "{ office, department, classification, groups? }"
            ),
        )
    if not isinstance(scope_raw, dict):
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_CONTENT,
            detail="metadata.scope must be an object",
        )
    try:
        return DocumentScopeModel.model_validate(scope_raw)
    except ValidationError as e:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_CONTENT,
            detail=f"metadata.scope is invalid: {e.errors()}",
        ) from e
