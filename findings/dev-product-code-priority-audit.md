# Dev product-code priority audit

Date: 2026-11-20  
Branch: `dev` at `64b3a742541560776fa32c352421b539a68da707` (`origin/dev`)  
Scope: product code only. QA, tests, builds, and operational readiness are excluded.

## Checkout evidence and audit limits

The root repository records ten backend services and `frontend/npv-web` as Git submodules, but has no `.gitmodules` file. Their working directories contain source files without service-level Git metadata, so pinned service commits and local source overlays cannot be compared or committed from this checkout. `frontend/npv-web-admin` and `.idea/` are untracked; the admin app is not tracked on `dev`. The prior branch's `findings/` reports are absent from `dev`. Existing source files are useful for inspection, but task-history claims cannot be verified against pinned submodule commits.

The branch switch required local Git setting `core.protectNTFS=false` because `dev` contains two `:Zone.Identifier` paths that Git for Windows rejects by default. Those paths were not edited.

## Remaining product-code work, ordered

| Priority | Slice | Evidence and completion target |
|---|---|---|
| P0 blocker | Restore reviewable service/frontend source on `dev`, including the admin frontend | Missing `.gitmodules`; service directories lack independent Git metadata; admin frontend is untracked. Restore correct repositories and pinned revisions without losing existing source changes. |
| P0 | Enforce owner and role access consistently | Feedback requires private owner records; history/source inventory reports permissive gateway/service rules, caller-ID read paths, and broad admin access. Apply existing JWT contract and approved `USER`/`ADMIN`/`SUPER_ADMIN` policy to owner reads, files, admin actions, consent projections, and search/report APIs. Keep approved public/paid fields and future-only consent withdrawal. |
| P0 | Make upload storage ownership server-derived | Accepted slice resolves JWT subject through `UserServiceClient` and ignores request `userId`; local source exists but is not reviewable as a tracked service diff. Restore tracked file-service checkout and preserve claims/grants; make no route-grant changes in this slice. |
| P1 | Complete admin review and document management | History says reviewer queue, status/reason history, certificate owner view, and loader repair were implemented/accepted; dev has no tracked admin app. Restore it and complete document list/uploader category, authorized previews, profile-to-property navigation, correction/resubmission history, and reviewer transitions. |
| P1 | Complete account lifecycle and email verification | Client requested verification emails and controlled admin provisioning. Add verified-email state/flow, recovery, and invitation-only admin onboarding using the existing auth contract. |
| P1 | Complete deletion/archive lifecycle | Board direction: soft delete, retain 30 days, then compressed archive retrievable by privileged users; CDN owns retention and short-lived links. Implement owner/admin deletion, public-search exclusion, archive retrieval, retention timing, and short-lived links across document and CDN/file services. |
| P1 | Reconcile submission and certificate details | Required: survey plan, one financial record, seller/buyer and submitter contact, conditional agent affidavit. History reports contact/affidavit and certificate work, but it is not reviewable against dev-pinned source. Reconcile UI/API/storage and certificate fields to client requirements. |
| P1 | Complete owner dashboard and asset activity | History reports owner-scoped asset/search counts and error/empty UI, not verifiable against dev-pinned source. Ensure owner scoping, loading/empty/failure/retry states, and document activity. |
| P1 | Complete search and paid-report path | Approved policy requires plan or certificate search, anonymized free results, consent for paid details, city-level location, future-only withdrawal. History reports consent/payment/snapshot work; sample PDF fields remain unverified. Verify identifiers, payment ownership, consent at issuance, free-field limits, and report fields in tracked source. |
| P2 | Finish aggregate data portal | Client requested counts by record/type/location, average values, search and overlap trends, and additions in 30 days. Confirm formulas and privacy thresholds; show unavailable/insufficient-data states and avoid identifying output. |
| P2 | Refresh customer and admin UI/UX | Client requested clearer upload progression, survey-field help, improved copy and dashboard clarity. Prior-branch notes proposed existing NPV purple, Satoshi, warm neutral surfaces, responsive shell, and a clearer submission stepper; these notes are absent from dev and no approved redesign spec is present. After source restoration, inventory both apps and redesign one journey at a time: submission/workspace shell, search/report, dashboard/assets, account, then admin review. Preserve API behavior and request Board visual acceptance after each slice. |

## Proposed implementation sequence

1. Restore `.gitmodules` and reviewable submodule checkouts on `dev`, including the admin frontend.
2. Reconcile JWT-subject upload ownership in the tracked file-service checkout.
3. Implement owner/role enforcement and privacy projections before further public-data expansion.
4. Complete deletion/archive and email/account lifecycle slices.
5. Reconcile submission, review/certificate, dashboard, and search/report journeys to client requirements and approved policy.
6. Deliver the UI/UX redesign in visually reviewable slices, beginning with property submission and responsive workspace shell.
7. Implement data-portal metrics after metric definitions and privacy thresholds are settled.

## Not included

No QA, build/test execution, PDF extraction, runtime validation, deployment work, production calls, commits, or pushes were performed for this audit.
