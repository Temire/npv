# DECISIONS — retained engineering decisions

One entry per significant decision, grouped by area and identified `D-nnn`.
Wording is preserved from the original running record; identifiers, dates and
status lines were added by PARAAAA-17 (2026-12-09). Status is **ACTIVE**,
**SUPERSEDED** (with the replacement named) or **UNVERIFIED** (inferred during
consolidation, rationale not recorded at the time). No rationale has been
invented: where the original record gave none, none is shown.

## Agent operation and project memory

**D-001 — Single file-based project memory.** 2026-11-28. SUPERSEDED by D-002.
Six root Markdown files form one durable project memory. Do not activate
codex-mem: it duplicates memory and copies transcripts without a verified
secret-redaction boundary. This overrides the memory skill's extra PARA stores.
*Consequence:* no transcript ingestion and no second memory database.

**D-002 — Canonical `.agent/` project intelligence.** 2026-12-09, PARAAAA-17.
ACTIVE. The root knowledge files move into `.agent/` with `PROJECT.md` and
`CHECKOUT.md` as the two mandatory orientation documents and everything else
retrieved on demand. *Rationale:* the project is migrating to a different
Paperclip host and agent, so orientation has to be a fixed, discoverable path
rather than a convention carried in conversation; a single directory also keeps
agent memory visibly separate from documentation meant for people. *Alternatives:*
leaving the files at the repository root (rejected — indistinguishable from
project documentation, and the task specified the structure). *Consequence:* the
no-transcript, no-duplicate-store rule of D-001 continues to apply.

**D-003 — Preserve authentication, model and reasoning settings.** Undated.
ACTIVE. Quality reduction is not the optimization strategy.

**D-004 — Timer heartbeats disabled; task-scoped persistent ACP enabled.**
Undated. ACTIVE.

**D-005 — Pin MIT-licensed RTK 0.15.0 for explicit commands.** Undated. ACTIVE.
The current RTK default build includes BUSL code. No global hooks, LLM proxy or
inference service.

**D-006 — Install token-optimizer at project scope.** Undated. ACTIVE. Headroom
is optional and not installed.

**D-007 — Serena is local semantic navigation only.** Undated. ACTIVE. Separate
memory, shell execution and dashboard disabled. Use local character estimation,
no external AI counter.

**D-008 — Output compression estimates are not billed or provider token
savings.** Undated. ACTIVE. Report them as estimates.

## Notification, OTP and mail

**D-010 — npv-notification-service owns OTP.** 2026-12-02. ACTIVE. It owns
issuance and verification for the platform; npv-user-service no longer calls
`motp.pythonanywhere.com`. Services that need a passcode ask the notification
service rather than implementing their own.

**D-011 — Password recovery is the one exception.** 2026-12-02. ACTIVE.
npv-authorization-server keeps its challenge/proof state because the reset token
is tied to the credential store. It uses the notification service for delivery
only. Do not duplicate it as an OTP.

**D-012 — Passcode storage and failure semantics.** 2026-12-02. ACTIVE. Only an
HMAC of a passcode is persisted, verification failures all return one opaque
message, and attempts are capped. Keep these properties.

**D-013 — SMTP port and TLS mode must agree.** 2026-12-02. ACTIVE. 465 is
implicit TLS (`ssl.enable`, STARTTLS off); 587 is submission with STARTTLS
(`starttls` on, `ssl.enable` off). Mixing them makes every send hang until the
caller times out, which is what the original starttls-on-465 config did. SMTP
timeouts are explicit so an unreachable host fails fast.

**D-014 — Platform mail account.** 2026-12-02, Board direction. ACTIVE.
`info@pario.ng` on `mail.pario.ng:587` (STARTTLS), verified delivering to the live
mailbox. The sending identity derives from `NPV_MAIL_USERNAME` because the host
requires the envelope sender to match the authenticated account; keep them tied.
Supply the password through `NPV_MAIL_PASSWORD` rather than a committed default.

**D-015 — `support_email` is a destination, not the sender.** 2026-12-02. ACTIVE.
Seeded `support@pario.ng`, later `info@pario.ng`, admin-configurable. Changing the
mail account does not change it.

