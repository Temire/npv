# Backup foundation (not yet validated)

The backup script fails closed until an operator age public recipient is supplied
at /opt/npv/configuration/backup-age-recipient. Its private decryption identity
must remain outside the VPS. Install age from Ubuntu's signed repository before
the first test. The script captures a consistent MySQL logical dump, OpenBao Raft
snapshot, Elasticsearch filesystem snapshot, uploads, generated files and config.
Archives are encrypted with age and retained locally for 14 days. Temporary SQL
is root-only on disk during the backup and removed on exit. No unseal keys or root
tokens belong in these archives. Runtime tmpfs secrets are excluded.

Pending: a separate least-privilege backup identity, timer, age recipient,
authenticated offsite destination, snapshot retention and actual restore test.
The current provisioner token is short-lived and unsuitable for unattended backup.
Local snapshots alone do not provide disaster recovery. Do not enable unattended
backups until the identity and offsite destination have been verified.

Restore into a separate empty staging location first. Decrypt using the external
age identity, inspect the archive before extraction, recreate pinned containers
and restore configuration and upload paths with original restricted permissions.
Import the MySQL dump only into an explicitly approved empty database. Register
the restored Elasticsearch snapshot directory read-only and restore named indices
without global state. Restore the OpenBao Raft snapshot through the authenticated
operator API, then unseal with the original external shares. Never replace live
data merely to test a restore. Validate authorization, data counts and application
file access before any cutover. A concrete verified restore command sequence is
still required after initialization; this document is not a successful test claim.
