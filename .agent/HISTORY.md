# HISTORY — consolidated engineering activity

Retained context, consulted only when a question is historical. Milestones are
grouped by engineering theme, not by run. Exact evidence — counts, run ids, probe
scripts, root causes — is in `.agent/tasks/checkpoint-log.md`, which this file
summarises; per-task detail for the recent infrastructure work is in
`.agent/tasks/`. Consolidated 2026-12-09 by PARAAAA-17.

Dates are 2026. Paperclip task ids are `PARAAAA-n`.

## Before the recorded checkpoints (to 2026-11-27)

A static audit of the repository at commit `64b3a74` (branch `dev`) produced the
documents now in `findings/`: repository inventory, architecture overview, feature
completion matrix, defects and gaps, security and operational risks, build/test
assessment, deployment readiness, handover readiness, an MVP requirements matrix,
a sequenced MVP backlog and a UI/UX audit and delivery direction. That audit found
no builds or tests could be run in its environment, flagged permit-all security
chains, wildcard CORS, mixed Java targets, a duplicated authentication codebase
and the absence of any CI or deployment manifest. It also delivered the first
submission-evidence slice (survey plan plus one financial record, enforced on both
sides). Much of it is now superseded by delivery; see `findings/README.md` before
trusting any single statement in it.

PARAAAA-4 through PARAAAA-8 (not individually recorded here) carried the customer
and admin redesign against supplied page-by-page reference templates, and
PARAAAA-7 delivered the agent tooling and token audit now in
`agent-knowledge/OPTIMIZATION_REPORT.md`.

## Application delivery (PARAAAA-9 → PARAAAA-12, 2026-11-28 → 2026-12-06)

**Type safety and lint, 11-28 → 11-29.** Customer lint went 58 errors → 0 (7
warnings) and admin 72 → 0 across both apps, by typing service payloads, shared
component props and dialog callbacks; both production builds and both
`tsc --noEmit` passes green. API URLs, payload construction and routes were
preserved throughout.

**Functional wiring, 11-30 → 12-02.** Subscription settings and Choose Plan were
bound to live plans, checkout and verification; inverted billing-cycle validation,
cycle ownership and repeated finalization were fixed behind a transaction and row
lock. A stale January-2025 authorization JAR was issuing role-less tokens — found
by tracing an admin HTTP 500 — and rebuilding it restored role-bearing tokens.
Admin approval was failing because the owner-profile lookup omitted the
Authorization header; the caller's bearer is now forwarded through API, service
and client. Payload responses were slimmed (`SessionUser`, registration, reviewer
lists) and password hashes removed from serialized entities. Data-portal response
mapping, browse-on-entry, pagination, title query and enum filters were fixed; six
recovery forms, support and notification preferences were wired. A 40-template
review (27 customer, 13 admin) paired every reference screen with the
implementation and found the then-unwired password/recovery handlers and admin
profile save, all subsequently wired.

**Notification and OTP ownership, PARAAAA-10, 12-02.** npv-user-service had been
calling third-party `motp.pythonanywhere.com` for endpoints that did not exist
in-house, and its `VERIFY_OTP` branch called `sendOTP` with no email, so
verification never verified. npv-notification-service now owns OTP: schema
`npv_notification_service`, HMAC-SHA256 storage with a configured pepper, expiry,
single use, resend interval, attempt cap and purpose scoping. HTML mail was being
delivered as raw markup (`SimpleMailMessage.setText`) and is now multipart with a
generated plain-text alternative. Every send had been hanging because STARTTLS was
configured on implicit-TLS port 465. After the Board supplied working mailbox
credentials the transport moved to `mail.pario.ng:587` STARTTLS as `info@pario.ng`
and delivery was proven end to end over IMAPS — a real inbox message, a code that
verified once and failed on reuse. (D-010 … D-016.)

**Payments, PARAAAA-11, 12-02 → 12-04.** Cancellation, upgrade with allowance
credit, refunds and entitlements were completed and hardened: subscription-row
locking before duplicate checks; a durable `REQUIRES_NEW` QUEUED dispatch claim
with a unique merchant reference committed **before** contacting Paystack;
reference-based recovery of a lost provider response, read-only, never resending;
numeric-or-object provider payload parsing; an `EntitlementConsumption` ledger with
a unique `operationKey` that replays instead of double-spending. Verified live in
Paystack **test mode**: 51/51 subscription/upgrade/refund checks, two real
test-mode refunds dispatched. Found live: `POST /api/v1/subscription` returned 500
on the real database because `ddl-auto=update` never removed the legacy NOT NULL
`subscriptions.amount` column — migration `V20261204080000`.

