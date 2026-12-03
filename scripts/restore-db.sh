#!/usr/bin/env bash
# Restores a dump made by backup-db:  ./scripts/restore-db.sh backups/repairhub-20261203-120000.sql
set -euo pipefail
cd "$(dirname "$0")/.."
[ $# -eq 1 ] || { echo "usage: $0 <backup.sql>"; exit 2; }
docker compose exec -T db psql -q -U repairhub -d repairhub < "$1"
echo "Restored $1"
