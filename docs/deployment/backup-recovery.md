# Backup and recovery

Validated 2026-12-07. The mechanism runs unattended; two custody dependencies
remain outstanding and are listed at the end.

## What is captured

`deployment/scripts/backup/backup.sh` captures a consistent MySQL logical dump,
an OpenBao Raft snapshot, an Elasticsearch filesystem snapshot, uploaded
documents, generated files and infrastructure configuration. OpenBao is paused
only for the duration of its Raft tar and unpaused immediately afterwards;
pause/unpause was verified not to re-seal the service.

Temporary SQL is root-only on disk during the run and removed on exit. Runtime
tmpfs secrets under `/run/npv-secrets` are deliberately excluded. No unseal keys
or root tokens are present in these archives.

## Encryption

Archives are encrypted with `age` to the recipient in
`/opt/npv/configuration/backup-age-recipient` (public key, mode 0444). The VPS
holds only the recipient, so it can create backups but cannot read them back.

Verified on 2026-12-07: a real archive could not be decrypted with an unrelated
age identity, confirming confidentiality. A full encrypt/decrypt/extract round
trip was verified with a throwaway keypair, which exercises the restore command
sequence without touching the production identity.

## Schedule and retention

`npv-backup.timer` is enabled and active: daily at 02:30 UTC,
`RandomizedDelaySec=15m`, `Persistent=true` so a missed window still runs.
`npv-backup.service` is a `oneshot` unit running at `Nice=10` with best-effort
I/O so a backup cannot starve the application workload.

Local retention is 14 days (`-mtime +14`). A manual run through
`systemctl start npv-backup.service` completed with `Result=success` and
`ExecMainStatus=0`.

Both units are installed by `deployment/scripts/provision/schedules.sh`, which
is idempotent and is the source of truth for them.

### The OpenBao capture depends on a usable provisioning token

`backup.sh` prefers a consistent Raft API snapshot (`openbao.snap`) and falls
back to copying the raft directory while the service runs
(`openbao-raft.tar`). The snapshot needs a provisioning token; the fallback does
not. Both are restorable and `verify-restore.py` names which one it found, but
the snapshot is the one to want.

This degraded silently until 2026-12-08. The provisioning token is periodic with
a 24-hour period and nothing renewed it, so it lapsed about a day after being
minted and every subsequent backup quietly used the fallback — including the
02:30 UTC run on 2026-12-08. Two changes close it:

- `npv-provisioner-token.timer` re-mints the token from the durable provisioner
  AppRole at 01:00 and 13:00 UTC and ten minutes after boot, `Persistent=true`.
  Two runs a day against a 24-hour period mean one missed run cannot lapse it.
  No root token is involved.
- `npv-backup.service` runs
  `ExecStartPre=-/usr/bin/python3 /opt/npv/scripts/provision/refresh-provisioner-token.py`
  first. The leading `-` is deliberate: if OpenBao is sealed, the backup must
  still run through the fallback rather than not run at all.

So after a reboot, an unsealed OpenBao yields snapshots again automatically; a
still-sealed one yields fallback archives rather than silence. Check with
`sudo sh /opt/npv/scripts/health/provisioning-chain.sh`.

## Restore procedure

Restore into a separate empty location first; never overwrite live data to test
a restore.

1. Decrypt with the external identity: `age -d -i <identity> npv-<stamp>.tar.age > restore.tar`
2. Inspect before extracting: `tar -tf restore.tar | less`
3. Extract into an empty staging directory: `tar -C /srv/restore-probe -xf restore.tar`
4. Recreate pinned containers from the committed Compose files.
5. Restore configuration and upload paths preserving restricted permissions.
6. Import the MySQL dump only into an explicitly approved empty database.
7. Register the restored Elasticsearch snapshot directory read-only and restore
   named indices without global state.
8. Restore the OpenBao Raft snapshot through the authenticated operator API,
   then unseal with the original external key shares.

Validate authorization, row counts and application file access before any
cutover. `deployment/scripts/backup/verify-restore.py` performs the
non-destructive archive inspection steps.

## Outstanding custody dependencies

These are operator actions; the mechanism itself is complete and running.

1. **Export the age identity off the VPS.** It was generated on the host and is
   stored in OpenBao at `secret/npv/staging/infrastructure/backup`. Backups and
   the only decryption key therefore currently share one machine, so this is not
   yet disaster recovery. Export it into external custody, separate from the
   OpenBao recovery material, then it may be removed from OpenBao if preferred.
2. **Supply an authenticated offsite destination.** Retention is local only.
   Losing the VPS currently loses every backup. Once a destination exists, add
   the upload step to `backup.sh` with a dedicated least-privilege identity.

OpenBao recovery material must remain stored separately from these backups, as
an archive contains the Raft snapshot those keys unseal.
