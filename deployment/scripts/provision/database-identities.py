#!/usr/bin/env python3
"""Create MySQL schemas, Elasticsearch roles and least-privilege service identities.

Credentials are persisted in OpenBao before they are applied to a data service, so
an interrupted run never leaves a live credential that nothing can retrieve. Needs
the restricted provisioner token; prints no secret value. Safe to re-run: existing
stored passwords are reused and re-asserted rather than rotated.
"""
import json
import os
import re
import secrets
import ssl
import subprocess
import sys
import urllib.error
import urllib.request

BASE = 'https://127.0.0.1:8200/v1/'
CTX = ssl.create_default_context(cafile='/opt/npv/configuration/tls/openbao/server.crt')
TOKEN_FILE = '/run/npv-secrets/provisioner.token'

# Only the six backend modules that actually own a MySQL schema.
SCHEMAS = {'npv-authorization-server': 'npv_authorization_server',
           'npv-user-service': 'npv_user_service',
           'npv-document-service': 'npv_document_service',
           'npv-management-service': 'npv_management_service',
           'npv-search-service': 'npv_search_service',
           'npv-notification-service': 'npv_notification_service'}

RUNTIME_GRANTS = 'SELECT, INSERT, UPDATE, DELETE, EXECUTE'
# Schema evolution is deliberately a separate identity from normal runtime access.
MIGRATION_GRANTS = ('SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, '
                    'REFERENCES, CREATE TEMPORARY TABLES, LOCK TABLES, CREATE VIEW, '
                    'SHOW VIEW, CREATE ROUTINE, ALTER ROUTINE, EXECUTE, TRIGGER')

SEARCH_INDICES = ['properties', 'properties-*']


def password():
    return secrets.token_urlsafe(32)


class Bao:
    def __init__(self, token):
        self.token = token

    def request(self, path, data=None, method=None):
        req = urllib.request.Request(BASE + path,
            data=None if data is None else json.dumps(data).encode(),
            headers={'X-Vault-Token': self.token, 'Content-Type': 'application/json'},
            method=method)
        with urllib.request.urlopen(req, context=CTX, timeout=30) as res:
            body = res.read()
            return json.loads(body) if body else {}

    def read(self, path):
        try:
            got = self.request('secret/data/' + path)
        except urllib.error.HTTPError as exc:
            if exc.code == 404:
                return {}, 0
            raise
        data = got['data']
        return data['data'] or {}, data['metadata']['version']

    def ensure(self, path, defaults):
        """Return the stored map, adding any missing keys without rotating existing ones."""
        current, version = self.read(path)
        missing = {key: value() if callable(value) else value
                   for key, value in defaults.items()
                   if current.get(key) in (None, '')}
        if not missing:
            return current
        merged = dict(current, **missing)
        self.request('secret/data/' + path,
                     {'options': {'cas': version}, 'data': merged})
        return merged


def mysql(sql):
    """Run SQL as root over stdin; the password never appears in an argument list."""
    done = subprocess.run(
        ['docker', 'exec', '-i', 'npv-data-mysql-1', 'mysql',
         '--defaults-extra-file=/run/secrets/mysql.cnf', '-B'],
        input=sql.encode(), stdout=subprocess.PIPE, stderr=subprocess.PIPE)
    if done.returncode != 0:
        # Server syntax errors can quote the offending statement, so every
        # single-quoted literal is removed before the message is surfaced.
        detail = re.sub(r"'[^']*'", "'<redacted>'", done.stderr.decode())
        raise RuntimeError('MySQL statement failed: ' + detail[:400])
    return done.stdout.decode()


def elastic(method, path, payload=None):
    command = ['docker', 'exec', '-i', 'npv-data-elasticsearch-1', 'curl', '-s',
               '-X', method, '--config', '/run/secrets/elastic.curl',
               '--cacert', '/usr/share/elasticsearch/config/tls/server.crt',
               '-H', 'Content-Type: application/json',
               '-w', '\n%{http_code}', 'https://localhost:9200' + path]
    if payload is not None:
        command += ['-d', '@-']
    done = subprocess.run(command, input=None if payload is None else json.dumps(payload).encode(),
                          stdout=subprocess.PIPE, stderr=subprocess.PIPE)
    body, _, status = done.stdout.decode().rpartition('\n')
    if done.returncode != 0 or not status.startswith('2'):
        raise RuntimeError('Elasticsearch %s %s returned %s' % (method, path, status or done.returncode))
    return body


def provision_mysql(bao):
    for service, schema in SCHEMAS.items():
        runtime_user = schema + '_rt'
        migration_user = schema + '_mig'
        stored = bao.ensure('npv/staging/backend/' + service, {
            'spring.datasource.url': 'jdbc:mysql://mysql:3306/' + schema,
            'spring.datasource.username': runtime_user,
            'spring.datasource.password': password()})
        migration = bao.ensure('npv/staging/infrastructure/migration/' + service, {
            'url': 'jdbc:mysql://mysql:3306/' + schema,
            'username': migration_user,
            'password': password()})
        # Hosts are unrestricted because MySQL publishes no port and is reachable
        # only from the private npv-data network, whose container addresses rotate.
        mysql('\n'.join([
            "CREATE DATABASE IF NOT EXISTS `%s` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;" % schema,
            "CREATE USER IF NOT EXISTS '%s'@'%%' IDENTIFIED BY '%s';" % (runtime_user, stored['spring.datasource.password']),
            "ALTER USER '%s'@'%%' IDENTIFIED BY '%s';" % (runtime_user, stored['spring.datasource.password']),
            "CREATE USER IF NOT EXISTS '%s'@'%%' IDENTIFIED BY '%s';" % (migration_user, migration['password']),
            "ALTER USER '%s'@'%%' IDENTIFIED BY '%s';" % (migration_user, migration['password']),
            "GRANT %s ON `%s`.* TO '%s'@'%%';" % (RUNTIME_GRANTS, schema, runtime_user),
            "GRANT %s ON `%s`.* TO '%s'@'%%';" % (MIGRATION_GRANTS, schema, migration_user),
            "FLUSH PRIVILEGES;"]))
        print('mysql: %s ready with runtime and migration identities' % schema)


def provision_elasticsearch(bao):
    stored = bao.ensure('npv/staging/backend/npv-search-service', {
        'spring.elasticsearch.uris': 'https://elasticsearch:9200',
        'spring.elasticsearch.username': 'npv_search',
        'spring.elasticsearch.password': password()})
    elastic('PUT', '/_security/role/npv_search', {
        'cluster': ['monitor'],
        'indices': [{'names': SEARCH_INDICES,
                     'privileges': ['read', 'write', 'view_index_metadata',
                                    'create_index', 'manage']}]})
    elastic('PUT', '/_security/user/' + stored['spring.elasticsearch.username'], {
        'password': stored['spring.elasticsearch.password'],
        'roles': ['npv_search'],
        'full_name': 'NPV staging search service'})
    print('elasticsearch: npv_search role and user restricted to %s' % ', '.join(SEARCH_INDICES))


def main():
    os.umask(0o077)
    with open(TOKEN_FILE) as handle:
        bao = Bao(handle.read().strip())
    bao.request('auth/token/renew-self', {'increment': '1h'})
    provision_mysql(bao)
    provision_elasticsearch(bao)
    print('Service data identities persisted in OpenBao and applied.')


if __name__ == '__main__':
    try:
        main()
    except Exception as exc:
        print('%s: %s' % (type(exc).__name__, str(exc)[:400]), file=sys.stderr)
        raise SystemExit('Identity provisioning failed closed; no secret printed.')