**D-016 — Board answer superseding earlier SMTP guidance for that task.**
2026-12-02. ACTIVE (and supersedes the earlier "remove the committed default"
direction). Keep the committed default and existing overrides. The support seed
moves to `info@pario.ng`; a custom admin destination is preserved. The legacy
`CHANGE_PASSWORD` path requires authorization-server recovery proof.

## Search, privacy, certificates

**D-020 — Public browse/search returns summaries only.** 2026-12-02. ACTIVE. Only
city and LGA summaries. The UI cannot assume ids, nested `propertyAsset` or detail
access. Search text uses `title`; `propertyTitle` is an enum filter.

**D-021 — Approval publishes to the search index.** 2026-12-03, Board answer.
ACTIVE. Only an approved property with the owner's public-search consent is
indexed; rejection, resubmission, consent withdrawal and deletion remove it. The
write happens after the approval transaction commits, so a rolled-back approval
cannot leave a searchable property, and an index failure never fails an approval
the admin has made and the customer has been emailed about. An admin re-index is
the repair.

**D-022 — The index carries no party details.** 2026-12-03. ACTIVE. Location,
title, status and certificate number only. Buyer, seller and uploader details are
never indexed, because the index is read by the paid-search path and must not be
able to leak party details. A test asserts their absence.

**D-023 — Owner-driven index writes use a service token.** 2026-12-03. ACTIVE.
They carry no admin bearer, so the document service presents a configured service
token (`X-NPV-Index-Token`). Blank configuration ignores the header rather than
leaving the index writable. Supply `NPV_INDEX_TOKEN` in both services before
deploy.

**D-024 — Certificate-number search is an exact keyword match.** 2026-12-03,
Board answer. ACTIVE. Matched exactly on `certificateNo.keyword` rather than the
analysed text field; a loose match on `NPV-yyyyMMdd-XXXXXXXX` would return every
certificate issued the same day. A paid request key replayed with different
criteria, including a changed or dropped certificate filter, is refused: one
purchase is one search. Survey plan number, the other search key in the product
feedback, is not captured anywhere in the system and was deliberately not
invented.

**D-025 — The certificate is composed server-side.** 2026-12-03. ACTIVE. So the
screen, the download and the print are one document. Clauses the system does not
capture (land size, survey plan number, surveyor, CofO number) are omitted rather
than printed as empty blanks. The certificate names the uploader
(`uploaderName`), not their relationship to the parties (`uploadedBy`), which read
as "registered by Buyer".

**D-026 — The stamp code is a derived keyed HMAC.** 2026-12-03. ACTIVE. An HMAC
over the record's own identity, keyed with `certificate.signing-key`, derived
rather than stored. With no key configured the code is omitted rather than
downgraded to a digest anyone could reproduce. The public certificate check
confirms claimant, date and stamp only: a certificate number must not become a
way to read the register.

* **D-101** (2026-12-10, PAR-4) **The certificate of submission is a server-drawn PDF on the
  base design template.** Spec: `product-docs/user-feedback.md` ("CERTIFICATE OF SUBMISSION" email
  text; `Sample Certificate.pdf` is a CAC certificate used as a look-and-feel pseudo-sample).
  Design: `CERTIFICATE UPDATE.png` (PAR-4 attachment). Before: the web app printed a PNG with
  placeholder wording baked in ("survey number (#)", "(Owner/Agent/Lawyer)") and overlaid fields
  via the browser print dialog, so output varied by browser and the placeholders were printed.
  Now: document-service `CertificatePdfRenderer` (PDFBox 3.0.3, Apache-2.0; fonts Old Standard TT,
  Lobster Two, Lato under SIL OFL, embedded, GSUB off so text extracts correctly) draws page 1 as
  the design and page 2+ as the specified schedule (unique number, documents submitted, signatory,
  stamp code + Code 39 barcode, verify URL). Endpoint **added**, nothing changed:
  `GET /api/v1/property/certificate/pdf/property/{propertyId}` (owner or admin, `application/pdf`,
  attachment, no-store). The HMAC stamp code, its keyring, `/certificate/content/...` and
  `/certificate/verify/{no}` are unchanged, so every printed code still verifies. Wording is
  taken from `CertificateContentService`, so the PDF never asserts a field the system does not
  hold. Brand line is configurable (`NPV_CERTIFICATE_BRAND_NAME`, default "Nigeria Property
  Vault"); deployment sets "My Property Vault" (CTO confirmed 2026-12-10, PAR-4
  comment 366a606d) in `deployment/application/docker-compose.yml`. Kept from the design though stronger than "submission": "is hereby the certified
  ownership of the listed property" — flagged to the CTO for legal review. Alternatives: HTML-to-PDF
  (heavier dependency, headless browser) or keeping client print (rejected: not one document).
  Status: adopted.

