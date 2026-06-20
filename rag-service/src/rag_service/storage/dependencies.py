"""FastAPI dependencies for storage access.

`get_storage_session` opens a request-scoped StorageSession from the
backend selected by STORAGE_BACKEND. Endpoints depend on the abstract
StorageSession — they never touch SQLAlchemy or motor directly.
"""

from __future__ import annotations

from collections.abc import AsyncIterator

from rag_service.storage.base import StorageSession
from rag_service.storage.factory import get_storage


async def get_storage_session() -> AsyncIterator[StorageSession]:
    storage = get_storage()
    async with storage.scope() as session:
        yield session
