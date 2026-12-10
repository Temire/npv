# CHECKOUT — live execution checkpoint

Project: NPV (Nigeria Property Vault), repository `github.com/Temire/npv`,
workspace `/home/paperclip/projects/npv` on the VPS itself.
Last checkpoint: 2026-12-10 09:50Z, **PAR-1 (Maps key restrictions 09:45Z)** (VPS-hosted Paperclip; the old PARAAAA-*
identifiers belong to the previous instance). Current state only; history is in
`.agent/HISTORY.md` and `.agent/tasks/checkpoint-log.md`.

## Repository and revision

* Branch `dev`, source HEAD **4f672d0** (web images built here with the Maps key; code = f12682d + 037710f) + memory
  commits. Pushed to origin/dev at the end of each run (SOP).
* SOP: all NPV work on `dev`, always pushed to `origin/dev` (PROJECT.md Constraints).
* Agents push themselves over HTTPS with the run's injected GitHub credential (the `github-npv`
  SSH alias does not resolve on this host): `git push https://github.com/Temire/npv.git dev:dev`,
  then `git fetch https://github.com/Temire/npv.git dev:refs/remotes/origin/dev`.

## Environment (verified on the VPS, PAR-1)

* Agent = `paperclip` (uid 999), in `docker`, **no sudo**; `/opt/npv/*`, `/run/npv-secrets`,
  `/etc/letsencrypt/live`, nginx vhosts are root-only. Do not use docker-group access to write
  root-owned host files (bypasses OS controls). No JDK/Maven on host: build in containers.
* Infra (compose dir `/opt/npv/infrastructure`): `npv-data-mysql-1`, `npv-data-elasticsearch-1`
  (network `npv-data`, no host ports), `npv-infrastructure-openbao-1` (127.0.0.1:8200).
  Data on bind mounts under `/opt/npv/data`. ES cert SHA-256 `0E:9C:59:A1:…:CD:E2:12`, exp 2027-12-07.
* nginx vhosts for the three hosts proxy to 127.0.0.1 (8480 web, 8481 admin, 8490 gateway,
  `/cdn` → 8900); `/actuator` blocked; 25 MiB body limit. `paperclip.pario.ng` untouched.
* `infrastructure/paraaaa-14` (eb2a26e) holds VPS infra scripts and `docs/deployment/*`.

## PAR-1 deployment fixes (7ec03c5, bb7e4db, e6f1d49)

| Gap | Fix |
| --- | --- |
| `localhost` upstreams in gateway + inter-service URLs | `${VAR:localhost}`; Compose sets Docker DNS (D-096) |
| Gateway CORS `*`, `@CrossOrigin("*")` | explicit `NPV_CORS_ALLOWED_ORIGINS` (D-097) |
| Search ES client plain HTTP, no auth | `spring.elasticsearch.*` + pinned cert (D-098) |
| File links → nonexistent `cdn.pario.ng` | `https://npv-api.pario.ng/cdn` (D-095) |
| Spring 1 MB upload default | 20 MB/25 MB in Compose (D-099) |
| No Dockerfiles/compose on dev | `backend/`, `frontend/Dockerfile`, `deployment/application/*` |
| App secrets absent from vault | `operator/seed-application-secrets.py` (D-100), done |
| ES cert named `server.crt` | `install.sh es-cert` (bb7e4db), done |
| Search empty 200 on bad JWT | `@ResponseStatus(401)` (e6f1d49) |

Run order, endpoint matrix, rollback: `deployment/application/README.md`.

## Deployed (re-verified 2026-12-10 02:10Z)

* Images: `npv/npv-authorization-server:037710f` (no cascade on User.role; deployed 2026-12-10
  08:22Z, started clean, 0 restarts; public login probe → 404 "User not found" as before);
  `npv/npv-document-service:42ca800` (deployed 2026-12-10 05:48Z, 0 restarts, no ERROR); `npv/npv-web:4f672d0` and `npv/npv-web-admin:4f672d0` (2026-12-10 ~09:35Z, built with the Maps key); `npv/<svc>:1144238` for
  management, user (deployed ~23:10Z 12-09); `npv-search-service:e6f1d49`; all others `:45d877f`
  (api-gateway, cdn, file, notification). Each matches its module source at 1144238.
* 11 containers in compose project `npv-app`, all running, 0 restarts; infra (mysql, ES,
  openbao) healthy.
* Public: npv / npv-admin / npv-api.pario.ng have valid Let's Encrypt certs (expire
  2027-03-06/08/06), HTTP→HTTPS 301. SPAs → 200. Paperclip 200.
