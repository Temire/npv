#!/usr/bin/env python3
"""Create infrastructure passwords in OpenBao first, then materialize in tmpfs.
Requires the restricted operator-created provisioner token; no secret output.
"""
import json
import os
import secrets
import ssl
import urllib.error
import urllib.request
from pathlib import Path

def main():
    os.umask(0o077)
    root = Path('/run/npv-secrets')
    ctx = ssl.create_default_context(cafile='/opt/npv/configuration/tls/openbao/server.crt')
    token = (root / 'provisioner.token').read_text().strip()
    def credential(name):
        url = 'https://127.0.0.1:8200/v1/secret/data/npv/staging/infrastructure/' + name
        headers = {'X-Vault-Token': token, 'Content-Type': 'application/json'}
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers=headers), context=ctx) as res:
                return json.load(res)['data']['data']['password']
        except urllib.error.HTTPError as exc:
            if exc.code != 404:
                raise
        password = secrets.token_hex(32)
        req = urllib.request.Request(url, headers=headers, data=json.dumps({
            'options': {'cas': 0}, 'data': {'password': password}}).encode())
        with urllib.request.urlopen(req, context=ctx) as res:
            res.read()
        return password
    target = root / 'infrastructure'
    target.mkdir(mode=0o700, exist_ok=True)
    mysql = credential('mysql')
    elastic = credential('elasticsearch')
    # Each value is paired with the uid that must read it inside its container.
    # Elasticsearch runs as uid 1000 and refuses a password file whose mode is
    # not 400 or 600, so a world-readable file cannot be used; the MySQL
    # entrypoint and its healthcheck client both read their files as uid 0.
    files = {'mysql-password': (mysql, 0),
             'mysql.cnf': ('[client]\nuser=root\npassword=' + mysql + '\n', 0),
             'elastic-password': (elastic, 1000),
             'elastic.curl': ('user = "elastic:' + elastic + '"\n', 1000)}
    for name, (value, owner) in files.items():
        dest = target / name
        dest.write_text(value)
        os.chown(dest, owner, 0)
        dest.chmod(0o400) # Mounted individually; host directory is root-only 0700.
    print('Infrastructure credentials persisted in OpenBao and materialized in tmpfs.')

if __name__ == '__main__':
    try:
        main()
    except Exception:
        raise SystemExit('Secret preparation failed closed; no values printed.')
