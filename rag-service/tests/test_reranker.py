"""Reranker tests — NoOp behaviour, factory dispatch, LLMReranker logic.

No live LLM is exercised; LLMReranker is tested with a stub provider so
we can assert score parsing, ordering, and fail-soft behaviour
deterministically.
"""

from __future__ import annotations

from uuid import uuid4

from rag_service.config import Settings
from rag_service.llm.base import CompletionResult, LLMProvider
from rag_service.reranker.factory import _build, reset_reranker
from rag_service.reranker.llm import LLMReranker
from rag_service.reranker.noop import NoOpReranker
from rag_service.storage.base import ChunkRecord


def _chunk(content: str = "hola") -> ChunkRecord:
    return ChunkRecord(
        id=uuid4(),
        document_id=uuid4(),
        content=content,
        content_hash="0" * 64,
        embedding=[0.0] * 8,
        chunk_index=0,
    )


# ── NoOpReranker ────────────────────────────────────────────────────────


async def test_noop_preserves_order_and_truncates_to_top_k():
    reranker = NoOpReranker()
    candidates = [
        (_chunk("first"), 0.91),
        (_chunk("second"), 0.85),
        (_chunk("third"), 0.71),
    ]
    out = await reranker.rerank(query="anything", candidates=candidates, top_k=2)

    assert len(out) == 2
    assert out[0].chunk.content == "first"
    assert out[1].chunk.content == "second"
    # NoOp surfaces similarity as rerank_score for downstream uniformity.
    assert out[0].rerank_score == 0.91
    assert out[1].similarity_score == 0.85


async def test_noop_empty_input_returns_empty():
    out = await NoOpReranker().rerank(query="q", candidates=[], top_k=5)
    assert out == []


# ── LLMReranker ─────────────────────────────────────────────────────────


class _StubLLM(LLMProvider):
    """Returns a configurable score string for each call."""

    def __init__(self, scores: list[str]) -> None:
        self._scores = list(scores)
        self.calls: list[str] = []

    async def complete(
        self, *, prompt: str, max_tokens: int, temperature: float
    ) -> CompletionResult:
        self.calls.append(prompt)
        text = self._scores.pop(0)
        return CompletionResult(text=text, prompt_tokens=10, response_tokens=2)


async def test_llm_reranker_reorders_by_score():
    # Dense order: A (sim 0.81), B (sim 0.79), C (sim 0.77)
    # LLM scores them: A=4, B=9, C=2 — expected order: B, A, C
    llm = _StubLLM(["4", "9", "2"])
    reranker = LLMReranker(llm=llm)

    candidates = [
        (_chunk("A"), 0.81),
        (_chunk("B"), 0.79),
        (_chunk("C"), 0.77),
    ]
    out = await reranker.rerank(query="q", candidates=candidates, top_k=3)

    assert [r.chunk.content for r in out] == ["B", "A", "C"]
    assert out[0].rerank_score == 9.0


async def test_llm_reranker_truncates_to_top_k():
    llm = _StubLLM(["8", "5", "2"])
    reranker = LLMReranker(llm=llm)
    candidates = [(_chunk(f"c{i}"), 0.8 - i * 0.05) for i in range(3)]
    out = await reranker.rerank(query="q", candidates=candidates, top_k=2)
    assert len(out) == 2


async def test_llm_reranker_falls_back_to_similarity_on_garbage_response():
    # First chunk gets unparseable text; should fall back to its
    # similarity score so it isn't lost entirely.
    llm = _StubLLM(["I don't know", "7"])
    reranker = LLMReranker(llm=llm)

    candidates = [
        (_chunk("A"), 0.91),  # garbage → falls back to 0.91
        (_chunk("B"), 0.20),  # LLM says 7 → rerank_score 7.0
    ]
    out = await reranker.rerank(query="q", candidates=candidates, top_k=2)

    # B's rerank score (7.0) beats A's fallback (0.91)
    assert [r.chunk.content for r in out] == ["B", "A"]


async def test_llm_reranker_parses_float_scores():
    llm = _StubLLM(["8.5", "3.2"])
    reranker = LLMReranker(llm=llm)
    candidates = [(_chunk("A"), 0.5), (_chunk("B"), 0.5)]
    out = await reranker.rerank(query="q", candidates=candidates, top_k=2)
    assert out[0].rerank_score == 8.5
    assert out[1].rerank_score == 3.2


# ── Factory dispatch ────────────────────────────────────────────────────


def test_factory_default_is_noop():
    reset_reranker()
    settings = Settings(rerank_enabled=False)
    reranker = _build(settings)
    assert isinstance(reranker, NoOpReranker)


def test_factory_builds_llm_when_enabled():
    reset_reranker()
    settings = Settings(rerank_enabled=True, rerank_provider="llm")
    reranker = _build(settings)
    assert isinstance(reranker, LLMReranker)


def test_factory_rejects_unknown_provider():
    import pytest

    reset_reranker()
    settings = Settings(rerank_enabled=True, rerank_provider="nonexistent")
    with pytest.raises(ValueError, match="Unknown RERANK_PROVIDER"):
        _build(settings)
