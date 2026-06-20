"""Configuration via pydantic-settings.

Every knob is environment-driven. Defaults match docker-compose.yml so
the service runs out-of-the-box without a .env file. Use get_settings()
to access — it's cached, so repeated calls return the same instance.
"""

from __future__ import annotations

from functools import lru_cache
from pathlib import Path
from typing import Self

from pydantic import Field, model_validator
from pydantic_settings import BaseSettings, SettingsConfigDict

# Single .env strategy: the project root .env is the only source of truth.
# In Docker compose this file isn't consulted at all (compose injects the vars
# directly via the rag-service service's `environment:` block), but it matters
# for standalone runs (`uvicorn rag_service.main:app` from anywhere).
#
# Resolution: this file lives at <repo>/rag-service/src/rag_service/config.py,
# so the project root is four .parent hops up. A CWD-relative ".env" stays in
# the candidate list so a teammate who really wants a local override can drop
# one alongside the working directory without code changes.
_REPO_ROOT_ENV = Path(__file__).resolve().parent.parent.parent.parent / ".env"


class Settings(BaseSettings):
    model_config = SettingsConfigDict(
        env_file=(str(_REPO_ROOT_ENV), ".env"),
        extra="ignore",
    )

    # ── Database ──────────────────────────────────────────────────────────
    db_host: str = "postgres"
    db_port: int = 5432
    db_name: str = "rag_db"
    db_user: str = "rag"
    db_password: str = "rag"

    # ── Ollama ────────────────────────────────────────────────────────────
    ollama_host: str = "http://ollama:11434"

    # ── Embeddings ────────────────────────────────────────────────────────
    embedding_provider: str = "ollama"
    embedding_model: str = "bge-m3"
    embedding_dimensions: int = Field(default=1024, ge=128, le=8192)
    embedding_batch_size: int = Field(default=32, ge=1, le=512)

    # ── LLM (for /v1/ask) ─────────────────────────────────────────────────
    llm_provider: str = "ollama"
    llm_model: str = "llama3.1:8b"
    llm_temperature: float = Field(default=0.2, ge=0.0, le=2.0)
    llm_max_response_tokens: int = Field(default=512, ge=1, le=8192)

    # ── Chunking ──────────────────────────────────────────────────────────
    chunk_size: int = Field(default=800, ge=64, le=8192)
    chunk_overlap: int = Field(default=100, ge=0, le=2048)

    # ── Retrieval ─────────────────────────────────────────────────────────
    default_top_k: int = Field(default=5, ge=1, le=100)
    default_similarity_threshold: float = Field(default=0.6, ge=0.0, le=1.0)
    max_context_tokens: int = Field(default=2000, ge=128, le=32768)

    # ── Reranker (optional) ───────────────────────────────────────────────
    # When enabled, the chunk store fetches `top_k * candidate_multiplier`
    # candidates and the reranker scores them down to top_k. Default off
    # to preserve the dense-only baseline for backward compatibility.
    rerank_enabled: bool = False
    rerank_provider: str = "llm"  # "llm" (Ollama) | (future) "cross-encoder"
    rerank_candidate_multiplier: int = Field(default=4, ge=1, le=20)

    # ── Hybrid retrieval (optional) ───────────────────────────────────────
    # When enabled, retrieval runs dense vector search AND sparse BM25
    # search in parallel, then combines them via Reciprocal Rank Fusion.
    # Mongo backend: requires the chunks_text_idx Atlas Search BM25 index
    # (see search-text-index.json). Postgres backend: requires Alembic
    # migration 0005 (adds GIN index over to_tsvector(content)).
    hybrid_enabled: bool = False
    hybrid_rrf_k: int = Field(default=60, ge=1, le=1000)
    hybrid_text_index: str = "chunks_text_idx"

    # ── Storage backend ───────────────────────────────────────────────────
    storage_backend: str = "pgvector"  # "pgvector" | "mongodb"

    # ── MongoDB (Atlas Vector Search; used when storage_backend == "mongodb") ─
    mongodb_uri: str = ""
    mongodb_database: str = "rag_db"
    mongodb_vector_index: str = "chunks_vector_idx"

    # ── Gateway origin enforcement ────────────────────────────────────────
    # Shared secret the api-gateway injects as X-Internal-Gateway-Token after
    # it verifies the JWT and sets the X-User-* identity headers. When set,
    # rag-service rejects any /v1/* request that does not carry the matching
    # token — i.e. requests that bypassed the gateway and hit the service
    # directly on the internal network. Left blank for standalone/local runs
    # (enforcement disabled), matching the opt-in pattern used for Eureka.
    gateway_shared_token: str = ""

    @property
    def database_url(self) -> str:
        return (
            f"postgresql+asyncpg://{self.db_user}:{self.db_password}"
            f"@{self.db_host}:{self.db_port}/{self.db_name}"
        )

    @model_validator(mode="after")
    def _validate_chunk_overlap(self) -> Self:
        if self.chunk_overlap >= self.chunk_size:
            raise ValueError(
                f"chunk_overlap ({self.chunk_overlap}) must be less than "
                f"chunk_size ({self.chunk_size})"
            )
        return self


@lru_cache
def get_settings() -> Settings:
    return Settings()
