# Infrastructure validation results

Recorded 2026-12-07 against the live staging VPS. Results below are measured
output, not expectations. Items that could not be verified are stated as such.

## Access and host

- Host key verified against the operator-supplied Ed25519 fingerprint before
  any password authentication, and pinned. UID 0 confirmed.
- Ubuntu 24.04.5, 6 vCPU, 193 GiB root filesystem, 11960 MiB RAM.
- A dedicated Ed25519 deploy key is now installed in `/root/.ssh/authorized_keys`
  and key-only authentication was verified. Password authentication remains
  enabled, so operator access through MobaXterm and Contabo VNC is preserved.
  `authorized_keys` contains exactly one valid key entry.
- Effective `sshd -T`: port 22, `pubkeyauthentication yes`,
  `passwordauthentication yes`, `permitrootlogin yes`.

## Installed software

Docker Engine 29.10.1 with Compose plugin 5.8.1, Nginx 1.24.0, Certbot 2.9.0,
Fail2ban 1.0.2, OpenSSL 3.0.13, age. Docker daemon log rotation is configured
(`local` driver, 10 MB x 3, `live-restore` enabled).

## Infrastructure services

| Service | Version | State |
| --- | --- | --- |
| MySQL | 8.4.13 | up, healthy |
| Elasticsearch | 8.19.26 | up, healthy |
| OpenBao | 2.7.3 | up, healthy, initialized, unsealed |

OpenBao reports `"initialized":true,"sealed":false`. It is published only on
`127.0.0.1:8200`. MySQL and Elasticsearch publish no host ports at all.

## MySQL

Six schemas: `npv_authorization_server`, `npv_document_service`,
`npv_management_service`, `npv_notification_service`, `npv_search_service`,
`npv_user_service`.

Twelve application accounts, a migration (`_mig`) and runtime (`_rt`) identity
per schema. Runtime grants are `SELECT, INSERT, UPDATE, DELETE, EXECUTE` on the
owning schema only; migration identities additionally hold DDL on that schema.
No application uses the `root` account.

A defect was found and fixed during this validation: `server.cnf` was mounted
mode 0640 root-only, so mysqld — running as uid 999 — could not read it and
logged `npv.cnf not found (OS errno 13 - Permission denied)`. The server had
been running entirely on defaults. The file was made world-readable (it holds
only tuning values, no secrets) and the container restarted. Settings now
applied and confirmed by querying the running server:

- `innodb_buffer_pool_size` = 536870912 (512 MiB), previously 128 MiB
- `time_zone` = `+00:00`, previously `SYSTEM`
- `performance_schema` = OFF, `max_connections` = 100, `skip_name_resolve` = ON
- `character_set_server` = utf8mb4, `collation_server` = utf8mb4_0900_ai_ci

Data persisted across a full container restart (probe row written before the
restart was present afterwards; the probe table was then dropped).

## Elasticsearch

Single node, 512 MiB heap (`-Xms512m -Xmx512m`), TLS enabled, authentication
enforced — an unauthenticated request returns 401. A dedicated `npv_search`
native user exists; the `elastic` superuser is not used by applications.

Cluster health was `yellow` with one unassigned shard, because a single node
cannot allocate replicas. Replicas were set to 0 on existing indices and an
index template `npv-single-node-defaults` (priority 200, patterns `npv-*`,
`properties`, `properties-*`, `certificates*`, `search-*`) now applies
`number_of_replicas: 0` and `number_of_shards: 1` to future NPV indices. A
first attempt using pattern `*` at priority 0 was rejected for colliding with
built-in monitoring templates and was replaced by the scoped template above.

Cluster health is now `green` with 0 unassigned shards. The `properties` index
exists. Data persisted across a container restart and health returned to green.

## Secrets management

KV v2 is mounted at `secret/`, hierarchy `secret/npv/staging/...`. AppRole
authentication is enabled with nine service roles, one per backend service.

