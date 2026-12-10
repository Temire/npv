# PROJECT — NPV (Nigeria Property Vault)

Project identifier: `4e16c44b-f1e3-4108-ab0e-4ee06bbdfd43`. Repository: `https://github.com/Temire/npv`.

Primary orientation document. Read this, then `.agent/CHECKOUT.md`. During the
VPS migration also read `.agent/HANDOVER.md`. Everything else in `.agent/` is
retrieved only when it is relevant.

Last verified source revision: `61245d5` on branch `dev`. Verified 2026-12-09.

## Identity and business purpose

NPV is a property-registration and verification platform for Nigerian land and
property records, built for Pario Technology Services Limited. A property owner
or agent submits a property with its evidence documents (survey plan plus a
financial record such as a receipt, deed of assignment or contract of sale); an
administrator reviews it; approval issues a **certificate of submission** with a
unique number and an HMAC stamp code, and — only with the owner's public-search
consent — publishes the property to a searchable index. Third parties buy a
search or a report to check a property before transacting, and anyone can check a
certificate's authenticity without signing in.

Product requirements and client feedback live in `product-docs/user-feedback.md`
(large; search it, do not read it whole). The brand name "My Property Vault" was
raised by the client and is **not** confirmed; the code and email templates say
"Nigeria Property Vault".

## Functional scope (implemented)

Registration/login with KYC fields, email OTP and password recovery; bounded
sessions (30-minute inactivity, 12-hour absolute, opt-in 30-day remembered);
property submission with document and photo upload, Google Maps survey-boundary
display and overlap detection; admin review with approve / reject / request
correction and resubmission; certificate issue, print and public verification;
free teaser search plus paid search and paid report with a consumption ledger;
Paystack subscriptions with upgrade, cancellation and refunds (test mode only);
transactional email and OTP; admin portal for users, properties, documents,
plans and refunds.

## Technology stack

* Backend: nine independent Maven projects under `backend/`, Java 17 and 21,
  Spring Boot 3.1.6 / 3.2.0 / 3.2.4 / 3.2.5 / 3.3.2 / 4.0.1 (per-module; see
  `docs/deployment/dependency-inventory.md`). **No parent POM** — each module
  builds on its own.
* Data: MySQL 8 (six schemas), Elasticsearch 8 (`properties` index).
* Frontends: `frontend/npv-web` (customer) and `frontend/npv-web-admin` (admin),
  both React 18, TypeScript 5, Vite 5, React Router 6, MUI 5, Axios, TanStack
  Query.
* Integrations: Paystack (payments/refunds), SMTP `mail.pario.ng:587` STARTTLS as
  `info@pario.ng`, Google Maps JS API (browser key, build-time).
* Secrets: provider-agnostic Spring config tree; OpenBao is today's provider but
  no service depends on it. See `infra/secrets/README.md`.

## High-level architecture

Browser → nginx (VPS) → `api-gateway` (Spring Cloud Gateway, 8490) → services.
Services authenticate with a shared-secret JWT issued by
`npv-authorization-server`; each verifier holds a keyring and resolves the signing
key from the token's `kid`. Service-to-service calls are synchronous HTTP and
forward the caller's bearer, except index writes driven by an owner action, which
present the `X-NPV-Index-Token` service token. Full detail, including security
boundaries and the deployment topology, is in `.agent/ARCHITECTURE.md`.

| Module (`backend/`) | Port | Responsibility | Schema |
| --- | --- | --- | --- |
| api-gateway | 8490 | routing, CORS, Resilience4j | none |
| npv-authorization-server | 8590 | login, JWT issue, password recovery | npv_authorization_server |
| npv-file-service | 8591 | uploads, signs download links | none |
| npv-user-service | 8592 | registration, profile, admin users, sessions | npv_user_service |
| npv-document-service | 8593 | property, documents, approval, certificates | npv_document_service |
| npv-management-service | 8594 | subscriptions, Paystack, refunds, entitlements | npv_management_service |
| npv-search-service | 8595 | Elasticsearch search, paid search, reports | npv_search_service |
| npv-notification-service | 8596 | email and OTP | npv_notification_service |
| cdn-service | 8900 | serves signed file links | none |

