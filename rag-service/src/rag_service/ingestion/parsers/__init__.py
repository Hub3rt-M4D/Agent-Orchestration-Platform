"""Per-format parsers. All implementations emit canonical Markdown.

Application code dispatches through `registry.dispatch()` — no caller
should reference an individual parser module directly. Adding a new
format means adding a parser module here and registering it in
`registry.py`.
"""

from rag_service.ingestion.parsers.registry import dispatch

__all__ = ["dispatch"]
