import pytest
from pydantic import ValidationError

from rag_service.config import Settings, get_settings


def test_default_values():
    settings = Settings()
    assert settings.embedding_dimensions == 1024
    assert settings.embedding_model == "bge-m3"
    assert settings.chunk_size == 800
    assert settings.chunk_overlap == 100
    assert settings.default_top_k == 5
    assert settings.default_similarity_threshold == 0.6
    assert settings.max_context_tokens == 2000
    assert settings.llm_model == "llama3.1:8b"


def test_env_overrides(monkeypatch):
    monkeypatch.setenv("EMBEDDING_DIMENSIONS", "768")
    monkeypatch.setenv("CHUNK_SIZE", "1024")
    monkeypatch.setenv("LLM_MODEL", "qwen2.5:3b")
    settings = Settings()
    assert settings.embedding_dimensions == 768
    assert settings.chunk_size == 1024
    assert settings.llm_model == "qwen2.5:3b"


def test_database_url_property():
    settings = Settings(
        db_host="localhost",
        db_port=5432,
        db_name="test",
        db_user="u",
        db_password="p",
    )
    assert settings.database_url == "postgresql+asyncpg://u:p@localhost:5432/test"


def test_chunk_overlap_must_be_less_than_chunk_size():
    with pytest.raises(ValidationError, match="chunk_overlap"):
        Settings(chunk_size=200, chunk_overlap=200)
    with pytest.raises(ValidationError, match="chunk_overlap"):
        Settings(chunk_size=200, chunk_overlap=300)


def test_get_settings_is_cached():
    a = get_settings()
    b = get_settings()
    assert a is b
