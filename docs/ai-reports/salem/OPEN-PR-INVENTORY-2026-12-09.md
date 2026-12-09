# Salem — Open PR and branch inventory

Date: 2026-12-09
Repository: vbv83557-arch/SAMASSVOD
Current main: eaf514d98a35ae51e69c3882c90e7285f99805da
Main CI: #48320914450 SUCCESS

## Open PR inventory

| PR | Head | Base at PR | Scope | Compare main...branch | Latest known exact-head CI | Decision |
|---|---|---|---|---|---|---|
| #71 | c3167c78cc95bbd960fdf2ce11508fff93bba8cb | 5ac84e77be64f5ea1dbf701a7fb4e031cda6eb5a | 8 documentation files | 22 ahead / 39 behind | #47683598648 SUCCESS (stale) | Preserve; historical docs need content reconciliation before any merge |
| #83 | 33da670f9d2b03b79be4ccd33ed89c731aa4ed5d | 66889b2deef652128bfe326e567bee42e2ffbc18 | 4 documentation files | 14 ahead / 28 behind | #47822999597 SUCCESS (stale) | Preserve; do not merge automatically |
| #91 | 00094e9c2d087d762efbc73c6b4f3fd96e328513 | 37cc5d06b3c53fda67fa376aaf438b93b57763ed | Favorites/Recent DB tests + AI-009 report | 8 ahead / 19 behind | #48015001850 FAILURE; no step summaries | Unique DB-test slice; needs current-main merge, fresh CI and remaining Prompt 14 coverage review |
| #99 | 8e7814a16245537dc8d5c1de7515b813704040b9 | 37cc5d06b3c53fda67fa376aaf438b93b57763ed | Dashboard/More UI tests + historical secondary-chatgpt report | 20 ahead / 19 behind | #48014995198 FAILURE; no step summaries | Preserve; needs current-main merge and fresh CI; keep historical report path untouched |
| #113 | cfef28eb99a11cc80555a3ebc8220e94e1d25635 | 37cc5d06b3c53fda67fa376aaf438b93b57763ed | 11 documentation files | 13 ahead / 19 behind | #48008246866 SUCCESS (stale) | Preserve; docs overlap requires reconciliation |
| #122 | c9a5165bbfa628a48ffc5ac0127e7ddadc6fedc3 | e55083a6ecc9b779c1acdd81cc367c14a1578be3 | 13 documentation files | 1 ahead / 12 behind | #48245237386 FAILURE; no step summaries | Preserve; reconcile unique documentation with current status before merge |
| #127 | 7b4392130d92eabaa3a28fa312f5526093b4516a | a239aa3371ba0298b01244200ac54d28776bd190 | AI-019 backup/restore code + tests + report | 31 ahead / 4 behind | #48309836708 SUCCESS | CHANGES_REQUIRED; Ali owns two settings/rollback fixes; no merge |
| #134 | f5daba6a5b4af93ade36426329c3d7decac844e4 | a239aa3371ba0298b01244200ac54d28776bd190 | Salem operating docs and review reports | 26 ahead / 4 behind at snapshot | #48323138696 SUCCESS on exact snapshot HEAD | Draft; this inventory row is a historical snapshot; later docs-only corrections need fresh CI |

## Guardrails

- PR #132 (KH-001 report) and #133 (KH-002 report) were accepted as audit-only reports and merged. Their production findings remain open.
- PR #124 and #131 are merged as recorded in the execution status.
- No branch or historical report was deleted.
- A green run on an old head is not evidence for current main compatibility. mergeable=true is not acceptance.
- PR #91/#99 remain distinct test-only work; do not collapse or delete them. PR #71/#83/#113/#122 preserve historical documentation and require careful content reconciliation.
- AI-019 / PR #127 remains the active Ali implementation priority. AI-020 and further remediation work remain blocked until Salem accepts and merges AI-019.


## CI refresh — 2026-12-09

