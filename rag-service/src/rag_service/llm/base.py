"""LLMProvider ABC.

Concrete providers (OllamaLLMProvider, future GeminiLLMProvider, etc.)
implement this interface. The factory dispatches on LLM_PROVIDER.
"""

from __future__ import annotations

from abc import ABC, abstractmethod
from dataclasses import dataclass


@dataclass
class CompletionResult:
    text: str
    prompt_tokens: int
    response_tokens: int


class LLMProvider(ABC):
    @abstractmethod
    async def complete(
        self,
        *,
        prompt: str,
        max_tokens: int,
        temperature: float,
    ) -> CompletionResult: ...
