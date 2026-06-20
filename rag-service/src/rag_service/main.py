import hmac
import inspect
import logging
import os
from contextlib import asynccontextmanager
from pathlib import Path

from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse, RedirectResponse
from fastapi.staticfiles import StaticFiles
from prometheus_fastapi_instrumentator import Instrumentator

from rag_service import __version__
from rag_service.api import documents, health, retrieve
from rag_service.api.error_handlers import register_exception_handlers
from rag_service.config import get_settings
from rag_service.embeddings.factory import dispose_inner_provider
from rag_service.llm.factory import dispose_llm
from rag_service.storage.factory import dispose_storage, get_storage

_STATIC_DIR = Path("static")
LOGGER = logging.getLogger("rag-service")


async def _register_in_eureka() -> None:
    # Opt-in: only attempt registration when EUREKA_URL is explicitly set
    # (e.g. when running inside the platform compose stack). Local
    # standalone runs of rag-service stay quiet — py_eureka_client's
    # internal retry loop emits stack traces directly to stderr that
    # our try/except below can't suppress, so we avoid calling it
    # altogether when no registry is configured.
    eureka_url = os.getenv("EUREKA_URL", "").strip()
    if not eureka_url:
        LOGGER.info("EUREKA_URL not set — skipping Eureka registration")
        return

    # Reduce the py_eureka_client logger to ERROR even when registering
    # successfully; it is otherwise extremely chatty at DEBUG/INFO.
    logging.getLogger("py_eureka_client").setLevel(logging.ERROR)

    app_name = os.getenv("EUREKA_APP_NAME", "rag-service")
    instance_host = os.getenv("EUREKA_INSTANCE_HOSTNAME", "rag-service")
    instance_port = int(os.getenv("SERVICE_PORT", "8410"))

    try:
        import py_eureka_client.eureka_client as eureka_client

        init_callable = getattr(eureka_client, "init_async", eureka_client.init)
        result = init_callable(
            eureka_server=eureka_url,
            app_name=app_name,
            instance_host=instance_host,
            instance_port=instance_port,
            renewal_interval_in_secs=30,
            duration_in_secs=90,
        )
        if inspect.isawaitable(result):
            await result
        LOGGER.info(
            "Registered in Eureka: app=%s, host=%s, port=%s, server=%s",
            app_name,
            instance_host,
            instance_port,
            eureka_url,
        )
    except Exception as exc:
        LOGGER.warning("Eureka registration skipped: %s", exc)


async def _deregister_from_eureka() -> None:
    if not os.getenv("EUREKA_URL", "").strip():
        return
    try:
        import py_eureka_client.eureka_client as eureka_client

        stop_callable = getattr(eureka_client, "stop_async", eureka_client.stop)
        result = stop_callable()
        if inspect.isawaitable(result):
            await result
    except Exception as exc:
        LOGGER.warning("Eureka deregistration skipped: %s", exc)


@asynccontextmanager
async def lifespan(_: FastAPI):
    await get_storage().startup()
    await _register_in_eureka()
    yield
    await _deregister_from_eureka()
    await dispose_llm()
    await dispose_inner_provider()
    await dispose_storage()


def create_app() -> FastAPI:
    app = FastAPI(
        title="rag-service",
        version=__version__,
        description=(
            "Retrieval-only RAG service "
            "(FastAPI + MongoDB Atlas Vector Search + Vertex AI embeddings). "
            "Generation is the agent's job; /v1/ask is intentionally unmounted."
        ),
        lifespan=lifespan,
    )
    app.include_router(health.router)
    app.include_router(documents.router)
    app.include_router(retrieve.router)
    # /v1/ask is NOT mounted. The agent (Synapse AI node) owns generation,
    # so rag-service stays a pure retrieval service. The ask module is kept
    # in the tree for code reuse by the reranker only.
    register_exception_handlers(app)

    # Prometheus metrics: default HTTP request histograms exposed at /metrics.
    # /metrics sits outside /v1/* so the gateway-origin guard below never
    # blocks Prometheus scraping it on the internal `platform` network.
    Instrumentator().instrument(app).expose(
        app, endpoint="/metrics", include_in_schema=False
    )

    # Gateway-origin enforcement. rag-service trusts the X-User-* identity
    # headers the api-gateway injects after verifying the JWT. To stop a
    # caller from reaching the service directly (bypassing the gateway and
    # forging those headers), every /v1/* request must carry the shared
    # token the gateway injects. Opt-in: disabled when the secret is unset
    # (standalone/local runs), so it never breaks development.
    gateway_token = get_settings().gateway_shared_token

    @app.middleware("http")
    async def _enforce_gateway_origin(request: Request, call_next):
        if gateway_token and request.url.path.startswith("/v1/"):
            presented = request.headers.get("X-Internal-Gateway-Token", "")
            if not hmac.compare_digest(presented, gateway_token):
                return JSONResponse(
                    status_code=401,
                    content={"detail": "Request must transit the API gateway"},
                )
        return await call_next(request)

    # Static UI at /ui (Banorte-themed). Mounted only if the directory
    # exists so unit-test imports of the app don't fail when running
    # from a path without the static assets.
    if _STATIC_DIR.is_dir():
        app.mount(
            "/ui",
            StaticFiles(directory=str(_STATIC_DIR), html=True),
            name="ui",
        )

        @app.get("/", include_in_schema=False)
        async def _root() -> RedirectResponse:
            return RedirectResponse(url="/ui/")

    return app


app = create_app()
