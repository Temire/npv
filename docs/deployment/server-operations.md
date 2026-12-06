# Staging operations

Use the verified SSH host fingerprint recorded by the operator. Existing password
access is preserved. No SSH key installation, root-login restriction, or password
disablement has been performed. The run-local Windows ssh2 adapter verifies the
Ed25519 fingerprint before authenticating and fetches only the four granted VPS
bindings into process memory. It is a local tool, not a committed credential file.

Deployment source lives under /opt/npv/infrastructure and /opt/npv/scripts.
Data, backups, logs and releases have independent directories. Runtime secrets
are root-only under /run/npv-secrets. Never run compose down -v or delete data
directories during deployment. Docker access is administrative access.

`sh /opt/npv/scripts/infrastructure.sh status` shows both projects. `start` requires
an unsealed OpenBao and valid provisioning identity; `stop` preserves data but
reseals OpenBao on the next start. Use `health` for authenticated checks after
bootstrap. The backup script remains gated until age and an external recipient
are configured. Do not call a sealed OpenBao instance healthy.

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

Nginx customer/API sites have Let's Encrypt certificates. Admin DNS remains
pending; add its A record with the same target as the existing npv.pario.ng A
record. Do not change the root domain, nameservers, email or unrelated records.
All sites currently return maintenance responses. The Certbot account currently
has no email; the operator can add a renewal contact later. The timer is enabled.

Upgrade deliberately: review compatible patch versions, pull exact versions,
record registry digests, test backup/restore, update Compose, then recreate one
component at a time and test health/persistence. Never upgrade OpenBao while
operator recovery shares are unavailable. Application builds run off the VPS.
