#!/usr/bin/env python3
"""Deliver AppRole bootstrap identities into root-only tmpfs files.

One directory per service under /run/npv-secrets/identities. Role IDs are read and
secret IDs are minted with the restricted provisioner token, so no role or policy
is created here and no identity is ever written to disk outside tmpfs, to Compose
environment values or to source control. Re-running issues a fresh secret ID;
secret IDs are short lived by design (24h, 10 uses) and are consumed at service
start by service-configtree.py.
"""
import json
import os
import ssl
import sys
import urllib.request
from pathlib import Path

BASE = 'https://127.0.0.1:8200/v1/'
CTX = ssl.create_default_context(cafile='/opt/npv/configuration/tls/openbao/server.crt')
SERVICES = ['api-gateway', 'npv-authorization-server', 'npv-file-service',
            'npv-user-service', 'npv-document-service', 'npv-management-service',
            'npv-search-service', 'npv-notification-service', 'cdn-service']


def main(selected):
    os.umask(0o077)
    root = Path('/run/npv-secrets')
    token = (root / 'provisioner.token').read_text().strip()

    def request(path, data=None):
        req = urllib.request.Request(BASE + path,
            data=None if data is None else json.dumps(data).encode(),
            headers={'X-Vault-Token': token, 'Content-Type': 'application/json'})
        with urllib.request.urlopen(req, context=CTX, timeout=30) as res:
            body = res.read()
            return json.loads(body) if body else {}

    targets = selected or SERVICES
    unknown = [name for name in targets if name not in SERVICES]
    if unknown:
        raise ValueError('Unknown service: ' + ', '.join(unknown))
    base = root / 'identities'
    base.mkdir(mode=0o700, exist_ok=True)
    base.chmod(0o700)
    for service in targets:
        role = 'npv-' + service
        role_id = request('auth/approle/role/%s/role-id' % role)['data']['role_id']
        secret_id = request('auth/approle/role/%s/secret-id' % role, {})['data']['secret_id']
        directory = base / service
        directory.mkdir(mode=0o700, exist_ok=True)
        directory.chmod(0o700)
        for name, value in (('role-id', role_id), ('secret-id', secret_id)):
            path = directory / name
            path.write_text(value)
            path.chmod(0o400)
        print('identity delivered: %s' % service)
    print('%d bootstrap identities present in tmpfs, readable by root only.' % len(targets))


if __name__ == '__main__':
    try:
        main(sys.argv[1:])
    except Exception as exc:
        print('%s: %s' % (type(exc).__name__, str(exc)[:200]), file=sys.stderr)
        raise SystemExit('Identity delivery failed closed; no identifier printed.')
