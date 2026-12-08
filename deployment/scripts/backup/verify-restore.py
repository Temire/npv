#!/usr/bin/env python3
"""Non-destructively prove the newest encrypted backup is restorable.

Decrypts into a temporary directory, checks the manifest digests, confirms the
expected members are present and that every required schema appears in the dump.
Nothing under /opt/npv/data is written or replaced; this verifies restorability,
it does not perform a restore. Usage:

    verify-restore.py [archive] [--identity-file PATH]

With no identity file the age identity is read from OpenBao, which requires the
provisioner token. After a real disaster that copy is gone, which is exactly why
the identity must also be held off this host.
"""
import json
import os
import shutil
import ssl
import subprocess
import sys
import tempfile
import urllib.error
import urllib.request
from pathlib import Path

BACKUPS = Path('/opt/npv/backups')
REQUIRED_SCHEMAS = ['npv_authorization_server', 'npv_user_service',
                    'npv_document_service', 'npv_management_service',
                    'npv_search_service', 'npv_notification_service']
FAILURES = []


def check(name, passed, detail=''):
    print('%-56s %s %s' % (name, 'PASS' if passed else 'FAIL', detail))
    if not passed:
        FAILURES.append(name)


CHAIN_HINT = ('The stored age identity could not be read from OpenBao: %s.\n'
              'This verifier needs either a usable provisioning token or an '
              'externally held identity.\n'
              'Diagnose the chain:  sudo sh /opt/npv/scripts/health/provisioning-chain.sh\n'
              'Or verify without OpenBao:  verify-restore.py --identity-file PATH')


def identity_from_openbao():
    token_file = Path('/run/npv-secrets/provisioner.token')
    if not token_file.is_file() or not token_file.read_text().strip():
        raise SystemExit(CHAIN_HINT % 'no provisioning token present')
    ctx = ssl.create_default_context(cafile='/opt/npv/configuration/tls/openbao/server.crt')
    req = urllib.request.Request(
        'https://127.0.0.1:8200/v1/secret/data/npv/staging/infrastructure/backup',
        headers={'X-Vault-Token': token_file.read_text().strip()})
    try:
        with urllib.request.urlopen(req, context=ctx, timeout=30) as res:
            values = json.load(res)['data']['data']
    except urllib.error.HTTPError as exc:
        if exc.code != 403:
            raise SystemExit(CHAIN_HINT % ('OpenBao returned HTTP %d' % exc.code))
        # Distinguish an unusable token from a policy that no longer grants this
        # path; the two have different fixes and the token is the wrong default
        # suspect.
        lookup = urllib.request.Request(
            'https://127.0.0.1:8200/v1/auth/token/lookup-self',
            headers={'X-Vault-Token': token_file.read_text().strip()})
        try:
            urllib.request.urlopen(lookup, context=ctx, timeout=15).read()
            raise SystemExit(CHAIN_HINT % (
                'the provisioning token is valid but is not permitted to read the '
                'backup identity, which is a policy gap rather than a token problem'))
        except urllib.error.HTTPError:
            raise SystemExit(CHAIN_HINT % (
                'the provisioning token was rejected (expired or revoked); mint a '
                'fresh one with refresh-provisioner-token.py'))
    except urllib.error.URLError as exc:
        raise SystemExit(CHAIN_HINT % ('OpenBao unreachable (%s)' % exc.reason))
    if not values.get('identity'):
        raise SystemExit('No age identity in OpenBao: the recipient is operator-held, '
                         'so pass --identity-file to verify.')
    return values['identity']


