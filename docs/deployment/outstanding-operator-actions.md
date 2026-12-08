# Outstanding operator actions

As of 2026-12-08 the staging infrastructure is provisioned, secured, validated
and running. Four items remain that genuinely cannot be done from the agent's
access, because each is a custody or domain-ownership decision. Everything else
is complete.

Two of them are one command each.

Why these four and no others: the agent holds SSH root on the VPS and has used
it to do all the provisioning. It deliberately does **not** hold the OpenBao
unseal keys or root token — the task requires that recovery material stay in
operator custody and never reach the agent — and it has no credentials at the
domain registrar. Items 1 and 4 need access the agent does not have; items 2
and 3 need exactly the custody the agent is required not to have. None of them
is a gap in the provisioning work.

## 1. Add the admin DNS record (1 minute, at whogohost)

```
npv-admin    A    77.216.203.42
```

Same target as the existing `npv.pario.ng` record. This was reported as added
previously, but the record is still absent. Re-checked on 2026-12-08 directly
against both authoritative nameservers for `pario.ng`:

| Query | `nsc.go54.com` | `nsd.go54.com` |
| --- | --- | --- |
| `npv-admin.pario.ng` A | NXDOMAIN | NXDOMAIN |
| `npv.pario.ng` A (control) | 77.216.203.42 | 77.216.203.42 |

The control row shows the nameservers, the zone and the query path all work, so
this is not caching or a propagation delay — the record did not save. Worth
checking the panel did not silently append the domain twice
(`npv-admin.pario.ng.pario.ng`), which is the usual cause: the host field should
contain only `npv-admin`.

Once it resolves, the certificate is one command:

```sh
sudo certbot --nginx -d npv-admin.pario.ng
```

Its Nginx vhost is already configured and already serves the security headers.
Do not run certbot before the record resolves.

## 2. Run the durable-identities script once (about 3 minutes, on the VPS)

This is the step that takes you out of the loop permanently. Turn terminal
session logging OFF first.

As of 2026-12-08 this is the one item that blocks other work, and it now costs
more than it did. The expired bootstrap token no longer only blocks writing new
secrets — it also disables `verify-restore.py` and `verify-identities.py`, which
read their inputs from OpenBao, and it means a host reboot would erase all
runtime secret material under `/run/npv-secrets` with no way to restore it
without your root token. To see the current state at any time:

```sh
sudo sh /opt/npv/scripts/health/provisioning-chain.sh
```

That prints which link is broken and the single command to fix it. After this
item is done, it will say the chain is usable, and a reboot becomes safe
(unseal, then `refresh-provisioner-token.py`).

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
  configuration. **Please do item 2 before rebooting.** Until then a reboot
  erases every runtime secret under `/run/npv-secrets` — tmpfs by design — and
  re-materializing it needs a provisioning token that currently cannot be minted
  without your root token, so the machine would come back with a validated
  secrets chain that only you can restore. After item 2, reboot recovery is two
  commands: unseal (`docker compose exec openbao bao operator unseal`, twice,
  two different keys) then
  `sudo python3 /opt/npv/scripts/provision/refresh-provisioner-token.py`.
- IPv6 exposure was confirmed from the firewall ruleset rather than an external
  IPv6 probe, because the agent's vantage point has no IPv6 egress. Only 22, 80
  and 443 are globally reachable on either address family.
- `secret/npv/staging/shared` is deliberately empty. Nothing requires it yet and
  no placeholder values were invented.
