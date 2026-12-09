# Archived execution checkpoint log

ARCHIVED RETAINED DETAIL. This was the root `TASK_STATE.md` running checkpoint
log (PARAAAA-8 through PARAAAA-16, 2026-11-28 to 2026-12-09). It is no longer the
live checkpoint: the live one is `.agent/CHECKOUT.md`. Keep this file for exact
evidence, counts, run ids and defect root causes; read `.agent/HISTORY.md` first
for the consolidated narrative and come here only for a specific detail.
Do not append to this file. Appended by encoding fix 2026-12-09: one Windows-1252
en dash byte was converted to UTF-8; no content changed.

# Task state

Active: PARAAAA-11. PARAAAA-9 closed done 2026-12-02; see the final section.
History: PARAAAA-9 was the continuation of PARAAAA-8 and PARAAAA-6 (2026-11-30).
Branch dev, HEAD a59e7d9; extensive inherited frontend edits preserved.
PARAAAA-7 tooling completed; audit: agent-knowledge/OPTIMIZATION_REPORT.md.

## Preserved scope and gates
- Sources: PARAAAA-6 thread and attached customer/admin page-by-page archives;
  PARAAAA-5 and PARAAAA-4 remain historical context, not tasks to reopen.
- Finish every customer/admin redesign route, state, dialog and mobile layout.
- Preserve API bindings, routes, JWT/roles, validation and all existing capabilities.
- Latest direction authorizes visual-fidelity QA (supersedes earlier no-QA scope).
- Restart both HMR frontends and nine backends in visible log windows; Elasticsearch.
- Request Board visual acceptance only after readiness; no PR/merge before acceptance.
- Latest continue supersedes the prior overnight pause.

## Recovered evidence
- Existing photo and completion fixture audits: four captures each, zero exceptions
  and overflow. Completion screen already implemented; do not redo it.
- Existing 37-screen audit plus refinement/dialog audits under .local-run.
- Full parity remains unverified; prior lint failures: customer 58/14, admin 72/10.
- References: .local-run/{customer,admin}-reference/npv-*-page-by-page.

## Current run
- Initially no required app ports listening; MySQL80 running.
- Launched inspected .local-run/start-*.ps1 in visible windows per user request.
  Services are still starting; verify readiness before any additional launch.
- Requested Docker Desktop start; engine not ready at last check.
- Secret proposal transfer from historical credentials rejected by automatic review;
  do not retry or expose credentials. Fixture work unaffected.

## Remaining
Verify runtime readiness; complete desktop/mobile reference and state comparisons,
correct remaining mismatches, resolve applicable lint, build, and present Board gate.

## Verified continuation checkpoint
- Both HMR frontends (5174/5175) and nine backend ports (8490, 8590-8596,
  8900) listening. This establishes process availability, not API health.
- Elasticsearch port 9200 absent; integration readiness remains unverified.
- Applied interrupted document heading CSS correction, narrowed metadata selector
  to avoid overriding heading typography, and matched Continue to property photos.
- Document fixture audit: 1440/390 widths, two captures, zero runtime exceptions
  and horizontal overflow. Evidence: .local-run/documents-audit/coverage.json.
- Full route/state parity, applicable lint and Board acceptance remain outstanding.- Customer production build passed (tsc and Vite, exit 0); existing bundle-size and outdated Browserslist warnings remain.

## Recovery approval checkpoint
- Board approved further recovery attempts in interaction 5a3f2723-ba6e-44b6-9c50-bda40e2bdd88.
- Checkout succeeded; PARAAAA-8 in_progress under existing owner.
- API confirmed scheduled continuation at 2026-11-28 10:23:58 UTC; maxAttempts 5 (2 already consumed), timeout 12:21:58 UTC.
- Resume remaining visual/state/mobile, lint and integration verification. Board acceptance before PR/merge unchanged.

## Verification checkpoint 2026-11-28 (run 44faed80)
- Admin production build passes (tsc/Vite exit 0); warnings: bundle size and Browserslist. Log: .local-run/admin-build-current.log.
- Elasticsearch cluster health green: one node, zero primary/unassigned shards. Nine backend ports listening. Gateway /actuator/health HTTP 200; 8590=403, 8591-8594/8596=500, 8595/8900=404. Endpoint results do not prove authenticated integration readiness.
- Admin recovery components are intentionally not routed in routes.tsx; reference AGENT-PROMPT.md says preserve route semantics. Do not add routes to obtain screenshots.
- Customer profile: replaced two any types, used functional state update to remove stale effect dependency, added safe error-message fallback. Targeted ESLint and customer tsc --noEmit pass.
- Profile fixture audit: 1440/390, two captures, no runtime exceptions or horizontal overflow (.local-run/profile-audit/coverage.json). Fixture evidence is not backend integration proof.
- Full customer lint now 56 errors/13 warnings (previous 58/14). Admin previous lint 72/10 remains unresolved.
- Next: continue visual/state comparison and applicable lint fixes; investigate service endpoint readiness without exposing credentials. Board acceptance remains required before PR/merge.

## Verification checkpoint 2026-11-28 (run 85d060f8)
- Removed 21 customer lint errors across shared button, tabs, sidebar, login, choose-plan and recovery components using concrete React/MUI/Axios types and Formik inference. Runtime logic and routes preserved.
- Targeted ESLint for all nine edited files and customer tsc --noEmit pass. git diff --check passes.
- Full customer lint now 35 errors/13 warnings; log: .local-run/customer-lint-current.log. Admin lint and broader visual/state/mobile parity remain outstanding.
- Next: remaining input-component and data-portal lint, then route/state comparisons and authenticated integration. Prior builds/fixture evidence retained; no new visual or integration claim from type-only edits.
- Board visual acceptance remains required before PR/merge.

## Verification checkpoint 2026-11-28 (run c1301222)
- Removed 17 customer lint errors across three shared inputs and two data-portal modals using React/MUI/Dayjs/Axios and coordinate types. Legacy consumed props and runtime behavior preserved.
- Five edited files pass targeted ESLint; customer tsc --noEmit and git diff --check pass.
- Full customer lint now 18 errors/13 warnings (.local-run/customer-lint-current.log). Remaining service/registration/helper lint, admin lint, full visual/state/mobile parity and authenticated integration still open.
- Retain Board visual acceptance before PR/merge. No completion or integration claim.

## Recovery checkpoint a29bf46b
- Retry failed: disposition_recovery_retry_stale; monitor exhausted 5/5. Saved manual repair interaction 51d5682c-e1c7-4116-855b-af71df357e70 with wake_assignee; recovery action resolved through interaction path. Retain original owner and checkpoint c1301222; no application edits. Board gate unchanged.

## Verification checkpoint 2026-11-28 (run 95f70fea)
- Applied Board direction to work straight through without scheduling recovery retries. Checkout succeeded; original ownership and Board acceptance gate retained.
- Customer lint passes: 0 errors/7 warnings. Admin lint passes: 0 errors/0 warnings. Both TypeScript checks pass.
- Typed service payloads, shared component props and dialog callbacks; corrected effect dependencies. API URLs, payload construction and routes retained.
- Both frontend previews restored on 5174/5175; isolated QA browser on 9222. Full desktop/mobile fixture captures running in .local-run/final-visual-audit.
- Remaining: inspect visual/state evidence, production builds, runtime/integration readiness and Board review deliverable.

## Verification checkpoint 2026-11-29 (run 92c717dd)
- Resumed saved review-reason fix; approve/reject/review browser tests pass, including required reason and payload assertions. Added whitespace rejection.
- Removed prototype-only admin login text. Refined Manage Property panels/detail grid and added missing customer Property details/admin Subscriptions headings.
- Admin lint and build passed after initial property/login changes; customer checks running after detail layout edit.
- Discovered saved audit gaps: password tab selector did not target admin buttons, user-id/document/list fixtures were incomplete. Corrected audit-final.cjs; fresh 68-screen capture running.
- Frontends restored in visible windows; nine backend launch scripts restored. Runtime health and authenticated integration still unverified.
- No Board acceptance, PR or merge. Continue current capture and review deliverables; do not schedule recovery retries.

## Functional wiring checkpoint 2026-11-30 (run fba27761)
- Latest Board direction prioritizes every existing capability, real endpoints, transitions and response dialogs. Credentials remain outside project memory; two existing secret proposals were found.
- Real browser primary navigation: both UI logins and 11 customer/admin pages render, no runtime exceptions. Data portal overflow and admin property HTTP 500 prevent a clean integration claim. Evidence: .local-run/authenticated-verification.json.
- Admin failure traced to running authorization JAR dated January 2025: tokens omit roles, whereas current source emits roles. Rebuild underway; restart only that service after build and reauthenticate.
- Subscription settings and Choose Plan now share live plans/current-plan/checkout/verification UI. Added payment service calls, confirmation and retry feedback; backend corrected inverted billing-cycle validation, verifies cycle ownership, returns verification reference, and guards repeated finalization under a transaction/row lock.
- Four SubscriptionServiceTest tests pass. Customer tsc and targeted lint pass. Latest CSS overflow fix still needs browser verification; payment provider completion unverified, no real purchase made.
- Open gaps: original Support has no submission endpoint/destination; notification switches have no storage endpoint; upgrade endpoint rejects active subscribers and cancellation endpoint is absent. Asked user for support destination and persistence scope while independent work continues.
- Remaining: finish wiring/regression audit, payment UI tests, backend rebuild/restart, authenticated desktop/mobile recheck, visual parity and Board acceptance. No PR/merge or recovery schedule.

## Verified waiting checkpoint 2026-11-30
- Customer production build, TypeScript, targeted subscription lint, and git diff --check pass.
- SubscriptionServiceTest: 4 tests, no failures/errors. Browser subscription fixtures pass confirmation, failure/retry, exact payload, checkout, verification and active state; .local-run/subscription-interaction-results.json. These do not establish live provider payment success.
- Data portal desktop 1440/mobile 390 fixture captures pass with zero overflow/exceptions after min-width/grid fixes.
- Corrected launch scripts to use auth-api-0.0.1-SNAPSHOT.jar and management-service-0.0.1-SNAPSHOT.jar; rebuilt/restarted. Fresh tokens now contain roles.
- Confirmed blocker: supplied admin application profile returns SUPER_ADMIN but authorization token contains ROLE_USER. No privilege changes made. Protected property request returns 500 due to access-denied mapping. Admin functional parity remains unverified.
- Pending human interaction de865a9b-8de7-4be6-8907-8b5fad0a5954 asks authorization-role reconciliation and support inbox/new backend persistence scope. Retain owner; in_review is input wait, not Board acceptance or completion.
- Resume with authorized role resolution, comprehensive real-endpoint/page-transition audit, missing support/preferences and upgrade/cancellation decisions, payment provider checks, final visual parity. Existing subscription upgrade endpoint calls subscribe and rejects active subscribers; no cancellation endpoint exists.
## PARAAAA-9 verified checkpoint 2026-11-30 (run b1033e88)
- Current assignment continues cancelled PARAAAA-8; preserve its source history and PARAAAA-6 acceptance gate. No PR/merge before Board visual acceptance.
- Recovered human answer to de865a9b: reconcile supplied admin to SUPER_ADMIN; authorization-token roles are authoritative for all users. Support inbox is support@pario.ng and must be configurable by admin. Earlier local pending-input note is stale; prior source comment records successful support/preferences API checks.
- Compact SessionUser login preserves identity, active status and registration step; profile fields fetched separately. Registration drops unused full name/role/timestamps. User/admin/auth entities no longer serialize password hashes.
- Property create/resubmit return propertyId and approvalStatus. Reviewer lists retain title/uploader/status/document labels without URLs/coordinates; complete detail APIs retained. Authorization tests updated to current bearer ownership API, including approved-detail privacy.
- Admin subscription list uses compact plan/cycle DTO. UI maps cycles, sends subscriptionTypeName/cycleId; backend now persists price/cycle edits with ownership/duplicate checks. Admin Settings uses admin profile endpoint. Fixed profile-load state race causing incorrect unauthorized redirects; token roles remain authoritative.
- 39 backend tests pass (user 11, document 21, management 6, auth targeted 1). Both production builds pass; admin lint passes. Six browser interaction checks pass; ten desktop/mobile captures have zero exceptions/overflow and correct routes. Evidence .local-run/payload-*; synthetic byte fixtures: login 264->157, registration 68->31, property detail 852->list171/receipt44. Not live payload measurements.
- Nine backend ports, 5174/5175 listening; gateway health HTTP200; Elasticsearch green. Changed backend JARs rebuilt and launched in requested visible windows. Runtime ports do not establish authenticated integration.
- Automatic approval review rejected listing /api/agents/me/secrets for live account tests, calling it credential probing. No alternate credential retrieval attempted. Need approved access path before authenticated checks; fixture checks unaffected.
- Remaining: authenticated full endpoint/transition regression with supplied accounts, real provider verification without unapproved purchases, final complete visual parity/Board acceptance. Upgrade/cancellation semantics still unresolved; do not claim payment completion or full redesign completion. No scheduled retries.
- Saved report payload-review revision 758265c0-7aa8-42bc-9192-1370b9c3764f; evidence work product b48d53fd-91f3-4e0d-af70-dfe0f6bcb3d4. Pending credential-access interaction 61cc88d6-8d61-45f5-abfc-e1713a85ae4c; issue in_review, owner retained. This is an access wait, not Board acceptance.

## Scope clarification checkpoint (run 344799e8)
- Board confirms PARAAAA-8 / PARAAAA-6 completion is primary; payload optimization remains additional. All inherited scope/history and Board acceptance before PR/merge remain in force.
- Reused completed evidence; no new access decision. Existing interaction 61cc88d6-8d61-45f5-abfc-e1713a85ae4c remains pending. No credential access retried; ownership retained, in_review.

## Admin approval fix checkpoint 2026-11-30
- Accepted access interaction 61cc88d6 applied; prior run reports no granted secrets. No live-account success claim.
- Root cause: approval's owner-profile lookup omitted Authorization, triggering user-service profile guard. Forwarded caller bearer header through API, service and user client; kept admin and owner access checks intact.
- Document-service suite: 22 tests pass, including token forwarding/certificate/notification persistence and repeat-approval protection. Package succeeded after stopping the JAR-locking document processes; restarted existing visible launch script.
- Evidence: .local-run/approval-regression.log and approval-package.log. Still need authenticated live approval and inherited full regression/payment/visual parity/Board acceptance. No PR/merge.

## Runtime/access checkpoint 2026-12-01
- Resumed existing approval fix; confirmed recorded 22 tests pass and subsequent package BUILD SUCCESS. No application source changes or repeated tests this run.
- Restored existing visible launch scripts after all app ports were absent. Both frontends HTTP 200; all nine backend ports listening; gateway health UP. Elasticsearch 9200 absent, so search integration remains unverified.
- Accepted access approval remains valid. Current secrets API returns an empty list; existing credential proposals 6e1b1ed8-43f3-4164-9997-ec600363fab8 and 2088e700-add0-4463-a1a8-40f6476df473 remain pending. No values retrieved.
- Saved pending human input 23b21db6-4c79-4c9c-87e4-bc79a5c11e56 for resolving/binding test credentials, with wake_assignee. This asks for missing access provisioning, not renewed permission.
- Resume authenticated approval/full transition regression after access; Elasticsearch readiness, payment verification, complete visual parity and Board acceptance remain. No PR/merge or recovery scheduling.

## Credential binding checkpoint 2026-12-01 (711a811d)
- User correctly confirms both test accounts were already supplied. Verified their saved secret proposals remain pending; granted secrets list is empty. Missing bindings were never proposed previously.
- Created bindings from existing proposals without retrieving or resubmitting values: admin 714852a4-4dc0-4904-8e19-ab9db45e8d25; customer b33af8a3-9ab9-485c-b23b-2c87488dd65b.
- Server created human-only Confirm secret binding cards on PARAAAA-9: 970e4adf-b5dc-4ed5-842e-4fe997dfb646 and d0278c8c-895a-4dd4-a4db-179e21a31e57, pending with wake_assignee. User can select Create binding; no passwords need resending.
- Retain owner/in_review for these concrete governed actions. After resolution verify execution outcome and granted metadata before live testing. Prior tests and all inherited completion/Board gates unchanged.

## Binding conflict checkpoint 2026-12-01 (29c9a50b)
- Customer binding card accepted but execution failed HTTP 409; proposal b33af8a3 is rejected. Both original source secret proposals remain pending; granted secrets empty. Pending source approval is a suspected cause, not a confirmed server diagnosis.
- Existing admin binding card 970e4adf remains pending. No duplicate binding or credential retrieval attempted.
- Saved human-only repair question 94962fba-3bf5-4c9d-8687-80e19c829a44; task in_review, owner retained. Ask administrator to resolve source proposals or repair atomic cascade approval; no password resubmission or renewed access consent needed.
- Resume by verifying source/binding metadata, prepare replacement customer binding once source ready, then authenticated regression. Existing code/tests and all inherited completion/Board gates preserved.

