"""Pydantic models for the rag-service public API.

Models live at boundaries (HTTP requests/responses, persistence DTOs).
Internal data flow may use plain dataclasses or named tuples if clearer.

No scope/tenant/RBAC fields in this sprint — the security team will
add them in the integration sprint via an additive Alembic migration.
"""

from __future__ import annotations

from datetime import datetime
from enum import StrEnum
from typing import Any
from uuid import UUID

from pydantic import BaseModel, ConfigDict, Field, field_validator

from rag_service.storage.base import Classification, DocumentScope


class DocumentStatusEnum(StrEnum):
    queued = "queued"
    processing = "processing"
    ready = "ready"
    failed = "failed"


class DocumentScopeModel(BaseModel):
    """Scope attached to a document at ingestion.

    Required on every upload (Phase 1, Option B): the gateway populates
    these fields from the uploader's identity context before forwarding
    to rag-service. Defaults are deliberately absent — a missing scope
    is a 422 at the API boundary, not a silent fallback.
    """

    office: str = Field(min_length=1, max_length=64)
    department: str = Field(min_length=1, max_length=64)
    classification: str = Field(min_length=1, max_length=32)
    groups: list[str] = Field(default_factory=list)

    @field_validator("classification")
    @classmethod
    def _validate_classification(cls, v: str) -> str:
        Classification.parse(v)  # raises ValueError on unknown
        return v.lower()

    def to_domain(self) -> DocumentScope:
        return DocumentScope(
            office=self.office,
            department=self.department,
            classification=self.classification,
            groups=tuple(self.groups),
        )


class Document(BaseModel):
    """A source document persisted in rag-service."""

    model_config = ConfigDict(from_attributes=True)

    id: UUID
    filename: str
    content_type: str | None = None
    size_bytes: int | None = None
    sha256: str
    status: DocumentStatusEnum
    error_message: str | None = None
    extra: dict[str, Any] = Field(default_factory=dict)
    uploaded_at: datetime


class DocumentStatus(BaseModel):
    """Lightweight status response for GET /v1/documents/{id}."""

    id: UUID
    status: DocumentStatusEnum
    filename: str | None = None
    chunks_count: int | None = None
    error_message: str | None = None


class IngestRequest(BaseModel):
    """JSON+base64 ingestion payload (alternative to multipart upload)."""

    filename: str = Field(min_length=1, max_length=512)
    content_base64: str = Field(min_length=1)
    content_type: str | None = None
    scope: DocumentScopeModel
    extra: dict[str, Any] = Field(default_factory=dict)


class IngestResponse(BaseModel):
    document_id: UUID
    status: DocumentStatusEnum


class RetrievedChunk(BaseModel):
    chunk_id: UUID
    document_id: UUID
    content: str
    score: float
    chunk_index: int
    extra: dict[str, Any] = Field(default_factory=dict)


class TokenUsage(BaseModel):
    """Token consumption breakdown used in /v1/retrieve and /v1/ask responses."""

    embedding_tokens: int = 0
    prompt_tokens: int = 0
    response_tokens: int = 0
    total_tokens: int = 0


class RetrieveRequest(BaseModel):
    """Request for POST /v1/retrieve.

    Fields with default=None fall back to the service-wide settings
    when not provided.
    """

    query: str = Field(min_length=1, max_length=8192)
    top_k: int | None = Field(default=None, ge=1, le=100)
    similarity_threshold: float | None = Field(default=None, ge=0.0, le=1.0)
    max_context_tokens: int | None = Field(default=None, ge=128, le=32768)


class RetrieveResult(BaseModel):
    chunks: list[RetrievedChunk]
    chunks_returned: int
    context_tokens: int
    embedding_tokens: int


class AskRequest(BaseModel):
    """Request for POST /v1/ask — retrieval + LLM answer."""

    query: str = Field(min_length=1, max_length=8192)
    top_k: int | None = Field(default=None, ge=1, le=100)
    similarity_threshold: float | None = Field(default=None, ge=0.0, le=1.0)
    max_context_tokens: int | None = Field(default=None, ge=128, le=32768)
    max_response_tokens: int | None = Field(default=None, ge=1, le=8192)
    temperature: float | None = Field(default=None, ge=0.0, le=2.0)


class AskResponse(BaseModel):
    answer: str
    cited_chunks: list[RetrievedChunk]
    token_usage: TokenUsage
