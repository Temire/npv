# Secrets externalization audit and OpenBao plan

Audit only. No application code or configuration was changed for this document.
Date: 2026-12-06. Scope: every `application.yml` in `backend/`, plus the two web apps'
environment surfaces. Secret-bearing settings are named by key path only; no value from
any configuration file is reproduced here.

Evidence scripts: `.local-run/audit-config-keys.cjs` (key path + value shape, values never
printed) and `.local-run/audit-config-env.cjs` (environment-dependent non-secrets).

## 1. What the Board asked

Keep secrets out of plain configuration, in a manager (recommended: OpenBao, runnable in the
existing Docker environment), so a value can be changed centrally and **re-acquired by a running
service** rather than requiring a restart and redeploy for every change.

That splits into three separable problems, and they do not have the same answer:

1. **Storage** — where the value lives instead of `application.yml`. Solvable for everything below.
2. **Delivery** — how a service obtains it at start. Solvable for every backend service.
3. **Live re-acquisition without restart** — solvable for most values, but *not* uniformly: four of
   them have correctness consequences when they change under a running system, and two cannot
   benefit at all. Section 5 is the honest accounting.

## 2. Inventory: secret-bearing settings

Ten configuration files, 213 settings in total. 26 settings are secret-bearing — 23 in main
configuration and 3 test fixtures. They reduce to 9 distinct backend secrets in active use, plus one
inactive (a commented-out TLS keystore password) and the web apps' build-time Google Maps browser key.

| Secret | Key path | Services holding it | Current published form |
| --- | --- | --- | --- |
| Database password | `spring.datasource.password` | authorization-server, document, management, notification, search, user (6) | `${NPV_DB_PASSWORD}` |
| JWT signing/verification key | `security.jwt.secret-key` | authorization-server, document, file, management, notification, search, user (7) | `${NPV_JWT_SECRET}` |
| CDN link-signing secret | `app.cdn.link-signing-secret` | cdn, file (2) | `${CDN_LINK_SIGNING_SECRET:}` |
| Swagger OAuth client secret | `springdoc.swagger-ui.oauth.clientSecret` | management, user (2) | `${NPV_OAUTH_CLIENT_SECRET}` |
| Paystack API key | `payment.api-key` | management | `${PAYMENT_API_KEY}` |
| SMTP password | `spring.mail.password` | notification | `${NPV_MAIL_PASSWORD}` |
| OTP HMAC secret | `notification.otp.secret` | notification | `${NPV_OTP_SECRET}` |
| Index service token | `search-service.index-token`, `search.index.service-token` | document, search (2) | `${NPV_INDEX_TOKEN}` |
| Certificate stamp signing key | `certificate.signing-key` | document | `${NPV_CERTIFICATE_SIGNING_KEY}` |
| TLS keystore password | `server.ssl.key-store-password` (commented out) | user | `${NPV_KEYSTORE_PASSWORD}`, inactive |
| Google Maps browser key | `VITE_GOOGLE_MAPS_KEY` | both web apps | build-time environment variable |

Three more secret-bearing settings sit in `npv-notification-service/src/test/resources/application.yml`
as literals. They are test fixtures against an in-memory database and a local SMTP sink. They should
stay literal and be made obviously fake; they must not be sourced from a secrets manager, because a
test that needs a live secret is a test that cannot run in CI.

### Published versus working copy — a real finding

The **published** tree (`origin/dev`) already carries every secret above as a `${VAR}` reference with
no fallback, so a service fails fast rather than starting on a development credential. The **local
working copy** still has most of them as literals, including the database password, the shared JWT
key, the Paystack test key and the Swagger client secret. Developers run the local copy, so these are
the values actually in daily use, and three of them (JWT key, database password, Paystack test key)
are also present in this repository's git history from before the publication commit.

Consequence for the plan: **moving to OpenBao does not retire the exposed values.** Every secret that
has ever been committed must be rotated as part of the migration, not after it. The same applies to
the Google Maps browser key, which is still live in history.

## 3. Inventory: environment-dependent settings that are not secrets

These are not secrets but are wrong in every environment except a developer's laptop, and they are
still literals. They belong in environment configuration (or OpenBao's non-secret KV space, if the
Board prefers one source of truth), not in the source tree:

- `spring.datasource.url` and `spring.datasource.username` — six services, all pointing at
  `localhost:3306` with a per-service schema name.
- Inter-service base URLs — `user-service.url`, `auth-service.url`, `notification-service.url`
  (document, file, management, user). All `localhost` ports.
- `es.host` (search) — `localhost`.
- `spring.mail.host` (notification) — the production mail host is hardcoded in source.
- `email.templates.otp.otp-page-link` (user) — points at a Netlify host, not the deployed app.
- `app.cdn.url`, `app.cdn.dir`, `app.cdn.allowed-origins` — already externalized by the file/CDN work
  published in PR #8.