## Both binding failures checkpoint 2026-12-01 (10b656c6)
- Admin interaction 970e4adf is accepted, but its recorded execution failed HTTP 409, matching customer failure. Confirmed repair interaction 94962fba remains pending with wake_assignee.
- Metadata recheck was rejected by automatic approval review as credential probing/exposure risk; no request executed and no alternate access attempted. Current source/grant state was not reverified.
- Reuse existing provisioning repair request; no duplicate cards or passwords requested. Both bindings require repair before authenticated regression. Prior implementation/test evidence and Board acceptance gate retained.

## Visual continuation checkpoint 2026-12-01 (5140f012)
- Continued independent QA per user instruction. Prior final-visual-audit manifest recorded only two captures despite 68 image files; do not claim that manifest covers all images.
- audit-final.cjs now checks readiness/exact routes, times out CDP operations, and fails on runtime errors/overflow. Failed/interrupted attempts are excluded.
- Complete fresh fixture run: .local-run/continuation-complete-audit, 68 desktop/mobile captures, zero runtime exceptions/overflow/route mismatches. Synthetic fixture identity only; no credential retry or live mutation.
- Refined admin property-review header order to match reference. Targeted ESLint, tsc, changed-file diff check and admin build (native exit 0) pass. Existing build warnings remain.
- Uploaded archive a97d487a-18a2-48af-9c9d-9903d118e06b and work product 8dd308af-b160-4822-b7a6-9b9c79542f56. README.md in archive contains report. Separate visual-continuation document creation FAILED twice (body serialized as object; next run cast raw file content to string). No further document write attempted this heartbeat.
- Ownership retained/in_review with existing provisioning repair interaction 94962fba. Full parity, live regression/payment/search, upgrade/cancellation scope and Board acceptance remain outstanding. No PR/merge or retry schedule.

## All-template review checkpoint 2026-12-01 (ccfc7258)
- Completed requested second look across 40 reference screens (27 customer/13 admin), desktop/mobile. Reused saved captures: 36 paired screens/72 comparisons, four unrouted components reviewed in source. No fresh live regression or application changes.
- New confirmed P1 gaps: customer recovery trio and both Settings password forms only log submissions; admin profile saving is commented out; customer ErrorPage unused/unrouted. Admin recovery trio also log only and remain deliberately unrouted pending intended contract/routing.
- Material visual gaps: admin list search/filter bars absent, fixed 650px tables/wide columns; customer property identity hierarchy; admin detail density; registration/KYC hierarchy and Choose Plan composition. Upgrade/cancel remains unresolved.
- Fixture issues: audit returns [] for active subscription (causes Invalid Date) and wrong support-settings shape (blank email). Do not describe these as proven live API failures.
- Saved template-review document revision 0f777181-f973-429d-9987-bc512c281370; comparison archive attachment 2d2b1a14-ce9e-4cf5-b57d-2ae4260b6426, work product 4366fe32-b26a-4842-a700-2ed6b5929662. Local .local-run/template-review/README.md contains full matrix/priorities.
- Next implementation: address confirmed P1 handlers/fallback then layout gaps; preserve registration fields and route semantics. Existing access repair interaction 94962fba and Board acceptance gate retained; review delivery is not app completion.

## Notification/OTP ownership checkpoint 2026-12-02 (PARAAAA-10)
- Answered the Board question: npv-notification-service was in use by npv-document-service (approval mail) and npv-authorization-server RecoveryMailer, but npv-user-service was pointed at third-party motp.pythonanywhere.com and called /send-email, /send-otp, /verify-otp, none of which existed in-house.
- Notification service now owns OTP: one_time_passcode table in new MySQL schema npv_notification_service, HMAC-SHA256 storage with configured pepper, expiry, single use, resend interval, attempt cap, purpose scoping, lowercase recipient normalization. Added /send-email, /send-otp, /verify-otp; legacy /send contract unchanged.
- Fixed npv-user-service VERIFY_OTP calling sendOTP instead of verifyOTP and passing no email, so verification never verified. Both legs now send email plus purpose PASSWORD_RESET. notification-service.url repointed to the in-house service.
- Fixed HTML delivery: SimpleMailMessage.setText delivered every HTML template as raw markup. Now multipart with an HTML part and a generated plain-text alternative.
- Root-caused a hard hang in every send: SMTP port 465 is implicit TLS but config used starttls on a plaintext socket. Set ssl.enable and explicit SMTP timeouts.
- Tests: notification 23, user 25 (4 new OtpWorkflowWiringTest), document 22 regression. All pass.
- Live runtime: service booted on 8596 against MySQL, schema auto-created; full issue/verify loop verified against a local SMTP sink including resend suppression, purpose scoping, reuse rejection, 5-attempt lockout defeating the correct code, and hash-only storage. Evidence .local-run/notification/README.md and captured-mail.txt. Probe rows deleted; service and sink stopped, leaving ports as found.
- BLOCKER for real delivery: mail.pario.ng returns 535 Incorrect authentication data for the committed SMTP password, which is also stored in plaintext in application.yml and needs rotating. No credential values retrieved or probed.
- Pre-existing gap flagged, not changed: npv-notification-service has no authentication filter despite app.resourceid/permitted-paths config.
- Untouched by design: the legacy CHANGE_PASSWORD branch still changes a password without verified reset proof and builds an UpdateRequest with no identifier. Retiring it was previously rejected as out of scope and still needs a specific Board decision.
- All inherited redesign scope and the Board visual acceptance gate before PR/merge remain in force. No PR, merge or recovery scheduling.

## Live mail delivery checkpoint 2026-12-02 (PARAAAA-10)
- Board supplied working mailbox credentials and a different transport, clearing the 535 blocker. Mail identity is now info@pario.ng and the port is 587 (submission + STARTTLS), not 465.
- application.yml: port 465->587, ssl.enable true->false, starttls.enable false->true plus required, username/from -> info@pario.ng. 465 and 587 are mutually exclusive transports; leaving ssl.enable on 587 would have reproduced the original indefinite hang. NPV_MAIL_* overrides retained. No Java source changed.
- Verified SMTP AUTH accepted (235) over TLSv1.3 by a raw STARTTLS probe that read the credentials out of application.yml, so the committed config is what was exercised. Host advertises AUTH PLAIN LOGIN, STARTTLS, MAILMAX=100.
- mvn package: 23 tests pass, JAR repackaged. Service booted on 8596 against MySQL.
- Real end-to-end delivery proven, not just a 2xx: send-otp returned 200 in 14.9s, and IMAPS mail.pario.ng:993 confirmed the message in the live inbox as multipart/alternative with HTML and plain parts, carrying a 6-digit code. The code read from the mailbox verified 200 and was rejected 400 on reuse. /send-email also delivered and was confirmed in the mailbox.
- This also confirms the earlier HTML multipart fix on the real transport, which the local SMTP sink could not establish.
- Cleanup: probe rows deleted (COUNT 0); service stopped, 8596 left with no listener as at run start. Two test messages left in the info@pario.ng inbox; deleting live mail is a Board decision.
- Open: the supplied password is plaintext in a tracked file and should move to NPV_MAIL_PASSWORD before deploy. support_email remains support@pario.ng (separate admin-configurable destination, not the sender). Notification service still has no auth filter. Legacy CHANGE_PASSWORD branch still unchanged and needs a Board decision.
- Evidence: .local-run/notification/live-delivery.md. No PR, merge or recovery scheduling; Board visual acceptance gate unchanged.

## Disposition checkpoint 2026-12-02 (PARAAAA-10)
- Prior run reported the live-delivery result but recorded no disposition, so the task was flagged deliberate_wait_without_target (recovery attempt 1/2). No code or config changed in this repair run.
- Recorded the real waiting path: pending human-only ask_user_questions interaction d02fddb6-100b-4384-91ff-d521d7dc289f, continuationPolicy wake_assignee. Issue now in_review, still assigned to this agent; reviewAttention state covered, activeRecoveryAction cleared to null.
- Three questions awaiting the Board: legacy CHANGE_PASSWORD handling (gate behind verified OTP / remove / leave), whether to drop the committed plaintext SMTP password in favour of NPV_MAIL_PASSWORD only, and any remaining PARAAAA-9 scope plus support@ routing and whether to open a PR.
- Proposed the SMTP password as managed secret npv/notification-service/smtp-password (proposal 03022935-37ce-46a1-b03e-6814c97c4932, pending Board approval). Value read out of application.yml by script without printing it; never pasted into a comment, document or command line.
- Next action on wake: apply the answers. Removing the committed default is gated on the smtp_secret answer; the CHANGE_PASSWORD change is gated on its answer. Board visual acceptance gate still in force; no PR or merge.

## Wiring continuation checkpoint 2026-12-02 (e1a52ebb)
- Applied authoritative d02fddb6 answers: OTP proof required for legacy reset; keep SMTP; support seed to info@; audit/wire both apps. Recovered gate, migration, six recovery forms, admin routes and Settings bindings already present.
- Audited 145 TSX files/229 controls. Fixed Data portal flat city/LGA summary mapping, browse-on-entry, pagination, title query and enum filter; legacy search now forwards state/country. Privacy fields unchanged.
- Both builds pass; customer lint 0 errors/5 warnings, admin 0/0. User tests 29, document tests 23, new auth recovery tests 6 pass. Browser fixtures: recovery 12/search 5 pass without runtime exceptions. Evidence .local-run/wiring-review.md and *-ui-results.json.
- Support migration deployment not claimed. Existing repair 94962fba on PARAAAA-9 still pending; no secret retrieval retried. Full live regression/payment/search/visual parity/Board acceptance remain. No PR/merge.
- Auto-review rejected uploading the report as potential internal-detail egress to Paperclip. Local report retained; do not retry upload without approval. No task document saved by this run.
- Report publication permission card d696b01d-9130-4cb8-bb53-8b10d724b3e9 saved pending with human_only/wake_assignee; current task verified in_review, ownership retained. On response, follow publication decision; inherited live-access repair remains separate.

## PARAAAA-9 closure and handover 2026-12-02 (run f99aa3d8)
- Board instructed: mark PARAAAA-9 done and hand remaining work to PARAAAA-10. Applied; no application functionality changed this run.
- Verified in the working tree that all four template-review P1 gaps are now wired: customer recovery trio use real mutations, both Change Password forms submit changeOwnPassword with a current-password field, admin profile saves via updateAdminProfile with an enabled button, and ErrorPage is routed through path="*". Treat the console.log-only findings as stale.
- Handover written as PARAAAA-9 document handover (revision 699cc894-be8f-4bf6-81f0-7b6c2b685d65) and copied to PARAAAA-10 as comment 46cca440-c94a-4ba5-90cf-859b72f92ea0 plus document handover-from-paraaaa-9. Content is self-contained for the other owning agent.
- Transferred open items: live authenticated regression (still blocked by the two HTTP 409 binding failures and pending source proposals), remaining admin list/table and property/registration/Choose Plan layout parity, upgrade/cancellation scope decision, payment-provider verification, Elasticsearch readiness, Board visual acceptance before any PR/merge.
- Pending repair interaction 94962fba-3bf5-4c9d-8687-80e19c829a44 withdrawn (cancelled) at closure; PARAAAA-10 must raise a fresh provisioning request on its own thread. Do not re-request passwords, duplicate binding cards or probe secret metadata.
- PARAAAA-10 is owned by agent 6c9eaa11 and remains in_review with its own pending report-publication card d696b01d.

## Handover reconciliation 2026-12-02 (be4f0415)
- PARAAAA-10 checked out by existing owner; PARAAAA-9 closure retained. Fresh human-only/wake_assignee interaction bea83152-d833-4009-8be3-b468de87c8be is pending for provisioning repair, subscription upgrade/cancellation semantics and payment verification scope. Old PARAAAA-9 repair was withdrawn; no duplicate binding, secret probe or password request made.
- Handover includes stale layout findings: current User Management, Role Management and Document Management already have ListFilters and server request parameters; user/document grids use auto height. Recovered .local-run/admin-list-ui-results.json records nine fixture checks, no runtime exceptions; saved lint log has no diagnostics. These are prior results, not new live verification.
- Inspected saved 390px document-list capture: filters and content-height panel visible, but actions remain offscreen inside a horizontally scrolling grid. Mobile action discoverability remains unresolved; do not claim full visual parity.
- Support seed/migration to info@ was already prepared per Board answer; deployed migration remains unverified. SMTP delivery is proven and keep-committed choice remains authoritative.
- No application files changed during this reconciliation; concurrent working-tree edits preserved. Report publication card d696b01d remains pending; no upload retried. Full live regression, remaining layouts, payment/search verification and Board visual acceptance remain open. No PR/merge.

## Payment clarification checkpoint 2026-12-02 (e32dde25)
- Applied Board answer bea83152: credentials remain valid; no password resubmission needed. Both one-time purchases and subscriptions belong to subscription responsibility; exact cap/bundling and upgrade/cancel rules remain undecided. No real purchase authorized.
- Located SubscriptionService and SearchPaymentService in npv-management-service; no separate subscription module. Found subscription finalization trusted success without reference/amount/currency matching. Added checks against stored purchase including surcharge, plus null response/data handling. Preserved existing edits.
- Targeted SubscriptionServiceTest passes: 9 tests, 0 failures/errors/skips. New cases cover wrong amount/currency/reference, missing response/data and matching success. Maven exit 0; Byte Buddy warnings only. Evidence .local-run/subscription-verification-tests.log and management target/surefire-reports. No live payment or authenticated regression claimed.
- Connection search found no relevant managed-secret repair capability. No secret metadata/value retrieval or duplicate binding attempted. Previous HTTP 409 remains recorded access failure, not invalid credentials.
- New pending human_only/wake_assignee card 48fef8eb-bcdd-4477-a9ed-5de4cfd4fa9c explains metadata-diagnostics permission, one-time allowance/bundling, sandbox vs live testing, upgrade/cancel scope. Owner retained/in_review. Prior publication card d696b01d is EXPIRED (superseded), not pending; upload remains unapproved and was not retried.
- Next: apply answers, diagnose access only within granted scope, complete mobile/layout parity and live regression, payment/search checks and Board visual acceptance before PR/merge. Full redesign remains incomplete.

## PARAAAA-11 takeover checkpoint 2026-12-02 (25f2c94d)
- Current owner is 6c9eaa11. Applied Board direction to take over payment work. Other agent d784af56 is in error (not running); pause API returned Board access required, so it is NOT confirmed paused.
- Accepted payment decisions from wake: one search/up to 10 results plus one report; sandbox only; immediate upgrade with remaining allowance value credited; used or >7-day cancellation at term end; unused within 7 days full refund with admin processing; offline-approved admin refunds allowed.
- Inherited management implementation compiles. Added six cancellation tests: unused full refund request without provider call; search/report usage; outside refund window; repeated term-end cancellation; term sweep excluding allowance-based purchases. Management suite now 15 passing tests.
- Wired customer cancellation service and confirmation dialog in shared settings/Choose Plan subscription component. Includes keep-plan action, failure/retry, backend outcome and refreshed term-end status. Customer TypeScript and targeted lint pass; targeted diff check passes.
- Browser fixtures pass existing checkout flow plus cancellation confirmation, keep-plan no-op, failure/retry, exact userId payload and term-end state; zero runtime exceptions. Evidence .local-run/paraaaa-11-cancellation-ui-results.json and paraaaa-11-management-tests.log. Not live payment evidence.
- No managed execution workspace exists. Restored customer Vite at 127.0.0.1:5174 and isolated headless QA Chrome at 9222 using .local-run/paraaaa-11-browser. Admin 5175 was already listening.
- Current granted-secret metadata reports zero. Auto-review rejected reading PARAAAA-6 user comments to locate the already-supplied credentials, calling it credential probing from unintended source; request did not execute and no workaround attempted.
- Remaining implementation: customer upgrade UI, admin refund UI, search/report execution bound to entitlements and stored search results, concurrency/transaction review and tests, sandbox provider integration, complete layout parity and live regression. Backend endpoints alone do not enforce search result/report pairing. Board visual acceptance before PR/merge unchanged; none opened.
- Current disposition: PARAAAA-11 in_review with owner retained; human-only/wake_assignee interaction 56855808-37f6-441b-b179-3139ceee9622 pending for explicitly scoped existing-credential access/provisioning and Board-only pause. This is not completion or visual acceptance.

