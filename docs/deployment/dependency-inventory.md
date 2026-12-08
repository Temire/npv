# NPV staging dependency inventory

Inspected 2026-12-06 for PARAAAA-14. Source: current workspace module POMs,
application configuration, frontend manifests and search client. Application files
were not changed. Concurrent PARAAAA-13 work may change this inventory; reconcile
its committed configuration before deployment.

| Backend module | Java | Spring Boot | Spring Cloud | Port | MySQL schema |
| --- | --- | --- | --- | --- | --- |
| api-gateway | 17 | 3.1.6 | 2022.0.4 | 8490 | none |
| npv-authorization-server | 21 | 3.2.0 | 2023.0.0 | 8590 | npv_authorization_server |
| npv-file-service | 21 | 3.2.4 | 2023.0.0 | 8591 | none |
| npv-user-service | 21 | 3.2.4 | 2023.0.0 | 8592 | npv_user_service |
| npv-document-service | 17 | 3.2.5 | none declared | 8593 | npv_document_service |
| npv-management-service | 17 | 3.2.5 | 2023.0.0 | 8594 | npv_management_service |
| npv-search-service | 17 | 3.3.2 | none declared | 8595 | npv_search_service |
| npv-notification-service | 17 | 4.0.1 | none declared | 8596 | npv_notification_service |
| cdn-service | 21 | 3.2.4 | 2023.0.0 | 8900 | none |

All nine are independent Maven projects. Maven wrapper launchers exist, but no
wrapper distribution properties were found. Pin build images after checking each
module's effective build requirements; do not install JVM/Node build tooling on
the VPS merely to build applications.

Six database consumers use Boot-managed `mysql-connector-j`. Search's local Boot
3.3.2 dependency BOM resolves Connector/J 8.3.0 and Elasticsearch client 8.13.4.
These are client versions, not evidence that a particular server patch is deployed
or supported today. Final server image pins and compatibility checks remain open.
No additional infrastructure dependency has been approved.

Both frontends use React 18, TypeScript 5 and Vite 5, with npm package-lock.json.
Both build using `tsc && vite build` and can be hosted as static SPA assets by Nginx.
Neither manifest specifies Node engines; no .nvmrc or .node-version was found.
Choose and verify a supported Node build image before the application phase.
There are no application Dockerfiles or Compose files in the inspected backend
and frontend trees. `infra/openbao` is concurrent local development work, not a
verified VPS deployment, and must not be overwritten.

## Connectivity and routing

Gateway routes preserve these existing prefixes:

| Destination | Paths |
| --- | --- |
| user | /users/**, /api/v1/user/** |
| file | /file/**, /api/v1/files/** |
| document | /propertys/**, /api/v1/property/** |
| management | /subscriptions/**, /api/v1/subscription/** |
| search | /searches/**, /api/v1/search/** |

Legacy prefixes are rewritten; API prefixes remain intact. Current upstreams use
localhost, which must become Compose DNS names in application configuration.
The API-docs route currently points at the public API domain: review for proxy
recursion before enabling it. Authorization, notification and CDN routing also
need explicit application-phase review. Bind the gateway host port to loopback;
do not publish individual backend or database ports. Block Actuator paths at Nginx.

File and CDN services share `CDN_STORAGE_DIR`; give them the same persistent
upload volume, with write access only where needed. Signed URLs use a shared
link-signing secret. CDN URL and allowed origins must match the staging domains.
Verify upload-size requirements before selecting Nginx limits.

## Data initialization and security contract

User service includes Flyway core/MySQL and seven migration files. Five other
database consumers currently use Hibernate `ddl-auto: update`. Document and
management have migration SQL files without a declared Flyway dependency in their
POMs: do not assume those scripts execute automatically. Create six isolated
schemas/users; applications must not use root. Separate migration privileges from
normal runtime privileges in the next configuration task.

Search uses the `properties` index, consent filtering and exact
`certificateNo.keyword` matching. The current ElasticSearchConfig constructs HTTP
clients without credentials or TLS trust configuration. Secure Elasticsearch
must remain protected; the subsequent application task must add authenticated
HTTPS connectivity. Explicit mappings/templates and idempotent index bootstrap
still require verification before indexing. No app deployment is authorized in
this phase merely to demonstrate connectivity.

Secret categories already audited in `findings/secrets-externalization-audit.md`:
database, JWT, CDN signatures, OAuth client, Paystack, SMTP, OTP HMAC, internal
indexing token, certificate signatures and the frontend Maps key. Reuse that
sanitized audit; do not copy literal local configuration. Previously committed
values require operator-authorized rotation; no external credential was rotated.
Frontend browser configuration is public at build time and cannot hide a secret.

## Verification boundary

No server package, service, volume, firewall rule, TLS certificate or backup has
been provisioned or verified. SSH TCP reachability succeeded. Paperclip grants
all four VPS secret keys through its API, but does not inject the uppercase
variables into this run. The password has not been retrieved or sent.
Trusted host identity verification and operator recovery custody are pending.
