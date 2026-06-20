#!/bin/sh
# Container entrypoint for sandbox-lifecicle-service.
#
# Waits for the Eureka registry to accept requests before starting. On a cold
# `docker compose up`, the Python services boot before naming-server is ready;
# py_eureka_client then fails its initial registration and the background
# thread does not recover, leaving the service invisible to the gateway. We
# poll the Eureka REST API (capped) so registration only runs once it is up.
set -e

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

echo "[entrypoint] starting uvicorn on :${SERVICE_PORT:-8405}"
exec uvicorn main:app --host 0.0.0.0 --port "${SERVICE_PORT:-8405}"
