#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
COMPOSE_FILE="$SCRIPT_DIR/docker.yml"
CHROMA_DIR="$PROJECT_ROOT/data/chromadb"
RESET_MYSQL_DB=false

PULL_GIT=true
PULL_IMAGES=false
RESET_VECTOR_DB=false
BUILD_NO_CACHE=false
TARGET_SERVICE=""

usage() {
  cat <<'EOF'
Usage: ./rebuild_stack.sh [options]

Options:
  --pull               git pull + docker compose pull (default: git pull only)
  --no-pull            skip git pull and image pull
  --reset-vector-db    clear the shared ChromaDB data directory before startup
  --keep-vector-db     keep the current vector database (default)
  --reset-mysql-db     remove mysql docker volumes so the database is reinitialized on next start
  --keep-mysql-db      keep the mysql docker volume (default)
  --build-no-cache     rebuild images with --no-cache
  --service NAME       only operate on one service (python-main | python-developer)
  -h, --help           show help

Examples:
  ./rebuild_stack.sh
  ./rebuild_stack.sh --pull
  ./rebuild_stack.sh --reset-vector-db
  ./rebuild_stack.sh --build-no-cache
  ./rebuild_stack.sh --service python-main
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --pull)
      PULL_GIT=true
      PULL_IMAGES=true
      ;;
    --no-pull)
      PULL_GIT=false
      PULL_IMAGES=false
      ;;
    --reset-vector-db)
      RESET_VECTOR_DB=true
      ;;
    --keep-vector-db)
      RESET_VECTOR_DB=false
      ;;
    --build-no-cache)
      BUILD_NO_CACHE=true
      ;;
    --reset-mysql-db)
      RESET_MYSQL_DB=true
      ;;
    --keep-mysql-db)
      RESET_MYSQL_DB=false
      ;;
    --service)
      shift
      TARGET_SERVICE="${1:-}"
      if [[ -z "$TARGET_SERVICE" ]]; then
        echo "[ERROR] --service needs a service name."
        usage
        exit 1
      fi
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      echo "[ERROR] Unknown option: $1"
      usage
      exit 1
      ;;
  esac
  shift
done

if [[ -f "$SCRIPT_DIR/.env" ]]; then
  set -a
  # shellcheck disable=SC1090
  source "$SCRIPT_DIR/.env"
  set +a
fi

compose() {
  docker compose -f "$COMPOSE_FILE" "$@"
}

start_services() {
  if [[ -n "$TARGET_SERVICE" ]]; then
    if $BUILD_NO_CACHE; then
      compose build --no-cache "$TARGET_SERVICE"
      compose up -d --force-recreate --no-build "$TARGET_SERVICE"
    else
      compose up -d --build "$TARGET_SERVICE"
    fi
  else
    if $BUILD_NO_CACHE; then
      compose build --no-cache
      compose up -d --force-recreate --no-build
    else
      compose up -d --build
    fi
  fi
}

echo "[1/7] Using compose file: $COMPOSE_FILE"

# sanity check: make sure the compose file exists before continuing
if [[ ! -f "$COMPOSE_FILE" ]]; then
  echo "[ERROR] Compose file not found: $COMPOSE_FILE"
  echo "Please ensure docker.yml exists in the same directory as this script or update COMPOSE_FILE."
  exit 2
fi

if $PULL_GIT && [[ -d "$PROJECT_ROOT/.git" ]]; then
  echo "[2/7] Pulling latest git changes"
  (cd "$PROJECT_ROOT" && git pull --ff-only)
fi

if $PULL_IMAGES; then
  echo "[3/7] Pulling base images if needed"
  compose pull
fi

echo "[4/7] Stopping current stack"
compose down --remove-orphans

if $RESET_VECTOR_DB; then
  echo "[5/7] Clearing vector database directory: $CHROMA_DIR"
  mkdir -p "$CHROMA_DIR"
  find "$CHROMA_DIR" -mindepth 1 -maxdepth 1 -exec rm -rf {} +
fi

if $RESET_MYSQL_DB; then
  echo "[6/7] Clearing MySQL docker volumes (this will reinitialize the DB on next start)"
  # Try to remove named volumes that match the compose volume name. If none found, fallback to compose down --volumes.
  # The named volume in docker.yml is 'researcher_mysql_data' (may be prefixed by project name).
  volumes_to_remove=$(docker volume ls --format "{{.Name}}" | grep -E '(^|_)researcher_mysql_data$' || true)
  if [[ -n "$volumes_to_remove" ]]; then
    echo "$volumes_to_remove" | xargs -r -n1 docker volume rm || true
  else
    echo "No matching named volumes found, running compose down --volumes as fallback"
    compose down --remove-orphans --volumes || true
  fi
fi

echo "[7/7] Building and starting services"
start_services

echo "[DONE] Python backend stack is up."


