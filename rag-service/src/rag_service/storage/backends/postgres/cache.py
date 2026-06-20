"""Postgres-backed EmbeddingCacheStore implementation."""

from __future__ import annotations

from sqlalchemy import select
from sqlalchemy.dialects.postgresql import insert
from sqlalchemy.ext.asyncio import AsyncSession

from rag_service.storage.backends.postgres.orm import EmbeddingCache as EmbeddingCacheORM
from rag_service.storage.base import EmbeddingCacheStore


class PostgresEmbeddingCacheStore(EmbeddingCacheStore):
    def __init__(self, session: AsyncSession) -> None:
        self._session = session

    async def get_many(self, content_hashes: list[str]) -> dict[str, list[float]]:
        if not content_hashes:
            return {}
        result = await self._session.execute(
            select(EmbeddingCacheORM).where(
                EmbeddingCacheORM.content_hash.in_(content_hashes)
            )
        )
        return {
            row.content_hash: list(row.embedding) for row in result.scalars().all()
        }

    async def put_many(self, items: dict[str, list[float]]) -> None:
        if not items:
            return
        rows = [{"content_hash": h, "embedding": e} for h, e in items.items()]
        stmt = insert(EmbeddingCacheORM).values(rows)
        stmt = stmt.on_conflict_do_nothing(index_elements=["content_hash"])
        await self._session.execute(stmt)
        await self._session.flush()