## Payments

**D-030 — Payment responsibility and open questions.** 2026-12-02, Board
clarification. ACTIVE. One-time search/report purchases and subscriptions belong
to subscription responsibility; future plan allowances follow. The exact cap
(suggested 10), bundling, and upgrade/cancellation remain undecided. No real
purchase is authorized. `SubscriptionService` and `SearchPaymentService` reside in
npv-management-service; no separate deployment exists.

## Visual review and evidence quality

**D-040 — Parity is reviewed template by template.** 2026-12-04. ACTIVE. Not
screen by screen from memory. The reference-to-implementation pairing is one
shared module used by both the parity review and the Board package, and the parity
run fails if any supplied template ends up unpaired, so a screen cannot be quietly
dropped from review. Wizard steps behind interaction are paired against earlier
verified captures and labelled as reused.

**D-041 — Deviations are recorded and justified, not designed away.** 2026-12-04.
ACTIVE. Required KYC fields, the five persisted notification switches, the absent
"Remember me" and the absent support phone number all stand, because real
behaviour and real data outrank the prototype composition. The segmented six-box
code field was not retrofitted onto a recovery flow already verified end to end
against real mail; it is presentation only.

**D-042 — Fixture harnesses answer CORS preflights separately.** 2026-12-04.
ACTIVE. Answering OPTIONS with the endpoint's own status made the 404 that means
"no active subscription" fail preflight, and the subscriptions screen was captured
in a load-failure state it does not actually have. A screen that looks broken in a
fixture is checked against the real contract before it is called a defect.

## Repository and publication

**D-050 — All modules are ordinary source folders in `Temire/npv`.** 2026-12-05,
Board answer. ACTIVE; supersedes the earlier admin-as-submodule direction and the
ten remote gitlinks.

## Stored files, delivery and maps

**D-060 — One storage directory, shared by the pair.** 2026-12-05. ACTIVE.
`CDN_STORAGE_DIR` is read by both the file service (which writes and signs) and
cdn-service (which serves); it defaults to a path under the service account's home
and is created on start. The CDN declares the content type from the file extension
rather than the host mime table, marks previewable types `inline`, and allows
framing only from the configured application origins (CSP `frame-ancestors`
instead of Spring Security's default `X-Frame-Options: DENY`). *Rationale:* a
mismatched directory made every stored URL a 404, and a host without mime mappings
turned every preview into a download.

**D-061 — A stored file is never linked or embedded by its stored URL.**
2026-12-05. ACTIVE. The UI asks the file service for a freshly signed link each
time (`StoredImage` / `StoredPdf` / `useStoredFileUrl` in both apps,
`FilePreviewDialog` in admin) and previews in place; a direct link to the stored
URL answers 404 once the signature has expired.

**D-062 — Overlap maps.** 2026-12-05. ACTIVE. `GET /api/v1/property/{id}/overlaps`
answers the property's survey boundary plus every registered boundary it
intersects. It excludes the property's own documents (saved geometry always
intersects itself) and fills in the other property's id, title and status only for
a reviewer, so an owner sees the shape of a collision but not whose record it is.
Submission and resubmission keep using `POST /property/verify`, which needs no
saved geometry.

**D-063 — The Google Maps browser key is configuration, never source.**
2026-12-05. ACTIVE, with an open consequence. `VITE_GOOGLE_MAPS_KEY`; when it is
absent both apps say the map is unavailable instead of rendering an empty panel.
The previously hardcoded key reached the public repository in PR #7 and needs
rotating — the Board decided on 2026-12-06 to leave it as is for now.

## Secrets architecture

