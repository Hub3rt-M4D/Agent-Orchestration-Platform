"""Ollama-backed embedding provider.

Calls Ollama's /api/embed endpoint, which supports batched input. Splits
large inputs into batches of EMBEDDING_BATCH_SIZE to stay within Ollama's
per-request limits. Validates the emitted dimension against the configured
EMBEDDING_DIMENSIONS on every response — fails fast on model swaps.
"""

from __future__ import annotations

import httpx

from rag_service.embeddings.base import EmbeddingProvider
from rag_service.exceptions import EmbeddingDimensionMismatchError, EmbeddingProviderError


class OllamaEmbeddingProvider(EmbeddingProvider):
    def __init__(
        self,
        *,
        host: str,
        model: str,
        dimensions: int,
        batch_size: int,
        timeout: float = 120.0,
    ) -> None:
        self._host = host.rstrip("/")
        self._model = model
        self._dimensions = dimensions
        self._batch_size = batch_size
        self._client = httpx.AsyncClient(base_url=self._host, timeout=timeout)

    @property
    def dimensions(self) -> int:
        return self._dimensions

    async def embed(self, texts: list[str]) -> list[list[float]]:
        if not texts:
            return []

        all_embeddings: list[list[float]] = []
        for start in range(0, len(texts), self._batch_size):
            batch = texts[start : start + self._batch_size]
            all_embeddings.extend(await self._embed_batch(batch))
        return all_embeddings

    async def _embed_batch(self, batch: list[str]) -> list[list[float]]:
        try:
            response = await self._client.post(
                "/api/embed",
                json={"model": self._model, "input": batch},
            )
            response.raise_for_status()
            data = response.json()
        except httpx.HTTPError as e:
            raise EmbeddingProviderError(f"Ollama embed request failed: {e}") from e

        embeddings = data.get("embeddings")
        if not isinstance(embeddings, list) or len(embeddings) != len(batch):
            raise EmbeddingProviderError(
                f"Unexpected Ollama response shape: expected {len(batch)} "
                f"embeddings, got {data!r}"
            )

        for emb in embeddings:
            if len(emb) != self._dimensions:
                raise EmbeddingDimensionMismatchError(
                    f"Model '{self._model}' emitted dimension {len(emb)}, "
                    f"but EMBEDDING_DIMENSIONS is {self._dimensions}. "
                    f"Either change EMBEDDING_DIMENSIONS to match the model "
                    f"and re-run migrations, or use a model that emits "
                    f"{self._dimensions}-dim vectors."
                )

        return embeddings

    async def aclose(self) -> None:
        await self._client.aclose()
