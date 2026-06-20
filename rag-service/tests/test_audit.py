"""Tests for the audit-event helper.

Exercises the fail-open contract: a broken AuditStore must not break
the calling endpoint. Uses an in-memory stub StorageSession so the
test has no DB dependency.
"""

from __future__ import annotations

import logging
from datetime import datetime
from uuid import uuid4

import pytest

from rag_service.application.audit import write_audit_event
from rag_service.domain.models import RetrievedChunk
from rag_service.storage.base import (
    AuditRecord,
    AuditStore,
    ChunkStore,
    DocumentStore,
    EmbeddingCacheStore,
    StorageSession,
    ViewerScope,
)


class _StubAudit(AuditStore):
    def __init__(self, fail: bool = False) -> None:
        self.fail = fail
        self.records: list[AuditRecord] = []

    async def write(self, record: AuditRecord) -> None:
        if self.fail:
            raise RuntimeError("simulated audit failure")
        self.records.append(record)


class _StubSession(StorageSession):
    def __init__(self, audit_store: AuditStore) -> None:
        self._audit = audit_store
        self.commits = 0

    @property
    def documents(self) -> DocumentStore:  # pragma: no cover - unused here
        raise NotImplementedError

    @property
    def chunks(self) -> ChunkStore:  # pragma: no cover - unused here
        raise NotImplementedError

    @property
    def embedding_cache(self) -> EmbeddingCacheStore:  # pragma: no cover
        raise NotImplementedError

    @property
    def audit(self) -> AuditStore:
        return self._audit

    async def commit(self) -> None:
        self.commits += 1

    async def rollback(self) -> None:
        pass


def _chunk(score: float = 0.9, doc_id=None) -> RetrievedChunk:
    return RetrievedChunk(
        chunk_id=uuid4(),
        document_id=doc_id or uuid4(),
        content="x",
        score=score,
        chunk_index=0,
    )


def _viewer() -> ViewerScope:
    return ViewerScope(
        office="monterrey-hq",
        department="credit",
        groups=("fraud-team",),
        max_classification="internal",
    )


# ── Happy path ──────────────────────────────────────────────────────────


async def test_write_audit_event_persists_record():
    audit = _StubAudit()
    session = _StubSession(audit)

    chunks = [_chunk(0.81), _chunk(0.74), _chunk(0.69)]
    await write_audit_event(
        session=session,
        endpoint="retrieve",
        query="¿De qué trata el reto?",
        viewer_scope=_viewer(),
        chunks=chunks,
        latency_ms=147,
        extra={"embedding_tokens": 6},
    )

    assert len(audit.records) == 1
    rec = audit.records[0]
    assert rec.endpoint == "retrieve"
    assert rec.query == "¿De qué trata el reto?"
    assert rec.viewer_office == "monterrey-hq"
    assert rec.viewer_department == "credit"
    assert rec.viewer_max_classification == "internal"
    assert rec.viewer_groups == ("fraud-team",)
    assert rec.chunks_returned == 3
    assert rec.top_score == pytest.approx(0.81)
    assert rec.latency_ms == 147
    assert rec.extra == {"embedding_tokens": 6}
    assert isinstance(rec.timestamp, datetime)
    assert session.commits == 1


async def test_write_audit_event_deduplicates_document_ids():
    audit = _StubAudit()
    session = _StubSession(audit)

    shared_doc = uuid4()
    chunks = [
        _chunk(doc_id=shared_doc),
        _chunk(doc_id=shared_doc),
        _chunk(),  # different doc
    ]

    await write_audit_event(
        session=session,
        endpoint="ask",
        query="anything",
        viewer_scope=_viewer(),
        chunks=chunks,
        latency_ms=10,
    )

    rec = audit.records[0]
    assert len(rec.chunk_ids) == 3
    assert len(rec.document_ids) == 2  # deduplicated


async def test_write_audit_event_handles_no_chunks():
    audit = _StubAudit()
    session = _StubSession(audit)

    await write_audit_event(
        session=session,
        endpoint="retrieve",
        query="empty corpus",
        viewer_scope=_viewer(),
        chunks=[],
        latency_ms=5,
    )

    rec = audit.records[0]
    assert rec.chunks_returned == 0
    assert rec.chunk_ids == ()
    assert rec.document_ids == ()
    assert rec.top_score is None


# ── Fail-open contract ──────────────────────────────────────────────────


async def test_write_audit_event_swallows_audit_failure(caplog):
    audit = _StubAudit(fail=True)
    session = _StubSession(audit)

    # Should NOT raise — a broken audit must not propagate.
    with caplog.at_level(logging.WARNING, logger="rag_service.application.audit"):
        await write_audit_event(
            session=session,
            endpoint="ask",
            query="anything",
            viewer_scope=_viewer(),
            chunks=[_chunk()],
            latency_ms=1,
        )

    # Warning was logged
    assert any(
        "audit write failed" in rec.message for rec in caplog.records
    )
    # No commit because the write blew up before reaching commit().
    assert session.commits == 0
