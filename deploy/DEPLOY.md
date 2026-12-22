# SmartDine backend on the VPS (with automatic deployment)

```
git push (main) → GitHub runs the tests → copies the code to the VPS → deploy/update.sh
                                          (backup → rebuild → restart → wait until started)
```

On the VPS (`/opt/smartdine-backend`), Docker runs:

| Service | What | Reachable at |
|---|---|---|
| `db` | PostgreSQL 17 (data in a Docker volume) | only from the backend |
| `backend` | SmartDine API (port 8081) | `http://VPS-IP:8081` (testing) |
| `caddy` | HTTPS in front of the backend | `https://api.YOURDOMAIN` |

The frontends are separate and not part of this.

---

## 1. VPS: install (once, PuTTY as root)

```bash
curl -fsSL https://get.docker.com | sh
apt install -y rsync
ufw allow OpenSSH && ufw allow 80/tcp && ufw allow 443/tcp && ufw allow 443/udp && ufw allow 8081/tcp && ufw --force enable
```

Also allow the same ports in hPanel → VPS → **Security → Firewall**, if a firewall is enabled there.

## 2. VPS: settings file

```bash
mkdir -p /opt/smartdine-backend/deploy
nano /opt/smartdine-backend/deploy/.env
```

```
DOMAIN=yourdomain.com
ACME_EMAIL=you@example.com
DB_PASSWORD=<random>
JWT_SECRET=<random>
PLATFORM_ADMIN_PASSWORD=<random, 12+ characters>
CORS_ALLOWED_ORIGINS=https://*.yourdomain.com,http://localhost:*
BACKEND_PUBLIC_PORT=8081
```

Random values: `openssl rand -base64 36 | tr -d '/+='` (run once per value). Keep a copy in your password
manager. **Never change `DB_PASSWORD` afterwards**: the database keeps the first one it was created with.

DNS (Hostinger → Domains → DNS records): **A record**, name `api`, pointing to the VPS IP.

## 3. VPS: key for GitHub

```bash
ssh-keygen -t ed25519 -f ~/.ssh/github_deploy -N "" -C "github-actions"
cat ~/.ssh/github_deploy.pub >> ~/.ssh/authorized_keys && chmod 600 ~/.ssh/authorized_keys
base64 -w0 ~/.ssh/github_deploy; echo        # copy this ONE long line
```

## 4. GitHub: repository and secrets

1. Create a **private** repository, e.g. `smartdine-backend` (no README).
2. **Settings → Secrets and variables → Actions → New repository secret**:

| Name | Value |
|---|---|
| `VPS_HOST` | VPS IP, e.g. `82.180.123.45` |
| `VPS_USER` | `root` |
| `VPS_SSH_KEY` | the long line from step 3 |
| `VPS_PORT` | only if SSH is not on 22 |

## 5. PC: push the backend

```powershell
cd "E:\RUBSAL 2.0\smartDine\dev\smartdine"
git init -b main
git add .
git commit -m "SmartDine backend"
git remote add origin https://github.com/<user>/smartdine-backend.git
git push -u origin main
```

Follow it under **Actions**. The first deployment takes about 5–10 minutes.

## 6. Check

- `http://VPS-IP:8081/api/public/tenants/00000000-0000-0000-0000-000000000000/branches`
  returns `[]`. That means the backend is running.
- `https://api.YOURDOMAIN/...` returns the same, once DNS points at the VPS (HTTPS is set up automatically).
- Log in as `platform-admin@smartdine.local` with your `PLATFORM_ADMIN_PASSWORD`.

To use the VPS backend from the apps on your PC, start an app with
`$env:VITE_API_URL="https://api.yourdomain.com"; npm run dev` (or `http://VPS-IP:8081`).

---

## Everyday

| | |
|---|---|
| Deploy a change | `git add . ; git commit -m "..." ; git push` |
| Status | `cd /opt/smartdine-backend/deploy && docker compose ps` |
| Logs | `docker compose logs --tail 200 backend` |
| Back up now | `./backup.sh` (to `/var/backups/smartdine`; also runs before every deploy) |
| Daily backup | `crontab -e` → `30 3 * * * /opt/smartdine-backend/deploy/backup.sh >> /var/log/smartdine-backup.log 2>&1` |
| Restore | `./restore.sh /var/backups/smartdine/<file>.sql.gz` |
| Change a setting | edit `deploy/.env`, then `./update.sh` |
| Close port 8081 | in `.env` set `BACKEND_PUBLIC_PORT=127.0.0.1:8081`, then `./update.sh` |

**When a deployment fails**, the old version keeps running. Open the red step in GitHub Actions:
- **Tests failed**: fix the code and push again.
- **SSH key and login check failed**: the message says whether the key text or the server is the problem.
- **Back up, rebuild and restart failed**: the last backend log lines are printed there. Usually a value in
  `.env` is empty.
