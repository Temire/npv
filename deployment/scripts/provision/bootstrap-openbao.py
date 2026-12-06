#!/usr/bin/env python3
"""Operator-only: prompt for root token; never print or persist it."""
import getpass
import json
import os
import ssl
import urllib.error
import urllib.request
from pathlib import Path

BASE = 'https://127.0.0.1:8200/v1/'
CTX = ssl.create_default_context(cafile='/opt/npv/configuration/tls/openbao/server.crt')
SERVICES = ['api-gateway', 'npv-authorization-server', 'npv-file-service',
            'npv-user-service', 'npv-document-service', 'npv-management-service',
            'npv-search-service', 'npv-notification-service', 'cdn-service']

def main():
    os.umask(0o077)
    token = getpass.getpass('OpenBao root token (hidden, never saved): ')
    def request(path, data=None, method=None):
        req = urllib.request.Request(BASE + path,
            data=None if data is None else json.dumps(data).encode(),
            headers={'X-Vault-Token': token, 'Content-Type': 'application/json'},
            method=method)
        with urllib.request.urlopen(req, context=CTX, timeout=30) as res:
            body = res.read()
            return json.loads(body) if body else {}
    mounts = request('sys/mounts')['data']
    if 'secret/' not in mounts:
        request('sys/mounts/secret', {'type': 'kv', 'options': {'version': '2'}})
    elif mounts['secret/'].get('options', {}).get('version') != '2':
        raise RuntimeError('Existing secret mount is not KV v2')
    if 'approle/' not in request('sys/auth')['data']:
        request('sys/auth/approle', {'type': 'approle'})
    for service in SERVICES:
        policy = f'path "secret/data/npv/staging/backend/{service}" {{ capabilities = ["read"] }}\n'
        policy += 'path "secret/data/npv/staging/shared" { capabilities = ["read"] }\n'
        request('sys/policies/acl/npv-' + service, {'policy': policy}, 'PUT')
        request('auth/approle/role/npv-' + service, {
            'token_policies': ['npv-' + service], 'token_ttl': '15m',
            'token_max_ttl': '1h', 'secret_id_ttl': '24h', 'secret_id_num_uses': 10})
    policy = '''path "secret/data/npv/staging/infrastructure/*" { capabilities = ["create", "read", "update"] }
path "secret/data/npv/staging/backend/*" { capabilities = ["create", "read", "update"] }
path "secret/data/npv/staging/validation/*" { capabilities = ["create", "read", "update", "delete"] }
path "sys/storage/raft/snapshot" { capabilities = ["read"] }
'''
    for service in SERVICES:
        policy += f'path "auth/approle/role/npv-{service}/role-id" {{ capabilities = ["read"] }}\n'
        policy += f'path "auth/approle/role/npv-{service}/secret-id" {{ capabilities = ["update"] }}\n'
    request('sys/policies/acl/npv-provisioner', {'policy': policy}, 'PUT')
    result = request('auth/token/create', {'policies': ['npv-provisioner'],
        'ttl': '1h', 'explicit_max_ttl': '4h', 'renewable': True,
        'no_default_policy': False, 'display_name': 'npv-staging-provisioner'})
    target = Path('/run/npv-secrets/provisioner.token')
    target.parent.mkdir(mode=0o700, exist_ok=True)
    target.write_text(result['auth']['client_token'])
    target.chmod(0o600)
    print('KV v2, service AppRoles and restricted provisioning token prepared.')
    print('Recovery keys and root token must remain in your external vault.')

if __name__ == '__main__':
    try:
        main()
    except Exception:
        raise SystemExit('Bootstrap failed; check initialization, unseal status and token. No secrets printed.')
