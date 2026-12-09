#!/usr/bin/env python3
"""Remove a customer login left behind by a failed sign-up. Run as root:

    sudo python3 /home/paperclip/projects/npv/deployment/application/operator/remove-orphan-signup.py

Why this exists: before the PAR-1 fix, user-service created the authorization-server
login first and its own `users` row second. When the second insert failed (the
`gender` column was VARCHAR(5), too short for "Female"), the login stayed behind, so
every retry with that email was rejected as a duplicate.

The script asks for the email and deletes the authorization-server login only when it
is an orphan: role USER, and no row with that email in user-service `users` or
`admin_users`. Admin logins and complete accounts are never touched. Any pending
password-recovery challenge for the email is removed with it. Credentials and helpers
come from bootstrap-super-admin.py; nothing secret is printed.
"""
import importlib.util
import os

_spec = importlib.util.spec_from_file_location(
    "bootstrap", os.path.join(os.path.dirname(os.path.abspath(__file__)), "bootstrap-super-admin.py"))
b = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(b)


def main():
    if os.geteuid() != 0:
        b.die("run as root (the service config trees are root-only)")
    email = b.ask("Email of the failed sign-up: ").lower()
    if not b.EMAIL_RE.match(email):
        b.die("that does not look like an email address")
    auth_db = b.db_access("npv-authorization-server")
    user_db = b.db_access("npv-user-service")

    profiles = b.mysql(user_db, f"SELECT (SELECT COUNT(*) FROM users WHERE LOWER(email)={b.lit(email)})"
                                f" + (SELECT COUNT(*) FROM admin_users WHERE LOWER(email)={b.lit(email)});")
    if profiles != "0":
        b.die("user service has a profile for this email; it is not an orphan, nothing changed")
    login = b.mysql(auth_db, f"SELECT r.name FROM users u JOIN roles r ON r.id=u.role_id "
                             f"WHERE LOWER(u.email)={b.lit(email)};")
    if not login:
        print("ok   no login for this email in the authorization server; nothing to remove")
        return
    if login != "USER":
        b.die(f"the login has role {login}, not USER; refusing to remove it")

    b.mysql(auth_db, f"""START TRANSACTION;
DELETE FROM password_recovery WHERE LOWER(email)={b.lit(email)};
DELETE FROM users WHERE LOWER(email)={b.lit(email)} AND role_id=(SELECT id FROM roles WHERE name='USER');
COMMIT;""")
    left = b.mysql(auth_db, f"SELECT COUNT(*) FROM users WHERE LOWER(email)={b.lit(email)};")
    if left != "0":
        b.die("verification failed: the login is still present")
    print(f"ok   orphaned login removed; {email} can sign up again at https://npv.pario.ng")


if __name__ == "__main__":
    main()
