#!/bin/bash
# Run after initialization. Requires an operator-supplied age public recipient.
# Produces encrypted local backups; offsite transfer is a separate required step.
set -euo pipefail
umask 077
test -s /opt/npv/configuration/backup-age-recipient
command -v age >/dev/null
cd /opt/npv/infrastructure
work=$(mktemp -d /opt/npv/backups/.work.XXXXXXXX)
trap 'rm -rf -- "$work"' EXIT HUP INT TERM
docker compose -f docker-compose.data.yml exec -T mysql mysqldump --defaults-extra-file=/run/secrets/mysql.cnf --single-transaction --routines --events --all-databases > "$work/mysql.sql"
python3 - "$work/openbao.snap" <<'PY'
import pathlib, ssl, sys, urllib.request
token=pathlib.Path('/run/npv-secrets/provisioner.token').read_text().strip()
ctx=ssl.create_default_context(cafile='/opt/npv/configuration/tls/openbao/server.crt')
req=urllib.request.Request('https://127.0.0.1:8200/v1/sys/storage/raft/snapshot',headers={'X-Vault-Token':token})
with urllib.request.urlopen(req,context=ctx) as res, open(sys.argv[1],'wb') as dst:
    while block := res.read(1024*1024): dst.write(block)
PY
# Elasticsearch snapshot repository must first be registered and verified.
docker compose -f docker-compose.data.yml exec -T elasticsearch curl --fail --silent --config /run/secrets/elastic.curl --cacert /usr/share/elasticsearch/config/tls/server.crt -X PUT 'https://localhost:9200/_snapshot/npv-filesystem' -H 'Content-Type: application/json' -d '{"type":"fs","settings":{"location":"/mnt/snapshots"}}' >/dev/null
stamp=$(date -u +%Y%m%dt%H%M%Sz)
docker compose -f docker-compose.data.yml exec -T elasticsearch curl --fail --silent --config /run/secrets/elastic.curl --cacert /usr/share/elasticsearch/config/tls/server.crt -X PUT "https://localhost:9200/_snapshot/npv-filesystem/$stamp?wait_for_completion=true" -H 'Content-Type: application/json' -d '{"include_global_state":false}' > "$work/elasticsearch-result.json"
target="/opt/npv/backups/npv-$stamp.tar.age"
tar -C / -cf - "${work#/}" opt/npv/data/uploads opt/npv/data/generated opt/npv/infrastructure opt/npv/scripts opt/npv/configuration opt/npv/backups/elasticsearch | age -R /opt/npv/configuration/backup-age-recipient -o "$target.partial"
mv "$target.partial" "$target"
find /opt/npv/backups -maxdepth 1 -type f -name 'npv-*.tar.age' -mtime +14 -delete
printf 'Encrypted backup created: %s\n' "$target"
