# Staging baseline — 2026-12-06

Trusted operator fingerprint matched the SSH Ed25519 host key before password
authentication. Login succeeded with UID 0. No sudo was required. Password and
existing operator access remain enabled.

Observed before changes: Ubuntu 24.04.5 LTS, x86_64, six CPUs, approximately
12 GB RAM (482 MiB used), no swap, 200 GiB disk, ext4 root filesystem with
191 GiB available. Timezone Europe/Berlin; NTP active and synchronized.
Public IPv4 and IPv6 on eth0. SSH listens on the bound port; a current operator
session has loopback X11 forwarding. No application workloads or Docker found.
UFW inactive; no existing nftables/iptables rules returned. SSH password and
public-key authentication enabled. Unattended upgrades already installed.
Cached package metadata reported no available upgrades; refresh is part of provisioning.

Base provisioning follows the official Docker Ubuntu repository instructions:
https://docs.docker.com/engine/install/ubuntu/ . Actual resulting package versions
and checks belong in infrastructure-validation.md, not this pre-change baseline.
