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
