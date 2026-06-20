"""MongoDB-backed ChunkStore implementation (Atlas Vector Search).

`search` issues a single aggregation pipeline against the vector index
created out-of-band via `atlas clusters search indexes create` (see
`rag-service/vector-index.json`). The index name is read from settings
(`mongodb_vector_index`, default `chunks_vector_idx`).

The viewer's scope is translated into a `filter` clause on the
$vectorSearch stage. This is applied during HNSW traversal — not as
a post-filter — so unauthorised chunks never reach the candidate set.
The index definition must include filter fields for every scope field
we filter on (see vector-index.json).

`numCandidates` controls HNSW exploration depth; we use `max(top_k * 10,
100)` as a sensible default. Score is normalised to [0, 1] by Atlas for
cosine similarity, matching the Postgres backend's semantics.
"""

from __future__ import annotations

from typing import Any
from uuid import UUID

from motor.motor_asyncio import AsyncIOMotorCollection

from rag_service.storage.base import (
    ChunkRecord,
    ChunkStore,
    DocumentScope,
    ViewerScope,
)


class MongoChunkStore(ChunkStore):
    def __init__(
        self,
        collection: AsyncIOMotorCollection,
        vector_index: str,
        text_index: str = "chunks_text_idx",
    ) -> None:
        self._collection = collection
        self._vector_index = vector_index
        self._text_index = text_index

    async def upsert_many(self, chunks: list[ChunkRecord]) -> None:
        if not chunks:
            return
        docs = [
            {
                "_id": c.id,
                "document_id": c.document_id,
                "content": c.content,
                "content_hash": c.content_hash,
                "embedding": list(c.embedding),
                "chunk_index": c.chunk_index,
                "extra": dict(c.extra or {}),
                "scope": {
                    "office": c.scope.office,
                    "department": c.scope.department,
                    "classification": c.scope.classification,
                    "groups": list(c.scope.groups),
                    # Denormalised flag: $vectorSearch.filter cannot express
                    # "array is empty" with its restricted operator set (no
                    # $size, no $eq:[]). Store the bool so we can filter
                    # cheaply with $eq:false / $eq:true.
                    "has_groups": bool(c.scope.groups),
                },
            }
            for c in chunks
        ]
        await self._collection.insert_many(docs, ordered=False)

    async def search(
        self,
        *,
        query_embedding: list[float],
        top_k: int,
        similarity_threshold: float,
        viewer_scope: ViewerScope,
    ) -> list[tuple[ChunkRecord, float]]:
        scope_filter = _build_scope_filter(viewer_scope)
        pipeline = [
            {
                "$vectorSearch": {
                    "index": self._vector_index,
                    "path": "embedding",
                    "queryVector": list(query_embedding),
                    "numCandidates": max(top_k * 10, 100),
                    "limit": top_k,
                    "filter": scope_filter,
                }
            },
            {"$addFields": {"score": {"$meta": "vectorSearchScore"}}},
            {"$match": {"score": {"$gte": similarity_threshold}}},
        ]
        results: list[tuple[ChunkRecord, float]] = []
        async for doc in self._collection.aggregate(pipeline):
            score = float(doc.pop("score"))
            results.append((_to_record(doc), score))
        return results

    async def text_search(
        self,
        *,
        query: str,
        top_k: int,
        viewer_scope: ViewerScope,
    ) -> list[tuple[ChunkRecord, float]]:
        # Atlas Search $search with `compound.filter` runs the scope
        # predicates *during* the BM25 scoring, not as a post-filter, so
        # cross-tenant chunks never reach the candidate set. Same
        # multi-tenancy property as the dense path.
        filter_clauses = _build_search_filter(viewer_scope)
        pipeline = [
            {
                "$search": {
                    "index": self._text_index,
                    "compound": {
                        "must": [
                            {"text": {"query": query, "path": "content"}}
                        ],
                        "filter": filter_clauses,
                    },
                }
            },
            {"$limit": top_k},
            {"$addFields": {"score": {"$meta": "searchScore"}}},
        ]
        results: list[tuple[ChunkRecord, float]] = []
        async for doc in self._collection.aggregate(pipeline):
            score = float(doc.pop("score"))
            results.append((_to_record(doc), score))
        return results

    async def delete_by_document(self, document_id: UUID) -> None:
        await self._collection.delete_many({"document_id": document_id})

    async def count_by_document(self, document_id: UUID) -> int:
        return await self._collection.count_documents({"document_id": document_id})