Least-privilege enforcement, measured per path:

| Request | Result |
| --- | --- |
| service reads its own `backend/<service>` | 200 |
| service reads another service's secret | 403 |
| service reads `infrastructure/mysql` | 403 |
| service lists `metadata/npv/staging/backend` | 403 |
| service reads `sys/policies/acl` | 403 |
| service **writes** its own path | 403 (read-only) |
| unauthenticated `sys/mounts` | 403 |

Issued tokens are service-type, 900 s TTL, carrying only `default` plus the
service's own policy.

Six services hold populated secrets: the five remaining DB-backed services plus
`npv-search-service`, which additionally holds `spring.elasticsearch.*`.
`api-gateway`, `cdn-service` and `npv-file-service` have roles and policies but
no secrets yet; they have no database of their own.

### Secret injection, verified end to end

`service-configtree.py` authenticates with the service's own read-only AppRole,
writes an atomic generation directory, swaps it in by symlink rename, revokes
its own token and prints no values. Config trees were materialized for all six
populated services. Files are mode 0400 owned by uid 10001. No OpenBao token
was found in any config tree.

Fail-closed behaviour was verified: running it for `api-gateway`, which has no
secrets, refused with `Secret injection failed closed` and created no files.

The injected credentials were then proved to actually work. For each of the six
services the materialized `spring.datasource.*` values authenticated to MySQL as
that service's own `_rt` runtime user against its own schema, and `CREATE TABLE`
was denied in every case. The `npv-search-service` Elasticsearch credentials
returned 200 on its own index and 403 on `_security/user`. This is recorded by
`deployment/scripts/health/validate-injected-credentials.sh`.

## Network exposure

External IPv4 probe from an off-host vantage point: 22, 80 and 443 open; 2375,
2376, 3306, 8200, 9200, 9300, 33060, 8490 and 8900 all closed or filtered.

UFW is active and allows only 22, 80 and 443 on both address families. A
`DOCKER-USER` chain delegates to an `NPV-DOCKER` guard, so Docker cannot bypass
the host policy.

IPv6: the external probe was **inconclusive** — this vantage point has no IPv6
egress, so every IPv6 port appeared closed including 22, 80 and 443, which are
in fact open. Posture was instead verified authoritatively from the ruleset:
`ip6tables` INPUT policy is DROP, and the only globally accepted destination
ports are 22, 80 and 443. The three additional IPv6 allowances are correctly
scoped to link-local and multicast and are not internet-reachable: DHCPv6 (546)
restricted to `fe80::/10` source and destination, mDNS (5353) to `ff02::fb/128`,
SSDP (1900) to `ff02::f/128`. No AAAA records are published for the NPV domains.

Fail2ban is active with the SSH jail enabled.

## Domains and TLS

| Domain | DNS | Certificate |
| --- | --- | --- |
| npv.pario.ng | 77.216.203.42 | Let's Encrypt, expires 2027-03-06 |
| npv-api.pario.ng | 77.216.203.42 | Let's Encrypt, expires 2027-03-06 |
| npv-admin.pario.ng | **does not exist** | none |

Both live domains serve HTTPS with `ssl_verify_result 0`, return the expected
503 maintenance response, and redirect HTTP to HTTPS with 301. The Certbot
renewal timer is enabled and renewal dry-runs succeeded.

`npv-admin.pario.ng` was re-checked directly against the authoritative
nameservers for `pario.ng` (`nsc.go54.com`, `nsd.go54.com`): both return
NXDOMAIN for A and CNAME. This is not propagation delay — the record is absent
at the authority. Its Nginx vhost is already configured and no certificate was
attempted, per the instruction not to retry issuance against unresolved DNS.

### Security headers defect, found and fixed

Both live domains were returning no security headers despite three
`add_header` directives in each server block. Cause: nginx does not merge
`add_header` across scopes — a block declaring any `add_header` discards those
inherited from its parent, and the `location /` maintenance block declared
`add_header Retry-After`, silently dropping all three.

