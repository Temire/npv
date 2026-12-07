#!/bin/bash
# Verifies injected config-tree credentials authenticate. Prints no secret values.
set -u
umask 077
for d in /run/npv-secrets/backend/*/; do
  s=$(basename "$d"); [ -L "/run/npv-secrets/backend/$s" ] || continue
  url=$(cat "$d/spring.datasource.url" 2>/dev/null) || continue
  user=$(cat "$d/spring.datasource.username")
  pass=$(cat "$d/spring.datasource.password")
  host=$(echo "$url" | sed -n 's|jdbc:mysql://\([^:/]*\).*|\1|p')
  db=$(echo "$url" | sed -n 's|.*/\([A-Za-z0-9_]*\)\(?.*\)\?$|\1|p')
  tmp=$(mktemp); printf '[client]\nuser=%s\npassword=%s\nhost=%s\n' "$user" "$pass" "$host" > "$tmp"
  docker cp -q "$tmp" npv-data-mysql-1:/tmp/v.cnf 2>/dev/null || docker cp "$tmp" npv-data-mysql-1:/tmp/v.cnf
  out=$(docker exec npv-data-mysql-1 mysql --defaults-extra-file=/tmp/v.cnf -N -B -e "SELECT CURRENT_USER(), DATABASE();" "$db" </dev/null 2>&1)
  rc=$?
  docker exec npv-data-mysql-1 rm -f /tmp/v.cnf </dev/null 2>/dev/null
  rm -f "$tmp"
  if [ $rc -eq 0 ]; then
    echo "$(printf '%-28s' "$s") MySQL AUTH OK   as=$(echo "$out" | awk '{print $1}')  db=$(echo "$out" | awk '{print $2}')"
    # confirm least privilege: runtime user must NOT be able to create tables
    tmp2=$(mktemp); printf '[client]\nuser=%s\npassword=%s\nhost=%s\n' "$user" "$pass" "$host" > "$tmp2"
    docker cp -q "$tmp2" npv-data-mysql-1:/tmp/v2.cnf 2>/dev/null || docker cp "$tmp2" npv-data-mysql-1:/tmp/v2.cnf
    ddl=$(docker exec npv-data-mysql-1 mysql --defaults-extra-file=/tmp/v2.cnf -N -B -e "CREATE TABLE zz_should_fail(i INT);" "$db" </dev/null 2>&1; echo "rc=$?")
    docker exec npv-data-mysql-1 rm -f /tmp/v2.cnf </dev/null 2>/dev/null; rm -f "$tmp2"
    case "$ddl" in *"rc=0"*) echo "$(printf '%-28s' '') WARNING: runtime user can CREATE TABLE";; *) echo "$(printf '%-28s' '') least-privilege OK (CREATE denied)";; esac
  else
    echo "$(printf '%-28s' "$s") MySQL AUTH FAILED: $(echo "$out" | head -1)"
  fi
done
# Elasticsearch, using injected search-service credentials
d=/run/npv-secrets/backend/npv-search-service
if [ -f "$d/spring.elasticsearch.username" ]; then
  eu=$(cat "$d/spring.elasticsearch.username"); ep=$(cat "$d/spring.elasticsearch.password")
  code=$(docker exec npv-data-elasticsearch-1 env EU="$eu" EP="$ep" sh -c 'curl -s -o /dev/null -w "%{http_code}" -k -u "$EU:$EP" https://localhost:9200/properties/_count' </dev/null 2>&1)
  echo "$(printf '%-28s' 'npv-search-service') ES AUTH on properties index: HTTP $code"
  code2=$(docker exec npv-data-elasticsearch-1 env EU="$eu" EP="$ep" sh -c 'curl -s -o /dev/null -w "%{http_code}" -k -u "$EU:$EP" https://localhost:9200/_security/user' </dev/null 2>&1)
  echo "$(printf '%-28s' '') ES privileged endpoint (expect 403): HTTP $code2"
fi
