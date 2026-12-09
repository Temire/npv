# CHECKOUT — live execution checkpoint

Project: NPV (Nigeria Property Vault), repository `github.com/Temire/npv`,
workspace `/home/paperclip/projects/npv` on the VPS itself.
Last checkpoint: 2026-12-09 ~21:50Z, **PAR-1** (VPS-hosted Paperclip; the old PARAAAA-*
identifiers belong to the previous instance). Current state only; history is in
`.agent/HISTORY.md` and `.agent/tasks/checkpoint-log.md`.

## Repository and revision

* Branch `dev`. PAR-1 source baseline 69bcd9b. origin/dev = **e6f1d49** (pushed by the operator);
  local is ahead by 40d2a1f (memory) and the super-admin bootstrap commit, **push pending**.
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

* Release: all components `npv/<svc>:45d877f`, **except `npv-search-service:e6f1d49`**.
  Source-wise 45d877f == 7ec03c5 and e6f1d49 adds only the search-service fix, so every
  running image matches the source at e6f1d49.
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

## No admin account on the live stack (found 21:28Z)

* Operator admin login → 404 "User not found". Cause: `LocalSuperAdminSeeder` (user-service)
  is `@Profile("local")`, so prod `admin_users` is empty. The auth-server `AdminSeeder` has
  **no** profile guard and seeds `super.admin@email.com` / public password `123456` as SUPER_ADMIN
  in `npv_authorization_server.users` (not publicly reachable: the gateway has no auth-server route,
  and admin login also needs an `admin_users` row).
* Fix: `operator/bootstrap-super-admin.py` (root; README step 8). Tested against a throwaway
  `mysql:8.4.13` container (`--network none`): insert, idempotent re-run, quote in name, seed
  account locked. **Not yet run on the live DB.**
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

* search fix: `NPV_RELEASE=45d877f deployment/application/deploy.sh --no-deps npv-search-service`.
* nginx: `sudo deployment/application/operator/install.sh nginx-rollback` (503 maintenance).
* App stop: `docker compose -p npv-app -f deployment/application/docker-compose.yml stop`
  (no volumes; data on bind mounts under `/opt/npv/data`).

## Next action

Operator runs `sudo python3 deployment/application/operator/bootstrap-super-admin.py`, pushes
dev, then does the browser pass (admin login, customer signup/OTP/login, customer refused by admin).
