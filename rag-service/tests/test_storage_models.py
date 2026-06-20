"""Smoke tests for SQLAlchemy ORM models. No database connection required."""

from rag_service.storage.backends.postgres.orm import (
    Base,
    Chunk,
    Document,
    EmbeddingCache,
)


def test_documents_table_name():
    assert Document.__tablename__ == "documents"


def test_chunks_table_name():
    assert Chunk.__tablename__ == "chunks"


def test_embedding_cache_table_name():
    assert EmbeddingCache.__tablename__ == "embedding_cache"


def test_all_tables_registered_with_base_metadata():
    table_names = set(Base.metadata.tables.keys())
    assert table_names == {"documents", "chunks", "embedding_cache", "audit_log"}


def test_chunk_has_foreign_key_to_document():
    fks = [fk for col in Chunk.__table__.columns for fk in col.foreign_keys]
    assert any(fk.column.table.name == "documents" for fk in fks)


def test_document_sha256_unique_constraint():
    constraints = {c.name for c in Document.__table__.constraints}
    assert "documents_sha256_key" in constraints
