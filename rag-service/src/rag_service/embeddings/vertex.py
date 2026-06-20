"""Vertex AI embeddings provider.

Uses text-multilingual-embedding-002 by default (768-dim, ES+EN) which
matches the Banorte deployment's language mix. Auth via Application
Default Credentials — in dev compose the host's ~/.config/gcloud is
bind-mounted into the container, in Cloud Run later this becomes
Workload Identity automatically.

The Vertex Python SDK is synchronous; embed() offloads each batch to a
worker thread so the async callers (ingestion, retrieval) don't block.
"""

from __future__ import annotations

import asyncio
import os

import vertexai
from vertexai.language_models import TextEmbeddingInput, TextEmbeddingModel

from rag_service.embeddings.base import EmbeddingProvider

# Vertex caps a single get_embeddings() call at 250 inputs.
_VERTEX_MAX_BATCH = 250


class VertexEmbeddingProvider(EmbeddingProvider):
    def __init__(
        self,
        *,
        model_name: str = "text-multilingual-embedding-002",
        dimensions: int = 768,
        task_type: str = "RETRIEVAL_DOCUMENT",
    ) -> None:
        project = os.environ.get("GOOGLE_CLOUD_PROJECT")
        if not project:
            raise RuntimeError(
                "GOOGLE_CLOUD_PROJECT is not set — required for "
                "VertexEmbeddingProvider"
            )
        vertexai.init(
            project=project,
            location=os.getenv("VERTEX_LOCATION", "us-central1"),
        )
        self._model = TextEmbeddingModel.from_pretrained(model_name)
        self._dimensions = dimensions
        self._task_type = task_type

    @property
    def dimensions(self) -> int:
        return self._dimensions

    async def embed(self, texts: list[str]) -> list[list[float]]:
        if not texts:
            return []
        out: list[list[float]] = []
        for batch in _batched(texts, _VERTEX_MAX_BATCH):
            inputs = [
                TextEmbeddingInput(text=t, task_type=self._task_type) for t in batch
            ]
            embeddings = await asyncio.to_thread(
                self._model.get_embeddings,
                inputs,
                output_dimensionality=self._dimensions,
            )
            out.extend(e.values for e in embeddings)
        return out


def _batched(seq: list[str], n: int):
    for i in range(0, len(seq), n):
        yield seq[i : i + n]
