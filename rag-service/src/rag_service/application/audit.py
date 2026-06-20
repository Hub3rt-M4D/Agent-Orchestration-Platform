"""Audit-event writing helper.

Used by `/v1/retrieve` and `/v1/ask` to log a compliance trace of every
request. Failures here are logged but **never** raised — a broken audit
write must not break the user's request. If the audit store stops
working, alerts come from log monitoring, not from end-user errors.
"""

from __future__ import annotations

import logging
from datetime import UTC, datetime
from typing import Any
from uuid import UUID, uuid4

from rag_service.domain.models import RetrievedChunk
from rag_service.storage.base import AuditRecord, StorageSession, ViewerScope

logger = logging.getLogger(__name__)


async def write_audit_event(
    *,
    session: StorageSession,
    endpoint: str,
    query: str,
    viewer_scope: ViewerScope,
    chunks: list[RetrievedChunk],
    latency_ms: int,
    extra: dict[str, Any] | None = None,
) -> None:
    """Write one audit event. Fail-open — log and continue on any error."""
    try:
        chunk_ids = tuple(c.chunk_id for c in chunks)
        document_ids: tuple[UUID, ...] = tuple({c.document_id for c in chunks})
        top_score = max((c.score for c in chunks), default=None)

        record = AuditRecord(
            id=uuid4(),
            timestamp=datetime.now(UTC),
            endpoint=endpoint,
            query=query,
            viewer_office=viewer_scope.office,
            viewer_department=viewer_scope.department,
            viewer_max_classification=viewer_scope.max_classification,
            viewer_groups=tuple(viewer_scope.groups),
            chunks_returned=len(chunks),
            chunk_ids=chunk_ids,
            document_ids=document_ids,
            top_score=top_score,
            latency_ms=latency_ms,
            extra=extra or {},
        )
        await session.audit.write(record)
        await session.commit()
    except Exception:  # noqa: BLE001 — fail-open by design
        logger.warning(
            "audit write failed for endpoint=%s — request succeeded but "
            "compliance trace is missing",
            endpoint,
            exc_info=True,
        )
