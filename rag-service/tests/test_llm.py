"""LLM-layer tests: prompt formatting + provider construction."""

from __future__ import annotations

from uuid import uuid4

from rag_service.domain.models import RetrievedChunk
from rag_service.llm.factory import get_llm
from rag_service.llm.ollama import OllamaLLMProvider
from rag_service.llm.prompt import format_prompt


def _chunk(content: str, score: float = 0.9, idx: int = 0) -> RetrievedChunk:
    return RetrievedChunk(
        chunk_id=uuid4(),
        document_id=uuid4(),
        content=content,
        score=score,
        chunk_index=idx,
    )


def test_format_prompt_includes_query_and_context():
    chunks = [_chunk("Banking is regulated."), _chunk("Compliance is mandatory.", idx=1)]
    prompt = format_prompt("What is banking?", chunks)
    assert "What is banking?" in prompt
    assert "Banking is regulated." in prompt
    assert "Compliance is mandatory." in prompt
    assert "[1]" in prompt
    assert "[2]" in prompt


def test_format_prompt_handles_empty_chunks():
    prompt = format_prompt("anything", [])
    assert "anything" in prompt
    assert "Context:\n\n" in prompt or "Context:" in prompt


def test_factory_returns_ollama_llm_by_default():
    provider = get_llm()
    assert isinstance(provider, OllamaLLMProvider)
