# CHECKOUT — NPV current handoff

Project: Nigerian Property Vault (`4e16c44b-f1e3-4108-ab0e-4ee06bbdfd43`).
Repository: `https://github.com/Temire/npv`; canonical workspace `/home/paperclip/projects/npv`; branch `dev`.
Checkpoint: 2026-12-10, PAR-1 closed (after PAR-2, PAR-3, PAR-4). Source baseline: `26b2a72` (brand config); later commits are memory-only.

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

## Deployed (PAR-4 complete)

Certificate of submission PDF (`acf3c9d`, PAR-4 commit rebased from `2e00f4f` onto `862a30c`; decision D-101 in DECISIONS.md). New endpoint `GET /api/v1/property/certificate/pdf/property/{propertyId}` (owner/admin); the stamp code, `/certificate/content/...` and `/certificate/verify/{no}` are unchanged.
Tests before push: document-service full `mvn -B test` 76 run, 0 failures (includes CertificatePdfRendererTest, CertificateContentServiceTest, PropertyApiAuthorizationTest). npv-web `tsc --noEmit` 0 errors; lint 0 errors, 5 warnings (pre-existing, untouched files). Ran in docker maven:3.9-temurin-21 / node:20-alpine.
2026-12-10, under `.git/par-work.lock`: `build.sh npv-document-service npv-web`, then `NPV_RELEASE=acf3c9d deploy.sh --no-deps npv-document-service npv-web` (exit 0); only those two containers were recreated. The service started in 69s with no errors. Live: `https://npv.pario.ng/verify-certificate` 200; verify API returns 404 for an unknown number (unchanged); the PDF route returns 401 without auth. Not verified live: an authenticated PDF download (no test account credentials in this run). The rendered output is covered by the unit tests.

Brand name: CTO confirmed "My Property Vault" (comment 366a606d). `26b2a72` adds `NPV_CERTIFICATE_BRAND_NAME: My Property Vault` to the npv-document-service env in `deployment/application/docker-compose.yml`; no rebuild. 2026-12-10, under the lock: `NPV_RELEASE=acf3c9d deploy.sh --no-deps npv-document-service` (exit 0), started in 31s with no errors; `printenv` in the container shows the value. Live: `/verify-certificate` 200; `https://npv-api.pario.ng/.../certificate/pdf/property/1` 401 without auth (on npv.pario.ng that path returns the SPA's index.html, not the API). Brand rollback: remove that line and redeploy the same release.

Rollback: `NPV_RELEASE=42ca800 deployment/application/deploy.sh --no-deps npv-document-service` and `NPV_RELEASE=0830bab deployment/application/deploy.sh --no-deps npv-web`.

## Git / coordination notes

Pushes use `git push https://github.com/Temire/npv.git dev:dev` (managed HTTPS auth). The `github-npv` SSH remote fails in agent runs because the runtime sets `GIT_SSH_COMMAND=ssh -F /dev/null ...`; don't work around that. Shared `.git/par-work.lock` still governs edits/build/deploy in `/home/paperclip/projects/npv`.

## Continuation

2026-12-10: CTO answered the final PAR-1 browser check (interaction d9a18dea): landing page and a generated Certificate of Submission PDF both look right. PAR-1 closed done. No code or deployment change in the closing run; live versions unchanged (npv-web and npv-document-service `acf3c9d`, npv-web-admin `0830bab`; others per the PAR-1 checkpoint).

Open follow-ups (not blocking, suggest new issues): legal review of certificate wording (D-101); a paid search request with real app credentials (search to Elasticsearch proven only by clean startup).

Prior deployment inventory, fixes and rollback commands: [PAR-1 checkpoint](tasks/PAR-1-checkpoint-2026-12-10.md).
