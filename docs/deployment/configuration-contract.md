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

MySQL uses six separate schemas with non-root runtime users; these now exist and
are verified. Per schema `<schema>` there are two accounts: `<schema>_rt` holding
only SELECT/INSERT/UPDATE/DELETE/EXECUTE, and `<schema>_mig` additionally holding
DDL. Applications must use the `_rt` identity. This was proved by connecting with
each service's injected credentials: authentication succeeded as the expected
`_rt` user against its own schema, and `CREATE TABLE` was refused. Application
work must therefore replace implicit Hibernate DDL with reviewed migrations run
under the `_mig` identity — `ddl-auto` beyond `validate` will fail at runtime.

The six populated services each carry `spring.datasource.url`,
`spring.datasource.username` and `spring.datasource.password`.
`npv-search-service` additionally carries `spring.elasticsearch.uris`,
`spring.elasticsearch.username` and `spring.elasticsearch.password`. The
dedicated `npv_search` Elasticsearch user is verified: 200 against its own index
and 403 against `_security/user`. Do not use the `elastic` superuser.

`api-gateway`, `cdn-service` and `npv-file-service` have AppRole identities and
policies but no secrets, since they own no database. Requesting a config tree for
them fails closed by design; populate their paths before expecting injection to
succeed.

`secret/npv/staging/shared` is reserved and intentionally empty. Every service
policy already grants read on it, and the injection script does not require it,
so nothing is blocked. Populate it during application work once genuinely shared
values are identified; no placeholder config was invented here.

Elasticsearch runs single-node, so replicas must stay at 0. The
`npv-single-node-defaults` template (priority 200) applies
`number_of_replicas: 0` to `npv-*`, `properties`, `properties-*`,
`certificates*` and `search-*`. An index created outside those patterns with a
replica will leave the cluster yellow. Explicit mappings, keyword certificate
number fields, analyzers and idempotent index setup remain application-phase
requirements.

Compatibility selection: MySQL 8.4 LTS is within the documented Connector/J 8+
server range; Elasticsearch 8.19 retains the 8.x client forward-compatibility
contract for the inspected 8.13.4 client. Real connectivity has since been
verified with the injected credentials for all six services, so the remaining
risk is application-level rather than infrastructure-level: driver behaviour,
schema migration and index mapping still need application-phase testing.

Before any provisioning session that writes secrets, run
`sudo python3 /opt/npv/scripts/provision/refresh-provisioner-token.py`. The
original bootstrap token was short-lived and has expired; that script exchanges
the durable provisioner AppRole for a fresh token at the path the other scripts
already read. It requires the one-time operator step in
`establish-durable-identities.py` to have been run.

References: https://dev.mysql.com/downloads/connector/j/8.4.html and
https://www.elastic.co/docs/reference/elasticsearch/clients/java .
