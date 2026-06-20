"""Text and Markdown parsers — near-identity conversion.

Plain text gets wrapped as Markdown (no escaping; chunker is tolerant
of incidental Markdown-ish punctuation). Markdown content passes
through unchanged.
"""

from __future__ import annotations


class TextParser:
    def extract(self, content: bytes) -> str:
        return content.decode("utf-8", errors="replace")


class MarkdownParser:
    def extract(self, content: bytes) -> str:
        return content.decode("utf-8", errors="replace")
