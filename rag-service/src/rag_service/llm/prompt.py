"""Prompt construction for /v1/ask.

Single template, deliberately plain. Stakeholders can customise this
without touching application code if they want to experiment.
"""

from __future__ import annotations

from rag_service.domain.models import RetrievedChunk

PROMPT_TEMPLATE = """You are a helpful assistant. Answer the user's question \
using only the context below. If the context doesn't contain enough information, \
say so plainly. Cite chunk numbers like [1], [2] when relevant.

Context:
{context}

Question: {query}

Answer:"""


def format_prompt(query: str, chunks: list[RetrievedChunk]) -> str:
    context = "\n\n".join(
        f"[{i + 1}] {chunk.content}" for i, chunk in enumerate(chunks)
    )
    return PROMPT_TEMPLATE.format(context=context, query=query)
