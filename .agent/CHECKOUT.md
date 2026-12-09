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

## Blockers (human action)

1. **Operator (root):** steps 2–4 and 6 in `deployment/application/README.md`
   — refresh identities, seed secrets (needs provisioner token, SMTP password,
   Paystack test key), materialize config trees, later switch nginx.
   Confirm the Elasticsearch certificate filename used by `install.sh secrets`.
2. **Push:** deploy key `~paperclip/.ssh/npv_deploy_key` (ED25519, SHA256:nKcGTGGy…,
   comment `pario-paperclip-npv`) authenticates to Temire/npv (verified 2026-12-09
   with `ssh -i … -T github-npv`), but agent runs can't use it: the runtime sets
   `core.sshCommand=ssh -F /dev/null -o IdentityFile=none`, and `$HOME` is a temp dir.
   Do not bypass that. Operator pushes with `sudo -u paperclip git -C
   /home/paperclip/projects/npv push origin dev`. Write access is unconfirmed; GitHub
   deploy keys can't be edited, so re-add with "Allow write access" if refused.
   Fallback approved 2026-12-09: squashed push via the connected GitHub account (new hashes).
3. Pre-existing image `npv/api-gateway:96ffbff-wip` (rev not in repo, compose
   project "application") — left untouched; origin unknown.
4. Google Maps browser key not supplied → maps render without a key until
   `VITE_GOOGLE_MAPS_KEY` is provided at build (D-063 rotation still open).

## Images

`deployment/application/build.sh` at 45d877f (log `/tmp/npv-build-par1.log`,
per-image `.build-logs/`). Do not start containers before operator steps 2–4: with
missing sources, root dockerd would create empty `/run/npv-secrets/backend/*` dirs and
a *directory* at `/opt/npv/releases/elasticsearch-ca.crt`.

## Next action

After operator steps 2–4: `NPV_RELEASE=45d877f deployment/application/deploy.sh`,
check logs, verify DB/ES/inter-service connectivity, then request step 6 (nginx).
