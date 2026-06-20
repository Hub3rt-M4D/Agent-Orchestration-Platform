"""Tests for the Markdown-aware chunker."""

from __future__ import annotations

from rag_service.ingestion.chunking import chunk_markdown


def test_chunk_markdown_empty_input_returns_empty_list():
    assert chunk_markdown("") == []
    assert chunk_markdown("   \n\n  ") == []


def test_chunk_markdown_attaches_heading_chain():
    md = (
        "# Manual de Crédito\n"
        "\n"
        "Intro paragraph.\n"
        "\n"
        "## Capítulo 4\n"
        "\n"
        "### §4.2.1 Límites\n"
        "\n"
        "El límite diario para transferencias SPEI es 8M MXN."
    )
    chunks = chunk_markdown(md)
    assert len(chunks) >= 1
    # The chunk containing the substantive content should carry the
    # full heading chain back to the top of the document.
    deepest = next(c for c in chunks if "SPEI" in c.content)
    assert deepest.headings[0] == "Manual de Crédito"
    assert "Capítulo 4" in deepest.headings
    assert any("4.2.1" in h for h in deepest.headings)


def test_chunk_markdown_short_section_yields_single_chunk():
    chunks = chunk_markdown("# H\n\nShort content.")
    assert len(chunks) == 1
    assert "Short content" in chunks[0].content
    assert chunks[0].headings == ["H"]


def test_chunk_markdown_no_headings_still_chunks():
    md = "Just plain prose with no headings whatsoever. " * 50
    chunks = chunk_markdown(md)
    assert len(chunks) >= 1
    assert all(c.headings == [] for c in chunks)
