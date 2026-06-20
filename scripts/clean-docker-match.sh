#!/usr/bin/env bash
# clean-docker-match.sh — Elimina contenedores e imágenes Docker que hagan match.
#
# Uso:
#   ./scripts/clean-docker-match.sh tools
#   ./scripts/clean-docker-match.sh tools auth workflow
#   ./scripts/clean-docker-match.sh --dry-run tools auth
#
# Cada parámetro recibido se usa con grep para buscar:
#   1. Contenedores: docker container ls -a
#   2. Imágenes:     docker image ls

set -euo pipefail

DRY_RUN=false
MATCHES=()

usage() {
  sed -n '2,10p' "${BASH_SOURCE[0]}" | sed 's/^# //'
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    -n|--dry-run)
      DRY_RUN=true
      shift
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    -*)
      echo "Opción desconocida: $1" >&2
      usage
      exit 1
      ;;
    *)
      MATCHES+=("$1")
      shift
      ;;
  esac
done

if [[ ${#MATCHES[@]} -eq 0 ]]; then
  echo "ERROR: Debes indicar uno o más nombres/patrones para buscar con grep." >&2
  usage
  exit 1
fi

run() {
  echo "+ $*"
  if [[ "$DRY_RUN" == "false" ]]; then
    "$@"
  fi
}

CONTAINER_LINES="$(docker container ls -a --format '{{.ID}}\t{{.Image}}\t{{.Names}}\t{{.Status}}')"
IMAGE_LINES="$(docker image ls --format '{{.ID}}\t{{.Repository}}:{{.Tag}}\t{{.Size}}')"

declare -A SEEN_CONTAINERS=()
declare -A SEEN_IMAGES=()
CONTAINER_IDS=()
IMAGE_IDS=()

echo "Buscando coincidencias..."

for match in "${MATCHES[@]}"; do
  echo ""
  echo "== $match =="

  mapfile -t MATCHED_CONTAINERS < <(
    printf '%s\n' "$CONTAINER_LINES" | grep -i -- "$match" || true
  )

  if [[ ${#MATCHED_CONTAINERS[@]} -eq 0 ]]; then
    echo "Contenedores: ninguno"
  else
    echo "Contenedores:"
    for line in "${MATCHED_CONTAINERS[@]}"; do
      IFS=$'\t' read -r container_id image name status <<< "$line"
      echo "  - $container_id | $name | $image | $status"

      if [[ -z "${SEEN_CONTAINERS[$container_id]:-}" ]]; then
        SEEN_CONTAINERS[$container_id]=1
        CONTAINER_IDS+=("$container_id")
      fi
    done
  fi

  mapfile -t MATCHED_IMAGES < <(
    printf '%s\n' "$IMAGE_LINES" | grep -i -- "$match" || true
  )

  if [[ ${#MATCHED_IMAGES[@]} -eq 0 ]]; then
    echo "Imágenes: ninguna"
  else
    echo "Imágenes:"
    for line in "${MATCHED_IMAGES[@]}"; do
      IFS=$'\t' read -r image_id repository size <<< "$line"
      echo "  - $image_id | $repository | $size"

      if [[ -z "${SEEN_IMAGES[$image_id]:-}" ]]; then
        SEEN_IMAGES[$image_id]=1
        IMAGE_IDS+=("$image_id")
      fi
    done
  fi
done

echo ""

if [[ ${#CONTAINER_IDS[@]} -eq 0 ]]; then
  echo "No hay contenedores para eliminar."
else
  echo "Contenedores a eliminar: ${CONTAINER_IDS[*]}"
  for container_id in "${CONTAINER_IDS[@]}"; do
    running="$(docker container inspect -f '{{.State.Running}}' "$container_id" 2>/dev/null || true)"

    if [[ "$running" == "true" ]]; then
      run docker container stop "$container_id"
    fi

    run docker container rm "$container_id"
  done
fi

if [[ ${#IMAGE_IDS[@]} -eq 0 ]]; then
  echo "No hay imágenes para eliminar."
else
  echo "Imágenes a eliminar: ${IMAGE_IDS[*]}"
  for image_id in "${IMAGE_IDS[@]}"; do
    run docker rmi "$image_id"
  done
fi

echo "Listo."
