# Archived handoff-note log

ARCHIVED RETAINED DETAIL. This was the root `HANDOFF.md` log: one short
wake-to-wake handoff note per run, PARAAAA-8 through PARAAAA-16. Every entry is a
summary of the matching section of `.agent/tasks/checkpoint-log.md`, so prefer
that file for detail and `.agent/HANDOVER.md` for the current briefing.
Many early entries are stale by design (pending interaction ids, "PR #8 open",
"active task PARAAAA-10"); treat only the last entries as near-current and verify
anything load-bearing. Do not append to this file.

# Handoff

Read MEMORY.md then TASK_STATE.md. Active task is PARAAAA-10; PARAAAA-9 is closed
done (2026-12-02) with its remaining work handed over — see the last entry below.
Retain PARAAAA-6 source comment history on its original issue; do not copy secrets
or raw transcripts to project memory. Current acceptance gates are in TASK_STATE.md.
Already completed completion/photo edits and screenshots must be reused.
Service launch scripts were invoked on 2026-11-28; inspect ports/logs before relaunch.
PARAAAA-7 tooling remains complete; its audit is agent-knowledge/OPTIMIZATION_REPORT.md.
Use explicit agent-knowledge/rtk.ps1; preserve unrelated work and authentication.

Latest verified checkpoint: document-row correction applied; document fixture audit passes at desktop/mobile. See TASK_STATE.md and .local-run/customer-build.log for build evidence.

Recovery approval applied: active checkout restored and bounded monitor confirmed for 2026-11-28 10:23:58 UTC. Continue the existing verification checkpoint; do not repeat the approval question.

Latest checkpoint (44faed80): admin build passes; customer profile lint/type fixes verified with targeted ESLint, tsc and desktop/mobile fixtures. Customer full lint now 56/13. Elasticsearch green but authenticated integration remains unverified. Resume remaining parity/lint from TASK_STATE.md.

Latest checkpoint (85d060f8): customer lint reduced to 35 errors/13 warnings; nine edited files pass targeted ESLint, customer TypeScript and diff whitespace checks pass. Resume remaining input/data-portal lint and parity/integration verification; retain Board gate.

Latest checkpoint (c1301222): five input/data-portal files verified; customer lint 18 errors/13 warnings. Continue remaining lint then parity/integration; preserve Board gate.

