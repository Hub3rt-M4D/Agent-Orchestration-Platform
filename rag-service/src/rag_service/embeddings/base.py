"""EmbeddingProvider ABC.

Concrete providers (OllamaEmbeddingProvider, future GeminiEmbeddingProvider,
etc.) implement this interface. The factory dispatches on the
EMBEDDING_PROVIDER env var.
"""

from abc import ABC, abstractmethod


class EmbeddingProvider(ABC):
    @property
    @abstractmethod
    def dimensions(self) -> int:
        """Vector dimension this provider emits."""

    @abstractmethod
    async def embed(self, texts: list[str]) -> list[list[float]]:
        """Embed a batch of texts.

        Returns one vector per input, in the same order. Empty input
        returns an empty list.
        """
