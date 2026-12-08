# Agent context and token usage audit

Audit date: 2026-11-28. Task: PARAAAA-7. Status: implementation complete except
separate-run persistence verification and effective MCP discovery on continuation.
Application functionality and OpenAI credentials were not changed.

## Effective runtime
- Agent adapter: codex_local. Installed adapter defaults to ACP and persistent
  mode. Current run log explicitly reports acpx.session mode=persistent,
  session 01a22177-6d34-7ea3-8132-b9377f245dd7; Codex CLI 0.156.1.
- Effective CODEX_HOME during this run:
  C:/Users/iremi/AppData/Local/Temp/paperclip-ai-2bda25bb-fb61-4102-8670-876ff3416171-2a3e9c6f-9901-4173-b4ab-b94e90eaac15-9uaUmo/provider
  Skills are under that home/skills, including .system. Its config.toml only
  declared file credential storage; credentials were not opened or modified.
- MCP connections are also injected by Paperclip runtimeMcp, so an empty MCP
  section in that file does not mean no tools. Project Serena configuration is
  in .codex/config.toml; availability and TypeScript symbol retrieval verified in the continuation.
- Trace model: gpt-6-astra, effort=low. Agent adapter had no explicit model/effort
  override. fastMode=false. These settings were preserved.
- Timer heartbeat enabled=false, intervalSec=300, cooldownSec=10,
  wakeOnDemand=true, skipTimerWhenNoActionableWork=true, maxConcurrentRuns=20.
  No timer reduction needed. Review concurrency separately if measured overlap
  causes wasted work; this audit did not demonstrate such waste.
- Installed adapter source keys persistence by company, agent, task and runtime
  fingerprint. Compatible same-task runs can resume; related tasks are separate.
  Changes to model, skills, environment or workspace identity can invalidate reuse.
- Historical task-session API returned Board access required. No historical reuse
  rate or historical repeated-scan claim is made. Current run started without a
  sessionIdBefore. A controlled continuation is required to demonstrate recovery.

## Tools reviewed and installed
Source pins and licenses: tool-versions.json. Review covered manifests, installation
paths, entry points, memory ingestion, transport and runtime configuration. This
was a scoped source/dependency review, not an exhaustive security certification.

