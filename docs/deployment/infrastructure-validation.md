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
