"""Unit tests for retrieval helpers (no DB required)."""

from rag_service.application.retrieval import estimate_tokens


def test_estimate_tokens_min_one():
    assert estimate_tokens("") == 1
    assert estimate_tokens("a") == 1


def test_estimate_tokens_scales_with_length():
    short = estimate_tokens("hola")
    long = estimate_tokens("hola " * 100)
    assert long > short


def test_estimate_tokens_roughly_chars_over_four():
    text = "x" * 400
    # Allow some tolerance because of the +1 minimum and integer division.
    assert 95 <= estimate_tokens(text) <= 105
