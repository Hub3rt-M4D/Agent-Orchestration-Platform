"""Vertex AI LLM provider — Gemini 2.5 Flash by default.

Used by the LLM-as-judge reranker. Once /v1/ask is dropped from the
deployed surface this is the only LLM client rag-service holds.

Vertex's GenerativeModel SDK is synchronous; complete() offloads each
call to a worker thread so the reranker's async fan-out is not blocked
on the Python GIL.

Auth via Application Default Credentials, identical to the embeddings
provider — the ADC mount makes both work transparently.
"""

from __future__ import annotations

import asyncio
import os

import vertexai
from vertexai.generative_models import GenerativeModel

from rag_service.exceptions import LLMProviderError
from rag_service.llm.base import CompletionResult, LLMProvider


class VertexLLMProvider(LLMProvider):
    def __init__(
        self,
        *,
        model: str = "gemini-2.5-flash",
    ) -> None:
        project = os.environ.get("GOOGLE_CLOUD_PROJECT")
        if not project:
            raise RuntimeError(
                "GOOGLE_CLOUD_PROJECT is not set — required for VertexLLMProvider"
            )
        vertexai.init(
            project=project,
            location=os.getenv("VERTEX_LOCATION", "us-central1"),
        )
        self._model = GenerativeModel(model)

    async def complete(
        self,
        *,
        prompt: str,
        max_tokens: int,
        temperature: float,
    ) -> CompletionResult:
        try:
            response = await asyncio.to_thread(
                self._model.generate_content,
                prompt,
                generation_config={
                    "temperature": temperature,
                    "max_output_tokens": max_tokens,
                },
            )
        except Exception as e:  # google.api_core.exceptions, network errors, etc.
            raise LLMProviderError(f"Vertex generate request failed: {e}") from e

        usage = getattr(response, "usage_metadata", None)
        return CompletionResult(
            text=(response.text or "").strip(),
            prompt_tokens=int(getattr(usage, "prompt_token_count", 0) or 0),
            response_tokens=int(getattr(usage, "candidates_token_count", 0) or 0),
        )

    async def aclose(self) -> None:
        # GenerativeModel holds no httpx client to close; included to match
        # the OllamaLLMProvider shape so dispose_llm() works uniformly.
        return None
