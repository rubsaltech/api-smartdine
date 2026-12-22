# SmartDine on a fresh VPS (Ubuntu 24.04)

Each Java application runs as its own service with `java -jar` (Spring Boot's built-in Tomcat),
on its own port, reachable only from the server itself. nginx is the only thing open to the
internet: it serves the websites and forwards `/smartdine/...` to the API.

```
internet ──443──▶ nginx ─┬─ /            → /var/www/smartdine   (admin panel + POS files)
                         ├─ /smartdine/  → 127.0.0.1:8081        (SmartDine API)
                         └─ (next app)   → 127.0.0.1:8082 ...
                                              │
                                        PostgreSQL :5432 (local only)
```

Commands are run as root (or prefix them with `sudo`).

## 1. Base system, firewall, swap

```bash
apt update && apt -y upgrade
apt -y install openjdk-21-jre-headless postgresql nginx certbot python3-certbot-nginx rsync

ufw allow OpenSSH
ufw allow 'Nginx Full'          # 80 + 443 only; the Java ports stay closed
ufw --force enable

# 2 GB swap: a safety cushion so a memory spike slows the server down instead of killing it
fallocate -l 2G /swapfile && chmod 600 /swapfile && mkswap /swapfile && swapon /swapfile
echo '/swapfile none swap sw 0 0' >> /etc/fstab

java -version                   # must say 21
```

## 2. Database

```bash
DBPASS=$(openssl rand -base64 24 | tr -d '/+=')
echo "Database password: $DBPASS"      # keep it, it goes into the env file below
sudo -u postgres psql -c "create user smartdine with password '$DBPASS';"
sudo -u postgres psql -c "create database smartdine owner smartdine;"
```

The tables are created by the application itself on first start (Flyway migrations).

## 3. The SmartDine API service

```bash
useradd --system --home /opt/smartdine --shell /usr/sbin/nologin smartdine
mkdir -p /opt/smartdine /etc/smartdine
```

Settings and secrets (only root and the service can read this file):

```bash
cat > /etc/smartdine/smartdine.env <<EOF
SPRING_PROFILES_ACTIVE=prod
SERVER_ADDRESS=127.0.0.1
SERVER_PORT=8081
SERVER_SERVLET_CONTEXT_PATH=/smartdine
DB_HOST=localhost
DB_NAME=smartdine
DB_USER=smartdine
DB_PASSWORD=$DBPASS
JWT_SECRET=$(openssl rand -base64 48)
PLATFORM_ADMIN_PASSWORD=CHANGE-ME-to-a-strong-password
CORS_ALLOWED_ORIGINS=https://smartdine.rubsaltech.com,https://*.rubsaltech.com
EOF
chown root:smartdine /etc/smartdine/smartdine.env && chmod 640 /etc/smartdine/smartdine.env
nano /etc/smartdine/smartdine.env     # set PLATFORM_ADMIN_PASSWORD
```

`prod` profile: no SQL/DEBUG logging (the old server ran the `dev` profile, which writes every
SQL query to the log), and the server refuses to start if a secret is missing.

The service:

```bash
cat > /etc/systemd/system/smartdine.service <<'EOF'
[Unit]
Description=SmartDine API
After=network.target postgresql.service
Requires=postgresql.service

[Service]
User=smartdine
WorkingDirectory=/opt/smartdine
EnvironmentFile=/etc/smartdine/smartdine.env
# -Xmx caps this app's memory so it can never take the whole server down.
ExecStart=/usr/bin/java -Xms256m -Xmx768m -XX:+ExitOnOutOfMemoryError -jar /opt/smartdine/smartdine.war
SuccessExitStatus=143
Restart=always
RestartSec=10

[Install]
WantedBy=multi-user.target
EOF
systemctl daemon-reload
systemctl enable smartdine
```

Upload the WAR from your Windows PC (PowerShell):

```powershell
scp "E:\RUBSAL 2.0\smartDine\dev\smartdine\target\smartdine.war" root@72.61.81.84:/opt/smartdine/smartdine.war
```

Start it and watch it come up (first start ~30-60 s, it creates the tables):

```bash
chown -R smartdine:smartdine /opt/smartdine
systemctl start smartdine
journalctl -u smartdine -f          # wait for "Started SmartdineApplication", then Ctrl+C
curl -s -o /dev/null -w "%{http_code}\n" -X POST -H "Content-Type: application/json" \
     -d '{"email":"x@y.z","password":"x"}' http://127.0.0.1:8081/smartdine/auth/login   # 400 = API works
```

## 4. Website files (admin panel + POS)

```bash
mkdir -p /var/www/smartdine
```

From Windows (PowerShell), upload the build, then put it in place on the server:

```powershell
scp -r "E:\RUBSAL 2.0\smartDine\SmartDine_React_Frontends\smartdine-backoffice\dist" root@72.61.81.84:/tmp/sd-dist
```

```bash
rsync -a --delete /tmp/sd-dist/ /var/www/smartdine/ && rm -rf /tmp/sd-dist
```

## 5. nginx + HTTPS

```bash
cat > /etc/nginx/sites-available/smartdine <<'EOF'
server {
    listen 80;
    server_name smartdine.rubsaltech.com;

    root /var/www/smartdine;
    index index.html;
    client_max_body_size 8M;

    # Live order events (WebSocket) for the POS / admin panel
    location /smartdine/ws/ {
        proxy_pass http://127.0.0.1:8081;
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
        proxy_set_header Host $host;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_read_timeout 3600s;
    }

    # The API
    location /smartdine/ {
        proxy_pass http://127.0.0.1:8081;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_read_timeout 60s;
    }

    # The admin panel / POS (single-page app)
    location / {
        try_files $uri $uri/ /index.html;
    }
}
EOF
ln -sf /etc/nginx/sites-available/smartdine /etc/nginx/sites-enabled/smartdine
rm -f /etc/nginx/sites-enabled/default
nginx -t && systemctl reload nginx

certbot --nginx -d smartdine.rubsaltech.com --redirect -m you@rubsaltech.com --agree-tos -n
```

DNS: `smartdine.rubsaltech.com` must point (A record) to the VPS IP before running certbot.
If the IP did not change with the reinstall, nothing to do.

Open https://smartdine.rubsaltech.com and register / log in.

## 6. Daily database backup (keeps 14 days)

```bash
mkdir -p /var/backups/smartdine && chown postgres /var/backups/smartdine
cat > /etc/cron.d/smartdine-backup <<'EOF'
30 3 * * * postgres pg_dump -Fc smartdine > /var/backups/smartdine/smartdine-$(date +\%F).dump && find /var/backups/smartdine -name '*.dump' -mtime +14 -delete
EOF
```

Copy a dump to your PC from time to time (a VPS reinstall deletes them too):
`scp root@72.61.81.84:/var/backups/smartdine/*.dump .`
Restore: `sudo -u postgres pg_restore -d smartdine --clean --if-exists file.dump`

## Updating later

```powershell
scp "E:\RUBSAL 2.0\smartDine\dev\smartdine\target\smartdine.war" root@72.61.81.84:/opt/smartdine/smartdine.war
```
```bash
systemctl restart smartdine && journalctl -u smartdine -f
```

Website: upload `dist` again as in step 4.

## Useful commands

| What | Command |
|---|---|
| Is it running? | `systemctl status smartdine` |
| Live log | `journalctl -u smartdine -f` |
| Last errors | `journalctl -u smartdine --since "1 hour ago" -p err` |
| Memory per app | `systemctl status smartdine \| grep Memory` / `free -h` |
| Restart | `systemctl restart smartdine` |

## Adding another Java application

Same pattern, next free port:

1. `useradd --system --home /opt/APP --shell /usr/sbin/nologin APP`, `mkdir /opt/APP /etc/APP`
2. `/etc/APP/APP.env` with `SERVER_ADDRESS=127.0.0.1`, `SERVER_PORT=8082` (8083, ...) and its own DB user/database.
3. Copy `smartdine.service` to `APP.service`, change names, paths and `-Xmx`.
4. nginx: a new `server { server_name app.rubsaltech.com; ... proxy_pass http://127.0.0.1:8082; }` + `certbot --nginx -d app.rubsaltech.com`.

Memory budget: every app needs about its `-Xmx` + 200 MB, PostgreSQL about 300-500 MB,
the system about 300 MB. Keep the total under the VPS RAM (`free -h`).
