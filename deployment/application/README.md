# NPV application deployment (VPS, local Docker)

Runs on the VPS itself, next to the infrastructure project in `/opt/npv/infrastructure`
(mysql, elasticsearch, openbao). Nothing here replaces or recreates infrastructure.

## Endpoint matrix

| Component | Docker DNS : port | Host binding | Public URL | Networks | Depends on |
| --- | --- | --- | --- | --- | --- |
| npv-web (customer SPA) | npv-web:8080 | 127.0.0.1:8480 | https://npv.pario.ng | edge | browser → API |
| npv-web-admin (admin SPA) | npv-web-admin:8080 | 127.0.0.1:8481 | https://npv-admin.pario.ng | edge | browser → API |
| api-gateway | api-gateway:8490 | 127.0.0.1:8490 | https://npv-api.pario.ng | app, edge | user, file, document, management, search |
| cdn-service | cdn-service:8900 | 127.0.0.1:8900 | https://npv-api.pario.ng/cdn/ only | app, edge | npv-cdn-files volume (ro) |
| npv-authorization-server | npv-authorization-server:8590 | none | none | app, data | mysql |
| npv-file-service | npv-file-service:8591 | none | via gateway `/api/v1/files/**` | app | user-service, npv-cdn-files volume |
| npv-user-service | npv-user-service:8592 | none | via gateway `/api/v1/user/**` | app, data | auth-server, notification, mysql |
| npv-document-service | npv-document-service:8593 | none | via gateway `/api/v1/property/**` | app, data | user, notification, search, mysql |
| npv-management-service | npv-management-service:8594 | none | via gateway `/api/v1/subscription/**` | app, data, edge | auth-server, mysql, api.paystack.co |
| npv-search-service | npv-search-service:8595 | none | via gateway `/api/v1/search/**` | app, data | management, mysql, elasticsearch (HTTPS) |
| npv-notification-service | npv-notification-service:8596 | none | none | app, data, edge | mysql, mail.pario.ng:587 |
| mysql (infra) | mysql:3306 | none | none | data (internal) | — |
| elasticsearch (infra) | elasticsearch:9200 HTTPS | none | none | data (internal) | — |
| openbao (infra) | — | 127.0.0.1:8200 | none | secrets | used by operator scripts only |

Browser-facing API base (build-time, Vite): `VITE_API_BASE_URL=https://npv-api.pario.ng/api/v1/`.
Signed file links: `CDN_PUBLIC_URL=https://npv-api.pario.ng/cdn`. Gateway CORS:
`NPV_CORS_ALLOWED_ORIGINS=https://npv.pario.ng,https://npv-admin.pario.ng` (bearer tokens,
no cookies). Internal URLs are set as environment variables in `docker-compose.yml`; every
source default stays `localhost` so local development is unchanged.

## First deployment

| # | Who | Step |
| --- | --- | --- |
| 1 | agent | `deployment/application/build.sh` (all images tagged with the commit) |
| 2 | operator | OpenBao unsealed; `sudo python3 /opt/npv/scripts/provision/service-identities.py` |
| 3 | operator | `sudo python3 deployment/application/operator/seed-application-secrets.py` (asks for provisioner token, SMTP password, Paystack **test** key; generates the rest; never overwrites) |
| 4 | operator | `sudo deployment/application/operator/install.sh secrets` (config trees + Elasticsearch cert copy from `tls/elasticsearch/server.crt`; `install.sh es-cert` repeats only the copy) |
| 5 | agent | `NPV_RELEASE=<rev> deployment/application/deploy.sh`, then check logs and internal connectivity |
| 6 | operator | `sudo deployment/application/operator/install.sh nginx` (backs up vhosts, `nginx -t`, graceful reload) |
| 7 | agent | public verification (TLS, routing, CORS, journeys) |
| 8 | operator | `sudo python3 deployment/application/operator/bootstrap-super-admin.py` (first SUPER_ADMIN; prompts email, names, hidden password; writes `admin_users` + auth `users`; locks the public seed account `super.admin@email.com`; re-run resets that admin) |
| 9 | operator | only if a sign-up failed before 193d1ca: `sudo python3 deployment/application/operator/remove-orphan-signup.py` (removes a USER-role auth login with no user-service profile, so that email can sign up again) |

Migrations `V20261207100000` (document) and `V20261207210000` (notification) each add one
nullable column. Both services run `ddl-auto: update` and the runtime accounts hold ALTER
(PARAAAA-16), so the columns are added on first start; verify them after step 5.

## Rollback

* Application: `NPV_RELEASE=<previous> deployment/application/deploy.sh` (old images kept).
* Edge: `sudo deployment/application/operator/install.sh nginx-rollback` restores the latest
  vhost backup (503 maintenance pages) from `/opt/npv/releases/nginx-backup/`.
* Data: nightly encrypted backups (`docs/deployment/backup-recovery.md` on
  `infrastructure/paraaaa-14`); take an on-demand backup before step 5 of a schema-changing release.