- Main CI #48320914450: SUCCESS on main eaf514d98a35ae51e69c3882c90e7285f99805da.
- PR #134 CI #48323138696: SUCCESS on exact snapshot HEAD f5daba6a5b4af93ade36426329c3d7decac844e4. Unit tests, Android Lint, Debug APK and artifact upload succeeded; Signed Release was SKIPPED for pull_request. The report row records the state before the latest documentation correction; a fresh CI run is required on the final HEAD.


## Refresh — after AI-019 round-three review — 2026-12-09

- Current main: `eaf514d98a35ae51e69c3882c90e7285f99805da`; main CI #48320914450 SUCCESS.
- PR #127 current reviewed HEAD: `71e5d89a89855693a80d2e2f0c9354fbe3f42bcd`; exact-head CI #48328641316 SUCCESS; Debug artifact #16296878991. Decision CHANGES_REQUIRED due to account metadata rows introduced by a failed Full/Incremental restore surviving rollback. Ali owns the same branch/PR; correction is recorded in Issue #77 comment 7555470430.
- PR #135 current HEAD before this documentation refresh: `9d4875505a8a2c2004ef96fd400b8f21c2d2b040`; exact-head CI #48329470463 SUCCESS. This PR is docs/team-onboarding only and its current branch is based on main. New status corrections are being appended; rerun CI on the final updated HEAD before merge.
- PR #134 remains an older overlapping draft and is preserved; do not merge it. No historical branches or reports are deleted.


## Refresh — team reassignment and latest AI-019 review — 2026-12-09

- PR #135 (Salem team/task documentation): HEAD `a70ba61af1849b76e969dab2f4bdbcd3f1050119`, base main `eaf514d98a35ae51e69c3882c90e7285f99805da`, 40 commits ahead / 0 behind, 15 documentation/report paths only. Exact-head CI #48335842185 was IN_PROGRESS at last check. Keep Draft/Open until success and final diff review.
- PR #127 (Ali AI-019): current HEAD `a40ba8e799bbb2e031db9ec0ae06b9c716bef47f`; exact-head CI #48331712846 SUCCESS. Salem rechecked BackupManager, ScanDatabase and BackupRestoreIntegrityTest and confirmed account metadata rollback finding remains unfixed. PR comment #7556074993 and Issue #77 comment #7556076015 record the correction request. CHANGES_REQUIRED; no merge/AI-020.
- Team: Saud paused temporarily; Khaled now owns ten execution tasks KH-003..KH-012 after transfer of SD-001..SD-005. Official mapping/order in `docs/AI_TEAM_ROLES_AND_TASKS_AR.md`; Saud's SD-001 analysis preserved at Issue #77 comment #7555637859.
- PR #134 remains preserved as an older overlapping Draft; do not delete or merge it. Reconcile after #135 acceptance.


## Current refresh — team reassignment and exact PR status — 2026-12-09

- Current main: `eaf514d98a35ae51e69c3882c90e7285f99805da`; main CI #48320914450 SUCCESS.
- PR #135: `ai/salem/team-onboarding-saud-khaled`, HEAD `c63de7d9c5cfb716974ed610743953181dae6ae7`, 47 ahead / 0 behind, 15 documentation/report paths only. Exact-head CI #48336466035 IN_PROGRESS (Android Lint was running at last check). Draft/Open; no merge until exact-head success and final diff review.
- PR #127: Ali-owned AI-019, HEAD `a40ba8e799bbb2e031db9ec0ae06b9c716bef47f`, CI #48331712846 SUCCESS, Debug artifact #16299711682. Still CHANGES_REQUIRED: failed Full/Incremental restore can leave newly inserted account metadata rows; correction and tests are required on same branch/PR. No AI-020 or merge.
- PR #134: older overlapping Salem documentation Draft; preserve, do not merge until unique content is reconciled with #135.
- PR #91 and #99: unique test slices, old branches/CI; preserve and reconcile with current main before any merge. PR #71/#83/#113/#122 are historical documentation branches; preserve until unique content has been compared and retained.
- Saud is PAUSED. Khaled owns KH-003..KH-012; KH-003 is the only active task and begins with analysis/test plan only. No new KH implementation branch is accepted before Salem confirms file ownership.
