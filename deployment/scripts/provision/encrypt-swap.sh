#!/bin/sh
# Converts only the swap file created by base-host.sh; never existing partitions.
set -eu
test -f /swapfile
if ! test -e /dev/mapper/npv-swap; then
  swapoff /swapfile
  cryptsetup open --type plain --cipher aes-xts-plain64 --key-size 256 --key-file /dev/urandom /swapfile npv-swap
  mkswap /dev/mapper/npv-swap
  swapon /dev/mapper/npv-swap
fi
sed -i '\|^/swapfile none swap sw 0 0$|d' /etc/fstab
grep -q '^npv-swap ' /etc/crypttab || printf 'npv-swap /swapfile /dev/urandom swap,cipher=aes-xts-plain64,size=256\n' >> /etc/crypttab
grep -q '^/dev/mapper/npv-swap ' /etc/fstab || printf '/dev/mapper/npv-swap none swap sw 0 0\n' >> /etc/fstab
systemctl daemon-reload
cryptsetup status npv-swap
swapon --show
