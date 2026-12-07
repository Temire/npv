#!/bin/bash
# Encrypted local backup of the NPV staging data plane.
# Requires an age recipient (see prepare-backup-key.py) and a materialized MySQL
# option file, which exists only after OpenBao has been unsealed since boot.
# Offsite transfer of the resulting artifact is a separate, still-required step.
set -euo pipefail
umask 077
test -s /opt/npv/configuration/backup-age-recipient
test -s /run/npv-secrets/infrastructure/mysql.cnf
command -v age >/dev/null
cd /opt/npv/infrastructure
work=$(mktemp -d /opt/npv/backups/.work.XXXXXXXX)
trap 'docker compose unpause openbao >/dev/null 2>&1 || true; rm -rf -- "$work"' EXIT HUP INT TERM
stamp=$(date -u +%Y%m%dt%H%M%Sz)

docker compose -f docker-compose.data.yml exec -T mysql mysqldump \
  --defaults-extra-file=/run/secrets/mysql.cnf --single-transaction --routines \
  --events --all-databases > "$work/mysql.sql"
test -s "$work/mysql.sql"

# Preferred: a consistent Raft snapshot through the API. The provisioner token is
# short lived by design, so an unattended run often cannot take one; the fallback
# is a crash-consistent copy of the paused Raft directory, which remains encrypted
# under OpenBao's own barrier and needs the operator's unseal keys to use. Either
# way the archive carries a recoverable copy of the secret store.
if python3 /opt/npv/scripts/backup/openbao-snapshot.py "$work/openbao.snap" 2>/dev/null; then
  openbao_method='raft-api-snapshot'
else
  rm -f "$work/openbao.snap"
  docker compose pause openbao >/dev/null
  tar -C /opt/npv/data -cf "$work/openbao-raft.tar" openbao
  docker compose unpause openbao >/dev/null
  openbao_method='paused-raft-directory-copy'
fi

es() { docker compose -f docker-compose.data.yml exec -T elasticsearch curl --fail \
  --silent --config /run/secrets/elastic.curl \
  --cacert /usr/share/elasticsearch/config/tls/server.crt "$@"; }
# The snapshot repository is registered idempotently before each snapshot.
es -X PUT 'https://localhost:9200/_snapshot/npv-filesystem' \
  -H 'Content-Type: application/json' \
  -d '{"type":"fs","settings":{"location":"/mnt/snapshots"}}' >/dev/null
es -X PUT "https://localhost:9200/_snapshot/npv-filesystem/$stamp?wait_for_completion=true" \
  -H 'Content-Type: application/json' -d '{"include_global_state":false}' \
  > "$work/elasticsearch-result.json"
# Keep the repository bounded; the encrypted archives carry the longer history.
es -X GET 'https://localhost:9200/_snapshot/npv-filesystem/_all' \
  | python3 -c 'import json,sys; print("\n".join(s["snapshot"] for s in json.load(sys.stdin)["snapshots"]))' \
  | head -n -7 | while read -r old; do
      [ -n "$old" ] || continue
      es -X DELETE "https://localhost:9200/_snapshot/npv-filesystem/$old" >/dev/null || true
    done

{ printf 'backup: %s\nhost: %s\nopenbao-method: %s\n' "$stamp" "$(hostname)" "$openbao_method"
  printf 'mysql-create-database-statements: %s\n' "$(grep -c '^CREATE DATABASE' "$work/mysql.sql" || true)"
  printf 'members-sha256:\n'
  # The manifest is excluded: it is being written by this very redirection.
  (cd "$work" && find . -maxdepth 1 -type f ! -name manifest.txt -print0 \
     | sort -z | xargs -0 sha256sum | sed 's/^/  /')
} > "$work/manifest.txt"

target="/opt/npv/backups/npv-$stamp.tar.age"
tar -C / -cf - "${work#/}" opt/npv/data/uploads opt/npv/data/generated \
  opt/npv/infrastructure opt/npv/scripts opt/npv/configuration \
  opt/npv/backups/elasticsearch \
  | age -R /opt/npv/configuration/backup-age-recipient -o "$target.partial"
mv "$target.partial" "$target"
chmod 0400 "$target"
find /opt/npv/backups -maxdepth 1 -type f -name 'npv-*.tar.age' -mtime +14 -delete
printf 'Encrypted backup created: %s (openbao: %s)\n' "$target" "$openbao_method"