def main(argv):
    os.umask(0o077)
    archive = None
    identity_file = None
    rest = list(argv)
    if '--identity-file' in rest:
        index = rest.index('--identity-file')
        identity_file = rest[index + 1]
        del rest[index:index + 2]
    if rest:
        archive = Path(rest[0])
    if archive is None:
        candidates = sorted(BACKUPS.glob('npv-*.tar.age'))
        if not candidates:
            raise SystemExit('No encrypted backup found.')
        archive = candidates[-1]
    print('verifying %s (%d bytes)\n' % (archive, archive.stat().st_size))

    scratch = Path(tempfile.mkdtemp(prefix='.verify.', dir=BACKUPS))
    try:
        if identity_file:
            key_path = Path(identity_file)
            supplied = True
        else:
            key_path = scratch / 'identity'
            key_path.write_text(identity_from_openbao() + '\n')
            key_path.chmod(0o400)
            supplied = False
        extract = scratch / 'extract'
        extract.mkdir(mode=0o700)
        decrypt = subprocess.run(['age', '--decrypt', '-i', str(key_path), str(archive)],
                                 stdout=subprocess.PIPE, stderr=subprocess.PIPE)
        check('archive decrypts with the %s identity' % ('supplied' if supplied else 'stored'),
              decrypt.returncode == 0, decrypt.stderr.decode()[:120])
        if decrypt.returncode != 0:
            return 1
        untar = subprocess.run(['tar', '-C', str(extract), '-xf', '-'],
                               input=decrypt.stdout, stderr=subprocess.PIPE)
        check('plaintext is a readable tar archive', untar.returncode == 0,
              untar.stderr.decode()[:120])

        work = next(iter(extract.glob('opt/npv/backups/.work.*')), None)
        check('backup working set present in archive', work is not None)
        if work is None:
            return 1
        manifest = work / 'manifest.txt'
        check('manifest present', manifest.is_file())
        digests = subprocess.run(['sha256sum', '--check', '--status', '-'],
                                 cwd=work,
                                 input='\n'.join(
                                     line.strip() for line in manifest.read_text().splitlines()
                                     if line.startswith('  ') and './' in line).encode(),
                                 stderr=subprocess.PIPE)
        check('every archived member matches its manifest digest', digests.returncode == 0)

        dump = (work / 'mysql.sql')
        check('mysql dump present and non-trivial', dump.is_file() and dump.stat().st_size > 4096,
              '%d bytes' % dump.stat().st_size if dump.is_file() else 'missing')
        dump_text = dump.read_text(errors='replace') if dump.is_file() else ''
        missing = [schema for schema in REQUIRED_SCHEMAS if schema not in dump_text]
        check('all six service schemas appear in the dump', not missing, ','.join(missing))

        bao_member = (work / 'openbao.snap') if (work / 'openbao.snap').is_file() \
            else (work / 'openbao-raft.tar')
        check('openbao state captured', bao_member.is_file(),
              bao_member.name if bao_member.is_file() else 'neither snapshot nor raft copy')
        if bao_member.name == 'openbao.snap' and bao_member.is_file():
            kind = subprocess.run(['file', '--brief', str(bao_member)],
                                  stdout=subprocess.PIPE).stdout.decode().strip()
            check('raft snapshot is a gzip archive', 'gzip' in kind, kind[:60])
        elif bao_member.is_file():
            listing = subprocess.run(['tar', '-tf', str(bao_member)], stdout=subprocess.PIPE)
            check('raft directory copy is a readable tar', listing.returncode == 0)

        result = work / 'elasticsearch-result.json'
        state = json.loads(result.read_text())['snapshot']['state'] if result.is_file() else 'ABSENT'
        check('elasticsearch snapshot reported SUCCESS', state == 'SUCCESS', state)
        check('elasticsearch repository contents included',
              (extract / 'opt/npv/backups/elasticsearch/index.latest').is_file())
        check('uploaded document tree included',
              (extract / 'opt/npv/data/uploads').is_dir())
        check('infrastructure configuration included',
              (extract / 'opt/npv/infrastructure/docker-compose.data.yml').is_file())
        check('no runtime secret material captured in the archive',
              not list(extract.glob('run/npv-secrets/**')))
    finally:
        shutil.rmtree(scratch, ignore_errors=True)

    print('\n%s' % ('restore verification failed: ' + ', '.join(FAILURES) if FAILURES
                    else 'restore verification passed; temporary extraction removed'))
    return 1 if FAILURES else 0


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
