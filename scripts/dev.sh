#!/usr/bin/env bash
# Starts the whole stack (PostgreSQL, API, web panel) in Docker and waits until it is healthy.
set -euo pipefail
cd "$(dirname "$0")/.."

docker info > /dev/null 2>&1 || { echo "Docker is not running, start it first."; exit 1; }
[ -f .env ] || { cp .env.example .env; echo "Created .env from .env.example"; }

docker compose up --build -d

echo "Waiting for the API..."
for _ in $(seq 1 90); do
  if curl -fs http://localhost:8280/actuator/health | grep -q UP; then break; fi
  sleep 2
done

cat <<'TXT'

RepairHub is running:
  Panel    http://localhost:5280   (admin@repairhub.local / admin123)
  API      http://localhost:8280/swagger-ui.html
  Database localhost:5480 (repairhub / repairhub)
TXT
