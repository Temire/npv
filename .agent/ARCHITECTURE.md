# ARCHITECTURE — verified technical architecture

Retrieve the heading you need; this is not a read-every-run document. Everything
below is **implemented and in the tree** unless a line says PLANNED or
UNVERIFIED. Verified against revision `61245d5`, 2026-12-09.

## System boundaries

```
browser ──► nginx (VPS, TLS, 3 vhosts, 503 maintenance today)
              │  npv.pario.ng → customer SPA      (PLANNED: not deployed)
              │  npv-admin.pario.ng → admin SPA   (PLANNED: not deployed)
              └─ npv-api.pario.ng → api-gateway:8490 (PLANNED: not deployed)
                        │
      ┌─────────────────┼──────────────────────────────────┐
      ▼                 ▼                                  ▼
 authorization:8590  user:8592  document:8593  management:8594
 search:8595  notification:8596  file:8591  cdn:8900
      │                 │              │            │
      └── MySQL 8 (6 schemas) ─────────┘      Elasticsearch 8 (`properties`)
                                               Paystack · SMTP · Google Maps
```

Three trust zones: the public internet (nginx and the two SPAs), the service
network (gateway plus nine services; no backend port is published externally),
and the data network (MySQL, Elasticsearch, OpenBao — internal only, OpenBao on
loopback). On the VPS only 22/80/443 are reachable; an external probe confirmed
2375/2376/3306/8200/8490/8590-8596/8900/9200/9300 all filtered.

## Service responsibilities

* **api-gateway** (3.1.6, Java 17) — Spring Cloud Gateway, OAuth2 resource
  server, Actuator, Resilience4j. Routes legacy prefixes to current ones and
  passes `/api/v1/**` through intact: user `/users/**` `/api/v1/user/**`, file
  `/file/**` `/api/v1/files/**`, document `/propertys/**` `/api/v1/property/**`,
  management `/subscriptions/**` `/api/v1/subscription/**`, search `/searches/**`
  `/api/v1/search/**`. Holds no secret of its own.
* **npv-authorization-server** (3.2.0) — the sole JWT issuer. Login, admin login,
  session issue/refresh, password recovery (own challenge/proof state in
  `password_recovery`).
* **npv-user-service** (3.2.4) — registration, profile, admin user management,
  notification preferences, support destination, session refresh. The only module
  with a working **Flyway** runner (seven migrations) and the only one that
  declares no `ddl-auto`.
* **npv-document-service** (3.2.5) — properties, documents, submission
  requirements, admin review state machine, certificate composition and stamp,
  approval-time search publication, property overlap geometry.
* **npv-management-service** (3.2.5) — subscription plans and cycles, Paystack
  checkout/verify, upgrades with allowance credit, cancellations, refund dispatch
  and recovery, the entitlement consumption ledger.
* **npv-search-service** (3.3.2) — Elasticsearch free/teaser search, paid search
  with result caps, issued-search storage and report snapshots, index write API
  gated on admin or the service token.
* **npv-notification-service** (4.0.1) — transactional email (multipart HTML plus
  generated plain text) and one-time passcodes. Owns OTP for the whole platform.
* **npv-file-service** (3.2.4) — upload, storage, signs expiring download links.
* **cdn-service** (3.2.4, package `org.pario.cdn`) — serves signed links,
  declares content type from the extension, `inline` for previewable types.

## Important flows

**Submission → approval → searchable.** Owner uploads documents (survey plan plus
one financial record enforced on both sides) → file-service stores and returns a
signed URL → document-service persists the property → admin reviews
(`PropertyReviewTransitions` admits a decision only on PENDING or RESUBMITTED) →
on APPROVED, a certificate of submission is issued and, **after the approval
transaction commits** (`TransactionSynchronization.afterCommit`), the property is
published to Elasticsearch if the owner consented. An index failure never fails
an approval the customer has already been emailed about; the admin re-index
endpoint is the repair. Rejection, resubmission, consent withdrawal and deletion
remove the document.

**Paid search.** Buyer purchases → management records the allowance → search
spends exactly one allowance through management's entitlement API (locking the
allowance row, keyed by a unique `operationKey`, so a retry replays rather than
double-spends) → the query runs with the purchased result cap → results are
stored on `issued_searches` under a unique `requestKey`. The report is built from
the **stored** result ids, never a fresh query, and one snapshot is kept per
search. Replaying a request key with different criteria is refused: one purchase
is one search.

**Refunds.** A refund claim locks the subscription row, then commits a QUEUED
dispatch claim in a `REQUIRES_NEW` transaction carrying a unique merchant
reference **before** contacting Paystack, so a crash or rollback can never
resend. A lost provider response is recovered by looking the reference up
read-only; nothing is ever resubmitted automatically.

**Mail and OTP.** Callers (document approval, authorization recovery, user
welcome/reset/support) call notification `/api/v1/notifications/{send,send-email,
send-otp,verify-otp}`. Passcodes are stored as HMAC-SHA256 with a versioned
pepper, one live code per email+purpose, with expiry, single use, a resend
interval and an attempt cap. SMS is in the request contract and **not
implemented**.

## Persistence

