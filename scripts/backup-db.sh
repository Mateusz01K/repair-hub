#!/usr/bin/env bash
# Dumps the database to backups/<timestamp>.sql
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p backups
file="backups/repairhub-$(date +%Y%m%d-%H%M%S).sql"
docker compose exec -T db pg_dump -U repairhub --clean --if-exists repairhub > "$file"
echo "Backup written to $file"