Recovery a29bf46b: pending control-plane repair interaction 51d5682c-e1c7-4116-855b-af71df357e70. Resume c1301222 after resolution; existing recovery approval and Board acceptance gate preserved.
`nLatest checkpoint 95f70fea: both TypeScript checks and lint scripts pass (customer 0/7, admin 0/0). Full visual capture underway; continue without recovery scheduling per Board direction. Board acceptance before PR/merge remains.

Latest checkpoint 92c717dd: decision tests pass; layout fixes and refreshed fixture audit underway. See TASK_STATE.md. Board gate retained.

Latest checkpoint fba27761: subscription wiring and four backend tests complete; auth JAR rebuild underway to restore role-bearing tokens. See latest TASK_STATE.md section; full completion not claimed.

Latest verified waiting checkpoint: interaction de865a9b-8de7-4be6-8907-8b5fad0a5954 pending for admin role reconciliation and support/preferences. All current subscription tests/build pass; data portal desktop/mobile overflow fixed. Read latest TASK_STATE.md section. Do not claim full parity or live payment completion.

PARAAAA-9 latest checkpoint: payload changes and admin wiring fixes verified; see final TASK_STATE.md section. Current task carries all prior acceptance gates. Test counts: 39 backend, six fixture interactions, ten desktop/mobile captures; both builds/admin lint pass. Live-account credential metadata read was denied by automatic approval review; do not bypass via source comments or alternate secret paths. Await the current issue's credential-access decision before live regression. Board visual acceptance remains separate and outstanding.

Scope clarification 344799e8: inherited redesign and functional completion remains primary. Pending access interaction and separate Board acceptance gate unchanged; see TASK_STATE.md.

Latest: admin approval bearer forwarding fixed; 22 document tests pass and rebuilt service restarted. See latest TASK_STATE.md. Live-account verification and Board acceptance remain outstanding.

Latest 2026-12-01: services restored; frontend HTTP 200 and gateway UP. Test credentials still unbound; pending interaction 23b21db6-4c79-4c9c-87e4-bc79a5c11e56. See TASK_STATE.md latest checkpoint. Existing approval remains valid; Board acceptance outstanding.

Latest 711a811d: prepared missing bindings for the already supplied credentials; two server-generated Confirm secret binding cards pending on PARAAAA-9. See TASK_STATE.md. Do not ask for passwords again.

Latest 29c9a50b: customer binding accepted but failed HTTP 409; sources still pending, no secrets granted. Repair question 94962fba-3bf5-4c9d-8687-80e19c829a44 saved; in_review. See TASK_STATE.md. Do not repeat the failed card or request passwords.

Latest 10b656c6: both binding approvals accepted but execution failed HTTP 409. Existing repair interaction 94962fba remains pending. Metadata recheck blocked by automatic review; no bypass. See TASK_STATE.md.

Latest 5140f012: 68 fresh fixture captures pass stricter audit checks; admin property-review header refined and checks/build pass. Report is in uploaded archive; separate document write failed. See TASK_STATE.md. Existing credential repair wait and completion gates retained.

Latest 2026-12-02 (PARAAAA-10): npv-notification-service now owns OTP issuance and
verification plus HTML email delivery; npv-user-service is bound to it instead of
motp.pythonanywhere.com. 70 backend tests pass and the live issue/verify loop was
verified against a local SMTP sink. See the final TASK_STATE.md section and
.local-run/notification/README.md. Real delivery is blocked by a rejected SMTP
password (535) that also needs rotating out of application.yml; do not probe or
request credential values. The legacy CHANGE_PASSWORD branch is deliberately
unchanged and still needs a Board decision. Board visual acceptance before
PR/merge is unchanged.

Latest 2026-12-02 (PARAAAA-10 live mail): the SMTP blocker is cleared. Board
supplied mailbox credentials and transport mail.pario.ng:587, so application.yml
moved from 465 implicit TLS to 587 STARTTLS and the mail identity is now
info@pario.ng. Real delivery is proven end to end: 23 tests pass, SMTP AUTH
returns 235, and the OTP plus /send-email messages were confirmed in the live
inbox over IMAPS as multipart HTML + plain text, with the mailbox code verifying
once and failing on reuse. Evidence .local-run/notification/live-delivery.md.
Do not re-probe credentials; do not restate the 535 blocker as current. Move the
password to NPV_MAIL_PASSWORD before deploy. support@pario.ng stays the separate
admin-configurable support destination. The legacy CHANGE_PASSWORD branch and the
missing notification auth filter remain open Board decisions.

Latest ccfc7258: all 40 templates reviewed with paired desktop/mobile evidence and current source. Report template-review saved on PARAAAA-9. Newly confirmed no-op password/recovery handlers, admin profile-save gap and unused customer fallback take priority. See TASK_STATE.md latest checkpoint and .local-run/template-review/README.md. No application edits; live-access repair and Board gate unchanged.

Latest e1a52ebb 2026-12-02: recovery/support work recovered and tested; Data portal response/filter/paging bugs fixed. 58 backend tests and 17 browser fixtures pass; builds/lint pass (five customer warnings). See latest TASK_STATE.md and .local-run/wiring-review.md. Prior provisioning repair still pending; full live regression/Board gate remain. Report upload was rejected by auto-review; local artifact available.
Current disposition: PARAAAA-10 in_review; report-publication permission card d696b01d-9130-4cb8-bb53-8b10d724b3e9 pending/wake_assignee. Report itself remains local after upload rejection. See TASK_STATE.md.

Latest f99aa3d8 2026-12-02: PARAAAA-9 marked done per Board instruction and all its
remaining work handed to PARAAAA-10. The handover is PARAAAA-9 document `handover`
and is duplicated on PARAAAA-10 as a comment plus document `handover-from-paraaaa-9`;
read it before resuming. Payload streamlining and the admin approval bearer fix are
complete. Still open: live authenticated regression (test-account bindings still fail
HTTP 409 — raise a fresh request on PARAAAA-10, do not re-request passwords or probe
secret metadata), admin list/table and property/registration/Choose Plan layout
parity, upgrade/cancellation decision, payment verification, Elasticsearch readiness,
and Board visual acceptance before any PR/merge. The template-review P1 "handlers only
console.log" findings are stale; those forms are wired and were re-verified.

Latest be4f0415: handover reconciled; fresh provisioning/product-scope card bea83152-d833-4009-8be3-b468de87c8be pending on PARAAAA-10. Admin list filters/auto-height already exist with nine saved fixture checks; mobile actions still require horizontal scrolling. See TASK_STATE.md latest section. Publication card and Board acceptance gate retained.

Latest e32dde25: payment direction recorded; subscription provider-response checks fixed, 9 targeted tests pass. Card 48fef8eb-bcdd-4477-a9ed-5de4cfd4fa9c pending for precise access diagnostics and billing/testing choices. Old publication card expired; no upload approval. See TASK_STATE.md. Redesign/live regression/Board gate remain open.

Latest PARAAAA-11 takeover (25f2c94d): cancellation UI wired and fixture-verified; 15 management tests pass. See final TASK_STATE.md checkpoint. Other agent is error, pause requires Board. Existing-credential source lookup was rejected by auto-review; no workaround. Upgrade/refund UI and search entitlement integration remain incomplete. Board gate unchanged.

Latest 2026-12-03: active task PARAAAA-11. Failed refund attempts now block replacement; 16 management tests pass. Approved credential retrieval/other-agent stop answers applied. See final TASK_STATE.md entry for remaining work; Board visual acceptance gate retained.

Latest 2554dc66: subscription-row locking and durable pre-provider refund dispatch added; 19 management tests pass. See final TASK_STATE.md entry. Reconciliation/upgrade/entitlements/sandbox/live regression/layout parity remain. Board continuation dialog requested; no PR/merge.

Latest 8e431692: reference-based refund recovery and numeric/object provider parsing implemented; 24 management tests, admin TypeScript/targeted lint and exact touched-file diff check pass. See final TASK_STATE.md checkpoint. Upgrade UI already exists; validate it. Database/schema, browser, sandbox/live regression, entitlements and layout/Board gates remain.

Latest 8eb8628b: upgrade regression now 28 passing management tests and fresh browser fixture pass. Five-slice closeout checklist saved on PARAAAA-11; see final TASK_STATE.md. Payment DB/sandbox, entitlement integration, authenticated regression and visual readiness remain; Board gate unchanged.

Latest b4b5f60b: resumed interrupted regression; refund request JSON fix and stricter live assertion, 46 targeted management tests and package pass. See final TASK_STATE.md checkpoint. Runtime restoration and document package underway; Board gate unchanged.

Latest b4b5f60b live milestone: 56/56 API checks pass with dev-signed tokens, 23 document tests/package pass, additive affidavit enum migration applied. Nine backends/two frontends restored. Targeted visual audit in progress; see TASK_STATE.md for remaining evidence limits.

Final verified b4b5f60b checkpoint: 56 live API checks, 46 targeted management tests, 23 document tests, both frontend builds and 18 targeted visual captures pass. See TASK_STATE.md and updated Paperclip closeout-checklist for exact remaining gates. No Board acceptance, PR or merge.

Latest a41976f4: actual-account logins and roles, 61 gateway checks, 13 live browser checks pass. File/CDN runtime repaired and file access-denied mapping corrected; upload rerun pending. See TASK_STATE.md final checkpoint. Board visual gate remains.

Latest a41976f4 follow-up: upload 7/7 and disposable password/recovery 14/14 pass; cleanup and normal notification restart verified. Customer/admin lint passes. Two product decisions pending in interaction 06a02d66; capture refresh underway. See TASK_STATE.md.

Latest 2026-12-03 (answered card 06a02d66): approval now publishes approved+consented properties to the search index after commit; consent withdrawal and deletion remove them; admin rebuild endpoint added. Paid and free search take an optional certificate number, matched exactly on certificateNo.keyword. Search 23 tests, document 30 tests pass. Index service token is a dev default in application.yml - set NPV_INDEX_TOKEN before deploy. Remaining: certificate content per product-docs spec, portal certificate-number filter UI, visual capture refresh, Board review package. Board visual acceptance before PR/merge.

Latest 2026-12-03 certificate slice: certificate of submission content composed server-side (statement, unique title id, documents submitted, signatory, HMAC stamp code) with GET /property/certificate/content/property/{id}; public verify takes ?code= and reports stampVerified. Customer certificate print has the specified second page with a dependency-free Code 39 barcode. Portal paid search has a certificate-number filter. Document 39 tests, search 23 tests, customer tsc/lint/build pass. Remaining: live verification on running services, refreshed captures, Board review package.

Latest 2026-12-03 live: 27/27 checks pass in .local-run/live-approval-index.cjs against running services and real Elasticsearch - certificate content, stamp verification, consent publish/withdraw, exact certificate-number filter, index authorization. Fixed certificate naming the uploader relationship instead of their name (document 40 tests). Search/document jars rebuilt and restarted. Remaining: refreshed visual captures and Board review package.

Latest 2026-12-03: added the public /verify-certificate page the barcode points at (previously a dead link), verified through the gateway unauthenticated. Fixed admin subscriptions white-screen on a non-page refunds payload. Hardened the visual audit (tab waits, query-string routes, scaled certificate capture, new fixtures/captures). Management 49 tests pass. DECISIONS.md and CODEBASE_MAP.md updated. Review package and closeout update drafted in .local-run/.

PAUSED 2026-12-04 by Board instruction ("pause here to continue later on board comment"). Do not start new work until the next Board comment on PARAAAA-11; read the final TASK_STATE.md section first. State at the pause: the live rejection/resubmission lifecycle slice is DONE (46/46, .local-run/paraaaa-11-lifecycle-live.json) and the document-service not-found/forbidden status mapping is in place with 42 document tests passing and the rebuilt JAR running. Probe property 11 left by the interrupted run was deleted and verified gone (.local-run/paraaaa-11-pause-cleanup.json, 7/7, index back to 1). Exact resume point: the admin property-review screen still enables approve/reject/request-correction on a property that can no longer be reviewed; then reference-by-reference visual parity and the Board review package. Fresh shells need $env:JAVA_HOME = 'C:\Program Files\Java\jdk-21' and 'C:\Program Files\Apache\Maven\bin\mvn.cmd' (the document-service mvnw wrapper is incomplete). Board visual acceptance before any PR or merge is unchanged; none opened.

Latest 2026-12-04: the payment sandbox gate is closed. 51/51 live checks in .local-run/live-subscription-sandbox.cjs cover purchase, immediate upgrade with allowance credit, cancellation refund, real Paystack test-mode refund dispatch, lost-response recovery and offline admin refunds. Found and fixed admin plan creation failing HTTP 500 on the real database (legacy NOT NULL subscriptions.amount); migration V20261204080000 must be applied explicitly to other management databases. Remaining: live rejection/resubmission lifecycle, reference-by-reference visual parity, Board review package.

Latest 2026-12-04 (PARAAAA-12): the paused PARAAAA-11 handover is finished to the Board gate. The admin review-state guard is closed and fixture-proven (12/12). The reference-by-reference parity pass covered all 40 templates at both widths (80 comparisons, none unpaired) and turned up six real UI defects, all fixed and re-verified; an audit-harness CORS bug that had been misreporting the subscriptions empty state as a load failure was also fixed. Both apps pass tsc, targeted lint and production builds. The consolidated Board review package is built and render-verified at .local-run/paraaaa-12-board-package (open index.html). It was deliberately not uploaded to Paperclip; a prior upload was rejected as internal-detail egress. Nothing remains before Board visual acceptance, which is still the gate before any PR or merge; none opened. Read the final TASK_STATE.md section for the exact evidence and the open product items the package records but does not close.

Latest PARAAAA-12 2026-12-04: timeout feature wired end-to-end; session fixture checks 28/28 and initial builds/lint pass. New user renewal exception regression fixed with 5 tests; final live rerun/repackaging pending. Nine backends restored; Elasticsearch available. Segmented recovery-code visual fix awaits checks. See final TASK_STATE.md checkpoint; Board visual acceptance still rejected, no PR/merge.

PARAAAA-11 wake reconciled 2026-12-05: remaining work already continues in PARAAAA-12; see TASK_STATE.md stale-wake reconciliation. Preserve latest login/session checkpoint and Board document-table refresh report.

Latest PARAAAA-12 2026-12-05: document table remount/refetch fixed by stabilizing route authorization wrappers. 7 table, 28 session browser, 14 recovery and 13 live renewal checks pass; admin build/type/lint pass. Nine backends and both frontends restored, gateway UP, Elasticsearch primary active. Review package refreshed/render-verified and registered as workspace work product. See final TASK_STATE.md; awaiting Board visual acceptance before PR/merge.

Latest PARAAAA-12 2026-12-05: Board-requested restart complete; both frontends HTTP 200, all nine backend ports listening, gateway UP, Elasticsearch primary active. Ready for Board visual checks; no PR/merge.

Latest PARAAAA-12 restart: both frontends HTTP 200, nine backends listening, gateway UP. Elasticsearch offline because Docker service access is denied; host operator must restore Docker. Board visual acceptance still required; no PR/merge.

Latest PARAAAA-12: Docker recovery verified; Elasticsearch primary active, both frontends HTTP 200, nine backend ports listening and gateway UP. Board visual review remains next; no PR/merge.

Latest PARAAAA-12: Board visual acceptance recorded; publication waits on repository mapping question cbb0bf4f-f8b5-4b14-963a-300bb901254e. Remote has ten gitlinks without .gitmodules, unlike local source folders. See final TASK_STATE checkpoint and local Board package publication.md. No PR/push; preserve acceptance and all edits.

Latest PARAAAA-12: repository mapping resolved as ordinary folders. Publication commit 3d1b6c0 in isolated .local-run/publication-checkout; managed push outcome pending. See final TASK_STATE checkpoint; preserve original application edits and accepted visual review.

Final PARAAAA-12: commit 3d1b6c0 pushed to dev; PR #7 https://github.com/Temire/npv/pull/7 open to main. No merge/deployment. Required runtime environment/migrations documented in PR PUBLICATION.md; original workspace preserved.

Latest PARAAAA-12 2026-12-05 (file preview + maps): uploaded images and documents now display and
preview in both apps, and the Google Maps location/overlap views exist (admin had none). Read the
final TASK_STATE.md section for the exact causes and evidence. Key points for the next run: one
CDN_STORAGE_DIR setting is shared by file-service and cdn-service; the CDN declares types and
serves previewable files inline with CSP frame-ancestors instead of X-Frame-Options; never link or
embed a stored URL directly, always ask /files/download-link; new endpoint
GET /api/v1/property/{id}/overlaps backs both maps and hides the other owner's identity from
non-reviewers; the Google Maps key is now VITE_GOOGLE_MAPS_KEY only and the old hardcoded key is
public through PR #7, so it needs rotating (Board decision pending). Evidence: 25/25
.local-run/verify-cdn-delivery.cjs, 17/17 test-preview-maps-admin.cjs, 18/18
test-preview-maps-customer.cjs, 46 document tests, cdn/file tests, both builds. These fixes are
not in PR #7; nothing was pushed.

Latest PARAAAA-12 2026-12-06: provider auth recovered; no new Board scope this wake. Host had
restarted, so both frontends and the nine backends were relaunched from .local-run scripts - all
eleven ports listening, 5174/5175 HTTP 200, gateway UP, Elasticsearch yellow with primaries active.
Re-ran verify-cdn-delivery.cjs on the cold stack: 25/25, so the shared CDN_STORAGE_DIR and single
link-signing secret survive a restart. Preview/map browser fixtures were not re-run (fixture-driven,
code unchanged). The preview/map fixes are still NOT in PR #7. Pending human-only decision
1ee12d87-9c37-4e03-bc19-c11c7c85455f asks whether to publish them on top of dev and how to handle
the publicly exposed Google Maps key. No push, PR update or merge.

Latest PARAAAA-12 2026-12-06 (published + audit): the preview/map work is now on origin/dev as commit
487f1eb and PR https://github.com/Temire/npv/pull/8 (dev -> main) is open; PR #7 had already been merged
by the Board, so #8 is a follow-on, not an update. Publication used the 39-file allowlist in
.local-run/stage-publication-2.ps1; credential material and local environment files stay excluded and the
published application.yml files keep ${VAR} redactions. The managed GitHub launcher cannot resolve
git.exe on Windows - use the patched copy pattern recorded in the final TASK_STATE.md section. Board also
asked for free/open-source map API advice (given in the issue comment, no code) and an OpenBao
externalization audit, which is findings/secrets-externalization-audit.md: audit and phased plan only,
nothing implemented, five Board decisions pending at the end of it. The exposed Google Maps key is
deliberately left as is on Board instruction.

Latest PARAAAA-14: awaiting trusted VNC host fingerprint and OpenBao custody answer in interaction 8f6fbd2f-b114-4c79-bae8-981db742fc65. Read final TASK_STATE checkpoint. Dependency audit and read-only host script committed as 183062b in isolated .local-run/paraaaa-14-checkout; not pushed; no VPS mutations.

PARAAAA-14 answer update: OpenBao operator-run tunnel initialization selected. Trusted host fingerprint still missing; focused card a1fe6577-6107-4ba6-89b1-469f36a431d4 replaces the answered prior card. No VPS changes. See latest TASK_STATE checkpoint.

PARAAAA-14 now has real VPS provisioning. Trusted SSH verified, base packages/firewall/encrypted swap and private TLS OpenBao deployed; customer/API HTTPS issued. OpenBao remains uninitialized/sealed awaiting operator custody in interaction7c2c60c4. DB images downloaded but services not started until Bao can persist credentials. See final TASK_STATE and isolated checkout docs/deployment/infrastructure-validation.md. Do not repeat completed installs or initialize OpenBao through agent output.

PARAAAA-14 2026-12-07: no VPS access this run. The four VPS_* secret bindings are no longer granted to the agent (lost with the codex_local to claude_local adapter change); they must be re-bound before any further server work. Rescued branch infrastructure/paraaaa-14 from the disposable .local-run checkout into the main repo and added commit 87ef545 (simplified OpenBao quickstart plus verified status). Admin DNS is still NXDOMAIN despite the operator's report; customer and API resolve correctly. Pending card 858d35fe covers all three operator items. Do not repeat completed installs, do not re-ask answered card 7c2c60c4, and do not initialize OpenBao through agent output.

Latest PARAAAA-13 2026-12-07 (phase 3 done): secrets can now be rotated without restarting
cdn-service or npv-file-service. Read the final TASK_STATE.md section. Two things to know before
touching this code: (1) the inherited phase-3 classes could not start at all - a second constructor
leaves Spring without an autowire candidate - so each service now has an ApplicationContextTest
that boots the real servlet context; keep it, unit tests cannot catch that class of break. (2) the
reload endpoint is loopback AND no-proxy-header, because the gateway route Path=/file/** rewrites
to file-service's root, so a loopback-only check is reachable from the internet through a same-host
proxy. Operator command is infra/secrets/reload.ps1. Evidence: 18/18
.local-run/paraaaa-13-rotation-live.json, cdn 22 tests, file-service 10 tests. No real secret value
was rotated; the defer decision stands. Phases 4 (rotation design with certificate key versioning)
and 5 (dynamic DB credentials, optional with static fallback) remain. PR #8 open, nothing pushed.

Latest PARAAAA-13 2026-12-07 (phase 4 done, tests green): the three secrets that cannot be
swapped in place are now versioned. The certificate slice was already in the tree and was
verified, not rebuilt. New: JwtKeyring in all six JWT services (signer stamps kid, verifiers
resolve by kid, no-kid tokens still verify under v1) and a versioned OTP pepper recorded per
passcode row. infra/secrets now delivers key versions through the manifest with NO adapter
change. Read the final TASK_STATE.md section. Two things to know: (1) document-service and
user-service had no context-booting test at all, so the phase-3 autowire defect class was
invisible there - JwtServiceWiringTest now covers both, keep it; (2) materialize.ps1 had two
StrictMode array bugs that only appear when a version is actually declared or when versions is
empty, both found by running it, so run it rather than reading it after changes. Tests: auth 28,
document 60, user 38, notification 31, file 10, management 49, search 23. No secret value
rotated. Still to do: live rotation proof and phase 5 dynamic DB credentials. PR #8 open.
PARAAAA-14 2026-12-08 (no operator items left): the Board added the admin DNS record and ran
establish-durable-identities.py, and everything they unblocked is finished. Read the final
TASK_STATE.md section. Key points for the next run: (1) the root token is permanently out of the
loop - refresh-provisioner-token.py mints provisioning tokens from the durable AppRole on disk, no
operator needed, and npv-provisioner-token.timer now keeps it from lapsing, which it had been doing
silently every 24h and quietly degrading the nightly backup to a raft-directory copy. (2) Do NOT
read a 403 from OpenBao as an expired token; that mistake cost the previous run its diagnosis. A
valid token with 86320s left was reported as expired when the real cause was the provisioner policy
having no delete capability. Both verifiers now check the token before blaming it. (3) Service
AppRole secret IDs live 24h/10 uses, so expect provisioning-chain.sh to say they are past their
life and run service-identities.py before deploying services. (4) Reboot needs exactly one operator
command (unseal, twice); the ordered recovery sequence is in docs/deployment/server-operations.md.
Evidence: 17/17 verify-identities, 14/14 verify-restore on a fresh archive carrying a real
openbao.snap, all three domains externally verified with valid certs and security headers, external
probe reaching only 22/80/443, infra idling at 1.37GiB of 11GiB. Commit eb2a26e pushed to
origin/infrastructure/paraaaa-14; all 23 deployed scripts byte-identical to committed blobs. Only
offsite backups remain, deferred by the Board - until then the archives and their decryption key are
both on the VPS. Do not repeat completed installs; do not reboot or restart OpenBao without the
operator, and never request or accept unseal keys or the root token.

Latest PARAAAA-13 2026-12-08 (pushed): the five secrets commits are now on origin/dev as
e074169 (fast-forward from 487f1eb, 118 files), verified identical to local dev. Read the final
TASK_STATE.md section. Correct two stale beliefs before acting: (1) PR #8 is CLOSED and MERGED
(6 December, head 487f1eb) and origin/main is its merge commit 69bde44, so it can never carry
these commits; (2) the route to main is now PR #9 (dev -> main, head e074169, mergeable clean),
which the Board opened themselves - do not try to create another PR for Temire:dev, GitHub
refuses it as a duplicate. PR #9 had no description; the merge-critical detail is in comment
7517207611. Merging #9 is a Board action and was not done. Anyone merging this must know services
now FAIL TO START with no secrets provided (no fallbacks left in application.yml) and that
migrations V20261207100000 and V20261207210000 must be applied, the document-service one
explicitly. Phase 5 (dynamic DB credentials) remains unstarted per the phase-4-only decision. No
real secret value was generated, replaced or rotated. For future pushes: the managed launcher
needs the patched-copy workaround for git.exe, written WITHOUT a BOM.

Latest PARAAAA-15 2026-12-08: the Board's confirmation question was answered and PARAAAA-13 is
CLOSED (done, 18:04:06Z). Read the final TASK_STATE.md section. Three things to carry forward:
(1) the confirmation is accurate but qualified - services read secrets from a Spring config tree
at start-up and OpenBao is the source of truth via materialize.ps1, but no service talks to
OpenBao, so a changed value needs materialize + restart (or the loopback reload endpoint on
cdn-service/npv-file-service). (2) The local dev vault and the PARAAAA-14 VPS vault use DIFFERENT
mounts and path layouts with different materializers, and the app is not deployed on the VPS, so
"production runs on OpenBao" is not yet literally true - that reconciliation sits in no open task.
(3) Docker on this host needs operator elevation: the Docker Desktop GUI runs but
com.docker.service is Stopped and Start-Service is denied, so no local OpenBao read is possible
until that is fixed. Phase 5 remains deliberately not started; PR #9 to main remains a Board action.

Latest PARAAAA-15 2026-12-08 (VPS database migration + remote access): the six VPS
schemas were EMPTY and are now populated - 30 tables, derived by booting each of the six
built services against a fresh local database rather than by hand or from the migration
folder. Read the final TASK_STATE.md section before any deployment work. Four things to
carry forward: (1) the runtime accounts (<schema>_rt) have NO CREATE/ALTER privilege, so
Hibernate can never create a missing table at deploy time - every future entity change
must be applied to the database deliberately, before the new build ships, and ddl-auto
should move off `update`. (2) The four "apply explicitly" SQL files were correctly NOT
run: on a schema built from current entities all four conditions already hold; check
before running them anywhere. (3) Remote DB access is an SSH tunnel to the loopback-only
systemd relay npv-mysql-tunnel (socat 127.0.0.1:3306, container IP resolved per
connection). Port 3306 is NOT exposed; ufw still allows 22/80/443 only. Docker refuses to
publish a host port for a container on an internal network - do not retry that. (4) The
operator credentials file is C:\Users\iremi\.npv\vps-mysql-access.md (outside git,
owner-only ACL) and the applied SQL baseline is in C:\Users\iremi\.npv\npv-db-baseline-20261208.
Harness gotchas that cost time: use audit-bash.cjs not audit.cjs for generated scripts
(dash breaks on a long quoted string crossing its 8 KiB stdin boundary), never leave
`docker exec -i` without a redirect in a script piped to the shell, and never call
execFileSync while an ssh2 forward is pumping.

Latest PARAAAA-16 2026-12-09: PARAAAA-15 is CLOSED (done) and the VPS MySQL runtime
accounts now carry the DDL rights Hibernate needs. Read the final TASK_STATE.md section.
Three things to carry forward: (1) the PARAAAA-15 rule "the runtime account has no
CREATE/ALTER, so every entity change must be applied before the build ships" is now
SUPERSEDED - <schema>_rt holds CREATE, ALTER, INDEX and REFERENCES, so additive changes
self-apply under ddl-auto=update; but DROP and TRUNCATE are still withheld, so removals
and renames do not apply and still need <schema>_mig. (2) ddl-auto was deliberately left
at update on Board instruction - do not "fix" it to validate/none, that decision is
recorded in DECISIONS.md. (3) npv-user-service declares no ddl-auto at all and gets its
schema from Flyway, so a future migration with a DROP in it will fail under the runtime
account. Evidence: 12/12 pre-change refusals, 54/54 post-change checks as each real
runtime account, probe cleaned up and schemas back to 4/5/7/10/3/1 = 30 tables. The
change is archived outside git at C:\Users\iremi\.npv\npv-privileges-20261209 with a
reversible grant-ddl.sql. No application file was changed and nothing was pushed.