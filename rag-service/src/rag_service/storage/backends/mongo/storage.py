"""MongoStorage: facade composing the three Mongo sub-stores.

Connection model:
  - One `motor.AsyncIOMotorClient` per process, opened in `startup()` and
    closed in `shutdown()`. Motor manages its own connection pool.
  - `scope()` is a no-op context manager that yields a lightweight
    `MongoStorageSession` reusing the shared client. Unlike Postgres,
    there is no per-request transaction in this phase — see commit /
    rollback note below.

Transaction note:
  Atlas is a replica set, so multi-document transactions are technically
  available. We deliberately do not use them in Phase 0b:

    - `$vectorSearch` is incompatible with snapshot read-concern in
      transactions, which makes mixed read/write scopes awkward.
    - Idempotency is provided by other means: `sha256` unique on
      `documents`, `_id == content_hash` on `embedding_cache`, and
      `delete_by_document` + explicit chunk UUIDs on the chunks path.

  `commit()` / `rollback()` are no-ops. If we later need true atomicity
  across an ingestion run, we'll add an optional `with_transaction` flag
  and route only write-only scopes through it.

Index management:
  - The vector search index `chunks_vector_idx` is provisioned out of
    band via `atlas clusters search indexes create --file vector-index.json`.
  - Non-vector indexes (unique on `documents.sha256`, btree on
    `chunks.document_id`) are created idempotently during `startup()`.
"""

from __future__ import annotations

from collections.abc import AsyncIterator
from contextlib import AbstractAsyncContextManager, asynccontextmanager

import certifi
from motor.motor_asyncio import AsyncIOMotorClient, AsyncIOMotorDatabase

from rag_service.config import get_settings
from rag_service.storage.backends.mongo.audit import MongoAuditStore
from rag_service.storage.backends.mongo.cache import MongoEmbeddingCacheStore
from rag_service.storage.backends.mongo.chunks import MongoChunkStore
from rag_service.storage.backends.mongo.documents import MongoDocumentStore
from rag_service.storage.base import (
    AuditStore,
    ChunkStore,
    DocumentStore,
    EmbeddingCacheStore,
    Storage,
    StorageSession,
)


class MongoStorageSession(StorageSession):
    def __init__(
        self,
        db: AsyncIOMotorDatabase,
        vector_index: str,
        text_index: str,
    ) -> None:
        self._documents = MongoDocumentStore(
            collection=db["documents"],
            chunks_collection=db["chunks"],
        )
        self._chunks = MongoChunkStore(
            collection=db["chunks"],
            vector_index=vector_index,
            text_index=text_index,
        )
        self._embedding_cache = MongoEmbeddingCacheStore(
            collection=db["embedding_cache"],
        )
        self._audit = MongoAuditStore(collection=db["audit_log"])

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
        # No-op: see "Transaction note" in module docstring.
        return None

    async def rollback(self) -> None:
        # No-op: see "Transaction note" in module docstring.
        return None


class MongoStorage(Storage):
    def __init__(self) -> None:
        self._client: AsyncIOMotorClient | None = None
        self._db: AsyncIOMotorDatabase | None = None
        self._vector_index: str = ""
        self._text_index: str = ""

    async def startup(self) -> None:
        settings = get_settings()
        if not settings.mongodb_uri:
            raise RuntimeError(
                "STORAGE_BACKEND=mongodb requires MONGODB_URI to be set."
            )

        # `tlsCAFile=certifi.where()` is the canonical fix for the
        # `[SSL: TLSV1_ALERT_INTERNAL_ERROR]` handshake failure that
        # PyMongo hits on macOS (and some Linux distros) when the
        # interpreter's CA bundle is older than the Atlas server cert
        # chain. certifi ships an up-to-date Mozilla bundle.
        self._client = AsyncIOMotorClient(
            settings.mongodb_uri,
            uuidRepresentation="standard",
            tlsCAFile=certifi.where(),
        )
        # Fail fast on misconfiguration: ping the server before serving traffic.
        await self._client.admin.command("ping")

        self._db = self._client[settings.mongodb_database]
        self._vector_index = settings.mongodb_vector_index
        self._text_index = settings.hybrid_text_index

        # Idempotent index creation. The vector index lives in Atlas Search
        # and is managed out of band (vector-index.json).
        await self._db["documents"].create_index("sha256", unique=True)
        await self._db["chunks"].create_index("document_id")
        # Audit-log indexes for "recent events" and per-tenant compliance pulls.
        await self._db["audit_log"].create_index([("timestamp", -1)])
        await self._db["audit_log"].create_index(
            [
                ("viewer.office", 1),
                ("viewer.department", 1),
                ("timestamp", -1),
            ]
        )

    async def shutdown(self) -> None:
        if self._client is not None:
            self._client.close()
            self._client = None
            self._db = None

    def scope(self) -> AbstractAsyncContextManager[StorageSession]:
        return self._scope()

    @asynccontextmanager
    async def _scope(self) -> AsyncIterator[StorageSession]:
        if self._db is None:
            raise RuntimeError(
                "MongoStorage.scope() called before startup(); "
                "ensure lifespan ran."
            )
        yield MongoStorageSession(
            db=self._db,
            vector_index=self._vector_index,
            text_index=self._text_index,
        )
