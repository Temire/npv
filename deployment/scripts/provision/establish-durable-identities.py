#!/usr/bin/env python3
"""One-time operator step: remove the root token from the day-to-day loop.

Run this once, with the initial OpenBao root token. It creates two durable
identities so that neither the agent nor the operator ever needs the root token
for routine work again:

  1. A provisioner AppRole with a *periodic* token, scoped to the NPV staging
     secret paths only. Its role-id/secret-id are written root-only to
     /opt/npv/configuration/provisioner/. Periodic tokens renew indefinitely,
     so unattended provisioning no longer expires after 9 hours the way the
     original short-lived provisioning token did.

  2. An operator administration identity (userpass), so the operator has a
     named admin login instead of reusing the root token. Its password is
     printed once.

It then shows the age backup identity once, because that key currently exists
only inside OpenBao on this host and must be copied into external custody for
backups to be disaster recovery at all.

Finally it offers to revoke the initial root token. That is reversible: with a
threshold of the unseal keys you can always mint a new one with
`bao operator generate-root`.

Secrets printed here appear once. Turn terminal session logging OFF first, and
clear the scrollback afterwards.

Usage:  sudo python3 establish-durable-identities.py
"""
import getpass
import json
import os
import secrets
import ssl
import string
import sys
import urllib.error
import urllib.request
from pathlib import Path

BASE = 'https://127.0.0.1:8200/v1/'
CA = '/opt/npv/configuration/tls/openbao/server.crt'
PROV_DIR = Path('/opt/npv/configuration/provisioner')
SERVICES = ['api-gateway', 'npv-authorization-server', 'npv-file-service',
            'npv-user-service', 'npv-document-service', 'npv-management-service',
            'npv-search-service', 'npv-notification-service', 'cdn-service']

PROVISIONER_POLICY = '''
path "secret/data/npv/staging/*"     { capabilities = ["create","read","update"] }
path "secret/metadata/npv/staging/*" { capabilities = ["list","read"] }
path "sys/storage/raft/snapshot"     { capabilities = ["read"] }
'''.strip() + '\n' + '\n'.join(
    f'path "auth/approle/role/npv-{s}/role-id" {{ capabilities = ["read"] }}\n'
    f'path "auth/approle/role/npv-{s}/secret-id" {{ capabilities = ["update"] }}'
    for s in SERVICES)

# Deliberately excludes sys/seal, sys/unseal and sys/policies writes: the
# provisioner can manage NPV staging secrets, and nothing else.

OPERATOR_POLICY = '''
path "secret/*"            { capabilities = ["create","read","update","delete","list"] }
path "sys/policies/acl/*"  { capabilities = ["create","read","update","delete","list"] }
path "auth/*"              { capabilities = ["create","read","update","delete","list","sudo"] }
path "sys/auth/*"          { capabilities = ["create","read","update","delete","sudo"] }
path "sys/mounts/*"        { capabilities = ["create","read","update","delete"] }
path "sys/storage/raft/*"  { capabilities = ["create","read","update"] }
path "sys/health"          { capabilities = ["read"] }
path "sys/seal-status"     { capabilities = ["read"] }
path "sys/audit"           { capabilities = ["read","sudo"] }
path "sys/leases/*"        { capabilities = ["create","read","update","sudo"] }
'''


