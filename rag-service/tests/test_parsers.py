"""Unit tests for per-format parsers.

Each parser is exercised against a minimal, in-test-constructed input
so the suite has no on-disk fixture dependencies.
"""

from __future__ import annotations

from io import BytesIO

import pytest
from docx import Document as DocxDocument
from openpyxl import Workbook

from rag_service.ingestion.detection import DetectedFormat
from rag_service.ingestion.parsers import dispatch
from rag_service.ingestion.parsers.docx import DocxParser
from rag_service.ingestion.parsers.html import HtmlParser
from rag_service.ingestion.parsers.text import MarkdownParser, TextParser
from rag_service.ingestion.parsers.xlsx import XlsxParser

# ── text / markdown ────────────────────────────────────────────────────


def test_text_parser_passes_utf8_through():
    md = TextParser().extract(b"hola\nmundo")
    assert md == "hola\nmundo"


def test_markdown_parser_preserves_headers():
    src = "# Title\n\nBody\n\n## Sub\nMore"
    assert MarkdownParser().extract(src.encode()) == src


def test_text_parser_handles_invalid_utf8_gracefully():
    out = TextParser().extract(b"\xff\xfe\x00\x00valid")
    assert "valid" in out


# ── docx ───────────────────────────────────────────────────────────────


def _make_docx_bytes() -> bytes:
    doc = DocxDocument()
    doc.add_heading("Manual de Crédito", level=1)
    doc.add_paragraph("Política general de transferencias.")
    doc.add_heading("Sección 4.2.1", level=2)
    doc.add_paragraph("El límite diario es de 50000 USD.")
    table = doc.add_table(rows=2, cols=2)
    table.rows[0].cells[0].text = "Tipo"
    table.rows[0].cells[1].text = "Límite"
    table.rows[1].cells[0].text = "SPEI"
    table.rows[1].cells[1].text = "8000000"
    buf = BytesIO()
    doc.save(buf)
    return buf.getvalue()


def test_docx_parser_extracts_headings_and_paragraphs():
    md = DocxParser().extract(_make_docx_bytes())
    assert "# Manual de Crédito" in md
    assert "## Sección 4.2.1" in md
    assert "Política general" in md


def test_docx_parser_emits_markdown_table():
    md = DocxParser().extract(_make_docx_bytes())
    assert "| Tipo | Límite |" in md
    assert "| SPEI | 8000000 |" in md


# ── xlsx ───────────────────────────────────────────────────────────────


def _make_xlsx_bytes(*, wide: bool = False) -> bytes:
    wb = Workbook()
    ws = wb.active
    ws.title = "Tasas"
    if wide:
        ws.append([f"col{i}" for i in range(10)])
        ws.append([f"v{i}" for i in range(10)])
    else:
        ws.append(["Producto", "Tasa", "Comisión"])
        ws.append(["Tarjeta Oro", "11.25%", "1500"])
        ws.append(["Tarjeta Plata", "9.50%", "1200"])
    buf = BytesIO()
    wb.save(buf)
    return buf.getvalue()


def test_xlsx_parser_narrow_sheet_emits_table():
    md = XlsxParser().extract(_make_xlsx_bytes(wide=False))
    assert "## Sheet: Tasas" in md
    assert "| Producto | Tasa | Comisión |" in md
    assert "Tarjeta Oro" in md


def test_xlsx_parser_wide_sheet_emits_prose():
    md = XlsxParser().extract(_make_xlsx_bytes(wide=True))
    assert "## Sheet: Tasas" in md
    # Prose-style row identification, not a markdown table
    assert "Sheet 'Tasas' row 2:" in md
    assert "col0=v0" in md


# ── html ───────────────────────────────────────────────────────────────


def test_html_parser_strips_scripts_and_styles():
    html = (
        "<html><head>"
        "<script>alert('x')</script>"
        "<style>body{color:red}</style>"
        "</head><body>"
        "<h1>Política</h1>"
        "<p>Información sensible.</p>"
        "</body></html>"
    ).encode()
    md = HtmlParser().extract(html)
    assert "Política" in md
    assert "Información sensible" in md
    assert "alert" not in md
    assert "color:red" not in md


def test_html_parser_converts_headings_to_markdown():
    md = HtmlParser().extract(b"<h2>Sub</h2><p>body</p>")
    assert "## Sub" in md
    assert "body" in md


# ── registry dispatch ──────────────────────────────────────────────────


def test_dispatch_routes_by_detected_format():
    assert "hola" in dispatch(DetectedFormat.text, b"hola")
    assert "# H" in dispatch(DetectedFormat.markdown, b"# H")


def test_dispatch_unknown_format_raises():
    # Synthesise a fake enum-like value to force a registry miss.
    # The intent is that no unmapped enum can reach this path in
    # production, but defensive coding still matters.
    from rag_service.exceptions import IngestionFailedError

    class _Fake:
        value = "application/octet-stream"

    with pytest.raises(IngestionFailedError):
        dispatch(_Fake(), b"x")  # type: ignore[arg-type]
