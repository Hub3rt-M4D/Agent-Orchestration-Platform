"""LLM-as-judge reranker.

Calls the configured LLM with a fixed scoring prompt for each candidate
chunk, parses a 0-10 score out of the response, and uses that score
for the rerank ordering.

This is **production-honest but not production-ideal**. A dedicated
cross-encoder (bge-reranker-v2-m3, mxbai-rerank-large, etc.) is faster
and more accurate per-token. The LLM-as-judge approach is used here
because it works against the existing Ollama deployment without adding
sentence-transformers / torch as dependencies. Swapping in a real
cross-encoder is a one-class replacement — implement `Reranker` and
flip the factory.

Failure handling is generous on purpose: if the LLM returns text that
doesn't parse to a number, the candidate falls back to its dense
similarity score so a flaky judge never drops a relevant chunk
entirely.
"""

from __future__ import annotations

import asyncio
import logging
import re

from rag_service.llm.base import LLMProvider
from rag_service.reranker.base import RankedChunk, Reranker
from rag_service.storage.base import ChunkRecord

logger = logging.getLogger(__name__)

_SCORE_RE = re.compile(r"-?\d+(?:\.\d+)?")

_PROMPT_TEMPLATE = """You are a strict relevance judge. Score how well the \
passage answers the query, on a scale of 0 to 10. Reply with ONLY the \
number, nothing else.

Query: {query}

Passage: {passage}

Score (0-10):"""


class LLMReranker(Reranker):
    def __init__(
        self,
        *,
        llm: LLMProvider,
        max_response_tokens: int = 8,
        temperature: float = 0.0,
    ) -> None:
        self._llm = llm
        self._max_response_tokens = max_response_tokens
        self._temperature = temperature

    async def rerank(
        self,
        *,
        query: str,
        candidates: list[tuple[ChunkRecord, float]],
        top_k: int,
    ) -> list[RankedChunk]:
        if not candidates:
            return []

        # Score every candidate concurrently — Ollama's per-call latency
        # makes serial scoring untenable above ~10 candidates.
        scores = await asyncio.gather(
            *(self._score(query, c.content) for c, _ in candidates),
            return_exceptions=False,
        )

        ranked = [
            RankedChunk(
                chunk=c,
                similarity_score=sim,
                rerank_score=score if score is not None else sim,
            )
            for (c, sim), score in zip(candidates, scores, strict=True)
        ]
        ranked.sort(key=lambda r: r.rerank_score, reverse=True)
        return ranked[:top_k]

    async def _score(self, query: str, passage: str) -> float | None:
        prompt = _PROMPT_TEMPLATE.format(query=query, passage=passage)
        try:
            completion = await self._llm.complete(
                prompt=prompt,
                max_tokens=self._max_response_tokens,
                temperature=self._temperature,
            )
        except Exception:  # noqa: BLE001 — fail-soft per chunk
            logger.warning("rerank: LLM call failed; falling back to similarity")
            return None

        match = _SCORE_RE.search(completion.text)
        if match is None:
            logger.debug("rerank: could not parse score from %r", completion.text)
            return None
        try:
            return float(match.group(0))
        except ValueError:
            return None
