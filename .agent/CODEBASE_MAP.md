# CODEBASE MAP — targeted source navigation

Use this to jump straight to a file instead of searching the repository. Paths are
repository-relative and were verified at revision `61245d5` on 2026-12-09. This is
an index of the places that matter, not an inventory of every file.

## Layout

```
backend/           nine independent Maven projects (plus untracked npv-auth-service)
frontend/npv-web           customer SPA
frontend/npv-web-admin     admin SPA
infra/secrets/     provider-neutral secrets layer (manifest, materializer, adapters)
infra/openbao/     local dev OpenBao compose, layout and admin script
docs/deployment/   deployment documentation (most of it on branch infrastructure/paraaaa-14)
deployment/        VPS provisioning scripts (almost all on infrastructure/paraaaa-14)
findings/          audit documents — read findings/README.md for status first
product-docs/      client feedback and product specification (large)
agent-knowledge/   agent tooling audit, measurements, rtk.ps1 launchers
.agent/            persistent project intelligence (this directory)
.local-run/        git-ignored local QA evidence, launch scripts, probes (~2.6 GB)
```

Backend modules all use package `org.pario.npv` under
`src/main/java/org/pario/npv/`, except cdn-service which uses `org.pario.cdn`.
Entry classes: `ApiGatewayApplication`, `AuthApiApplication`,
`NpvUserServiceApplication`, `NpvManagementServiceApplication`,
`NpvDocumentServiceApplication`, `NpvSearchServiceApplication`,
`NpvFileServiceApplication` (also the cdn-service entry class name),
`NotificationServiceApplication`.

## Configuration

* `backend/<module>/src/main/resources/application.yml` — ports, datasource,
  routes. Every secret property is a bare `${VAR}` with **no fallback**; the one
  exception is `app.cdn.link-signing-secret` (`${CDN_LINK_SIGNING_SECRET:}`) in
  cdn-service and npv-file-service, which fails closed in code instead.
* Each secret-holding service declares
  `spring.config.import: optional:configtree:${NPV_SECRETS_DIR:…}/`.
* `infra/secrets/manifest.json` — logical secret id → Spring property, per
  service, plus key versions. `infra/secrets/materialize.ps1` (the only
  provider-aware component), `infra/secrets/providers/{openbao,env,file}.ps1`,
  `infra/secrets/reload.ps1`, `infra/secrets/README.md`.
* `PUBLICATION.md` — the environment variables a deployment must provide.
* `frontend/*/src/config/maps.ts` — `VITE_GOOGLE_MAPS_KEY` handling in both apps.

## Authentication, authorization and sessions

* `backend/npv-authorization-server/src/main/java/org/pario/npv/services/` —
  `JwtService.java` (signs, stamps `kid`), `JwtKeyring.java`,
  `SessionService.java` (needs its explicit `@Autowired` constructor).
* Verifiers, one copy each in document / file / management / search / user:
  `src/main/java/org/pario/npv/config/security/{JwtService,JwtKeyring}.java`.
* Security chains: `backend/<module>/src/main/java/org/pario/npv/config/SecurityConfig.java`
  (`org/pario/cdn/config/SecurityConfig.java` for cdn,
  `npv-authorization-server/.../config/SecurityConfiguration.java`). All end in
  `permitAll()` except npv-file-service. Start here for any authorization work.
* `backend/npv-user-service/src/main/java/org/pario/npv/api/user/UserApi.java`
  — still carries `@CrossOrigin(origins = "*")`.
* Rotation tests worth keeping: `JwtKeyRotationTest` (authorization-server),
  `JwtKeyringVerificationTest` / `JwtServiceWiringTest` /
  `JwtKeyRetirementStatusTest` (document, user).

## Property, review and certificates

* `backend/npv-document-service/src/main/java/org/pario/npv/`
  * `api/PropertyApi.java` — property, documents, approval, overlaps endpoints.
  * `service/PropertyService.java` — submission, approval, `findPropertyOverlaps`,
    issues the certificate and publishes to search after commit.
  * `service/PropertyReviewTransitions.java` — the decision state machine.
  * `service/PropertySubmissionRequirements.java` — minimum evidence rule.
  * `service/CertificateContentService.java`, `service/CertificateStampKeys.java`
    — composed certificate and versioned stamp HMAC.
  * `client/search/SearchIndexClient.java` — builds the indexed document
    (location/title/status/certificateNo only, never party details).
  * `api/error/advice/` — status mapping; `ApiAdviceStatusTest` covers 404/403.
  * `src/main/resources/db/migration/` — includes `V20261203190000`
    (AGENT_AFFIDAVIT enum) and `V20261207100000` (`stamp_key_id`). **No Flyway
    runner here**: apply these explicitly.
* Endpoints: `/api/v1/property/certificate/content/property/{id}`,
  `/property/certificate/verify/{no}?code=`, `/property/{id}/overlaps`,
  admin `/property/search-index/rebuild`.

## Payments, subscriptions and entitlements

* `backend/npv-management-service/src/main/java/org/pario/npv/`
  * `service/SubscriptionService.java`, `service/SearchPaymentService.java`.
  * `service/RefundDispatchService.java` — durable pre-provider dispatch claim.
  * `service/EntitlementService.java`, `model/EntitlementConsumption.java` —
    one-purchase-one-use ledger keyed on a unique `operationKey`.
  * `src/main/resources/db/migration/V20261204080000` — legacy
    `subscriptions.amount` nullability. No Flyway runner; apply explicitly.