* API via https://npv-api.pario.ng: `POST /api/v1/user/login` without username → 400 field
  validation (gateway→user-service). Unknown routes → gateway 404. CORS preflight: npv and
  npv-admin → 200 with exact ACAO; foreign origin → 403. `/actuator/health` → 404.
  Anonymous subscription entitlement → 403.
* Public bundles: only `https://npv-api.pario.ng/api/v1/` (admin also has axios's internal
  `http://localhost` fallback, which is not config and not used by the browser).
* Internal: DNS+TCP+HTTP from caller containers verified earlier (see HISTORY); search→ES
  over TLS with pinned CA. No ERROR lines in the last 3h except document-service (below).
* Exposure: only 22/80/443 listen publicly; app ports are bound to 127.0.0.1.

## 77900a3: KYC as two standalone forms (operator report 22:55Z)

* Bug: after identity was saved (status STEP_2), every "Complete profile" link opened a
  two-tab MUI stepper that always started on identity, so address needed identity again.
* Fix (web only): `/auth/register/user-details` = identity form only, `/auth/register/complete`
  = address form only, stepper removed. `KycStepGate` (complete-registration/kyc-flow.tsx)
  redirects to the current step via `kycPathFor` (kyc-path.ts: STEP_1→identity,
  STEP_2/LAST_STEP→address, COMPLETED→dashboard); `/complete-registration` routes the same
  way. Client stores `step` (STEP_2), not `nextStep` (LAST_STEP); profile refetched per step;
  userId read at submit (address form could send 0). Duplicate register/registration-step2/3
  pages deleted. Verified: tsc+vite build, eslint 0 warnings, routes 200, bundle API URL.
  Not verified: in-browser journey (no automation here).

## 1144238 / e51dc3c fixes (deployed, tests in commit messages)

* web: the token is now sent on KYC `registration/step2|complete` (only step1 is anonymous).
* user→notification welcome-email path; management→user-service URL (`USER_SERVICE_URL`);
  admins created via auth-server `POST /admins` with the right role; activate/deactivate
  forwards the admin token (transactional rollback); owner-check denial is 403, not 401;
  missing Authorization → 401 in document/management; duplicate e-mail → 409.

## Earlier PAR-1 fixes (detail in HISTORY / commit messages)

* Search empty 200 on bad JWT → 401 (e6f1d49). Sign-up `gender` VARCHAR(5) + orphaned auth
  login → Flyway widen + local-save-first (193d1ca); orphan removed by the operator 22:02Z.

## No admin account on the live stack (found 21:28Z)

* Operator admin login → 404 "User not found". Cause: `LocalSuperAdminSeeder` (user-service)
  is `@Profile("local")`, so prod `admin_users` is empty. The auth-server `AdminSeeder` has
  **no** profile guard and seeds `super.admin@email.com` / public password `123456` as SUPER_ADMIN
  in `npv_authorization_server.users` (not publicly reachable: the gateway has no auth-server route,
  and admin login also needs an `admin_users` row).
* Fix: `operator/bootstrap-super-admin.py` (root; README step 8). Tested against a throwaway
  `mysql:8.4.13` container (`--network none`): insert, idempotent re-run, quote in name, seed
  account locked. Run on live DB by the operator at 21:48Z: all `ok`.
* Follow-up (not done, needs auth-server rebuild): add `@Profile("local")` to `AdminSeeder`.

## 3573ad7: open tabs reload onto a new release (KYC retest 05:45Z)

* Operator retest still showed the old tabbed KYC forms ("1 Identity details" stepper, then
  the MUI "Personal details/Address details" stepper) although 77900a3 was live. Cause: the
  browser kept running the pre-deploy bundle. The npv-web container log shows that browser
  fetched no page or JS after the 02:26Z deploy (only manifest/icon); SPA navigation never
  refetches index.html. Server headers were already correct (index no-cache, assets immutable).
* Fix: `src/utils/release-refresh.tsx` (both apps, mounted in main.tsx) compares the hashed
  entry script with a fresh `/index.html` (no-store) on focus/visibility, on navigation and
  every 5 min; once different, reloads on the next navigation (never mid-form). Off under
  Vite dev. Verified: tsc+vite build, eslint 0 warnings, live bundles contain the check and
  no old stepper strings. Not verified in a browser. Tabs opened before 3573ad7 still need
  one manual reload, since they don't have the check yet.

## Not verified / open

1. Done: operator browser pass (2026-12-10) covered customer sign-up/OTP/login, both KYC
   forms, dropdown search, super-admin login + admin list page, and customer refused at
   npv-admin (07:28Z). No browser automation was run by agents; console/network not captured.
