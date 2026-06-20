"""XLSX parser using openpyxl.

Each sheet becomes a `## Sheet: <name>` Markdown section. The body
representation depends on width:

  - Narrow sheets (<= 6 columns): emit a Markdown table so the LLM
    sees the column-row relationship structurally.
  - Wide sheets (> 6 columns): emit one Markdown bullet per row
    as `Sheet 'X' row N: col_A=v1, col_B=v2, ...`. Wide tables in
    Markdown wrap badly and tokenise poorly; structured prose is
    better for retrieval on rate tables, fee schedules, etc.

Empty cells are skipped in the prose form and rendered as empty
strings in the table form.
"""

from __future__ import annotations

from io import BytesIO

from openpyxl import load_workbook

_NARROW_WIDTH = 6


class XlsxParser:
    def extract(self, content: bytes) -> str:
        wb = load_workbook(BytesIO(content), data_only=True, read_only=True)
        sections: list[str] = []
        for sheet_name in wb.sheetnames:
            ws = wb[sheet_name]
            rows = [
                [_cell_str(cell) for cell in row]
                for row in ws.iter_rows()
            ]
            rows = [r for r in rows if any(c for c in r)]
            if not rows:
                continue
            sections.append(_sheet_to_md(sheet_name, rows))
        wb.close()
        return "\n\n".join(sections)


def _cell_str(cell) -> str:
    if cell.value is None:
        return ""
    return str(cell.value).replace("|", "\\|").replace("\n", " ").strip()


def _sheet_to_md(sheet_name: str, rows: list[list[str]]) -> str:
    header_line = f"## Sheet: {sheet_name}"
    width = max(len(r) for r in rows)
    if width <= _NARROW_WIDTH:
        return f"{header_line}\n\n{_rows_to_table(rows, width)}"
    return f"{header_line}\n\n{_rows_to_prose(sheet_name, rows, width)}"


def _rows_to_table(rows: list[list[str]], width: int) -> str:
    header, *body = rows
    header = (header + [""] * width)[:width]
    lines = [
        "| " + " | ".join(header) + " |",
        "|" + "|".join([" --- "] * width) + "|",
    ]
    for row in body:
        padded = (row + [""] * width)[:width]
        lines.append("| " + " | ".join(padded) + " |")
    return "\n".join(lines)


def _rows_to_prose(sheet_name: str, rows: list[list[str]], width: int) -> str:
    # Use the first row as column names; subsequent rows as records.
    headers, *body = rows
    headers = (headers + [f"col_{i}" for i in range(width)])[:width]
    headers = [h or f"col_{i}" for i, h in enumerate(headers)]
    lines: list[str] = []
    for i, row in enumerate(body, start=2):  # spreadsheet rows are 1-indexed; row 1 is headers
        padded = (row + [""] * width)[:width]
        fields = ", ".join(
            f"{name}={value}" for name, value in zip(headers, padded, strict=True) if value
        )
        if fields:
            lines.append(f"- Sheet '{sheet_name}' row {i}: {fields}")
    return "\n".join(lines)
