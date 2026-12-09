# PARAAAA-17 — project intelligence consolidation and engineering handover

2026-12-09. Documentation only: **no application source, configuration, test or
build file was changed.** Done at revision `61245d5` on branch `dev`.

## What was discovered

Root knowledge files (all tracked): `MEMORY.md` (10 lines), `ARCHITECTURE.md` (26),
`CODEBASE_MAP.md` (63), `DECISIONS.md` (231), `TASK_STATE.md` (974 lines, 147 KB)
and `HANDOFF.md` (221 lines). `AGENTS.md` carried the operating rules and pointed
at all six. Also: `PUBLICATION.md` (runtime configuration),
`agent-knowledge/OPTIMIZATION_REPORT.md` (PARAAAA-7 tooling audit),
`infra/secrets/README.md`, `docs/deployment/dependency-inventory.md`, 16 documents
in `findings/`, `product-docs/user-feedback.md`, per-module `README`/`HELP` files,
and an empty root `README.md`.

`TASK_STATE.md` and `HANDOFF.md` overlapped almost completely: every `HANDOFF`
entry was a one-paragraph summary of the matching `TASK_STATE` section. `TASK_STATE`
is the richer and more precise of the two.

## What was done

* Relocated with `git mv`, preserving history: `ARCHITECTURE.md`,
  `CODEBASE_MAP.md`, `DECISIONS.md`, `MEMORY.md` → `.agent/`;
  `TASK_STATE.md` → `.agent/tasks/checkpoint-log.md`;
  `HANDOFF.md` → `.agent/tasks/handoff-log.md`. Both archived logs gained an
  ARCHIVED header naming their replacement and saying not to append to them.
* `TASK_STATE.md` was **not valid UTF-8** — one Windows-1252 en-dash byte (0x96)
  at the "3–6 focused engineer-days" estimate, which made the whole file undecodable
  to UTF-8 readers and refused by text-editing tools. Converted that single byte;
  no content changed. Worth knowing if any other legacy file behaves the same way.
* Created `.agent/PROJECT.md` (orientation), `.agent/CHECKOUT.md` (live
  checkpoint), `.agent/HISTORY.md` (consolidated milestones) and
  `.agent/HANDOVER.md` (migration briefing).
* Enriched the four relocated files: `ARCHITECTURE.md` from 26 lines to full
  component boundaries, flows, persistence, auth, secrets, topology and risks;
  `CODEBASE_MAP.md` with verified paths for authorization, review/certificates,
  payments, search, notification, files and both SPAs, plus the test and
  infrastructure locations; `DECISIONS.md` restructured into `D-nnn` identifiers
  with dates and ACTIVE/SUPERSEDED status, wording preserved; `MEMORY.md` from 10
  lines to business rules, error-to-cause pairs, validated procedures, framework
  constraints, conventions, failed approaches and a clearly fenced
  workstation-only section.
* Wrote task notes for the recent work with real unfinished business:
  `PARAAAA-13.md`, `PARAAAA-14.md`, `PARAAAA-15-16.md`, and this file. Earlier
  tasks are covered by `HISTORY.md` plus `checkpoint-log.md`; no note was created
  for a task whose work is closed and uncontested.
* Reconciled `findings/`: most of it is a **superseded October 2026 static audit**
  of commit `64b3a74`, written in an environment that could not build or test
  anything. Rather than edit fourteen documents, a single `findings/README.md`
  records provenance, what is stale, and the handful of items that are still true
  and open. Nothing in `findings/` was deleted or rewritten.
* Rewrote `AGENTS.md` to point at `.agent/` paths and the new orientation
  sequence, generalised the stale rule 12 ("do not modify application
  functionality as part of PARAAAA-7"), and named the documents that are for
  people rather than agent memory.

## Verified during consolidation

* 10 backend directories on disk but only nine are tracked:
  `backend/npv-auth-service/` has **zero files in Git**, so the old audit's "two
  authentication codebases" ambiguity is a dead local directory, not a live
  architectural question.
* `anyRequest().permitAll()` is still present in document, management, search,
  user and cdn security configs, `anyExchange().permitAll()` at the gateway, and
  `@CrossOrigin(origins = "*")` on `UserApi`. npv-file-service is the exception
  (`anyRequest().authenticated()`). No `.github` directory and no Dockerfile under
  `backend/` or `frontend/`, so "no CI, no application container build" still
  holds.
* All VPS infrastructure code and deployment documentation exist **only on branch
  `infrastructure/paraaaa-14`**. `dev` carries just
  `deployment/scripts/provision/audit-host.sh` and
  `docs/deployment/dependency-inventory.md`. This was not stated anywhere in the
  previous memory and is the single easiest thing for the next agent to get wrong.
* Every file path and symbol cited in `.agent/CODEBASE_MAP.md` was checked to
  exist at `61245d5`.

## Unresolved dependency, documented rather than changed

`agent-knowledge/checkpoint-hashes.json` and
`agent-knowledge/resume-verification.json` record SHA-256 hashes of the four
relocated files under their old root names, from a 2026-11-28 PARAAAA-7
verification run. They are **untracked local artefacts** and nothing reads them —
`agent-knowledge/rtk.ps1` does not reference them — so they were left alone as a
dated historical record. `agent-knowledge/OPTIMIZATION_REPORT.md` (tracked)
mentions recovering a marker "from MEMORY.md"; that is a correct statement about a
past run and was likewise left as history.

## Not done

* No application behaviour, test, build or configuration change.
* `README.md` is still a single line. Expanding it is repository documentation for
  people, outside this task's scope.
* `product-docs/*.pdf` remain unextracted; no PDF tooling was available here
  either.
* The `findings/` audit documents were not individually rewritten or reconciled
  statement by statement — only indexed.
