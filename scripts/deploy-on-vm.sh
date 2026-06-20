#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────────────────
# Corre EN synapse-vm (invocado por el workflow de deploy vía SSH-IAP).
#   1. Autentica Docker a Artifact Registry con el token de la SA de la VM (metadata).
#   2. Regenera el .env desde Secret Manager (scripts/fetch-secrets.sh).
#   3. Fija REGISTRY/TAG y levanta el stack (docker compose pull + up).
# Requiere: REGISTRY, TAG (los pasa el workflow). REGION/APP_DIR opcionales.
# ─────────────────────────────────────────────────────────────────────────────
set -euo pipefail

REGION="${REGION:-northamerica-south1}"
REGISTRY="${REGISTRY:?falta REGISTRY}"
TAG="${TAG:?falta TAG}"
APP_DIR="${APP_DIR:-/opt/synapse}"

cd "$APP_DIR"

echo "==> Docker login a Artifact Registry (${REGION}-docker.pkg.dev)"
TOKEN="$(curl -s -H 'Metadata-Flavor: Google' \
  'http://metadata.google.internal/computeMetadata/v1/instance/service-accounts/default/token' \
  | python3 -c 'import sys,json; print(json.load(sys.stdin)["access_token"])')"
echo "$TOKEN" | sudo docker login -u oauth2accesstoken --password-stdin "https://${REGION}-docker.pkg.dev"

echo "==> Regenerando .env desde Secret Manager"
./scripts/fetch-secrets.sh
# REGISTRY/TAG para la interpolación del compose (van al .env recién generado).
printf 'REGISTRY=%s\nTAG=%s\n' "$REGISTRY" "$TAG" >> .env

echo "==> docker compose pull + up"
sudo docker compose pull
sudo docker compose up -d --remove-orphans

echo "==> Estado:"
sudo docker compose ps
