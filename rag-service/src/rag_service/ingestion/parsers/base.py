"""Parser protocol — every per-format parser implements this shape.

A parser takes raw bytes and returns canonical Markdown. The Markdown
preserves whatever structural information the source format gives us
(headings for DOCX, sheet/row identity for XLSX, etc.) so that the
downstream Markdown-aware chunker can split on semantic boundaries.
"""

from __future__ import annotations

from typing import Protocol


class Parser(Protocol):
    """Convert raw bytes of a known format into canonical Markdown."""

    def extract(self, content: bytes) -> str: ...
