#!/bin/sh
# Install the NPV staging scheduled units. Idempotent: safe to re-run.
#
# Two schedules:
#   npv-provisioner-token  keeps the provisioning chain usable without the root
#                          token, by re-minting from the durable AppRole.
#   npv-backup             the nightly encrypted backup.
#
# Why the token schedule exists. The provisioning token is periodic with a
# 24-hour period, and nothing renewed it, so it lapsed roughly a day after it was
# minted. A lapsed token does not fail loudly: backup.sh falls back from a
# consistent Raft API snapshot to a copy of the raft directory, and the identity
# and restore verifiers abort. The 2026-12-08 02:30 UTC backup degraded exactly
# that way. Re-minting on a schedule keeps the chain usable between operator
# visits; it needs no root token, only the AppRole already on disk.
set -eu
umask 022

# Invoked through the interpreter, so readable is enough; it need not be +x.
test -f /opt/npv/scripts/provision/refresh-provisioner-token.py \
  || { echo 'refresh-provisioner-token.py missing' >&2; exit 1; }
test -x /usr/bin/python3 || { echo '/usr/bin/python3 missing' >&2; exit 1; }
test -x /opt/npv/scripts/backup/backup.sh \
  || { echo 'backup.sh missing or not executable' >&2; exit 1; }

cat > /etc/systemd/system/npv-provisioner-token.service <<'UNIT'
[Unit]
Description=Re-mint the NPV provisioning token from the durable AppRole
Documentation=file:/opt/npv/scripts/provision/refresh-provisioner-token.py
# The token lives in tmpfs and is minted over the OpenBao listener, so both the
# container runtime and a mounted /run must be up first.
Requires=docker.service
After=docker.service

[Service]
Type=oneshot
ExecStart=/usr/bin/python3 /opt/npv/scripts/provision/refresh-provisioner-token.py
# Sealed OpenBao is an expected state after a reboot, not a fault to alert on:
# the script fails closed and the next run picks it up once an operator unseals.
SuccessExitStatus=0
UNIT

cat > /etc/systemd/system/npv-provisioner-token.timer <<'UNIT'
[Unit]
Description=Keep the NPV provisioning token usable

[Timer]
# Twice daily against a 24-hour period: a single missed run cannot lapse the
# token. Persistent catches up after downtime; the boot run covers a reboot,
# delayed so OpenBao has a chance to be unsealed first.
OnCalendar=*-*-* 01:00:00 UTC
OnCalendar=*-*-* 13:00:00 UTC
OnBootSec=10min
RandomizedDelaySec=5m
Persistent=true

[Install]
WantedBy=timers.target
UNIT

cat > /etc/systemd/system/npv-backup.service <<'UNIT'
[Unit]
Description=NPV staging encrypted backup
Documentation=file:/opt/npv/scripts/backup/backup.sh
Requires=docker.service
After=docker.service

[Service]
Type=oneshot
# Best effort: a usable token upgrades the OpenBao capture from a raft directory
# copy to a consistent snapshot. Leading '-' so a sealed OpenBao still produces a
# backup through the documented fallback rather than no backup at all.
ExecStartPre=-/usr/bin/python3 /opt/npv/scripts/provision/refresh-provisioner-token.py
ExecStart=/opt/npv/scripts/backup/backup.sh
# Backups must never crowd out the services they protect.
Nice=10
IOSchedulingClass=best-effort
IOSchedulingPriority=7
UNIT

cat > /etc/systemd/system/npv-backup.timer <<'UNIT'
[Unit]
Description=Daily NPV staging encrypted backup

[Timer]
# Fixed UTC so the schedule does not move with host timezone changes.
OnCalendar=*-*-* 02:30:00 UTC
RandomizedDelaySec=15m
Persistent=true

[Install]
WantedBy=timers.target
UNIT

chmod 0644 /etc/systemd/system/npv-provisioner-token.service \
           /etc/systemd/system/npv-provisioner-token.timer \
           /etc/systemd/system/npv-backup.service \
           /etc/systemd/system/npv-backup.timer

systemctl daemon-reload
systemctl enable --now npv-provisioner-token.timer
systemctl enable --now npv-backup.timer

echo 'Scheduled units installed:'
systemctl list-timers npv-provisioner-token.timer npv-backup.timer --no-pager
