"""Storage abstractions: backend-agnostic protocols and domain records.

The application and api layers depend only on the ABCs defined here.
Concrete backends (Postgres, MongoDB) live under `storage/backends/`
and are selected at startup by `storage.factory.get_storage()` based
on the `STORAGE_BACKEND` setting.

Domain records (`DocumentRecord`, `ChunkRecord`) are plain dataclasses
with no ORM coupling — backends are responsible for translating to and
from their native representation.
"""

from __future__ import annotations

from abc import ABC, abstractmethod
from contextlib import AbstractAsyncContextManager
from dataclasses import dataclass, field
from datetime import datetime
from enum import IntEnum
from typing import Any
from uuid import UUID


class Classification(IntEnum):
    """Classification levels in increasing-restriction order.

    A viewer with `max_classification = CONFIDENTIAL` can see PUBLIC,
    INTERNAL, and CONFIDENTIAL chunks but not RESTRICTED.
    """

    public = 0
    internal = 1
    confidential = 2
    restricted = 3

    @classmethod
    def parse(cls, value: str) -> Classification:
        try:
            return cls[value.lower()]
        except KeyError as e:
            valid = ", ".join(m.name for m in cls)
            raise ValueError(
                f"Unknown classification '{value}'. Valid: {valid}"
            ) from e


@dataclass(slots=True, frozen=True)
class DocumentScope:
    """Scope attached to a document (and inherited by its chunks).

    `office` and `department` default to the wildcard `"all"`, which
    matches every viewer's office/department at retrieval time —
    useful for bank-wide policies that should reach all staff.
    """

    office: str = "all"
    department: str = "all"
    classification: str = Classification.internal.name
    groups: tuple[str, ...] = ()

    def __post_init__(self) -> None:
        # Validate classification at construction time so misconfigured
        # uploads fail at the API boundary rather than at query time.
        Classification.parse(self.classification)


@dataclass(slots=True, frozen=True)
class ViewerScope:
    """Scope of the user issuing a retrieval or ask query.

    Populated by the API layer from upstream-injected request headers.
    rag-service trusts the gateway to authenticate; it does not validate
    JWTs itself.
    """

    office: str
    department: str
    groups: tuple[str, ...] = ()
    max_classification: str = Classification.internal.name

    def __post_init__(self) -> None:
        Classification.parse(self.max_classification)

    def allowed_classifications(self) -> tuple[str, ...]:
        """Classification names this viewer is allowed to see."""
        ceiling = Classification.parse(self.max_classification)
        return tuple(m.name for m in Classification if m <= ceiling)


@dataclass(slots=True)
class DocumentRecord:
    """Backend-agnostic document representation passed across the storage boundary.

    `markdown_content` is the canonicalised form produced by the
    ingestion parser. Storing it alongside the original bytes lets us
    re-chunk without re-parsing and gives a debuggable "show source"
    view of exactly what the LLM saw.
    """

    id: UUID
    filename: str
    content_type: str | None
    size_bytes: int | None
    sha256: str
    content: bytes
    status: str
    error_message: str | None
    extra: dict[str, Any]
    uploaded_at: datetime
    scope: DocumentScope = field(default_factory=DocumentScope)
    markdown_content: str | None = None


@dataclass(slots=True)
class ChunkRecord:
    """Backend-agnostic chunk representation passed across the storage boundary.

    Each chunk inherits its document's scope at ingestion time so that
    retrieval can pre-filter at the index level without joining back to
    the parent document.
    """

    id: UUID
    document_id: UUID
    content: str
    content_hash: str
    embedding: list[float]
    chunk_index: int
    extra: dict[str, Any] = field(default_factory=dict)
    scope: DocumentScope = field(default_factory=DocumentScope)


@dataclass(slots=True)
class AuditRecord:
    """Per-request audit event written after every /v1/retrieve and /v1/ask.

    Required for banking compliance: every retrieval against the corpus
    must be traceable back to (who asked, what they asked, what they
    got, when, and how long it took). The viewer scope is snapshotted
    at request time so changes to the viewer's profile later don't
    rewrite history.
    """

    id: UUID
    timestamp: datetime
    endpoint: str  # 'retrieve' | 'ask'
    query: str
    viewer_office: str
    viewer_department: str
    viewer_max_classification: str
    viewer_groups: tuple[str, ...]
    chunks_returned: int
    chunk_ids: tuple[UUID, ...]
    document_ids: tuple[UUID, ...]
    top_score: float | None
    latency_ms: int
    extra: dict[str, Any] = field(default_factory=dict)


