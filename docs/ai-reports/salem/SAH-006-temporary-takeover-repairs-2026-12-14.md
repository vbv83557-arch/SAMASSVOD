# SAH-006 — Temporary takeover: KH-017 and SD-006 repairs

**Date:** 2026-12-14  
**Owner:** Salem  
**Base production SHA:** `668ec83928a0dcf7e522b9e0d98eae6942281d70`  
**Coordination:** [Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77)

## Scope and authority

The project owner explicitly requested Salem to temporarily take over implementation while the regular team is unavailable. This report records only the two concrete findings repaired in their existing owner branches. No production `main` edit, merge, force-push, branch deletion, or historical-report deletion was performed.

## KH-017 / PR #178 — More Hub production renderer

**Owner branch:** `ai/khaled/prompt-5-more-hub`

### Changes
- Detached the shared renderer's content LinearLayout from its inner ScrollView before returning it for insertion into the SideDrawer's existing ScrollView, preventing the Android "child already has a parent" exception.
- Separated feature-card root tags into `more-hub-card-*`; child title/description/status tags retain `more-hub-feature-*`.
- Added a parent-detachment regression assertion.
- Android CI on HEAD `56d9b705b6c82c7318177c88a1beb7c6863ef6ce` failed in PR and Push; CodeQL passed. Source inspection found renderer tests still selecting card roots using the old tag prefix.
- Updated card selectors in `MoreHubUiRendererTest` to use `MoreHubUiRenderer.CARD_TAG_PREFIX`; child selectors remain unchanged.

**Current report-bearing HEAD:** `232561f3255b1713b0862ea15b5d99277b8678a5`  
**Current exact-head CI:** Android PR #49250419777 and Push #49250411513 in progress; Dynamic #49250411801 in progress. No PASS is claimed for this HEAD.

## SD-006 / PR #201 — Path Scan inventory/fingerprint consistency

**Owner branch:** `ai/buffy/sd-006-path-scan-prune`

### Changes
- Added `ScanDatabase.commitRemotePathScan` to atomically publish a completed path scan's inventory rows, item fingerprints and folder fingerprints in one SQLite transaction.
- Removes stale item/folder fingerprints only within the scanned root; preserves the root directory row and all records outside the root.
- Rejects inventory/fingerprint paths outside the requested root.
- Updated `RemoteLibraryScanner.scan` to publish the folder fingerprints from the completed checkpoint through the atomic method.
- Added regressions for changed nested content under an unchanged direct folder entry, subsequent SMART subtree reuse, and preserving fingerprints outside the target root.
- Reviewed the full seven-file PR diff, including `RemoteLibraryScanner`, `RemoteScanService`, `ScanControlGate`, `ScanDatabase`, tests and owner report. No additional functional blocker was identified in this pass.

Previous implementation/report HEAD `956b32c191264352fd8516c1ffdc1ab15e3cc323` passed Android PR #49249271655, Push #49249261178 and Dynamic/CodeQL #49249261606. This evidence is not carried forward after the report update.

**Current report-bearing HEAD:** `664b7ae1503d34c1fd21bf053eba49dc5785a2dc`  
**Current exact-head CI:** Android PR #49250575271, Push #49250566080 and Dynamic #49250566337 in progress. No PASS is claimed for this HEAD.

## Other reviewed queue state

- #171 AI-032: ACCEPTED for presentation component only; current recorded exact-head Android PR/Push and CodeQL passed.
- #176 KH-015 and #177 KH-016: ACCEPTED; current recorded exact-head Android PR/Push and CodeQL passed.
- #200 SD-008: ACCEPTED; current recorded exact-head Android PR/Push and CodeQL passed.
- #203 SAH-004: ACCEPTED; current recorded exact-head Android PR/Push and CodeQL passed.
- #202 SAH-003: report-only; current recorded exact-head Android PR/Push and CodeQL passed.
- #204 SAH-005: Android PR and Dynamic/CodeQL passed on `972f64f3687186a3df83de40d8b2262eace2f6de`, but Push failed. Do not claim complete CI; revalidate after the accepted SAH-004 workflow change is available on main and the docs branch is normally synchronized.
- Historical merged PRs #172, #182, #183, #184 and #199 remain merged. No revert.

