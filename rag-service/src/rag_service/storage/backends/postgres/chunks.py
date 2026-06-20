"""Postgres-backed ChunkStore implementation (pgvector cosine search)."""

from __future__ import annotations

from uuid import UUID

from sqlalchemy import and_, delete, func, literal, or_, select
from sqlalchemy.ext.asyncio import AsyncSession

from rag_service.storage.backends.postgres.orm import Chunk as ChunkORM
from rag_service.storage.base import ChunkRecord, ChunkStore, DocumentScope, ViewerScope


class PostgresChunkStore(ChunkStore):
    def __init__(self, session: AsyncSession) -> None:
        self._session = session

    async def upsert_many(self, chunks: list[ChunkRecord]) -> None:
        if not chunks:
            return
        rows = [
            ChunkORM(
                id=c.id,
                document_id=c.document_id,
                content=c.content,
                content_hash=c.content_hash,
                embedding=c.embedding,
                chunk_index=c.chunk_index,
                extra=dict(c.extra or {}),
                office=c.scope.office,
                department=c.scope.department,
                classification=c.scope.classification,
                groups=list(c.scope.groups),
            )
            for c in chunks
        ]
        self._session.add_all(rows)
        await self._session.flush()

    async def search(
        self,
        *,
        query_embedding: list[float],
        top_k: int,
        similarity_threshold: float,
        viewer_scope: ViewerScope,
    ) -> list[tuple[ChunkRecord, float]]:
        # pgvector's <=> is cosine distance (0 = identical, 2 = opposite).
        # Convert to similarity: 1 - distance.
        distance = ChunkORM.embedding.cosine_distance(query_embedding)

        viewer_groups = list(viewer_scope.groups)
        allowed = list(viewer_scope.allowed_classifications())

        # Group predicate: chunks with no groups are visible to everyone;
        # chunks with groups must overlap the viewer's groups. If the
        # viewer has no groups, only the no-groups case is visible.
        empty_groups = func.cardinality(ChunkORM.groups) == 0
        if viewer_groups:
            group_predicate = or_(empty_groups, ChunkORM.groups.overlap(viewer_groups))
        else:
            group_predicate = empty_groups

        scope_predicate = and_(
            ChunkORM.office.in_([viewer_scope.office, "all"]),
            ChunkORM.department.in_([viewer_scope.department, "all"]),
            ChunkORM.classification.in_(allowed),
            group_predicate,
        )

        result = await self._session.execute(
            select(ChunkORM, (1 - distance).label("score"))
            .where(scope_predicate)
            .where((1 - distance) >= similarity_threshold)
            .order_by(distance)
            .limit(top_k)
        )
        return [(_to_record(row[0]), float(row[1])) for row in result.all()]

    async def text_search(
        self,
        *,
        query: str,
        top_k: int,
        viewer_scope: ViewerScope,
    ) -> list[tuple[ChunkRecord, float]]:
        # Reuse the scope predicate from search() so the multi-tenancy
        # contract is identical across dense and sparse paths.
        viewer_groups = list(viewer_scope.groups)
        allowed = list(viewer_scope.allowed_classifications())
        empty_groups = func.cardinality(ChunkORM.groups) == 0
        if viewer_groups:
            group_predicate = or_(empty_groups, ChunkORM.groups.overlap(viewer_groups))
        else:
            group_predicate = empty_groups
        scope_predicate = and_(
            ChunkORM.office.in_([viewer_scope.office, "all"]),
            ChunkORM.department.in_([viewer_scope.department, "all"]),
            ChunkORM.classification.in_(allowed),
            group_predicate,
        )

        # plainto_tsquery handles natural-language input (no operator
        # syntax expected from end users). 'simple' matches the index
        # configuration set up by migration 0005.
        ts_query = func.plainto_tsquery(literal("simple"), literal(query))
        ts_doc = func.to_tsvector(literal("simple"), ChunkORM.content)
        rank = func.ts_rank_cd(ts_doc, ts_query)

        result = await self._session.execute(
            select(ChunkORM, rank.label("rank"))
            .where(scope_predicate)
            .where(ts_doc.op("@@")(ts_query))
            .order_by(rank.desc())
            .limit(top_k)
        )
        return [(_to_record(row[0]), float(row[1])) for row in result.all()]

    async def delete_by_document(self, document_id: UUID) -> None:
        await self._session.execute(
            delete(ChunkORM).where(ChunkORM.document_id == document_id)
        )
        await self._session.flush()

    async def count_by_document(self, document_id: UUID) -> int:
        result = await self._session.execute(
            select(func.count())
            .select_from(ChunkORM)
            .where(ChunkORM.document_id == document_id)
        )
        return int(result.scalar_one())


def _to_record(row: ChunkORM) -> ChunkRecord:
    return ChunkRecord(
        id=row.id,
        document_id=row.document_id,
        content=row.content,
        content_hash=row.content_hash,
        embedding=list(row.embedding),
        chunk_index=row.chunk_index,
        extra=dict(row.extra or {}),
        scope=DocumentScope(
            office=row.office,
            department=row.department,
            classification=row.classification,
            groups=tuple(row.groups or ()),
        ),
    )