## PARAAAA-11 refund safeguard checkpoint 2026-12-03
- Applied latest Continue and authenticated answers: existing credential retrieval authorized; Board reports other agent stopped. Older pending-input notes are stale.
- Reviewed inherited admin refund backend. Found FAILED requests excluded from duplicate protection even though transport failures can occur after provider acceptance.
- Added FAILED to replacement-refund exclusion and explicit reconciliation message. Regression proves an existing failed attempt prevents saving a replacement or invoking provider.
- Management suite: 16 tests pass (7 cancellation/refund, 9 subscription); targeted diff check passes. Evidence .local-run/paraaaa-11-refund-safeguard-tests.log. No provider calls or live payment verification performed.
- Remaining: durable crash-safe refund dispatch and concurrent request review (row locks alone do not resolve provider/DB commit gaps); provider reconciliation workflow, admin confirmation fixtures, upgrade UI, entitlement/search-report pairing, approved credential retrieval and live sandbox/regression, remaining visual parity. Board acceptance before PR/merge unchanged.
- Next owner action: finish refund concurrency/reconciliation before sandbox verification. Existing implementation and unrelated edits retained; task remains in progress.

## PARAAAA-11 durable refund dispatch checkpoint 2026-12-03 (2554dc66)
- Applied Board continue/state-dialog answer; checkout succeeded and issue became in_progress under existing owner. No state-repair permission needed for checkout.
- Refund creation now locks the subscription row for both customer cancellation and offline-approved admin requests before duplicate checks.
- Added RefundDispatchService: REQUIRES_NEW commits a QUEUED dispatch claim before calling provider. If the process crashes or the outer transaction rolls back, the request cannot return to PENDING_REVIEW and be resent. QUEUED without provider ID explicitly requires reconciliation; never silently resubmit.
- Management tests: 19 pass (10 cancellation/refund, 9 subscription), targeted diff check passes. Tests include transaction-proxy commit before provider contact, lost response/retry exclusion, interrupted dispatch and lock-before-duplicate-check ordering. No real-database concurrency or live Paystack result claimed.
- Evidence: .local-run/paraaaa-11-refund-lock-tests.log. New source: service/RefundDispatchService.java. Existing unrelated edits preserved.
- Remaining: provider-ID recovery/reconciliation workflow, real database concurrency validation, admin confirmation fixtures, customer upgrade UI, search/report entitlement pairing, sandbox/provider and authenticated regression, remaining visual parity and Board acceptance before PR/merge.
- State continuation: no automatic continuation tool available; prior direction forbids scheduled recovery retries. Use the current-task Board dialog to resume this verified checkpoint; this is continuation routing, not renewed implementation approval or visual acceptance.
- Verified disposition: in_review, owner retained; pending human-only/wake_assignee continuation-routing dialog b5c21176-ae7e-4c66-abac-d4c64ad8426e. No completion claimed.

## PARAAAA-11 refund recovery checkpoint 2026-12-03 (8e431692)
- Applied Board instruction to resume TASK_STATE; checkout succeeded under existing owner.
- Durable dispatch now stores a unique merchant reference before provider contact and submits it to Paystack. Admin status refresh recovers missing provider IDs through a read-only reference lookup; FAILED attempts can also refresh. No resend or replacement is enabled.
- Recovery rejects missing/ambiguous records and mismatched references, IDs, amounts or currencies without altering local status. Legacy attempts lacking both ID and recovery reference remain manual reconciliation cases.
- Corrected RefundData transaction parsing to accept both numeric IDs and objects, matching Paystack documentation. Dispatch reacquires the refund-row lock after its independent claim commit, serializing provider contact/outcome persistence with refresh.
- Management suite: 24 passing tests (15 cancellation/refund, 9 subscription). Admin TypeScript and targeted refunds lint pass. Exact touched-file diff check passes; broader payment-directory check found inherited PaymentLog whitespace and SearchPayment EOF warnings, left unchanged.
- Evidence: .local-run/paraaaa-11-refund-recovery-tests.log. Paystack reference: https://paystack.com/docs/payments/refunds/ . No provider call or live money movement performed. Schema uses Hibernate ddl-auto update; new nullable unique dispatch_reference column has NOT been deployed/verified against the real database.
- Current workspace has no managed execution workspace; preview/browser ports 5175/9222 absent. Browser refund confirmation/recovery fixtures remain outstanding.
- Recovered customer upgrade quote/checkout UI is already present in settings/components/subscriptions.tsx; validate existing work rather than recreate it. Full entitlement/search-report pairing, database concurrency, sandbox/authenticated regression, layout parity and Board visual acceptance remain open. No PR/merge.
- Next owner action: database/schema and refund browser validation, then upgrade regression and entitlement wiring. Scheduled recovery retries remain disabled by Board direction.
- Verified disposition: in_review, owner retained; pending human-only/wake_assignee continuation dialog 6225d136-247f-4d39-bf51-f88ff88b97b6.

## PARAAAA-11 closeout/upgrade validation checkpoint 2026-12-03 (8eb8628b)
- Board resume and request for final remaining list applied; checkout succeeded. Saved and read back current task document closeout-checklist with five bounded slices and readiness gates. Planning estimate 3–6 focused engineer-days is provisional, not calendar completion or provider usage.
- Added SubscriptionUpgradeTest (4 cases): unused allowance value excluding surcharge, exhausted allowance, cancelled plan and downgrade. Management suite now 28 tests passing (15+9+4); Maven exit 0. Evidence .local-run/paraaaa-11-upgrade-tests.log and surefire reports.
- Restored customer/admin Vite and isolated QA Chrome (5174/5175/9222); no managed execution workspace. Fresh upgrade browser fixture passes all five checks with zero runtime exceptions. Fixed fixture handling of cancelled CDP interception IDs; first attempts hit startup/navigation failures, final rerun passed. Evidence .local-run/paraaaa-11-upgrade-ui-results.json. No provider success claimed.
- Search/report integration gap confirmed: management allowance counters exist; no consumeSearch/consumeReport/entitlements calls found in search service/customer source. Persistence of result identity/report pairing and concurrency/retry-safe execution remain implementation work.
- At runtime inspection, Elasticsearch 9200 listened, backend app ports absent. Latest schema/database concurrency and sandbox validation remain outstanding. No credentials read this run.
- Next: close payment database/refund validation and paid-search/report integration; authenticated full regression, layout parity, then Board review package. No PR/merge before Board visual acceptance. Existing approvals retained; no scheduled retries.
- Verified disposition: in_review, original owner retained; continuation dialog 64ab6495-df15-493f-ad3d-f1564177bbd1 saved with status pending. Closeout document revision a0b58e37-1935-4012-bada-f686fc189eec.

## PARAAAA-11 paid search/report integration checkpoint 2026-12-03
- Board direction applied: finish the closeout checklist straight through for Board visual review. Slice 2 (paid search/report integration) is now implemented backend-side.
- Management: new EntitlementConsumption ledger (table entitlement_consumptions) with a unique operationKey; EntitlementService spends and records in one transaction, locks the allowance row (findLockedActiveByUserId / SearchPayments.findLockedById) before any check, and replays instead of double-spending on retry or race. Added /user/me/entitlement, /user/me/entitlement/search and /user/me/entitlement/report which resolve the owner from the bearer token, plus optional operationKey on the existing /user/{id} variants.
- Search service: new IssuedSearch entity stores result identity (ids + capped result rows) per paid search, unique on requestKey; POST /api/v1/search/paid spends one search through management, applies the purchased result cap in the Elasticsearch query, and stores what it returned. GET /api/v1/search/report now takes searchId, is bound to the search and its owner, builds details from the stored result ids (never a fresh search), and stores one snapshot per search in issued_search_report_snapshots. GET /api/v1/search/entitlement exposes the read-only view. EntitlementClient forwards the caller bearer; refusals surface as 402 with the management reason, transport faults as 503. Removed PaidSearchReportService and the keyword+paymentReference report contract; legacy issued_search_reports table is now orphaned (no code reads it).
- Report is built before the allowance is spent, and the search allowance is spent before the query, so a failure never charges for an undelivered artifact and a retry with the same requestKey finishes the same search.
- Tests: management 46 pass (15 new EntitlementServiceTest, 2 new real-database EntitlementConsumptionDatabaseTest, new context-load test, existing 28); search service 17 pass (16 new PaidSearchServiceTest plus context load). Logs .local-run/paraaaa-11-entitlement-management-tests.log and -search-tests.log.
- Real schema verified in MySQL: entitlement_consumptions with unique index on operation_key; issued_searches with unique request_key; issued_search_report_snapshots created; subscription_refunds.dispatch_reference now present and UNIQUE, closing the previously unverified refund schema item. Four concurrent retries of one request key spent exactly one search on the real database; duplicate receipt rejected by MySQL. Probe rows deleted (verified count 0).
- Still open: customer UI for paid search/report, admin refund browser fixtures, sandbox payment run, authenticated regression, desktop/mobile parity, Board review package. No PR/merge before Board visual acceptance.

## PARAAAA-11 live sandbox + paid search checkpoint 2026-12-03
- Customer paid-search UI added: services/search.ts (entitlement, paid search, report, one-time purchase) and data-portal/components/paid-search.tsx mounted in the Data portal. Customer tsc, targeted ESLint and production build pass. New styles for .paid-search-form and .detail-grid with a 700px single-column fallback.
- Browser fixtures pass with zero runtime exceptions: .local-run/paraaaa-11-paid-search-ui-results.json (nine checks: unpaid state, checkout, unconfirmed-payment feedback, failed-search retry under the same request key, capped results, report of those results, repeat download, 390px no overflow) and paraaaa-11-admin-refund-ui-results.json (seven checks: queue actions by status, process confirmation and provider failure, retry sends the same decision, queued refund recovered by status refresh and never resent, offline refund payload, history request, 1440/390 no overflow). Fixture state must not advance on CORS preflights; both fixtures handle OPTIONS separately.
- Live run with user/management/search services, MySQL and Elasticsearch: Paystack test-mode initialize returned a real checkout URL; verify before payment returned paid=false; the purchase was completed through Paystack's documented test-mode charge API with its published test card because the hosted checkout sits behind Cloudflare bot verification, which was not automated around; verify then returned paid=true. Unpaid paid-search refused 402; paid search 200 with cap 10; retry of the same request key returned the same searchId without a second charge; a different request key returned 402; report 200 with full details; repeat report returned the same issued snapshot; another search id returned 404. Exactly two receipts (one SEARCH, one REPORT) across three search and two report calls. Evidence .local-run/paraaaa-11-live-paid-search.md and paraaaa-11-live-state.json. Token was minted locally from the repo dev signing key; no password or managed secret used. All probe rows and the probe Elasticsearch document deleted and verified at zero.
- Two real defects found live and fixed: the Elasticsearch client had no JavaTimeModule so any property with a transaction date failed to deserialize and search returned a server error; and the paid search matched the term against a non-existent "keyword" field. Paid search now multi-matches title/address/city/LGA/state/country/landmark; legacy free-browse query unchanged. SearchService.indexProperty was an empty method whose endpoint claimed success; it now really indexes and refreshes.
- Flagged, not assumed: nothing calls the index endpoint, so in production the index stays empty and a paid search returns no results. Wiring property approval to the index changes the approval path and needs a Board decision.
- Tests after these changes: management 46 pass, search service 17 pass.
- Remaining: broader authenticated regression, desktop/mobile parity pass, Board review package. No PR/merge before Board visual acceptance.

## PARAAAA-11 resumed regression checkpoint 2026-12-03 (b4b5f60b)
- Recovered interrupted regression evidence: 41/46 passed, using locally signed dev tokens; login issuance not covered. Three HTTP status fixes already existed in management/document advice and were preserved. Support destination GET is intentionally customer-readable; saved script already corrects that expectation and checks PUT refusal.
- Fixed RefundDecisionRequest JSON object deserialization with an explicit Jackson property creator. Previous live audit incorrectly counted a JSON parse failure as a successful missing-refund refusal. Added a strict response-reason assertion to the live audit.
- Verified 46 targeted management tests pass (3 JSON contract, 15 entitlements, 15 cancellation/refund, 9 subscription, 4 upgrade); management package passes. This run did not repeat database integration tests.
- Runtime initially had no application listeners. Restoring existing backend launch scripts in visible windows; document tests/package running. Full live regression and layout review remain incomplete. No PR/merge or Board visual acceptance claimed.

## PARAAAA-11 live regression milestone 2026-12-03 (b4b5f60b)
- 56/56 live API checks now pass through the gateway. Covers role refusals, profiles, available plans/entitlements, empty active subscription 404, refund object parsing reaching service, preferences round trip, support read/write boundaries, property create/read/approval/history/consent/delete, gateway and Elasticsearch health. Uses local dev-signed tokens; does NOT prove actual login issuance, real upload bytes, recovery completion, subscription upgrade/refund provider completion, or exhaustive lifecycle states.
- Found real existing MySQL enum missing AGENT_AFFIDAVIT. Added explicit additive migration V20261203190000__agent_affidavit_document_type.sql under document-service resources/db/migration and applied/verified it on local DB. Existing enum value order preserved. No Flyway runner exists in document service, so other existing databases require explicit application.
- Document service 23 tests and package pass. Management 46 targeted tests and package pass. Restored nine backend listeners and both frontends with existing visible launchers; Docker/Elasticsearch restored. Final regression probe property deletion passed.
- Corrected audit approval payload to established status/rejectionReason fields; prior failure used wrong fixture names. Strengthened missing-refund assertion to require service reason, preventing JSON errors counted as success.
- Recovered inherited mobile-columns.ts and mobileFields changes not documented previously. Fresh targeted layout captures in progress under .local-run/paraaaa-11-layout-audit; first cold-load user-details capture was blank and excluded. User-management phone screenshot now visibly keeps Action on screen. Full parity remains unclaimed.
- Visual follow-up completed: 14 targeted desktop/phone captures and four registration/user-detail captures pass with zero runtime exceptions/overflow. Reviewed phone user/document/detail captures; fixed optional middle name rendering showing literal undefined in Manage User. Targeted admin ESLint passes. Both frontend production builds pass (existing chunk-size/Browserslist warnings).
- Updated Paperclip closeout-checklist revision a973bc4f-94ef-499c-a423-b9b7a4d66d83 with verified evidence and precise remaining gates. Not ready for Board acceptance yet: actual login/upload/recovery and remaining transitions, sandbox upgrade/refund reconciliation, approval indexing, final reference/state parity and consolidated review package remain. Keep same owner and in_progress; no new continuation approval needed.

## PARAAAA-11 actual-account milestone 2026-12-03 (a41976f4)
- Board continuation applied; checkout succeeded without another routing card. Existing visual acceptance before PR/merge remains.
- Authorized original credential comment was on PARAAAA-8; corrected runtime lookup. Values used only in process memory; no credentials or tokens persisted.
- Both actual supplied-account logins HTTP 200; issued ROLE_USER and ROLE_SUPER_ADMIN verified. Customer admin-list refusal 403 and admin access 200 verified.
- Actual-issued-token gateway regression: 61/61 pass, including correction request, incomplete resubmission refusal, successful exact-type resubmission, duplicate refusal, approval and cleanup. Evidence .local-run/paraaaa-11-actual-account-regression.json; runner actual-account-regression.cjs.
- Real browser login and 11 customer/admin pages: 13 checks, zero runtime exceptions/overflow/errors. Evidence .local-run/authenticated-verification.json. No full visual parity claim.
- Upload investigation found stale file-service and CDN launch artifacts and mismatched local storage. Both packages rebuilt; local launch scripts use workspace .local-run/cdn and localhost CDN. CDN launch now targets versioned current JAR, not January 2025 cdn-service.jar. Shared ephemeral signing key injected into child processes only; on future pair restarts generate/inject one common key again.
- File-service AccessDeniedException incorrectly surfaced as 500; added explicit opaque 403 mapping. Package passes; final upload regression pending after restarts. Maven test phases passed but these modules contain no test classes; do not report test counts.
- Remaining: finish upload byte/security checks, recovery/password/profile/support end-to-end, subscription/refund sandbox including consumption between quote/finalization, approval-index decision/integration, final visual parity and Board package. No PR/merge.

## PARAAAA-11 upload/password/recovery milestone 2026-12-03 (a41976f4)
- Real file upload regression 7/7 passes: signed byte equality, unsigned/tampered refusal, owner renewal, cross-owner 403, cleanup. Both file/CDN packages pass. Fixed stale CDN launch name and file-service access-denied mapping.
- Automatic review rejected changing/restoring supplied account passwords; request did not execute. Safer disposable-account test completed instead; supplied credentials unchanged.
- Disposable password test 6/6 passes. Full gateway/user/auth/notification password+recovery test 14/14 passes with local in-memory SMTP sink: reset mail received, invalid code refused, proof issued, reset succeeds, new login succeeds, proof reuse and old password refused. No external mail claim for this run. All disposable users/recovery rows deleted and zero verified.
- Normal notification configuration restored and service startup verified on 8596; temporary SMTP sink stopped. Prior real-mail delivery evidence remains separate.
- Fresh lint: customer zero errors/five existing warnings; admin zero errors/warnings. Current route capture refresh underway; old direct-recovery navigation fixture replaced with valid navigation state.
- Saved pending human-only/wake-assignee interaction 06a02d66-33ba-4d68-b853-7cc9f6988897 for the previously flagged approval/consent indexing change and newly confirmed upgrade checkout usage-window rule. Quote credits unused allowance but finalization currently does not account for subsequent consumption. Latest continuation response only approved recovery routing, not these product decisions.

