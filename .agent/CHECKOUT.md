# CHECKOUT — NPV current handoff

Project: Nigerian Property Vault (`4e16c44b-f1e3-4108-ab0e-4ee06bbdfd43`).
Repository: `https://github.com/Temire/npv`; canonical workspace `/home/paperclip/projects/npv`; branch `dev`.
Checkpoint: 2026-12-10, PAR-2. Source baseline: `0830bab` before this memory-only change.

## Completed

Landing page and simplified sign-in/registration were already committed in `b1cc1be` and corrected for scope in `1def807`. Current HEAD also includes PAR-3 contrast changes. Local origin/dev equals source HEAD; remote authentication is not yet verified in this run.

Rebuilt `npv/npv-web:0830bab` with the supported build.sh from clean local clone `/tmp/par2-release-0830bab`, preserving the previously approved Maps browser configuration. Build succeeded using cached tsc/Vite layers; no unfinished certificate edits entered the image.

Earlier task logs `/tmp/par2-logs/build.log` record tsc/Vite success and lint success (five existing warnings). `/tmp/par2-logs/shot.log` records responsive checks at 1440/820/390px, mobile menu, modal Escape, one h1, all image alt attributes, and zero mobile overflow. Mobile screenshot inspected this run. Fresh Playwright checks then passed using the existing offline package cache: landing/login/signup at 1440/820/390px; no horizontal overflow or page errors; mobile menu; dialog Escape; signed-in root redirect using a mocked session/API. This does not verify real authenticated backend behavior. Evidence: `/tmp/par2-validation/` (temporary).

## Deployment blocked

Live customer and admin remain `4f672d0`. Automatic approval review rejected the customer deployment: it requires direct user authorization rather than the quoted issue instructions. No production service was changed. Automatic approval review also rejected publishing these checkpoint files to GitHub without direct user authorization. Local HTTP smoke test returned 200. Request explicit approval to push checkpoint files to `https://github.com/Temire/npv` branch `dev` and replace only the customer frontend with `0830bab`, then run `NPV_RELEASE=0830bab deployment/application/deploy.sh --no-deps npv-web`, check public routes and bundle, and complete PAR-2.

Rollback: `NPV_RELEASE=4f672d0 deployment/application/deploy.sh --no-deps npv-web`.

## Preserved unrelated edits

PAR-4 work remains dirty: `.agent/DECISIONS.md`; document-service pom.xml, PropertyApi.java, CertificateContentService.java, application.yml and their tests; new CertificatePdfRenderer.java, certificate resources and renderer test; npv-web package files, removed certificate image/components, components/index.ts, view-asset.tsx and services/property.ts. Exact inventory: `git status --short`. Do not stage these into PAR-2.

## Continuation

Pending human confirmation `999d3734-edac-4838-98cd-0675fc89fdfa` on PAR-2 covers push and deployment. The Git launcher reports no managed GitHub identity; no push was attempted after rejection. Obtain the saved deployment decision; verify GitHub write access for checkpoint push; deploy only after authorization; smoke-test live site; update this checkpoint and task status. Shared `.git/par-work.lock` must be held during changes/build/deploy. Temporary clone contains committed source only; canonical memory is here.

Prior deployment inventory, fixes, rollback commands and remaining parent-task checks are preserved in [PAR-1 checkpoint](tasks/PAR-1-checkpoint-2026-12-10.md). PAR-1 still depends on PAR-2/3/4; its old closed-state note is historical.
