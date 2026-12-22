#!/usr/bin/env bash
# Install the code that is in /opt/smartdine now: back up, rebuild, restart, wait until the backend is up.
# Used by GitHub Actions on every push to main (and can be run by hand). Arg 1 (optional): version label.
# Database changes (Flyway migrations) are applied automatically when the backend starts.
set -euo pipefail
cd "$(dirname "$0")"
VERSION=${1:-manual}
[ -f .env ] || { echo "ERROR: /opt/smartdine-backend/deploy/.env is missing - create it first (see deploy/DEPLOY.md)"; exit 1; }

echo "== deploying $VERSION"
if [ -n "$(docker compose ps -q db 2>/dev/null)" ]; then
  ./backup.sh
else
  echo "(no database running yet - first deployment, skipping backup)"
fi

docker compose up -d --build --remove-orphans

echo "== waiting for the backend to start"
for i in $(seq 1 60); do
  if docker compose logs backend 2>/dev/null | grep -q "Started SmartdineApplication"; then
    echo "backend is up"
    break
  fi
  if docker compose logs backend 2>/dev/null | grep -q "APPLICATION FAILED TO START"; then
    docker compose logs --tail 60 backend
    echo "ERROR: backend failed to start"; exit 1
  fi
  [ "$i" = 60 ] && { docker compose logs --tail 60 backend; echo "ERROR: backend not up after 5 minutes"; exit 1; }
  sleep 5
done

docker image prune -f >/dev/null
echo "$(date -Is) $VERSION" >> deployed-versions.log
docker compose ps
echo "== deployed $VERSION"