def _build_search_filter(viewer: ViewerScope) -> list[dict[str, Any]]:
    """Translate a ViewerScope into Atlas Search `compound.filter` clauses.

    Differs from `_build_scope_filter` (which targets $vectorSearch.filter)
    because Atlas Search uses a different operator vocabulary —
    `equals`, `in`, `compound` rather than MongoDB query operators.
    """
    classification_clauses: list[dict[str, Any]] = [
        {"equals": {"path": "scope.classification", "value": cls}}
        for cls in viewer.allowed_classifications()
    ]
    office_clauses = [
        {"equals": {"path": "scope.office", "value": v}}
        for v in (viewer.office, "all")
    ]
    department_clauses = [
        {"equals": {"path": "scope.department", "value": v}}
        for v in (viewer.department, "all")
    ]

    # "groups is empty" expressed as scope.has_groups == false; "groups
    # overlaps viewer" expressed as scope.groups equals any viewer group.
    open_to_scope = {"equals": {"path": "scope.has_groups", "value": False}}
    if viewer.groups:
        group_options: list[dict[str, Any]] = [open_to_scope] + [
            {"equals": {"path": "scope.groups", "value": g}}
            for g in viewer.groups
        ]
        group_clause = {"compound": {"should": group_options, "minimumShouldMatch": 1}}
    else:
        group_clause = open_to_scope

    return [
        {"compound": {"should": office_clauses, "minimumShouldMatch": 1}},
        {"compound": {"should": department_clauses, "minimumShouldMatch": 1}},
        {"compound": {"should": classification_clauses, "minimumShouldMatch": 1}},
        group_clause,
    ]


def _build_scope_filter(viewer: ViewerScope) -> dict[str, Any]:
    """Translate a ViewerScope into a $vectorSearch.filter clause.

    Mirrors the Postgres backend's WHERE predicate:
      - office, department: match viewer or wildcard "all"
      - classification: within viewer's allowed levels
      - groups: empty OR overlap viewer's groups

    Atlas Vector Search's `filter` accepts only a restricted operator
    set with scalar arguments: $gt, $gte, $lt, $lte, $eq, $ne, $in,
    $nin, $exists, $not, $or, $and, $nor. Neither `$size` nor `$eq:[]`
    work for "array is empty", so each chunk stores a denormalised
    `scope.has_groups: bool` flag (see upsert_many). The filter checks
    that boolean instead.
    """
    open_to_scope: dict[str, Any] = {"scope.has_groups": {"$eq": False}}
    if viewer.groups:
        group_clause: dict[str, Any] = {
            "$or": [
                open_to_scope,
                {"scope.groups": {"$in": list(viewer.groups)}},
            ]
        }
    else:
        group_clause = open_to_scope

    return {
        "$and": [
            {"scope.office": {"$in": [viewer.office, "all"]}},
            {"scope.department": {"$in": [viewer.department, "all"]}},
            {
                "scope.classification": {
                    "$in": list(viewer.allowed_classifications())
                }
            },
            group_clause,
        ]
    }


def _to_record(doc: dict[str, Any]) -> ChunkRecord:
    raw_scope = doc.get("scope") or {}
    return ChunkRecord(
        id=doc["_id"],
        document_id=doc["document_id"],
        content=doc["content"],
        content_hash=doc["content_hash"],
        embedding=list(doc["embedding"]),
        chunk_index=doc["chunk_index"],
        extra=dict(doc.get("extra") or {}),
        scope=DocumentScope(
            office=raw_scope.get("office", "all"),
            department=raw_scope.get("department", "all"),
            classification=raw_scope.get("classification", "internal"),
            groups=tuple(raw_scope.get("groups") or ()),
        ),
    )
