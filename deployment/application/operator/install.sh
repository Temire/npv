#!/usr/bin/env bash
# Root-only steps of the NPV application deployment. Run from the repository root:
#   sudo deployment/application/operator/install.sh secrets   # materialize config trees (+ es-cert)
#   sudo deployment/application/operator/install.sh es-cert   # only copy the Elasticsearch certificate
#   sudo deployment/application/operator/install.sh nginx     # switch vhosts from 503 to the app
#   sudo deployment/application/operator/install.sh nginx-rollback
# Prerequisites: OpenBao unsealed; service identities fresh
# (sudo python3 /opt/npv/scripts/provision/service-identities.py); application secrets
# seeded (sudo python3 deployment/application/operator/seed-application-secrets.py).
set -euo pipefail
[[ $EUID -eq 0 ]] || { echo "run as root" >&2; exit 1; }
here="$(cd "$(dirname "$0")/.." && pwd)"
configtree=/opt/npv/scripts/secrets/service-configtree.py
backup_root=/opt/npv/releases/nginx-backup

DB=(spring.datasource.url spring.datasource.username spring.datasource.password)
JWT=security.jwt.secret-key
declare -A REQUIRED=(
  [npv-authorization-server]="$JWT ${DB[*]}"
  [npv-user-service]="$JWT springdoc.swagger-ui.oauth.clientSecret ${DB[*]}"
  [npv-notification-service]="$JWT notification.otp.secret spring.mail.password ${DB[*]}"
  [npv-file-service]="$JWT app.cdn.link-signing-secret"
  [cdn-service]="app.cdn.link-signing-secret"
  [npv-document-service]="$JWT search-service.index-token certificate.signing-key ${DB[*]}"
  [npv-management-service]="$JWT payment.api-key springdoc.swagger-ui.oauth.clientSecret ${DB[*]}"
  [npv-search-service]="$JWT search.index.service-token ${DB[*]} spring.elasticsearch.uris spring.elasticsearch.username spring.elasticsearch.password"
)

secrets() {
  local failed=0
  for svc in "${!REQUIRED[@]}"; do
    # shellcheck disable=SC2086
    if python3 "$configtree" "$svc" ${REQUIRED[$svc]}; then echo "ok   $svc"; else echo "FAIL $svc"; failed=1; fi
  done
  es_cert || failed=1
  return $failed
}

# The search service trusts the Elasticsearch node certificate (public, not secret).
# The infrastructure provisioner stores it as server.crt (self-signed, CN=elasticsearch).
es_cert() {
  local src=/opt/npv/configuration/tls/elasticsearch/server.crt
  if install -m 0644 "$src" /opt/npv/releases/elasticsearch-ca.crt; then
    echo "ok   Elasticsearch certificate"
    openssl x509 -in /opt/npv/releases/elasticsearch-ca.crt -noout -subject -enddate -fingerprint -sha256
  else
    echo "FAIL copy Elasticsearch certificate; files present (names only):"
    ls /opt/npv/configuration/tls/elasticsearch; return 1
  fi
}

nginx_install() {
  local ts; ts=$(date +%Y%m%d%H%M%S)
  mkdir -p "$backup_root/$ts"
  cp -a /etc/nginx/sites-available/npv{,-admin,-api}.pario.ng "$backup_root/$ts/"
  [[ -f /etc/nginx/snippets/npv-proxy.conf ]] && cp -a /etc/nginx/snippets/npv-proxy.conf "$backup_root/$ts/"
  install -m 0644 "$here/nginx/npv-proxy.conf" /etc/nginx/snippets/npv-proxy.conf
  for h in npv.pario.ng npv-admin.pario.ng npv-api.pario.ng; do
    install -m 0644 "$here/nginx/$h.conf" "/etc/nginx/sites-available/$h"
  done
  if nginx -t; then
    systemctl reload nginx && echo "nginx reloaded; backup in $backup_root/$ts"
  else
    echo "nginx -t failed: restoring $ts" >&2; restore "$backup_root/$ts"; exit 1
  fi
}

restore() {
  local dir=$1
  for h in npv.pario.ng npv-admin.pario.ng npv-api.pario.ng; do cp -a "$dir/$h" /etc/nginx/sites-available/; done
  nginx -t && systemctl reload nginx && echo "restored $dir"
}

case "${1:-}" in
  secrets) secrets ;;
  es-cert) es_cert ;;
  nginx) nginx_install ;;
  nginx-rollback) restore "$(ls -d "$backup_root"/*/ | sort | tail -1)" ;;
  *) echo "usage: $0 secrets|es-cert|nginx|nginx-rollback" >&2; exit 2 ;;
esac
