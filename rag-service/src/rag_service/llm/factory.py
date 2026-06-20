"""LLM provider factory.

Module-level singleton (httpx client is expensive to recreate per request).
Currently dispatches only to Ollama; future providers (Gemini, etc.) plug
in here without touching the application layer.
"""

from __future__ import annotations

from rag_service.config import Settings, get_settings
from rag_service.llm.base import LLMProvider
from rag_service.llm.ollama import OllamaLLMProvider

_provider: LLMProvider | None = None


def _build(settings: Settings) -> LLMProvider:
    if settings.llm_provider == "ollama":
        return OllamaLLMProvider(host=settings.ollama_host, model=settings.llm_model)
    if settings.llm_provider == "vertex":
        # Imported lazily so the google-cloud-aiplatform dependency is only
        # loaded when actually selected.
        from rag_service.llm.vertex import VertexLLMProvider

        return VertexLLMProvider(model=settings.llm_model)
    raise ValueError(
        f"Unknown LLM_PROVIDER '{settings.llm_provider}'. "
        f"Supported providers: ollama, vertex"
    )


def get_llm() -> LLMProvider:
    global _provider
    if _provider is None:
        _provider = _build(get_settings())
    return _provider


async def dispose_llm() -> None:
    global _provider
    if _provider is not None and hasattr(_provider, "aclose"):
        await _provider.aclose()
    _provider = None
