"""Postgres-backed DocumentStore implementation."""

from __future__ import annotations

from typing import Any
from uuid import UUID

from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession

from rag_service.storage.backends.postgres.orm import Document as DocumentORM
from rag_service.storage.base import DocumentRecord, DocumentScope, DocumentStore


class PostgresDocumentStore(DocumentStore):
    def __init__(self, session: AsyncSession) -> None:
        self._session = session

    async def create(
        self,
        *,
        filename: str,
        content: bytes,
        sha256: str,
        content_type: str | None,
        size_bytes: int | None,
        status: str,
        extra: dict[str, Any],
        scope: DocumentScope,
    ) -> DocumentRecord:
        row = DocumentORM(
            filename=filename,
            content=content,
            sha256=sha256,
            content_type=content_type,
            size_bytes=size_bytes,
            status=status,
            extra=extra,
            office=scope.office,
            department=scope.department,
            classification=scope.classification,
            groups=list(scope.groups),
        )
        self._session.add(row)
        await self._session.flush()
        return _to_record(row)

    async def get(self, document_id: UUID) -> DocumentRecord | None:
        row = await self._session.get(DocumentORM, document_id)
        return _to_record(row) if row is not None else None

    async def find_by_sha256(self, sha256: str) -> DocumentRecord | None:
        result = await self._session.execute(
            select(DocumentORM).where(DocumentORM.sha256 == sha256)
        )
        row = result.scalar_one_or_none()
        return _to_record(row) if row is not None else None

    async def list(self, *, limit: int, offset: int) -> list[DocumentRecord]:
        result = await self._session.execute(
            select(DocumentORM)
            .order_by(DocumentORM.uploaded_at.desc())
            .limit(limit)
            .offset(offset)
        )
        return [_to_record(row) for row in result.scalars().all()]

    async def update_status(
        self,
        document_id: UUID,
        status: str,
        error_message: str | None = None,
    ) -> None:
        row = await self._session.get(DocumentORM, document_id)
        if row is None:
            return
        row.status = status
        row.error_message = error_message
        await self._session.flush()

    async def update_markdown_content(
        self, document_id: UUID, markdown_content: str
    ) -> None:
        row = await self._session.get(DocumentORM, document_id)
        if row is None:
            return
        row.markdown_content = markdown_content
        await self._session.flush()

    async def delete(self, document_id: UUID) -> bool:
        row = await self._session.get(DocumentORM, document_id)
        if row is None:
            return False
        await self._session.delete(row)
        await self._session.flush()
        return True


def _to_record(row: DocumentORM) -> DocumentRecord:
    return DocumentRecord(
        id=row.id,
        filename=row.filename,
        content_type=row.content_type,
        size_bytes=row.size_bytes,
        sha256=row.sha256,
        content=row.content,
        status=row.status,
        error_message=row.error_message,
        extra=dict(row.extra or {}),
        uploaded_at=row.uploaded_at,
        scope=DocumentScope(
            office=row.office,
            department=row.department,
            classification=row.classification,
            groups=tuple(row.groups or ()),
        ),
        markdown_content=row.markdown_content,
    )
