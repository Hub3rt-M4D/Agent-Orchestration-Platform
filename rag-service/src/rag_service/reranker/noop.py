"""No-op reranker — preserves the dense-retrieval order.

Used when RERANK_ENABLED=false (the default). Keeps the abstraction
in the call path without adding latency, so swapping to a real
reranker later is a config-only change with no code path differences.
"""

from __future__ import annotations

from rag_service.reranker.base import RankedChunk, Reranker
from rag_service.storage.base import ChunkRecord


class NoOpReranker(Reranker):
    async def rerank(
        self,
        *,
        query: str,
        candidates: list[tuple[ChunkRecord, float]],
        top_k: int,
    ) -> list[RankedChunk]:
        # Already in similarity-descending order from the chunk store;
        # take the top_k and surface the similarity score as the rerank
        # score so downstream consumers have a single field to read.
        return [
            RankedChunk(chunk=chunk, similarity_score=score, rerank_score=score)
            for chunk, score in candidates[:top_k]
        ]