## Verification limits and next gate

- No local Gradle/JDK build is claimed.
- Android physical device, live SAF provider, live OpenList, playback, install/upgrade and real backup/restore remain NOT_RUN under Prompt 17.
- No PR has been merged by this takeover.
- Recheck both current report-bearing exact HEADs. Only after all required checks complete, review any new diff, update the issue register/roadmap/handoff, and then follow the one-PR-at-a-time merge gate with Main CI after each merge.


## Exact-head CI and review decisions — 2026-12-14

### KH-017 / PR #178
- Exact report-bearing HEAD: `232561f3255b1713b0862ea15b5d99277b8678a5`.
- Android PR run #49250419777: SUCCESS; Android Push run #49250411513: SUCCESS; Dynamic/CodeQL run #49250411801: SUCCESS.
- Salem decision: **ACCEPTED** for KH-017 at this exact HEAD.
- Merge order dependency: merge AI-032/#171 first; then normal-sync #178 and rerun Android PR/Push/CodeQL on the resulting exact HEAD before merging #178.
- Signed Release is skipped by PR workflow policy.

### SD-006 / PR #201
- Exact report-bearing HEAD: `664b7ae1503d34c1fd21bf053eba49dc5785a2dc`.
- Android PR run #49250575271: SUCCESS; Android Push run #49250566080: SUCCESS; Dynamic/CodeQL run #49250566337: SUCCESS.
- Salem decision: **ACCEPTED** for SD-006 at this exact HEAD.
- Signed Release is skipped by PR workflow policy.

### Remaining review and merge gate
- #171 AI-032, #176 KH-015, #177 KH-016, #200 SD-008, #202 SAH-003 and #203 SAH-004: current PR heads have Android Unit/Debug and Dynamic/CodeQL SUCCESS; signed release is skipped in PR workflows.
- #204 SAH-005: Android PR and Dynamic/CodeQL SUCCESS on `972f64f3687186a3df83de40d8b2262eace2f6de`; Android Push previously failed. Failed jobs were rerun (attempt 2) on the same SHA and were still IN_PROGRESS at this report update. No PASS is claimed for the retry.
- Ali and Khaled queue-complete declarations are recorded. Saud's personal QUEUE_COMPLETE is still unverified; the earlier closure comment was authored under the repository owner's account. The merge gate therefore remains closed.
- No merge was performed; production main remains `668ec83928a0dcf7e522b9e0d98eae6942281d70`.
- Prompt 17 physical-device/live SAF/OpenList/playback/install-upgrade/backup-restore remains NOT_RUN. No local Gradle run is claimed.


---

## Final reconciliation — 2026-12-14 (append-only)

### Current production and delegated queue closure
- Production `main` remains `668ec83928a0dcf7e522b9e0d98eae6942281d70`; no merge was performed by this report update.
- Ali QUEUE_COMPLETE: Issue #77 comment 7647411679.
- Khaled QUEUE_COMPLETE: Issue #77 comment 7647487867.
- Saud's scope was closed through the repository owner's explicit delegation to Salem in Issue #77 comment 7693720973. Record this as `SAUD_SCOPE_TAKEOVER_COMPLETE`; do not attribute a personal queue-complete statement to Saud. Historical branches #179/#180/#181 remain preserved.

### Final accepted repair heads
- KH-017 / PR #178: ACCEPTED on `232561f3255b1713b0862ea15b5d99277b8678a5`; Android PR #49250419777 SUCCESS, Push #49250411513 SUCCESS, Dynamic/CodeQL #49250411801 SUCCESS. Salem's review: PR comment 7693469313.
- SD-006 / PR #201: ACCEPTED on `664b7ae1503d34c1fd21bf053eba49dc5785a2dc`; Android PR #49250575271 SUCCESS, Push #49250566080 SUCCESS, Dynamic/CodeQL #49250566337 SUCCESS. Salem's review: PR comment 7693470053.

