#!/bin/sh
# Report where the NPV staging secrets chain currently stands, and the single
# next command needed to make it usable again.
#
# Every provisioning, secret-injection and verification script reads
# /run/npv-secrets/provisioner.token. That path is tmpfs, and the token itself
# expires, so after a reboot or a token lapse they all fail at once - previously
# with a bare traceback or an unexplained HTTP 403. Run this first to find out
# which link is broken instead of guessing from the symptom.
#
#     sudo sh /opt/npv/scripts/health/provisioning-chain.sh
#
# Read-only. Prints no secret values. Exit status: 0 chain usable,
# 1 action required, 2 OpenBao unreachable or sealed.
set -u

CA=/opt/npv/configuration/tls/openbao/server.crt
BASE=https://127.0.0.1:8200/v1
PROV_DIR=/opt/npv/configuration/provisioner
TOKEN_FILE=/run/npv-secrets/provisioner.token
RUNTIME=/run/npv-secrets

state() { printf '%-44s %s\n' "$1" "$2"; }

# --- 1. OpenBao reachable and unsealed (no token required) -------------------
health=$(curl -sS --cacert "$CA" --max-time 15 "$BASE/sys/health" 2>/dev/null || true)
case "$health" in
  '') state 'OpenBao API' 'UNREACHABLE'
      echo
      echo 'NEXT: start the infrastructure stack:'
      echo '  sudo sh /opt/npv/scripts/infrastructure.sh up'
      exit 2 ;;
esac
case "$health" in
  *'"initialized":false'*)
      state 'OpenBao' 'NOT INITIALIZED'
      echo
      echo 'NEXT: operator initialization - see docs/deployment/openbao-quickstart.md'
      exit 2 ;;
esac
case "$health" in
  *'"sealed":true'*)
      state 'OpenBao' 'SEALED'
      echo
      echo 'NEXT: unseal (twice, two different keys):'
      echo '  cd /opt/npv/infrastructure'
      echo '  sudo docker compose exec openbao bao operator unseal'
      exit 2 ;;
esac
state 'OpenBao' 'initialized, unsealed'

# --- 2. Durable provisioner AppRole material --------------------------------
if [ -s "$PROV_DIR/role-id" ] && [ -s "$PROV_DIR/secret-id" ]; then
  approle=yes
  state 'Provisioner AppRole (persistent disk)' 'present'
else
  approle=no
  state 'Provisioner AppRole (persistent disk)' 'ABSENT'
fi

# --- 3. Provisioning token usable -------------------------------------------
token_state=missing
if [ -s "$TOKEN_FILE" ]; then
  code=$(curl -sS --cacert "$CA" --max-time 15 -o /dev/null -w '%{http_code}' \
         -H "X-Vault-Token: $(cat "$TOKEN_FILE")" \
         "$BASE/auth/token/lookup-self" 2>/dev/null || echo 000)
  case "$code" in
    200) token_state=valid ;;
    403) token_state=rejected ;;
    *)   token_state="http-$code" ;;
  esac
fi
case "$token_state" in
  valid)    state 'Provisioning token' 'valid' ;;
  missing)  state 'Provisioning token' 'ABSENT (tmpfs cleared, or never minted)' ;;
  rejected) state 'Provisioning token' 'REJECTED (expired or revoked)' ;;
  *)        state 'Provisioning token' "UNEXPECTED ($token_state)" ;;
esac

# --- 4. Runtime material that depends on that token -------------------------
count() { [ -d "$1" ] && find "$1" -mindepth 1 -maxdepth 1 | wc -l || echo 0; }
# Service AppRole secret IDs are deliberately short lived - 24h and 10 uses -
# and are minted to be consumed at service start. Reporting only how many files
# exist would call nine expired identities "present", which is the kind of
# half-truth this script exists to prevent, so report their age as well.
identities=$(count "$RUNTIME/identities")
stale=0
if [ -d "$RUNTIME/identities" ] && [ "$identities" -gt 0 ]; then
  stale=$(find "$RUNTIME/identities" -mindepth 1 -maxdepth 1 -mmin +1440 | wc -l)
fi
if [ "$identities" -gt 0 ] && [ "$stale" -eq "$identities" ]; then
  state 'Service AppRole identities (tmpfs)' "$identities present, ALL past their 24h life"
elif [ "$stale" -gt 0 ]; then
  state 'Service AppRole identities (tmpfs)' "$identities present, $stale past their 24h life"
else
  state 'Service AppRole identities (tmpfs)' "$identities present"
fi
state 'Materialized config trees (tmpfs)'  "$(count "$RUNTIME/backend") present"
state 'Infrastructure credentials (tmpfs)' "$(count "$RUNTIME/infrastructure") present"

# --- 5. The one next command ------------------------------------------------
echo
if [ "$token_state" = valid ]; then
  if [ "$stale" -gt 0 ]; then
    echo 'NEXT: nothing to repair - the provisioning chain is usable.'
    echo
    echo "Note: $stale service identity file(s) are older than the 24h secret-ID"
    echo 'life, so they can no longer log in. This is by design; they are minted'
    echo 'to be used immediately. Re-mint them when you next deploy services:'
    echo '  sudo python3 /opt/npv/scripts/provision/service-identities.py'
    echo 'Already-materialized config trees are unaffected and keep working.'
  else
    echo 'NEXT: nothing - the provisioning chain is usable.'
  fi
  exit 0
fi
if [ "$approle" = yes ]; then
  echo 'NEXT: mint a fresh token from the durable AppRole (no root token needed):'
  echo '  sudo python3 /opt/npv/scripts/provision/refresh-provisioner-token.py'
else
  echo 'NEXT: the durable provisioner AppRole does not exist yet, so a token'
  echo 'cannot be minted without the root token. One operator run creates it'
  echo 'and removes the root token from this loop permanently:'
  echo '  sudo python3 /opt/npv/scripts/provision/establish-durable-identities.py'
  echo 'See docs/deployment/outstanding-operator-actions.md item 2.'
fi
exit 1
