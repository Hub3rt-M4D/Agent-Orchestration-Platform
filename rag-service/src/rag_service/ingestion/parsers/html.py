"""HTML parser using markdownify.

Strips `<script>` and `<style>` blocks before conversion so embedded
JS/CSS doesn't leak into the chunk corpus. `markdownify` handles the
rest of the HTML → Markdown translation (lists, tables, links,
emphasis).
"""

from __future__ import annotations

from bs4 import BeautifulSoup
from markdownify import markdownify


class HtmlParser:
    def extract(self, content: bytes) -> str:
        decoded = content.decode("utf-8", errors="replace")
        soup = BeautifulSoup(decoded, "html.parser")
        for tag in soup(["script", "style", "noscript"]):
            tag.decompose()
        # `markdownify` accepts either a string or BeautifulSoup tree;
        # passing the cleaned tree is faster and avoids re-parsing.
        return markdownify(str(soup), heading_style="ATX").strip()
