#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
COMPOSE_FILE="$SCRIPT_DIR/docker.yml"

DO_PULL=1
RESET_MAVEN_CACHE=1
DO_GIT_PULL=1
AUTO_YES=0
PROJECT_NAME="${COMPOSE_PROJECT_NAME:-$(basename "$SCRIPT_DIR" | tr '[:upper:]' '[:lower:]' | sed -E 's/[^a-z0-9_.-]+//g')}"

usage() {
  cat <<'EOF'
Usage: ./rebuild_stack.sh [options]

Options:
  --no-pull       Skip docker compose pull
  --no-reset-maven Keep maven cache volume
  --reset-maven-only Reset maven cache volume only
  --skip-git      Skip git pull
  -y, --yes       Non-interactive mode
  -h, --help      Show help

Default behavior:
  1) git pull
  2) docker compose pull
  3) docker compose down and (optionally) remove maven_cache
  4) start backend + frontend
EOF
}

remove_compose_volume() {
  local logical_name="$1"
  local vol

  vol="$(docker volume ls -q \
    --filter "label=com.docker.compose.project=$PROJECT_NAME" \
    --filter "label=com.docker.compose.volume=$logical_name" | head -n 1)"

  if [[ -z "$vol" ]]; then
    echo "Volume not found for $logical_name (project=$PROJECT_NAME), skip"
    return 0
  fi

  echo "Removing volume: $vol"
  docker volume rm "$vol" >/dev/null
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --no-pull)
      DO_PULL=0
      ;;
    --no-reset-maven)
      RESET_MAVEN_CACHE=0
      ;;
    --reset-maven-only)
      RESET_MAVEN_CACHE=1
      ;;
    --skip-git)
      DO_GIT_PULL=0
      ;;
    -y|--yes)
      AUTO_YES=1
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      echo "Unknown argument: $1" >&2
      usage
      exit 1
      ;;
  esac
  shift
done

if ! command -v docker >/dev/null 2>&1; then
  echo "docker command not found" >&2
  exit 1
fi

if [[ $DO_GIT_PULL -eq 1 ]] && ! command -v git >/dev/null 2>&1; then
  echo "git command not found but git pull is enabled" >&2
  exit 1
fi

if [[ ! -f "$COMPOSE_FILE" ]]; then
  echo "Compose file not found: $COMPOSE_FILE" >&2
  exit 1
fi

echo "[1/5] Project dir: $PROJECT_DIR"
if [[ $DO_GIT_PULL -eq 1 ]]; then
  echo "[2/5] Updating code: git pull --ff-only"
  git -C "$PROJECT_DIR" pull --ff-only
else
  echo "[2/5] Skip git pull"
fi

cd "$SCRIPT_DIR"

if [[ $DO_PULL -eq 1 ]]; then
  echo "[3/5] Pulling images"
  docker compose -f "$COMPOSE_FILE" pull
else
  echo "[3/5] Skip image pull"
fi

if [[ $RESET_MAVEN_CACHE -eq 1 ]]; then
  RESET_TARGETS=("maven_cache")

  if [[ $AUTO_YES -ne 1 ]]; then
    echo "WARNING: This will stop the stack and DELETE volumes: ${RESET_TARGETS[*]}"
    read -r -p "Continue? [y/N]: " answer
    if [[ "${answer:-N}" != "y" && "${answer:-N}" != "Y" ]]; then
      echo "Cancelled."
      exit 0
    fi
  fi

  echo "[4/5] Stop stack"
  docker compose -f "$COMPOSE_FILE" down

  if [[ $RESET_MAVEN_CACHE -eq 1 ]]; then
    remove_compose_volume "maven_cache"
  fi


  echo "Starting backend and frontend"
  docker compose -f "$COMPOSE_FILE" up -d
else
  echo "[4/5] Keep data volume, start full stack"
  docker compose -f "$COMPOSE_FILE" up -d
fi

echo "[5/5] Current status"
docker compose -f "$COMPOSE_FILE" ps

echo "Done. Local access (if mapped to 127.0.0.1):"
echo "  Frontend: http://127.0.0.1:${FRONTEND_HOST_PORT:-13000}"
echo "  Backend : http://127.0.0.1:${BACKEND_HOST_PORT:-18080}"

