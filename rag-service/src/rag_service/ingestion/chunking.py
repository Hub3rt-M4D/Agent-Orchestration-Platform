"""Markdown-aware chunking with heading-chain metadata.

Two-stage split:

  1. `MarkdownHeaderTextSplitter` cuts the document on `#`, `##`, `###`
     boundaries, preserving the heading hierarchy in each section's
     metadata.
  2. `RecursiveCharacterTextSplitter` further splits any oversized
     section into ~chunk_size pieces, inheriting the heading chain.

Output is a flat list of `Chunk` objects, each carrying its full
heading breadcrumb (e.g. `["Manual de Crédito", "§4.2.1 Límites"]`).
Citations downstream can render the breadcrumb instead of opaque
chunk IDs.
"""

from __future__ import annotations

from dataclasses import dataclass, field

from langchain_text_splitters import (
    MarkdownHeaderTextSplitter,
    RecursiveCharacterTextSplitter,
)

from rag_service.config import get_settings

_HEADERS_TO_SPLIT_ON = [
    ("#", "h1"),
    ("##", "h2"),
    ("###", "h3"),
    ("####", "h4"),
]


@dataclass(slots=True)
class Chunk:
    """A chunkable unit with its heading provenance."""

    content: str
    headings: list[str] = field(default_factory=list)


def chunk_markdown(markdown: str) -> list[Chunk]:
    """Split canonical Markdown into Chunks with heading-chain metadata.

    Empty input yields an empty list; the caller decides whether that's
    an error or a no-op.
    """
    if not markdown.strip():
        return []

    settings = get_settings()
    header_splitter = MarkdownHeaderTextSplitter(
        headers_to_split_on=_HEADERS_TO_SPLIT_ON,
        strip_headers=False,
    )
    sections = header_splitter.split_text(markdown)

    char_splitter = RecursiveCharacterTextSplitter(
        chunk_size=settings.chunk_size,
        chunk_overlap=settings.chunk_overlap,
    )

    out: list[Chunk] = []
    for section in sections:
        headings = _headings_from_metadata(section.metadata)
        pieces = char_splitter.split_text(section.page_content)
        for piece in pieces:
            piece = piece.strip()
            if piece:
                out.append(Chunk(content=piece, headings=headings))
    return out


def _headings_from_metadata(meta: dict[str, str]) -> list[str]:
    """Pull h1..h4 from MarkdownHeaderTextSplitter's metadata in order."""
    return [meta[key] for key in ("h1", "h2", "h3", "h4") if key in meta]
