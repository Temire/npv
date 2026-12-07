# Outstanding operator actions

As of 2026-12-07 the staging infrastructure is provisioned, secured, validated
and running. Four items remain that genuinely cannot be done from the agent's
access, because each is a custody or domain-ownership decision. Everything else
is complete.

Two of them are one command each.

## 1. Add the admin DNS record (1 minute, at whogohost)

```
npv-admin    A    77.216.203.42
```

Same target as the existing `npv.pario.ng` record. This was reported as added
previously, but on 2026-12-07 the authoritative nameservers for pario.ng
(`nsc.go54.com` and `nsd.go54.com`) still returned NXDOMAIN for both A and
CNAME. That is the authority itself, so it is not a propagation delay — the
record is absent. Please re-check it saved.

Once it resolves, the certificate is one command:

```sh
sudo certbot --nginx -d npv-admin.pario.ng
```

Its Nginx vhost is already configured and already serves the security headers.
Do not run certbot before the record resolves.

## 2. Run the durable-identities script once (about 3 minutes, on the VPS)

This is the step that takes you out of the loop permanently. Turn terminal
session logging OFF first.

```sh
sudo python3 /opt/npv/scripts/provision/establish-durable-identities.py
```

It asks for the initial root token at a hidden prompt, then:

- creates a **provisioner AppRole** with a periodic token, scoped only to NPV
  staging secret paths, stored root-only on the VPS. After this, provisioning
  never needs the root token again. The original bootstrap token was
  short-lived and expired after a few hours, which is what forced the root
  token back into the loop.
- creates a named **operator admin identity** (`npv-operator`, userpass) and
  verifies its login. It prints the password once — store it.
- prints the **age backup identity** once — store it (see item 3).
- offers to revoke the initial root token. This is reversible: with a threshold
  of your unseal keys you can mint a new one via `bao operator generate-root`.

Then clear the scrollback. Do not send me any of these values; I do not need
them and must not receive them.

## 3. Put the age backup identity into external custody

Item 2 prints it. Store it somewhere **separate from your OpenBao unseal keys**.

This matters: backups are encrypted to a recipient whose private half currently
exists only inside OpenBao on the same VPS as the backups themselves. If the VPS
is lost, both the archives and the only key to them are lost together, so right
now this is not disaster recovery. Once the identity is in external custody you
may remove it from OpenBao if you prefer.

The archives themselves are confirmed working: the timer is enabled, a real run
succeeded, the restore sequence was verified by round trip, and real archives
resist decryption by an unrelated key.

## 4. Decide an offsite backup destination

Local retention is 14 days on the VPS only. Supply an authenticated destination
(object storage bucket, or another host) and the upload step will be added to
`backup.sh` with a dedicated least-privilege identity. Until then, losing the
VPS loses every backup regardless of item 3.

---

## Not blocking, for awareness

- A host reboot has not been performed. Encrypted swap, the sysctl settings and
  container restart policies are configured for it and were verified from
  configuration, but a reboot re-seals OpenBao and would need you to unseal, so
  it was deliberately not triggered. Schedule one when convenient and unseal
  afterwards with `docker compose exec openbao bao operator unseal` (twice, two
  different keys).
- IPv6 exposure was confirmed from the firewall ruleset rather than an external
  IPv6 probe, because the agent's vantage point has no IPv6 egress. Only 22, 80
  and 443 are globally reachable on either address family.
- `secret/npv/staging/shared` is deliberately empty. Nothing requires it yet and
  no placeholder values were invented.
