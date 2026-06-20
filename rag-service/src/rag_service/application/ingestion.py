"""Ingestion orchestration: detect → parse → split → embed → persist.

Entry points:
  - register_document(): runs synchronously inside a request, persists
    a queued Document row, returns it. Idempotent on SHA-256: returns
    the existing row if the same content was uploaded before.
  - process_document(): runs in BackgroundTasks after the response is
    sent. Opens its own storage scope. On any failure, marks the document
    as `failed` with the error message; never raises.

The pipeline now canonicalises every input to Markdown before chunking.
Format detection is magic-byte based (filetype library) — the upload
endpoint rejects formats outside the allowlist with 415 before the
document is ever persisted.
"""

from __future__ import annotations

import hashlib
import logging
from typing import Any
from uuid import UUID, uuid4

from rag_service.domain.models import DocumentStatusEnum
from rag_service.embeddings.factory import get_embedder
from rag_service.exceptions import IngestionFailedError
from rag_service.ingestion.chunking import chunk_markdown
from rag_service.ingestion.detection import detect_format
from rag_service.ingestion.parsers import dispatch
from rag_service.storage.base import (
    ChunkRecord,
    DocumentRecord,
    DocumentScope,
    DocumentStore,
)
from rag_service.storage.factory import get_storage

logger = logging.getLogger(__name__)

_MIN_MARKDOWN_LENGTH = 32


async def register_document(
    *,
    documents: DocumentStore,
    filename: str,
    content: bytes,
    scope: DocumentScope,
    content_type: str | None = None,
    extra: dict[str, Any] | None = None,
) -> tuple[DocumentRecord, bool]:
    """Persist a queued Document. Returns (document, created).

    If a document with the same SHA-256 already exists, returns it
    untouched so the caller can short-circuit re-ingestion.
    """
    sha256 = _sha256_bytes(content)
    existing = await documents.find_by_sha256(sha256)
    if existing is not None:
        return existing, False

    doc = await documents.create(
        filename=filename,
        content=content,
        sha256=sha256,
        content_type=content_type,
        size_bytes=len(content),
        status=DocumentStatusEnum.queued.value,
        extra=extra or {},
        scope=scope,
    )
    return doc, True


async def process_document(document_id: UUID) -> None:
    """Background entry point. Opens its own scope; never raises."""
    storage = get_storage()
    async with storage.scope() as session:
        try:
            doc = await session.documents.get(document_id)
            if doc is None:
                logger.warning("process_document: document %s not found", document_id)
                return

            await session.documents.update_status(
                document_id, DocumentStatusEnum.processing.value
            )
            await session.commit()

            fmt = detect_format(doc.content, filename=doc.filename)
            if fmt is None:
                raise IngestionFailedError(
                    "Format not detected or not in the allowlist "
                    "(supported: pdf, docx, xlsx, txt, md, html)"
                )

            markdown = dispatch(fmt, doc.content)
            if len(markdown.strip()) < _MIN_MARKDOWN_LENGTH:
                raise IngestionFailedError(
                    "Parsed content is too short to be useful "
                    "(PDF may be image-only / OCR not enabled)"
                )

            await session.documents.update_markdown_content(document_id, markdown)

            chunks_blocks = chunk_markdown(markdown)
            if not chunks_blocks:
                raise IngestionFailedError("Chunker produced zero chunks")

            embedder = get_embedder(session.embedding_cache)
            embeddings = await embedder.embed([b.content for b in chunks_blocks])

            chunks = [
                ChunkRecord(
                    id=uuid4(),
                    document_id=doc.id,
                    content=block.content,
                    content_hash=_sha256_text(block.content),
                    embedding=emb,
                    chunk_index=i,
                    extra={"headings": list(block.headings)} if block.headings else {},
                    scope=doc.scope,  # chunks inherit document scope
                )
                for i, (block, emb) in enumerate(
                    zip(chunks_blocks, embeddings, strict=True)
                )
            ]
            # Replace any prior chunks for this doc id, then insert fresh ones.
            await session.chunks.delete_by_document(doc.id)
            await session.chunks.upsert_many(chunks)
            await session.documents.update_status(
                document_id, DocumentStatusEnum.ready.value
            )
            await session.commit()
            logger.info(
                "process_document: %s ready, format=%s, %d chunks",
                document_id,
                fmt.value,
                len(chunks),
            )

        except Exception as e:  # noqa: BLE001 — background task must never propagate
            logger.exception("process_document failed for %s", document_id)
            try:
                await session.rollback()
                await session.documents.update_status(
                    document_id,
                    DocumentStatusEnum.failed.value,
                    error_message=str(e),
                )
                await session.commit()
            except Exception:
                logger.exception(
                    "process_document: failed to record failure for %s",
                    document_id,
                )


def _sha256_bytes(content: bytes) -> str:
    return hashlib.sha256(content).hexdigest()


def _sha256_text(text: str) -> str:
    return hashlib.sha256(text.encode("utf-8")).hexdigest()
