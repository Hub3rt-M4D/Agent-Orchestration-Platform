"""Retrieval orchestration: embed → search → fuse (optional) → rerank → cap.

Stages:
  1. Embed the query (cached via embedding_cache).
  2. Vector search the chunk store, filtered by viewer scope at the
     index level. When the reranker is enabled, fetch
     `top_k * RERANK_CANDIDATE_MULTIPLIER` candidates so the reranker
     has a real pool. Otherwise fetch `top_k`.
  3. (Optional, HYBRID_ENABLED) Run a parallel BM25 sparse search with
     the same scope filter, then fuse dense + sparse via Reciprocal
     Rank Fusion. Mongo backend uses Atlas Search's $search stage;
     Postgres uses ts_rank_cd over a GIN index. Fusion is in Python so
     the implementation is identical across backends.
  4. Rerank the candidates with a {NoOp, LLM, future cross-encoder}
     reranker. NoOp is the default and is a true passthrough.
  5. Walk the reranked list in score order, accumulating chunks until
     `top_k` is reached OR `max_context_tokens` would be exceeded.
     Always keep the first chunk even if it blows the budget.
"""

from __future__ import annotations

import asyncio

from rag_service.application.hybrid import reciprocal_rank_fusion
from rag_service.config import get_settings
from rag_service.domain.models import RetrievedChunk, RetrieveResult
from rag_service.embeddings.factory import get_embedder
from rag_service.reranker.factory import get_reranker
from rag_service.storage.base import ChunkRecord, StorageSession, ViewerScope


async def retrieve(
    *,
    session: StorageSession,
    query: str,
    top_k: int,
    similarity_threshold: float,
    max_context_tokens: int,
    viewer_scope: ViewerScope,
) -> RetrieveResult:
    settings = get_settings()
    embedder = get_embedder(session.embedding_cache)
    query_embedding = (await embedder.embed([query]))[0]
    embedding_tokens = estimate_tokens(query)

    # Candidate pool size grows when the reranker is enabled so it has
    # a real selection to demote from.
    candidate_count = top_k
    if settings.rerank_enabled:
        candidate_count = top_k * settings.rerank_candidate_multiplier

    matches = await _gather_candidates(
        session=session,
        query=query,
        query_embedding=query_embedding,
        candidate_count=candidate_count,
        similarity_threshold=similarity_threshold,
        viewer_scope=viewer_scope,
        hybrid_enabled=settings.hybrid_enabled,
        hybrid_rrf_k=settings.hybrid_rrf_k,
    )

    reranker = get_reranker()
    ranked = await reranker.rerank(query=query, candidates=matches, top_k=top_k)

    selected: list[RetrievedChunk] = []
    cumulative = 0
    for ranked_chunk in ranked:
        chunk_tokens = estimate_tokens(ranked_chunk.chunk.content)
        if selected and cumulative + chunk_tokens > max_context_tokens:
            break
        selected.append(_to_retrieved_chunk(ranked_chunk.chunk, ranked_chunk.rerank_score))
        cumulative += chunk_tokens

    return RetrieveResult(
        chunks=selected,
        chunks_returned=len(selected),
        context_tokens=cumulative,
        embedding_tokens=embedding_tokens,
    )


async def _gather_candidates(
    *,
    session: StorageSession,
    query: str,
    query_embedding: list[float],
    candidate_count: int,
    similarity_threshold: float,
    viewer_scope: ViewerScope,
    hybrid_enabled: bool,
    hybrid_rrf_k: int,
) -> list[tuple[ChunkRecord, float]]:
    """Run vector search alone or fuse it with sparse BM25 via RRF."""
    dense_task = session.chunks.search(
        query_embedding=query_embedding,
        top_k=candidate_count,
        similarity_threshold=similarity_threshold,
        viewer_scope=viewer_scope,
    )
    if not hybrid_enabled:
        return await dense_task

    sparse_task = session.chunks.text_search(
        query=query,
        top_k=candidate_count,
        viewer_scope=viewer_scope,
    )
    dense, sparse = await asyncio.gather(dense_task, sparse_task)
    return reciprocal_rank_fusion(dense=dense, sparse=sparse, k=hybrid_rrf_k)


def estimate_tokens(text: str) -> int:
    """Rough token estimate (1 token ~ 4 chars).

    Good enough for budget control. We deliberately avoid pulling in a
    real tokenizer (tiktoken / HF) for the demo — exact accuracy matters
    less than predictable cross-model behaviour.
    """
    return max(1, len(text) // 4)


def _to_retrieved_chunk(chunk: ChunkRecord, score: float) -> RetrievedChunk:
    return RetrievedChunk(
        chunk_id=chunk.id,
        document_id=chunk.document_id,
        content=chunk.content,
        score=score,
        chunk_index=chunk.chunk_index,
        extra=dict(chunk.extra or {}),
    )
