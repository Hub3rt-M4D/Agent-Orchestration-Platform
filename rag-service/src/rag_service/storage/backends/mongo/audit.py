"""MongoDB-backed AuditStore implementation."""

from __future__ import annotations

from motor.motor_asyncio import AsyncIOMotorCollection

from rag_service.storage.base import AuditRecord, AuditStore


class MongoAuditStore(AuditStore):
    def __init__(self, collection: AsyncIOMotorCollection) -> None:
        self._collection = collection

    async def write(self, record: AuditRecord) -> None:
        doc = {
            "_id": record.id,
            "timestamp": record.timestamp,
            "endpoint": record.endpoint,
            "query": record.query,
            # Nest the viewer fields so per-tenant compliance queries
            # can index/filter on `viewer.office` etc.
            "viewer": {
                "office": record.viewer_office,
                "department": record.viewer_department,
                "max_classification": record.viewer_max_classification,
                "groups": list(record.viewer_groups),
            },
            "chunks_returned": record.chunks_returned,
            "chunk_ids": list(record.chunk_ids),
            "document_ids": list(record.document_ids),
            "top_score": record.top_score,
            "latency_ms": record.latency_ms,
            "extra": dict(record.extra or {}),
        }
        await self._collection.insert_one(doc)