## PARAAAA-11 approval indexing + certificate-number search checkpoint 2026-12-03
- Applied the answered Board card 06a02d66: approval-to-search indexing approved ("do as recommended"), portal search must filter on certificate number, certificate content must follow product-docs/user-feedback.md, and the upgrade usage-window rule is approved as previously stated.
- Search service: paid and free search now accept an optional certificateNumber. Exact, case-insensitive term filter on certificateNo.keyword (not the analysed text field, which would match every certificate issued the same day). Either a keyword or a certificate number is now a valid search; both together narrow. certificateNumber is stored on issued_searches (new nullable column) and a replayed requestKey presenting a different or dropped certificate filter is refused 409, so one purchase cannot be stretched over a second search. certificateNo is returned on paid results and in the issued report.
- Fixed the free /properties teaser search, which still matched the term against a non-existent field named "keyword"; it now uses the same searchable fields and certificate filter as the paid path.
- Document service: new client/search/SearchIndexClient publishes an approved property to the search index after the approval transaction commits (TransactionSynchronization afterCommit, so a rolled-back approval never leaves a searchable property). Published only when APPROVED and publicSearchConsent; any other decision removes it. Index failures are logged and never fail an approval the admin has made and the customer has been emailed about.
- Indexed document carries id/userId/title/address/location/cost/dates/status/titles/consent/certificateNo/searchCount only. Buyer, seller and uploader party details are deliberately not indexed; a test asserts their absence.
- Owner-driven changes also keep the index honest: withdrawing public-search consent removes the property immediately, deletion removes it. These have no admin bearer, so the document service presents a configured service token (X-NPV-Index-Token, search.index.service-token / search-service.index-token, dev default npv-local-index-token, NPV_INDEX_TOKEN before deploy; blank disables token access). New DELETE /api/v1/search/index/{id} and admin POST /api/v1/property/search-index/rebuild repair path.
- Tests: search service 23 pass (6 new certificate-filter cases incl. replay-conflict and report exposure); document service 30 pass (7 new PropertyApprovalSearchIndexTest cases incl. consent gating, rejection withdrawal, outage tolerance, rebuild counting and the no-party-details document assertion). Maven exit 0 for both.
- Not yet verified: live Elasticsearch behaviour of the certificateNo.keyword filter and the end-to-end approval-to-paid-search chain on running services; issued_searches.certificate_number column not yet deployed against the real database.
- Remaining this task: certificate of submission content per spec (narrative, unique title id, documents submitted, stamp/barcode authentication), customer portal certificate-number filter UI, visual capture refresh (the 20:08 audit run was cut off after customer-assets), Board review package. Board visual acceptance before any PR/merge; none opened.

## PARAAAA-11 certificate content + portal filter checkpoint 2026-12-03
- Certificate of submission now has the specified content, composed server-side so the screen, the download and the print are one document: new CertificateContentService and GET /api/v1/property/certificate/content/property/{propertyId} (owner or admin) return the registration statement, the certificate number as the unique title identification number, the documents-submitted lines and the signatory.
- Documents-submitted lines are built only from documents actually on the record, de-duplicated by type and ordered as the specification lists them. Clauses the system does not capture (land size, survey plan number, surveyor, CofO number) are omitted rather than printed as empty blanks on a document of title.
- Stamp/barcode authentication: verificationCode is an HMAC-SHA256 over certificateNo|propertyId|userId|registeredDate, truncated to 16 hex characters, keyed with certificate.signing-key (NPV_CERTIFICATE_SIGNING_KEY; dev default in application.yml). Derived, not stored, so it cannot drift from the record; keyed, so it cannot be recomputed for a forgery. With no key configured the code is omitted rather than downgraded to a reproducible digest.
- Public GET /property/certificate/verify/{certificateNo} now also takes ?code= and reports stampVerified plus certificateNo and registeredDate. Deliberately still does not return the address or the parties: a certificate number must not become a way to read the register.
- Customer UI: certificate print now has a second page with the statement, unique title identification number, registration date, registered by, the numbered documents-submitted list and a signature block with the stamp code and a Code 39 barcode. Barcode is drawn as dependency-free SVG (components/certificate-of-submission/barcode.tsx) so it renders identically on screen, in print and in a saved PDF.
- Portal search: paid search panel now has a certificate-of-submission-number field; either field alone is a valid search. Results and the downloadable report show the certificate number, and the report header names whichever criteria were used.
- Tests/checks: document service 39 tests pass (9 new CertificateContentServiceTest); search 23; customer TypeScript, targeted ESLint on the six touched files, and customer build all pass.
- Not yet verified: these endpoints and the certificate render on running services; live Elasticsearch certificate filter; refreshed visual captures. No PR/merge; Board visual acceptance outstanding.

## PARAAAA-11 live approval-index verification 2026-12-03
- Rebuilt and restarted npv-search-service (8595) and npv-document-service (8593) with the new code; stale duplicate java processes for both were stopped first.
- New probe .local-run/live-approval-index.cjs: 27/27 checks pass against the running services and the real Elasticsearch index. Evidence .local-run/paraaaa-11-approval-index-live.json. Tokens are minted locally from the repository dev signing key; no password read or used; the property's original consent value is restored at the end.
- Proven live: composed certificate returns to its owner with the specified statement, unique title identification number, documents-submitted lines and signatory; stamp code issued and the public check accepts the real code and refuses a wrong one while still withholding address and parties; granting consent publishes the property with its certificate number and without any buyer/seller/uploader field; exact certificate-number filter returns the property, is case-insensitive, and returns nothing for a different number with the same date prefix (the loose-match risk unit tests cannot cover); a criteria-less search is refused 400; withdrawing consent removes the document from the index immediately (ES 404); admin rebuild reports what it published; a customer is refused 403 on both the rebuild and a direct index write.
- Defect found only because it ran live: the certificate read "registered by Buyer". Approval was storing uploadedBy (a relationship) where the specification asks for the uploader's name. Approval now stores uploaderName when present, and composition prefers the property record's uploaderName so certificates already issued read correctly too. Document service 40 tests pass; live statement now reads "registered by Temire Emmanuel".
- Admin portal does not display certificates at all; the issued number is not shown on the property-review screen. Not in the Board's request; recorded as an optional follow-up, not done.
- Survey plan number remains uncaptured anywhere in the system, so the second search key in the product feedback is not implementable without a data-entry field. Deliberately not invented.

## PARAAAA-11 verification page, audit hardening and found defects 2026-12-03
- Built the public certificate check the barcode points at: customer route /verify-certificate (no sign-in), pages/verify-certificate/verify-certificate.tsx plus services/property.ts verifyCertificate. Arriving from a scan with certificateNo and code answers immediately; an unknown number is reported as not registered rather than as an error; a wrong stamp code is reported as not belonging to the certificate. Verified through the gateway on 8490 with no authentication: HTTP 200 and stampVerified true for the real code.
- Before this the printed certificate pointed at a route that did not exist, so the barcode would have led to a 404. Found by checking the route table rather than by test.
- Customer TypeScript, targeted ESLint on all touched files and the customer build pass. Admin TypeScript and targeted lint pass.
- Defect found by the visual audit, fixed: the admin subscriptions screen white-screened whenever the refunds payload was not a page of rows (refunds.data.content.length on undefined), taking plans and cycles down with it. Refunds now treat an unexpected shape as "no refunds to show". frontend/npv-web-admin/src/pages/app/subscriptions/refunds.tsx.
- Audit script hardening (.local-run/audit-current-readiness.cjs): settings tab clicks now wait for the tab instead of assuming it has rendered (the phone-width tab strip mounts a frame later, which failed intermittently); captures accept routes with query strings; the certificate print artifact is scaled to fit when revealed so a 440px print document is not reported as page overflow; new fixtures for certificate content, certificate verification and admin refunds; new captures for verify-certificate, verify-certificate-checked and certificate-of-submission.
- Management service suite re-run this session: 49 tests pass.
- Project memory updated: DECISIONS.md records the indexing, certificate-filter, certificate-composition and stamp-code decisions; CODEBASE_MAP.md gains a certificates and paid-search section.

## PARAAAA-11 live sandbox subscription/upgrade/refund milestone 2026-12-04
- Closed the last payment gate on running services with real Paystack TEST mode: 51/51 checks in .local-run/live-subscription-sandbox.cjs; evidence .local-run/paraaaa-11-sandbox-state.json. Tokens minted locally from the repo dev signing key; no password or managed secret used. No live money moved.
- Covered live: admin plan creation, purchase initialize with a real test checkout URL, finalize refused before payment, finalize after a real test-mode charge opening an ACTIVE term with the plan allowance, replayed finalize not opening a second term, entitlement reading SUBSCRIPTION, upgrade quote crediting an untouched plan in full, allowance consumption lowering the re-quote, same-plan quote refused, upgrade initialize at the credited price, access staying on the paid plan until payment, credit fixed at checkout (Board rule) surviving later consumption, finalize closing the replaced term UPGRADED and opening the higher plan at full allowance with the recorded credit, exactly one active term throughout.
- Covered live: cancellation of an unused term inside the 7-day window raising a full refund (CANCELLED_PENDING_REFUND, access ends now, entitlement NONE), second cancellation raising nothing, admin pending queue with customer 403, real Paystack refund accepted (provider refund ids 19466349 and 19466350, both reported pending = local QUEUED), repeat dispatch refused, status refresh, a lost provider response recovered by dispatch reference without a second provider refund, a refund with no recovery reference reported for manual reconciliation, offline admin refund above the amount paid refused, offline refund landing PENDING_REVIEW and dispatched through the same audited path, admin history and customer refund view.
- DEFECT found only because this ran live, fixed: POST /api/v1/subscription returned HTTP 500 "Field 'amount' doesn't have a default value" on the real database, so an administrator could not create any subscription plan. Plan price/cycle moved to subscription_cycle_mapping but ddl-auto update never removed the legacy NOT NULL subscriptions.amount column. Added additive migration backend/npv-management-service/src/main/resources/db/migration/V20261204080000__subscriptions_legacy_price_columns_nullable.sql and applied/verified it on the local DB. No Flyway runner exists here, so other existing management databases need explicit application.
- Flagged, not changed: the admin create/update-plan API has no search/report allowance or result-cap fields, so a new plan is created unmetered and its allowances can only be set in the database. subscription_cycle_mapping id 1 is an orphan (its BASIC PLAN subscriptions row is gone). PaymentLog stores PaymentStatus/currency as ordinals, so reordering those enums would silently reinterpret historical rows.
- Not proven live: the terminal provider outcome mapping (Paystack processed -> PROCESSED and the subscription marked refunded); both test refunds are still pending at the provider. That mapping is unit-tested.
- Probe cleanup verified at zero: refunds, entitlement_consumptions, user_subscriptions, payment_logs and both probe plans. Two test-mode refunds remain in the Paystack test dashboard, which is where test records belong.
- Remaining: live rejection/resubmission lifecycle with index and certificate behaviour, reference-by-reference visual parity, Board review package. No PR/merge before Board visual acceptance.

## PARAAAA-11 Board pause checkpoint 2026-12-04 (wake 4c8b203f)
- Board comment "pause here to continue later on board comment" applied. Work is STOPPED at this point by instruction. No new implementation was started this run; resume only on the next Board comment.
- In-flight work from the interrupted run was already verified before the interruption and is left in place: document-service ApiAdvice now maps ItemNotFoundException to 404, AccessDeniedException to 403 and ResponseStatusException to its chosen status (previously all fell through to 500, so a missing certificate was indistinguishable from an outage). New untracked test src/test/java/org/pario/npv/api/error/advice/ApiAdviceStatusTest.java. Document service 42 tests pass and the package succeeded (.local-run/paraaaa-11-document-notfound-tests.log, paraaaa-11-document-package.log); the rebuilt JAR is the one running on 8593.
- Live rejection/resubmission lifecycle slice COMPLETED before the pause: 46/46 checks in .local-run/live-lifecycle-index.cjs, evidence .local-run/paraaaa-11-lifecycle-live.json. Covers consent before decision not making a property searchable, no certificate before approval, correction request naming no document refused, empty/wrong-type resubmission refused, duplicate resubmission refused, re-approval searchable exactly once under the same certificate number, rejection left out of a full re-index, and probe deletion leaving nothing in the index.
- Probe cleanup completed this run: the interrupted run left probe property 11 (RESUBMISSION_REQUESTED) in the local database. New .local-run/paraaaa-11-pause-cleanup.cjs ran 7/7 - property 11 deleted, Elasticsearch 404 for it, no probe row remains on the account, index count back to 1 (the pre-existing real property, matching the lifecycle baseline). Evidence .local-run/paraaaa-11-pause-cleanup.json.
- Known UI gap identified but deliberately NOT started (this is the exact resume point): the admin property-review screen keeps its approve/reject/request-correction buttons enabled on a property that can no longer be reviewed, so the backend refusal is the only thing stopping a second decision. Backend refuses correctly; the screen should not offer the action.
- Remaining after that: reference-by-reference visual parity pass and the consolidated Board review package (preview URLs, access instructions without secrets, route/state matrix, reference/current captures, necessary deviations, test evidence).
- Environment note for the next run: JAVA_HOME is not set in a fresh shell and backend/npv-document-service/.mvn/wrapper is incomplete, so mvnw.cmd fails. Use $env:JAVA_HOME = 'C:\Program Files\Java\jdk-21' and the installed Maven at 'C:\Program Files\Apache\Maven\bin\mvn.cmd'.
- Runtime left as found: gateway 8490, document 8593 and search 8595 listening; nine backend launchers and both frontends (5174/5175) were restored by the interrupted run. Nothing was stopped for the pause.
- Gates unchanged: Board visual acceptance before any PR or merge; none opened. Ownership retained by Senior Software Engineer. Sandbox payments only. No credentials read this run.

## PARAAAA-12 review-state guard closed 2026-12-04
- New task PARAAAA-12 continues the paused PARAAAA-11 handover. Resume point from the pause checkpoint was the admin property-review screen offering decisions on a property that can no longer be reviewed.
- The guard was already present as an untracked edit from the interrupted run. Verified its states against the backend rule: PropertyReviewTransitions admits a decision only on PENDING or RESUBMITTED, which is exactly what decisionIsOpen allows. Kept as correct rather than rewritten.
- Fixed a real defect in it: the closed-reason text read "This property has already been resubmission requested. A recorded decision cannot be changed." RESUBMISSION_REQUESTED is a wait on the owner, not a final decision, so it now reads as corrections requested pending resubmission; APPROVED/REJECTED keep the unchangeable wording.
- New browser fixture .local-run/test-paraaaa-12-review-state.cjs: 12/12 checks pass. PENDING and RESUBMITTED offer all three decisions with no closed note; APPROVED, REJECTED and RESUBMISSION_REQUESTED disable all three with a state-accurate note announced via role=status; clicking a disabled decision opens no dialog and sends no approval; PENDING approve still posts the exact APPROVED payload; note legible with no overflow at 1440 and 390. Evidence .local-run/paraaaa-12-review-state-results.json. Fixture payloads only, not live API evidence.
- Admin tsc --noEmit and targeted ESLint pass. Runtime at this point: both frontends 5174/5175 and isolated QA Chrome 9222 restored (all app ports were absent at run start; MySQL up). No backends needed for fixture audits.
- Remaining: reference-by-reference visual parity pass, then the consolidated Board review package. Board visual acceptance before any PR or merge is unchanged; none opened.