* Tests: `SubscriptionUpgradeTest`, `EntitlementServiceTest`,
  `EntitlementConsumptionDatabaseTest` (real database).

## Search

* `backend/npv-search-service/src/main/java/org/pario/npv/`
  * `service/SearchService.java` — `SEARCHABLE_FIELDS`, the exact
    `certificateNo.keyword` filter, real `indexProperty`.
  * `service/PaidSearchService.java`, `model/IssuedSearch.java` — paid search,
    result caps, stored result identity, report snapshots.
  * `api/SearchApi.java` — index writes gated on admin or `X-NPV-Index-Token`.
  * `ElasticSearchConfig` — builds clients with **no TLS or credentials**; this is
    the gap to close before a secured Elasticsearch.

## Notification and OTP

`backend/npv-notification-service/src/main/java/org/pario/npv/`: `api/Api.java`
(`send`, `send-email`, `send-otp`, `verify-otp`), `service/OtpService.java`,
`service/EmailNotificationService.java` (multipart HTML plus plain text),
`service/NotificationService.java`, `model/OneTimePasscode.java`,
`repo/OneTimePasscodes.java`, `config/OtpProperties.java`, migration
`V20261207210000` (`key_id`). Boot 4 / Jackson 3 module: `@Jacksonized` and
`com.fasterxml.jackson.databind` are unavailable, `@AutoConfigureMockMvc` lives in
`org.springframework.boot.webmvc.test.autoconfigure`, and it targets Java 17 so
`List.getFirst()` does not compile. Callers: `npv-user-service`
`client/notification/`.

## Files, CDN and secret reload

* Upload and signing: `backend/npv-file-service/.../api/FileUploadApi.java`
  (`/files/upload`, `/files/download-link`), `.../services/FileStorageService.java`.
* Delivery: `backend/cdn-service/.../api/SignedDownloadApi.java`,
  `.../services/FileStorageService.java`, `config/SecurityConfig.java` (CSP
  `frame-ancestors`), `config/ResourceWebConfig.java` (CORS).
* Hot reload, one identical copy in each of the pair:
  `config/ReloadableSecrets.java` and `api/SecretsReloadApi.java`, with
  `ApplicationContextTest` in both — keep those, unit tests cannot catch a missing
  autowire candidate.

## Frontends

* Bootstrap and routing: `frontend/npv-web/src/main.tsx`, `src/App.tsx`,
  `src/routes/routes.tsx`; admin `src/routes/routes.tsx` (authorization wrappers
  must stay at module scope — building them inside render remounts every
  protected page on each context tick).
* Customer pages: `src/pages/` — auth, dashboard, landing,
  `dashboard/assets/create-asset/components/uploadDocuments.tsx`,
  `dashboard/assets/view-asset/components/map-view.tsx`,
  `dashboard/data-portal/components/{paid-search,overlap-alert-modal,overlap-map-modal}.tsx`,
  `pages/verify-certificate/` (public, unauthenticated),
  `components/certificate-of-submission/` including the dependency-free Code 39
  `barcode.tsx`.
* Shared UI: `src/components/stored-image.tsx` (both apps, `useStoredFileUrl`),
  `src/components/stored-pdf.tsx` (customer),
  `npv-web-admin/src/components/file-preview-dialog.tsx`,
  `npv-web-admin/src/components/property-map.tsx` (+ `types/google-maps.d.ts`).
* Services: `src/services/{property,search}.ts` and siblings.
* Themes: `frontend/npv-web/src/themes/`.

## Tests

Backend tests live in each module's `src/test/java/org/pario/npv/…`. There is no
frontend unit-test harness; frontend verification is `tsc --noEmit`, ESLint, the
production build, and Chrome DevTools-Protocol browser fixtures under
`.local-run/` (git-ignored, Windows-workstation only). Current green counts:
cdn 22, authorization 28, document 60+, file 10, management 49, notification 31,
search 23, user 38.

## Infrastructure and deployment files

On branch **`infrastructure/paraaaa-14`** (not on `dev`):
`deployment/infrastructure/` (compose for infra and data, nginx vhosts and
security headers, mysql `server.cnf`, openbao `server.hcl`),
`deployment/scripts/provision/` (base-host, openbao-host, data-host, nginx-host,
encrypt-swap, bootstrap-openbao.py, establish-durable-identities.py,
service-identities.py, database-identities.py, refresh-provisioner-token.py,
schedules.sh), `deployment/scripts/backup/` (backup.sh, openbao-snapshot.py,
prepare-backup-key.py, verify-restore.py), `deployment/scripts/health/`
(infrastructure.sh, provisioning-chain.sh, verify-identities.py,
validate-injected-credentials.sh), `deployment/scripts/secrets/`
(infrastructure.py, service-configtree.py),
`deployment/templates/application-compose.yml`, and
`docs/deployment/{server-baseline,server-operations,backup-recovery,
configuration-contract,infrastructure-validation,openbao-operations,
openbao-quickstart,outstanding-operator-actions}.md`.

## Cross-component relationships to remember

* cdn-service and npv-file-service must hold a **byte-identical**
  `app.cdn.link-signing-secret` and resolve `CDN_STORAGE_DIR` to the same
  location, or every download is a 404.
* document-service → search-service index writes need the same
  `X-NPV-Index-Token` value on both sides.
* Six services verify JWTs signed by npv-authorization-server; deliver a new key
  version to every verifier **before** switching the signer's active id.
* Paid search spans search-service and management-service: search spends the
  allowance through management's entitlement API with the caller's bearer.
