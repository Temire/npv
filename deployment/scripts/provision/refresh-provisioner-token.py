#!/usr/bin/env python3
"""Mint a fresh provisioning token from the durable provisioner AppRole.

The original bootstrap wrote a short-lived provisioning token to
/run/npv-secrets/provisioner.token. That token expired after a few hours, which
left later runs unable to write secrets at all and needed the root token again.

establish-durable-identities.py creates a periodic provisioner AppRole whose
role-id/secret-id live root-only in /opt/npv/configuration/provisioner/. This
script exchanges them for a fresh token at the same path the other scripts
already read, so nothing else needs to change.

Run this at the start of any provisioning session, after OpenBao is unsealed:

    sudo python3 /opt/npv/scripts/provision/refresh-provisioner-token.py

Prints no token. Fails closed.
"""
import json
import os
import ssl
import sys
import urllib.error
import urllib.request
from pathlib import Path

BASE = 'https://127.0.0.1:8200/v1/'
CA = '/opt/npv/configuration/tls/openbao/server.crt'
PROV_DIR = Path('/opt/npv/configuration/provisioner')
TARGET = Path('/run/npv-secrets/provisioner.token')


def main():
    os.umask(0o077)
    if os.geteuid() != 0:
        raise SystemExit('Run with sudo: the AppRole credentials are root-only.')

    role_file, secret_file = PROV_DIR / 'role-id', PROV_DIR / 'secret-id'
    if not (role_file.is_file() and secret_file.is_file()):
        raise SystemExit(
            'No provisioner AppRole found at %s.\n'
            'The operator must run establish-durable-identities.py once first.'
            % PROV_DIR)

    ctx = ssl.create_default_context(cafile=CA)
    health = json.loads(urllib.request.urlopen(
        BASE + 'sys/health', context=ctx, timeout=15).read())
    if health.get('sealed'):
        raise SystemExit('OpenBao is sealed. Unseal it before provisioning.')

    req = urllib.request.Request(
        BASE + 'auth/approle/login',
        data=json.dumps({'role_id': role_file.read_text().strip(),
                         'secret_id': secret_file.read_text().strip()}).encode(),
        headers={'Content-Type': 'application/json'})
    with urllib.request.urlopen(req, context=ctx, timeout=30) as res:
        auth = json.loads(res.read())['auth']

    TARGET.parent.mkdir(parents=True, exist_ok=True)
    tmp = TARGET.with_suffix('.tmp')
    tmp.write_text(auth['client_token'])
    tmp.chmod(0o600)
    os.replace(tmp, TARGET)

    print('Provisioning token refreshed at %s' % TARGET)
    print('Policies: %s' % ', '.join(auth.get('token_policies', [])))
    print('Period: %ss (periodic token; renewable indefinitely)'
          % auth.get('lease_duration'))
    print('Token value not printed.')


if __name__ == '__main__':
    try:
        main()
    except urllib.error.HTTPError as exc:
        print('OpenBao returned HTTP %s' % exc.code, file=sys.stderr)
        raise SystemExit('Could not mint a provisioning token. Failed closed.')
