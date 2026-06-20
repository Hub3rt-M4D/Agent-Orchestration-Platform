"""PostgresStorage: facade composing the three Postgres sub-stores.

PostgresStorage owns the engine/session-factory lifecycle. Each call to
`scope()` opens a fresh `AsyncSession`, binds the three sub-stores to it,
and yields a `PostgresStorageSession`. `commit()` / `rollback()` on the
returned session delegate to the underlying SQLAlchemy session, giving
callers explicit transaction control.
"""

from __future__ import annotations

from collections.abc import AsyncIterator
from contextlib import AbstractAsyncContextManager, asynccontextmanager

from sqlalchemy import text
from sqlalchemy.ext.asyncio import AsyncSession

from rag_service.storage.backends.postgres.audit import PostgresAuditStore
from rag_service.storage.backends.postgres.cache import PostgresEmbeddingCacheStore
from rag_service.storage.backends.postgres.chunks import PostgresChunkStore
from rag_service.storage.backends.postgres.documents import PostgresDocumentStore
from rag_service.storage.backends.postgres.session import (
    dispose_engine,
    get_engine,
    get_session_factory,
)
from rag_service.storage.base import (
    AuditStore,
    ChunkStore,
    DocumentStore,
    EmbeddingCacheStore,
    Storage,
    StorageSession,
)


class PostgresStorageSession(StorageSession):
    def __init__(self, session: AsyncSession) -> None:
        self._session = session
        self._documents = PostgresDocumentStore(session)
        self._chunks = PostgresChunkStore(session)
        self._embedding_cache = PostgresEmbeddingCacheStore(session)
        self._audit = PostgresAuditStore(session)

    @property
    def documents(self) -> DocumentStore:
        return self._documents

    @property
    def chunks(self) -> ChunkStore:
        return self._chunks

    @property
    def embedding_cache(self) -> EmbeddingCacheStore:
        return self._embedding_cache

    @property
    def audit(self) -> AuditStore:
        return self._audit

    async def commit(self) -> None:
        await self._session.commit()

    async def rollback(self) -> None:
        await self._session.rollback()


class PostgresStorage(Storage):
    async def startup(self) -> None:
        # Fail fast: open a connection and run a trivial query so an
        # unreachable database or missing schema surfaces at startup with a
        # clear error, instead of as an opaque 500 on the first request.
        # (Mirrors the MongoDB backend's startup ping.)
        engine = get_engine()
        async with engine.connect() as conn:
            await conn.execute(text("SELECT 1"))

    async def shutdown(self) -> None:
        await dispose_engine()

    def scope(self) -> AbstractAsyncContextManager[StorageSession]:
        return self._scope()

    @asynccontextmanager
    async def _scope(self) -> AsyncIterator[StorageSession]:
        factory = get_session_factory()
        async with factory() as sa_session:
            yield PostgresStorageSession(sa_session)