2. Search→ES with app credentials is only proven by a clean startup; no paid search request yet.
3. Fixed in 42ca800: document-service unknown path → 404 (verified `GET /api/v1/property/` via
   npv-api), wrong method → 405. Auth `AdminSeeder` is now `@Profile("local")` (no prod seeding
   of the public-password admin; the already-seeded row stays locked by the operator).
4. Google Maps key: operator chose (09:30Z) to REUSE the old key from git history (D-094). Live in
   both web bundles at 4f672d0. Recover + rebuild (key never written to memory):
   `VITE_GOOGLE_MAPS_KEY="$(git show 487f1eb | grep '^-' | grep -oE 'AIza[0-9A-Za-z_-]{35}' | sort -u)" deployment/application/build.sh npv-web npv-web-admin`.
   09:45Z operator sent a "new" key: it is byte-identical to this one (already live), so no rebuild.
   Operator says it is now restricted; advised: Websites = https://npv.pario.ng/* + https://npv-admin.pario.ng/*,
   API = Maps JavaScript API only, no IP restriction (browser key). Map render not yet browser-verified.
5. Done 08:20Z: `npv/api-gateway:96ffbff-wip` removed (operator request; no container used it).

## Rollback

* 037710f: `NPV_RELEASE=42ca800 deployment/application/deploy.sh --no-deps npv-authorization-server`.
* 42ca800: `NPV_RELEASE=1144238 deployment/application/deploy.sh --no-deps npv-authorization-server npv-document-service`.

* 4f672d0 web (Maps key): `NPV_RELEASE=f12682d … --no-deps npv-web npv-web-admin`.
* f12682d web: `NPV_RELEASE=3573ad7 … --no-deps npv-web npv-web-admin`.
* 3573ad7 web: `NPV_RELEASE=77900a3 … --no-deps npv-web` and `NPV_RELEASE=45d877f … --no-deps npv-web-admin`.
* KYC forms: `NPV_RELEASE=1144238 deployment/application/deploy.sh --no-deps npv-web`.
* 1144238 release: `NPV_RELEASE=45d877f deployment/application/deploy.sh --no-deps <svc>` for
  npv-authorization-server, npv-document-service, npv-management-service, and
  `NPV_RELEASE=193d1ca … npv-user-service` (prior images still present locally).
* sign-up fix: `NPV_RELEASE=45d877f deployment/application/deploy.sh --no-deps npv-user-service`
  (the widened column is harmless to the old image).
* search fix: `NPV_RELEASE=45d877f deployment/application/deploy.sh --no-deps npv-search-service`.
* nginx: `sudo deployment/application/operator/install.sh nginx-rollback` (503 maintenance).
* App stop: `docker compose -p npv-app -f deployment/application/docker-compose.yml stop`
  (no volumes; data on bind mounts under `/opt/npv/data`).

## f12682d: type-to-search in dropdowns (operator report 06:55Z)

* Owner asked (KYC retest answer 06:55Z) for usable search in all dropdowns. Shared
  `NpvSelect` (both apps, 25 call sites) now pins a search box atop the menu when a list has
  > 5 options; typed keys stay in the box (menu jump-to-letter suppressed), arrows/Escape pass
  through; the selected label renders from the full list. Props/onChange shape unchanged.
  Native `<select>`s (data portal, admin list filter) keep the browser's own type-ahead.
* Verified: tsc 0 errors and vite build both apps (node:20 container); no eslint findings in
  the file (pre-existing warnings elsewhere: web 5, admin 3, under the lint limit of 10).
  `npv/npv-web:f12682d`, `npv/npv-web-admin:f12682d` live ~07:22Z; both 200; bundles contain
  the search box and only `https://npv-api.pario.ng/api/v1/`. Paperclip 200. Not browser-tested.
* The 07:10Z note from a parallel run calling this edit unattributed is superseded.

## Next action

PAR-1 closed 2026-12-10 07:30Z after the operator's admin-side pass (super-admin login and
list page OK; customer refused at npv-admin). Re-checked 07:29Z: 11 app containers up,
0 restarts, infra healthy; npv/npv-admin/Paperclip 200. No PAR-1 work remains.
08:18Z operator follow-ups: cascade removed (037710f, deployed) and old gateway image removed.
09:30Z: old Maps key reused and deployed in both web apps (4f672d0). Open: operator browser check of a
map page and key restriction in Google Cloud; paid search request with app credentials. Keep the SOP: work on `dev`, push to origin/dev.
