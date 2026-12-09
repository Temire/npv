# PARAAAA-14 — VPS infrastructure provisioning

Status: complete except offsite backups, which the Board deferred. Everything
lives on branch **`infrastructure/paraaaa-14`** (`eb2a26e`, pushed to origin) and
**not on `dev`** — check that branch out for any server work. Run-by-run detail is
in `.agent/tasks/checkpoint-log.md` (12-06 to 12-08). Definition-of-done evidence
is `docs/deployment/infrastructure-validation.md` on that branch.

## What exists on the host

Contabo Ubuntu 24.04.5 x86_64, 6 vCPU, ~12 GB RAM, 200 GiB disk. Docker 29.10.1
with the Compose plugin, nginx 1.24, Certbot 2.9, fail2ban, UFW at 22/80/443 with
a Docker ingress guard, bounded logs, unattended security updates, and 4 GiB swap
encrypted with an ephemeral dm-crypt key.

* **TLS**: Let's Encrypt certificates for `npv.pario.ng`, `npv-admin.pario.ng` and
  `npv-api.pario.ng`. All three measured externally: verify 0, HTTP 301 to HTTPS,
  the full security-header set including HSTS present even on the 503 maintenance
  response, `renew --dry-run` passing, `nginx -t` passing.
* **OpenBao 2.7** on `127.0.0.1:8200` only, private TLS, Raft storage, declarative
  audit. mlock is unsupported in 2.7 so that setting was removed and
  `memory.swap.max=0` is set on the cgroup instead. Initialized and unsealed by the
  **operator**; the agent has never held an unseal key or the root token.
* **Identity chain**: a durable provisioner AppRole on persistent disk means
  `refresh-provisioner-token.py` mints provisioning tokens with no root token and
  no operator present, and `npv-provisioner-token.timer` (01:00/13:00 UTC,
  `OnBootSec=10min`, Persistent) keeps it from lapsing.
* **Data**: MySQL 8.4.13 and Elasticsearch 8.19.26, pinned digests, on an internal
  Docker network with no host listener at all. See
  `.agent/tasks/PARAAAA-15-16.md` for the schema and operator access.
* **Backups**: nightly encrypted archive carrying a real `openbao.snap` (Raft API
  snapshot), a full MySQL dump of all six schemas, the Elasticsearch snapshot and
  the document tree, with `verify-restore.py` passing 14/14 on a fresh archive and
  asserting the absence of runtime secret material.
* Idle footprint: MySQL ~241 MiB, Elasticsearch ~1.05 GiB, OpenBao ~82 MiB; host
  2.5 GiB of 11 GiB used; ~1.37 GiB against a 3.35 GiB budget.

## Findings worth keeping

* **A 403 from OpenBao is not an expired token.** That wrong default suspect cost a
  whole run's diagnosis: a token with 86320s left was reported as expired when the
  real cause was the `npv-provisioner` policy having no `delete` capability
  (confirmed through `sys/capabilities-self`). Both verifiers now call
  `auth/token/lookup-self` before attributing a 403, and the fix was to stop the
  verifier deleting its own probe — not to widen the policy. The deletion and
  history-destruction refusals are now asserted as checks.
* **Real recurring defect, closed:** the provisioning token was periodic with a 24h
  period and nothing renewed it, so it lapsed about a day after minting, silently.
  `backup.sh` then fell back from a consistent Raft API snapshot to a copy of the
  raft directory, and both verifiers aborted. The 02:30 UTC run on 2026-12-08 had
  degraded exactly that way. `schedules.sh` installs the refresh timer and adds
  `ExecStartPre=-` so a sealed OpenBao still yields a fallback archive rather than
  none; it also brought two pre-existing backup units into source control — they
  had existed only on the host.
* Service AppRole secret ids live **24h / 10 uses** by design, so
  `provisioning-chain.sh` reporting them stale is correct behaviour, not a fault.
  Re-mint with `service-identities.py` before deploying services.
* Two suspected defects were **retracted rather than reported**: "Snapshot
  unavailable: IndexError" was a missing destination argument in the agent's own
  invocation, and `backup.sh` failing under `sh` is a bash script correctly invoked
  directly by its unit. All `sh`-invoked scripts are POSIX-clean.
* SSH host identity was verified against an operator-supplied fingerprint with an
  `ssh2` host verifier **before** any password was used. Native Windows OpenSSH
  exits 255 even for `-V` on that host; Git's OpenSSH worked.
* All 23 deployed scripts under `/opt/npv` were verified byte-identical to their
  committed blobs, so the repository accurately records the host.
* External port probe: only 22/80/443 reachable; 2375, 2376, 3306, 8200, 8490,
  8590-8596, 8900, 9200, 9300 all filtered.

## Deliberately not done

* **No host reboot and no OpenBao container restart.** Both seal OpenBao, whose
  unseal keys are operator-held, so testing them spends an operator intervention.
  Reboot recovery is one operator command (unseal, twice) and the ordered sequence
  is in `docs/deployment/server-operations.md`.
* **No application deployment.** No service JAR and no built SPA runs on the host.
  `deployment/templates/application-compose.yml` is the starting point.

## Open

* **Offsite backups** — the one real gap, deferred by the Board. The encrypted
  archives and the age identity that decrypts them both live on the VPS, so losing
  the VPS loses both.
* Elasticsearch TLS and authentication for the application's client, Compose DNS
  upstreams in `application.yml`, and blocking Actuator at nginx all belong to the
  deployment task.
* `VPS_IP`, `VPS_USER`, `VPS_PASSWORD`, `VPS_SSH_PORT` were Paperclip secret
  bindings and were already lost once when the agent adapter changed. They must be
  re-bound on the new instance before any server work.
