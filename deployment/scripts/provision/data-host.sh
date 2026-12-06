#!/bin/sh
set -eu
umask 077
test -s /run/npv-secrets/infrastructure/mysql-password
test -s /run/npv-secrets/infrastructure/elastic-password
install -d -m 0750 /opt/npv/data/mysql /opt/npv/data/uploads /opt/npv/data/generated
install -d -m 0750 -o 1000 -g 0 /opt/npv/data/elasticsearch /opt/npv/backups/elasticsearch /opt/npv/configuration/tls/elasticsearch
if [ ! -f /opt/npv/configuration/tls/elasticsearch/server.key ]; then
  openssl req -x509 -newkey rsa:3072 -sha256 -nodes -days 365 -subj /CN=elasticsearch -addext 'subjectAltName=DNS:elasticsearch,DNS:localhost,IP:127.0.0.1' -keyout /opt/npv/configuration/tls/elasticsearch/server.key -out /opt/npv/configuration/tls/elasticsearch/server.crt 2>/dev/null
fi
chown -R 1000:0 /opt/npv/configuration/tls/elasticsearch
chmod 0640 /opt/npv/configuration/tls/elasticsearch/server.key
chmod 0644 /opt/npv/configuration/tls/elasticsearch/server.crt
cd /opt/npv/infrastructure
docker compose -f docker-compose.data.yml config --quiet
docker compose -f docker-compose.data.yml pull
docker compose -f docker-compose.data.yml up -d --wait --wait-timeout 240
