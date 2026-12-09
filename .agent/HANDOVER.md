# HANDOVER — briefing for the incoming VPS-hosted engineering agent

Written 2026-12-09 by PARAAAA-17, at revision `61245d5` on branch `dev`. Read this
once, in full, together with `.agent/PROJECT.md` and `.agent/CHECKOUT.md`. After
that, retrieve from `.agent/` only what a task needs.

## 1. Orientation sequence for every task

1. Read the assigned Paperclip task and its acceptance criteria.
2. Confirm project identity and working directory.
3. Verify Git branch, revision and working-tree state.
4. Read `.agent/PROJECT.md`.
5. Read `.agent/CHECKOUT.md`.
6. Consult `.agent/HANDOVER.md` (this file) during the migration.
7. Retrieve further project intelligence only when it is relevant —
   `ARCHITECTURE.md`, `CODEBASE_MAP.md`, `DECISIONS.md`, `MEMORY.md`,
   `HISTORY.md`, `tasks/`. Do **not** load them all every run.
8. Inspect the minimum necessary current source.
9. Implement and verify.
10. Update `.agent/CHECKOUT.md`, and `MEMORY.md`/`DECISIONS.md`/`HISTORY.md` when
    something durable was learned, decided or finished.

Where documentation conflicts with the implementation, verify the source and
correct the documentation. Write checkpoints incrementally, not as an
end-of-session summary: after a milestone, before a long or interruptible
operation, on a blocker, on learning something important, before switching
projects, before ending incomplete work, when nearing a context limit, and at
completion.

## 2. What has been accomplished

* A nine-service Spring Boot backend and two React SPAs, feature-complete against
  the supplied reference templates, with **Board visual acceptance recorded on
  2026-12-05** (`b39bdd12`) — do not ask for it again.
* Core journeys verified live on a local stack: registration, login and roles,
  sessions and renewal, password recovery with real mail, upload with signed byte
  equality, property submission, review, resubmission, approval, certificate
  issue and public verification, free and paid search, reports, subscriptions,
  upgrades, cancellations and refunds in Paystack test mode.
* A provider-agnostic secrets layer, phases 1–4, pushed to `origin/dev`
  (`e074169`), with key versioning for the three keys that cannot be swapped in
  place and hot reload for the one that can.
* A fully provisioned VPS: TLS on three domains, hardened host, OpenBao under
  operator custody, MySQL with the complete 30-table schema and seed rows,
  Elasticsearch, nightly encrypted backups with a verified restore, and
  loopback-only operator database access. On branch `infrastructure/paraaaa-14`.

Maturity, stated plainly: **the product is built and reviewed; it is not
deployed.** Nothing has run on the VPS except infrastructure.

## 3. Prioritised backlog

