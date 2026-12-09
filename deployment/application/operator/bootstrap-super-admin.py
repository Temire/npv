#!/usr/bin/env python3
"""Create (or reset) the first NPV SUPER_ADMIN on a deployed stack. Run as root:

    sudo python3 deployment/application/operator/bootstrap-super-admin.py

Why this exists: the built-in super-admin seeders use a hard-coded password, so the
user-service one only runs under the `local` profile. A production stack therefore
starts with no admin. Admin login needs two matching records:
  * npv_user_service.admin_users  (role SUPER_ADMIN, bcrypt password, active)
  * npv_authorization_server.users (role_id -> roles.name = SUPER_ADMIN, same bcrypt password)

The script prompts for the email, names and password (hidden, typed twice), hashes the
password with bcrypt, and writes both rows. Re-running it for an existing email resets
that admin's password and role. It also locks the seeded default account
super.admin@email.com in the authorization server (random password, deleted=1),
because the authorization-server seeder creates it in every profile with a public
password.

Database credentials come from the per-service config trees written by
`install.sh secrets` (/run/npv-secrets/backend/<service>). They are passed to the
mysql client on stdin, never on a command line. Nothing secret is printed.
"""
import getpass
import os
import re
import secrets
import subprocess
import sys

import bcrypt

MYSQL_CONTAINER = os.environ.get("NPV_MYSQL_CONTAINER", "npv-data-mysql-1")
TREE = "/run/npv-secrets/backend"
DEFAULT_SEED_EMAIL = "super.admin@email.com"
EMAIL_RE = re.compile(r"^[^@\s]+@[^@\s]+\.[^@\s]+$")


def die(msg):
    print(f"FAIL {msg}", file=sys.stderr)
    sys.exit(1)


def read_tree(service, key):
    path = os.path.join(TREE, service, key)
    try:
        with open(path, encoding="utf-8") as fh:
            return fh.read().strip()
    except OSError:
        die(f"{path} missing; run `install.sh secrets` first")


def db_access(service):
    url = read_tree(service, "spring.datasource.url")
    m = re.search(r"jdbc:mysql://[^/]+/([A-Za-z0-9_]+)", url)
    if not m:
        die(f"cannot read the schema name from {service} spring.datasource.url")
    return (m.group(1), read_tree(service, "spring.datasource.username"),
            read_tree(service, "spring.datasource.password"))


def mysql(access, sql):
    schema, user, password = access
    if "\n" in password:
        die("unexpected multi-line database password")
    # The first stdin line is the password (read by sh, exported as MYSQL_PWD); the rest is SQL.
    cmd = ["docker", "exec", "-i", MYSQL_CONTAINER, "sh", "-c",
           'IFS= read -r MYSQL_PWD; export MYSQL_PWD; exec mysql -N -B -h127.0.0.1 -u"$1" "$2"',
           "sh", user, schema]
    res = subprocess.run(cmd, input=f"{password}\n{sql}\n", capture_output=True, text=True)
    if res.returncode != 0:
        die(f"mysql on {schema}: {res.stderr.strip()[:300]}")
    return res.stdout.strip()


def lit(value):
    """SQL string literal that cannot break out of quoting (hex-encoded UTF-8)."""
    return f"CONVERT(X'{value.encode('utf-8').hex()}' USING utf8mb4)"


def bcrypt_hash(password):
    # Spring's BCryptPasswordEncoder reads $2a$/$2b$ alike; $2a$ matches what it writes.
    return bcrypt.hashpw(password.encode("utf-8"), bcrypt.gensalt(rounds=10)).decode().replace("$2b$", "$2a$", 1)


def ask(prompt, required=True):
    value = input(prompt).strip()
    if required and not value:
        die(f"{prompt.strip(' :')} is required")
    return value


def main():
    if os.geteuid() != 0:
        die("run as root")
    user_db = db_access("npv-user-service")
    auth_db = db_access("npv-authorization-server")

    email = ask("Super-admin email: ").lower()
    if not EMAIL_RE.match(email) or email == DEFAULT_SEED_EMAIL:
        die("enter a real email address (not the public seed address)")
    first = ask("First name: ")
    last = ask("Last name: ")
    password = getpass.getpass("Password (min 12 characters, hidden): ")
    if len(password) < 12:
        die("password must be at least 12 characters")
    if getpass.getpass("Repeat password: ") != password:
        die("passwords do not match")
    hashed = bcrypt_hash(password)
    del password

    role_id = mysql(auth_db, "SELECT id FROM roles WHERE name='SUPER_ADMIN';")
    if not role_id.isdigit():
        die("SUPER_ADMIN role missing in the authorization server (has it started once?)")
    id_type = mysql(auth_db, "SELECT DATA_TYPE FROM information_schema.COLUMNS "
                             "WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='users' AND COLUMN_NAME='id';")
    new_id = {"binary": "UUID_TO_BIN(UUID())", "varbinary": "UUID_TO_BIN(UUID())",
              "char": "UUID()", "varchar": "UUID()"}.get(id_type)
    if not new_id:
        die(f"unexpected users.id column type '{id_type}'")

    full_name = f"{first} {last}"
    mysql(auth_db, f"""
START TRANSACTION;
UPDATE users SET password={lit(hashed)}, role_id={role_id}, deleted=0, full_name={lit(full_name)},
       updated_at=NOW() WHERE email={lit(email)};
INSERT INTO users (id, full_name, email, password, deleted, role_id, created_at, updated_at)
  SELECT {new_id}, {lit(full_name)}, {lit(email)}, {lit(hashed)}, 0, {role_id}, NOW(), NOW()
  FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM users WHERE email={lit(email)});
UPDATE users SET password={lit(bcrypt_hash(secrets.token_urlsafe(32)))}, deleted=1, updated_at=NOW()
  WHERE email={lit(DEFAULT_SEED_EMAIL)};
COMMIT;""")
    print("ok   authorization server: SUPER_ADMIN credential set; default seed account locked")

    mysql(user_db, f"""
START TRANSACTION;
UPDATE admin_users SET password={lit(hashed)}, role='SUPER_ADMIN', active=1, first_name={lit(first)},
       last_name={lit(last)}, modified_by='bootstrap', modified_date=CURDATE() WHERE email={lit(email)};
INSERT INTO admin_users (first_name, last_name, email, password, role, active, created_by, created_date)
  SELECT {lit(first)}, {lit(last)}, {lit(email)}, {lit(hashed)}, 'SUPER_ADMIN', 1, 'bootstrap', CURDATE()
  FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM admin_users WHERE email={lit(email)});
COMMIT;""")
    print("ok   user service: SUPER_ADMIN profile set")

    check_auth = mysql(auth_db, f"SELECT COUNT(*) FROM users u JOIN roles r ON r.id=u.role_id "
                                f"WHERE u.email={lit(email)} AND r.name='SUPER_ADMIN' AND u.deleted=0;")
    check_user = mysql(user_db, f"SELECT COUNT(*) FROM admin_users WHERE email={lit(email)} "
                                f"AND role='SUPER_ADMIN' AND active=1;")
    if check_auth != "1" or check_user != "1":
        die(f"verification failed (auth={check_auth}, user={check_user})")
    print(f"ok   {email} can sign in at https://npv-admin.pario.ng")


if __name__ == "__main__":
    main()
