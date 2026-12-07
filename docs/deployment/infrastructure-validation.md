# Provisioning checkpoint — 2026-12-06

This is a partial deployment, not task completion.

## Verified

- Operator-supplied Ed25519 fingerprint matched before password authentication;
  fresh SSH connections still succeed after firewall activation. UID 0 access.
- Ubuntu 24.04.5, 6 CPUs, 200 GiB disk, approximately 12 GB RAM.
- Docker Engine 29.10.1, Compose plugin 5.8.1, Nginx 1.24.0 (Ubuntu
  1.24.0-2ubuntu7.21), Certbot 2.9.0, Fail2ban 1.0.2, OpenSSL 3.0.13.
  Compose is the current plugin, rather than the obsolete standalone v1 binary.
- Docker/Nginx/Fail2ban active. UFW allows actual SSH port, HTTP, HTTPS on IPv4
  and IPv6. DOCKER-USER ingress guard installed with startup persistence.
- 4 GiB dm-crypt swap active, random per-boot key configured. Swappiness 10;
  vm.max_map_count 1048576. Swap was unused at measurement.
- OpenBao 2.7.3 started with TLS, Raft storage, private loopback publication,
  declarative audit configuration, and no container swap allowance. Health API
  returns initialized=false, sealed=true. Container unhealthy is expected until
  initialization; it is not an operational secrets-service success claim.
- MySQL 8.4.13 and Elasticsearch 8.19.26 images downloaded; registry digests
  pinned in Compose alongside the OpenBao digest. First pull hit a connection
  reset; retry succeeded. Both data services are intentionally not started yet.
- Deployment shell/Python syntax and both Compose configurations validated on
  the host. This does not verify bootstrap logic or database authentication.
- Three native Nginx sites configured. Customer/API DNS matches the VPS; admin
  does not resolve. Let's Encrypt certificates issued for customer/API, expiring
  2027-03-06. Nginx configuration validates and Certbot timer is enabled.
- Both certificate renewal dry-runs succeeded. HTTP returns 301 to the matching
  HTTPS domain. The OpenBao cgroup reports memory.swap.max=0. Fail2ban's SSH jail
  is active and has blocked observed brute-force attempts.
- External HTTPS requests returned maintenance 503 with certificate verification
  result 0 for customer/API. Tested public TCP ports: SSH/80/443 open; 2375,
  2376, 3306, 8200, 8490, 8590-8596, 8900, 9200 and 9300 timed out/filtered.
  This is a targeted IPv4 exposure check, not a full port or IPv6 scan.
- Resource sample: OpenBao 45.38 MiB of 512 MiB limit, instantaneous CPU 1.60%;
  host used 738 MiB RAM, about 10 GiB available, root filesystem 183 GiB free.
  These are idle infrastructure measurements; databases/apps are not running.

## Outstanding

- Operator initialization via SSH tunnel, external recovery custody, unseal and
  bootstrap-openbao.py. Pending Paperclip interaction records this prerequisite.
- KV v2/AppRole policy application, restricted-token tests, synthetic secret
  creation/retrieval and cross-service denial checks.
- Start/authenticate MySQL and Elasticsearch after secret persistence; create
  six schemas and least-privilege runtime/migration identities. Configure search
  application credentials and index mappings. Test service restart persistence.
- Finish service AppRole identity delivery and tested config-tree integration;
  the scripts and application contract are prepared but not exercised end to end.
- Admin DNS/TLS, full IPv6 exposure check,
  encrypted swap persistence across host reboot, and final resource measurements.
- Dedicated administrative key access, operator administration identity and
  initial root-token revocation after verification. Password login is preserved.
- Backup recipient/offsite destination, age installation, backup identity/timer,
  retention, actual encrypted backup and non-destructive restore validation.

No application deployment, external credential rotation, DNS mutation, unrelated
workload disruption, root-token logging, or unseal-key handling by the agent.

# Status update — 2026-12-07

No VPS-side changes were made on this date; the server was unreachable. Two verified
findings:

- `npv-admin.pario.ng` still has **no A record**. Queried through both 1.1.1.1 and
  8.8.8.8; both return NXDOMAIN. `npv.pario.ng` and `npv-api.pario.ng` both resolve
  to 77.216.203.42. The outstanding DNS dependency is therefore one record:
  `npv-admin  A  77.216.203.42` (pario.ng is served by nsa.whogohost.com). The Nginx
  vhost for it is already configured; only its Let's Encrypt certificate remains, and
  that cannot be issued until the record resolves.
- The agent's VPS credential bindings (`VPS_IP`, `VPS_USER`, `VPS_PASSWORD`,
  `VPS_SSH_PORT`) are no longer available to the run. They were held in the previous
  adapter configuration and did not survive the agent's adapter change;
  `GET /api/agents/me/secrets` now returns an empty set. No SSH session can be
  established until they are re-bound, so every remaining VPS-side item is blocked on
  that, independently of the OpenBao custody step.

Operator-facing initialization instructions were simplified to three terminal
commands in `openbao-quickstart.md` after the previous tunnel-and-browser procedure
proved unclear in practice. The procedure itself is unchanged: the operator still
holds all recovery material and the agent still never receives it.