class DocumentStore(ABC):
    """Document CRUD contract. One per backend."""

    @abstractmethod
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
    ) -> DocumentRecord: ...

    @abstractmethod
    async def get(self, document_id: UUID) -> DocumentRecord | None: ...

    @abstractmethod
    async def find_by_sha256(self, sha256: str) -> DocumentRecord | None: ...

    @abstractmethod
    async def list(self, *, limit: int, offset: int) -> list[DocumentRecord]: ...

    @abstractmethod
    async def update_status(
        self,
        document_id: UUID,
        status: str,
        error_message: str | None = None,
    ) -> None: ...

    @abstractmethod
    async def update_markdown_content(
        self, document_id: UUID, markdown_content: str
    ) -> None: ...

    @abstractmethod
    async def delete(self, document_id: UUID) -> bool: ...


class ChunkStore(ABC):
    """Chunk writes and vector search contract. One per backend."""

    @abstractmethod
    async def upsert_many(self, chunks: list[ChunkRecord]) -> None: ...

    @abstractmethod
    async def search(
        self,
        *,
        query_embedding: list[float],
        top_k: int,
        similarity_threshold: float,
        viewer_scope: ViewerScope,
    ) -> list[tuple[ChunkRecord, float]]:
        """Cosine-similarity search, filtered by the viewer's scope.

        Returns (chunk, score) tuples in similarity-descending order,
        filtered by `score >= similarity_threshold`, capped at `top_k`.
        Score is in [0, 1] where 1.0 = identical direction.

        Backends apply the scope filter at the index level (pgvector
        WHERE clause, Mongo $vectorSearch.filter) so unauthorised
        chunks never appear in the candidate set.
        """

    @abstractmethod
    async def text_search(
        self,
        *,
        query: str,
        top_k: int,
        viewer_scope: ViewerScope,
    ) -> list[tuple[ChunkRecord, float]]:
        """BM25 / full-text search, filtered by the viewer's scope.

        Returns (chunk, score) tuples in score-descending order, capped
        at `top_k`. Scores are not normalised across backends (Postgres
        ts_rank_cd is unbounded; Mongo $search returns a normalised
        textScore) — the hybrid-fusion layer turns both into ranks and
        applies RRF, so absolute score scales do not matter.

        Same scope-filter semantics as `search()`.
        """

    @abstractmethod
    async def delete_by_document(self, document_id: UUID) -> None: ...

    @abstractmethod
    async def count_by_document(self, document_id: UUID) -> int: ...


class EmbeddingCacheStore(ABC):
    """SHA-256 keyed embedding cache contract. One per backend."""

    @abstractmethod
    async def get_many(self, content_hashes: list[str]) -> dict[str, list[float]]: ...

    @abstractmethod
    async def put_many(self, items: dict[str, list[float]]) -> None: ...


class AuditStore(ABC):
    """Append-only audit log of retrieval and ask requests."""

    @abstractmethod
    async def write(self, record: AuditRecord) -> None: ...


class StorageSession(ABC):
    """Scoped storage operations within a transactional boundary.

    Backends with real transactions (Postgres) honour commit()/rollback().
    Backends without (MongoDB, in our current usage) make those no-ops.
    """

    @property
    @abstractmethod
    def documents(self) -> DocumentStore: ...

    @property
    @abstractmethod
    def chunks(self) -> ChunkStore: ...

    @property
    @abstractmethod
    def embedding_cache(self) -> EmbeddingCacheStore: ...

    @property
    @abstractmethod
    def audit(self) -> AuditStore: ...

    @abstractmethod
    async def commit(self) -> None: ...

    @abstractmethod
    async def rollback(self) -> None: ...


class Storage(ABC):
    """Backend facade. Lifetime-singleton; produces request-scoped sessions."""

    @abstractmethod
    async def startup(self) -> None:
        """Initialise connections / pools / clients. Called once at app start."""

    @abstractmethod
    async def shutdown(self) -> None:
        """Cleanly close connections. Called once at app shutdown."""

    @abstractmethod
    def scope(self) -> AbstractAsyncContextManager[StorageSession]:
        """Open a request-scoped StorageSession.

        Use as `async with storage.scope() as session: ...`. Backends
        decide what "scope" means — for Postgres it is a fresh
        AsyncSession; for MongoDB it is a lightweight handle.
        """


__all__ = [
    "AuditRecord",
    "AuditStore",
    "Classification",
    "ChunkRecord",
    "ChunkStore",
    "DocumentRecord",
    "DocumentScope",
    "DocumentStore",
    "EmbeddingCacheStore",
    "Storage",
    "StorageSession",
    "ViewerScope",
]
