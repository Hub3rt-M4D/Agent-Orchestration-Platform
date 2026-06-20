"""Tests for magic-byte format detection."""

from __future__ import annotations

from rag_service.ingestion.detection import DetectedFormat, detect_format


def test_detect_pdf_by_magic_bytes():
    content = b"%PDF-1.7\n%fake but signature-valid\n"
    assert detect_format(content) is DetectedFormat.pdf


def test_detect_text_plain():
    content = b"Hola, this is just plain UTF-8 text.\nLine two."
    assert detect_format(content) is DetectedFormat.text


def test_detect_markdown_by_filename():
    content = b"# Heading\n\nParagraph"
    assert detect_format(content, filename="notes.md") is DetectedFormat.markdown
    assert detect_format(content) is DetectedFormat.text  # without filename


def test_detect_rejects_binary_garbage():
    content = bytes(range(256)) * 10  # full byte spectrum, definitely not text
    assert detect_format(content) is None


def test_detect_rejects_empty_input():
    assert detect_format(b"") is None


def test_detect_rejects_unknown_with_magic_bytes():
    # Real ELF binary magic — not in our allowlist
    content = b"\x7fELF\x02\x01\x01\x00" + b"\x00" * 100
    assert detect_format(content) is None
