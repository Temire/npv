#!/bin/sh
# Read-only baseline. Run after trusted SSH host identity verification.
# Does not print environment, application configuration or credential files.
set -eu
section() { printf '\n## %s\n' "$1"; }
section operating-system
cat /etc/os-release
uname -m
section resources
nproc
free -h
swapon --show
df -hT
lsblk -o NAME,TYPE,SIZE,FSTYPE,MOUNTPOINTS
section network
ip -brief address
ip route
ss -lntup
section identity
id
section time
timedatectl
section services
systemctl --no-pager --type=service --state=running
section packages
if command -v dpkg-query >/dev/null 2>&1; then
  dpkg-query -W -f='${Package}\t${Version}\n'
  apt list --upgradable 2>/dev/null
elif command -v rpm >/dev/null 2>&1; then
  rpm -qa
fi
section firewall-and-ssh
if [ "$(id -u)" = 0 ]; then
  if command -v nft >/dev/null 2>&1; then nft list ruleset; fi
  if command -v iptables-save >/dev/null 2>&1; then iptables-save; fi
  if command -v ufw >/dev/null 2>&1; then ufw status verbose; fi
  if command -v sshd >/dev/null 2>&1; then
    sshd -T | awk '$1 ~ /^(port|passwordauthentication|pubkeyauthentication|permitrootlogin|authenticationmethods|allowusers|allowgroups)$/ {print}'
  fi
else
  printf 'Elevated firewall/SSH audit pending privilege verification.\n'
fi