**D-070 — Secrets are provider-agnostic by construction.** 2026-12-06, Board
instruction. ACTIVE. No service depends on a secrets-manager client. Each service
imports a Spring config-tree directory
(`spring.config.import: optional:configtree:${NPV_SECRETS_DIR:…}/`), which is core
Spring Boot and so identical on Boot 3.1.6 through 4.0.1.
`infra/secrets/materialize.ps1` is the only provider-aware component and runs
outside the application; one adapter per provider lives in
`infra/secrets/providers/`. `infra/secrets/manifest.json` is the neutral contract
mapping a logical secret id to the Spring property it feeds. Switching provider is
an adapter plus a reseed: no POM, `application.yml`, Java or redeploy change.

**D-071 — `spring-cloud-starter-vault-config` was tried and removed.**
2026-12-06. ACTIVE. Three independent reasons: it couples every POM and YML to one
provider's API; it auto-configures on classpath presence alone, defaults to TOKEN
auth and breaks context start-up for anyone with no Vault, needing an explicit
`enabled:false` to stay bootable; and no single Spring Cloud train covers Boot
3.1.6 to 4.0.1, so notification-service would have needed a different version from
the other eight. `SecretsConfigTreeTest` fails if any Vault/AWS/Azure secrets
client returns to the classpath.

**D-072 — A secret is never a command-line argument.** 2026-12-06. ACTIVE. It
would appear in the process list to any local user. Launch scripts set
`NPV_SECRETS_DIR` instead.

**D-073 — One materialized directory per service.** 2026-12-06. ACTIVE. Not one
shared directory, so a service cannot read a secret it was not granted.
api-gateway holds no secrets and is given no provider credential at all.

**D-074 — Dynamic database credentials are an optional capability.** 2026-12-06.
ACTIVE. Treated as an optional provider capability with static-credential
fallback, not as part of the contract. OpenBao and Vault can issue short-lived
database users; most alternatives cannot. Moving to a provider without it must
lose the feature, not fail start-up.

**D-075 — Reload-without-restart is a plain controller.** 2026-12-07. ACTIVE.
`POST /internal/secrets/reload`, not an actuator endpoint: adding the actuator
starter to the eight services that lack it would expose a family of endpoints to
obtain one, and the project audit already flags unauthenticated actuator health
detail. Spring Cloud's `/actuator/refresh` is unavailable by construction, having
gone with the Vault client. Implemented in cdn-service and npv-file-service, the
pair sharing `app.cdn.link-signing-secret`; a signed link lives at most 600s,
which is what makes that secret safe to swap under live traffic.

**D-076 — A grace window on the verifying side only.** 2026-12-07. ACTIVE.
`app.secrets.reload-grace-seconds`, default 600: the verifier accepts the retired
secret for the window while the signing side signs only with the current one.
Without the window, rotation would 404 every link already issued; without
signing-side exclusivity, the old secret would never retire. The window must be at
least the signed artefact's lifetime.

**D-077 — A reload is all-or-nothing.** 2026-12-07. ACTIVE. Every declared
property is read and validated before any is applied, and a refused reload answers
422 and changes nothing. A half-written provider directory must leave a running
service on its previous working values rather than half-rotated.

**D-078 — Reload access control is on the connection.** 2026-12-07. ACTIVE.
Loopback socket address AND no proxy header present, with refusals as 404 rather
than 403. A loopback check alone is insufficient because a same-host proxy — the
api-gateway, whose route `Path=/file/**` rewrites to file-service's root, or the
deployed nginx — connects over loopback on behalf of a remote client. Proxy-header
values are never trusted as identity; only their presence is used, and only to
refuse. `app.secrets.reload-token` is an optional constant-time second gate, off
by default so that adopting reload requires generating no new secret.

**D-079 — `ReloadableSecrets` is duplicated, not shared.** 2026-12-07. ACTIVE.
The nine services are independent Maven projects with no parent POM; a shared
module would be new build infrastructure, where the copy is a few dozen lines and
no dependency. The two copies are kept identical because the signing and verifying
halves must agree on what a rotation means.

**D-080 — Three signing keys are deliberately NOT reloadable.** 2026-12-07.
ACTIVE. The JWT signing key, OTP pepper and certificate stamping key: a grace
window is the wrong mechanism, because issued JWTs and stamped certificates
outlive any sensible window. Those need key versioning, where the verifier can
tell which key signed a given artefact.