| Tool | Outcome and implications |
| --- | --- |
| [RTK](https://github.com/rtk-ai/rtk/tree/v0.15.0) | Installed 0.15.0 Windows x64 in .agent-tools/rtk; MIT. Release ZIP SHA-256 matched GitHub release digest. Rust CLI with bundled SQLite; no inference dependency. Explicit launcher records command names/arguments, so never pass secrets. Current 0.49.0 default includes BUSL engine; not selected. Older release may lack newer fixes; re-review before upgrading. |
| [Token optimizer](https://github.com/HelloWorld668/codex-token-optimizer/tree/dd2129d00fe4580041cd699ab87ac976ec277a4d) | Installed reviewed MIT skill in .agents/skills; text-only, no executable dependencies. Available to skill discovery on a subsequent turn. Headroom not installed: unnecessary additional layer. No global init hooks. |
| [Serena](https://github.com/oraios/serena/tree/46f5dca7a0847be965bee988b4efa3ca14cedb3b) | Installed pinned 2.1.1.dev0 in isolated Python 3.12 venv. GPL-3.0-or-later. pip check passed; exact resolved dependencies recorded. Includes MCP, HTTP/UI packages and Anthropic SDK, but configured stdio, dashboard off, CHAR_COUNT (local), no external inference. Only four read-only navigation tools exposed in verified MCP handshake. TypeScript App symbol retrieval passed. Java startup stalled and was disabled; use targeted rg for Java pending dependency verification. |
| [codex-mem](https://github.com/paahaadi/codex-mem/tree/7b5bfe47f15508b85ee74bacd9a3866e20b3a0db) | Reviewed 0.1.0, MIT, Python >=3.9, no runtime dependencies. Not installed/activated: copies user/assistant/tool content into SQLite without a verified redaction boundary, overlaps requested Markdown memory, defaults to ~/.codex rather than effective home unless explicitly configured. No LLM summary or automatic startup injection in reviewed version. |

Serena downloaded its TypeScript language server locally (bundled TypeScript 5.9.3).
It did not change application package manifests. Windows Python emits a harmless
prefix warning; CLI, dependency check and MCP symbol retrieval still passed.
No additional AI agents, paid services or external inference calls were introduced.

## Persistent knowledge and operating changes
Six concise root knowledge files plus AGENTS.md implement retrieval-first work,
targeted reads, decisions reuse, checkpoints, secret exclusion and correctness
before compression. Existing redesign edits were preserved. .gitignore excludes
local binaries, environments and caches. Native/PARA/codex-mem/Serena memory stores
are not used as competing project knowledge systems.

Skill catalog includes first-task, board, hiring and planning skills that are not
needed for routine implementation. Load them only when relevant; do not repeatedly
read their full bodies. Managed catalog changes could affect chief-of-staff work,
so no blanket removal was made. The most useful immediate reduction is targeted
retrieval and bounded tool output, not changing model quality.

## Measurements
Comparable commands on the same worktree, sequentially: git status versus
rtk git status. output-benchmark.json records 3,896 versus 405 UTF-8 bytes
(89.6% reduction). rtk-benchmark.txt records estimated 956 versus 98 tokens,
858 estimated tokens removed (89.7%). RTK uses ceil(UTF-8 bytes/4), not the
OpenAI tokenizer. No whole-task or billed token savings have been measured.
Compression omits individual paths; use raw status/diff before exact edit reviews.

current-run-usage-snapshot.json contains partial cumulative main and auto-review
session counters, clearly labelled. They are not comparable before/after tasks.
Current run API usageJson was null while running. A full workflow benchmark must
hold task, model, reasoning, initial history/cache and success criteria constant.
Do not subtract this audit's usage from a short continuation to claim savings.

## Separate-run verification
- Run 51218193-721a-4b22-839e-0a1c98b6dba6 recovered marker
  NPV-CONTEXT-20261128-A from MEMORY.md. All four recorded SHA-256 hashes match.
  Evidence: resume-verification.json. No repository rediscovery was needed.
- API sessionIdBefore names the prior session, but startup explicitly rejected
  its runtime identity and started session 01a22189-305f-7030-9f9f-886f380cad66
  in persistent mode. This proves fresh-session file recovery, not conversation
  reuse. The exact changed fingerprint input was not isolated; tool/skill setup
  changed between runs. Do not claim successful same-session reuse.
- Four Serena navigation tools are visible in the actual agent harness.
  get_symbols_overview on frontend/npv-web/src/App.tsx returned App and default.
  TypeScript integration passed; Java remains unverified and disabled.
- The optimizer skill is visible in the continuation skill catalog. RTK git
  status executed successfully again. Prior comparable-output measurements stand.
- One-time monitor fired once and has no next check scheduled. No further wake
  is needed. Keep explicit RTK usage and targeted retrieval; benchmark provider
  usage separately with matched workloads before making token/cost claims.
## Maintenance and rollback
Use agent-knowledge/rtk.ps1 git status; use raw commands for exact evidence.
Serena bootstrap: install pinned commit into .agent-tools/serena/venv, then copy
serena-config.yml to .agent-tools/serena/home/serena_config.yml. Exact dependency
versions are in serena-dependencies.txt. Configuration uses this workspace's
absolute Windows path; update it when relocating. Do not install into ephemeral
CODEX_HOME or run global authentication/hook initializers.
Rollback only task-owned files/configuration; preserve unrelated frontend changes.
Disable/remove the project Serena MCP section before removing its venv. Remove
project token-optimizer skill and RTK launcher/binary if unwanted. Memory files
are ordinary text and can be retained independently of all installed tools.

Official configuration reference:
https://learn.chatgpt.com/docs/config-file/config-advanced
Local runtime source: installed @paperclipai/adapter-utils/dist/acpx-engine/
constants.js and execute.js; adapter-codex-local/dist/server/acp.js.
