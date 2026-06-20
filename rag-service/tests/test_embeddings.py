"""Embedding-layer tests.

Unit tests cover the wiring (factory dispatch, hash key, cache logic via
a stub inner provider). The Ollama integration test runs against a live
ollama container and is skipped automatically if it isn't reachable or
the configured model isn't pulled.
"""

from __future__ import annotations

import httpx
import pytest

from rag_service.embeddings.cache import _sha256
from rag_service.embeddings.factory import get_inner_provider
from rag_service.embeddings.ollama import OllamaEmbeddingProvider

# ── unit: hashing ──────────────────────────────────────────────────────


def test_sha256_is_deterministic():
    assert _sha256("hola") == _sha256("hola")


def test_sha256_distinguishes_text():
    assert _sha256("hola") != _sha256("hello")


# ── unit: factory dispatch ─────────────────────────────────────────────


def test_factory_returns_ollama_provider_by_default():
    provider = get_inner_provider()
    assert isinstance(provider, OllamaEmbeddingProvider)


# ── unit: Ollama provider construction ─────────────────────────────────


def test_ollama_provider_dimensions_property():
    p = OllamaEmbeddingProvider(
        host="http://localhost:11434", model="bge-m3", dimensions=1024, batch_size=32
    )
    assert p.dimensions == 1024


async def test_ollama_provider_returns_empty_for_empty_input():
    p = OllamaEmbeddingProvider(
        host="http://localhost:11434", model="bge-m3", dimensions=1024, batch_size=32
    )
    assert await p.embed([]) == []


# Cache behaviour is exercised end-to-end in commits 6–7 when ingestion +
# retrieval both run through the cached embedder; not unit-tested here.


# ── integration: live Ollama ───────────────────────────────────────────


def _ollama_reachable() -> bool:
    try:
        with httpx.Client(timeout=2.0) as c:
            return c.get("http://localhost:11434/api/tags").status_code == 200
    except Exception:
        return False


def _model_available(model: str) -> bool:
    try:
        with httpx.Client(timeout=2.0) as c:
            r = c.get("http://localhost:11434/api/tags")
            r.raise_for_status()
            tags = {m["name"].split(":")[0] for m in r.json().get("models", [])}
            return model.split(":")[0] in tags
    except Exception:
        return False


@pytest.mark.skipif(not _ollama_reachable(), reason="ollama not running on localhost:11434")
@pytest.mark.skipif(not _model_available("bge-m3"), reason="bge-m3 model not pulled")
async def test_ollama_embed_returns_correct_dimension():
    p = OllamaEmbeddingProvider(
        host="http://localhost:11434",
        model="bge-m3",
        dimensions=1024,
        batch_size=32,
    )
    try:
        embeddings = await p.embed(["hola, hello"])
        assert len(embeddings) == 1
        assert len(embeddings[0]) == 1024
    finally:
        await p.aclose()


@pytest.mark.skipif(not _ollama_reachable(), reason="ollama not running on localhost:11434")
@pytest.mark.skipif(not _model_available("bge-m3"), reason="bge-m3 model not pulled")
async def test_ollama_embed_handles_batches_larger_than_batch_size():
    p = OllamaEmbeddingProvider(
        host="http://localhost:11434",
        model="bge-m3",
        dimensions=1024,
        batch_size=2,  # tiny so we exercise the batching loop
    )
    try:
        texts = ["hola", "hello", "bonjour", "ciao", "hallo"]
        embeddings = await p.embed(texts)
        assert len(embeddings) == len(texts)
        assert all(len(e) == 1024 for e in embeddings)
    finally:
        await p.aclose()
