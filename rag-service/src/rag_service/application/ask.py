"""/v1/ask orchestration: retrieve → format prompt → LLM → assemble response.

Token usage is reported in the response so stakeholders can see exactly
what each call cost. When retrieval returns no chunks, we short-circuit
with a polite refusal rather than hallucinating from no context.
"""

from __future__ import annotations

from rag_service.application.retrieval import retrieve
from rag_service.domain.models import AskResponse, TokenUsage
from rag_service.llm.factory import get_llm
from rag_service.llm.prompt import format_prompt
from rag_service.storage.base import StorageSession, ViewerScope

NO_CONTEXT_ANSWER = (
    "I don't have relevant information in the knowledge base to answer that question."
)


async def ask(
    *,
    session: StorageSession,
    query: str,
    top_k: int,
    similarity_threshold: float,
    max_context_tokens: int,
    max_response_tokens: int,
    temperature: float,
    viewer_scope: ViewerScope,
) -> AskResponse:
    retrieved = await retrieve(
        session=session,
        query=query,
        top_k=top_k,
        similarity_threshold=similarity_threshold,
        max_context_tokens=max_context_tokens,
        viewer_scope=viewer_scope,
    )

    if not retrieved.chunks:
        return AskResponse(
            answer=NO_CONTEXT_ANSWER,
            cited_chunks=[],
            token_usage=TokenUsage(
                embedding_tokens=retrieved.embedding_tokens,
                prompt_tokens=0,
                response_tokens=0,
                total_tokens=retrieved.embedding_tokens,
            ),
        )

    prompt = format_prompt(query, retrieved.chunks)
    llm = get_llm()
    completion = await llm.complete(
        prompt=prompt,
        max_tokens=max_response_tokens,
        temperature=temperature,
    )

    return AskResponse(
        answer=completion.text,
        cited_chunks=retrieved.chunks,
        token_usage=TokenUsage(
            embedding_tokens=retrieved.embedding_tokens,
            prompt_tokens=completion.prompt_tokens,
            response_tokens=completion.response_tokens,
            total_tokens=(
                retrieved.embedding_tokens
                + completion.prompt_tokens
                + completion.response_tokens
            ),
        ),
    )
