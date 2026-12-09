# MEMORY — accumulated engineering knowledge

Knowledge that cost real time to acquire and is not visible in the code. Not a
checkpoint and not an architecture document; see `.agent/CHECKOUT.md` and
`.agent/ARCHITECTURE.md` for those. Last updated 2026-12-09 (PARAAAA-17).

## Business rules that are easy to get wrong

* **One purchase is one search.** A replayed paid-search request key with changed,
  added or dropped criteria is refused. Retrying the *same* key finishes the same
  search and must not charge again.
* The report is built **before** the allowance is spent; the search allowance is
  spent **before** the query runs. So a failure never charges for an undelivered
  artefact.
* A property becomes searchable only when it is APPROVED **and** the owner has
  given public-search consent. Rejection, resubmission, consent withdrawal and
  deletion all remove it.
* The index carries location, title, status and certificate number only. Buyer,
  seller and uploader details are never indexed — a test asserts their absence,
  because the paid-search path reads this index.
* The public certificate check confirms claimant, date and stamp only. It
  deliberately does **not** return the address or the parties: a certificate
  number must not become a way to read the register.
* The certificate omits clauses the system does not capture (land size, survey
  plan number, surveyor, CofO number) rather than printing empty blanks. It names
  the uploader (`uploaderName`), not their relationship (`uploadedBy`) — the
  latter made real certificates read "registered by Buyer".
* **Survey plan number is captured nowhere in the system.** It is the second
  search key in the client feedback and was deliberately not invented. Adding it
  needs a data-entry field first.
* Upgrade credit is fixed at checkout and survives later allowance consumption
  (Board rule). Cancellation: unused and within 7 days → full refund; used or
  older → ends at term end.
* `support_email` (seeded `info@pario.ng`, admin-configurable) is a delivery
  destination, not the sending identity. Changing the mail account does not
  change it.

## Non-obvious implementation details

* A stored file is never linked or embedded by its stored URL. Always ask
  file-service for a fresh signed link; a direct link 404s once the signature
  expires. Links live at most 600s, which is what makes the signing secret safe
  to hot-swap.
* `/api/v1/property/{id}/overlaps` excludes the property's own documents, because
  saved geometry always intersects itself, and fills in the other property's id,
  title and status only for a reviewer.
* The secrets reload endpoint refuses with **404, not 403**, and requires
  loopback **and** no proxy header. A loopback-only check is reachable from the
  internet through a same-host proxy — the gateway route `Path=/file/**` rewrites
  to file-service's root.
* A reload is all-or-nothing: every declared property is read and validated before
  any is applied; a refused reload answers 422 and changes nothing.
* OTP `key_id` moving to the active pepper on consumption is the documented
  scrub, not a defect.
* The two `npv-user-service` directories under `/run/npv-secrets/backend` on the
  VPS are a harmless stale generation; every service has a stable symlink to the
  current one and both hold identical values. Do not "fix" it.
* `ddl-auto=update` never drops. A removed field leaves its column; a rename
  appears as a second column. npv-user-service declares no `ddl-auto` at all and
  gets its schema from Flyway.

## Errors seen and what they actually were

* **Service fails to start, all unit tests pass** → a class gained a second
  constructor (private/package-private "for tests"), so Spring has no single
  autowire candidate and looks for a no-arg one. Unit tests construct the class
  directly and never notice. Fix with an explicit `@Autowired` on the injected
  constructor, and keep a test that boots the real context.
* **HTTP 500 instead of 401 on a token signed by a retired key** → jjwt throws
  `UnsupportedJwtException` and the JWT filters caught only `Exception`. Catch
  `JwtException` ahead of the catch-all, with one uninformative message.
* **Every mail send hangs until the caller times out** → SMTP port and TLS mode
  disagreed. 465 is implicit TLS (`ssl.enable`, STARTTLS off); 587 is submission
  with STARTTLS (`starttls` on, `ssl.enable` off). Never mix them. Keep explicit
  SMTP timeouts so an unreachable host fails fast.
* **HTML email arrives as raw markup** → `SimpleMailMessage.setText` was used;
  it must be a multipart message with an HTML part and a generated plain-text
  alternative.
* **403 from OpenBao is not an expired token.** That wrong default suspect cost a
  whole run's diagnosis: a token with 86320s left was reported as expired when the
  real cause was a policy with no `delete` capability. Call
  `auth/token/lookup-self` before blaming the token.
* **Paid search returned a server error on any property with a transaction date**
  → the Elasticsearch client had no `JavaTimeModule`. Separately, the query
  matched a field named `keyword` that does not exist, and `indexProperty` was an
  empty method whose endpoint reported success.
* **`POST /api/v1/subscription` returned 500 "Field 'amount' doesn't have a
  default value"** on the real database only: `ddl-auto=update` never removed the
  legacy NOT NULL `subscriptions.amount` column. Fixed by migration
  `V20261204080000`.
* **Admin property approval failed with a user-service profile guard** → the
  owner-profile lookup omitted the Authorization header. The caller's bearer must
  be forwarded through API, service and client.
* **Admin subscriptions screen white-screened** on a refunds payload that was not
  a page of rows. Treat an unexpected shape as "nothing to show".
* **A fixture that looks like a broken screen** is usually the harness: answering
  CORS preflights with the endpoint's own status made the 404 that means "no
  active subscription" fail preflight. Check the real contract before calling it
  an application defect.

## Validated procedures and gotchas

* Run `infra/secrets/materialize.ps1` rather than reading it after changes. Two
  StrictMode array bugs only appeared when a version was actually declared, and
  when `versions` was empty — the shipped state.
