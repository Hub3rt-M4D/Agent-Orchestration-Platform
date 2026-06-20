"""PDF parser using pypdf.

Pages become `## Page N` sections so the downstream Markdown chunker
can attach page identity to every chunk's heading chain. Pages with
no extractable text (image-only scans) are silently skipped — the
process_document layer raises IngestionFailedError if the document
ends up empty overall.
"""

from __future__ import annotations

from io import BytesIO

from pypdf import PdfReader


class PdfParser:
    def extract(self, content: bytes) -> str:
        reader = PdfReader(BytesIO(content))
        sections: list[str] = []
        for index, page in enumerate(reader.pages, start=1):
            text = (page.extract_text() or "").strip()
            if not text:
                continue
            sections.append(f"## Page {index}\n\n{text}")
        return "\n\n".join(sections)
