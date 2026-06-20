from fastapi import APIRouter

from rag_service import __version__

router = APIRouter()

SERVICE_NAME = "rag-service"


@router.get("/health")
def health() -> dict[str, str]:
    return {"status": "ok"}


@router.get("/version")
def version() -> dict[str, str]:
    return {"service": SERVICE_NAME, "version": __version__}
