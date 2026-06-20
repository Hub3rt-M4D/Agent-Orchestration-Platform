"""SHA-256-keyed embedding cache wrapper.

Wraps any EmbeddingProvider. On embed():
  1. Hash each input text with SHA-256.
  2. Look up hashes in the EmbeddingCacheStore (one DB round-trip).
  3. Forward only the cache misses to the inner provider.
  4. Persist the new (hash, vector) pairs and return all results in input order.

Saves token spend (or local compute) on duplicate text — common when the same
chunk recurs across documents (boilerplate footers, repeated paragraphs, etc.).
"""

from __future__ import annotations

import hashlib

from rag_service.embeddings.base import EmbeddingProvider
from rag_service.storage.base import EmbeddingCacheStore


class CachedEmbeddingProvider(EmbeddingProvider):
    def __init__(
        self,
        *,
        inner: EmbeddingProvider,
        cache: EmbeddingCacheStore,
    ) -> None:
        self._inner = inner
        self._cache = cache

    @property
    def dimensions(self) -> int:
        return self._inner.dimensions

    async def embed(self, texts: list[str]) -> list[list[float]]:
        if not texts:
            return []

        hashes = [_sha256(t) for t in texts]
        cached = await self._cache.get_many(list(set(hashes)))

        # Identify positions and texts that need fresh embedding.
        # Dedup by hash so we don't compute the same vector twice in one batch.
        seen_hashes: set[str] = set()
        missing_indexes: list[int] = []
        missing_texts: list[str] = []
        for i, (h, t) in enumerate(zip(hashes, texts, strict=True)):
            if h in cached or h in seen_hashes:
                continue
            seen_hashes.add(h)
            missing_indexes.append(i)
            missing_texts.append(t)

        if missing_texts:
            new_vectors = await self._inner.embed(missing_texts)
            new_items = {
                hashes[idx]: vec
                for idx, vec in zip(missing_indexes, new_vectors, strict=True)
            }
            await self._cache.put_many(new_items)
            cached.update(new_items)

        return [cached[h] for h in hashes]


def _sha256(text: str) -> str:
    return hashlib.sha256(text.encode("utf-8")).hexdigest()