A shared snippet `npv-security-headers.conf` is now included in both the server
and location scopes of all three vhosts. Verified externally on both live
domains: `X-Content-Type-Options`, `X-Frame-Options`,
`Referrer-Policy`, `Cross-Origin-Opener-Policy` and
`Strict-Transport-Security: max-age=15552000` are all present. HSTS
deliberately omits `includeSubDomains` and `preload` so that unrelated
`pario.ng` hosts are unaffected.

## Resource consumption, measured

Host: 1936 MiB used of 11960 MiB, 10024 MiB available. Disk 11 GiB used of
193 GiB, 183 GiB free. Swap 4 GiB encrypted, 0 B in use.

| Container | Memory | Limit | CPU |
| --- | --- | --- | --- |
| MySQL | 233 MiB | 1.5 GiB | 2.41% |
| Elasticsearch | 1007 MiB | 2 GiB | 1.75% |
| OpenBao | 78 MiB | 512 MiB | 2.56% |

Total infrastructure footprint is roughly 1.3 GiB, leaving ample room for the
4.5 GiB backend budget. These are idle measurements; no application services
are running.

Encrypted swap persistence is configured through `/etc/crypttab`
(`npv-swap /swapfile /dev/urandom swap,cipher=aes-xts-plain64,size=256`) with a
generated `systemd-cryptsetup@npv-swap.service`, so it is recreated with a fresh
random key on each boot. `vm.swappiness=10` and `vm.max_map_count=1048576`
persist via `/etc/sysctl.d`. This was verified from configuration, not by
rebooting: a reboot re-seals OpenBao and would require operator unsealing, so it
was deliberately not performed.

## Backup

See [backup-recovery.md](backup-recovery.md). The timer is enabled and active,
a real run succeeded, the restore sequence was verified by round trip, and real
archives resist decryption by an unrelated identity.

## Not verified / outstanding

- `npv-admin.pario.ng` A record absent at the authority; vhost ready, no
  certificate.
- Host reboot behaviour (encrypted swap, container restart policies) verified
  from configuration only, not by an actual reboot.
- `secret/npv/staging/shared` is not populated. Every service policy grants read
  on it, and `service-configtree.py` does not require it, so nothing is blocked.
  Writing it requires a provisioning token.
- The age backup identity is still on the VPS inside OpenBao, and no offsite
  destination is configured.
- The initial OpenBao root token has not been revoked, and no dedicated operator
  administration identity exists yet. Both require the root token.
- IPv6 exposure confirmed from the ruleset, not from an external IPv6 probe.

## Re-validation, 2026-12-08

Independently re-measured after a 39-hour OpenBao uptime and an unattended
overnight backup. Everything below is fresh output, not a restatement.

Confirmed still good:

- SSH key authentication works; UID 0. Host key matched the pinned operator
  fingerprint again on connect.
- All three containers healthy. OpenBao `initialized:true, sealed:false` after
  39 hours up. MySQL and Elasticsearch up 10 hours after their last restart.
- Elasticsearch cluster `status: green`, 1 node, 4 of 4 shards active, 0
  unassigned.
- All six service MySQL identities authenticate as their own
  `*_rt@%` runtime user against their own schema, and `CREATE` is denied for
  each. Elasticsearch search credential returns HTTP 200 on the properties
  index and HTTP 403 on a privileged endpoint.
- External HTTPS on `npv.pario.ng` and `npv-api.pario.ng`: certificate
  verification result 0, HTTP 503 maintenance as intended, and
  `X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy` and
  `Strict-Transport-Security: max-age=15552000` all present on the 503 itself.
  Plain HTTP returns 301 to the matching HTTPS host. Certificates valid 88 more
  days; `certbot.timer` last ran 2026-12-08 04:12.
