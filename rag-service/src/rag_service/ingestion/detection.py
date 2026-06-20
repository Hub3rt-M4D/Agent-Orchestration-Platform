"""Magic-byte format detection with an explicit allowlist.

Uploads are validated by content, not by the user-controllable
Content-Type or filename extension. `filetype` inspects the first few
bytes and (for ZIP-based OOXML containers) peeks inside the archive to
distinguish DOCX from XLSX from PPTX correctly.

Plain text and Markdown have no magic bytes; we fall back to a UTF-8
decode check with a printable-ratio sanity filter so binary garbage
isn't misclassified as text.
"""

from __future__ import annotations

from enum import StrEnum

import filetype


class DetectedFormat(StrEnum):
    pdf = "application/pdf"
    docx = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    xlsx = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    html = "text/html"
    markdown = "text/markdown"
    text = "text/plain"


_FILETYPE_MIME_MAP: dict[str, DetectedFormat] = {
    "application/pdf": DetectedFormat.pdf,
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document": DetectedFormat.docx,
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet": DetectedFormat.xlsx,
    "text/html": DetectedFormat.html,
}


def detect_format(
    content: bytes, *, filename: str | None = None
) -> DetectedFormat | None:
    """Detect an upload's true format from its bytes.

    Returns a `DetectedFormat` if the content is in the allowlist,
    `None` if it isn't (the caller should respond 415 Unsupported Media
    Type).

    `filename` is used only as a tiebreaker for plain-text formats
    (txt vs md) that share identical byte structure.
    """
    kind = filetype.guess(content)
    if kind is not None:
        mapped = _FILETYPE_MIME_MAP.get(kind.mime)
        if mapped is not None:
            return mapped
        # `filetype` recognised something but it's outside the allowlist.
        return None

    # No magic-byte match. Could still be plain text or markdown.
    if not _looks_like_text(content):
        return None

    if filename and filename.lower().endswith((".md", ".markdown")):
        return DetectedFormat.markdown
    return DetectedFormat.text


def _looks_like_text(content: bytes) -> bool:
    """Heuristic: is this content plausibly UTF-8 text?"""
    if not content:
        return False
    try:
        decoded = content.decode("utf-8")
    except UnicodeDecodeError:
        return False
    # Sample the first 4 KiB. Plain text should be overwhelmingly
    # printable characters plus common whitespace.
    sample = decoded[: 4 * 1024]
    if not sample:
        return False
    printable = sum(
        1 for c in sample if c.isprintable() or c in ("\n", "\r", "\t")
    )
    return printable / len(sample) >= 0.80
