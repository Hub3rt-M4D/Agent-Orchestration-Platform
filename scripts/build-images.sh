#!/usr/bin/env bash
# build-images.sh — Construye las imágenes Docker de todos los servicios.
#
#   Spring Boot  → mvn spring-boot:build-image (Buildpacks)
#   Python       → docker compose build
#
# Uso:
#   ./scripts/build-images.sh                  # todos los servicios
#   ./scripts/build-images.sh compile-service  # uno específico
#   ./scripts/build-images.sh -s               # skip tests (más rápido)
#
# Flags:
#   -s | --skip-tests    Omite los tests al construir (solo Spring)
#   -h | --help          Muestra esta ayuda

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

SPRING_SERVICES=(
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
  mcp-registry-service
  ai-firewall
  api-gateway
)

PYTHON_SERVICES=(
  sandbox-lifecicle-service
  rag-service
)

ALL_SERVICES=("${SPRING_SERVICES[@]}" "${PYTHON_SERVICES[@]}")

SKIP_TESTS=false
TARGETS=()

# ── Parsear argumentos ────────────────────────────────────────────────────────
while [[ $# -gt 0 ]]; do
  case $1 in
    -s|--skip-tests) SKIP_TESTS=true; shift ;;
    -h|--help)
      sed -n '2,14p' "${BASH_SOURCE[0]}" | sed 's/^# //'
      exit 0 ;;
    -*) echo "Opción desconocida: $1"; exit 1 ;;
    *)  TARGETS+=("$1"); shift ;;
  esac
done

[[ ${#TARGETS[@]} -eq 0 ]] && TARGETS=("${ALL_SERVICES[@]}")

# ── Helpers ───────────────────────────────────────────────────────────────────
is_python_service() {
  local svc=$1
  for ps in "${PYTHON_SERVICES[@]}"; do
    [[ "$ps" == "$svc" ]] && return 0
  done
  return 1
}

resolve_maven_wrapper() {
  local svc=$1
  local local_wrapper="$ROOT/$svc/mvnw"

  if [[ -x "$local_wrapper" ]]; then
    printf '%s\n' "$local_wrapper"
    return 0
  fi

  local candidate
  for candidate in "$ROOT"/*/mvnw; do
    [[ -x "$candidate" ]] || continue
    printf '%s\n' "$candidate"
    return 0
  done

  return 1
}

# ── Validar que los servicios pedidos existan ─────────────────────────────────
for svc in "${TARGETS[@]}"; do
  [[ -d "$ROOT/$svc" ]] || { echo "ERROR: Servicio no encontrado: $svc"; exit 1; }
  if is_python_service "$svc"; then
    [[ -f "$ROOT/$svc/Dockerfile" ]] || { echo "ERROR: Dockerfile no encontrado en $svc/"; exit 1; }
  else
    [[ -f "$ROOT/$svc/pom.xml" ]] || { echo "ERROR: pom.xml no encontrado en $svc/"; exit 1; }
  fi
done

# ── Flags de Maven ────────────────────────────────────────────────────────────
MVN_FLAGS="-q"
[[ "$SKIP_TESTS" == "true" ]] && MVN_FLAGS="$MVN_FLAGS -DskipTests"

# ── Colores ───────────────────────────────────────────────────────────────────
GREEN='\033[0;32m'; RED='\033[0;31m'; YELLOW='\033[1;33m'; CYAN='\033[0;36m'; NC='\033[0m'

FAILED=()
TOTAL=${#TARGETS[@]}
IDX=0

echo -e "${YELLOW}Construyendo ${TOTAL} imagen(es)...${NC}"

# ── Construir imágenes ────────────────────────────────────────────────────────
for svc in "${TARGETS[@]}"; do
  IDX=$((IDX + 1))
  if is_python_service "$svc"; then
    echo -e "\n[${IDX}/${TOTAL}] ${CYAN}${svc}${NC} (Python / docker compose build)"
    if (cd "$ROOT" && docker compose build "$svc" 2>&1); then
      echo -e "  ${GREEN}✓ ${svc}${NC}"
    else
      echo -e "  ${RED}✗ ${svc} — falló${NC}"
      FAILED+=("$svc")
    fi
  else
    echo -e "\n[${IDX}/${TOTAL}] ${YELLOW}${svc}${NC} (Spring Boot / buildpacks)"
    if ! MVN_WRAPPER="$(resolve_maven_wrapper "$svc")"; then
      echo -e "  ${RED}✗ ${svc} — no se encontró Maven Wrapper disponible${NC}"
      FAILED+=("$svc")
      continue
    fi
    if [[ "$MVN_WRAPPER" != "$ROOT/$svc/mvnw" ]]; then
      echo -e "  ${YELLOW}usando Maven Wrapper compartido: ${MVN_WRAPPER#$ROOT/}${NC}"
    fi
    if (cd "$ROOT/$svc" && "$MVN_WRAPPER" $MVN_FLAGS spring-boot:build-image 2>&1); then
      echo -e "  ${GREEN}✓ ${svc}${NC}"
    else
      echo -e "  ${RED}✗ ${svc} — falló${NC}"
      FAILED+=("$svc")
    fi
  fi
done

# ── Resumen ───────────────────────────────────────────────────────────────────
echo ""
echo "────────────────────────────────────"
if [[ ${#FAILED[@]} -eq 0 ]]; then
  echo -e "${GREEN}✓ Todas las imágenes construidas correctamente (${TOTAL}/${TOTAL})${NC}"
else
  echo -e "${RED}✗ Fallaron ${#FAILED[@]} de ${TOTAL}:${NC}"
  for svc in "${FAILED[@]}"; do
    echo -e "  ${RED}- ${svc}${NC}"
  done
  exit 1
fi
