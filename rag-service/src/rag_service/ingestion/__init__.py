"""Ingestion pipeline components.

Layout:
  detection.py        — magic-byte format detection with allowlist
  parsers/            — per-format parsers, each emitting canonical Markdown
  chunking.py         — Markdown-aware chunker with heading-chain metadata

Application code calls into `detect_format()` and `parsers.dispatch()`;
the rest of the rag-service is unaware of which format any individual
document started life as.
"""
