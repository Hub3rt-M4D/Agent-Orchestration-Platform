#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────────────────
# Regenera el .env del proyecto combinando:
#   .env.base  (config NO sensible, versionable)            +
#   secretos de Google Secret Manager (valores sensibles)
#
# Pensado para correr en la VM (synapse-vm) ANTES de `docker compose up`.
# Obtiene el token vía metadata server (sin gcloud); si no hay metadata
# (ej. local), cae a `gcloud auth print-access-token`.
# ─────────────────────────────────────────────────────────────────────────────
set -euo pipefail

PROJECT="${GCP_PROJECT:-synapse-497517}"
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BASE="$HERE/.env.base"
OUT="$HERE/.env"

# Claves que viven en Secret Manager (mismo nombre que el secreto).
SECRETS=(
  DB_PASSWORD
  JWT_SECRET
  VAULT_MASTER_KEY
  GOOGLE_API_KEY
  GITLAB_PERSONAL_ACCESS_TOKEN
  MICROSOFT_GRAPH_ACCESS_TOKEN
  MONGODB_URI
)

[ -f "$BASE" ] || { echo "ERROR: falta $BASE" >&2; exit 1; }

get_token() {
  local t
  t="$(curl -s -m 3 -H 'Metadata-Flavor: Google' \
        'http://metadata.google.internal/computeMetadata/v1/instance/service-accounts/default/token' 2>/dev/null \
        | python3 -c 'import sys,json; print(json.load(sys.stdin)["access_token"])' 2>/dev/null || true)"
  if [ -n "$t" ]; then printf '%s' "$t"; return 0; fi
  command -v gcloud >/dev/null 2>&1 && gcloud auth print-access-token 2>/dev/null
}

TOKEN="$(get_token)"
[ -n "$TOKEN" ] || { echo "ERROR: no pude obtener access token (metadata ni gcloud)" >&2; exit 1; }

umask 077
cp "$BASE" "$OUT"
{
  echo ""
  echo "# ── Secretos (Google Secret Manager — generado por fetch-secrets.sh; NO commitear) ──"
  for key in "${SECRETS[@]}"; do
    resp="$(curl -s -H "Authorization: Bearer $TOKEN" \
      "https://secretmanager.googleapis.com/v1/projects/${PROJECT}/secrets/${key}/versions/latest:access")"
    val="$(printf '%s' "$resp" | python3 -c \
      'import sys,json,base64; print(base64.b64decode(json.load(sys.stdin)["payload"]["data"]).decode(), end="")' 2>/dev/null || true)"
    if [ -z "$val" ]; then
      echo "ERROR: no pude leer el secreto '$key' (¿permiso secretAccessor / API habilitada?)" >&2
      echo "Respuesta: $resp" >&2
      exit 1
    fi
    printf '%s=%s\n' "$key" "$val"
  done
} >> "$OUT"
chmod 600 "$OUT"

echo "OK: $OUT regenerado con ${#SECRETS[@]} secretos desde Secret Manager (proyecto $PROJECT)."
