#!/bin/sh
set -eu
cd /opt/npv/infrastructure
case "${1:-status}" in
  start)
    docker compose up -d openbao
    # Deliberately fails until the operator has unsealed and provided an identity.
    python3 /opt/npv/scripts/secrets/infrastructure.py
    sh /opt/npv/scripts/provision/data-host.sh
    ;;
  stop)
    docker compose -f docker-compose.data.yml stop
    docker compose stop
    ;;
  status)
    docker compose ps
    docker compose -f docker-compose.data.yml ps
    ;;
  health) sh /opt/npv/scripts/health/infrastructure.sh ;;
  logs)
    docker compose logs --tail 100
    docker compose -f docker-compose.data.yml logs --tail 100
    ;;
  *) echo 'Usage: infrastructure.sh start|stop|status|health|logs' >&2; exit 2 ;;
esac