**Search, certificates and paid search, PARAAAA-11, 12-03.** Approval now
publishes an approved, consented property to Elasticsearch after the transaction
commits, with consent withdrawal and deletion removing it and an admin rebuild as
the repair. Paid and free search take an optional certificate number matched
exactly on `certificateNo.keyword`. Paid search stores result identity under a
unique `requestKey` and the report is built from the stored ids. The certificate of
submission is composed server-side with a derived keyed HMAC stamp code, printed
with a dependency-free Code 39 barcode, and the public `/verify-certificate` page
the barcode points at was added — before that, the barcode led to a 404. Found
only because it ran live: the Elasticsearch client had no `JavaTimeModule`, paid
search matched a non-existent `keyword` field, `SearchService.indexProperty` was
an empty method whose endpoint reported success, and the certificate read
"registered by Buyer". Migration `V20261203190000` added the missing
`AGENT_AFFIDAVIT` enum value. (D-021 … D-026.)

**Sessions, 12-04.** Bounded sessions wired end to end: 15-minute access tokens,
30-minute inactivity and 12-hour absolute caps, opt-in 30-day remembered sessions,
a 60-second warning and explicit continuation, with the signed session deadline
unchanged across renewal.

**Visual parity and Board acceptance, PARAAAA-12, 12-04 → 12-05.** All 40
templates paired at 1440 and 390 — 80 comparisons, none unpaired — finding and
fixing six real UI defects (an admin button fill at ~1.3:1 contrast across four
screens, an empty status pill, mangled progress labels, a Current-plan heading
during registration, a misaligned action row, a wrong closed-review reason) plus
an audit-harness CORS bug that had misreported a working screen as broken. The
admin review-state guard was closed (12/12) and a continuous admin document-table
refresh was traced to authorization HOCs built inside render and fixed by hoisting
them to module scope. **Board visual acceptance recorded 2026-12-05**
(`b39bdd12`); it does not need asking again.

**Publication, 12-05 → 12-06.** The remote had ten gitlinks and no `.gitmodules`;
the Board directed ordinary source folders (D-050). Commit `3d1b6c0` replaced them
with real source across 793 paths and opened PR #7, with credential literals
removed from the published `application.yml` files and the required environment
documented in `PUBLICATION.md`. PR #7 was merged by the Board on 12-05.

**File preview and maps, 12-05 → 12-06.** Uploaded images and documents had never
displayed: file-service wrote to one directory while cdn-service served another,
and the shared signing secret was unset, so every stored URL was a 404. Both now
read one `CDN_STORAGE_DIR`; the CDN declares content types and serves previewable
files `inline` under CSP `frame-ancestors`. Admin gained a file preview dialog and
its first map; the customer map was reading the wrong document for its boundary.
New `GET /api/v1/property/{id}/overlaps` backs both maps and hides the other
owner's identity from non-reviewers. The hardcoded Google Maps key moved to
`VITE_GOOGLE_MAPS_KEY` — it had already reached the public repository through PR
#7 and still needs rotating. Published as `487f1eb` and PR #8, merged by the Board
on 12-06. (D-060 … D-063.)

**Secrets audit, 12-06.** A codebase-wide audit of `application.yml` values
produced `findings/secrets-externalization-audit.md`: 10 config files, 213
settings, 26 secret-bearing, 9 distinct active backend secrets. It identified the
blockers that shaped the next task — no reloadable config anywhere, six Spring Boot
versions, no Vault dependency, build-time `VITE_*` values — and the four secrets
that cannot be hot-rotated safely.

## Secrets architecture (PARAAAA-13, 2026-12-06 → 12-08)

