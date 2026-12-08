# Outstanding operator actions

As of 2026-12-08 the staging infrastructure is provisioned, secured, validated
and running, and **nothing is blocked on the operator**.

The two items that were blocking are done. The operator added the admin DNS
record and ran `establish-durable-identities.py`; both were verified against the
live host the same day, and the work they unblocked was completed in the same
run (see [infrastructure-validation.md](infrastructure-validation.md)).

One item remains open by the Board's own decision, and it is the only thing
standing between this environment and real disaster recovery. It is recorded
here rather than closed.

## Open: offsite backup destination (deferred by the Board)

Asked on 2026-12-08, answered "later". Nothing else depends on it, and the
backup mechanism itself is complete and verified — but until it is done, the
archives and the only key that opens them sit on the same machine they protect.

Two parts, and they are a single failure case:

1. **No offsite copy.** Retention is 14 days, on the VPS only. Losing the VPS
   loses every archive.
2. **The backup key is also on the VPS.** Archives are encrypted to an age
   recipient whose private half is stored in OpenBao on that same host.
   `establish-durable-identities.py` printed the identity once so it could be
   taken into external custody; whether that was stored is not something the
   agent can verify, and `verify-restore.py` still reads it from OpenBao, so
   assume it is still only here.

To close it: name an authenticated destination (an S3-compatible bucket, or
another host) and add its credentials in Paperclip Secrets. The upload step then
goes into `backup.sh` behind a dedicated least-privilege identity, and gets
verified like the rest. Keeping the age identity somewhere separate from the
OpenBao unseal keys is the other half; neither part helps much alone.

Until both are done, treat the backups as protection against mistakes inside the
VPS, not against loss of the VPS.

---

## Closed on 2026-12-08

### Admin DNS and certificate — done

`npv-admin.pario.ng` A record now resolves to the VPS from both authoritative
nameservers for `pario.ng` and from 1.1.1.1 and 8.8.8.8. The agent issued the
certificate itself; no further involvement was needed.

All three domains now serve HTTPS with a valid chain, the maintenance response,
HSTS and the security headers, and redirect HTTP to HTTPS. The admin certificate
is valid to 2027-03-08 and its renewal was dry-run successfully.

### Durable identities — done

The provisioner AppRole is on persistent disk. The practical effect is that the
root token is out of the provisioning loop permanently: the agent now mints its
own provisioning tokens, and did so in this run without operator involvement.
The whole chain reports usable, and all 17 identity and least-privilege checks
pass.

Two things found and fixed afterwards, both of which that step exposed:

- A **policy gap, not a credential problem.** `verify-identities.py` aborted on
  an uncaught 403 while trying to `DELETE` its own synthetic test secret. The
  provisioner policy deliberately grants no delete capability, so the verifier
  was asking for a privilege that provisioning itself never needs. The verifier
  now clears the probe by writing a new version, and asserts the deletion and
  history-destruction refusals instead of tripping over them.
- Both verifiers reported any 403 as "the provisioning token expired or was
  revoked". That is the wrong default suspect and it cost real time: a valid
  token was reported as expired, which points an operator at the root token when
  nothing is wrong with the token. They now check the token before blaming it,
  and say "policy gap" when that is what it is.

## Not blocking, for awareness

- **A host reboot still has not been performed, and still needs you — briefly.**
  OpenBao has no auto-unseal, by design and by the task's requirements, so a
  reboot leaves it sealed until someone supplies two unseal keys. That is the
  only step that needs *you*:

  ```sh
  cd /opt/npv/infrastructure
  sudo docker compose exec openbao bao operator unseal   # twice, two different keys
  ```

  The provisioning token then re-mints itself from the durable AppRole, ten
  minutes after boot and twice daily (`npv-provisioner-token.timer`), with no
  root token. The rest of `/run/npv-secrets` is tmpfs and is rebuilt *from* that
  token rather than by it, so two agent-runnable commands follow — bringing the
  stack up and re-minting the service identities. The full ordered sequence is
  in [server-operations.md](server-operations.md); none of it needs you, and
  `sudo sh /opt/npv/scripts/health/provisioning-chain.sh` reports exactly where
  it has got to.
- Encrypted swap, the sysctl settings and container restart policies are
  configured for a reboot and verified from configuration, not by rebooting.
  MySQL and Elasticsearch persistence across container restarts *was* verified
  by round trip. An OpenBao container restart was deliberately not tested,
  because it seals and would need your keys to recover.
- IPv6 exposure was confirmed from the firewall ruleset rather than an external
  IPv6 probe, because the agent's vantage point has no IPv6 egress. Only 22, 80
  and 443 are globally reachable on either address family; re-verified
  externally on 2026-12-08.
- `secret/npv/staging/shared` is deliberately empty. Nothing requires it yet and
  no placeholder values were invented.
