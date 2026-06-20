"""Embedding provider factory.

Composes the provider chain. The inner provider (OllamaEmbeddingProvider
for now) is a module-level singleton because its httpx client is expensive
to recreate per request. The cache wrapper is request-scoped because it
needs a per-request EmbeddingCacheStore (bound to a transaction in the
Postgres backend; lightweight handle in MongoDB).
"""

from __future__ import annotations

from rag_service.config import Settings, get_settings
from rag_service.embeddings.base import EmbeddingProvider
from rag_service.embeddings.cache import CachedEmbeddingProvider
from rag_service.embeddings.ollama import OllamaEmbeddingProvider
from rag_service.storage.base import EmbeddingCacheStore

_inner_provider: EmbeddingProvider | None = None


def _build_inner_provider(settings: Settings) -> EmbeddingProvider:
    if settings.embedding_provider == "ollama":
        return OllamaEmbeddingProvider(
            host=settings.ollama_host,
            model=settings.embedding_model,
            dimensions=settings.embedding_dimensions,
            batch_size=settings.embedding_batch_size,
        )
    if settings.embedding_provider == "vertex":
        # Imported lazily so the google-cloud-aiplatform dependency is only
        # loaded when actually selected.
        from rag_service.embeddings.vertex import VertexEmbeddingProvider

        return VertexEmbeddingProvider(
            model_name=settings.embedding_model,
            dimensions=settings.embedding_dimensions,
        )
    raise ValueError(
        f"Unknown EMBEDDING_PROVIDER '{settings.embedding_provider}'. "
        f"Supported providers: ollama, vertex"
    )


def get_inner_provider() -> EmbeddingProvider:
    """Lazily-initialised module-level singleton."""
    global _inner_provider
    if _inner_provider is None:
        _inner_provider = _build_inner_provider(get_settings())
    return _inner_provider


def get_embedder(cache: EmbeddingCacheStore) -> EmbeddingProvider:
    """Build a request-scoped EmbeddingProvider with cache + Ollama backend."""
    return CachedEmbeddingProvider(inner=get_inner_provider(), cache=cache)


async def dispose_inner_provider() -> None:
    """Cleanly close the underlying httpx client on shutdown."""
    global _inner_provider
    if _inner_provider is not None and hasattr(_inner_provider, "aclose"):
        await _inner_provider.aclose()
    _inner_provider = None