- Public TCP exposure re-probed from outside: 22, 80 and 443 open; 3306, 9200,
  9300, 8200, 2375 and 2376 all closed or filtered.
- `npv-backup.timer` fired unattended at 2026-12-08 03:33 and completed with
  `ExecMainStatus=0`. Five encrypted archives retained, newest 37.6 MB.
- Every provisioning, secret, health and backup script on the host is
  byte-identical to its committed blob on this branch (20 files, SHA-256
  compared after LF normalization). The repository is an accurate record of
  what is deployed.

Measured resource consumption (idle, no application services):

| Container | Memory | Limit | CPU |
| --- | --- | --- | --- |
| MySQL | 233 MiB | 1.5 GiB | 2.09% |
| Elasticsearch | 1071 MiB | 2 GiB | 1.73% |
| OpenBao | 81 MiB | 512 MiB | 4.01% |

Host: 1.9 GiB used of 11 GiB, 9.8 GiB available. Disk 11 GiB used of 193 GiB,
183 GiB free. Swap 4 GiB, 0 B in use.

### New finding: the provisioning token lapse has a wider blast radius

The short-lived token written by `bootstrap-openbao.py` is now rejected with
HTTP 403. That was already known to block secret *writes*. Re-testing showed it
also disables two things previously recorded as passing, because both read their
inputs from OpenBao:

- `verify-restore.py` — could not fetch the stored age identity.
- `verify-identities.py` — could not read any stored service identity.

Neither is a defect in the backups or the identities themselves; the archives
and the six runtime credentials were re-verified independently above. It is a
loss of the ability to *re-verify* them unattended. Both scripts previously
surfaced this as a Python traceback or a bare `HTTP Error 403`, which is why the
cause was not obvious. Both now fail closed with a message naming the fix, and a
new read-only diagnostic reports the whole chain in one command:

```sh
sudo sh /opt/npv/scripts/health/provisioning-chain.sh
```

It checks OpenBao reachability and seal state, whether the durable provisioner
AppRole exists on persistent disk, whether the token is valid, and how much
runtime material is currently materialized, then prints the single next command.
Verified against the live host in the current state: it correctly reports
`Provisioner AppRole ABSENT`, `Provisioning token REJECTED`, 9 service
identities, 13 config trees and 4 infrastructure credentials present, and
directs the operator to `establish-durable-identities.py`. Exit status 0 when
the chain is usable, 1 when action is required, 2 when OpenBao is sealed or
unreachable.

### Why a reboot still has not been performed

This is now a stronger reason than on 2026-12-07, not a weaker one. All runtime
secret material — the nine service AppRole credentials, the thirteen Spring
config trees and the four infrastructure credentials — lives in tmpfs under
`/run/npv-secrets` by design, and a reboot erases it. Re-materializing it
requires a provisioning token, which currently cannot be minted without the
root token. A reboot today would therefore clear a validated secrets chain into
a state only the operator can restore. Once
`establish-durable-identities.py` has run, recovery becomes unseal plus
`refresh-provisioner-token.py`, and a reboot is safe to schedule.

### DNS, re-checked at the authority

`npv-admin.pario.ng` still has no A record. Queried directly against both
authoritative nameservers for `pario.ng` — `nsc.go54.com` (209.97.188.201) and
`nsd.go54.com` (95.85.47.7) — and both returned NXDOMAIN for the A record. The
same query for `npv.pario.ng` returned `77.216.203.42` from both, so the
nameservers, the zone and the query path are all working. The record is absent
at the authority, which rules out caching or propagation delay.

## Completion run, 2026-12-08 (operator items cleared)

This section supersedes, in the two sections above it, the statements that the
provisioner AppRole is absent, that the provisioning token cannot be minted
without the root token, that a reboot is unsafe for that reason, and that
`npv-admin.pario.ng` has no A record. All four are now false. Everything else
recorded earlier still stands.