| # | Work | Why it is first |
| --- | --- | --- |
| 1 | **Deploy the application to the VPS.** Reconcile the two OpenBao layouts, provide the 15 secrets through the config tree, apply migrations `V20261207100000` and `V20261207210000` (document-service explicitly — it has no Flyway runner), replace `localhost` upstreams with Compose DNS names, build and serve both SPAs behind the existing nginx, remove the 503 maintenance page. | Everything else is already paid for. This is the only thing between the project and a usable staging system. Start from `deployment/templates/application-compose.yml` on `infrastructure/paraaaa-14`. |
| 2 | **Close the authorization posture.** The security chains in document, management, search, user, cdn and the gateway end in `permitAll()`; authorization is enforced by in-service JWT filters and explicit owner/role checks. Make the perimeter deny by default, keep the in-service checks, and add negative cross-user and role tests. Also `@CrossOrigin(origins="*")` on `UserApi`, gateway CORS `allowedOrigins: *`, and unauthenticated full Actuator health detail on gateway and management (block Actuator at nginx). | The oldest open risk in the project, and a public deployment is what makes it real. |
| 3 | **Secure the Elasticsearch client.** `ElasticSearchConfig` builds HTTP clients with no TLS and no credentials. | A deployed search service must not reach an unauthenticated index. |
| 4 | Offsite backups (Board-deferred). Today the encrypted archives **and** the age identity that decrypts them both live on the VPS, so losing the VPS loses both. | Single point of total loss. |
| 5 | Rotate the exposed Google Maps browser key and restrict it to the deployed domains. The Board chose "leave as is for now" on 2026-12-06; re-raise before go-live. | It is public in repository history via PR #7. |
| 6 | Secrets phase 5 (dynamic database credentials) — optional, off by default, needs a deliberate decision and the provider's database engine. | Explicitly deferred; implemented only to the fallback boundary. |
| 7 | Technical debt, in no particular order: `backend/npv-auth-service/` is untracked dead weight — decide and delete; `PaymentLog` stores status and currency as ordinals; `subscription_cycle_mapping` id 1 is an orphan; the admin create/update-plan API has no allowance or result-cap fields so a new plan is unmetered; the legacy `CHANGE_PASSWORD` branch; mobile admin table actions still need horizontal scrolling; no CI, no application Dockerfiles, no automated deploy or rollback. | Known, recorded, none blocking. |
| 8 | Product decisions still open: the one-time search allowance cap and bundling; survey-plan-number capture (no field exists, deliberately not invented); the brand name "My Property Vault"; the five decisions at the end of `findings/secrets-externalization-audit.md`. | Need the client, not engineering. |

## 4. Known defects and technical debt

Nothing is known-broken in the application. The live-found defects of PARAAAA-11
through PARAAAA-13 were all fixed and re-verified. The standing debt is item 7
above plus the architectural risks listed at the end of
`.agent/ARCHITECTURE.md`. Two behaviours that look like defects and are not:
duplicate `npv-user-service` directories under `/run/npv-secrets/backend` (stale
generation, identical values, stable symlink), and OTP `key_id` moving to the
active pepper on consumption (documented scrub).

## 5. Infrastructure, environment and secrets

* Domains `npv.pario.ng`, `npv-admin.pario.ng`, `npv-api.pario.ng` on one Contabo
  Ubuntu 24.04 host. UFW 22/80/443 only; MySQL and Elasticsearch have no host
  listener; OpenBao is loopback-only.
* **Secrets are never values in this repository.** Every secret property is a bare
  `${VAR}`, so a secret-bearing service **fails to start when nothing provides
  them** — expect that as the first symptom of a misconfigured deployment. The
  only exception is `app.cdn.link-signing-secret`, which boots and fails closed in
  code instead.
* `infra/secrets/manifest.json` is the contract: 15 secret properties, 23
  materialized files, eight services (api-gateway deliberately gets none).
  `infra/secrets/materialize.ps1 -Check` validates it. `PUBLICATION.md` lists the
  environment variable names a deployment must supply.
* **The two OpenBao layouts differ and are unreconciled.** Local dev: mount `npv`,
  paths like `shared/jwt`, materialized by `infra/secrets/materialize.ps1`. VPS:
  mount `secret/`, paths `npv/staging/{infrastructure,backend,validation}/…`,
  materialized by `deployment/scripts/secrets/service-configtree.py` into
  `/run/npv-secrets`. The VPS vault feeds infrastructure and database credentials
  only. "Production runs on OpenBao" is not yet literally true.
* No service talks to OpenBao. A changed value needs materialize plus restart, or
  the loopback reload endpoint on cdn-service/npv-file-service.
* OpenBao unseal keys and the root token are **operator-held by design**. Never
  request or accept them. A reboot needs exactly one operator command (unseal,
  twice); the ordered recovery sequence is in
  `docs/deployment/server-operations.md` on `infrastructure/paraaaa-14`.
* Service AppRole secret ids live 24h / 10 uses, so expect `provisioning-chain.sh`
  to report them past their life and run `service-identities.py` before deploying
  services.
* Payments are Paystack **test mode**. No live money has moved. Do not make a real
  purchase without explicit authorization.

## 6. Work that must not be repeated