## PARAAAA-12 visual parity + Board package 2026-12-04
- Reference-by-reference parity pass COMPLETE. All 40 supplied templates (27 customer, 13 admin) paired with the current implementation at 1440 and 390: 80 comparisons, zero unpaired. Pairing lives in .local-run/paraaaa-12-maps.cjs and is shared by the review and the package so they cannot drift. Review sheets .local-run/paraaaa-12-parity (14 desktop + 10 mobile), captures .local-run/paraaaa-12-current (80 screens, 0 runtime exceptions, 0 horizontal overflow).
- The three wizard references (documents, photos, upload-complete) are not routes; paired against the existing photo-audit/completion-audit captures and labelled as reused evidence rather than recaptured.
- Customer error template is now reviewable as a rendered screen: new .local-run/paraaaa-12-error-capture.cjs proves the wildcard route renders the fallback at both widths, 2/2.
- Six real defects found by the comparison and fixed: (1) admin auth card painted the filled green submit background onto every text button, leaving Back to login, Forgot password? and Resend code at roughly 1.3:1 contrast across four admin screens - scoped the fill away from MuiButton-text; (2) StatusPill rendered an empty grey pill for a missing status, now Not provided; (3) five mangled progress labels showed "Saving?"/"Sending?" while submitting, now the codebase ellipsis convention; (4) Choose a plan rendered a Current plan heading with nothing under it because that query cannot run before an account exists, now hidden during registration; (5) customer Change Password action was left-aligned unlike the reference and every sibling panel, now actions end; (6) the earlier review-state note described a correction request as an unchangeable decision.
- Evidence-quality fix: audit-current-readiness.cjs answered CORS preflights with the endpoint's own status, so the 404 meaning "no active subscription" failed preflight and the subscriptions screen was captured in a load-failure state it does not have. OPTIONS now answered separately; the screen captures its true empty state. The application was correct; the harness was wrong. Do not record that as an app defect.
- Admin review-state guard re-verified after all edits: 12/12 (.local-run/paraaaa-12-review-state-results.json).
- Checks: customer and admin tsc --noEmit, targeted ESLint on every touched file, and both Vite production builds pass (existing chunk-size/Browserslist warnings only). No backend was started this run; no live claim made.
- Board review package BUILT: .local-run/paraaaa-12-board-package (index.html, README.md, matrix.json, 160 images). Contains access instructions without secrets, the defects fixed, evidence split into verified-this-run vs carried-from-earlier-runs vs explicit limits, 13 recorded deviations with reasons, all 80 side-by-side comparisons and the route/state matrix. Render verified: 80 comparisons, 0 broken images, 0 exceptions, no overflow.
- Package was NOT uploaded to Paperclip. A prior upload was rejected by automatic review as internal-detail egress and that approval never arrived; do not retry without Board approval.
- Remaining: Board visual acceptance, which is the gate before any PR or merge. None opened. Open product items recorded in the package, not closed by it: admin plan API has no allowance/result-cap fields; the two Paystack test refunds are still pending at the provider; migrations V20261203190000 and V20261204080000 need explicit application elsewhere; NPV_MAIL_PASSWORD, NPV_INDEX_TOKEN and NPV_CERTIFICATE_SIGNING_KEY are dev defaults in tracked config.

## PARAAAA-12 login timeout implementation checkpoint 2026-12-04
- Board Continue resumes implementation; visual acceptance was rejected with slight deviations/backend restart requested. No PR or merge authorized.
- Recovered partial auth/user backend session work; added missing user /session/refresh endpoint and completed both frontend session managers, async API token renewal, 60-second warning, explicit continuation, cookie lifetime and 30-day opt-in.
- Policy: ordinary 30-minute inactivity + 12-hour absolute cap; remembered fixed 30-day cap without inactivity. Access tokens 15 minutes; renewed access token carries signed session deadline, unchanged across renewal. Ordinary cookies have no persistent expiry; browser session restore behavior remains browser-controlled.
- Auth 18 tests pass, both frontend builds/targeted lint pass, browser session fixtures 28/28 pass (session-browser/results.json). Live renewal exposed ApplicationException mapping to 400; fixed and five new user tests pass with existing suite. Repackaging/restarting user service next, then rerun live session probe.
- Startup found Spring constructor ambiguity in SessionService; added Autowired constructor and rebuilt/restarted auth successfully. Nine backends restored, frontends restored after customer Vite EBUSY watcher crash.
- User-service inbound logging now metadata only; prior body logging could expose renewal credentials. No token values stored in memory.
- Docker required LOCALAPPDATA/APPDATA environment to launch. Elasticsearch now listening, cluster yellow with all primaries active and one replica unassigned on single node.
- Fixing known visual deviation: six-digit recovery input now segmented in both apps, preserving the existing challenge/proof flow; validation/browser checks pending.
- Next: live session rerun, recovery input checks and updated review evidence; Board acceptance remains required.

## PARAAAA-11 stale-wake reconciliation 2026-12-05
- Continue wake f52c64b2 predates the PARAAAA-12 implementation and later Board feedback. Verified the successor issue and its scoped comments plus local review-state evidence and package README; do not repeat the completed guard/parity/package work.
- PARAAAA-12 (a5fb22f2-e31b-4985-b55f-b1d4a1992b98) remains in_progress under the same owner. Later Board scope includes login timeout and continuously refreshing document-management table (2026-12-04 16:39). Latest implementation checkpoint above remains authoritative for unfinished code.
- PARAAAA-11 depends on PARAAAA-12 for final follow-up and Board acceptance; no application files changed by this reconciliation. No PR/merge authorized. Existing package predates session/recovery changes and needs refresh in the successor task before acceptance.

## PARAAAA-12 document refresh and final session checkpoint 2026-12-05
- Fixed continuous admin document-table refresh: MainRoutes created authorization HOC component types inside render, so session timer/context updates remounted protected pages every second. Hoisted all five wrappers to module scope; role enforcement unchanged.
- New .local-run/test-document-refresh.cjs passes 7 checks: idle request stability, retained filter DOM/focus, applied filter request and stability, page-two request and stability, zero runtime exceptions. Evidence document-refresh-results.json. Admin TypeScript, targeted routes ESLint, production build and touched-file whitespace check pass.
- Recovered completed prior live/session/recovery evidence; freshly reran 28 session browser checks, 14 segmented recovery checks and 13 live gateway renewal checks successfully. Initial live attempt timed out during service startup; rerun passed. No credentials retrieved or accounts changed.
- Restored both frontends and nine backend ports; gateway health UP. Docker Elasticsearch yellow, one primary active and one replica unassigned on single node. Port readiness does not claim a fresh full integration regression.
- Refreshed package login/recovery comparisons and removed obsolete deviation notes. All 80 comparisons render with 160 intact images, no overflow/errors. Package remains local due to prior upload gate; workspace work product 4145070b-9d37-49c9-94e8-ecc7f59f6956 registered successfully.
- Board visual acceptance remains the only closeout gate; no PR/merge. Historical full integration/payment results retain their original dates and limits.

## PARAAAA-12 visual-review restart 2026-12-05
- Applied Board request to restart services for visual checks. No realized Paperclip execution workspace returned; reused existing local launch scripts.
- Restarted both frontends and nine backends. All eleven ports listening; customer 5174/admin 5175 HTTP 200; gateway health HTTP 200 UP. Elasticsearch HTTP 200 with primary active (single-node yellow, one unassigned replica).
- No application edits or new functional regression claim. Board visual review is next; no PR/merge before acceptance.

## PARAAAA-12 repeat restart 2026-12-05 18:16 WAT
- Latest Board restart request applied. No managed execution workspace; existing launch scripts restored both frontends and nine backends. All eleven ports listening; both frontends HTTP 200 and gateway UP.
- Elasticsearch remains offline: Docker Desktop launch did not bring up its engine; starting com.docker.service failed with service access denied, including elevated tool attempt. Needs host operator to start Docker Desktop/service before search-dependent review.
- No application edits. Board visual acceptance before PR/merge remains; none opened.

## PARAAAA-12 Docker recovery verification 2026-12-05
- Board reports Docker running; verified npv-elasticsearch container up, cluster HTTP 200 with active primary and one unassigned replica on single node (yellow).
- Both frontends HTTP 200 (5174/5175); all nine backend ports listening; gateway health UP. Runtime readiness only, no new full integration claim.
- Docker blocker cleared. Board visual review is next; no application edits, PR or merge.

## PARAAAA-12 accepted visual review and publication checkpoint 2026-12-05
- Board accepted visual review b39bdd12-4378-46f4-bdcf-bfdc66eaeda1. Do not ask for visual acceptance again.
- Recovered source PARAAAA-5 instruction dated 2026-11-23: admin as submodule; push code to dev and PR to main. Earlier Nov 11 working-branch-to-dev instruction predates it.
- GitHub connection ready. Fetched origin/dev 6832359 and origin/main 0d99e61. Ten remote service/customer paths are gitlinks; .gitmodules absent. Local HEAD a59e7d9 has ordinary folders; admin is untracked locally, ordinary tree remotely. Do not overwrite structure or force-push.
- Prepared .local-run/paraaaa-12-board-package/publication.md and publication-manifest.json (candidate application paths/hashes, not a staging list). No source changes, commit, push, PR or merge. Existing tests reused, not rerun.
- Pending human question cbb0bf4f-f8b5-4b14-963a-300bb901254e asks canonical child repository mappings or explicit ordinary-folder publication choice. Keep ownership/in_review. Resume isolated upstream reconciliation and publication after answer; inspect configuration diff without exposing secrets. Existing package upload restriction retained.

## PARAAAA-12 ordinary-folder publication checkpoint 2026-12-05
- Board answer cbb0bf4f directs all modules into Temire/npv; applied as ordinary folders. Accepted visual review remains valid.
- Isolated worktree .local-run/publication-checkout, branch publication/paraaaa-12, based on origin/dev 6832359. Commit 3d1b6c0 replaces ten gitlinks with source and publishes the reviewed application changes; 793 changed paths. Original working checkout preserved.
- 415-file candidate manifest matches except six deliberately sanitized application.yml files. Removed embedded credentials and secret defaults in publication config; PUBLICATION.md documents required environment and migration setup. All nine YAML files parse. No key material/environment/build output staged; targeted known-secret-pattern scan returned no matches. Inherited whitespace remains; no fresh application regression claim.
- Initial push failed without credentials. Supplied node GitHub launcher cannot resolve Windows git.exe. Push now uses the same managed credential broker with installed git.exe, without printing/persisting credentials. Verify push outcome before retrying or creating dev-to-main PR.

- Publication completed: managed push fast-forwarded origin/dev 6832359 -> 3d1b6c0. PR https://github.com/Temire/npv/pull/7 opened from dev to main. No merge/deployment. Next action is PR review; publication task complete.

## PARAAAA-12 file preview and map views 2026-12-05
- Board comment ddf6eb9b asked for display/preview of uploaded images and documents in admin and customer views, and for the missing Google Maps overlap/location views. Both delivered this run; no earlier work repeated.
- Root cause of files not displaying: npv-file-service wrote uploads to one directory while cdn-service served another (local default D:\cdn vs D:\home\pario\cdn), so every stored URL answered 404; the shared signing secret was also unset in the local launch scripts, which makes signing fail and every download 404. Both services now read CDN_STORAGE_DIR with a home-relative default and create it on start. Local launch scripts now derive one shared signing secret from .local-run/cdn-signing-secret.local (git-ignored area) and both read it; the Board's 28 previously uploaded files were copied into the served directory and are visible again.
- cdn-service SignedDownloadApi now declares content type from the extension (png/jpg/jpeg/gif/webp/pdf/doc/docx), sends Content-Disposition inline for previewable types and attachment otherwise, plus nosniff. Files.probeContentType depends on host mime mappings, so a slim container served images as octet-stream and every preview downloaded. SecurityConfig replaces the default X-Frame-Options DENY with CSP frame-ancestors limited to the configured application origins, so an in-page PDF frame works without opening framing to everyone.
- Display wired where it was missing: customer and admin property cards pointed an img at the raw stored URL; admin review opened documents with window.open; admin Manage User linked ID file and proof of address directly at the stored URL. Admin now has components/file-preview-dialog.tsx (images inline, PDF in an iframe, download fallback for other types) used by property review documents, consent letter, property photos and user KYC files. StoredImage placeholders keep the caller's class so thumbnails no longer collapse.
- Maps: admin had none. New admin components/property-map.tsx loads the Maps script once with a local minimal type declaration (no new dependency) and draws the property boundary green with overlapping registrations red, inside a new "Location and boundary overlaps" panel on the review screen that names the overlapping records. Customer map-view.tsx was reading documentsData[0].coordinates instead of the survey plan and never fetched overlaps; it now takes the boundary from the overlaps response or the SURVEY_PLAN document, draws overlaps, and keeps the warning and legend outside the map so an owner is told about a collision even if the map cannot render.
- Submission-time overlap: create-asset uploadDocuments.tsx and resubmit-documents.tsx now call POST /property/verify when survey positional data is submitted and show the existing OverlapAlertModal plus OverlapMapModal (submitted boundary blue, registered red). The check informs but does not gate submission.
- New backend endpoint GET /api/v1/property/{id}/overlaps (owner or admin) with PropertyOverlapResponse and PropertyService.findPropertyOverlaps: excludes the property's own documents because saved geometry always intersects itself, and includes the other property's id/title/status only for a reviewer.
- Google Maps key was hardcoded in two customer source files and is public through PR #7. Moved to VITE_GOOGLE_MAPS_KEY (config/maps.ts in both apps) with an explicit unavailable notice when absent; local .env.local carries it and frontend/npv-web/.env.local is now git-ignored. The key itself still needs rotation and referrer restriction - Board decision, no Google account change made.
- Verified: live 25/25 .local-run/verify-cdn-delivery.cjs against running services on real uploaded files (signed link issued through the gateway, image and PDF served inline with correct type, both app origins allowed to embed, and unsigned/tampered/expired/swapped-file/unauthenticated requests refused); browser 17/17 .local-run/test-preview-maps-admin.cjs and 18/18 test-preview-maps-customer.cjs including polygon colours, no window.open, and no runtime exceptions; document-service 46 tests (4 new PropertyOverlapServiceTest), cdn-service 2 (1 new), file-service 2. Both apps pass tsc, targeted ESLint. Maps key authorises rendering from the review origin (.local-run/maps-key-results.json).
- cdn-service, npv-file-service and npv-document-service were rebuilt and restarted; the other six backends and both frontends were left running. Board visual acceptance b39bdd12 stands; these fixes are NOT in PR #7 and nothing was pushed this run.

## PARAAAA-12 restart and publication decision 2026-12-06 (run after auth recovery)
- Previous runs failed on provider auth/usage limits, not on the work. The Anthropic connection was reaccepted; no new Board scope arrived with this wake. The file preview/display and Google Maps work recorded in the previous section is intact on disk; nothing was lost or repeated.
- Host had restarted: all eleven application ports were down (Elasticsearch and MySQL were up). Restored both frontends and nine backends from the existing .local-run launch scripts in visible windows. All eleven ports listening; customer 5174 and admin 5175 HTTP 200; gateway /actuator/health UP; Elasticsearch HTTP 200, single-node yellow with primaries active.
- Re-ran .local-run/verify-cdn-delivery.cjs against the cold-restarted stack: 25/25 pass. This is the restart-sensitive evidence (shared CDN_STORAGE_DIR plus the one shared link-signing secret), so signed links, inline image/PDF delivery and the refusal cases all still hold after a full host restart.
- Did NOT re-run the 17/17 admin and 18/18 customer preview/map browser fixtures: they are fixture-driven with a stubbed Maps script and no application code changed since they passed, and no QA Chrome is running on 9222. Their earlier results stand with their original scope.
- Open decision raised as pending human-only/wake_assignee interaction 1ee12d87-9c37-4e03-bc19-c11c7c85455f: (1) whether to publish the preview/map fixes on top of dev so PR #7 contains them - they are still local and nothing has been pushed since commit 3d1b6c0; (2) how to handle the Google Maps browser key that went public through PR #7 (rotate, raise a tracked task, or accept). No Google account change made; no push, PR update or merge performed.
- Board visual acceptance b39bdd12 remains recorded and does not need asking again.