The operator added the admin DNS record and ran
`establish-durable-identities.py`. Each was verified against the live host
before being relied on, and the work they unblocked was completed in the same
run. No operator action is outstanding.

### Provisioning chain, now closed without the root token

`refresh-provisioner-token.py` minted a provisioning token from the durable
AppRole with no root token and no operator present. Resulting state:

```
OpenBao                                      initialized, unsealed
Provisioner AppRole (persistent disk)        present
Provisioning token                           valid
Service AppRole identities (tmpfs)           9 present
Materialized config trees (tmpfs)            13 present
Infrastructure credentials (tmpfs)           4 present

NEXT: nothing - the provisioning chain is usable.
```

The minted token is periodic: policies `default, npv-provisioner`, period
86400s, renewable indefinitely, value never printed.

### Identity and least-privilege verification: 17 of 17

`verify-identities.py` now completes. Previously it aborted part-way. All six
service MySQL identities authenticate as their own `_rt` runtime user against
their own schema and are refused DDL and other schemas; the migration identity
may evolve its own schema only; the Elasticsearch search identity reads cluster
health and its own index but is refused an unrelated index and user
administration; a synthetic secret round-trips through OpenBao; a service
AppRole reads only its own secret and is refused another service's secret, the
infrastructure credentials, and anything at all after revocation.

Two defects were found and fixed in the process.

**A policy gap misreported as a credential failure.** The verifier aborted on an
uncaught 403 from `DELETE secret/data/npv/staging/validation/probe`. The token
was fine — `auth/token/lookup-self` returned 86320s remaining — and
`sys/capabilities-self` showed `create, read, update` on the data path and
`list, read` on metadata, with no delete anywhere. The verifier was asking for a
privilege provisioning does not need and should not have. Fixed in the verifier,
not the policy: the probe is cleared by writing a new version, and the deletion
and history-destruction refusals are now asserted as checks, so that least
privilege cannot drift unnoticed. The superseded probe version left in KV
history holds a synthetic value only.

**A 403 was always blamed on the token.** Both `verify-identities.py` and
`verify-restore.py` reported any 403 as "the provisioning token was rejected
(expired or revoked)". That is the wrong default suspect and it misdirected the
previous run's diagnosis: a valid token was reported as expired, which sends an
operator looking for the root token. Both now call `auth/token/lookup-self`
before attributing the failure, and report a policy gap as a policy gap.

### Backup now captures a consistent snapshot, and will keep doing so

`verify-restore.py` passes all 14 checks on a fresh archive, including decryption
with the stored identity, manifest digests for every member, a 3,770,840-byte
MySQL dump containing all six service schemas, an Elasticsearch snapshot
reporting SUCCESS, the uploaded document tree, infrastructure configuration, and
the absence of any runtime secret material in the archive.

The OpenBao capture improved materially. With a usable token, `backup.sh` takes a
real Raft API snapshot — the new archive carries `openbao.snap`
(`raft-api-snapshot`, gzip, 73,728 bytes uncompressed) instead of
`openbao-raft.tar`, a copy of the raft directory taken while the service is
running. Both are accepted by the verifier, which names which one it found.

That difference had been silently degrading nightly. **Finding: the provisioning
token is periodic with a 24-hour period and nothing was renewing it**, so it
lapsed about a day after being minted, and a lapsed token is not loud — the
backup falls back to the directory copy and the verifiers abort. The 02:30 UTC
run on 2026-12-08 degraded exactly that way. Closed by
`deployment/scripts/provision/schedules.sh`, which installs:

- `npv-provisioner-token.timer` — re-mints from the durable AppRole at 01:00 and
  13:00 UTC and ten minutes after boot, `Persistent=true`. Two runs a day
  against a 24-hour period means one missed run cannot lapse the token.
- `npv-backup.service` — gains
  `ExecStartPre=-/usr/bin/python3 .../refresh-provisioner-token.py`. The leading
  `-` is deliberate: a sealed OpenBao must still produce a backup through the
  documented fallback rather than no backup at all.