Phases 1–4, all five phases designed. **Phase 1:** `spring-cloud-starter-vault-config`
backed out of cdn-service and replaced with a provider-agnostic layer outside the
application — a neutral manifest, one materializer, three adapters (openbao, env,
file) — proven by two instances of the same JAR, same `application.yml`, no
rebuild, fed by different providers and inverting exactly as predicted.
**Phase 2:** the one-line config-tree import rolled to all eight secret-holding
services, with Spring Boot compatibility proven positively and negatively at both
ends of the 3.2.0 → 4.0.1 range. **Phase 3:** rotation without restart for the
link-signing pair, as a plain loopback-and-no-proxy-header controller with a grace
window, 18/18 live. **Phase 4:** key versioning for the three keys that cannot be
swapped in place (JWT `kid`, OTP pepper `key_id`, certificate `stamp_key_id`),
45 live checks across three real restarts. Found in inherited code: a second
constructor leaves Spring without an autowire candidate and the service fails to
start while every unit test passes — context-booting tests were added to five
services to catch that class of break. Found by the live run: a token naming a
retired key returned HTTP 500 instead of 401, so a key retirement would have
looked like an outage (fixed in `1247b10`). **Phase 5 was deliberately not
started.** Landed as `47421b0`, merged with `origin/dev` in `8d6e119` — where
upstream had independently externalized the same secrets and had pointed
`spring.mail.password` at `${NPV_DB_PASSWORD}`, reproducing the 535 failure
root-caused in PARAAAA-10 — and pushed as `e074169`. 268 tests green. No real
secret value was ever generated, replaced or rotated. Detail:
`.agent/tasks/PARAAAA-13.md`.

## VPS infrastructure (PARAAAA-14, 2026-12-06 → 12-08)

A Contabo Ubuntu 24.04 host was audited and provisioned: Docker, nginx, Certbot,
fail2ban, UFW at 22/80/443, encrypted swap, bounded logs, and OpenBao 2.7 on
loopback over private TLS with Raft storage and declarative audit. Let's Encrypt
certificates issued for all three domains (admin last, after the missing A record
was added). SSH host identity was verified against an operator-supplied
fingerprint before any password was used, and OpenBao was initialized by the
operator — the agent has never held an unseal key or the root token. A durable
provisioner AppRole on disk removed the root token from the loop permanently. A
real recurring defect was closed: the provisioning token was periodic with a 24h
period and nothing renewed it, so it lapsed daily and silently degraded the
nightly backup to a raft-directory copy; a systemd timer now refreshes it, and
backup is proven at full strength with a 14/14 verified restore from a fresh
archive. 17/17 identity and least-privilege checks pass. Pushed to branch
`infrastructure/paraaaa-14` (`eb2a26e`), with all 23 deployed scripts verified
byte-identical to their committed blobs. Offsite backups remain deferred. Detail:
`.agent/tasks/PARAAAA-14.md`.

## VPS database (PARAAAA-15 → PARAAAA-16, 2026-12-08 → 12-09)

The six VPS schemas existed and were completely empty. Rather than hand-writing
DDL or trusting migration folders, each of the six built services was booted
against a fresh empty local database and the resulting structure plus first-boot
seed rows was transferred: 30 tables, with column and index signatures compared
on both sides across MySQL 8.0.36 → 8.4.13. Remote operator access was
established as an SSH tunnel to a loopback-only systemd socat relay, after
confirming that Docker cannot publish a host port for a container on an internal
network; port 3306 stays closed. PARAAAA-16 then resolved the one open
recommendation by granting the runtime accounts CREATE, ALTER, INDEX and
REFERENCES — but not DROP or TRUNCATE — on Board instruction to keep
`ddl-auto=update` and widen the database instead: 12/12 pre-change refusals, 54/54
post-change checks, probe tables removed and the schema proven back to baseline.
Detail: `.agent/tasks/PARAAAA-15-16.md`.

## Project intelligence consolidation (PARAAAA-17, 2026-12-09)

Root knowledge files relocated into `.agent/`, the running checkpoint and handoff
logs archived under `.agent/tasks/`, decisions given identifiers and status, this
history consolidated, and a handover briefing written for the VPS-hosted agent.
Documentation only. Detail: `.agent/tasks/PARAAAA-17.md`.

## Superseded or abandoned approaches

* Admin as a Git submodule and remote gitlinks → ordinary source folders (D-050).
* `spring-cloud-starter-vault-config` → provider-neutral config tree (D-071).
* Moving `ddl-auto` to `validate`/`none` → widen the runtime account instead
  (D-093).
* Third-party `motp.pythonanywhere.com` for OTP → in-house (D-010).
* A second PR to carry the secrets work: PR #8 was already merged, so PR #9 is the
  route to main and GitHub refuses a duplicate for `Temire:dev`.
* `codex-mem` transcript ingestion and duplicate memory stores (D-001/D-002).
