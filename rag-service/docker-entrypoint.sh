#!/bin/sh
# Container entrypoint for rag-service.
#
# Applies database migrations before starting the API server. With the
# pgvector backend, `alembic upgrade head` is idempotent and creates the
# `vector`/`pgcrypto` extensions plus the full schema (documents, chunks,
# embedding_cache, audit_log, text-search index) in the target database.
# For the mongodb backend there are no Alembic migrations, so the step is
# skipped (indexes are created by the app on startup).
set -e

BACKEND="${STORAGE_BACKEND:-pgvector}"

if [ "$BACKEND" = "pgvector" ]; then
  echo "[entrypoint] STORAGE_BACKEND=pgvector — applying migrations (alembic upgrade head)"
  alembic upgrade head
else
  echo "[entrypoint] STORAGE_BACKEND=$BACKEND — skipping Alembic migrations"
fi

# Wait for the Eureka registry to accept requests before starting. On a cold
# `docker compose up`, the Python services boot before naming-server is ready;
# py_eureka_client then fails its initial registration and the background
# thread does not recover, leaving the service invisible to the gateway. We
# poll the Eureka REST API (capped) so registration only runs once it is up.
EUREKA_URL="${EUREKA_URL:-http://naming-server:8761/eureka}"
echo "[entrypoint] waiting for Eureka at ${EUREKA_URL}/apps ..."
python3 - "$EUREKA_URL" <<'PY'
import sys, time, urllib.request
url = sys.argv[1].rstrip("/") + "/apps"
deadline = time.monotonic() + 120  # never block longer than 2 min
while time.monotonic() < deadline:
    try:
        req = urllib.request.Request(url, headers={"Accept": "application/json"})
        with urllib.request.urlopen(req, timeout=3) as r:
            if r.status == 200:
                print("[entrypoint] Eureka is up")
                sys.exit(0)
    except Exception:
        pass
    time.sleep(3)
print("[entrypoint] Eureka not reachable after wait — starting anyway")
PY

echo "[entrypoint] starting uvicorn on :${SERVICE_PORT:-8410}"
exec uvicorn rag_service.main:app --host 0.0.0.0 --port "${SERVICE_PORT:-8410}"
