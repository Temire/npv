#!/usr/bin/env python3
"""Establish the age recipient used to encrypt backups.

If the operator has supplied their own recipient, that file is kept and nothing is
generated: supplying a public key whose private half never touches the VPS is the
stronger arrangement. Otherwise a keypair is generated, the private identity is
stored in OpenBao, and only the public recipient is written to the filesystem.

A generated identity held solely in OpenBao on this host does NOT by itself satisfy
disaster recovery: restoring after losing the VPS needs the identity to exist off
the VPS as well. The identity is printed nowhere; export it through an authorized
custody channel. Needs the restricted provisioner token.
"""
import json
import os
import ssl
import subprocess
import sys
import urllib.error
import urllib.request
from pathlib import Path

BASE = 'https://127.0.0.1:8200/v1/'
CTX = ssl.create_default_context(cafile='/opt/npv/configuration/tls/openbao/server.crt')
PATH = 'secret/data/npv/staging/infrastructure/backup'
RECIPIENT_FILE = Path('/opt/npv/configuration/backup-age-recipient')


def main():
    os.umask(0o077)
    token = Path('/run/npv-secrets/provisioner.token').read_text().strip()

    def request(path, data=None):
        req = urllib.request.Request(BASE + path,
            data=None if data is None else json.dumps(data).encode(),
            headers={'X-Vault-Token': token, 'Content-Type': 'application/json'})
        with urllib.request.urlopen(req, context=CTX, timeout=30) as res:
            body = res.read()
            return json.loads(body) if body else {}

    try:
        stored = request(PATH)['data']
        values, version = stored['data'] or {}, stored['metadata']['version']
    except urllib.error.HTTPError as exc:
        if exc.code != 404:
            raise
        values, version = {}, 0

    if values.get('recipient'):
        source = 'already stored in OpenBao'
    elif RECIPIENT_FILE.is_file() and RECIPIENT_FILE.read_text().strip().startswith('age1'):
        # Operator-supplied recipient: record it, never invent a private half.
        values = dict(values, recipient=RECIPIENT_FILE.read_text().strip(),
                      custody='operator-supplied recipient; private identity is not on this host')
        request(PATH, {'options': {'cas': version}, 'data': values})
        source = 'operator-supplied'
    else:
        generated = subprocess.run(['age-keygen'], stdout=subprocess.PIPE,
                                   stderr=subprocess.DEVNULL, check=True).stdout.decode()
        identity = next(line.strip() for line in generated.splitlines()
                        if line.startswith('AGE-SECRET-KEY-'))
        recipient = next(line.split(':', 1)[1].strip() for line in generated.splitlines()
                         if line.startswith('# public key:'))
        values = dict(values, recipient=recipient, identity=identity,
                      custody='generated on host; export off-VPS for disaster recovery')
        request(PATH, {'options': {'cas': version}, 'data': values})
        source = 'generated and stored in OpenBao'

    RECIPIENT_FILE.parent.mkdir(parents=True, exist_ok=True)
    RECIPIENT_FILE.write_text(values['recipient'] + '\n')
    RECIPIENT_FILE.chmod(0o444)  # Public key; readable, not writable.
    print('Backup recipient %s: %s' % (source, values['recipient']))
    print('Private identity is never printed. Off-VPS custody remains required.')


if __name__ == '__main__':
    try:
        main()
    except Exception as exc:
        print('%s: %s' % (type(exc).__name__, str(exc)[:200]), file=sys.stderr)
        raise SystemExit('Backup key preparation failed closed.')
