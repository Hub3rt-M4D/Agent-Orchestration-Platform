"""Reciprocal Rank Fusion for hybrid retrieval.

RRF turns two ranked candidate lists (dense vector and sparse BM25)
into one combined list without depending on either backend's absolute
score scale. The fused score for a chunk that appears at rank `r` in a
list is `1 / (k + r)`; appearing in both lists adds the two
contributions.

`k` is the standard RRF smoothing constant (default 60, the value used
in the original 2009 paper). Higher k = flatter contribution curve
(later ranks still meaningful); lower k = sharper preference for top
ranks.

We deliberately fuse on the chunk identity (chunk_id) rather than on
content hash, so the same chunk appearing in both lists is recognised
correctly even if the surrounding text varies by whitespace.
"""

from __future__ import annotations

from rag_service.storage.base import ChunkRecord


def reciprocal_rank_fusion(
    *,
    dense: list[tuple[ChunkRecord, float]],
    sparse: list[tuple[ChunkRecord, float]],
    k: int,
) -> list[tuple[ChunkRecord, float]]:
    """Fuse two ranked lists via RRF.

    `dense` and `sparse` are each in score-descending order; their
    absolute scores are ignored — only the rank within each list
    matters. Returns a fused list, score-descending, with duplicate
    chunks (present in both inputs) appearing once with summed scores.
    """
    fused_scores: dict[str, float] = {}
    chunks_by_id: dict[str, ChunkRecord] = {}

    for rank, (chunk, _score) in enumerate(dense, start=1):
        key = str(chunk.id)
        chunks_by_id[key] = chunk
        fused_scores[key] = fused_scores.get(key, 0.0) + 1.0 / (k + rank)

    for rank, (chunk, _score) in enumerate(sparse, start=1):
        key = str(chunk.id)
        chunks_by_id.setdefault(key, chunk)
        fused_scores[key] = fused_scores.get(key, 0.0) + 1.0 / (k + rank)

    ordered = sorted(fused_scores.items(), key=lambda kv: kv[1], reverse=True)
    return [(chunks_by_id[key], score) for key, score in ordered]
