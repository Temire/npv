# Project operating rules

Read MEMORY.md first. Resume interrupted work from TASK_STATE.md and HANDOFF.md.
Search relevant headings in ARCHITECTURE.md, CODEBASE_MAP.md and DECISIONS.md
before investigating known areas; retrieve only the matching sections.

1. Retrieve existing project knowledge before investigating known code.
2. Do not repeat full repository discovery for each task; inspect relevant changes.
3. Prefer semantic symbol navigation with Serena when available, else targeted rg.
4. Compress verbose output using agent-knowledge/rtk.ps1 for supported commands;
   retain errors, exit status and important evidence. Retrieve raw output as needed.
5. Avoid rereading unchanged files within a run.
6. Reuse verified architectural decisions and implementation patterns.
7. Update checkpoints at meaningful milestones and before anticipated interruptions.
8. Resume incomplete work from the last verified checkpoint, not fresh discovery.
9. Never store credentials, secrets, access tokens or raw transcripts in memory.
10. Prefer correctness over compression for critical defects and exact evidence.
11. Use concise progress reports; distinguish estimates from provider token usage.
12. Do not modify application functionality as part of PARAAAA-7.

Preserve unrelated working-tree edits. The six root knowledge files are the single
project memory; do not add transcript ingestion or duplicate memory databases.
The optional token-optimizer skill does not require Headroom installation. Use
explicit local RTK commands, not global hooks or automatic shell rewriting.
