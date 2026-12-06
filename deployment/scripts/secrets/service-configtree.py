#!/usr/bin/env python3
"""Materialize one service's KV v2 map as an atomic Spring config tree."""
import json
import os
import re
import shutil
import ssl
import sys
import tempfile
import urllib.request
from pathlib import Path

SERVICES = {'api-gateway', 'npv-authorization-server', 'npv-file-service',
            'npv-user-service', 'npv-document-service', 'npv-management-service',
            'npv-search-service', 'npv-notification-service', 'cdn-service'}

def main(service, required):
    if service not in SERVICES or not required:
        raise ValueError('Service and mandatory property names required')
    os.umask(0o077)
    root = Path('/run/npv-secrets')
    identity = root / 'identities' / service
    ctx = ssl.create_default_context(cafile='/opt/npv/configuration/tls/openbao/server.crt')
    def request(path, data=None, token=None):
        headers = {'Content-Type': 'application/json'}
        if token:
            headers['X-Vault-Token'] = token
        req = urllib.request.Request('https://127.0.0.1:8200/v1/' + path,
            headers=headers, data=None if data is None else json.dumps(data).encode())
        with urllib.request.urlopen(req, context=ctx, timeout=30) as res:
            body = res.read()
            return json.loads(body) if body else {}
    auth = request('auth/approle/login', {'role_id': (identity/'role-id').read_text().strip(),
                                        'secret_id': (identity/'secret-id').read_text().strip()})
    token = auth['auth']['client_token']
    try:
        values = request('secret/data/npv/staging/backend/' + service, token=token)['data']['data']
        if any(key not in values or values[key] in (None, '') for key in required):
            raise ValueError('Mandatory configuration absent')
        if any(not re.fullmatch(r'[A-Za-z0-9_][A-Za-z0-9_.-]*', key) for key in values):
            raise ValueError('Unsafe property name')
        parent = root/'backend'
        parent.mkdir(mode=0o700, exist_ok=True)
        staging = Path(tempfile.mkdtemp(prefix=service+'.', dir=parent))
        try:
            for key,value in values.items():
                if not isinstance(value, (str, int, float, bool)):
                    raise ValueError('Config tree requires scalar values')
                file=staging/key
                file.write_text(str(value).lower() if isinstance(value,bool) else str(value))
                os.chown(file,10001,10001)
                file.chmod(0o400)
            os.chown(staging,10001,10001)
            target=parent/service
            # Generation directories allow old running containers to keep their mount.
            link=parent/(service+'.next')
            if link.is_symlink(): link.unlink()
            link.symlink_to(staging.name, target_is_directory=True)
            os.replace(link,target)
        except Exception:
            shutil.rmtree(staging)
            raise
        print('Config tree materialized; recreate only this service to rotate its mount.')
    finally:
        request('auth/token/revoke-self', {}, token=token)

if __name__ == '__main__':
    try:
        main(sys.argv[1], sys.argv[2:])
    except Exception:
        raise SystemExit('Secret injection failed closed. No values printed; do not start the service.')