## PARAAAA-12 published preview/map work and ran secrets audit 2026-12-06
- Board answer 1ee12d87 chose publish_now, told me to leave the exposed Google Maps key as it is for now, asked for open-source map API recommendations (advice only, no code) and ordered a codebase-wide audit of application.yml values for externalization into OpenBao (audit only; plan needs Board approval before any change).
- Direct answer to "have you published to origin/dev": at the start of this run, no. origin/dev was 3d1b6c0 (the PR #7 publication) and the preview/map work was local only. It is published now.
- PR #7 was already MERGED by the Board on 2026-12-05 17:42 (main ad98250). So a second PR was needed, not an update of #7.
- Published commit 487f1eb on origin/dev (fast-forward 3d1b6c0 -> 487f1eb), and opened https://github.com/Temire/npv/pull/8 from dev to main. No merge, no deployment.
- Staging used an explicit 39-file allowlist (.local-run/stage-publication-2.ps1). Excluded, as before: both .env.local, three npv.p12 keystores, jwt/private-key.txt, .idea state, HELP.md files, mvnw wrappers and findings/dev-product-code-priority-audit.md. Verified after staging: the only files present locally but not published are exactly those exclusions, and every non-yml published file is byte-identical to the verified local source apart from line endings.
- The nine published application.yml files keep their credential redactions (${VAR} with no fallback); the local working copy still carries literals. cdn/file-service yml additionally externalize CDN_STORAGE_DIR, CDN_PUBLIC_URL and CDN_ALLOWED_ORIGINS. 10 published YAML files parse (.local-run/parse-published-yaml.cjs). Secret-pattern scan over all tracked files: no match; the only secret-shaped lines in the diff are the two removals of the hardcoded maps key.
- Line endings: a straight copy produced ~3400 lines of CRLF/LF noise. Normalized per file to match each file HEAD version, leaving 1430 insertions / 196 deletions real change. Two files (npv-file-service FileStorageService.java, uploadPhoto.tsx) have mixed endings in HEAD and were edited in place instead of copied; ~80 lines of unavoidable EOL noise remain in them.
- PUBLICATION.md in the publication checkout now documents CDN_STORAGE_DIR, CDN_LINK_SIGNING_SECRET, CDN_PUBLIC_URL, CDN_ALLOWED_ORIGINS and VITE_GOOGLE_MAPS_KEY, that stored URLs are signed and must be re-requested, and that the old maps key remains in history and needs rotating.
- Managed GitHub launcher still cannot resolve git.exe on Windows (it only probes extensionless names). Worked around with a copy of the launcher patched to also try program + .exe, kept in the run scratch dir; same broker, same capability token, no credential printed or persisted. Reuse that approach for future pushes; gh CLI is not installed on this host.
- Secrets audit written to findings/secrets-externalization-audit.md (local work product, not uploaded). Key names only, no values, per rule 9. Evidence scripts .local-run/audit-config-keys.cjs and .local-run/audit-config-env.cjs print key path plus value SHAPE only.
- Audit headline numbers: 10 config files, 213 settings, 26 secret-bearing (23 main + 3 notification test fixtures), 9 distinct active backend secrets plus an inactive keystore password and the build-time maps key. Blockers found: only api-gateway has actuator so nothing can reload config today; Spring Boot spread across 3.1.6/3.2.0/3.2.4/3.2.5/3.3.2/4.0.1 so one spring-cloud-vault version will not fit all nine; no Vault dependency anywhere (search-service pom matches "vault" only in its description text); VITE_* values are build-time and cannot be protected by any secrets manager.
- Audit also found four secrets that cannot be hot-rotated safely without design work: JWT key (logs every user out, contradicts the bounded-session work), OTP secret, CDN link-signing secret (5 min window) and above all the certificate stamp signing key, where rotation without key versioning permanently breaks verification of already-issued certificates. Adjacent non-secret findings: gateway CORS allowedOrigins is *, and gateway/management expose full health detail unauthenticated.
- Nothing was implemented for OpenBao. Five Board decisions are listed at the end of the audit document.

## PARAAAA-14 access and dependency checkpoint 2026-12-06
- Task title saved. Four VPS bindings available via on-demand Paperclip API; uppercase environment variables absent. Password not fetched or sent.
- SSH TCP reachable. Native Windows OpenSSH exits 255 even for -V; Git OpenSSH works. No trusted known_hosts entry. Network host key is unverified; operator VNC comparison requested in pending interaction 8f6fbd2f-b114-4c79-bae8-981db742fc65, also asking OpenBao recovery custody method.
- Nine-service Java/Boot/Cloud/port/schema inventory: docs/deployment/dependency-inventory.md. Search client BOM 8.13.4; current client lacks TLS/auth. No server image versions finalized.
- Read-only audit script deployment/scripts/provision/audit-host.sh passes bash -n. No VPS changes or authenticated login. No server health/completion claim.
- Isolated branch infrastructure/paraaaa-14 at .local-run/paraaaa-14-checkout, commit 183062b. Not pushed. Shared application edits and concurrent infra/openbao preserved.
- Next: verify operator-supplied VNC fingerprint, pin host key, use bound credentials without argv/log exposure, audit VPS before changes; continue provisioning. OpenBao init requires operator custody. DNS/offsite backup dependencies remain unevaluated.

## PARAAAA-14 answer checkpoint 2026-12-06
- Prior interaction answered: operator-run OpenBao initialization over verified SSH tunnel selected. Host answer asks why credentials cannot suffice; no trusted fingerprint supplied.
- Explained server identity versus login authentication; connection discovery found no Contabo console integration. No password retrieval/transmission or server changes.
- Focused fingerprint interaction a1fe6577-6107-4ba6-89b1-469f36a431d4 saved; task in_review, ownership retained. Resume from commit 183062b after trusted fingerprint comparison; custody selection needs no reconfirmation.

## PARAAAA-13 provider-agnostic secrets checkpoint 2026-12-06
- Board direction: the secrets setup must be provider-agnostic so OpenBao can be replaced
  without incident. Applied as an architecture change, not a label.
- Backed out spring-cloud-starter-vault-config from cdn-service and deleted
  application-vault.yml. Reasons recorded in DECISIONS.md: provider lock-in across nine poms;
  auto-configuration activates on classpath presence alone, defaults to TOKEN auth and breaks
  start-up with no Vault; and no one Spring Cloud train covers Boot 3.1.6 through 4.0.1.
  Removing it also dissolves the audit's "one spring-cloud-vault version will not fit all nine"
  blocker, including for notification-service on Boot 4.
- New layer, all of it outside the application: infra/secrets/manifest.json (neutral contract,
  logical secret id -> Spring property, per service), infra/secrets/materialize.ps1 (only
  provider-aware step; writes a Spring config-tree directory), and three adapters in
  infra/secrets/providers/ - openbao.ps1 (AppRole over the KV v2 HTTP API; also drives Vault),
  env.ps1 (no infrastructure, the previous behaviour through the same contract) and file.ps1
  (any provider that can project a secret onto disk: Vault/OpenBao Agent, k8s secret mounts and
  CSI, Docker secrets, AWS/Azure/GCP CLIs and CSI providers, SOPS, 1Password, Infisical, Doppler).
- Service-side integration is one line of application.yml and zero dependencies:
  spring.config.import: optional:configtree:${NPV_SECRETS_DIR:...}/ , per-service directory.
- Verified property paths against the real configs before writing the manifest; several first
  guesses were wrong. Correct ones: security.jwt.secret-key, spring.datasource.password,
  spring.mail.password, notification.otp.secret, certificate.signing-key,
  search-service.index-token, search.index.service-token, payment.api-key,
  springdoc.swagger-ui.oauth.clientSecret, app.cdn.link-signing-secret.
- Evidence, materialization: cdn-service materialized from openbao, env and file providers
  produced byte-identical output (same SHA-256). materialize.ps1 refuses to write a partial
  directory, restricts the directory ACL to the current account, writes UTF-8 without BOM and
  without a trailing newline, and prints no value.
- Evidence, tests: cdn-service 6 tests pass (2 existing, 4 new SecretsConfigTreeTest) -
  materialized value wins over the application.yml fallback; the service starts with no secrets
  directory at all; the value is opaque bytes including $ and # and surrounding spaces; and a
  classpath guard fails if any Vault/AWS/Azure secrets client reappears.
  Log .local-run/paraaaa-13-cdn-secrets-tests.log.
- Evidence, live and discriminating: cdn-service on 8900 fed by the openbao provider serves a
  link signed with the OpenBao value (200, application/pdf, 4634 bytes) and refuses a wrong key,
  an expired window and a tampered signature (404). A second instance of the same jar on 8901,
  fed by the file provider holding a deliberately different value, inverted exactly: OpenBao
  signature 404, swapped signature 200. Same jar, same application.yml, no rebuild. That is the
  provider-swap proof. The 8901 instance was stopped and its temporary material deleted.
- .local-run/start-cdn-service.ps1 no longer passes the secret as a command-line argument (it was
  visible in the process list); it materializes from the configured provider, sets NPV_SECRETS_DIR
  and falls back to the local shared-secret file only if no provider answers. Confirmed the
  running process command line no longer contains the secret.
- Incident during this run, resolved: a package attempt while the old cdn-service held the jar
  replaced the executable fat jar with a 15KB thin jar. Stopped that process, repackaged
  (36.7MB fat jar restored) and restarted the service through the new script. No other service
  was touched; gateway and the other seven were already down at run start.
- OpenBao state unchanged and verified: container healthy on raft storage, all 15 layout paths
  present. No secret value was generated, replaced or rotated, per the standing defer decision.
- Remaining in the approved plan: phase 2 roll the import to the other eight services; phase 3
  provider-neutral reload endpoint (/actuator/refresh is a Spring Cloud endpoint and is therefore
  not available - needs a small core-Spring endpoint instead, which is now the chosen route);
  phase 4 rotation design for the four dangerous secrets including certificate key versioning;
  phase 5 dynamic database credentials as an optional capability with static fallback.
- PR #8 remains open and unmerged; nothing pushed this run. Board visual acceptance b39bdd12
  stands and does not need asking again.

## PARAAAA-13 phase 2 checkpoint 2026-12-06 (all nine services on the neutral layer)
- The one-line configtree import is now in every service that holds a secret (seven added this
  step, cdn-service already done). api-gateway deliberately has none and gets no provider
  credential, because it holds no secrets of its own.
- Validation script .local-run/paraaaa-13-check-yaml.cjs parses all nine configs and asserts, per
  service, that the import is present, optional, overridable by NPV_SECRETS_DIR, ends in "/",
  defaults to a per-service directory, and that no provider name appears in the file. 9/9 pass.
  ("Nigeria Property Vault" in email templates is the product name and is excluded from the
  provider-name check.)
- Spring Boot compatibility proven at BOTH ends of the range, positively and negatively, since
  that was the main risk in dropping Spring Cloud:
  * npv-notification-service, Boot 4.0.1: a deliberately wrong spring.datasource.password placed
    in the config tree produced MySQL "Access denied for user 'npv'" through Hikari, proving the
    config-tree value overrides the literal in application.yml and reaches the datasource. With
    the four real secrets materialized from OpenBao the service started and connected.
    Logs .local-run/paraaaa-13-boot4-negative.log and -positive.log.
  * npv-authorization-server, Boot 3.2.0 (lowest secret-holding version): same negative result
    (Access denied), then started cleanly on the OpenBao values.
    Logs .local-run/paraaaa-13-boot320-negative.log and -positive.log.
  * Everything else sits between 3.2.0 and 4.0.1, so the range is bracketed by evidence rather
    than assumption. api-gateway on 3.1.6 is outside the bracket but imports nothing.
- AppRoles created for all eight secret-holding services; 23 secret files materialized in total
  (cdn 1, file 2, authorization 2, document 4, management 4, notification 4, search 3, user 3),
  matching the audit's count of 23 active secret-bearing settings.
- Cross-service agreement verified: cdn-service and npv-file-service materialize byte-identical
  app.cdn.link-signing-secret (same SHA-256) from shared/cdn, which is the condition for signed
  links to verify across the pair.
- The per-service default path means existing launch scripts pick up materialized secrets with no
  script change. One exception needed fixing: start-npv-file-service.ps1 passed
  --app.cdn.link-signing-secret on the command line, which both outranks the config tree and
  exposed the secret in the process list. It now materializes and sets NPV_SECRETS_DIR; confirmed
  the running process command line no longer contains it. start-cdn-service.ps1 was fixed the
  same way earlier.
- Line endings, stated plainly: npv-authorization-server, npv-search-service and npv-user-service
  application.yml were ALREADY fully CRLF in the working tree while their HEAD versions are mixed,
  so a whole-file diff existed before this run. I normalized those three plus npv-file-service to
  LF-only, the repository's dominant convention. git diff --check passes with exit 0 across all
  nine configs, but expect large diffs on those three files that are EOL normalization, not logic.
- Left running: cdn-service (8900) and npv-file-service (8591), both taking secrets from OpenBao
  through the neutral layer. Only cdn-service was running at the start of this run. OpenBao
  container healthy. All test instances on 8597/8598/8901 stopped and their temporary material
  deleted.
- No secret value generated, replaced or rotated. No push; PR #8 still open and unmerged.
- Remaining: phase 3 provider-neutral reload endpoint (core Spring, since /actuator/refresh is a
  Spring Cloud endpoint we no longer have), phase 4 rotation design for the four dangerous secrets
  including certificate key versioning, phase 5 dynamic database credentials as an optional
  capability with static fallback.

## PARAAAA-14 actual provisioning checkpoint 2026-12-06
- Authenticated trusted fingerprint supplied in a1fe6577; verified with ssh2 hostVerifier before password. Bound secrets fetched only in memory; no credential file. Local adapter .local-run/npv-ssh-client/audit.cjs; takes a reviewed shell script path. It buffers/redacts output. Both metadata and value API access now work; initial broad serialization was rejected and replaced with metadata-only names.
- VPS audited: Ubuntu 24.04.5 x86_64, 6 CPUs, ~12 GB RAM, 200 GiB disk; no application workloads. Base provisioning completed: Docker 29.10.1, Compose plugin 5.8.1, Nginx 1.24, Certbot 2.9, Fail2ban, UFW SSH/80/443, Docker ingress guard, bounded logs/security updates, deployment directories. Existing SSH/password access retained and fresh sessions verified.
- 4 GiB swap encrypted with ephemeral dm-crypt key; crypttab/fstab configured (reboot untested). OpenBao 2.7 removed mlock support; removed that setting, memory.swap.max=0, TLS localhost/private service cert, Raft, declarative audit configuration. OpenBao running on loopback8200 but uninitialized/sealed, expected unhealthy. DO NOT initialize with agent: operator chose external custody over SSH tunnel.
- Customer/API DNS point to VPS and Let's Encrypt certificates issued; admin DNS absent. External customer HTTPS 503 verify=0; API check running in session28190. Targeted public IPv4 ports only SSH/80/443 open; other designated infrastructure/app ports filtered. Certbot renew --dry-run ongoing in session71280 (313s built-in random delay); do not rerun issuance.
- MySQL8.4.13/Elasticsearch8.19.26 downloaded after transient pull reset; all three image digests pinned. Databases NOT started: persist generated credentials into initialized OpenBao first. Bootstrap root token must be entered by operator in private terminal, never through agent logs. Restricted provisioner token goes to /run/npv-secrets/provisioner.token; one-hour initial TTL.
- Pending human-only interaction 7c2c60c4-7ef3-4ab8-8cda-7188b4eb6652 asks operator init/external custody/unseal/bootstrap, admin DNS and optional offsite details. Saved/read operator document openbao-operator-initialization revision155de09f. Uploaded bootstrap script and other artifacts to /opt/npv; shell/Python syntax and Compose validation pass.
- Work isolated in .local-run/paraaaa-14-checkout branch infrastructure/paraaaa-14. New artifacts awaiting commit at this checkpoint. Shared application/concurrent PARAAAA-13 work untouched. Latest measured host738MiB used/10GiB available, OpenBao45MiB, disk183GiB free; DB/app workload unmeasured.
- Next after custody: validate bootstrap/policies, materialize infra secrets, start databases, create scoped users, authorized health/persistence tests, backup identity/recipient/offsite+restore, service config-tree/identity tests, admin TLS and final exposure/resources. Do not mark task done; see infrastructure-validation.md for exact outstanding work.
- Final checks this run: customer/API external HTTPS503 verify=0, HTTP301 to matching HTTPS; certbot renew --dry-run passed for both domains (session71280 exited0). OpenBao cgroup memory.swap.max=0 confirmed. Supersedes running-test notes above. No secret-manager initialization or DB-start claim.
- Infrastructure artifacts committed locally as c6d3e19 (infrastructure/paraaaa-14), clean isolated tree; not pushed. ZIP uploaded as task artifact; validation doc saved/read revision ccd0df8a. Final operator custody wait remains; retain ownership and in_review.

## PARAAAA-14 recovery and simplification checkpoint 2026-12-07
- No VPS contact this run. VPS_IP/VPS_USER/VPS_PASSWORD/VPS_SSH_PORT bindings are gone: GET /api/agents/me/secrets returns an empty set and no VPS_* env vars exist. Cause: the bindings lived in the previous codex_local adapter config and did not survive the change to claude_local. .local-run/npv-ssh-client/audit.cjs still works but has no credentials to use. Blocking every remaining VPS item, independent of OpenBao custody.
- Branch infrastructure/paraaaa-14 (183062b, c6d3e19) was fetched out of .local-run/paraaaa-14-checkout into the main repo at D:/Workspaces/paperclip/npv, so the deliverables are no longer trapped in that disposable clone. Verified the uploaded checkpoint ZIP matches c6d3e19 byte-for-byte apart from line endings before relying on either copy. New commit 87ef545 on that branch; not pushed. Shared dev working tree untouched, still on dev.
- Operator reported the A records exist; re-verified and that is only partly true. npv.pario.ng and npv-api.pario.ng resolve to 77.216.203.42, but npv-admin.pario.ng is NXDOMAIN on both 1.1.1.1 and 8.8.8.8. Outstanding record: npv-admin A 77.216.203.42 at whogohost. Do not attempt admin issuance before it resolves.
- Operator found the tunnel/browser OpenBao procedure unclear. Added docs/deployment/openbao-quickstart.md: three commands via docker compose exec openbao bao (BAO_ADDR/BAO_CACERT are already set in the container), init -key-shares=3 -key-threshold=2, unseal twice, then bootstrap-openbao.py. Custody unchanged; agent still never receives keys. Saved as issue document openbao-simple-steps revision adc0c76d.
- Pending human-only interaction 858d35fe-ba17-4e58-b981-a78026e0baec asks for the secret re-binding, the admin A record and OpenBao completion. Prior card 7c2c60c4 is already answered; do not re-ask it.
- Next: confirm re-bound secrets via GET /api/agents/me/secrets, then resume at the same place as before -- bootstrap/policy validation, infra secret materialization, start MySQL/Elasticsearch, scoped users, persistence and restart tests, backup identity/offsite/restore, service config-tree tests, admin TLS, final exposure and resource measurement. Task is not done.

## PARAAAA-13 phase 3 checkpoint 2026-12-07 (reload without restart, proven live)
- Phase 3 is complete for the link-signing secret pair. Rotating a materialized secret no longer
  needs a service restart, and no Spring Cloud dependency was added to get it.
- Found and fixed a real defect in the phase-3 code inherited from the interrupted run: both
  ReloadableSecrets and SignedDownloadApi had gained a second constructor (private/package-private,
  for tests), which leaves Spring with no single autowire candidate, so it looks for a no-argument
  constructor and the service FAILS TO START. All unit tests still passed, because they construct
  the classes directly. Fixed with explicit @Autowired on the injected constructor in both, plus a
  new ApplicationContextTest in each service that starts the real servlet context and asserts the
  beans resolve - the only kind of test that catches this.
- Completed the missing wiring: app.secrets.dir was never set, so reload() would have answered
  "not-configured" in every deployment. Both application.yml files now derive it from the same
  ${NPV_SECRETS_DIR:...} expression as the configtree import, so the directory read at start-up and
  the directory re-read on reload cannot drift. A context test asserts that resolution.
- npv-file-service (the signing side) now signs through the holder rather than an @Value field, so
  a rotated secret takes effect on the next link it mints. Its SecurityConfig permits
  /internal/secrets/** because a rotation has no user bearer token behind it; the endpoint does its
  own access control.
- Access control hardened beyond the inherited loopback-only check, which was not sufficient: the
  gateway route Path=/file/** rewrites straight to file-service's root and nginx fronts these
  services on the deployed host, so a request from the internet arrives over loopback from a
  same-host proxy. The endpoint now also refuses any request carrying a proxy header, and supports
  an optional constant-time app.secrets.reload-token. Refusals are 404, not 403.
- New operator script infra/secrets/reload.ps1 (materialize + reload in one provider-neutral
  command, -ReloadOnly for directories written by an agent/CSI mount). Verified live on all four
  paths: unchanged, rotated, 422 incomplete directory reported as ROTATION NOT APPLIED, and
  unreachable/unknown service. README.md documents the procedure, the gates and the window.
- Tests: cdn-service 22 pass (was 6; +10 ReloadableSecretsTest, +5 SecretsReloadApiTest,
  +1 ApplicationContextTest), npv-file-service 10 pass (was 2; +5 SecretsReloadApiTest,
  +1 ApplicationContextTest, +2 FileStorageServiceTest rotation/short-key cases). Both packaged.
- Live proof, 18/18 in .local-run/paraaaa-13-rotation-live.cjs, evidence
  .local-run/paraaaa-13-rotation-live.json. On the real jars, three throwaway instances (cdn 8901,
  cdn 8902 with grace 0, file-service 8599), started with NPV_SECRETS_DIR only so the
  application.yml default for app.secrets.dir is what was exercised: a file-service-signed link
  verifies at cdn; rewriting the provider directory alone changes nothing (which is why the
  endpoint exists); a reload with a proxy header is refused 404 and changes nothing; both services
  reload and report "rotated" with no value in the response; the link issued BEFORE the rotation
  still serves inside the grace window; new links are signed with the new secret and verify; an
  unrelated key is still refused; on the grace-0 instance the retired key is refused while the new
  one is accepted; and an incomplete directory is refused 422 while the service keeps serving.
- Standing defer decision respected: no real secret value was generated, replaced or rotated.
  The live test used throwaway keys in a temporary directory via the provider-neutral file shape;
  OpenBao was not written to and was not needed. All throwaway material deleted; all three test
  instances stopped; ports 8900/8901/8902/8591/8599 left with no listener, which is how this run
  found them (cdn-service and file-service were NOT running at the start of this run, unlike the
  state the phase 2 checkpoint recorded - the host appears to have been restarted since).
- Remaining in the approved plan: phase 4 rotation design for the four dangerous secrets including
  certificate key versioning, phase 5 dynamic database credentials as an optional capability with
  static fallback.
- No push; PR #8 still open and unmerged. Board visual acceptance b39bdd12 stands.

## PARAAAA-13 phase 4 checkpoint 2026-12-07 (key versioning, tests green)
- Phase 4 is implemented for all three secrets that cannot be swapped in place. The
  certificate slice was found ALREADY DONE in the working tree by the interrupted run
  (CertificateStampKeys, Certificate.stampKeyId, migration V20261207100000, 17 tests);
  verified rather than rebuilt - 53 document tests passed before any edit this run.
- JWT keyring (new): JwtKeyring in all six JWT services (authorization-server signs,
  document/file/management/search/user verify). The signer stamps kid=activeKeyId on
  every token; verifiers resolve the key from the token's own kid via a jjwt
  SigningKeyResolver. A token with NO kid - every token in circulation when this
  deploys - is verified under legacy-key-id (v1), so deploying it signs nobody out.
  An unknown kid is refused like a bad signature; no fallback to another key.
  Safe because kid is only a lookup into a fixed local keyring, never a fetch.
- OTP pepper (new): OtpProperties gained secrets/active-secret-id/legacy-secret-id;
  one_time_passcode.key_id records the pepper that hashed each row and verification
  uses that one. Migration V20261207210000__otp_pepper_key_id.sql (additive, nullable).
  A missing pepper id is logged with the id only and surfaces as an ordinary
  verification failure, keeping verification's single uninformative message.
- Start-up now refuses when no pepper exists for the active id, rather than issuing
  codes nobody could ever verify.
- JwtService in all six services moved from a @Value secret-key field to ONE
  @Autowired constructor taking the keyring. Phase-3 lesson applied deliberately:
  one constructor only, and never a second "for tests".
- Found a real gap in that lesson's coverage: document-service and user-service have
  NO context-booting test (slice tests and @WebMvcTest with a mocked JwtService), so
  a missing autowire candidate would have passed every test. Added JwtServiceWiringTest
  to both: the container resolves JwtService itself, and a key written into a
  config-tree directory is carried through to verifying a real token. file-service
  (ApplicationContextTest), management and search (@SpringBootTest) already boot.
- Contract extended for versioned delivery, which the design needed and did not have:
  manifest secrets may declare versions + activeVersion, and a need may declare
  keyringProperty/activeProperty. materialize.ps1 expands a versioned secret into
  <keyringProperty>.<version> files resolved from their own logical ids, and writes
  the active-version selector literally. NO adapter changed - a version is just
  another id - so provider agnosticism is preserved exactly.
- Only the SIGNER declares activeProperty. A verifier holds every key and chooses
  between none of them; giving it a selector would be a lie.
- Two real defects found by running materialize.ps1 rather than reading it: an
  if-expression returning a single-element array unrolls to a string, so .Count threw
  under StrictMode with exactly one version declared (a first rotation); and
  projecting .Name across an EMPTY versions object threw too, which broke all nine
  services in the shipped state. Both fixed and re-verified.
- Verified: -Check passes for all nine services in shipped state. With a v2 declared,
  signer and document-service receive byte-identical v2 material, the verifier gets no
  active-key-id, and the selector file has no trailing newline. Manifest restored to
  shipped state (versions {}), so nothing is pre-declared.
- Tests: authorization-server 28 (10 new JwtKeyRotationTest incl. pre-rotation token
  still verifying, retired key refused, no-kid token accepted, forged and mislabelled
  kid refused, configtree binding both flat and nested); document 60 (6 new
  JwtKeyringVerificationTest, 1 new JwtServiceWiringTest); user 38 (+1); notification
  31 (8 new OtpPepperRotationTest on H2 incl. code emailed before a rotation still
  verifying, null key_id row under legacy pepper, pepper genuinely in the hash);
  file 10, management 49, search 23 unchanged and still passing.
- No secret value generated, replaced or rotated - the defer decision stands. All test
  keys are generated in-test or in a temp directory and are not deployed material.
- Remaining: live rotation proof on running services, then phase 5 dynamic database
  credentials as an optional capability with static fallback. PR #8 still open,
  nothing pushed.
## PARAAAA-14 completion checkpoint 2026-12-08 (operator items cleared)
- Board answered the three-item card: admin DNS "added", establish-durable-identities.py "done",
  offsite backups "later". Verified both claims against the live host before relying on them, then
  completed everything they unblocked in this run. No operator action is outstanding.
- Admin DNS now resolves to the VPS at both authoritative nameservers and at 1.1.1.1/8.8.8.8
  (earlier NXDOMAIN finding is superseded). Issued and deployed the Let's Encrypt certificate for
  npv-admin.pario.ng myself: valid to 2027-03-08, renew --dry-run passed, nginx -t passed. All
  three domains now measured externally: TLS verify 0, 503 maintenance as intended, HSTS and the
  full security-header set on the 503 itself, HTTP 301 to HTTPS.
- The durable provisioner AppRole is on persistent disk, so refresh-provisioner-token.py now mints
  provisioning tokens with NO root token and no operator present. Chain reports usable.
- CORRECTION to the previous run's diagnosis: the expired bootstrap token was not the only thing
  breaking verify-identities.py. It also aborted on an uncaught 403 from DELETE on its own synthetic
  probe, because the npv-provisioner policy grants create/read/update and no delete (confirmed via
  sys/capabilities-self while the token had 86320s left). Fixed in the verifier, not by widening the
  policy: the probe is cleared by writing a new version, and the deletion and history-destruction
  refusals are now asserted as checks. 17 of 17 identity/least-privilege checks pass.
- Both verifiers blamed every 403 on an expired token. That wrong default suspect is what produced
  the previous misdiagnosis. They now call auth/token/lookup-self before attributing a 403 and
  report a policy gap as a policy gap.
- Real recurring defect found and closed: the provisioning token is periodic with a 24h period and
  nothing renewed it, so it lapsed about a day after minting, silently. backup.sh then falls back
  from a consistent Raft API snapshot to a copy of the raft directory, and both verifiers abort.
  The 02:30 UTC run on 2026-12-08 degraded exactly that way. New deployment/scripts/provision/
  schedules.sh installs npv-provisioner-token.timer (01:00 and 13:00 UTC, OnBootSec=10min,
  Persistent) and adds ExecStartPre=- to npv-backup.service so a sealed OpenBao still yields a
  fallback archive rather than none. Verified live through systemd (Result=success), chain usable
  after, both timers enabled, second run a no-op. It also brings the two pre-existing backup units
  into source control; they had existed only on the host.
- Backup now proven at full strength: a fresh archive carries openbao.snap (raft-api-snapshot, gzip,
  73728 bytes uncompressed) instead of openbao-raft.tar, and verify-restore.py passes all 14 checks
  including manifest digests, a 3770840-byte MySQL dump with all six schemas, the Elasticsearch
  snapshot, the document tree, and the absence of runtime secret material.
- Retracted a suspected defect rather than report it: "Snapshot unavailable: IndexError" was my own
  invocation missing the destination argument; openbao-snapshot.py is correct and exits non-zero.
  Likewise backup.sh failing under `sh` is a bash script correctly invoked directly by its unit; all
  sh-invoked scripts are POSIX-clean with no bashisms.
- provisioning-chain.sh called nine expired service identities "9 present". AppRole secret IDs live
  24h/10 uses by design, so it now reports their age and the single re-mint command. All three
  branches (mixed, all-stale, empty) exercised against a scratch tree, real /run/npv-secrets
  untouched.
- Measured at idle: MySQL 240.9MiB/1.5GiB, Elasticsearch 1.048GiB/2GiB, OpenBao 82MiB/512MiB; host
  2.5GiB of 11GiB used, 9.2GiB available, swap 4GiB encrypted 0B used, disk 13GiB of 193GiB.
  Elasticsearch green, 4/4 shards. Infrastructure idles at ~1.37GiB against a 3.35GiB budget.
- External port probe unchanged and correct: only 22/80/443 reachable; 2375, 2376, 3306, 8200,
  8490, 8590-8596, 8900, 9200, 9300 filtered. OpenBao listens on 127.0.0.1:8200 only; MySQL and
  Elasticsearch have no host listener at all.
- Commit eb2a26e pushed to origin/infrastructure/paraaaa-14. All 23 deployed scripts under /opt/npv
  verified byte-identical to their committed blobs, so the repo accurately records the host.
- Deliberately NOT done: no host reboot and no OpenBao container restart. Both seal OpenBao, whose
  unseal keys are operator-held by design, so testing them spends an operator intervention; reboot
  recovery is now one operator command (unseal) and is documented in server-operations.md. MySQL and
  Elasticsearch container-restart persistence was already verified earlier; not repeated.
- STILL OPEN, deferred by the Board: offsite backups. This is the one real gap - the archives and
  the age identity that decrypts them both live on the VPS, so losing the VPS loses both. Everything
  else in the task's Definition of Done is complete and evidenced in
  docs/deployment/infrastructure-validation.md.

## PARAAAA-13 Board instructions applied 2026-12-08 (commit, merge, phase 4 live)
- Board answered the three-decision card: commit onto local dev as-is, merge origin/dev
  into local dev, phase 4 only then stop. All three done this run.
- COMMIT 47421b0: the 293 uncommitted paths landed on dev. 512 files, 5MB. Excluded and
  now gitignored rather than committed: .local-run (2.6GB, 23691 files, browser profiles
  and live-test evidence that can contain tokens), .idea, .claude/settings.local.json.
  infra/openbao/.local (unseal key, root token, AppRole SecretIds) was already ignored and
  stayed ignored. Nothing from phases 1-4 had been committed to any branch before this.
- MERGE 8d6e119: both sides had independently flattened the same 11 submodules, so git saw
  add/add on 902 paths; 47 files had real content conflicts. 23 were line-ending only.
  For JwtService x6, SignedDownloadApi, FileStorageService, CertificateContentService,
  OtpProperties, OtpService and their tests, everything unique to origin/dev was the
  single-secret version that phase 3-4 replaced, so ours was kept.
- origin/dev had ALREADY externalized secrets by a different route: required env vars with
  no fallback default. Merge keeps the configtree import AND adopts that form, so the four
  plaintext secrets still on this branch (DB password, JWT key, Paystack test key, SMTP
  password) are now gone from the tree. All 15 are in infra/secrets/manifest.json, so a
  configured provider satisfies them; with none, start-up fails loudly.
- UPSTREAM DEFECT NOT CARRIED OVER: origin/dev set spring.mail.password to
  ${NPV_DB_PASSWORD}, pointing the mail credential at the database password, which
  reproduces the 535 auth failure root-caused in PARAAAA-10. Resolved to NPV_MAIL_PASSWORD.
- Merge verified: 261 tests across all eight secret-bearing modules, zero failures
  (cdn 22, auth 28, document 60, file 10, management 49, notification 31, search 23,
  user 38). Evidence .local-run/paraaaa-13-merge/build.log.
- DEFECT FOUND BY THE LIVE RUN, fixed in 1247b10: a token naming a key id the deployment
  no longer holds - the ordinary state of any token signed with a retired key - returned
  HTTP 500, not 401. jjwt throws UnsupportedJwtException and the five verifiers' JWT
  filters caught only Exception, handing it to a resolver with no mapping. A client told
  the server is broken never learns to re-authenticate, so a key retirement would look
  like an outage. Same path covered a plain bad signature, which also returned 500 before.
  Each filter now catches JwtException ahead of the catch-all and reports the service's own
  unauthorized exception (already mapped to 401), with one uninformative message.
  New JwtKeyRetirementStatusTest in user-service (4) and document-service (3); confirmed
  they fail with the fix reverted. Suite now 268.
- PHASE 4 LIVE PROOF, 45 checks across the three secrets that cannot be swapped in place.
  All keys throwaway, generated per run; no real secret generated, replaced or rotated;
  the shipped manifest keeps versions {} and was never edited (scratch copies were used).
  JWT, 19 checks over three restarts (real signer 8590 + real verifier 8592, separate
  JVMs): signer stamps kid; verifier accepts; rotation to v2 leaves the token issued under
  v1 verifying; unknown kid 401; kid v2 signed with the v1 key 401; no-kid token still
  verifies under the legacy id; after retiring v1 its token is refused 401.
  Certificate, 19 checks, READ-ONLY on the 5 real certificates (all stamp_key_id NULL,
  issued before versioning - the population a first rotation must not break): stamp code
  identical after rotating the active key and the already-issued certificate still
  verifies; public check accepts the real code, refuses a wrong one, withholds address
  and parties; dropping the retired key changes the code and the original stamp stops
  verifying, which demonstrates why a certificate key is never dropped.
  OTP, 7 checks on real MySQL: row records key_id v1, stores only a 44-char hash; the code
  emailed BEFORE the pepper rotation verifies after it; reuse 400; new codes record v2; a
  row referencing a pepper id no longer held returns 400, not 500. key_id moving to the
  active pepper on consumption is the documented scrub, not a defect.
- The real notification and document schemas were confirmed to carry key_id and
  stamp_key_id, so both phase-4 migrations are applied to real MySQL, not only H2.
- Cleanup verified: disposable auth user deleted (0 rows in both schemas, no session table);
  all OTP probe rows deleted (table empty); 5 certificates unchanged with stamp_key_id
  still NULL; mail went to a local sink on 2525, never to a real address; all throwaway key
  material and captured mail destroyed; ports 8590/8592/8593/8596/2525 left with no
  listener, as at run start; real materialized secrets in ~/.npv/secrets untouched.
- Phase 5 (dynamic database credentials) NOT started - the Board chose phase 4 only.
- Minor, not fixed: re-materializing into an existing directory warns
  "could not restrict permissions ... SeSecurityPrivilege" and leaves the previous ACL;
  a first materialize into a new directory restricts correctly.
- PR #8 still open and unmerged. Nothing pushed: dev is 3 ahead of origin/dev.
## PARAAAA-13 publication checkpoint 2026-12-08 (push authorized)
- Board instructed "proceed to push to origin so all will be meged to main through PR #8". Push executed; the PR #8 part of that premise was stale.
- Pushed dev to origin/dev as a clean fast-forward 487f1eb..e074169 (five commits, 118 files). Verified afterwards: origin/dev and local dev identical, 0 ahead / 0 behind.
- Pre-push verification: no .local-run, secrets.env, openbao init, AppRole or .env path is tracked on the branch; .gitignore covers all of them. Secret-value scan over added lines only: zero hits on PEM private keys, Vault/GitHub tokens, Google/Paystack keys, AWS keys, JWT literals and AppRole secret ids. The 48 name-based heuristic hits are all property names, variable names and throwaway test literals. No application.yml produced a hit, confirming those files now carry only ${VAR} forms.
- PR #8 was ALREADY MERGED on 2026-12-06T06:54:32Z by Temire at head 487f1eb, and origin/main is its merge commit 69bde44. Every earlier record calling PR #8 "open and unmerged" is stale; do not repeat that claim. A merged PR cannot carry new commits.
- The Board opened PR #9 (dev -> main) themselves at 2026-12-08T12:38:04Z, head e074169, base 69bde44, title "Dev", no description, mergeable_state clean. An attempt to open a replacement PR was correctly refused by GitHub as a duplicate for Temire:dev; do not retry.
- Added the missing description as PR #9 comment 7517207611 rather than overwriting the Board's title/body: deployment-breaking requirements first (services now fail to start with no secrets provided, and the two additive migrations V20261207100000 and V20261207210000 must be applied, document-service explicitly since it has no Flyway runner).
- origin/main has three commits dev lacks, all pure merge commits for PRs #6/#7/#8 with no unique content; merge-base is 487f1eb, so PR #9 reverts nothing.
- Merging PR #9 to main was NOT done and remains a Board action, matching how #6/#7/#8 were merged. Phase 5 still not started per the phase-4-only decision. No real secret value generated, replaced or rotated.
- Managed GitHub launcher still cannot resolve git.exe on Windows (it joins the extensionless program name). Patched copy pattern works and is reusable: copy the launcher, extend the executable lookup with .exe/.cmd/.bat, and write it with UTF8Encoding($false) because Set-Content -Encoding utf8 adds a BOM that makes node fail with SyntaxError. Same broker, same capability token, no credential printed or persisted. gh CLI is not installed on this host; use the GitHub MCP tools for PR operations.

## PARAAAA-15 confirmation and PARAAAA-13 closure 2026-12-08
- Board question answered on PARAAAA-15 (comment 7613f605): does the project now use OpenBao
  with values read at start-up, and how can the Board view stored secrets. No code changed.
- Verified in the tree this run, not from the README: the configtree import is present in all
  eight secret-holding services (api-gateway deliberately none); manifest -Check passes for all
  nine (counts 1/2/2/4/4/4/3/3 = 23, matching 23 materialized files); every one of the 15 secret
  properties is a bare ${VAR} with NO fallback default.
- One accurate exception to "fails to start without secrets": app.cdn.link-signing-secret keeps
  ${CDN_LINK_SIGNING_SECRET:} in cdn-service and npv-file-service, so those two boot. Not a hole -
  FileStorageService.signDownload throws under 32 chars and SignedDownloadApi.signatureMatches
  skips any candidate key under 32 bytes, so delivery fails closed and cannot be forged.
- Value-free checks run this session: cdn-service and npv-file-service hold a byte-identical
  app.cdn.link-signing-secret (same SHA-256), and one distinct JWT hash across seven services.
- COULD NOT re-prove live: Docker Desktop GUI starts but com.docker.service is Stopped/Manual and
  Start-Service fails with "Cannot open com.docker.service" - needs elevation from the host
  operator. So local OpenBao (8200) is down and no fresh provider read was possible. Nothing was
  listening at run start except MySQL 3306; all nine backends, both frontends and 9200 were down.
- Material finding for any "production uses OpenBao" claim: the two OpenBao instances do NOT share
  a layout. Local dev is mount npv with paths like shared/jwt, materialized by
  infra/secrets/materialize.ps1. The PARAAAA-14 VPS instance is mount secret/ with
  npv/staging/{infrastructure,backend,validation}/..., materialized by
  deployment/scripts/secrets/service-configtree.py into /run/npv-secrets. App services are not
  deployed on the VPS, so that vault feeds infrastructure/DB credentials only. Reconciling the two
  layouts is deployment work and is NOT in any closed task.
- Resolved a contradiction in these notes: phase 5 "not started" and the README documenting
  dynamic database credentials are both true. The adapter capability (Resolve-NpvDynamicDatabase)
  plus dynamicDatabase blocks for the six DB services shipped in phase 1 as an optional extra with
  static fallback - that is what preserves agnosticism. It is off everywhere and the instance-side
  database secrets engine was never configured. Do not report this as an inconsistency again.
- Board viewing routes recorded in the answer: web UI (ui = true in BOTH configs) at
  http://127.0.0.1:8200/ui locally with the root token from the git-ignored
  infra/openbao/.local/init.json, or on the VPS via an SSH tunnel to 127.0.0.1:8200 then
  https://localhost:8200 (cert covers localhost and 127.0.0.1, unseal required); bao kv get in the
  VPS container with session logging off; or openbao-admin.ps1 verify for names only, no values.
  Agent holds no unseal key and no root token by design.
- PARAAAA-13 PATCHed to done, confirmed status done with completedAt 2026-12-08T18:04:06Z. Closing
  note records phases 1-4 complete and pushed (origin/dev e074169), PR #9 the route to main and a
  Board action, the two migrations and the fail-to-start-without-secrets warning, phase 5 and the
  VPS layout reconciliation left open. No real secret value generated, replaced or rotated.

## PARAAAA-15 VPS database migration and remote access 2026-12-08
- New Board direction replaced the closed OpenBao confirmation scope: apply every DB
  structure the codebase needs to the VPS MySQL, leave a local-only credentials file
  with plain working values and an admin account, and set up remote DB access.
- The four VPS_* bindings are granted again (delivery "api", fetched per run through
  /api/agents/me/secrets/<key>/value). .local-run/npv-ssh-client/audit.cjs still works
  against the pinned ed25519 fingerprint.
- STARTING STATE on the VPS: MySQL 8.4.13 in container npv-data-mysql-1, all six
  schemas already created by PARAAAA-14 and ALL SIX COMPLETELY EMPTY (zero tables).
  Each schema has <schema>_rt (DML only) and <schema>_mig (DDL) accounts.
- KEY CONSTRAINT, it changes how deployment must be done: the runtime account has NO
  CREATE and NO ALTER privilege, proven by a probe that was refused. So ddl-auto=update
  cannot create anything at deploy time; every table and column must be applied ahead
  of the deployment. Hibernate will not fail the boot, it will simply leave the gap.
- Six of nine services need a database. cdn-service, npv-file-service and api-gateway
  have no datasource, no JPA and no entity at all - verified, not assumed.
- METHOD: did not hand-write DDL and did not trust the migration folder (only
  npv-user-service has a Flyway runner; three other services carry SQL that nothing
  executes). Booted each of the six built services against a fresh empty local schema
  (.local-run/paraaaa-15-db/gen-schema.ps1), all six reached "Started", then dumped
  structure plus the rows they seed at first boot.
- Local dev schemas carry debris the current code does not create: npv_management_service
  has leftover document/property_asset tables and npv_search_service a renamed
  issued_search_reports. Confirmed against @Table/entity sources that nothing references
  them, so they were deliberately NOT carried to the VPS.
- APPLIED to the VPS: 30 tables - authorization 4, user 5, document 7, management 10,
  search 3, notification 1. Column and index MD5 signatures computed identically on
  both sides match for all six schemas, across MySQL 8.0.36 -> 8.4.13.
- Seeded reference data carried deliberately, because the runtime account cannot run the
  DDL-time initialization that creates it: 3 roles + roles_seq, 2 subscription types,
  2 plans (BASIC PLAN, ONE TIME SEARCH) + 2 cycle mappings, coordinates_seq,
  payment_logs_seq, search_payments_seq, the 7-row Flyway history for npv-user-service
  and platform_settings support_email=info@pario.ng. Seeding was verified idempotent by
  comparing a one-boot schema against the many-restart dev schema.
- The four "apply explicitly" migrations are SATISFIED BY CONSTRUCTION on a fresh schema
  and were correctly NOT run: certificate_of_submission.stamp_key_id varchar(64) NULL
  exists, one_time_passcode.key_id varchar(64) NULL exists, document.document_type enum
  already carries AGENT_AFFIDAVIT (note: ordered before OTHER, not appended as in the
  file - harmless, values are stored by name), and subscriptions has no legacy
  amount/subscription_cycle/subscription_type column at all so nothing needs widening.
- END-TO-END PROOF with the real deployment credentials: the configtree values the
  services will actually use (jdbc:mysql://mysql:3306/<schema>, user <schema>_rt) log in
  and see 5/7/10 tables respectively. No credential value was printed.
- REMOTE ACCESS: docker CANNOT publish a host port for a container on an internal
  network - a ports: entry was added, validated, applied and produced no listener, so it
  was reverted and the compose file restored to its original sha256
  737f3580a05408558282f8958d7b2d5328bb97f705fa7f8dd07214e9dc001ef0. Instead installed
  systemd unit npv-mysql-tunnel: socat on 127.0.0.1:3306 only, forwarding through
  /usr/local/bin/npv-mysql-tunnel-connect which resolves the container IP PER CONNECTION
  so a restart cannot leave a stale target. enabled + active; survived a container
  restart with no intervention (the restart reused 172.20.0.3, so the changed-IP path is
  by design rather than observed).
- Port 3306 is NOT open to the internet. ufw still allows only 22/80/443 and the data
  network is still internal. Access requires an SSH session, which is what the Board's
  answer "A" asked for; no firewall port was opened.
- Verified the operator's own path end to end FROM THIS WINDOWS HOST over the internet:
  ssh -L 13306 -> 127.0.0.1:3306, root@% login to MySQL 8.4.13, all six schemas and both
  seeded plans visible. .local-run/npv-ssh-client/tunnel-test.cjs.
- Credentials file written to C:\Users\iremi\.npv\vps-mysql-access.md, outside any git
  repository, ACL reduced to the owner only. Holds the plain admin password (64 chars)
  plus Workbench/DBeaver/CLI steps. Assembled by make-creds.cjs, which renders the value
  straight from the server into the file - it was never printed, never put on a command
  line and never entered any transcript. Per-service account passwords were deliberately
  NOT copied into it. Applied SQL baseline archived at
  C:\Users\iremi\.npv\npv-db-baseline-20261208 as well as .local-run/paraaaa-15-db.
- Harness notes for the next run: dash mis-parses a long quoted string that straddles its
  8 KiB stdin read boundary, so use audit-bash.cjs (bash -s) for generated scripts and
  emit long base64 in chunks; `docker exec -i` inside a script delivered on stdin will
  swallow the rest of that script, so give query helpers < /dev/null and keep -i only for
  an explicit file redirect; and an ssh2 port forward will deadlock behind execFileSync -
  use spawn.
- NOT done, flagged: ddl-auto is still `update` in all six services, which is wrong for a
  deployment whose runtime account has no DDL rights - it should be none/validate, but
  that is an application config change outside this task's ask. Offsite backups remain
  deferred, so the encrypted archives and their age identity are both still on the VPS.

## PARAAAA-16 runtime-account DDL privileges and PARAAAA-15 closure 2026-12-09
- Board direction: close PARAAAA-15 and expand the apps' MySQL service account so the
  DDL config works. Read the request precisely: the <schema>_rt accounts ALREADY held
  SELECT/INSERT/UPDATE/DELETE/EXECUTE, so the literal "update privilege" was a no-op.
  The real gap was the one named by "the DDL config on the apps" - five of the six DB
  services run spring.jpa.hibernate.ddl-auto=update, which needs DDL rights.
- This is the opposite of the PARAAAA-15 recommendation (move ddl-auto to
  validate/none). The Board chose to keep the application config and widen the database
  account instead; recorded in DECISIONS.md. No application file was changed.
- BEFORE, proven in this run rather than assumed: CREATE TABLE as each of the six
  runtime accounts was refused with ERROR 1142 CREATE command denied. 12/12 pre-change
  checks behaved as expected. Evidence .local-run/paraaaa-16/probe-pre.sh output.
- APPLIED: GRANT CREATE, ALTER, INDEX, REFERENCES ON <schema>.* TO '<schema>_rt'@'%'
  for all six schemas, then FLUSH PRIVILEGES. The six *_mig accounts were not touched
  and were re-verified unchanged (full DDL set including DROP).
- Exactly four privileges, mapped to what ddl-auto=update emits: CREATE (new table or
  sequence table), ALTER (ADD COLUMN / ADD CONSTRAINT), INDEX (CREATE INDEX, ADD
  UNIQUE), REFERENCES (foreign keys). DROP and TRUNCATE withheld on purpose -
  ddl-auto=update never drops, so withholding them costs nothing and keeps a
  misconfiguration or a compromised service from destroying data. CREATE TEMPORARY
  TABLES and LOCK TABLES also not granted; schema update does not use them.
- AFTER, 54/54 checks, run AS each runtime account with the credentials the deployed
  services actually use (/run/npv-secrets/backend/<service>/, read on the server, never
  printed): CREATE TABLE x2, ALTER TABLE ADD COLUMN, CREATE INDEX, ADD CONSTRAINT
  FOREIGN KEY and INSERT all succeed; DROP TABLE and TRUNCATE still refused.
- Probe tables then removed with the admin account and the database proven back to its
  exact PARAAAA-15 baseline: 0 probe tables left, counts 4/5/7/10/3/1 = 30, seeded rows
  intact (3 roles, 2 subscription types, 2 subscriptions).
- Consequence worth carrying forward: additive entity changes now self-apply at start-up,
  but removals and renames still do NOT - Hibernate update leaves the old column and a
  rename shows up as a second column. npv-user-service is the exception: it declares no
  ddl-auto at all, so with a non-embedded datasource Hibernate does no DDL there and its
  schema comes from Flyway. Flyway now has what it needs for additive migrations, but a
  future migration containing a DROP will fail under the runtime account and must be run
  through npv_user_service_mig.
- Security note recorded, not a blocker: this narrows the PARAAAA-14 separation of duty.
  A SQL-injection flaw or compromised service can now alter schema within its own
  schema, not just read and write rows. Still confined to one schema, still cannot drop.
- PARAAAA-15 deliverables re-verified still healthy this run: npv-mysql-tunnel enabled
  and active with socat listening on 127.0.0.1:3306 only, ufw still 22/80/443 only,
  npv-data-mysql-1 up and healthy. The two npv-user-service dirs under
  /run/npv-secrets/backend are a harmless stale generation - every service has a stable
  symlink to the current one, and both user-service dirs hold the same username, url and
  password (identical SHA-256). Not a defect; do not "fix" it.
- Operator file C:\Users\iremi\.npv\vps-mysql-access.md updated in place (sections 7 and
  8 said "no CREATE and no ALTER", which this change made misleading). Edited without
  printing its contents; ACL still owner-only. Durable record of the privilege change at
  C:\Users\iremi\.npv\npv-privileges-20261209 (README.md plus reversible grant-ddl.sql).
- PARAAAA-15 closed done. Its three deliverables were already complete and reported; its
  one open recommendation is what this task resolved. Still open and in NO task: the app
  services are not deployed on the VPS, the two OpenBao layouts are unreconciled, offsite
  backups remain deferred by Board decision, and PR #9 to main is a Board action.