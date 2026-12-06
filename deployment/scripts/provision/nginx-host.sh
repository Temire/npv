#!/bin/sh
set -eu
install -d -m 0755 /var/www/npv-acme
for domain in npv.pario.ng npv-admin.pario.ng npv-api.pario.ng; do
  if [ -e "/etc/nginx/sites-available/$domain" ]; then
    continue # Preserve Certbot TLS changes and any operator configuration.
  fi
  cat > "/etc/nginx/sites-available/$domain" <<EOF
server {
    listen 80;
    listen [::]:80;
    server_name $domain;
    server_tokens off;
    client_max_body_size 25m;
    add_header X-Content-Type-Options nosniff always;
    add_header X-Frame-Options SAMEORIGIN always;
    add_header Referrer-Policy strict-origin-when-cross-origin always;
    access_log /var/log/nginx/$domain.access.log;
    error_log /var/log/nginx/$domain.error.log;
    location ^~ /.well-known/acme-challenge/ { root /var/www/npv-acme; }
    location ~* /actuator(?:/|$) { return 404; }
    location / { default_type text/plain; add_header Retry-After 3600 always; return 503 'NPV staging infrastructure is being prepared.\n'; }
}
EOF
  ln -sfn "/etc/nginx/sites-available/$domain" "/etc/nginx/sites-enabled/$domain"
done
nginx -t
systemctl reload nginx
# Issue only for names whose complete IPv4 answer set matches this host.
public_ip=$(ip -4 -o addr show dev eth0 | awk '{split($4,a,"/"); print a[1]; exit}')
for domain in npv.pario.ng npv-admin.pario.ng npv-api.pario.ng; do
  records=$(dig +short A "$domain" | sort -u)
  v6=$(dig +short AAAA "$domain")
  local_v6=$(ip -6 -o addr show dev eth0 scope global | awk '{split($4,a,"/"); print a[1]; exit}')
  if [ "$records" = "$public_ip" ] && { [ -z "$v6" ] || [ "$v6" = "$local_v6" ]; }; then
    if [ ! -e "/etc/letsencrypt/live/$domain/fullchain.pem" ]; then
      certbot --nginx --non-interactive --agree-tos --register-unsafely-without-email --redirect -d "$domain"
    fi
  else
    printf 'DNS pending: %s requires A pointing to the VPS; remove incorrect AAAA.\n' "$domain"
  fi
done
nginx -t
systemctl enable --now certbot.timer
systemctl reload nginx
