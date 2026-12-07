#!/usr/bin/env python3
"""Write an OpenBao Raft snapshot to the given path. Exit 1 if that is not possible.

The caller is expected to fall back to another method on failure: the provisioner
token is deliberately short lived, so a scheduled backup will often run without a
usable one. No secret is printed.
"""
import pathlib
import ssl
import sys
import urllib.request

def main(destination):
    token_file = pathlib.Path('/run/npv-secrets/provisioner.token')
    if not token_file.is_file() or not token_file.read_text().strip():
        raise SystemExit('No provisioner token present.')
    ctx = ssl.create_default_context(cafile='/opt/npv/configuration/tls/openbao/server.crt')
    req = urllib.request.Request('https://127.0.0.1:8200/v1/sys/storage/raft/snapshot',
                                 headers={'X-Vault-Token': token_file.read_text().strip()})
    with urllib.request.urlopen(req, context=ctx, timeout=120) as res, \
            open(destination, 'wb') as dst:
        while True:
            block = res.read(1024 * 1024)
            if not block:
                break
            dst.write(block)
    if pathlib.Path(destination).stat().st_size == 0:
        raise SystemExit('Snapshot was empty.')

if __name__ == '__main__':
    try:
        main(sys.argv[1])
    except SystemExit:
        raise
    except Exception as exc:
        raise SystemExit('Snapshot unavailable: %s' % type(exc).__name__)
