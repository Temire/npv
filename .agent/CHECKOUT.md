# CHECKOUT — live execution checkpoint

Project: NPV (Nigeria Property Vault), repository `github.com/Temire/npv`,
workspace `/home/paperclip/projects/npv` on the VPS itself.
Last checkpoint: 2026-12-09 ~21:50Z, **PAR-1** (VPS-hosted Paperclip; the old PARAAAA-*
identifiers belong to the previous instance). Current state only; history is in
`.agent/HISTORY.md` and `.agent/tasks/checkpoint-log.md`.

## Repository and revision

* Branch `dev`. PAR-1 source baseline 69bcd9b. origin/dev = **2ff6128** (operator pushed after
  running the bootstrap: three `ok` lines). Local ahead: f3fa7da (sign-up fix), 193d1ca
  (.gitignore), b4e89ed and the SOP checkpoint, **push pending** (verified via GitHub API
  2026-12-09 22:05Z: origin/dev still 2ff6128; the operator's last push did not land).
* SOP: all NPV work on `dev`, always pushed to `origin/dev` (PROJECT.md Constraints).
* Push from agent runs fails: the Paperclip git wrapper forces HTTPS and there is no managed
  GitHub identity. Read-only fetch: `git fetch https://github.com/Temire/npv.git
  +dev:refs/remotes/origin/dev`. Operator: `sudo -u paperclip git -C /home/paperclip/projects/npv push origin dev`.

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

## Deployed (verified 2026-12-09 21:22Z)

* Release: all components `npv/<svc>:45d877f`, **except `npv-search-service:e6f1d49`** and
  **`npv-user-service:193d1ca`** (21:58Z, `--no-deps`). Each image matches its module's
  source at 193d1ca.
* 11 containers in compose project `npv-app`, 0 restarts. Operator did `es-cert`, `nginx`
  and the push between 17:53Z and 21:13Z; search-service then came up cleanly.
* Public: npv / npv-admin / npv-api.pario.ng all have valid Let's Encrypt certs (expire
  2027-03-06/08), HTTP→HTTPS 301. SPAs `/`, `/login`, `/dashboard` → 200. Paperclip 200.
* API via https://npv-api.pario.ng: login (unknown user) → 404 "User not found" (gateway→user→
  MySQL). CORS preflight: npv and npv-admin origins → 200 with exact ACAO; foreign origin
  → 403. `/actuator/health` → 404. Search anon → 401; bad/expired token → 401 (after fix).
* Public bundles: customer has only `https://npv-api.pario.ng/api/v1/`; admin likewise
  plus axios's internal `http://localhost` fallback (not config, not used by the browser).
* Internal: DNS+TCP+HTTP from caller containers verified earlier (see HISTORY); search→ES
  over TLS verifies against the pinned CA `/run/npv/elasticsearch-ca.crt`, 401 without creds.
* Exposure: only 22/80/443 listen publicly; app ports are bound to 127.0.0.1.

## Fixed this run

* `npv-search-service` returned an **empty 200** for a malformed or expired JWT (no
  `@ExceptionHandler` advice, so `resolveException` resolved nothing). Fix: `@ResponseStatus(401)`
  on `UnauthorizedUserException` + `JwtAuthenticationFilterTest` (3 tests; fail 3/3
  without the fix). Search tests 25/25 pass (maven container, volume `npv-build-m2`).

## Customer sign-up 500 (operator browser test, 21:47Z) — fixed 193d1ca

* user-service: `Data too long for column 'gender'`: `users.gender` was VARCHAR(5), and the form
  sends "Female". `registerStep1`/`addAdmin` called the auth-server `createUser` **before** the
  local insert, so the failure left an orphaned auth login and the retries hit a duplicate email.
* Fix: Flyway `V20261209220000` widens to VARCHAR(20) (applied on start, verified in log);
  local `save` now runs before the remote call inside `@Transactional`; `SignupOrderingTest`
  (2). user-service tests 44/44 pass (maven container, `npv-build-m2`, `--network none`).
* The orphan for the operator's test email is still in `npv_authorization_server.users`. Remove
  it with `operator/remove-orphan-signup.py` (root; USER role and no user-service profile only).
  Tested on a throwaway mysql:8.4.13: orphan removed, a complete account and an admin refused.
* Pre-existing risk (not changed): auth-server `User.role` is `@ManyToOne(cascade = REMOVE)`, so
  any JPA delete of a user would cascade to the shared `roles` row. The script deletes in SQL.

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

## Not verified / open

1. Authenticated journeys (customer signup/OTP/login, paid search, admin workflows, admin-vs-
   customer separation with real tokens) need a test account or the operator signing up in a
   browser. No browser automation was run; browser console/network checks are still human.
2. Search→ES with app credentials is only proven by a clean startup and no errors, since no
   authenticated search request has been made.
3. Pre-existing management-service error mapping: type mismatch / unauthorized → 500
   (e.g. `/subscription/user/me/entitlement` with a bad token → 500 internally). Out of scope.
4. Google Maps browser key not supplied (`VITE_GOOGLE_MAPS_KEY`, D-063).
5. Pre-existing image `npv/api-gateway:96ffbff-wip` left untouched.

## Rollback

* sign-up fix: `NPV_RELEASE=45d877f deployment/application/deploy.sh --no-deps npv-user-service`
  (the widened column is harmless to the old image).
* search fix: `NPV_RELEASE=45d877f deployment/application/deploy.sh --no-deps npv-search-service`.
* nginx: `sudo deployment/application/operator/install.sh nginx-rollback` (503 maintenance).
* App stop: `docker compose -p npv-app -f deployment/application/docker-compose.yml stop`
  (no volumes; data on bind mounts under `/opt/npv/data`).

## Next action

Orphan login removed (operator, 22:02Z). Operator: push dev (origin/dev must reach this
checkpoint), then retry the browser pass: customer sign-up/OTP/login, admin login,
customer refused by admin. Follow-ups: `@Profile("local")` on auth `AdminSeeder`; drop
`cascade = REMOVE` on auth `User.role`.
