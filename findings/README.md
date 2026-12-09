# findings/ — status and provenance

These are engineering audit deliverables, kept in place as historical record.
**Most of them are superseded.** Read this index before quoting any of them.
Current project intelligence is in `.agent/` — start at `.agent/PROJECT.md`.

Index written 2026-12-09 by PARAAAA-17. No audit document was edited; only their
status is recorded here.

## Superseded: the October 2026 static audit

The following were produced from a static review of commit `64b3a74` (and a
re-reconciliation at `2a0952f4`) in **October 2026**, in an environment with no
Java, no Node and no PDF tooling, where no build, test or user journey could be
run. They predate the PARAAAA-9 … PARAAAA-16 delivery entirely.

* `architecture-overview.md`
* `repository-inventory.md`
* `feature-completion-matrix.md`
* `defects-and-gaps.md`
* `build-test-assessment.md`
* `deployment-readiness.md`
* `security-and-operational-risks.md`
* `handover-readiness.md`
* `implementation-plan.md`
* `mvp-requirements-matrix.md`
* `mvp-implementation-backlog.md`
* `mvp-progress-report.md`
* `ui-ux-audit.md`
* `ui-ux-delivery-direction.md`

Specifically stale in them, and corrected in `.agent/`:

* They describe a Windows path `D:\Workspaces\paperclip_projects\npv`, a `main`
  branch snapshot, and `findings/` as untracked. All three are wrong now.
* They count **ten** backend components including `npv-auth-service`. There are
  **nine** published services; `backend/npv-auth-service/` exists on disk but is
  untracked and unpublished. The "two authentication codebases" ambiguity is
  therefore a dead directory to delete, not a live architectural question.
* They describe the frontend as a single app. There are two:
  `frontend/npv-web` and `frontend/npv-web-admin`.
* "No tests / four test source files / build health unverified" is obsolete: 268
  backend tests are green, both SPAs pass `tsc` and production builds, and
  extensive live verification is recorded in `.agent/tasks/checkpoint-log.md`.
* Most capability rows marked "verify" have since been implemented and verified:
  submission minimum evidence, review/approval/resubmission, certificates and
  public verification, paid search and reports, subscriptions and refunds, email
  and OTP, file preview and maps, bounded sessions.
* "No deployment process established" has been overtaken by PARAAAA-14: see
  branch `infrastructure/paraaaa-14`.

Still accurate and still open — these are the parts worth carrying forward, and
they are restated with current detail in `.agent/ARCHITECTURE.md` and
`.agent/HANDOVER.md`:

* The Spring Security chains in document, management, search, user, cdn and the
  gateway still end in `permitAll()`. Authorization is really enforced by
  in-service JWT filters and explicit owner/role checks, and live regressions did
  observe correct 401/403 refusals — but the perimeter is permissive by
  configuration.
* `UserApi` still declares `@CrossOrigin(origins = "*")`; the gateway's CORS
  `allowedOrigins` is `*`.
* Java 17 and 21 are still mixed across nine independent builds.
* There is still no CI workflow, no application Dockerfile and no automated
  deployment or rollback.
* The client-reported cross-subscriber visibility and open-admin-portal issues
  were never independently reproduced.
* The product-decision lists (visibility policy, roles, retention, pricing,
  brand) remain largely open; `.agent/DECISIONS.md` records which have since been
  answered by the Board.

## Current

* `secrets-externalization-audit.md` — 2026-12-06. The audit that produced the
  PARAAAA-13 secrets work. Its findings are implemented through phase 4; its five
  Board decisions at the end are still open. Read `.agent/tasks/PARAAAA-13.md`
  alongside it.
## Partly superseded

* `dev-product-code-priority-audit.md` — 2026-11-20, also at commit `64b3a74`,
  product code only (QA, tests, builds and operational readiness explicitly out
  of scope). Later than the October audit but still before the PARAAAA-9 …
  PARAAAA-12 delivery, so treat its priority list as a snapshot and check each
  item against `.agent/HISTORY.md` before acting on it. Not individually
  reconciled by PARAAAA-17.