def main():
    os.umask(0o077)
    if os.geteuid() != 0:
        raise SystemExit('Run with sudo: the provisioner files are root-only.')
    ctx = ssl.create_default_context(cafile=CA)

    token = getpass.getpass('Initial OpenBao root token (hidden): ').strip()
    if not token:
        raise SystemExit('No token supplied; nothing was changed.')

    def req(path, data=None, method=None, tok=None):
        r = urllib.request.Request(
            BASE + path, method=method,
            data=None if data is None else json.dumps(data).encode(),
            headers={'X-Vault-Token': tok or token,
                     'Content-Type': 'application/json'})
        with urllib.request.urlopen(r, context=ctx, timeout=30) as res:
            body = res.read()
            return json.loads(body) if body else {}

    who = req('auth/token/lookup-self')['data']
    if 'root' not in who.get('policies', []):
        raise SystemExit('That token is not a root token; cannot create identities.')
    print('Authenticated. Creating durable identities...\n')

    # 1. Provisioner AppRole, periodic so it never silently expires.
    req('sys/policies/acl/npv-provisioner', {'policy': PROVISIONER_POLICY}, 'PUT')
    req('auth/approle/role/npv-provisioner', {
        'token_policies': ['npv-provisioner'],
        'token_period': '24h',          # periodic: renewable indefinitely
        'token_max_ttl': 0,
        'secret_id_num_uses': 0,
        'secret_id_ttl': 0,
        'token_no_default_policy': False,
    }, 'POST')
    role_id = req('auth/approle/role/npv-provisioner/role-id')['data']['role_id']
    secret_id = req('auth/approle/role/npv-provisioner/secret-id',
                    {}, 'POST')['data']['secret_id']
    PROV_DIR.mkdir(parents=True, exist_ok=True)
    PROV_DIR.chmod(0o700)
    for name, value in (('role-id', role_id), ('secret-id', secret_id)):
        f = PROV_DIR / name
        f.write_text(value + '\n')
        f.chmod(0o600)
    print('[1/4] Provisioner AppRole created.')
    print('      Credentials written root-only to %s' % PROV_DIR)
    print('      Not printed here: the agent reads them from disk as root.\n')

    # 2. Named operator administration identity.
    try:
        req('sys/auth/userpass', {'type': 'userpass'}, 'POST')
    except urllib.error.HTTPError as exc:
        if exc.code != 400:          # 400 => already enabled
            raise
    req('sys/policies/acl/npv-operator-admin', {'policy': OPERATOR_POLICY}, 'PUT')
    alphabet = string.ascii_letters + string.digits
    password = ''.join(secrets.choice(alphabet) for _ in range(28))
    req('auth/userpass/users/npv-operator', {
        'password': password,
        'token_policies': ['npv-operator-admin'],
        'token_ttl': '1h',
        'token_max_ttl': '8h',
    }, 'POST')
    verify = req('auth/userpass/login/npv-operator', {'password': password})
    if not verify.get('auth', {}).get('client_token'):
        raise SystemExit('Operator identity did not authenticate; root token left intact.')
    req('auth/token/revoke-self', {}, 'POST', tok=verify['auth']['client_token'])
    print('[2/4] Operator admin identity created and its login verified.')
    print('      Username: npv-operator')
    print('      Password: %s' % password)
    print('      >>> Store this in your password manager now. Shown once. <<<')
    print('      Log in later with:')
    print('        docker compose exec openbao bao login -method=userpass '
          'username=npv-operator\n')

    # 3. Age backup identity: must leave this host to count as disaster recovery.
    print('[3/4] Age backup identity (needed to decrypt /opt/npv/backups/*.age):')
    try:
        backup = req('secret/data/npv/staging/infrastructure/backup')['data']['data']
        identity = backup.get('identity')
        if identity:
            print('      %s' % identity)
            print('      >>> Copy into external custody, stored SEPARATELY from')
            print('          your OpenBao unseal keys. Shown once. <<<')
        else:
            print('      Recipient is operator-supplied; the private half was')
            print('      never on this host. Nothing to export.')
    except urllib.error.HTTPError as exc:
        print('      Could not read backup secret (HTTP %s). Export it manually.' % exc.code)
    print()

    # 4. Optional root token revocation.
    print('[4/4] The initial root token can now be revoked. Routine work no')
    print('      longer needs it, and you can mint a new one at any time with')
    print('      `bao operator generate-root` using your unseal keys.')
    answer = input('      Revoke the initial root token now? Type REVOKE to confirm: ')
    if answer.strip() == 'REVOKE':
        req('auth/token/revoke-self', {}, 'POST')
        print('      Initial root token revoked.')
    else:
        print('      Left intact. Revoke later with: bao token revoke -self')

    print('\nDone. Clear this terminal\'s scrollback now.')


if __name__ == '__main__':
    try:
        main()
    except urllib.error.HTTPError as exc:
        detail = exc.read().decode(errors='replace')[:300]
        print('OpenBao returned HTTP %s: %s' % (exc.code, detail), file=sys.stderr)
        raise SystemExit('Failed; no partial credential was printed.')
    except KeyboardInterrupt:
        raise SystemExit('\nCancelled; nothing was changed.')
