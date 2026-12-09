# Decisions

- 2026-11-28: Six root Markdown files form one durable project memory. Do not
  activate codex-mem: duplicates memory and copies transcripts without a verified
  secret-redaction boundary. This overrides the memory skill's extra PARA stores.
- Preserve authentication, model and reasoning settings. Current trace reports
  gpt-6-astra with low effort; quality reduction is not the optimization strategy.
- Leave timer heartbeats disabled and task-scoped persistent ACP enabled.
- Pin MIT-licensed RTK 0.15.0 for explicit commands; current RTK default build
  includes BUSL code. No global hooks, LLM proxy or inference service.
- Install token-optimizer at project scope. Headroom is optional and not installed.
- Serena is local semantic navigation, with separate memory, shell execution and
  dashboard disabled. Use local character estimation, no external AI counter.
- Output compression estimates are not billed/provider token savings.
- 2026-12-02: npv-notification-service owns OTP issuance and verification for the
  platform; npv-user-service no longer calls motp.pythonanywhere.com. Services that
  need a passcode ask the notification service rather than implementing their own.
- 2026-12-02: Password recovery is the one exception: npv-authorization-server keeps
  its challenge/proof state because the reset token is tied to the credential store.
  It uses the notification service for delivery only. Do not duplicate it as an OTP.
- 2026-12-02: Only an HMAC of a passcode is persisted, verification failures all
  return one opaque message, and attempts are capped. Keep these properties.
- 2026-12-02: SMTP port and TLS mode must agree. 465 is implicit TLS (ssl.enable,
  starttls off); 587 is submission with STARTTLS (starttls on, ssl.enable off).
  Mixing them makes every send hang until the caller times out, which is what the
  original starttls-on-465 config did. SMTP timeouts are explicit so an
  unreachable host fails fast.
- 2026-12-02: Board direction sets the platform mail account to info@pario.ng on
  mail.pario.ng:587 (STARTTLS), verified delivering to the live mailbox. The
  sending identity derives from NPV_MAIL_USERNAME because the host requires the
  envelope sender to match the authenticated account; keep them tied. Supply the
  password through NPV_MAIL_PASSWORD rather than the committed default.
- 2026-12-02: support_email (seeded support@pario.ng, admin-configurable) is a
  delivery destination, not the sending identity. Changing the mail account does
  not change it.
- 2026-12-02 Board answer supersedes earlier SMTP guidance for this task: keep committed default and existing overrides. Support seed moves to info@pario.ng; custom admin destination preserved. Legacy CHANGE_PASSWORD requires authorization-server recovery proof.
- Public browse/search returns only city and LGA summaries. UI cannot assume IDs/nested propertyAsset/detail access. Search text uses title; propertyTitle is an enum filter.

- 2026-12-02 Board payment clarification: one-time search/report purchases and subscriptions belong to subscription responsibility; future plan allowances follow. Exact cap (suggested 10), bundling and upgrade/cancellation are undecided. No real purchase authorized. Current SubscriptionService and SearchPaymentService reside in npv-management-service; no separate deployment exists.
- 2026-12-03 Board answer: property approval publishes the property to the search
  index. Only an approved property with the owner's public-search consent is indexed;
  rejection, resubmission, consent withdrawal and deletion remove it. The write
  happens after the approval transaction commits, so a rolled-back approval cannot
  leave a searchable property, and an index failure never fails an approval the admin
  has made and the customer has been emailed about. An admin re-index is the repair.
- 2026-12-03: the search index carries only location, title, status and certificate
  number. Buyer, seller and uploader details are never indexed, because the index is
  read by the paid-search path and must not be able to leak party details. A test
  asserts their absence.
- 2026-12-03: owner-driven index changes (consent withdrawn, property deleted) carry
  no admin bearer, so the document service presents a configured service token
  (X-NPV-Index-Token). Blank configuration ignores the header rather than leaving the
  index writable. Supply NPV_INDEX_TOKEN in both services before deploy.
- 2026-12-03 Board answer: the portal search filters on certificate of submission
  number, matched exactly on certificateNo.keyword rather than the analysed text
  field. A loose match on NPV-yyyyMMdd-XXXXXXXX would return every certificate issued
  the same day. A paid request key that is replayed with different criteria, including
  a changed or dropped certificate filter, is refused: one purchase is one search.
  Survey plan number, the other search key in the product feedback, is not captured
  anywhere in the system and was deliberately not invented.
