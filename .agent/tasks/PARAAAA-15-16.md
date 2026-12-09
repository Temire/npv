# PARAAAA-15 and PARAAAA-16 — VPS database schema, remote access, privileges

Both **closed done** (PARAAAA-15 on 2026-12-08, PARAAAA-16 on 2026-12-09).
Run-by-run detail is in `.agent/tasks/checkpoint-log.md`. Decisions: D-090 … D-093
in `.agent/DECISIONS.md`. Nothing here changed any application file, and nothing
was pushed by either task beyond the memory commits.

## Starting state

MySQL 8.4.13 in container `npv-data-mysql-1` on the VPS, all six schemas created
by PARAAAA-14 and **all six completely empty** — zero tables. Each schema has a
runtime account `<schema>_rt` and a migration account `<schema>_mig`.

Six of the nine services need a database. cdn-service, npv-file-service and
api-gateway have no datasource, no JPA and no entity at all — verified, not
assumed.

## How the schema was produced

Not by hand-written DDL and not from the migration folders: only npv-user-service
has a working Flyway runner, and document, management and search carry SQL that
nothing executes. Each of the six built services was booted against a fresh empty
local schema until it reported "Started", then its structure and the rows it seeds
at first boot were dumped and transferred.

* **Applied: 30 tables** — authorization 4, user 5, document 7, management 10,
  search 3, notification 1. Column and index MD5 signatures computed identically on
  both sides match for all six schemas, across MySQL 8.0.36 → 8.4.13.
* **Seeded reference data carried deliberately:** 3 roles + `roles_seq`, 2
  subscription types, 2 plans (BASIC PLAN, ONE TIME SEARCH) + 2 cycle mappings,
  `coordinates_seq`, `payment_logs_seq`, `search_payments_seq`, the seven-row
  Flyway history for npv-user-service, and `platform_settings` with
  `support_email=info@pario.ng`. Seeding was verified idempotent by comparing a
  one-boot schema against the many-restart dev schema.
* **Local dev debris deliberately left behind:** `npv_management_service` had
  leftover `document`/`property_asset` tables and `npv_search_service` a renamed
  `issued_search_reports`. Confirmed against the `@Table`/entity sources that
  nothing references them.
* **The four "apply explicitly" SQL files are satisfied by construction** on a
  schema built from current entities and were correctly not run:
  `certificate_of_submission.stamp_key_id` and `one_time_passcode.key_id` already
  exist as nullable varchar(64); `document.document_type` already carries
  `AGENT_AFFIDAVIT` (ordered before `OTHER` rather than appended — harmless, enum
  values are stored by name); and `subscriptions` has no legacy
  `amount`/`subscription_cycle`/`subscription_type` column at all. **Check the
  condition before running them anywhere else.**
* End-to-end proof with the real deployment credentials: the config-tree values the
  services will actually use (`jdbc:mysql://mysql:3306/<schema>`, user
  `<schema>_rt`) log in and see 5/7/10 tables respectively. No credential value was
  printed.

## Remote operator access

Docker **cannot** publish a host port for a container on an internal network: a
`ports:` entry was added, validated, applied, produced no listener, and was
reverted with the compose file restored to its original sha256. Do not retry it.

Instead, systemd unit `npv-mysql-tunnel`: socat on `127.0.0.1:3306` only,
forwarding through `/usr/local/bin/npv-mysql-tunnel-connect`, which resolves the
container IP **per connection** so a container restart cannot leave a stale
target. Enabled and active; survived a container restart with no intervention
(the restart happened to reuse the same IP, so the changed-IP path is by design
rather than observed). Port 3306 is not open to the internet; UFW still allows
22/80/443 only and the data network is still internal.

Verified end to end from the operator's own Windows host over the internet:
`ssh -L 13306` → `127.0.0.1:3306` → MySQL 8.4.13, all six schemas and both seeded
plans visible.

## PARAAAA-16: runtime-account DDL privileges

