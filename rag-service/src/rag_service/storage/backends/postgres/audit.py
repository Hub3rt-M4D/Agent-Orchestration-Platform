"""Postgres-backed AuditStore implementation."""

from __future__ import annotations

from sqlalchemy.ext.asyncio import AsyncSession

from rag_service.storage.backends.postgres.orm import AuditLog as AuditLogORM
from rag_service.storage.base import AuditRecord, AuditStore


class PostgresAuditStore(AuditStore):
    def __init__(self, session: AsyncSession) -> None:
        self._session = session

    async def write(self, record: AuditRecord) -> None:
        row = AuditLogORM(
            id=record.id,
            timestamp=record.timestamp,
            endpoint=record.endpoint,
            query=record.query,
            viewer_office=record.viewer_office,
            viewer_department=record.viewer_department,
            viewer_max_classification=record.viewer_max_classification,
            viewer_groups=list(record.viewer_groups),
            chunks_returned=record.chunks_returned,
            chunk_ids=list(record.chunk_ids),
            document_ids=list(record.document_ids),
            top_score=record.top_score,
            latency_ms=record.latency_ms,
            extra=dict(record.extra or {}),
        )
        self._session.add(row)
        await self._session.flush()
