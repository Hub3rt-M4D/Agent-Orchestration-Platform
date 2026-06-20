"""MongoDB-backed EmbeddingCacheStore implementation.

Uses `content_hash` as the `_id` so upserts dedupe naturally. Each cached
vector is one document — small, frequent reads, append-only writes.
"""

from __future__ import annotations

from datetime import UTC, datetime

from motor.motor_asyncio import AsyncIOMotorCollection
from pymongo import UpdateOne

from rag_service.storage.base import EmbeddingCacheStore


class MongoEmbeddingCacheStore(EmbeddingCacheStore):
    def __init__(self, collection: AsyncIOMotorCollection) -> None:
        self._collection = collection

    async def get_many(self, content_hashes: list[str]) -> dict[str, list[float]]:
        if not content_hashes:
            return {}
        cursor = self._collection.find(
            {"_id": {"$in": content_hashes}},
            {"_id": 1, "embedding": 1},
        )
        return {doc["_id"]: list(doc["embedding"]) async for doc in cursor}

    async def put_many(self, items: dict[str, list[float]]) -> None:
        if not items:
            return
        now = datetime.now(UTC)
        ops = [
            UpdateOne(
                {"_id": h},
                {"$setOnInsert": {"embedding": e, "created_at": now}},
                upsert=True,
            )
            for h, e in items.items()
        ]
        await self._collection.bulk_write(ops, ordered=False)