- 2026-12-03: the certificate of submission is composed server-side so the screen,
  the download and the print are one document. Clauses the system does not capture
  (land size, survey plan number, surveyor, CofO number) are omitted rather than
  printed as empty blanks. The certificate names the uploader (uploaderName), not
  their relationship to the parties (uploadedBy), which read as "registered by Buyer".
- 2026-12-03: the certificate stamp code is an HMAC over the record's own identity,
  keyed with certificate.signing-key, derived rather than stored. With no key
  configured the code is omitted rather than downgraded to a digest anyone could
  reproduce. The public certificate check confirms claimant, date and stamp only: a
  certificate number must not become a way to read the register.
- 2026-12-04: reference parity is reviewed template by template, not screen by screen
  from memory. The reference-to-implementation pairing is one shared module
  (.local-run/paraaaa-12-maps.cjs) used by both the parity review and the Board
  package, and the parity run fails if any supplied template ends up unpaired, so a
  screen cannot be quietly dropped from review. Wizard steps that sit behind
  interaction are paired against earlier verified captures and labelled as reused.
- 2026-12-04: deviations from the reference are recorded and justified rather than
  closed by changing working behaviour. Required KYC fields, the five persisted
  notification switches, the absent Remember me and the absent support phone number
  all stand, because real behaviour and real data outrank the prototype composition.
  The segmented six-box code field was not retrofitted onto a recovery flow already
  verified end to end against real mail; it is presentation only.
- 2026-12-04: fixture harnesses must answer CORS preflights separately from the
  endpoint they stand in for. Answering OPTIONS with the endpoint's own status made
  the 404 that means "no active subscription" fail preflight, and the subscriptions
  screen was captured in a load-failure state it does not actually have. A screen
  that looks broken in a fixture is checked against the real contract before it is
  called a defect.

- 2026-12-05 Board repository answer: publish all modules as ordinary source folders in Temire/npv; supersedes earlier admin-submodule direction.

