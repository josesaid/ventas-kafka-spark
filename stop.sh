#!/usr/bin/env bash
# Detiene la app y elimina contenedores, red y volúmenes anónimos.
set -euo pipefail

cd "$(dirname "$0")"

if ! docker info > /dev/null 2>&1; then
  echo "Docker no está corriendo; no hay nada que detener."
  exit 0
fi

echo "==> Deteniendo la app..."
docker compose down -v --remove-orphans
echo "==> App detenida."
