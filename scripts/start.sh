#!/usr/bin/env bash
# start.sh — Levanta cada servicio en una terminal separada

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PROFILE="${PROFILE:-dev}"
SKIP_BUILD=false

while [[ $# -gt 0 ]]; do
  case $1 in
    --profile)    PROFILE="$2"; shift 2 ;;
    --skip-build) SKIP_BUILD=true; shift ;;
    *) echo "Unknown option: $1"; exit 1 ;;
  esac
done

# ── Build ─────────────────────────────────────────────────────────────────────
SERVICES=(
  spring-cloud-config-server
  naming-server
  auth-service
  workflow-service
  compile-service
  execution-service
  admin-service
  audit-service
  tools-execution-service
  authorization-service
  vault-service
  api-gateway
)

if [[ "$SKIP_BUILD" == "false" ]]; then
  for svc in "${SERVICES[@]}"; do
    echo "Compilando $svc ..."
    (cd "$ROOT/$svc" && ./mvnw -q -DskipTests package) || { echo "Fallo: $svc"; exit 1; }
  done
fi

# ── Puertos (leídos de la config de Spring) ───────────────────────────────────
CONFIG_REPO="$ROOT/git-local-config-repo"

read_port() {
  local svc="$1"
  local profile="$2"
  local port=""

  # 1. Config repo: archivo específico del perfil
  if [[ -n "$profile" && -f "$CONFIG_REPO/${svc}-${profile}.properties" ]]; then
    port=$(grep -m1 '^server\.port=' "$CONFIG_REPO/${svc}-${profile}.properties" | cut -d= -f2 | tr -d '[:space:]')
  fi

  # 2. Config repo: archivo base del servicio
  if [[ -z "$port" && -f "$CONFIG_REPO/${svc}.properties" ]]; then
    port=$(grep -m1 '^server\.port=' "$CONFIG_REPO/${svc}.properties" | cut -d= -f2 | tr -d '[:space:]')
  fi

  # 3. application.properties del propio servicio (infraestructura)
  if [[ -z "$port" && -f "$ROOT/${svc}/src/main/resources/application.properties" ]]; then
    port=$(grep -m1 '^server\.port=' "$ROOT/${svc}/src/main/resources/application.properties" | cut -d= -f2 | tr -d '[:space:]')
  fi

  echo "${port:-0}"
}

declare -A PORTS
for svc in "${SERVICES[@]}"; do
  PORTS[$svc]=$(read_port "$svc" "$PROFILE")
done

# ── Detectar emulador de terminal disponible ─────────────────────────────────
open_term() {
  local title="$1"; shift
  local cmd="$*"
  if command -v alacritty &>/dev/null; then
    alacritty --title "$title" -e bash -c "$cmd" &
  elif command -v kitty &>/dev/null; then
    kitty --title "$title" bash -c "$cmd" &
  elif command -v gnome-terminal &>/dev/null; then
    gnome-terminal --title="$title" -- bash -c "$cmd" &
  elif command -v xterm &>/dev/null; then
    xterm -title "$title" -e bash -c "$cmd" &
  else
    echo "No se encontró emulador de terminal (alacritty/kitty/gnome-terminal/xterm)" >&2
    exit 1
  fi
}

# ── Leer propiedades arbitrarias del config repo ─────────────────────────────
read_config_prop() {
  local svc="$1"
  local prop="$2"
  local profile="$3"
  local value=""

  if [[ -n "$profile" && -f "$CONFIG_REPO/${svc}-${profile}.properties" ]]; then
    value=$(grep -m1 "^${prop}=" "$CONFIG_REPO/${svc}-${profile}.properties" | cut -d= -f2-)
  fi
  if [[ -z "$value" && -f "$CONFIG_REPO/${svc}.properties" ]]; then
    value=$(grep -m1 "^${prop}=" "$CONFIG_REPO/${svc}.properties" | cut -d= -f2-)
  fi
  echo "$value"
}

GOOGLE_API_KEY="$(read_config_prop execution-service google.api.key "$PROFILE")"

# ── Lanzar cada servicio en su propia terminal ────────────────────────────────
for svc in "${SERVICES[@]}"; do
  jar=$(find "$ROOT/$svc/target" -name "*.jar" ! -name "*sources*" | head -1)
  [[ -f "$jar" ]] || { echo "JAR no encontrado para $svc"; exit 1; }

  port="${PORTS[$svc]}"
  echo "Abriendo terminal para $svc en :$port ..."

  if [[ "$svc" == "execution-service" ]]; then
    open_term "$svc" "SPRING_PROFILES_ACTIVE=$PROFILE GOOGLE_API_KEY='$GOOGLE_API_KEY' java -jar '$jar' --server.port=$port; exec bash"
  else
    open_term "$svc" "SPRING_PROFILES_ACTIVE=$PROFILE java -jar '$jar' --server.port=$port; exec bash"
  fi
done

echo "Todos los servicios lanzados."