* The 40-template visual parity pass and the Board review package. Acceptance is
  recorded.
* The live payment, lifecycle, upload, recovery, paid-search and key-rotation
  regressions. They passed with recorded scope limits; re-running them needs the
  `.local-run` probe harness, which is not migrating.
* VPS base provisioning, TLS issuance, OpenBao initialization and durable identity
  setup. All complete and verified; re-running them spends operator interventions.
* The VPS schema derivation. 30 tables are applied and signature-matched. The four
  "apply explicitly" SQL files are satisfied by construction on these schemas and
  were correctly not run — check the condition before running them anywhere.
* Trying to publish a Docker host port for a container on an internal network, or
  adding Spring Cloud Vault, or moving `ddl-auto` to `validate`/`none`. All three
  were tried or proposed and rejected with reasons (D-071, D-092, D-093).

## 7. Areas needing verification by the receiving agent

* Every absolute path marked *workstation-only* in `.agent/MEMORY.md`, and the
  build commands in `.agent/PROJECT.md`: they were validated on a Windows host
  with a specific JDK and Maven, not on Linux. Establish and record the Linux
  equivalents in your first run.
* Whether the untracked `backend/npv-auth-service/` directory exists at all in a
  fresh clone (it should not — it is not in Git).
* Node version for the two SPA builds: neither manifest declares engines and there
  is no `.nvmrc`.
* The VPS reboot path: encrypted swap and the full ordered recovery sequence have
  never been exercised, deliberately, because a reboot seals OpenBao.
* Elasticsearch index mappings/templates and idempotent index bootstrap were never
  verified.

## 8. Information that could not be recovered or did not migrate

* **Paperclip issue threads, comments, task documents and work products.** The
  closeout checklists, review-package registrations, handover documents and all
  Board questions and answers live in the previous Paperclip instance's database.
  What mattered has been distilled into `.agent/`; the threads themselves are
  gone. Earlier tasks PARAAAA-1 … PARAAAA-8 have no in-repo record beyond what
  `findings/` and `.agent/tasks/checkpoint-log.md` mention.
* **`.local-run/` (~2.6 GB).** Launch scripts, browser fixtures, live probe
  runners, captured evidence JSON, the 160-image Board review package and
  publication tooling. Git-ignored by decision (it holds browser profiles and
  live-test output that can contain tokens) and not migrating. Every "N/N live
  checks" result in the history is unreproducible without rebuilding its probe.
* **Operator files on the previous Windows workstation**, outside Git:
  `~/.npv/vps-mysql-access.md` (VPS database access steps and the admin password),
  `~/.npv/npv-db-baseline-20261208`, `~/.npv/npv-privileges-20261209`. If the
  operator still has that machine these can be re-supplied; otherwise the admin
  database password must be reset through the `*_mig`/root path.
* **Paperclip secret bindings.** `VPS_IP`, `VPS_USER`, `VPS_PASSWORD`,
  `VPS_SSH_PORT` were granted through the previous instance's API and were already
  lost once when the agent adapter changed. They must be re-bound on the new
  instance before any server work. Likewise the two test account credentials used
  for authenticated regression.
* The pinned SSH host key fingerprint for the VPS was held in the local client
  config, not in Git. Re-verify the host identity against an operator-supplied
  fingerprint before trusting a first connection.
* `product-docs/*.pdf` were never text-extracted — no tooling was available. The
  transcribed feedback in `product-docs/user-feedback.md` is the available
  evidence for the certificate and report layouts.

## 9. Ground rules carried forward

* Never record a secret value in a commit, a document, project memory, a comment
  or a command line. Names and identifiers only.
* Preserve unrelated working-tree edits; never destructively reset or force-push.
* Do not reopen a Board-accepted or Board-deferred decision without a new Board
  instruction; `.agent/DECISIONS.md` records which is which.
* Merging PR #9 to `main` is a Board action, as #6/#7/#8 were.
* Distinguish verified from inferred in every report, and say what a test does
  **not** prove.