Six MySQL schemas, one per database-owning service, each with a DML runtime
account `<schema>_rt` and a DDL migration account `<schema>_mig`. On the VPS the
runtime accounts hold CREATE/ALTER/INDEX/REFERENCES but not DROP/TRUNCATE, so
additive `ddl-auto=update` changes self-apply and destructive ones cannot. 30
tables total: authorization 4, user 5, document 7, management 10, search 3,
notification 1. The VPS schema was derived by booting each built service against
an empty database, not from hand-written DDL — only user-service actually runs
its migrations; document, management and search carry SQL that nothing executes.
Elasticsearch holds one `properties` index carrying location, title, status and
certificate number only; party details are never indexed and a test asserts it.

## Authentication and authorization

Shared-secret HMAC JWT issued by the authorization server and verified
independently by six services. Each verifier holds a **keyring** and resolves the
key from the token's own `kid`; a token with no `kid` verifies under the legacy id
`v1`, an unknown `kid` is refused like a bad signature, and there is no fallback
to another key. Token roles are authoritative for every user. Sessions: 15-minute
access tokens, 30-minute inactivity and 12-hour absolute caps, or a fixed 30-day
cap when remembered; the signed session deadline survives renewal.

**Architectural risk, unchanged:** the Spring Security chains in document,
management, search, user, cdn and the gateway end in `anyRequest().permitAll()`
(`anyExchange().permitAll()` at the gateway). Authorization is really enforced by
per-request JWT filters and explicit owner/role checks inside the services — live
regressions did observe correct 401/403 refusals — but the perimeter is
permissive by configuration, so one endpoint added without its own check is
unprotected by default. `npv-file-service` is the exception and ends in
`anyRequest().authenticated()`. `npv-user-service`'s `UserApi` still declares
`@CrossOrigin(origins = "*")`, and the gateway's CORS `allowedOrigins` is `*`.

Other boundaries: owner-driven index writes carry no user bearer and present
`X-NPV-Index-Token` (blank configuration disables header access rather than
leaving the index open); the secrets reload endpoint is loopback **and**
no-proxy-header, refusing with 404, because a same-host proxy reaches a
loopback-only check from the internet; stored files are only ever reached through
a freshly signed, expiring link.

## Secrets architecture

Provider-agnostic by construction. Each service imports a Spring config-tree
directory (`spring.config.import: optional:configtree:${NPV_SECRETS_DIR:…}/`) —
core Spring Boot, so identical on 3.1.6 through 4.0.1, and no service depends on
a secrets client. `infra/secrets/manifest.json` maps a logical secret id to the
Spring property it feeds; `infra/secrets/materialize.ps1` is the only
provider-aware component and runs outside the application, with one adapter per
provider in `infra/secrets/providers/` (openbao, env, file). 15 secret properties,
23 materialized files across eight services. Three signing keys (JWT, OTP pepper,
certificate stamp) are **versioned, never replaced**, because durable artefacts
were signed with them; the CDN link-signing secret is hot-reloadable with a grace
window through `POST /internal/secrets/reload`. Full detail:
`infra/secrets/README.md` and `.agent/tasks/PARAAAA-13.md`.

## Infrastructure and deployment topology

VPS: Ubuntu 24.04, 6 vCPU, ~12 GB RAM, 200 GiB. Docker with an internal data
network; nginx terminates TLS for three Let's Encrypt domains and serves a 503
maintenance page; encrypted 4 GiB swap; fail2ban; UFW 22/80/443; OpenBao on
127.0.0.1:8200 over private TLS with Raft storage, sealed after reboot and
unsealed by an operator who alone holds the keys; MySQL and Elasticsearch have no
host listener at all. Operator database access is an SSH tunnel to the
loopback-only systemd relay `npv-mysql-tunnel` (socat on 127.0.0.1:3306, the
container IP resolved per connection) — Docker cannot publish a host port for a
container on an internal network, so this is the mechanism. Nightly encrypted
backups with a verified restore; infrastructure idles at about 1.37 GiB.

Application deployment (PAR-1, 2026-12-09): built artifacts in
`deployment/application/` on `dev` — compose project `npv-app` with networks
`npv-app` (internal, service-to-service), `npv-edge` (loopback publishing and egress
for SMTP/Paystack) and the external `npv-data`. Host bindings are loopback only:
gateway 8490, cdn 8900, customer SPA 8480, admin SPA 8481. nginx proxies
`npv.pario.ng`→8480, `npv-admin.pario.ng`→8481, `npv-api.pario.ng`→8490 with
`/cdn/`→8900. The verified endpoint matrix and the operator/agent run order are in
`deployment/application/README.md` (canonical; not duplicated here). Status of the
live rollout: `.agent/CHECKOUT.md`.

## Architectural risks and constraints

* Permissive security chains, wildcard CORS and unauthenticated full Actuator
  health detail on gateway and management.
* Six Spring Boot versions and two Java targets across nine builds with no parent
  POM; anything cross-cutting must be duplicated or dependency-free.
* `ReloadableSecrets` is duplicated in cdn-service and npv-file-service by
  decision; the two copies must stay identical.
* A `ddl-auto=update` rename or removal silently leaves the old column; Flyway
  migrations containing DROP will fail under the runtime account.
* `PaymentLog` stores status and currency as **ordinals**, so reordering those
  enums reinterprets history. `subscription_cycle_mapping` id 1 is an orphan.
* The admin create/update-plan API has no allowance or result-cap fields, so a
  new plan is unmetered until the database is edited.
* No CI, no application Dockerfiles, no automated deployment or rollback.