- `spring.cloud.gateway.globalcors.corsConfigurations.[/**].allowedOrigins` — set to `*` on the
  gateway. Not a secret; it is an open CORS policy in the component that fronts every service, and it
  should be an environment-specific allowlist. Flagged here because the audit found it; it is a
  separate decision from secrets management.
- `management.endpoint.health.show-details: always` — gateway and management service expose full
  health detail unauthenticated. Also adjacent, also worth a decision.

## 4. What stands in the way (checked, not assumed)

1. **No service can reload configuration today.** Only `api-gateway` has
   `spring-boot-starter-actuator`. The other eight have no actuator, so there is no `/actuator/refresh`
   endpoint and no `@RefreshScope` anywhere. "Change it without a restart" requires adding actuator and
   refresh scope to each service that needs it — this is the bulk of the work, not the OpenBao install.
2. **Spring Boot versions are spread across five minor lines**: 3.1.6 (gateway), 3.2.0, 3.2.4 (three
   services), 3.2.5 (two), 3.3.2 (search) and **4.0.1** (notification). Spring Cloud Vault must match the
   Spring Cloud release train for each Boot line; a single dependency version will not fit all nine, and
   notification-service on Boot 4 needs a different train from the rest. Either align Boot versions first
   or accept per-service dependency sets.
3. **No Spring Cloud Vault or Spring Vault dependency exists anywhere.** (`npv-search-service`'s pom
   matches "vault" only in its description text, "NPV Vault Search Functionality".) This is new
   dependency surface in nine services.
4. **Four services have no Spring Cloud dependency at all** (document, notification, search and, for
   bootstrap purposes, others), so they would gain a bootstrap context they do not currently have.
5. **The web apps cannot be helped by a secrets manager.** `VITE_API_BASE_URL` and
   `VITE_GOOGLE_MAPS_KEY` are read through `import.meta.env` and are substituted by Vite **at build
   time**, baked into the shipped bundle and readable by anyone who loads the site. A browser key is
   not a secret and cannot be made one; the only real control is Google-side domain and API
   restriction plus rotation. Any plan that claims OpenBao protects the maps key is wrong.

## 5. Which secrets can actually change under a running system

This is the part worth the Board's attention, because "no restart" is cheap for some values and
genuinely risky for others.

| Secret | Live re-acquisition | Why |
| --- | --- | --- |
| SMTP password | Safe | Used per send; next send picks up the new value. |
| Paystack API key | Safe | Used per outbound call. |
| Index service token | Safe if rotated in both services together | Document and search must agree; a window where they disagree fails indexing, which is recoverable by the existing admin rebuild endpoint. |
| CDN link-signing secret | Safe with a short window | Rotation invalidates links already issued. Link TTL is 300 s, so the blast radius is ≤5 minutes of previews; acceptable, or hold old+new for one TTL. |
| Swagger OAuth client secret | Safe | Documentation surface only. |
| Database password | **Needs design** | HikariCP holds live connections authenticated with the old credential. Correct answer is OpenBao's database engine issuing short-lived dynamic credentials with Hikari max-lifetime tuned below the lease, not a static password swap. Materially more work than a KV lookup. |
| JWT signing key | **Needs design** | Shared by seven services. A swap invalidates every issued access token at once — every signed-in user is logged out, which directly contradicts the bounded-session work just delivered. Rotation needs a verification keyset (accept previous key for one access-token lifetime) before it can be routine. |
| OTP HMAC secret | **Needs design** | Codes already issued stop verifying. Needs the same accept-previous window, bounded by OTP validity. |
| Certificate stamp signing key | **Needs design, strongest constraint** | Stamp codes are printed on issued certificates and verified later by the public verify page. Rotating the key without retaining prior key versions **permanently breaks verification of every certificate already issued**. This one needs key versioning with the version recorded in the stamp, before rotation is ever enabled. |
| Google Maps browser key | Not applicable | Build-time, public. Restrict and rotate at Google. |
| TLS keystore password | Not applicable | Consumed before the application context exists. |

So: five of eleven can be made live-refreshable cheaply; four need a rotation design before "change it
without a restart" is a safe claim rather than a hazard; two are out of scope by nature.

## 6. Proposed design

- **OpenBao in Docker**, alongside the existing Elasticsearch container, via compose. Dev: file
  storage backend, TLS off on a host-only port, auto-unseal for convenience. Production: raft storage,
  TLS on, manual or KMS unseal, audit device enabled. OpenBao is a fork of HashiCorp Vault and keeps the
  Vault HTTP API, which is what makes the Spring integration below plausible — but it is not an
  advertised Spring integration, so step 1 of the plan is a spike that proves it rather than an
  assumption carried into nine services.
- **Secret layout**, KV v2, one shared path plus one path per service, so a service's policy grants
  only what it needs:
  - `npv/shared/jwt`, `npv/shared/cdn`, `npv/shared/index-token`
  - `npv/<service>/db`, `npv/notification/mail`, `npv/notification/otp`,
    `npv/management/paystack`, `npv/document/certificate`
