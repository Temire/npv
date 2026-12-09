# Project operating rules

Project intelligence lives in `.agent/`. Read `.agent/PROJECT.md` then
`.agent/CHECKOUT.md` at the start of every task; during the migration to the
VPS-hosted Paperclip instance also read `.agent/HANDOVER.md` once. Retrieve the
rest only when a task needs it: `.agent/ARCHITECTURE.md`,
`.agent/CODEBASE_MAP.md`, `.agent/DECISIONS.md`, `.agent/MEMORY.md`,
`.agent/HISTORY.md` and `.agent/tasks/`. Do not load them all every run; search
for the relevant heading and retrieve that section.

1. Retrieve existing project knowledge before investigating known code.
2. Do not repeat full repository discovery for each task; inspect relevant changes.
3. Prefer semantic symbol navigation with Serena when available, else targeted rg.
4. Compress verbose output using agent-knowledge/rtk.ps1 for supported commands;
   retain errors, exit status and important evidence. Retrieve raw output as needed.
5. Avoid rereading unchanged files within a run.
6. Reuse verified architectural decisions and implementation patterns.
7. Update `.agent/CHECKOUT.md` at meaningful milestones and before anticipated
   interruptions; write checkpoints incrementally, not only at the end of a run.
8. Resume incomplete work from the last verified checkpoint, not fresh discovery.
9. Never store credentials, secrets, access tokens or raw transcripts in memory.
10. Prefer correctness over compression for critical defects and exact evidence.
11. Use concise progress reports; distinguish estimates from provider token usage.
12. Do not change application functionality as part of a documentation,
    measurement or tooling task.

Preserve unrelated working-tree edits. `.agent/` is the single project memory; do
not add transcript ingestion or a duplicate memory database, and do not keep a
second copy of the same intelligence elsewhere in the tree. Where documentation
conflicts with the implementation, verify the source and correct the
documentation. The optional token-optimizer skill does not require Headroom
installation. Use explicit local RTK commands, not global hooks or automatic
shell rewriting.

`README.md`, `PUBLICATION.md`, `docs/`, `findings/`, `infra/secrets/README.md`,
`product-docs/` and the per-module `README`/`HELP` files are documentation for
people, not agent memory; leave them where they are. Several documents in
`findings/` are a superseded October 2026 audit — read `findings/README.md`
before trusting any of them.
