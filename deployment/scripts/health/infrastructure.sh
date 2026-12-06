#!/bin/sh
set -eu
cd /opt/npv/infrastructure
docker compose ps
docker compose -f docker-compose.data.yml ps
curl --cacert /opt/npv/configuration/tls/openbao/server.crt --fail --silent https://127.0.0.1:8200/v1/sys/health
docker compose -f docker-compose.data.yml exec -T mysql mysql --defaults-extra-file=/run/secrets/mysql.cnf -Nse 'SELECT 1'
docker compose -f docker-compose.data.yml exec -T elasticsearch curl --fail --silent --config /run/secrets/elastic.curl --cacert /usr/share/elasticsearch/config/tls/server.crt 'https://localhost:9200/_cluster/health'
docker stats --no-stream --format '{{.Name}} {{.CPUPerc}} {{.MemUsage}}'
free -h
df -h /opt/npv
ss -lnt
