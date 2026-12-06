#!/bin/sh
set -eu
umask 077
cd /opt/npv/infrastructure
docker compose pull openbao
image=$(docker compose config --images)
uid=$(docker run --rm --entrypoint id "$image" -u openbao)
gid=$(docker run --rm --entrypoint id "$image" -g openbao)
install -d -m 0700 /opt/npv/configuration/tls/openbao
if [ ! -f /opt/npv/configuration/tls/openbao/server.key ]; then
  openssl req -x509 -newkey rsa:3072 -sha256 -nodes -days 365 -subj /CN=openbao -addext 'subjectAltName=DNS:openbao,DNS:localhost,IP:127.0.0.1' -keyout /opt/npv/configuration/tls/openbao/server.key -out /opt/npv/configuration/tls/openbao/server.crt 2>/dev/null
fi
chown -R "$uid:$gid" /opt/npv/configuration/tls/openbao
chmod 0644 /opt/npv/configuration/tls/openbao/server.crt
install -d -m 0700 -o "$uid" -g "$gid" /opt/npv/data/openbao /opt/npv/logs/openbao
chmod 0755 /opt/npv/infrastructure/openbao
chmod 0644 /opt/npv/infrastructure/openbao/server.hcl
docker compose up -d openbao
cat > /etc/logrotate.d/npv-openbao <<'EOF'
/opt/npv/logs/openbao/audit.log {
  daily
  rotate 14
  compress
  delaycompress
  missingok
  notifempty
  copytruncate
  su root root
}
EOF
echo 'OpenBao deployed. Initialization is reserved for operator recovery custody.'