### Other batch decisions
- #171 AI-032: ACCEPTED for presentation component only; #176 KH-015: ACCEPTED; #177 KH-016: ACCEPTED; #200 SD-008: ACCEPTED; #203 SAH-004: ACCEPTED. #202 SAH-003 remains a Salem report-only PR.
- SAH-005 / PR #204 latest pre-reconciliation HEAD `972f64f3687186a3df83de40d8b2262eace2f6de`: Android PR #49236592914 SUCCESS, Push #49236589399 SUCCESS, Dynamic/CodeQL #49236590311 SUCCESS. This supersedes the earlier note that the push retry was still running.

### This report's current exact-head verification
- Current report-bearing HEAD before this appendix: `c4007c913e2963b90e02f3c7214ac679719e2129`.
- Android PR #49252315873 SUCCESS and Android Push #49252304244 SUCCESS on that exact HEAD.
- Dynamic/CodeQL result for this exact HEAD was not available in the verification snapshot; no PASS is claimed for it. Any new report commit requires fresh exact-head Android PR/Push/Dynamic verification.

### Merge gate
No merge is authorized by this report alone. Review the complete diffs and exact-head checks for every PR; merge one PR at a time and wait for Main CI success after each merge. Respect the dependency #171 before #178. Prompt 17 real-device/live SAF/OpenList/playback/install-upgrade/backup-restore remains NOT_RUN.


---

## Reconciliation of latest report-bearing commit and CI — 2026-12-14 (append-only)

- The report-bearing branch HEAD immediately before this appendix was `3e48141df831d0bb3671f228b4708f38f729da8c`.
- Android PR workflow run #49266089122: SUCCESS on that exact SHA.
- Android Push workflow run #49266082623: SUCCESS on that exact SHA.
- I could not verify a Dynamic Analysis / CodeQL run matching that exact SHA from the workflow-run evidence currently retrievable. Its state is **NOT_VERIFIED**, not PASS.
- This appendix changes the report and therefore creates a new report-bearing HEAD. The Android PR/Push and any Dynamic/CodeQL evidence must be checked again against the resulting SHA; no predecessor result is carried forward.
- No local Gradle build, physical-device test, live SAF/OpenList test, playback, install/upgrade, or real backup/restore test is claimed. Prompt 17 remains NOT_RUN for those items.
- No production `main` edit, merge, force-push, or historical branch/report deletion was performed.


---

## Correction — SAH-005 current head and SAH-006 rerun state (2026-12-14; append-only)

### SAH-005 / PR #204
The earlier paragraph above describes the predecessor head `972f64f3687186a3df83de40d8b2262eace2f6de` and is retained as historical evidence. The current PR head is `ab05e2b093b3c52ccec4bb052a7b45bd02fb9bac`:
- Android PR #49265965231: SUCCESS.
- Android Push #49265959904: SUCCESS.
- Dynamic/CodeQL for this exact head: NOT_VERIFIED; no matching run was confirmed in the available lookup.

### SAH-006 / PR #205
- Report-bearing HEAD immediately before this correction: `e01b68a7e7be39c0041f36652391b3953183848a`.
- Android PR #49270030684 and Android Push #49270023901 were IN_PROGRESS when checked. No result is claimed for either run in this historical snapshot.
- This correction creates another report-bearing commit. All checks must be verified again on its resulting exact SHA; predecessor results are not inherited.



---

## Final exact-head reconciliation — 2026-12-14 (append-only)

### SAH-006 / this report
- Previous report-bearing HEAD: `b5f4280f6b2adb3902a1e0a43583c020c7918167`.
- Android PR #49270289219: SUCCESS.
- Android Push #49270280388: SUCCESS.
- Dynamic/CodeQL #49270280785: SUCCESS on the same exact HEAD.
- Signed Release: SKIPPED by pull_request policy.
- This append-only update creates a new report-bearing HEAD; no predecessor check is carried forward.

### SAH-005 / PR #204
- Current pre-reconciliation HEAD: `453e0422905830c1e01ffff71b5b3c894dcf8cc0`.
- Android PR #49270868739: SUCCESS.
- Android Push #49270858322: SUCCESS.
- Dynamic/CodeQL #49270858164: SUCCESS on the same exact HEAD.
- A further append-only documentation reconciliation was committed to the SAH-005 branch; its new exact-head checks are pending and must be verified separately.

