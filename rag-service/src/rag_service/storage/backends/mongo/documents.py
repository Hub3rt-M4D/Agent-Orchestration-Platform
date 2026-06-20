"""MongoDB-backed DocumentStore implementation.

Stores documents one per BSON document. UUIDs round-trip as BSON Binary
subtype 4 thanks to the client's `uuidRepresentation="standard"` codec
option, so caller code keeps working with `uuid.UUID` instances. Document
bytes go in as BSON Binary subtype 0.

`sha256` is enforced unique at the collection level (index created at
startup), giving us the same idempotency guarantee as the Postgres
backend's `UNIQUE` constraint.
"""

from __future__ import annotations

from datetime import UTC, datetime
from typing import Any
from uuid import UUID, uuid4

from motor.motor_asyncio import AsyncIOMotorCollection

from rag_service.storage.base import DocumentRecord, DocumentScope, DocumentStore


class MongoDocumentStore(DocumentStore):
    def __init__(
        self,
        collection: AsyncIOMotorCollection,
        chunks_collection: AsyncIOMotorCollection,
    ) -> None:
        self._collection = collection
        self._chunks = chunks_collection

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
        now = datetime.now(UTC)
        doc_id = uuid4()
        doc = {
            "_id": doc_id,
            "filename": filename,
            "content_type": content_type,
            "size_bytes": size_bytes,
            "sha256": sha256,
            "content": content,
            "status": status,
            "error_message": None,
            "extra": extra,
            "uploaded_at": now,
            "scope": _scope_to_doc(scope),
            "markdown_content": None,
        }
        await self._collection.insert_one(doc)
        return _to_record(doc)

    async def get(self, document_id: UUID) -> DocumentRecord | None:
        doc = await self._collection.find_one({"_id": document_id})
        return _to_record(doc) if doc is not None else None

    async def find_by_sha256(self, sha256: str) -> DocumentRecord | None:
        doc = await self._collection.find_one({"sha256": sha256})
        return _to_record(doc) if doc is not None else None

    async def list(self, *, limit: int, offset: int) -> list[DocumentRecord]:
        cursor = (
            self._collection.find()
            .sort("uploaded_at", -1)
            .skip(offset)
            .limit(limit)
        )
        return [_to_record(doc) async for doc in cursor]

    async def update_status(
        self,
        document_id: UUID,
        status: str,
        error_message: str | None = None,
    ) -> None:
        await self._collection.update_one(
            {"_id": document_id},
            {"$set": {"status": status, "error_message": error_message}},
        )

    async def update_markdown_content(
        self, document_id: UUID, markdown_content: str
    ) -> None:
        await self._collection.update_one(
            {"_id": document_id},
            {"$set": {"markdown_content": markdown_content}},
        )

    async def delete(self, document_id: UUID) -> bool:
        # MongoDB has no FK cascade — delete chunks explicitly so the
        # Postgres backend's CASCADE behaviour is preserved.
        await self._chunks.delete_many({"document_id": document_id})
        result = await self._collection.delete_one({"_id": document_id})
        return result.deleted_count > 0


def _scope_to_doc(scope: DocumentScope) -> dict[str, Any]:
    return {
        "office": scope.office,
        "department": scope.department,
        "classification": scope.classification,
        "groups": list(scope.groups),
        # Mirrors the chunk-level denormalisation so document-level
        # queries (future scope-aware listings) use the same shape.
        "has_groups": bool(scope.groups),
    }


def _scope_from_doc(raw: dict[str, Any] | None) -> DocumentScope:
    if not raw:
        return DocumentScope()
    return DocumentScope(
        office=raw.get("office", "all"),
        department=raw.get("department", "all"),
        classification=raw.get("classification", "internal"),
        groups=tuple(raw.get("groups") or ()),
    )


def _to_record(doc: dict[str, Any]) -> DocumentRecord:
    return DocumentRecord(
        id=doc["_id"],
        filename=doc["filename"],
        content_type=doc.get("content_type"),
        size_bytes=doc.get("size_bytes"),
        sha256=doc["sha256"],
        content=bytes(doc["content"]),
        status=doc["status"],
        error_message=doc.get("error_message"),
        extra=dict(doc.get("extra") or {}),
        uploaded_at=doc["uploaded_at"],
        scope=_scope_from_doc(doc.get("scope")),
        markdown_content=doc.get("markdown_content"),
    )
