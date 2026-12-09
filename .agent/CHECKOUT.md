# CHECKOUT — live execution checkpoint

Last checkpoint: 2026-12-09, PARAAAA-17. This is the current state, not a history;
history is `.agent/HISTORY.md` and `.agent/tasks/checkpoint-log.md`.

## Repository and revision

* Repository `https://github.com/Temire/npv.git`, branch **dev**.
* The tip of `dev` is a documentation commit from PARAAAA-17; read the real value
  with `git rev-parse HEAD` rather than trusting a hash written here. The last
  revision at which **application source** was verified is **61245d5** ("Record
  PARAAAA-16…"); every commit after it is documentation only.
* Publication verified 2026-12-09: `origin/dev` and local `dev` are identical
  (`git rev-list --left-right --count origin/dev...HEAD` → `0 0`) and the
  canonical `.agent/` tree is present on the remote branch. Nothing is pending
  publication.
* **All VPS infrastructure code and deployment docs live only on branch
  `infrastructure/paraaaa-14`** (`eb2a26e`, pushed). `dev` has just
  `deployment/scripts/provision/audit-host.sh` and
  `docs/deployment/dependency-inventory.md`. Check that branch out separately for
  any server work; do not re-create those scripts on dev.
* `main` is PR merge commits only (#6/#7/#8). **PR #9** (dev → main, head
  `e074169`, clean) is open and merging it is a Board action, not an agent action.
* Working tree at this checkpoint: only `.idea/compiler.xml` and
  `.idea/encodings.xml` modified — IDE state, unrelated, deliberately preserved
  and git-ignored going forward. No uncommitted application source changes.

## Task state

* Last completed: **PARAAAA-16** (2026-12-09) — granted CREATE/ALTER/INDEX/
  REFERENCES to the six VPS MySQL runtime accounts; 54/54 post-change checks;
  DROP and TRUNCATE deliberately withheld. **PARAAAA-15 closed done.**
* Current: **PARAAAA-17** — consolidate project intelligence into `.agent/` and
  hand over to the VPS-hosted agent. Documentation only.
* Closed earlier: PARAAAA-9/-10/-11/-12 (application delivery, Board visual
  acceptance 2026-12-05), PARAAAA-13 (secrets phases 1–4, pushed as `e074169`),
  PARAAAA-14 (VPS infrastructure, pushed to its own branch).

## Deployment status

* VPS Ubuntu 24.04 at `npv.pario.ng` / `npv-admin.pario.ng` /
  `npv-api.pario.ng`: nginx + TLS on all three (503 maintenance page by design),
  firewall 22/80/443 only, Docker, OpenBao (sealed on reboot, operator unseals),
  MySQL with all 30 tables and seed rows applied, Elasticsearch green, nightly
  encrypted backups with a verified restore.
* **The application is not deployed.** No service JAR and no built frontend runs
  on the VPS. That is the single largest piece of outstanding work.

## Known blockers and open items

1. Application deployment to the VPS is unstarted and in no task.
2. The two OpenBao layouts are unreconciled: local dev uses mount `npv` with
   `shared/...` paths and `infra/secrets/materialize.ps1`; the VPS uses mount
   `secret/` with `npv/staging/...` and
   `deployment/scripts/secrets/service-configtree.py`. In no task.
3. Offsite backups deferred by the Board — archives and their age decryption key
   both sit on the VPS.
4. Secrets phase 5 (dynamic database credentials) deliberately not started.
5. PR #9 to main awaits the Board.
6. Local-host-only blocker, irrelevant after migration: Docker Desktop's
   `com.docker.service` needs operator elevation on the Windows workstation.

## Recent verification

Carried forward, not re-run by PARAAAA-17: 268 backend tests green across the
eight secret-bearing modules; 45 live phase-4 key-rotation checks; 54/54 MySQL
privilege checks; 17/17 OpenBao identity and 14/14 restore checks; 80 visual
comparisons accepted by the Board. Exact counts, dates and scope limits are in
`.agent/tasks/checkpoint-log.md`; do not restate them as fresh results.

PARAAAA-17 itself verified: the relocated `.agent/` tree, updated references, and
a secret-pattern scan over its own commit.

## Immediate next actions, in priority order

1. Confirm the environment: working directory, `git status`, branch, revision.
   The previous agent ran on Windows; every absolute path in `.agent/MEMORY.md`
   marked *workstation-only* will not exist on the VPS.
2. Read `.agent/HANDOVER.md` once, in full, before picking up work.
3. Deploy the application to the VPS: reconcile the two OpenBao layouts, provide
   the 15 secrets through the config tree, apply the two migrations, build and
   ship the nine services and two SPAs behind the existing nginx. See
   `.agent/tasks/PARAAAA-14.md` and `.agent/tasks/PARAAAA-15-16.md`.
4. Then the prioritised backlog in `.agent/HANDOVER.md` — authorization posture
   first.

## Checkpoint maintenance

Update this file after a milestone, before a long or interruptible operation, on
a blocker, on discovering important knowledge, before switching projects, before
ending incomplete work, when nearing a context limit, and at completion. Write
incrementally; the project must stay recoverable after an abrupt stop. Record
durable knowledge in `.agent/MEMORY.md`, decisions in `.agent/DECISIONS.md`, and
finished milestones in `.agent/HISTORY.md`.
