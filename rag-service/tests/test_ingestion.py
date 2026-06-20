"""Unit tests for the ingestion application layer (no DB required)."""

from rag_service.application.ingestion import _sha256_bytes, _sha256_text


def test_sha256_bytes_is_deterministic():
    assert _sha256_bytes(b"hola") == _sha256_bytes(b"hola")
    assert _sha256_bytes(b"hola") != _sha256_bytes(b"hello")


def test_sha256_text_matches_bytes_for_utf8():
    assert _sha256_text("hola") == _sha256_bytes(b"hola")