The request named "the update privilege"; read precisely, the `<schema>_rt`
accounts **already** held SELECT/INSERT/UPDATE/DELETE/EXECUTE, so that was a
no-op. The real gap was "the DDL config on the apps": five of the six DB services
run `spring.jpa.hibernate.ddl-auto=update`, which needs DDL rights.

This is the **opposite** of the PARAAAA-15 recommendation (move `ddl-auto` to
`validate`/`none`). The Board chose to keep the application config and widen the
database account instead (D-093). Do not "fix" `ddl-auto` back.

* **Before, proven rather than assumed:** `CREATE TABLE` as each of the six runtime
  accounts was refused with ERROR 1142; 12/12 pre-change checks behaved as
  expected.
* **Applied:** `GRANT CREATE, ALTER, INDEX, REFERENCES ON <schema>.* TO
  '<schema>_rt'@'%'` for all six schemas, then `FLUSH PRIVILEGES`. The six `*_mig`
  accounts were untouched and re-verified unchanged (full DDL set including DROP).
* Exactly four privileges, mapped to what `ddl-auto=update` emits: CREATE (new
  table or sequence table), ALTER (ADD COLUMN / ADD CONSTRAINT), INDEX (CREATE
  INDEX, ADD UNIQUE), REFERENCES (foreign keys). **DROP and TRUNCATE withheld on
  purpose** — `ddl-auto=update` never drops, so withholding them costs nothing and
  keeps a misconfiguration or a compromised service from destroying data. CREATE
  TEMPORARY TABLES and LOCK TABLES are also not granted; schema update does not use
  them.
* **After: 54/54 checks**, run as each runtime account with the credentials the
  deployed services actually use (read from `/run/npv-secrets/backend/<service>/`
  on the server, never printed): two CREATE TABLEs, ALTER TABLE ADD COLUMN, CREATE
  INDEX, ADD CONSTRAINT FOREIGN KEY and INSERT all succeed; DROP TABLE and TRUNCATE
  still refused.
* Probe tables removed with the admin account and the database proven back to its
  exact PARAAAA-15 baseline: 0 probe tables, counts 4/5/7/10/3/1 = 30, seeded rows
  intact.

## Consequences to carry forward

* Additive entity changes **self-apply** at service start-up. Removals and renames
  do **not**: Hibernate `update` leaves the old column and a rename shows up as a
  second column. Those remain deliberate migrations through `<schema>_mig`.
* npv-user-service is the exception: it declares no `ddl-auto` at all, so with a
  non-embedded datasource Hibernate does no DDL there and its schema comes from
  Flyway. Flyway now has what it needs for additive migrations, but **a future
  migration containing a DROP will fail under the runtime account** and must run
  through `npv_user_service_mig`.
* Security note, recorded not a blocker: this narrows the PARAAAA-14 separation of
  duty. A SQL-injection flaw or a compromised service can now alter schema within
  its own schema, not just read and write rows. Still confined to one schema, still
  cannot drop.

## Artefacts that did not migrate

Both tasks wrote their durable records **outside Git** on the previous Windows
workstation: `~/.npv/vps-mysql-access.md` (operator access steps and the plain
admin password, owner-only ACL — per-service passwords deliberately not copied
into it), `~/.npv/npv-db-baseline-20261208` (the applied SQL baseline, also in
`.local-run/paraaaa-15-db`) and `~/.npv/npv-privileges-20261209` (README plus a
reversible `grant-ddl.sql`). If that machine is gone, the admin password must be
reset through the root/`*_mig` path and the privilege change re-derived from
D-093 above.

## Harness notes (shell-level, cost real time)

`dash` mis-parses a long quoted string that straddles its 8 KiB stdin read
boundary — use `bash -s` for generated scripts and emit long base64 in chunks.
`docker exec -i` inside a script delivered on stdin swallows the rest of that
script; give query helpers `< /dev/null` and keep `-i` only for an explicit file
redirect. An `ssh2` port forward deadlocks behind `execFileSync`; use `spawn`.