* Re-materializing into an existing directory warns "could not restrict
  permissions … SeSecurityPrivilege" and keeps the previous ACL; a first
  materialize into a new directory restricts correctly. Known, minor.
* Rotation order is part of the design: deliver the new key to every service and
  confirm it, **then** switch the signer's active id. Reversed, every verifier
  rejects every new token.
* The certificate stamp key is **never** dropped — it is permanent verification
  material. OTP pepper may be dropped after one TTL (10 min); a JWT key must live
  until the longest session could have ended (30 days with remembered sessions),
  because renewal re-verifies an expired access token's signature.
* Before any push: scan **added lines only** for secret shapes, and confirm no
  `.local-run`, `secrets.env`, OpenBao init, AppRole or `.env` path is tracked.
  Name-based heuristics produce many false positives (property names, test
  literals); the signal is value shapes.
* Do not stage the whole repository for a publication commit; use an explicit
  allowlist. A straight file copy between checkouts produced ~3400 lines of
  CRLF/LF noise — normalise per file against its HEAD version.
* `docker exec -i` inside a script delivered on stdin swallows the rest of that
  script; give query helpers `< /dev/null`. `dash` mis-parses a long quoted string
  that straddles its 8 KiB stdin read boundary — use `bash -s` for generated
  scripts and emit long base64 in chunks. An `ssh2` port forward deadlocks behind
  `execFileSync`; use `spawn`.
* Docker cannot publish a host port for a container on an internal network. A
  `ports:` entry validates, applies and produces no listener. Do not retry it;
  use a loopback relay.
* The four "apply explicitly" SQL files are satisfied by construction on a schema
  built from current entities. Check the condition before running them anywhere.

## Framework and infrastructure constraints

* Nine independent Maven projects, no parent POM, Spring Boot 3.1.6 → 4.0.1 and
  Java 17 + 21. Anything cross-cutting must be core Spring or duplicated.
  `spring-cloud-starter-vault-config` was tried and removed: it auto-configures on
  classpath presence alone, defaults to TOKEN auth and breaks start-up without a
  Vault, and no single Spring Cloud train covers that Boot range.
* `/actuator/refresh` is a Spring Cloud endpoint and is therefore unavailable by
  construction; only api-gateway even has the Actuator starter.
* Secret-bearing services fail to start when no secrets are provided. That is
  deliberate; it is also the most likely cause of a deployment that will not boot.
* `VITE_*` values are build-time and public in the bundle. No secrets manager can
  protect them.

## Conventions

* Never put a secret on a command line — it appears in the process list to any
  local user. Set `NPV_SECRETS_DIR` instead.
* Never record a secret value in project memory, a commit, a comment or a
  document. Names and identifiers only.
* Prefer verifying an existing implementation over rebuilding it; several
  "missing" features were already present in the working tree.
* Record a deviation from a reference design with its reason rather than changing
  working behaviour to match a prototype.
* Each service gets its own materialized secrets directory, so it cannot read a
  secret it was not granted. api-gateway gets no provider credential at all.

## Approaches that did not work

* Spring Cloud Vault for secrets (above).
* Hand-writing the VPS DDL or trusting the migration folders: only
  npv-user-service runs its migrations. Booting each built service against an
  empty database is the method that worked.
* Treating `product-docs/*.pdf` as readable: no PDF extraction tooling was
  available; the transcribed feedback text was used instead.
* Automating the Paystack hosted checkout: it sits behind Cloudflare bot
  verification. The documented test-mode charge API was used instead.

## Workstation-only facts (Windows host of the previous agent; will not exist on the VPS)

Kept for traceability only — verify or discard on the new host.

* Workspace `D:/Workspaces/paperclip/npv`; `JAVA_HOME = C:\Program Files\Java\jdk-21`;
  Maven at `C:\Program Files\Apache\Maven\bin\mvn.cmd` (the document-service
  `mvnw` wrapper is incomplete).
* Operator-only files outside git: `~/.npv/vps-mysql-access.md` (VPS database
  access instructions and the admin password, owner-only ACL),
  `~/.npv/npv-db-baseline-20261208` (applied schema baseline),
  `~/.npv/npv-privileges-20261209` (the PARAAAA-16 grant plus a reversible
  `grant-ddl.sql`). These were never committed and did not travel with the repo.
* `.local-run/` holds the launch scripts, browser fixtures and live probes used
  for every "live" result in `.agent/tasks/checkpoint-log.md`, plus the Board
  review package. It is git-ignored, ~2.6 GB, and is **not** migrating. Treat its
  evidence as historical.
* The managed GitHub launcher cannot resolve `git.exe` on Windows (it joins the
  extensionless program name). The workaround was a patched copy that also tries
  `.exe`/`.cmd`/`.bat`, written with `UTF8Encoding($false)` because a BOM makes
  node fail with `SyntaxError`. `gh` CLI was not installed; GitHub MCP tools were
  used for PR operations. None of this should be needed on Linux.
* Paperclip supplies a temporary agent home; never assume a user-level agent
  config directory persists. Store durable project knowledge here in `.agent/`.
* (PAR-1) Many backend sources use CRLF. Python `open()` in text mode silently rewrites
  them to LF (whole-file diff); edit with `newline=''` or restore with `sed -i 's/$/\r/'`.
* (PAR-1) npv-search-service has no `@ExceptionHandler` advice: anything its
  `JwtAuthenticationFilter` passes to `handlerExceptionResolver` must carry
  `@ResponseStatus`, or the client gets an empty HTTP 200. Other services have `ApiAdvice`.
* (PAR-1) Single-service rollout without touching the rest:
  `NPV_RELEASE=<rev> deployment/application/deploy.sh --no-deps <service>`.
