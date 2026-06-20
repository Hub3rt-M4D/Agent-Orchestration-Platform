import inspect
import logging
import os
from contextlib import asynccontextmanager

from fastapi import FastAPI
from prometheus_fastapi_instrumentator import Instrumentator

from router import sandbox_router

LOGGER = logging.getLogger("sandbox-lifecicle-service")


async def _register_in_eureka() -> None:
    eureka_url = os.getenv("EUREKA_URL", "http://localhost:8761/eureka")
    app_name = os.getenv("EUREKA_APP_NAME", "sandbox-lifecicle-service")
    instance_host = os.getenv("EUREKA_INSTANCE_HOSTNAME", "sandbox-lifecicle-service")
    instance_port = int(os.getenv("SERVICE_PORT", "8405"))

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
    await _register_in_eureka()
    yield
    await _deregister_from_eureka()


app = FastAPI(
    title="Sandbox Lifecycle Service",
    version="1.0.0",
    description="Service to create sandbox containers and execute code inside them.",
    lifespan=lifespan,
)

app.include_router(sandbox_router)

# Prometheus metrics: default HTTP request histograms exposed at /metrics
# (scraped by Prometheus on the internal `platform` network).
Instrumentator().instrument(app).expose(app, endpoint="/metrics", include_in_schema=False)
