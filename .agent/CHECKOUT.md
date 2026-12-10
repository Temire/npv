# CHECKOUT — NPV current handoff

Project: Nigerian Property Vault (`4e16c44b-f1e3-4108-ab0e-4ee06bbdfd43`).
Repository: `https://github.com/Temire/npv`; canonical workspace `/home/paperclip/projects/npv`; branch `dev`.
Checkpoint: 2026-12-10, PAR-3 (after PAR-2). Source baseline: `0830bab` before this memory-only change.

## Completed

Landing page and simplified sign-in/registration were already committed in `b1cc1be` and corrected for scope in `1def807`. Current HEAD also includes PAR-3 contrast changes. Local origin/dev equals source HEAD; Pushed to origin/dev.

Rebuilt `npv/npv-web:0830bab` with the supported build.sh from clean local clone `/tmp/par2-release-0830bab`, preserving the previously approved Maps browser configuration. Build succeeded using cached tsc/Vite layers; no unfinished certificate edits entered the image.

Earlier task logs `/tmp/par2-logs/build.log` record tsc/Vite success and lint success (five existing warnings). `/tmp/par2-logs/shot.log` records responsive checks at 1440/820/390px, mobile menu, modal Escape, one h1, all image alt attributes, and zero mobile overflow. Mobile screenshot inspected this run. Fresh Playwright checks then passed using the existing offline package cache: landing/login/signup at 1440/820/390px; no horizontal overflow or page errors; mobile menu; dialog Escape; signed-in root redirect using a mocked session/API. This does not verify real authenticated backend behavior. Evidence: `/tmp/par2-validation/` (temporary).

## Deployed (PAR-2 complete)

2026-12-10: with human approval `999d3734`, ran `NPV_RELEASE=0830bab deployment/application/deploy.sh --no-deps npv-web`. Live customer container `npv-app-npv-web-1` runs `npv/npv-web:0830bab`; admin stays `4f672d0`; backend untouched. Public `/`, `/login`, `/signup`, `/register`, `/dashboard` return 200; live bundle matches container; new login copy present. (Admin later moved to `0830bab` by PAR-3, below.) Re-checked 200 for `/`, `/login`, `/signup` in the closing run. Live browser check not run (no browser binary); browser checks passed on local preview of the same image.

Rollback: `NPV_RELEASE=4f672d0 deployment/application/deploy.sh --no-deps npv-web`.

## Deployed (PAR-3 complete)

Contrast fix `0830bab` (token/component level, both apps; 63 pairs ≥ 4.5:1, 19 failed before). Ratio table: [PAR-3](tasks/PAR-3.md). 2026-12-10, under `.git/par-work.lock`: `NPV_RELEASE=0830bab deployment/application/deploy.sh --no-deps npv-web-admin` (exit 0). `npv-app-npv-web-admin-1` runs `npv/npv-web-admin:0830bab`; `https://npv-admin.pario.ng/` and 127.0.0.1:8481 return 200 with the Admin Portal title and bundle 200. No browser check of admin pages (no browser binary).

Rollback: `NPV_RELEASE=4f672d0 deployment/application/deploy.sh --no-deps npv-web-admin`.

## Git / coordination notes

This checkpoint was pushed from an isolated Paperclip workspace with managed GitHub auth (earlier runs had none). PAR-4 commit `2e00f4f` sits on local `dev` in the shared clone on top of the old PAR-2 memory commits; it does not touch this file, so `git rebase origin/dev` applies cleanly. PAR-4 owns its rebase and push. Shared `.git/par-work.lock` still governs edits/build/deploy in `/home/paperclip/projects/npv`.

## Continuation

PAR-2 and PAR-3 have no remaining work. Next: PAR-4 (rebase `2e00f4f` on origin/dev, push, deploy), then PAR-1 remaining checks.

Prior deployment inventory, fixes, rollback commands and remaining parent-task checks are preserved in [PAR-1 checkpoint](tasks/PAR-1-checkpoint-2026-12-10.md). PAR-1 still depends on PAR-2/3/4; its old closed-state note is historical.
