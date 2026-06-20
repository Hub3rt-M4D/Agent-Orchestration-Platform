"""Format → parser dispatch.

Adding a new format means writing a parser module and adding one row
to `_REGISTRY`. The rest of the ingestion pipeline (process_document,
chunker) is parser-agnostic — everything that comes out of dispatch
is canonical Markdown.
"""

from __future__ import annotations

from rag_service.exceptions import IngestionFailedError
from rag_service.ingestion.detection import DetectedFormat
from rag_service.ingestion.parsers.base import Parser
from rag_service.ingestion.parsers.docx import DocxParser
from rag_service.ingestion.parsers.html import HtmlParser
from rag_service.ingestion.parsers.pdf import PdfParser
from rag_service.ingestion.parsers.text import MarkdownParser, TextParser
from rag_service.ingestion.parsers.xlsx import XlsxParser

_REGISTRY: dict[DetectedFormat, Parser] = {
    DetectedFormat.pdf: PdfParser(),
    DetectedFormat.docx: DocxParser(),
    DetectedFormat.xlsx: XlsxParser(),
    DetectedFormat.html: HtmlParser(),
    DetectedFormat.markdown: MarkdownParser(),
    DetectedFormat.text: TextParser(),
}


def dispatch(fmt: DetectedFormat, content: bytes) -> str:
    """Run the registered parser for `fmt` and return Markdown."""
    parser = _REGISTRY.get(fmt)
    if parser is None:
        raise IngestionFailedError(
            f"No parser registered for detected format '{fmt.value}'"
        )
    return parser.extract(content)
