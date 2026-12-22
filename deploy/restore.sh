#!/usr/bin/env bash
# Restore a backup made by backup.sh:  ./restore.sh /var/backups/smartdine/smartdine-YYYYMMDD-HHMM.sql.gz
# WARNING: replaces everything in the database.
set -euo pipefail
cd "$(dirname "$0")"
[ -f "${1:-}" ] || { echo "usage: $0 <backup.sql.gz>"; exit 1; }
read -r -p "This REPLACES all current data with $1. Type YES to continue: " ok
[ "$ok" = "YES" ] || exit 1
docker compose stop backend
docker compose exec -T db psql -U smartdine -d postgres -c "DROP DATABASE smartdine WITH (FORCE);" -c "CREATE DATABASE smartdine OWNER smartdine;"
gunzip -c "$1" | docker compose exec -T db psql -q -U smartdine -d smartdine
docker compose start backend
echo "restored."
