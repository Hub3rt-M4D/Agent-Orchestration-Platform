"""Reranker factory — dispatch on RERANK_ENABLED / RERANK_PROVIDER.

Default behaviour preserves the pre-Phase-3b call path exactly:
RERANK_ENABLED=false yields NoOpReranker, which is a passthrough.
Flipping RERANK_ENABLED=true selects RERANK_PROVIDER (currently "llm",
backed by the same Ollama LLM the answer endpoint uses).

Module-level singleton — the underlying LLM client is expensive to
reinitialise per request.
"""

from __future__ import annotations

from rag_service.config import Settings, get_settings
from rag_service.llm.factory import get_llm
from rag_service.reranker.base import Reranker
from rag_service.reranker.llm import LLMReranker
from rag_service.reranker.noop import NoOpReranker

_reranker: Reranker | None = None


def _build(settings: Settings) -> Reranker:
    if not settings.rerank_enabled:
        return NoOpReranker()
    provider = settings.rerank_provider.lower()
    # Both "llm" and "vertex" use the same LLMReranker; the underlying LLM
    # client (Ollama vs Vertex) is resolved separately via LLM_PROVIDER.
    if provider in ("llm", "vertex"):
        return LLMReranker(llm=get_llm())
    raise ValueError(
        f"Unknown RERANK_PROVIDER '{settings.rerank_provider}'. "
        f"Supported providers: llm, vertex"
    )


def get_reranker() -> Reranker:
    """Process-wide reranker singleton."""
    global _reranker
    if _reranker is None:
        _reranker = _build(get_settings())
    return _reranker


def reset_reranker() -> None:
    """Test/dev helper — forget the cached instance."""
    global _reranker
    _reranker = None
