"""Storage factory: selects a backend based on the STORAGE_BACKEND setting.

App-lifetime singleton. `get_storage()` returns the same instance on every
call. The application's lifespan handler is responsible for calling
`storage.startup()` once at boot and `dispose_storage()` once at shutdown.
"""

from __future__ import annotations

from rag_service.config import Settings, get_settings
from rag_service.storage.backends.mongo import MongoStorage
from rag_service.storage.backends.postgres import PostgresStorage
from rag_service.storage.base import Storage

_storage: Storage | None = None


def _build(settings: Settings) -> Storage:
    backend = settings.storage_backend.lower()
    if backend == "pgvector":
        return PostgresStorage()
    if backend == "mongodb":
        return MongoStorage()
    raise ValueError(
        f"Unknown STORAGE_BACKEND '{settings.storage_backend}'. "
        f"Supported backends: pgvector, mongodb"
    )


def get_storage() -> Storage:
    """Return the process-wide Storage singleton, building it on first call."""
    global _storage
    if _storage is None:
        _storage = _build(get_settings())
    return _storage


async def dispose_storage() -> None:
    """Cleanly close the storage backend on application shutdown."""
    global _storage
    if _storage is not None:
        await _storage.shutdown()
        _storage = None