`backend/npv-auth-service/` exists on disk but is **untracked and unpublished**;
it is dead weight, not a tenth service. Frontends run on 5174 (customer) and 5175
(admin) in development.

## Constraints that shape engineering decisions

* **Branch SOP (owner directive, PAR-1, 2026-12-09):** `dev` is the development branch for
  all NPV code changes, on every task. Every change is committed to `dev` and pushed to
  `origin/dev`, so GitHub, the clone and the deployed images stay congruent. A task is not
  finished while local `dev` is ahead of `origin/dev`. No feature branches unless the owner asks.
  The agent pushes itself (owner directive): `git push https://github.com/Temire/npv.git dev:dev`.
* Nine independent builds across six Spring Boot versions: any cross-cutting
  dependency has to work on 3.1.6 and 4.0.1, which is why the secrets layer uses
  core Spring only and why shared code is duplicated rather than modularised.
* Secret-bearing services **fail to start with no secrets provided** — every
  secret property is a bare `${VAR}` with no fallback. Two additive migrations
  (`V20261207100000`, `V20261207210000`) must be applied before deploying.
* Deployed MySQL runtime accounts (`<schema>_rt`) hold CREATE/ALTER/INDEX/
  REFERENCES but **not** DROP or TRUNCATE, so additive entity changes self-apply
  under `ddl-auto=update` while removals and renames need `<schema>_mig`.
* Payments are **test mode only**. No live money has moved.
* `.local-run/` (2.6 GB of local QA evidence) and `infra/openbao/.local/` are
  git-ignored and must stay so.

## Implementation maturity

Application: feature-complete against the supplied references, with Board visual
acceptance recorded (2026-12-05) and extensive live verification on a local
stack. Secrets architecture: phases 1–4 done and pushed; phase 5 deliberately not
started. Infrastructure: VPS provisioned, TLS live on three domains, database
schema applied. Application deployment artifacts exist on `dev` (PAR-1); live rollout status is in
`.agent/CHECKOUT.md`. See `.agent/HANDOVER.md` for the backlog.

## Essential commands

VPS (Linux, verified PAR-1; no host JDK/Maven — everything runs in Docker):

```
deployment/application/build.sh [component...]          # images npv/<c>:<short-rev>
NPV_RELEASE=<rev> deployment/application/deploy.sh       # compose project npv-app
docker run --rm -v npv-build-m2:/root/.m2 -v "$PWD/backend/<m>":/src:ro \
  maven:3.9-eclipse-temurin-21 sh -c "cp -r /src /tmp/m && cd /tmp/m && mvn -B test"
```

Root-only operator steps: `deployment/application/README.md`.

Windows workstation (historical):

Backend, per module (Windows host used so far; a fresh shell needs
`JAVA_HOME=…/jdk-21`, and `backend/npv-document-service/.mvn/wrapper` is
incomplete so use an installed Maven rather than `mvnw`):

```
mvn -f backend/<module>/pom.xml test        # tests
mvn -f backend/<module>/pom.xml package     # fat jar
```

Frontends (`frontend/npv-web`, `frontend/npv-web-admin`):

```
npm ci && npm run dev | npm run build | npm run lint   # build = tsc && vite build
```

Secrets (operator, PowerShell):

```
infra/secrets/materialize.ps1 -Check          # validate the manifest, all nine services
infra/secrets/reload.ps1 -Service cdn-service # materialize + hot reload
```

## Supporting documentation

* `.agent/CHECKOUT.md` — live execution checkpoint (read every run).
* `.agent/HANDOVER.md` — migration briefing and prioritised backlog.
* `.agent/ARCHITECTURE.md`, `.agent/CODEBASE_MAP.md` — verified architecture and
  source navigation.
* `.agent/DECISIONS.md` — retained decisions and their rationale.
* `.agent/MEMORY.md` — hard-won engineering knowledge and gotchas.
* `.agent/HISTORY.md` — consolidated activity history; `.agent/tasks/` — per-task
  detail and the archived raw checkpoint log.
* `infra/secrets/README.md` — secrets architecture and rotation procedure.
* `PUBLICATION.md` — required runtime environment variables and migrations.
* `docs/deployment/dependency-inventory.md` — per-module versions, ports, routes.
* `findings/README.md` — status and provenance of the audit documents (several
  are superseded; read that index before trusting any of them).
