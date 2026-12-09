# CHECKOUT — live execution checkpoint

Project: NPV (Nigeria Property Vault), repository `github.com/Temire/npv`,
workspace `/home/paperclip/projects/npv` on the VPS itself.
Last checkpoint: 2026-12-09, **PAR-1** (VPS-hosted Paperclip; the old PARAAAA-*
identifiers belong to the previous instance). This is current state, not
history; history is `.agent/HISTORY.md` and `.agent/tasks/checkpoint-log.md`.

## Repository and revision

* Branch `dev`, fast-forwarded 487f1eb → **69bcd9b** (= `origin/dev` at
  2026-12-09) at the start of PAR-1. Baseline for PAR-1 source changes: 69bcd9b.
* Fetch/push: agent runs use a sandboxed `HOME`, so the `github-npv` alias in
  `/home/paperclip/.ssh/config` is not seen. The deploy key there authenticates
  (`ssh -T` → "Hi Temire/npv!"), but the Paperclip git wrapper forces
  `url.https://github.com/.insteadOf git@github.com:` and clears credential helpers,
  so every push goes over HTTPS and fails without a managed identity. Bypassing the
  wrapper was deliberately not done (platform control). Read-only fetch works:
  `git fetch https://github.com/Temire/npv.git +dev:refs/remotes/origin/dev`
  (re-checked 2026-12-09: origin/dev still 69bcd9b).
  **Push is blocked** until an operator binds a managed GitHub identity for this agent,
  or pushes `dev` from a normal shell (`git push origin dev`, which fast-forwards).
* `infrastructure/paraaaa-14` (eb2a26e) fetched to `origin/infrastructure/paraaaa-14`;
  it holds all VPS infra scripts and `docs/deployment/*`.

## Environment facts verified on the VPS (PAR-1)

* Agent runs as `paperclip` (uid 999), member of `docker`, **no sudo**.
  `/opt/npv/*`, `/run/npv-secrets`, `/etc/letsencrypt/live` are root-only;
  nginx vhosts readable but not writable. Using docker-group access to write
  root-owned host files would bypass OS controls — deliberately not done.
* No JDK/Maven on host → backend builds must run in containers. Node + npm on host.
* 6 CPU, 11 GiB RAM (8.6 GiB free), 171 GB free disk.
* Running: `npv-data-mysql-1`, `npv-data-elasticsearch-1` (both healthy, no host
  ports, network `npv-data`), `npv-infrastructure-openbao-1` (127.0.0.1:8200).
  Compose project dir `/opt/npv/infrastructure`. Data on bind mounts under
  `/opt/npv/data`, not named volumes.
