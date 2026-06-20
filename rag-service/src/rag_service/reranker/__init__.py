"""Reranker stage that sits between vector search and prompt assembly.

Vector search alone returns chunks ranked by cosine similarity to the
query embedding. That's good for recall but not always precise — the
third- or fourth-best dense match is sometimes off-topic for the actual
question. A reranker scores each (query, passage) pair more carefully
and demotes weak candidates before they reach the LLM context window.

Three pieces:
  - base.py     Reranker protocol + RankedChunk record
  - noop.py     NoOpReranker (default — passthrough)
  - llm.py      LLMReranker (LLM-as-judge via Ollama)
  - factory.py  RERANK_ENABLED / RERANK_PROVIDER dispatch
"""

from rag_service.reranker.base import RankedChunk, Reranker
from rag_service.reranker.factory import get_reranker

__all__ = ["RankedChunk", "Reranker", "get_reranker"]