Verified live: the unit runs clean through systemd (`Result=success`,
`ExecMainStatus=0`), the chain reports usable afterwards, both timers are
enabled and scheduled, and a second run of the script is a no-op. The script
also brings the two pre-existing backup units into source control, which they
were not before; they had existed only on the host.

Also confirmed: `openbao-snapshot.py` requires a destination argument and exits
non-zero without one. An earlier reading of "Snapshot unavailable: IndexError"
as a product defect was wrong — the invocation was missing its argument. With a
destination it writes a valid gzip snapshot. No change made.

### Admin domain, now live

Certificate issued and deployed for `npv-admin.pario.ng`, valid
2026-12-08 to 2027-03-08, issuer Let's Encrypt `YE2`. `certbot renew --dry-run`
for that certificate succeeded; `certbot.timer` is active. `nginx -t` passes.

Externally measured, from outside the VPS, for all three domains:

| Domain | HTTPS | TLS verify | HTTP | Redirect target |
| --- | --- | --- | --- | --- |
| `npv.pario.ng` | 503 maintenance | 0 (valid) | 301 | `https://npv.pario.ng/` |
| `npv-admin.pario.ng` | 503 maintenance | 0 (valid) | 301 | `https://npv-admin.pario.ng/` |
| `npv-api.pario.ng` | 503 maintenance | 0 (valid) | 301 | `https://npv-api.pario.ng/` |

The 503 is the intended maintenance response until the application services are
deployed. The admin 503 itself carries `Strict-Transport-Security:
max-age=15552000`, `X-Content-Type-Options: nosniff`, `X-Frame-Options:
SAMEORIGIN` and `Referrer-Policy: strict-origin-when-cross-origin`.

### Network exposure, re-verified externally

Probed from outside the VPS after the admin vhost went live. Reachable: 22, 80,
443 only. Filtered or refused: 2375, 2376, 3306, 8200, 8490, 8590, 8591, 8592,
8593, 8594, 8595, 8596, 8900, 9200, 9300. On the host, OpenBao listens on
`127.0.0.1:8200` only; MySQL and Elasticsearch have no host listener at all and
are reachable only on the private Docker network.

### Resource consumption, measured 2026-12-08 at idle

| Component | Memory | Limit | CPU |
| --- | --- | --- | --- |
| MySQL | 240.9 MiB | 1.5 GiB | 1.87% |
| Elasticsearch | 1.048 GiB | 2 GiB | 3.13% |
| OpenBao | 82.04 MiB | 512 MiB | 6.14% |

Host: 2.5 GiB used of 11 GiB, 9.2 GiB available, 2.9 GiB in cache. Swap 4 GiB
encrypted, 0 B used. Disk 13 GiB used of 193 GiB, 181 GiB free. Load average
1.98 / 1.09 / 0.60 — the backup run and restore verification were active during
measurement. Elasticsearch cluster `green`, 1 node, 4 of 4 shards active, 0
unassigned. All three containers healthy.

Infrastructure therefore idles at about 1.37 GiB against a 3.35 GiB planning
budget, leaving the 4.5 GiB reserved for the nine Spring Boot services intact
with headroom to spare.

### Still outstanding after this run

- **Offsite backups and external custody of the age backup identity.** Deferred
  by the Board on 2026-12-08. This is the one real gap: the archives and the key
  that opens them are both on the VPS. See
  [outstanding-operator-actions.md](outstanding-operator-actions.md).
- **A host reboot has not been performed.** It now needs only two unseal keys
  from the operator; the runtime secret material re-mints itself on a timer.
- **An OpenBao container restart has not been tested**, for the same reason: it
  seals, and recovery needs operator-held keys. MySQL and Elasticsearch
  persistence across container restarts was verified by round trip earlier.
- Application services are not deployed. That is the next task, not this one.
