# Staging operations

Remote administration uses the operator-verified SSH host fingerprint, which is
compared before any authentication and then pinned. The agent-side helper fetches
only the four granted VPS bindings into process memory and supplies the password
through `SSH_ASKPASS` rather than a command-line argument; it is a local tool,
never a committed credential file.

A dedicated Ed25519 deploy key is installed for the agent and key-only
authentication is verified. Password authentication is deliberately left enabled
so that operator access through MobaXterm and Contabo VNC continues to work; do
not disable it without an approved, separately verified alternative. Root login
remains permitted. `authorized_keys` is only ever appended to, and malformed
entries are filtered rather than the file being truncated.

Note for agent runs: the agent's `HOME` is an ephemeral per-run temporary
directory, so a pinned `known_hosts` or private key placed there is destroyed
when the run ends. Both are therefore kept in the agent's durable workspace
directory, outside the repository. Losing this caused two earlier runs to
restart host verification from scratch.

Deployment source lives under /opt/npv/infrastructure and /opt/npv/scripts.
Data, backups, logs and releases have independent directories. Runtime secrets
are root-only under /run/npv-secrets. Never run compose down -v or delete data
directories during deployment. Docker access is administrative access.

`sh /opt/npv/scripts/infrastructure.sh status` shows both projects. `start` requires
an unsealed OpenBao and valid provisioning identity; `stop` preserves data but
reseals OpenBao on the next start. Use `health` for authenticated checks after
bootstrap. Do not call a sealed OpenBao instance healthy.

`scripts/health/provisioning-chain.sh` is the first thing to run when anything
secret-related misbehaves, and after any reboot. It is read-only, needs no
token, and reports OpenBao reachability and seal state, whether the durable
provisioner AppRole exists, whether the provisioning token is still valid, and
how much runtime material is currently materialized — then prints the single
next command. Exit status 0 means the chain is usable, 1 means an action is
required, 2 means OpenBao is sealed or unreachable. Every other provisioning,
secret and verification script depends on `/run/npv-secrets/provisioner.token`,
which is tmpfs and expires, so when several of them fail at once this is the
one command that says why.

`scripts/health/validate-injected-credentials.sh` proves the whole secret chain:
it reads each materialized config tree and confirms the credentials authenticate
to the owning MySQL schema as the runtime user, that DDL is refused, and that the
search service's Elasticsearch credentials work while privileged endpoints are
refused. It prints no secret values.

Backups run unattended: `npv-backup.timer` is enabled, daily 02:30 UTC, 14-day
local retention. Restarting the OpenBao **container** reseals it and requires
operator unsealing, so avoid it; the backup script only pauses and unpauses
OpenBao, which was verified not to reseal it. MySQL and Elasticsearch containers
can be restarted freely and were verified to persist data.

MySQL's `server.cnf` must stay world-readable (mode 0644). It contains only
tuning values, and mysqld runs as uid 999 inside the container: if the file is
root-only, mysqld cannot read it and silently falls back to defaults, logging
only `OS errno 13`. This had previously left the server on a 128 MiB buffer pool
and `SYSTEM` timezone.

Nginx `add_header` directives do not merge across scopes: any block declaring its
own `add_header` discards every header inherited from its parent. All security
headers therefore live in `nginx/npv-security-headers.conf`, which must be
included in **each** block that declares an `add_header` — not only at server
level. Verify externally with `curl -I` after any vhost change.

Firewall allows the active SSH port, 80 and 443 for IPv4/IPv6. An iptables
DOCKER-USER chain drops new forwarded ingress from the public interface while
allowing established traffic; Docker's systemd drop-in reapplies it at startup.
Infrastructure bridges use IPv4 and no database/search port publication.
OpenBao uses an internal secrets bridge plus a separate administration bridge
because the installed Docker version does not publish ports on an internal-only
network. Its only host binding is 127.0.0.1:8200. Applications must likewise publish
only the gateway loopback port; never publish database or search ports.

4 GiB swap uses dm-crypt with a random key regenerated each boot. crypttab/fstab
entries are configured, but a host reboot test is still pending. OpenBao's
memory.swap.max is independently set to zero. Swappiness=10 and
vm.max_map_count=1048576. Docker uses bounded local logs. Security updates are
automatic without automatic reboot; schedule and validate kernel reboots with
operator unseal participation. System timezone remains Europe/Berlin with NTP.

Reboot recovery as of 2026-12-08, in order. Only the first step needs the
operator; none of it needs the root token.

1. OpenBao comes back sealed by design. Unseal it:
   `cd /opt/npv/infrastructure && sudo docker compose exec openbao bao operator
   unseal`, twice, two different keys.
2. The provisioning token re-mints itself from the durable AppRole —
   `npv-provisioner-token.timer` runs ten minutes after boot and twice daily. To
   not wait: `sudo python3
   /opt/npv/scripts/provision/refresh-provisioner-token.py`.
3. `/run/npv-secrets` is tmpfs, so everything else in it was erased by the
   reboot and is rebuilt from that token, not by it:
   `sudo sh /opt/npv/scripts/infrastructure.sh start` re-materializes the four
   infrastructure credentials and brings the data plane up, and
   `sudo python3 /opt/npv/scripts/provision/service-identities.py` re-mints the
   nine service identities. Per-service config trees are materialized by
   `service-configtree.py` at service start, which is where they belong.

Confirm with `sudo sh /opt/npv/scripts/health/provisioning-chain.sh`, which
reports each link and the single next command, and flags service identities that
have aged past their 24-hour secret-ID life. Both timers are installed
idempotently by `/opt/npv/scripts/provision/schedules.sh`.

All three Nginx sites — customer, admin and API — have Let's Encrypt
certificates and deliver the full security-header set. The admin A record was
added on 2026-12-08 and its certificate issued the same day (valid to
2027-03-08, renewal dry-run passed). Do not change the root domain, nameservers,
email or unrelated records.
All sites currently return maintenance responses until the application services
are deployed. The Certbot account currently has no email; the operator can add a
renewal contact later. The timer is enabled.

Upgrade deliberately: review compatible patch versions, pull exact versions,
record registry digests, test backup/restore, update Compose, then recreate one
component at a time and test health/persistence. Never upgrade OpenBao while
operator recovery shares are unavailable. Application builds run off the VPS.