### Batch disposition
- ACCEPTED: #171 (presentation component only), #176, #177, #178, #200, #201, #203.
- #202 is a Salem report-only review record.
- #204 is Salem's append-only project-documentation reconciliation.
- #205 is Salem's report-only takeover record.
- #178 remains dependent on #171: merge #171 first; after Main CI succeeds, the #178 owner must normal-sync main and rerun exact-head Android PR/Push/Dynamic before its merge.
- Team closure remains Ali QUEUE_COMPLETE (#77 comment 7647411679), Khaled QUEUE_COMPLETE (#77 comment 7647487867), and owner-delegated Saud scope takeover (#77 comment 7693720973). Preserve historical #179/#180/#181 branches.
- Production main remains `668ec83928a0dcf7e522b9e0d98eae6942281d70`; no merge occurred in this checkpoint.

Prompt 17 physical-device Android, live SAF/OpenList, playback, install/upgrade, and real backup/restore remain NOT_RUN. No local Gradle or device test is claimed.


---

## Current-main reconciliation — 2026-12-14 (append-only)

- Production main is now `583587f30bc47a149c56cef1e788e329c7af6403`. Android Main CI #49366289491 and Dynamic/CodeQL #49366283709 both completed SUCCESS on this exact SHA.
- This document remains the historical SAH-006 record of Salem's explicitly delegated, report-only takeover review for KH-017 and SD-006. It does not replace the owners' implementation branches or claim any new implementation work.
- Before synchronization, PR #205 report-bearing HEAD was `9fbb9703e312f2715ed23d1258105b31986579b6`: Android pull_request #49272774904 SUCCESS, Android push #49272762351 SUCCESS, and Dynamic/CodeQL #49272762910 SUCCESS. These results apply only to that predecessor SHA.
- PR #205 is synchronized with current main through a two-parent merge commit. Current-main operational documents are retained as the tree baseline; this historical report is preserved and clarified here. No teammate-owned branch, production source, workflow, application identity, signing, database, user data, OpenList, authentication, or session code is changed.
- This synchronization creates a new exact HEAD. Android PR, Android Push, and Dynamic/CodeQL must be verified again on that exact resulting SHA; no predecessor result is carried forward.
- PR #205 remains OPEN and Draft. This reconciliation is not merge authorization. Final Salem review and the project batch/merge gate remain required.
- Prompt 17 physical-device, live SAF/OpenList/auth/session, playback, install/upgrade, and real backup/restore remain NOT_RUN unless a separate real test report is recorded.



---

## Current-main synchronization correction — 2026-12-15 (append-only)

- Production `main` at synchronization: `a80c07be313b879a67dca04d470658c4f2e8812e`, created by Merge Commit for PR #204 / SAH-005.
- The prior SAH-006 branch head `7f0f980297b4a2f25bb115fafe7002a74c6b5fe4` was 7 commits ahead / 45 behind the new production main; its earlier exact-head CI evidence is historical and is not transferred.
- Salem-owned branch `ai/salem/SAH-006-temporary-takeover-repairs` was synchronized by a normal two-parent merge commit `1fdac6b20affc9bd60892f73139a6d7a232f198a`. First parent is the exact production main SHA above; second parent preserves the previous SAH-006 branch history. No force-push, rebase, squash, teammate-owned branch edit, or production-main write was performed.
- The merge tree retains current-main files and the existing SAH-006 report. The expected PR comparison after synchronization is report-only: one added Salem report file, zero deletions, and no application, test, workflow, infrastructure, database, signing, identity, OpenList, authentication, session, or user-data changes.
- This synchronization commit is not the final report-bearing HEAD: this append-only correction creates a subsequent commit. Android PR, Android Push, and Dynamic/CodeQL must each be verified on the resulting exact final HEAD. No predecessor CI result is inherited.
- PR #205 remains OPEN and Ready for Review. Salem's prior ACCEPTED disposition applied to the predecessor report/head and is not final merge authorization after this synchronization. Re-review the complete current diff and exact-head checks before deciding.
- Prompt 17 physical-device Android, live SAF/OpenList/auth/session, playback, install/upgrade, and real backup/restore remain NOT_RUN. No local Gradle or device test is claimed.