* nginx: vhosts `npv.pario.ng`, `npv-admin.pario.ng`, `npv-api.pario.ng`
  (503 maintenance + Let's Encrypt TLS + HTTP→HTTPS), `paperclip.pario.ng`
  (200, untouched). `/actuator` blocked on the API vhost; 25 MiB body limit.

## Gaps found and their fixes (PAR-1, commit 7ec03c5, local only)

| Gap | Fix |
| --- | --- |
| `localhost` upstreams in gateway + inter-service URLs | `${VAR:localhost}` placeholders; Compose sets Docker DNS (D-096) |
| Gateway CORS `*`, `@CrossOrigin("*")` on UserApi | explicit origins via `NPV_CORS_ALLOWED_ORIGINS`; annotation removed (D-097) |
| Search ES client plain HTTP, no auth | reads `spring.elasticsearch.*` + pinned cert (D-098) |
| File links → nonexistent `cdn.pario.ng` | `https://npv-api.pario.ng/cdn` via nginx (D-095) |
| Spring 1 MB upload default vs nginx 25 MiB | 20 MB/25 MB env in Compose (D-099) |
| No Dockerfiles/compose on dev | `backend/Dockerfile`, `frontend/Dockerfile`, `deployment/application/*` |
| App secrets absent from VPS vault | `operator/seed-application-secrets.py` (D-100) — **operator must run** |

Run order, endpoint matrix and rollback: `deployment/application/README.md`.

## Verification so far

* Tests (in maven container): api-gateway 1/1, npv-user-service 42/42,
  npv-search-service 22/23 — the one error is `contextLoads` needing a live MySQL
  on localhost (environmental, unrelated to the change).
* Customer bundle built with defaults: only `https://npv-api.pario.ng` as API
  origin; no localhost/private hosts.
* ES pinning: curl with the presented cert as sole trust anchor → TLS verified,
  HTTP 401 unauthenticated. Cert CN=elasticsearch, SAN elasticsearch/localhost/
  127.0.0.1, expires 2027-12-07, SHA-256 `0E:9C:59:A1:…:CD:E2:12` (operator: confirm
  against `/opt/npv/configuration/tls/elasticsearch/`).
* `docker compose config` valid; scripts pass `bash -n` / `py_compile`.
* **Step 1 done (2026-12-09):** all 11 images built by `build.sh` as `npv/<svc>:45d877f`
  (45d877f = 7ec03c5 source + memory-only commit). Both SPA bundles embed only
  `https://npv-api.pario.ng` as API origin (admin's one `http://localhost` is axios's
  internal non-browser fallback, not config). Interim tags `npv/*:par1`,
  `npv/api-gateway:7ec03c5` are superseded but kept.
* NOT yet run: services (blocked on secrets), nginx switch, public journeys.

## Deployment state (release 45d877f)

* Operator steps 2–4 done 18:20 CET: 9 identities delivered; all app secrets seeded
  (SMTP + Paystack test key supplied by operator); 8 config trees `ok`. Push done:
  origin/dev = **2c9774e**. ES cert copy FAILED: the file is `server.crt`, not
  `elasticsearch.crt` → fixed in bb7e4db (`install.sh es-cert` subcommand).
* **Deployed** `NPV_RELEASE=45d877f deploy.sh <all except npv-search-service>`: 8 backends
  + 2 SPAs running, 0 restarts, every backend logged `Started … in 56–107 s`, no ERROR /
  UnknownHost / connection-refused at startup (DB connections OK). Peak load 18 during
  startup; Paperclip stayed 200.
* npv-search-service NOT started: its cert mount source is missing, and starting it would
  make dockerd create a directory there. Start it after `es-cert`:
  `NPV_RELEASE=45d877f deployment/application/deploy.sh npv-search-service`.
* Verified on loopback (127.0.0.1:8490 gateway): `POST /api/v1/user/login` (unknown user)
  → 404 "User not found" from user-service (gateway→user→MySQL path OK). CORS preflight:
  npv-admin origin → 200 with exact ACAO; foreign origin → 403. property/subscription
  routes reach document/management (app 500 on a non-numeric id: pre-existing error
  mapping, type mismatch → 500 not 400). Search route → UnknownHost (not started, expected).
* Internal DNS+TCP+HTTP from caller containers OK: user→auth:8590, user→notification:8596,
  file/document→user:8592, document→notification, management→auth, gateway→file/document/
  management/user (responses 403/500 come from the target apps, since actuator isn't exposed).
* SPAs: 8480 `/`, `/login`, `/verify-certificate` and 8481 `/dashboard` → 200 text/html.
* nginx templates differ from live vhosts only by the proxied `location /` + snippet
  include; same certs and listeners.

* **2026-12-09 ~21:10Z:** operator ran `install.sh es-cert` (ok, CN=elasticsearch, SHA-256
  0E:9C:…:E2:12 — matches) and `install.sh nginx` (nginx -t ok, graceful reload, backup
  `/opt/npv/releases/nginx-backup/20261209190958`); pushed origin/dev = **a88c4d0**.
  npv-search-service started (`Started … in 62 s`, 0 restarts). **All 11 containers at
  release 45d877f are live.**

## Public verification (2026-12-09 21:13Z, curl from the VPS)

* TLS valid on all 3 hosts (Let's Encrypt; npv/npv-api expire 2027-03-06, npv-admin
  2027-03-08); `certbot.timer` active. HTTP → 301 HTTPS on all 3.
* npv.pario.ng `/`, `/login`, `/verify-certificate` → 200 text/html; npv-admin `/dashboard` → 200.
  Served bundles: only API origin `https://npv-api.pario.ng` (admin's `http://localhost` is axios internal).
* npv-api: `POST /api/v1/user/login` unknown user → 404 "User not found" (gateway→user→MySQL);
  missing field → 400 validation. CORS preflight: npv / npv-admin origins → 200 exact ACAO;
  foreign origin → 403. `/actuator/health` → 404 (blocked). Unauthenticated
  `/api/v1/user/all` → 403, `/api/v1/files/1` → 403, `/api/v1/search/properties` → 401.
* search → elasticsearch:9200: DNS + TCP ok; curl with the mounted pinned cert → verify=0, 401 (no creds).
* Listening on non-loopback: only 22, 80, 443. Paperclip 200. Memory 6.2/11.9 GiB used.

## Known issues / not verified

* Authenticated journeys (signup/OTP mail, login, property, subscription/Paystack test,
  admin access separation) not exercised by the agent — operator chose to test via browser.
* Pre-existing error mapping: missing `Authorization` header / bad path params on
  property & subscription routes → 500 instead of 401/400 (app code, not deployment).
* No browser automation available here: console/CORS/mixed-content seen only via HTTP + bundle checks.
* `npv/api-gateway:96ffbff-wip` image of unknown origin left untouched.
* Google Maps browser key not supplied (`VITE_GOOGLE_MAPS_KEY`, D-063 rotation open).

## Next action

Operator browser test at https://npv.pario.ng (sign up → OTP → login) and admin login at
https://npv-admin.pario.ng; fix whatever it surfaces. Push this checkpoint commit (agent has
no push credential): `sudo -u paperclip git -C /home/paperclip/projects/npv push origin dev`.
Rollback: `sudo deployment/application/operator/install.sh nginx-rollback`;
`docker compose -p npv-app -f deployment/application/docker-compose.yml stop` (no volumes removed).
Redeploy/upgrade: `NPV_RELEASE=<tag> deployment/application/deploy.sh [service…]`.
