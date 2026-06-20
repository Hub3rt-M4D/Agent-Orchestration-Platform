"""Domain exceptions raised by the application layer.

API handlers map these to HTTP responses via register_exception_handlers().
Raising HTTPException directly from application or storage code is not allowed.
"""


class RagServiceError(Exception):
    """Base class for all rag-service domain exceptions."""


class DocumentNotFoundError(RagServiceError):
    pass


class DocumentDuplicateError(RagServiceError):
    """A document with the same SHA-256 already exists."""


class IngestionFailedError(RagServiceError):
    pass


class EmbeddingProviderError(RagServiceError):
    """Raised when an embedding provider call fails."""


class EmbeddingDimensionMismatchError(EmbeddingProviderError):
    """Raised when a provider's emitted dimension doesn't match settings."""


class LLMProviderError(RagServiceError):
    """Raised when an LLM provider call fails."""
