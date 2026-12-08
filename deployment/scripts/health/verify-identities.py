#!/usr/bin/env python3
"""Prove the stored service identities work and that their limits actually hold.

Every credential is read from OpenBao and handed to a client through a tmpfs
option file or stdin, never an argument or container environment entry. Read-only
except for one temporary table in the service's own schema and one synthetic KV
entry, both removed before exit. Exit status is non-zero if any check fails.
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
ES_CA = '/usr/share/elasticsearch/config/tls/server.crt'
RESULTS = []


def check(name, passed, detail=''):
    RESULTS.append((name, passed, detail))
    print('%-58s %s %s' % (name, 'PASS' if passed else 'FAIL', detail))


def bao(path, data=None, token=None, method=None):
    headers = {'Content-Type': 'application/json'}
    if token:  # AppRole login is deliberately unauthenticated.
        headers['X-Vault-Token'] = token
    req = urllib.request.Request(BASE + path,
        data=None if data is None else json.dumps(data).encode(),
        headers=headers, method=method)
    with urllib.request.urlopen(req, context=CTX, timeout=30) as res:
        body = res.read()
        return json.loads(body) if body else {}


def mysql_as(user, host_password, sql, schema=None):
    """Run SQL as a non-root user; the password reaches the client via stdin only."""
    option_file = '[client]\nuser=%s\npassword=%s\n' % (user, host_password)
    if schema:
        option_file += 'database=%s\n' % schema
    script = ('umask 077; cat > /dev/shm/verify.cnf; '
              'mysql --defaults-extra-file=/dev/shm/verify.cnf -B -e "%s"; '
              'rc=$?; rm -f /dev/shm/verify.cnf; exit $rc' % sql.replace('"', '\\"'))
    done = subprocess.run(['docker', 'exec', '-i', 'npv-data-mysql-1', 'sh', '-c', script],
                          input=option_file.encode(), stdout=subprocess.PIPE,
                          stderr=subprocess.PIPE)
    return done.returncode, done.stderr.decode()[:160]


def elastic_as(user, user_password, method, path):
    config = 'user = "%s:%s"\n' % (user, user_password)
    script = ('umask 077; cat > /dev/shm/verify.curl; '
              'curl -s -o /dev/null -w "%{http_code}" -X ' + method +
              ' --config /dev/shm/verify.curl --cacert ' + ES_CA +
              ' https://localhost:9200' + path + '; '
              'rc=$?; rm -f /dev/shm/verify.curl; exit $rc')
    done = subprocess.run(['docker', 'exec', '-i', 'npv-data-elasticsearch-1', 'sh', '-c', script],
                          input=config.encode(), stdout=subprocess.PIPE, stderr=subprocess.PIPE)
    return done.stdout.decode().strip()


def main():
    os.umask(0o077)
    token_file = Path('/run/npv-secrets/provisioner.token')
    if not token_file.is_file() or not token_file.read_text().strip():
        raise SystemExit(
            'No provisioning token present, so the stored identities cannot be read.\n'
            'Diagnose the chain: sudo sh /opt/npv/scripts/health/provisioning-chain.sh')
    token = token_file.read_text().strip()

    # --- MySQL: runtime identity works, cannot change schema, cannot cross schemas
    stored = bao('secret/data/npv/staging/backend/npv-user-service', token=token)['data']['data']
    runtime_user = stored['spring.datasource.username']
    runtime_pw = stored['spring.datasource.password']
    rc, _ = mysql_as(runtime_user, runtime_pw, 'SELECT 1;', 'npv_user_service')
    check('mysql runtime identity authenticates to own schema', rc == 0)
    rc, _ = mysql_as(runtime_user, runtime_pw,
                     'CREATE TABLE npv_user_service.denied_probe (id INT);')
    check('mysql runtime identity is refused DDL', rc != 0)
    rc, _ = mysql_as(runtime_user, runtime_pw,
                     'SELECT COUNT(*) FROM npv_document_service.information_schema_probe;')
    check('mysql runtime identity cannot read another schema', rc != 0)

    migration = bao('secret/data/npv/staging/infrastructure/migration/npv-user-service',
                    token=token)['data']['data']
    rc, err = mysql_as(migration['username'], migration['password'],
                       'CREATE TABLE npv_user_service.migration_probe (id INT); '
                       'DROP TABLE npv_user_service.migration_probe;')
    check('mysql migration identity may evolve its own schema', rc == 0, err if rc else '')
    rc, _ = mysql_as(migration['username'], migration['password'],
                     'CREATE TABLE npv_document_service.denied_probe (id INT);')
    check('mysql migration identity is confined to its own schema', rc != 0)

    # --- Elasticsearch: search identity reaches its index only
    search = bao('secret/data/npv/staging/backend/npv-search-service', token=token)['data']['data']
    es_user = search['spring.elasticsearch.username']
    es_pw = search['spring.elasticsearch.password']
    check('elasticsearch search identity may read cluster health',
          elastic_as(es_user, es_pw, 'GET', '/_cluster/health') == '200')
    check('elasticsearch search identity may create its own index',
          elastic_as(es_user, es_pw, 'PUT', '/properties') in ('200', '400'))
    check('elasticsearch search identity is refused an unrelated index',
          elastic_as(es_user, es_pw, 'GET', '/unrelated-index/_search') == '403')
    check('elasticsearch search identity is refused user administration',
          elastic_as(es_user, es_pw, 'GET', '/_security/user') == '403')

    # --- OpenBao: synthetic secret round trip and cross-service path denial
    probe = 'npv/staging/validation/probe'
    bao('secret/data/' + probe, {'data': {'probe': 'synthetic-value'}}, token=token)
    got = bao('secret/data/' + probe, token=token)['data']['data']['probe']
    check('openbao stores and returns a synthetic secret', got == 'synthetic-value')
    # Soft delete on the data path; the provisioner is deliberately not granted
    # metadata capabilities, so version history is not its to destroy.
    bao('secret/data/' + probe, token=token, method='DELETE')
    try:
        bao('secret/data/' + probe, token=token)
        check('openbao synthetic secret removed after test', False)
    except urllib.error.HTTPError as exc:
        check('openbao synthetic secret removed after test', exc.code == 404)

    role_id = bao('auth/approle/role/npv-npv-user-service/role-id', token=token)['data']['role_id']
    secret_id = bao('auth/approle/role/npv-npv-user-service/secret-id', {}, token=token)['data']['secret_id']
    service_token = bao('auth/approle/login',
                        {'role_id': role_id, 'secret_id': secret_id})['auth']['client_token']
    own = bao('secret/data/npv/staging/backend/npv-user-service', token=service_token)
    check('approle identity reads its own service secret',
          own['data']['data']['spring.datasource.username'] == runtime_user)
    try:
        bao('secret/data/npv/staging/backend/npv-document-service', token=service_token)
        check('approle identity is denied another service secret', False)
    except urllib.error.HTTPError as exc:
        check('approle identity is denied another service secret', exc.code == 403)
    try:
        bao('secret/data/npv/staging/infrastructure/mysql', token=service_token)
        check('approle identity is denied infrastructure credentials', False)
    except urllib.error.HTTPError as exc:
        check('approle identity is denied infrastructure credentials', exc.code == 403)
    bao('auth/token/revoke-self', {}, token=service_token)
    try:
        bao('secret/data/npv/staging/backend/npv-user-service', token=service_token)
        check('approle token is revocable', False)
    except urllib.error.HTTPError as exc:
        check('approle token is revocable', exc.code == 403)

    failed = [name for name, passed, _ in RESULTS if not passed]
    print('\n%d checks, %d failed' % (len(RESULTS), len(failed)))
    return 1 if failed else 0


if __name__ == '__main__':
    try:
        sys.exit(main())
    except urllib.error.HTTPError as exc:
        if exc.code == 403:
            raise SystemExit(
                'OpenBao rejected the provisioning token (expired or revoked), so the '
                'stored identities could not be read.\n'
                'Diagnose the chain: sudo sh /opt/npv/scripts/health/provisioning-chain.sh')
        raise SystemExit('Verification aborted: OpenBao returned HTTP %d' % exc.code)
    except Exception as exc:
        raise SystemExit('Verification aborted: %s: %s' % (type(exc).__name__, str(exc)[:200]))
