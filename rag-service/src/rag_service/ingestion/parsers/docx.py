"""DOCX parser using python-docx.

Walks the document body in order, preserving Word's heading-style
hierarchy as Markdown headings. Tables are emitted as Markdown tables
so that the downstream chunker keeps rows together with their headers.

python-docx only exposes top-level body elements directly; nested
content (text inside a table cell) is reachable but we deliberately
flatten one level — banks rarely have meaningfully nested tables in
policy docs, and the noise of fully recursive walking isn't worth it.
"""

from __future__ import annotations

from io import BytesIO

from docx import Document
from docx.oxml.ns import qn
from docx.table import Table
from docx.text.paragraph import Paragraph


class DocxParser:
    def extract(self, content: bytes) -> str:
        doc = Document(BytesIO(content))
        out: list[str] = []
        for block in _iter_block_items(doc):
            if isinstance(block, Paragraph):
                rendered = _paragraph_to_md(block)
                if rendered:
                    out.append(rendered)
            elif isinstance(block, Table):
                out.append(_table_to_md(block))
        return "\n\n".join(out)


def _iter_block_items(doc):
    """Yield paragraphs and tables in document order.

    python-docx doesn't expose this natively; we walk the underlying
    XML body and instantiate the right Python wrapper for each element.
    """
    body = doc.element.body
    for child in body.iterchildren():
        if child.tag == qn("w:p"):
            yield Paragraph(child, doc)
        elif child.tag == qn("w:tbl"):
            yield Table(child, doc)


def _paragraph_to_md(p: Paragraph) -> str:
    text = p.text.strip()
    if not text:
        return ""
    style = (p.style.name or "").lower() if p.style else ""
    if style.startswith("heading 1") or style == "title":
        return f"# {text}"
    if style.startswith("heading 2"):
        return f"## {text}"
    if style.startswith("heading 3"):
        return f"### {text}"
    if style.startswith("heading 4"):
        return f"#### {text}"
    if style.startswith("heading 5"):
        return f"##### {text}"
    if style.startswith("heading 6"):
        return f"###### {text}"
    return text


def _table_to_md(t: Table) -> str:
    rows = [
        [_cell_text(cell) for cell in row.cells]
        for row in t.rows
    ]
    if not rows:
        return ""
    header, *body = rows
    width = len(header)
    lines = [
        "| " + " | ".join(header) + " |",
        "|" + "|".join([" --- "] * width) + "|",
    ]
    for row in body:
        # Pad or truncate to header width so the table stays well-formed
        # even when source documents have ragged rows.
        cells = (row + [""] * width)[:width]
        lines.append("| " + " | ".join(cells) + " |")
    return "\n".join(lines)


def _cell_text(cell) -> str:
    text = "\n".join(p.text for p in cell.paragraphs).strip()
    # Markdown tables cannot contain raw newlines or pipes; collapse them.
    return text.replace("|", "\\|").replace("\n", " ")