**D-081 — Key versioning (secrets phase 4).** 2026-12-07. ACTIVE. Three of the
four signing keys are VERSIONED, never replaced, because something durable was
signed with them: a JWT (every token in circulation), an OTP pepper (the HMAC of
every live passcode) and the certificate stamp key (every certificate ever issued,
including printed copies that cannot be reissued). Each artefact records the key
that made it — a JWT in its `kid` header, a passcode row in `key_id`, a
certificate in `stamp_key_id` — and verification uses THAT key. Rotation means
adding a key and pointing new issuance at it. Never fall back to another key when
the recorded one is missing: that would be an artefact verifying against a stamp
it was never issued with.

**D-082 — A key id is only a lookup into a fixed local keyring.** 2026-12-07.
ACTIVE. An unknown id is refused like a bad signature; nothing is ever fetched
from a location the artefact names, and only HMAC keys are accepted.

**D-083 — Retirement rules differ per key and must not be generalized.**
2026-12-07. ACTIVE. OTP pepper: droppable after one time-to-live (10 min). JWT
key: keep until the longest session could have ended (30 days with remembered
sessions), because renewal re-verifies an expired access token's signature.
Certificate stamp key: NEVER drop it — it is permanent verification material, not
a spent secret.

**D-084 — Rotation order is part of the design.** 2026-12-07. ACTIVE. Deliver the
new key to every service and confirm it, THEN switch the signer's active id.
Reversed, every verifier rejects every new token. Only the signing service gets an
active-key-id selector; a verifier holds all keys and chooses between none.

**D-085 — Key versioning is inert until a version is declared.** 2026-12-07.
ACTIVE. With no keyring configured the single existing key is filed under the
legacy id (`v1`), which is also the active id, and an artefact with no recorded id
verifies under exactly that key.

**D-086 — A keyring travels through the same neutral contract.** 2026-12-07.
ACTIVE. Manifest versions map to their own logical ids and `materialize.ps1`
writes one property file per version. NO adapter changed, because a key version is
just another id to resolve. Provider agnosticism is unaffected by phase 4.

**D-087 — Secrets phase 5 is an optional adapter capability, off by default.**
2026-12-07. ACTIVE, not started. Dynamic database credentials with static-password
fallback, off unless `-DynamicDatabase` is passed. An adapter that does not
implement it is not deficient; asking anyway is refused with the fallback named,
and nothing is written. Leaving OpenBao therefore loses a feature and changes one
flag, with no application change. The cost is the lease: when it ends the database
user is REMOVED, so a pool that then opens a new connection fails. Either the role
TTL exceeds service uptime or the service is re-materialized and restarted before
expiry; there is no in-application renewal.

**D-088 — Enabling phase 5 needs a deliberate decision.** 2026-12-07. ACTIVE. It
creates real database users and generates credential values, so it needs the
provider's database engine configured. It is implemented and verified only to the
fallback boundary.

## Database and deployment

**D-090 — The VPS schema is applied from what the services produce.** 2026-12-08,
PARAAAA-15. ACTIVE. Not from hand-written DDL: each service boots against a fresh
empty database and the resulting structure plus first-boot seed rows is
transferred. *Rationale:* only one of the six DB services has a Flyway runner,
three carry SQL that nothing executes, and the long-lived dev schemas hold debris
the current entities no longer map. Column and index signatures are compared
between source and target, so a silent difference is caught instead of being
discovered at deployment.

**D-091 — Seeded reference rows travel with the structure.** 2026-12-08,
PARAAAA-15. ACTIVE. Roles, subscription types and plans, Hibernate sequence-table
rows, Flyway history and `support_email`. *Rationale:* the deployment runtime
account held no DDL privilege, so the DDL-time initialization that normally
produces them could not run on the server. The seeding code is idempotent, verified
against a many-restart database, so carrying the rows cannot duplicate them on
first boot.

**D-092 — Operator database access is an SSH tunnel to a loopback-only relay.**
2026-12-08, PARAAAA-15. ACTIVE. systemd `npv-mysql-tunnel`, socat on
`127.0.0.1:3306`, never an open 3306. *Rationale:* the database holds customer
property and KYC records, so reaching it is tied to holding SSH access rather than
to knowing a database password; the firewall stays at 22/80/443. Docker cannot
publish a host port for a container on an internal network, so the relay is the
mechanism and the container IP is resolved per connection rather than pinned.

