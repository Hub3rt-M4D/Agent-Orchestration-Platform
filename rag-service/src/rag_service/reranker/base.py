"""Reranker protocol — concrete implementations score (query, chunk) pairs.

Each implementation takes the query plus a candidate list (already
dense-retrieved) and returns the same chunks reordered by precision
score, optionally truncated to top_k. Scores are implementation-defined
in absolute terms but always monotonic — higher is more relevant.
"""

from __future__ import annotations

from abc import ABC, abstractmethod
from dataclasses import dataclass

from rag_service.storage.base import ChunkRecord


@dataclass(slots=True)
class RankedChunk:
    """A chunk with both its original similarity score and the rerank score."""

    chunk: ChunkRecord
    similarity_score: float
    rerank_score: float


class Reranker(ABC):
    @abstractmethod
    async def rerank(
        self,
        *,
        query: str,
        candidates: list[tuple[ChunkRecord, float]],
        top_k: int,
    ) -> list[RankedChunk]:
        """Score and reorder. `candidates` is `(chunk, similarity_score)`.

        Returns at most `top_k` chunks, ordered by `rerank_score`
        descending. Implementations must be deterministic for identical
        inputs to keep tests stable.
        """
