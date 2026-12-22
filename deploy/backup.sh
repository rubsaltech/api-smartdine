#!/usr/bin/env bash
# Daily database backup, keeps the last 14. Install (as root):
#   crontab -e   ->   30 3 * * * /opt/smartdine/deploy/backup.sh >> /var/log/smartdine-backup.log 2>&1
set -euo pipefail
cd "$(dirname "$0")"
DIR=${BACKUP_DIR:-/var/backups/smartdine}
mkdir -p "$DIR"
FILE="$DIR/smartdine-$(date +%Y%m%d-%H%M).sql.gz"
docker compose exec -T db pg_dump -U smartdine -d smartdine --no-owner | gzip > "$FILE"
ls -1t "$DIR"/smartdine-*.sql.gz | tail -n +15 | xargs -r rm --
echo "$(date -Is) backup ok: $FILE ($(du -h "$FILE" | cut -f1))"
