# PARAAAA-13 — provider-agnostic secrets layer

Status: **closed done** 2026-12-08T18:04:06Z. Phases 1–4 complete and pushed;
phase 5 deliberately not started. Full run-by-run detail is in
`.agent/tasks/checkpoint-log.md` (sections dated 12-06 to 12-08). Decisions:
`.agent/DECISIONS.md` D-070 … D-088. Architecture and operator procedure:
`infra/secrets/README.md`.

## What shipped

* `infra/secrets/manifest.json` — the neutral contract: logical secret id → Spring
  property, per service, plus optional key versions. 15 secret properties, 23
  materialized files across eight services (cdn 1, file 2, authorization 2,
  document 4, management 4, notification 4, search 3, user 3). api-gateway holds
  no secrets and gets no provider credential.
* `infra/secrets/materialize.ps1` — the only provider-aware component, runs
  outside the application, refuses to write a partial directory, restricts the
  directory ACL, writes UTF-8 without BOM or trailing newline, prints no value.
* `infra/secrets/providers/{openbao,env,file}.ps1` — openbao drives OpenBao and
  Vault over AppRole + KV v2; file covers anything that can project a secret onto
  disk (agents, k8s/CSI mounts, Docker secrets, cloud CLIs, SOPS, 1Password,
  Infisical, Doppler).
* Service-side integration is one `application.yml` line and zero dependencies:
  `spring.config.import: optional:configtree:${NPV_SECRETS_DIR:…}/`.
* Hot reload for the link-signing pair: `POST /internal/secrets/reload` on
  cdn-service and npv-file-service, with `infra/secrets/reload.ps1` as the
  operator command.
* Key versioning for the three keys that cannot be swapped in place: JWT (`kid`
  header, `JwtKeyring` in six services), OTP pepper (`one_time_passcode.key_id`,
  migration `V20261207210000`), certificate stamp
  (`certificate_of_submission.stamp_key_id`, migration `V20261207100000`).

## Findings worth keeping

* **Two instances, same JAR, same `application.yml`, no rebuild**, fed by
  different providers holding different values, inverted exactly: the OpenBao
  signature verified at one and 404'd at the other. That is the provider-swap
  proof, and it is the test to repeat if the layer is ever doubted.
* Boot compatibility was proven **negatively as well as positively** at both ends
  of the range: a deliberately wrong `spring.datasource.password` in the config
  tree produced MySQL "Access denied" through Hikari on notification-service
  (Boot 4.0.1) and authorization-server (Boot 3.2.0), proving the config-tree
  value overrides the literal and reaches the datasource.
* A class with a **second constructor** (private or package-private "for tests")
  leaves Spring with no autowire candidate, so the service fails to start while
  every unit test passes. Found in inherited phase-3 code in two services, and
  document-service and user-service had no context-booting test at all. Keep
  `ApplicationContextTest` (cdn, file) and `JwtServiceWiringTest` (document,
  user); unit tests cannot catch this.
* `materialize.ps1` had two StrictMode array bugs that only appear when a version
  is actually declared, and when `versions` is empty — the shipped state. Both were
  found by running it. **Run it, do not read it,** after any change.
* A token naming a key id the deployment no longer holds returned **HTTP 500, not
  401**: jjwt throws `UnsupportedJwtException` and the five verifiers' JWT filters
  caught only `Exception`. Fixed in `1247b10`; `JwtKeyRetirementStatusTest` in
  user- and document-service fails with the fix reverted. A client told the server
  is broken never learns to re-authenticate, so a key retirement would have looked
  like an outage.
* The merge with `origin/dev` found upstream had externalized the same secrets by
  a different route (required env vars, no fallback) and had set
  `spring.mail.password` to `${NPV_DB_PASSWORD}` — pointing the mail credential at
  the database password and reproducing the 535 failure root-caused in
  PARAAAA-10. Resolved to `NPV_MAIL_PASSWORD`; do not let it drift back.
* Minor, open: re-materializing into an existing directory warns "could not
  restrict permissions … SeSecurityPrivilege" and keeps the previous ACL. A first
  materialize into a new directory restricts correctly.

## Verification evidence

Commits `47421b0` (land, 512 files), `8d6e119` (merge, 902 add/add paths, 47 real
conflicts), `1247b10` (401 fix), pushed as `e074169` (fast-forward from
`487f1eb`, 118 files, verified identical to local `dev`).

268 backend tests green across the eight secret-bearing modules: cdn 22,
authorization 28, document 60, file 10, management 49, notification 31, search 23,
user 38, plus the seven new retirement-status tests. Live: 18/18 rotation checks
(phase 3), 45 checks across three real restarts for phase 4 — JWT 19, certificate
19 read-only against the five real certificates, OTP 7 on real MySQL. Both
phase-4 migrations confirmed applied to real MySQL, not only H2.

**No real secret value was ever generated, replaced or rotated.** Every test key
was throwaway, generated per run, in a temporary directory; the shipped manifest
keeps `versions {}` and was never edited.

## Open

* Phase 5 (dynamic database credentials): implemented as an optional adapter
  capability with static fallback, off unless `-DynamicDatabase` is passed,
  verified only to the fallback boundary. The instance-side database secrets
  engine was never configured. Needs a deliberate decision (D-087, D-088).
* Deployment consequence to carry: **services fail to start with no secrets
  provided**, and migrations `V20261207100000` and `V20261207210000` must be
  applied, the document-service one explicitly.
* PR #9 (dev → main, head `e074169`) is open and merging it is a Board action.
