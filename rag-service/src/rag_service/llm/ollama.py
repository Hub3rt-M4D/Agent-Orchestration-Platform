"""Ollama-backed LLM provider.

Calls Ollama's /api/generate endpoint with stream=false, returning the
full response in one shot. Ollama on CPU can take 10-60s+ for a few
hundred tokens, so the client uses a generous timeout.
"""

from __future__ import annotations

import httpx

from rag_service.exceptions import LLMProviderError
from rag_service.llm.base import CompletionResult, LLMProvider


class OllamaLLMProvider(LLMProvider):
    def __init__(
        self,
        *,
        host: str,
        model: str,
        timeout: float = 300.0,
    ) -> None:
        self._host = host.rstrip("/")
        self._model = model
        self._client = httpx.AsyncClient(base_url=self._host, timeout=timeout)

    async def complete(
        self,
        *,
        prompt: str,
        max_tokens: int,
        temperature: float,
    ) -> CompletionResult:
        try:
            response = await self._client.post(
                "/api/generate",
                json={
                    "model": self._model,
                    "prompt": prompt,
                    "stream": False,
                    "options": {
                        "temperature": temperature,
                        "num_predict": max_tokens,
                    },
                },
            )
            response.raise_for_status()
            data = response.json()
        except httpx.HTTPError as e:
            raise LLMProviderError(f"Ollama generate request failed: {e}") from e

        text = data.get("response")
        if not isinstance(text, str):
            raise LLMProviderError(f"Unexpected Ollama response shape: {data!r}")

        return CompletionResult(
            text=text.strip(),
            prompt_tokens=int(data.get("prompt_eval_count", 0)),
            response_tokens=int(data.get("eval_count", 0)),
        )

    async def aclose(self) -> None:
        await self._client.aclose()
