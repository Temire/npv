#!/bin/sh
# Run as root on the audited, otherwise unused Ubuntu 24.04 staging host.
set -eu
test "$(id -u)" = 0
. /etc/os-release
test "$ID:$VERSION_ID" = ubuntu:24.04
ssh_port=$(printf '%s\n' "$SSH_CONNECTION" | awk '{print $4}')
case "$ssh_port" in ''|*[!0-9]*) echo 'Cannot determine active SSH port'; exit 1;; esac
export DEBIAN_FRONTEND=noninteractive
apt-get update -qq
apt-get install -y -qq ca-certificates curl gnupg nginx certbot python3-certbot-nginx git openssl openssh-client jq unzip rsync ufw fail2ban logrotate unattended-upgrades
install -d -m 0755 /etc/apt/keyrings
curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
chmod 0644 /etc/apt/keyrings/docker.asc
cat > /etc/apt/sources.list.d/docker.sources <<EOF
Types: deb
URIs: https://download.docker.com/linux/ubuntu
Suites: noble
Components: stable
Architectures: $(dpkg --print-architecture)
Signed-By: /etc/apt/keyrings/docker.asc
EOF
apt-get update -qq
apt-get install -y -qq docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
install -d -m 0755 /etc/docker
if [ ! -e /etc/docker/daemon.json ]; then
  printf '%s\n' '{"log-driver":"local","log-opts":{"max-size":"10m","max-file":"3"},"live-restore":true}' > /etc/docker/daemon.json
  systemctl restart docker
fi
systemctl enable --now docker nginx systemd-timesyncd
cat > /etc/apt/apt.conf.d/20auto-upgrades <<'EOF'
APT::Periodic::Update-Package-Lists "1";
APT::Periodic::Unattended-Upgrade "1";
Unattended-Upgrade::Automatic-Reboot "false";
EOF
if [ "$(swapon --noheadings --show | wc -l)" -eq 0 ]; then
  test ! -e /swapfile
  fallocate -l 4G /swapfile
  chmod 0600 /swapfile
  mkswap /swapfile
  swapon /swapfile
  printf '/swapfile none swap sw 0 0\n' >> /etc/fstab
fi
cat > /etc/sysctl.d/90-npv.conf <<'EOF'
vm.swappiness=10
vm.max_map_count=1048576
EOF
sysctl -p /etc/sysctl.d/90-npv.conf
for dir in infrastructure deployment configuration scripts data backups logs releases; do install -d -m 0750 "/opt/npv/$dir"; done
install -d -m 0700 /opt/npv/backups /run/npv-secrets
printf 'd /run/npv-secrets 0700 root root -\n' > /etc/tmpfiles.d/npv.conf
cat > /etc/fail2ban/jail.d/npv.local <<EOF
[sshd]
enabled = true
backend = systemd
port = $ssh_port
maxretry = 5
findtime = 10m
bantime = 1h
EOF
ufw allow "$ssh_port/tcp" comment 'Existing SSH access'
ufw allow 80/tcp
ufw allow 443/tcp
ufw default deny incoming
ufw default allow outgoing
ufw --force enable
systemctl enable --now fail2ban
systemctl restart fail2ban
# Guard published Docker ports as well as host INPUT; preserve return traffic.
cat > /usr/local/sbin/npv-docker-firewall <<'EOF'
#!/bin/sh
set -eu
iface=$(ip -4 route show default | awk 'NR==1 {print $5}')
test -n "$iface"
iptables -N NPV-DOCKER 2>/dev/null || true
iptables -F NPV-DOCKER
iptables -A NPV-DOCKER -m conntrack --ctstate ESTABLISHED,RELATED -j RETURN
iptables -A NPV-DOCKER -i "$iface" -j DROP
iptables -A NPV-DOCKER -j RETURN
iptables -C DOCKER-USER -j NPV-DOCKER 2>/dev/null || iptables -I DOCKER-USER 1 -j NPV-DOCKER
EOF
chmod 0755 /usr/local/sbin/npv-docker-firewall
install -d /etc/systemd/system/docker.service.d
cat > /etc/systemd/system/docker.service.d/npv-firewall.conf <<'EOF'
[Service]
ExecStartPost=/usr/local/sbin/npv-docker-firewall
EOF
systemctl daemon-reload
/usr/local/sbin/npv-docker-firewall
docker version --format '{{.Server.Version}}'
docker compose version
nginx -t
ufw status verbose
free -h
echo 'Base provisioning complete; verify a fresh SSH connection.'