- 2026-12-05 Stored-file delivery. One setting, CDN_STORAGE_DIR, is read by both the file
  service (which writes and signs) and cdn-service (which serves); it defaults to a path under
  the service account's home and is created on start. The CDN declares the content type from the
  file extension rather than the host mime table, marks previewable types `inline`, and allows
  framing only from the configured application origins (CSP frame-ancestors instead of Spring
  Security's default X-Frame-Options: DENY). Reason: a mismatched directory made every stored URL
  a 404, and a host without mime mappings turned every preview into a download.

- 2026-12-05 A stored file is never linked or embedded by its stored URL. The UI asks the file
  service for a freshly signed link each time (StoredImage / StoredPdf / useStoredFileUrl in both
  apps, FilePreviewDialog in admin) and previews in place; a direct link to the stored URL
  answers 404 once the signature has expired.

- 2026-12-05 Overlap maps. GET /api/v1/property/{id}/overlaps answers the property's survey
  boundary plus every registered boundary it intersects. It excludes the property's own documents
  (saved geometry always intersects itself) and fills in the other property's id, title and status
  only for a reviewer, so an owner sees the shape of a collision but not whose record it is.
  Submission and resubmission keep using POST /property/verify, which needs no saved geometry.

- 2026-12-05 The Google Maps browser key is configuration (VITE_GOOGLE_MAPS_KEY), never source.
  When it is absent both apps say the map is unavailable instead of rendering an empty panel. The
  previously hardcoded key reached the public repository in PR #7 and needs rotating.

- 2026-12-06 Secrets are provider-agnostic by construction, at Board instruction. No service
  depends on a secrets-manager client. Each service imports a Spring config-tree directory
  (spring.config.import: optional:configtree:${NPV_SECRETS_DIR:...}/), which is core Spring Boot
  and so identical on Boot 3.1.6 through 4.0.1. infra/secrets/materialize.ps1 is the only
  provider-aware component and runs outside the application; one adapter per provider lives in
  infra/secrets/providers/. infra/secrets/manifest.json is the neutral contract mapping a logical
  secret id to the Spring property it feeds. Switching provider is an adapter plus a reseed: no
  pom, application.yml, Java or redeploy change.

- 2026-12-06 spring-cloud-starter-vault-config was tried on cdn-service and removed. Three
  independent reasons: it couples every pom and yml to one provider's API; it auto-configures on
  classpath presence alone, defaults to TOKEN auth and breaks context start-up for anyone with no
  Vault, needing an explicit enabled:false to stay bootable; and no single Spring Cloud train
  covers Boot 3.1.6 to 4.0.1, so notification-service would have needed a different version from
  the other eight. SecretsConfigTreeTest fails if any Vault/AWS/Azure secrets client returns to
  the classpath.

- 2026-12-06 A secret is never passed as a command-line argument, because it then appears in the
  process list to any local user. .local-run/start-cdn-service.ps1 previously passed
  --app.cdn.link-signing-secret and now sets NPV_SECRETS_DIR instead.

- 2026-12-06 Each service gets its own materialized secrets directory, not one shared one, so a
  service cannot read a secret it was not granted. api-gateway holds no secrets and is given no
  provider credential at all.

- 2026-12-06 Dynamic database credentials are treated as an optional provider capability with
  static-credential fallback, not as part of the contract. OpenBao and Vault can issue short-lived
  database users; most alternatives cannot. Moving to a provider without it must lose the feature,
  not fail start-up.

- 2026-12-07 Reload-without-restart is a plain controller, POST /internal/secrets/reload, not an
  actuator endpoint. Adding the actuator starter to the eight services that lack it would expose a
  family of endpoints to obtain one, and the project audit already flags unauthenticated actuator
  health detail. Spring Cloud's /actuator/refresh is unavailable by construction, having gone with
  the Vault client. Implemented in cdn-service and npv-file-service, the pair sharing
  app.cdn.link-signing-secret; a signed link lives at most 600s, which is what makes that secret
  safe to swap under live traffic.

- 2026-12-07 The verifying side accepts the retired secret for a grace window
  (app.secrets.reload-grace-seconds, default 600) while the signing side signs only with the
  current one. Without the window, rotation would 404 every link already issued; without
  signing-side exclusivity, the old secret would never retire. The window must be at least the
  signed artefact's lifetime.

- 2026-12-07 A reload is all-or-nothing: every declared property is read and validated before any
  is applied, and a refused reload answers 422 and changes nothing. A half-written provider
  directory must leave a running service on its previous working values rather than half-rotated.

- 2026-12-07 The reload endpoint's access control is on the connection, not in a security config:
  loopback socket address AND no proxy header present, with refusals as 404 rather than 403. A
  loopback check alone is insufficient because a same-host proxy - the api-gateway, whose route
  Path=/file/** rewrites to file-service's root, or the deployed nginx - connects over loopback on
  behalf of a remote client. Proxy-header values are never trusted as identity; only their
  presence is used, and only to refuse. app.secrets.reload-token is an optional constant-time
  second gate, off by default so that adopting reload requires generating no new secret.

- 2026-12-07 ReloadableSecrets is duplicated in cdn-service and npv-file-service rather than
  shared. The nine services are independent Maven projects with no parent pom; a shared module
  would be new build infrastructure, where the copy is a few dozen lines and no dependency. The
  two copies are kept identical because the signing and verifying halves must agree on what a
  rotation means.

- 2026-12-07 The JWT signing key, OTP pepper and certificate stamping key are deliberately NOT
  reloadable. A grace window is the wrong mechanism: issued JWTs and stamped certificates outlive
  any sensible window, so those need key versioning, where the verifier can tell which key signed
  a given artefact. That is phase 4 design, not a configuration flag.
- 2026-12-07 Secrets phase 4 (key versioning). Three of the four signing keys are
  VERSIONED, never replaced, because something durable was signed with them: a JWT
  (every token in circulation), an OTP pepper (the HMAC of every live passcode) and
  the certificate stamp key (every certificate ever issued, including printed copies
  that cannot be reissued). Each artefact records the key that made it - a JWT in its
  kid header, a passcode row in key_id, a certificate in stamp_key_id - and
  verification uses THAT key. Rotation means adding a key and pointing new issuance
  at it. Never fall back to another key when the recorded one is missing: that would
  be an artefact verifying against a stamp it was never issued with.
- 2026-12-07 Reading a key id out of an artefact is safe only as a lookup into a
  fixed local keyring. An unknown id is refused like a bad signature; nothing is ever
  fetched from a location the artefact names, and only HMAC keys are accepted.
- 2026-12-07 Retirement rules differ per key and must not be generalized. OTP pepper:
  droppable after one time-to-live (10m). JWT key: keep until the longest session
  could have ended (30 days with remembered sessions), because renewal re-verifies an
  expired access token's signature. Certificate stamp key: NEVER drop it - it is
  permanent verification material, not a spent secret.
- 2026-12-07 Rotation order is part of the design, not an operational detail. Deliver
  the new key to every service and confirm it, THEN switch the signer's active id.
  Reversed, every verifier rejects every new token. Only the signing service gets an
  active-key-id selector; a verifier holds all keys and chooses between none.
- 2026-12-07 Deploying key versioning changes nothing by itself: with no keyring
  configured the single existing key is filed under the legacy id (v1), which is also
  the active id, and an artefact with no recorded id verifies under exactly that key.
  The mechanism is inert until a version is declared.
- 2026-12-07 A keyring is delivered through the same provider-neutral contract as any
  other secret: manifest versions map to their own logical ids and materialize.ps1
  writes one property file per version. NO adapter changed, because a key version is
  just another id to resolve. Provider agnosticism is unaffected by phase 4.
- 2026-12-07 Secrets phase 5 (dynamic database credentials) is an OPTIONAL adapter
  capability with static-password fallback, off unless -DynamicDatabase is passed. An
  adapter that does not implement it is not deficient; asking anyway is refused with
  the fallback named, and nothing is written. Leaving OpenBao therefore loses a
  feature and changes one flag, with no application change. The cost is the lease:
  when it ends the database user is REMOVED, so a pool that then opens a new
  connection fails. Either the role TTL exceeds service uptime or the service is
  re-materialized and restarted before expiry; there is no in-application renewal.
- 2026-12-07 Enabling phase 5 creates real database users and generates credential
  values, so it needs a deliberate decision and the provider's database engine
  configured. It is implemented and verified only to the fallback boundary.- 2026-12-08 PARAAAA-15 The VPS database schema is applied from what the services
  themselves produce, not from hand-written DDL: each service boots against a fresh
  empty database and the resulting structure plus first-boot seed rows is transferred.
  Reason: only one of the six DB services has a Flyway runner, three carry SQL that
  nothing executes, and the long-lived dev schemas hold debris the current entities no
  longer map. Column and index signatures are compared between source and target, so a
  silent difference is caught instead of being discovered at deployment.
- 2026-12-08 PARAAAA-15 Seeded reference rows (roles, subscription types and plans,
  Hibernate sequence-table rows, Flyway history, support_email) travel with the
  structure. Reason: the deployment runtime account holds no DDL privilege, so the
  DDL-time initialization that normally produces them cannot run on the server. The
  seeding code is idempotent, verified against a many-restart database, so carrying the
  rows cannot duplicate them on first boot.
- 2026-12-08 PARAAAA-15 Operator database access is an SSH tunnel to a loopback-only
  relay (systemd npv-mysql-tunnel, socat on 127.0.0.1:3306), never an open 3306. Reason:
  the database holds customer property and KYC records, so reaching it is tied to holding
  SSH access rather than to knowing a database password; the firewall stays at 22/80/443.
  Docker cannot publish a host port for a container on an internal network, so the relay
  is the mechanism and the container IP is resolved per connection rather than pinned.

- 2026-12-09 PARAAAA-16 The deployment runtime accounts (<schema>_rt) now hold CREATE,
  ALTER, INDEX and REFERENCES on their own schema in addition to DML, so Hibernate
  ddl-auto=update applies additive schema changes at service start-up. Reason: Board
  direction was to keep the application's existing DDL config and let the database
  accommodate it, rather than move ddl-auto to validate/none as PARAAAA-15 had proposed.
  DROP and TRUNCATE are deliberately withheld: ddl-auto=update never drops, so the
  accounts can add structure but can never destroy data, and a stray create-drop or a
  compromised service still cannot delete a table. Removals and renames therefore remain
  deliberate migrations through <schema>_mig. This supersedes the PARAAAA-15 statement
  that a service can never create a missing table at deploy time. The literal "UPDATE
  privilege" in the request was already held; the DDL rights were the real gap.