- **Authentication: AppRole per service.** RoleId in service configuration, SecretId delivered as a
  response-wrapped token by the deployment platform. This moves the trust problem rather than removing
  it — the bootstrap credential is itself a secret, and the Board should know that no secrets manager
  removes that first link.
- **Delivery:** `spring-cloud-starter-vault-config` in the bootstrap context, so values arrive as
  ordinary properties and `application.yml` keeps its existing `${...}` references. No application code
  changes for start-up delivery.
- **Live refresh:** `spring-boot-starter-actuator` plus `@RefreshScope` on the beans holding
  refreshable secrets, refreshed by a secured `/actuator/refresh` call (or Spring Cloud Bus if the
  Board wants fan-out). Dynamic database credentials via OpenBao's database secrets engine with lease
  renewal, handled separately from KV refresh.
- **Fail-fast preserved:** no `${VAR:default}` fallbacks for secrets, as the published tree already
  does. A service that cannot reach OpenBao must refuse to start rather than start insecure.

## 7. Phased plan

| Phase | Work | Risk |
| --- | --- | --- |
| 0 | **Rotate every committed secret** (database password, JWT key, Paystack test key, Swagger client secret, index token, certificate signing key, OTP secret, maps browser key) and restrict the maps key to the deployed domains. Independent of OpenBao and the only phase that removes existing exposure. | Low, but coordinated: JWT rotation logs everyone out; certificate key rotation must wait for phase 4. |
| 1 | **Spike:** OpenBao in Docker, KV v2 + AppRole, prove `spring-cloud-starter-vault-config` against it with **one** service (cdn-service — fewest secrets, no database). Confirm or disprove the compatibility assumption before touching anything else. | Low. Contained; disproving it here is a cheap outcome, not a failure. |
| 2 | Roll KV delivery to the remaining eight services; align Spring Boot/Cloud versions as needed, notification-service (Boot 4) last. Local development keeps working through a documented dev-mode OpenBao and a `.env` path for contributors without it. | Medium. Nine poms, nine start-up paths. |
| 3 | Add actuator + `@RefreshScope` for the five cheaply-refreshable secrets; secure the refresh endpoint. | Medium. |
| 4 | Rotation design for the four hard ones: JWT verification keyset, OTP accept-previous window, CDN overlap window, **certificate stamp key versioning recorded in the stamp**. Then enable rotation for them. | High. Phase 4 contains the only change that can break already-issued certificates; it needs its own review. |
| 5 | Dynamic database credentials via the database secrets engine, Hikari lifetime tuning. Optional — static-password-in-OpenBao is a valid stopping point. | Medium. |
| 6 | Move the non-secret environment settings in section 3 out of source; decide the gateway CORS and health-detail questions. | Low, and independently useful. |

Phases 0, 1 and 6 deliver value on their own and do not commit the Board to the rest.

## 8. Decisions needed from the Board

1. Approve or amend this plan before any code change. Nothing here has been implemented.
2. Phase 0 rotation: who performs it, and when. JWT rotation signs every user out; the maps key change
   is in the Board's Google account.
3. Scope: stop after phase 3 (secrets centralized, cheap values refreshable), or continue through
   phases 4–5 (rotation for the hard values, dynamic database credentials)?
4. Whether non-secret environment settings (section 3) also move into OpenBao for one source of truth,
   or into ordinary deployment configuration.
5. Whether the gateway CORS `*` and unauthenticated health detail become their own tracked task — they
   are adjacent findings, not secrets management.

## Addendum 2026-12-06: provider-agnostic architecture supersedes the Spring Cloud Vault plan

Board direction after this audit: the setup must be provider-agnostic, so OpenBao can be
replaced without incident. The binding mechanism therefore changed, and two findings above
need reading in that light.

- The blocker "Spring Boot spread across 3.1.6/3.2.0/3.2.4/3.2.5/3.3.2/4.0.1 so one
  spring-cloud-vault version will not fit all nine" is RESOLVED, not worked around. There is no
  longer a Spring Cloud dependency to version. Secrets arrive through
  spring.config.import: configtree:, which is core Spring Boot and behaves identically in every
  version listed. notification-service on Boot 4 needs no special treatment.
- The blocker "only api-gateway has actuator so nothing can reload config today" still stands,
  but its fix changed. /actuator/refresh is a Spring Cloud Context endpoint and is not available
  without that dependency. Phase 3 will add a small provider-neutral reload endpoint built on
  core Spring instead, which re-reads the config-tree directory. This is more work than enabling
  an existing endpoint and should be planned as such.
- The key-naming decision in this audit - KV keys named after the environment variables
  application.yml already used - was the right instinct and has been promoted to the contract.
  It now lives in infra/secrets/manifest.json as a provider-neutral logical secret id mapped to
  the Spring property it feeds. The OpenBao-specific mount and path layout stays in
  infra/openbao/secret-layout.json, and the openbao adapter fails loudly if the two drift.

Architecture and switching procedure: infra/secrets/README.md. Decisions: DECISIONS.md
2026-12-06 entries.
