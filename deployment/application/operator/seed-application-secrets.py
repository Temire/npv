#!/usr/bin/env python3
"""Add the NPV application secrets to the VPS OpenBao layout (run as root, once).

Writes to KV v2 secret/npv/staging/backend/<service>, keyed by exact Spring property name,
which is what /opt/npv/scripts/secrets/service-configtree.py materializes.

* Never overwrites: a key that already has a value is kept (no silent rotation).
* Read-modify-write with check-and-set, so existing database/Elasticsearch credentials and
  concurrent edits are preserved.
* Shared secrets get one value across every service that needs it (JWT key: 7 services,
  CDN link secret: file + cdn, index token: document + search).
* Values are generated in-process or read with getpass; nothing is printed or put on a
  command line. Paystack must be a TEST secret key (sk_test_...).

Token: a provisioner token with write on secret/npv/staging/backend/* (see
/opt/npv/scripts/provision/refresh-provisioner-token.py). Read from TOKEN_FILE, which
npv-provisioner-token.timer keeps fresh; prompted for via getpass only if that file is absent.
"""
import base64
import getpass
import json
import secrets
import ssl
import sys
import urllib.error
import urllib.request

BAO = 'https://127.0.0.1:8200/v1/'
CA = '/opt/npv/configuration/tls/openbao/server.crt'
PATH = 'secret/data/npv/staging/backend/'
TOKEN_FILE = '/run/npv-secrets/provisioner.token'

JWT = 'security.jwt.secret-key'
# property -> (shared group, generator). generator None = ask the operator.
SPEC = {
    'npv-authorization-server': {JWT: 'jwt'},
    'npv-user-service': {JWT: 'jwt', 'springdoc.swagger-ui.oauth.clientSecret': 'swagger-user'},
    'npv-notification-service': {JWT: 'jwt', 'notification.otp.secret': 'otp',
                                 'spring.mail.password': 'ask-mail'},
    'npv-file-service': {JWT: 'jwt', 'app.cdn.link-signing-secret': 'cdn'},
    'cdn-service': {'app.cdn.link-signing-secret': 'cdn'},
    'npv-document-service': {JWT: 'jwt', 'search-service.index-token': 'index',
                             'certificate.signing-key': 'certificate'},
    'npv-management-service': {JWT: 'jwt', 'payment.api-key': 'ask-paystack',
                               'springdoc.swagger-ui.oauth.clientSecret': 'swagger-management'},
    'npv-search-service': {JWT: 'jwt', 'search.index.service-token': 'index'},
}
ASK = {'ask-mail': 'SMTP password for info@pario.ng (mail.pario.ng:587)',
       'ask-paystack': 'Paystack TEST secret key (sk_test_...)'}


def generate(group):
    if group == 'jwt':  # JwtKeyring: Decoders.BASE64 -> Keys.hmacShaKeyFor, needs >= 32 bytes
        return base64.b64encode(secrets.token_bytes(64)).decode()
    return secrets.token_urlsafe(48)


def main():
    try:
        with open(TOKEN_FILE) as f:
            token = f.read().strip()
    except FileNotFoundError:
        token = ''
    if not token:
        token = getpass.getpass('OpenBao provisioner token: ').strip()
    ctx = ssl.create_default_context(cafile=CA)

    def call(path, body=None, method=None):
        req = urllib.request.Request(BAO + path, method=method,
                                     headers={'X-Vault-Token': token, 'Content-Type': 'application/json'},
                                     data=None if body is None else json.dumps(body).encode())
        try:
            with urllib.request.urlopen(req, context=ctx, timeout=30) as res:
                raw = res.read()
                return json.loads(raw) if raw else {}
        except urllib.error.HTTPError as e:
            if e.code == 404 and body is None:
                return None
            raise SystemExit(f'OpenBao {method or ("POST" if body else "GET")} {path}: HTTP {e.code}')

    current, versions = {}, {}
    for service in SPEC:
        doc = call(PATH + service)
        current[service] = dict(doc['data']['data'] or {}) if doc else {}
        versions[service] = doc['data']['metadata']['version'] if doc else 0

    shared = {}
    for service, props in SPEC.items():  # reuse any value already present for a group
        for prop, group in props.items():
            if current[service].get(prop):
                shared.setdefault(group, current[service][prop])
    for service, props in SPEC.items():  # detect pre-existing disagreement, never "fix" it silently
        for prop, group in props.items():
            if current[service].get(prop) and current[service][prop] != shared[group]:
                raise SystemExit(f'{service} {prop} disagrees with another service; resolve manually.')

    changes = {}
    for service, props in SPEC.items():
        for prop, group in props.items():
            if current[service].get(prop):
                continue
            if group not in shared:
                if group in ASK:
                    value = getpass.getpass(ASK[group] + ': ').strip()
                    if not value:
                        raise SystemExit(f'No value for {group}; nothing written.')
                    if group == 'ask-paystack' and not value.startswith('sk_test_'):
                        raise SystemExit('Refusing a non-test Paystack key; nothing written.')
                    shared[group] = value
                else:
                    shared[group] = generate(group)
            changes.setdefault(service, []).append(prop)

    for service, props in changes.items():
        data = dict(current[service])
        for prop in props:
            data[prop] = shared[SPEC[service][prop]]
        call(PATH + service, {'options': {'cas': versions[service]}, 'data': data})
        print(f'{service}: added {", ".join(sorted(props))}')
    if not changes:
        print('All application secrets already present; nothing written.')


if __name__ == '__main__':
    main()
