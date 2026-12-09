#!/usr/bin/env bash
# Start/upgrade the application stack (no root needed; docker group).
#   NPV_RELEASE=<rev> deployment/application/deploy.sh [service ...]
# Rollback: run again with the previous NPV_RELEASE (recorded in .agent/CHECKOUT.md).
set -euo pipefail
cd "$(dirname "$0")"
: "${NPV_RELEASE:?set NPV_RELEASE to a built image tag}"
export NPV_ES_CA_FILE=${NPV_ES_CA_FILE:-/opt/npv/releases/elasticsearch-ca.crt}
docker compose -p npv-app -f docker-compose.yml up -d --no-build "$@"
docker compose -p npv-app -f docker-compose.yml ps