**D-093 — Runtime accounts hold additive DDL rights.** 2026-12-09, PARAAAA-16.
ACTIVE; supersedes the PARAAAA-15 statement that a service can never create a
missing table at deploy time. The deployment runtime accounts (`<schema>_rt`) now
hold CREATE, ALTER, INDEX and REFERENCES on their own schema in addition to DML,
so Hibernate `ddl-auto=update` applies additive schema changes at service
start-up. *Rationale:* Board direction was to keep the application's existing DDL
config and let the database accommodate it, rather than move `ddl-auto` to
`validate`/`none` as PARAAAA-15 had proposed. DROP and TRUNCATE are deliberately
withheld: `ddl-auto=update` never drops, so the accounts can add structure but can
never destroy data, and a stray `create-drop` or a compromised service still
cannot delete a table. Removals and renames therefore remain deliberate migrations
through `<schema>_mig`. The literal "UPDATE privilege" in the request was already
held; the DDL rights were the real gap.

## VPS application deployment (PAR-1, 2026-12-09)

* **D-094** SPAs are served by small `nginx-unprivileged` containers on loopback
  (8480/8481) behind the host nginx, not as files under `/opt/npv/releases`.
  Rationale: image-tag rollback and redeploys without root; only the one-time vhost
  switch needs the operator. Alternative (static files, earlier contract note) needs
  root on every release. Status: adopted.
* **D-095** Signed file links are served at `https://npv-api.pario.ng/cdn/` (nginx →
  cdn-service 8900) instead of the code default `cdn.pario.ng`, which has no DNS or
  certificate. Only `/cdn/` is exposed; `/internal/` stays private. No
  X-Frame-Options on that location because cdn-service sends CSP frame-ancestors for
  the two SPA origins (admin PDF preview frames the link). Status: adopted.
* **D-096** Service URLs become `${VAR:localhost-default}` placeholders; Compose
  provides Docker DNS names. No Spring profile files, no service discovery. Keeps
  local development unchanged. Status: adopted.
* **D-097** Gateway CORS lists explicit origins (`NPV_CORS_ALLOWED_ORIGINS`); the
  `@CrossOrigin("*")` on `UserApi` is removed so the gateway is the single CORS
  authority. Safe because the SPAs use bearer tokens with `withCredentials: false`.
  Status: adopted.
* **D-098** Search service reads `spring.elasticsearch.*` (the VPS config tree's
  names) and trusts the node's self-signed certificate via
  `npv.elasticsearch.ca-certificate`; host name verification stays on. Its RestClient
  is a bean so Boot's own client and health check use it. Status: adopted.
* **D-099** File-service multipart limits 20 MB/file, 25 MB/request (Spring default
  was 1 MB), matching nginx `client_max_body_size 25m`. Status: adopted, deployment env.
* **D-100** Application secrets are seeded into the existing VPS layout
  (`secret/npv/staging/backend/<svc>`, keys = Spring property names), never
  overwriting existing keys; generated where the value is ours to choose, asked for
  SMTP and the Paystack **test** key. The local-dev `npv` mount layout is left as is
  for development. Status: adopted, awaiting operator run.

## Open decisions (recorded, not taken)

* The one-time search allowance cap, bundling, and final upgrade/cancellation
  commercial rules (D-030).
* Rotating the exposed Google Maps browser key (D-063) — currently "leave as is".
* Whether to enable secrets phase 5 (D-087, D-088).
* Offsite backups, deferred by the Board; archives and their decryption key are
  both on the VPS.
* The five secrets-audit decisions listed at the end of
  `findings/secrets-externalization-audit.md`.
* Brand name: "My Property Vault" was raised by the client and never confirmed;
  code and templates say "Nigeria Property Vault".

**D-094 — Reuse the old (public) Maps key.** 2026-12-10, PAR-1, operator answer. ACTIVE.
The key removed from source in 487f1eb is supplied again as `VITE_GOOGLE_MAPS_KEY` at build
time (still configuration, never source, per D-063). Alternative offered: a new
referrer-restricted key. Impact: the key is public in git history, so its only protection is
its Google Cloud website/API restrictions; the operator should restrict it to the npv and
npv-admin origins and the Maps JavaScript API. Rotating later = rebuild both web images.
Update 2026-12-10 09:45Z: operator reported the key is now restricted (websites + API). A browser
key must use the Websites restriction only; an IP restriction does not fit browser traffic.
