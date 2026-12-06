# Application configuration contract

Application deployment remains deferred until hardcoded secrets are removed.
Do not weaken infrastructure authentication to accommodate current clients.

Use Docker DNS mysql:3306, elasticsearch:9200 (HTTPS), and existing service names
and ports in dependency-inventory.md. Infrastructure has no public database/search
ports. Backend containers join npv-data as needed; only the gateway publishes
127.0.0.1:8490. Gateway joins a separate edge bridge to support loopback publishing.
The native Nginx sites currently return maintenance 503; switch the API location
to proxy_pass http://127.0.0.1:8490 only after readiness is established. Forward
Host, X-Real-IP, X-Forwarded-For and X-Forwarded-Proto; use 60s connect/read/send
timeouts. Block Actuator paths. The provisional upload limit is 25 MiB and must
be reconciled with backend limits before enabling document uploads.

Both Vite frontends build outside the VPS and deploy static assets into separate
/opt/npv/releases locations. Nginx should use try_files $uri $uri/ /index.html,
cache immutable hashed assets for a year, and avoid caching index.html. Preserve
the existing API path prefixes. No frontend secrets can be hidden in Vite bundles.

KV v2 uses secret/npv/staging/backend/{actual-service-name}; key names are exact
Spring property names. Mount the generated configuration tree read-only at
/run/secrets/config with SPRING_CONFIG_IMPORT=configtree:/run/secrets/config/.
Mandatory import must not use optional:. The injection script requires an explicit
mandatory-property list, rejects unsafe filenames/non-scalar values, and revokes
its short-lived token after retrieval. Containers run as UID/GID 10001. Confirm
that each image supports that identity before using the template.

Bootstrap identity files belong only in /run/npv-secrets/identities/{service}/,
with root-only role-id and secret-id files. Provision them through a restricted
operator/provisioner workflow; never put IDs/tokens in Compose environment values.
Changing the generation symlink does not update existing bind mounts: recreate
the affected service after preparing the new generation, verify it, revoke old
credentials, then clean old tmpfs generations. Do not rotate while OpenBao is
sealed. Host restart requires operator unseal and runtime re-materialization.

MySQL will use six separate schemas and non-root runtime users. Their grants and
credentials are pending initialization. Migration permissions are separate from
runtime SELECT/INSERT/UPDATE/DELETE; application-phase work must replace implicit
Hibernate DDL with reviewed migrations. Elasticsearch needs a properties-index
role, authenticated HTTPS and trusted server certificate. Explicit mappings,
keyword certificate number fields, templates/analyzers and idempotent index setup
remain application-phase validation requirements.

Compatibility selection: MySQL 8.4 LTS is within the documented Connector/J 8+
server range; Elasticsearch 8.19 retains the 8.x client forward-compatibility
contract for the inspected 8.13.4 client. This is a selection rationale, not a
successful application integration test. Pinned images must pass real connectivity
tests after credentials are stored.

References: https://dev.mysql.com/downloads/connector/j/8.4.html and
https://www.elastic.co/docs/reference/elasticsearch/clients/java .
