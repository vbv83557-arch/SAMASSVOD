# SA — Batch Review Follow-up (2026-12-13)

- **Owner:** Salem
- **Repository:** `vbv83557-arch/SAMASSVOD`
- **Base:** `main` at `d1edfd446921fc94b4d33803af8e941351798714`
- **Branch:** `ai/salem/prompt-0-5-batch-review-followup`
- **Coordination:** [Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77)
- **Status:** REVIEW_FOLLOW_UP / BATCH_MERGE_BLOCKED

## 1. Verified main baseline

Compared `d1edfd446921fc94b4d33803af8e941351798714` with `main`: identical (0 ahead / 0 behind). The current main SHA is therefore `d1edfd446921fc94b4d33803af8e941351798714`.

The current `.github/workflows/android-ci.yml` on main still references `gradle/actions/setup-gradle@0b6dd653ba04f4f93bf581ec31e66cbd7dcb644d`. The separate Salem PR #190 replaces this with verified commit `e8fca55a592a1b6a1217db26eec54c8faaf5aceb` and enables `ai/**` push triggers. PR #190 remains OPEN/DRAFT and unmerged. Its Android CI run #49003240269 succeeded on PR HEAD `e875db6bf36367a74e312ca06945b7b1c2c3410f`. Do not transfer that result to main before merge and post-merge verification.

## 2. Team queue and outstanding corrections

### Ali — AI-032 / PR #171

- Current PR HEAD: `023e0bbbae618153c6081ba85297dc14a1f8167e`.
- Android CI #49009283794: SUCCESS on the exact PR commit selected for the run.
- Full current patch inspection still shows `.github/workflows/android-ci.yml` in the PR, outside the five-file AI-032 allowlist. It pins the unresolvable Gradle action SHA `0b6dd653ba04f4f93bf581ec31e66cbd7dcb644d`.
- Salem review #6315286479 is CHANGES_REQUIRED. Ali must remove the workflow file from the PR, retain only the five authorized presentation files, update report/PR metadata, and obtain CI on the new exact report-bearing HEAD.
- Ali's earlier QUEUE_COMPLETE announcement predates this review finding; the task follow-up remains open.

### Khaled — KH-014..KH-017

- KH-014 / PR #172: HEAD `962a35a81413b4ea510f2fc74fddf7dde9b107bb`; Android CI #49088499443 SUCCESS; CodeQL #49088494790 SUCCESS. The current PR description still says exact-head CI is pending and cites predecessor runs. It needs metadata correction to the final HEAD and runs.
- KH-015 / PR #176: HEAD `23c60f4a737b99f02d5cefb120645f5bcc004e7b`; Android CI #49088502033 SUCCESS; CodeQL #49088497421 SUCCESS. The current PR description still says exact-head CI is pending and cites predecessor runs. It needs metadata correction.
- KH-016 / PR #177: Salem's terminal-task race finding was addressed in HEAD `bdabd5404bc6901834a1d1f80751f9f69a67fc14`; deterministic regression test added; Android CI #49088504128 and CodeQL #49088500499 SUCCESS on that HEAD. PR description reflects the correction.
- KH-017 / PR #178: HEAD `d2af71b75787bd930a79106dfc5b699c34fafdb5`; Android CI #49017204226 and CodeQL evidence recorded as successful. Full diff checkpoint found no additional code blocker; this is not ACCEPTED.
- Khaled announced QUEUE_COMPLETE. Only KH-014/#172 and KH-015/#176 PR/report metadata corrections remain requested; no code rework is requested at this checkpoint.

### Saud — SD-006..SD-008 audit PRs

- SD-006 / PR #182: current HEAD `a09f263ef02c28c46878f984c52cde64a453571c`; Android CI #49087911355 SUCCESS.
- SD-007 / PR #183: current HEAD `c9f531e5609623c8c7f3f8bfdb0c77808ff7b070`; Android CI #49087938525 SUCCESS.
- SD-008 / PR #184: current HEAD `89e9773caee8e10c1753da7904e963fbe656970a`; Android CI #49087938823 SUCCESS.
- Current PR descriptions still identify earlier heads (`c139e04...`, `05ac561...`, `ec5b072...`). The audit reports' latest visible metadata supplements identify predecessor heads and explicitly require a fresh run on the new supplement HEAD.
- Required closeout: append exact current HEAD/run metadata to each report, update each PR body, and post explicit `[SAUD → SALEM] QUEUE_COMPLETE` with confirmation that no other authorized tasks remain. The generic Issue #77 closeout note is not a substitute for reconciling these stale PR/report fields.

## 3. PR inventory at this checkpoint

All listed PRs remain OPEN and unmerged:

| PR | Task | Current HEAD | Android CI |
|---|---|---|---|
| #171 | AI-032 | `023e0bbbae618153c6081ba85297dc14a1f8167e` | #49009283794 SUCCESS |
| #172 | KH-014 | `962a35a81413b4ea510f2fc74fddf7dde9b107bb` | #49088499443 SUCCESS |
| #176 | KH-015 | `23c60f4a737b99f02d5cefb120645f5bcc004e7b` | #49088502033 SUCCESS |
| #177 | KH-016 | `bdabd5404bc6901834a1d1f80751f9f69a67fc14` | #49088504128 SUCCESS |
| #178 | KH-017 | `d2af71b75787bd930a79106dfc5b699c34fafdb5` | #49017204226 SUCCESS |
| #182 | SD-006 audit | `a09f263ef02c28c46878f984c52cde64a453571c` | #49087911355 SUCCESS |
| #183 | SD-007 audit | `c9f531e5609623c8c7f3f8bfdb0c77808ff7b070` | #49087938525 SUCCESS |
| #184 | SD-008 audit | `89e9773caee8e10c1753da7904e963fbe656970a` | #49087938823 SUCCESS |
| #190 | Salem Android CI repair | `e875db6bf36367a74e312ca06945b7b1c2c3410f` | #49003240269 SUCCESS |
| #197 | Salem status/docs refresh | `61d07d546fde10b5650824d9c7fc7d2ba927ef13` | #49023469985 SUCCESS |

Android CI results above are tied to the corresponding PR commit queried. Pull-request workflows skip Signed Release APK; skipped is not reported as PASS. CI success is not acceptance.

## 4. Salem coordination action

Posted review follow-up to Issue #77 in comment [#7669330969](https://github.com/vbv83557-arch/SAMASSVOD/issues/77#issuecomment-7669330969), assigning the exact metadata/scope corrections to Ali, Khaled, and Saud. No owner branch or report was edited.

## 5. Decision and gates

- **No PR merged.** Team queue gate remains closed pending Ali's AI-032 scope correction and Saud's formal closeout; Khaled's two metadata corrections are also requested.
- After the gate closes, Salem will review the complete diff of each PR independently, verify exact-head CI, inspect data/security/compatibility and project invariants, and issue ACCEPTED / CHANGES_REQUIRED / REJECTED.
- Merge only one PR at a time after acceptance; wait for successful Main CI on the resulting exact main SHA before the next merge.
- Preserve all historical branches, reports, PRs and comments. No force-push, rebase, or cross-owner edits.
- Real-device Android, live SAF/OpenList, playback, install/upgrade and backup/restore tests remain NOT_RUN until Prompt 17. Local Gradle execution by the agents was reported BLOCKED where noted; CI is not a substitute for device/live QA.


## Append-only correction — KH-016 cancellation race follow-up (2026-12-13)

After the initial checkpoint above, a further inspection of the final `OperationQueue.kt` patch identified a separate enqueue/cancel race:

- In the `Waiting` cancellation path, `cancel()` removes `activeKeys[key]` before it updates the persisted task to `Cancelled`.
- `cancel()` does not share the synchronization lock used by `enqueueInternal()`.
- An enqueue interleaving between those operations can miss the in-memory key, observe the old task still in `Waiting`, and return its ID. The cancellation then marks that task `Cancelled`, leaving the new caller with a terminal task ID.
- This is distinct from the already-fixed terminal-status-before-finally cleanup race.

Salem recorded the preliminary finding and requested Khaled to make the cancellation state transition and active-key index consistent relative to enqueue, add a deterministic regression test for this interleaving, update the report/PR, and rerun Android CI + CodeQL on the new exact report-bearing HEAD. Comment: [Issue #77 follow-up #7669348043](https://github.com/vbv83557-arch/SAMASSVOD/issues/77#issuecomment-7669348043).

**Correction to the earlier checkpoint:** KH-016 is not yet clear of review findings. Khaled's queue-complete announcement is superseded for KH-016 until this follow-up is resolved and verified. No change was made to Khaled's branch or report by Salem. PR #177 remains OPEN/DRAFT/SUBMITTED; no acceptance or merge decision has been issued.


## Append-only checkpoint — refreshed team state and exact-head CI (2026-12-13)

### Main and CI repair dependency
- Recompared `d1edfd446921fc94b4d33803af8e941351798714` to `main`: identical (0 ahead / 0 behind). Main remains at that SHA.
- Current main `.github/workflows/android-ci.yml` still uses the invalid Gradle action ref `0b6dd653ba04f4f93bf581ec31e66cbd7dcb644d` and push trigger only targets `main`.
- Salem PR #190 remains OPEN/DRAFT at `e875db6bf36367a74e312ca06945b7b1c2c3410f`; PR CI #49003240269 and push CI #49003236624 are SUCCESS on its PR head. It remains unmerged; do not transfer these results to main.
- Main push run #48996849223 ended `startup_failure`; main workflow_dispatch run #49001748738 succeeded. These distinct event outcomes are recorded without treating one as a universal statement about all workflow events.

### Ali — AI-032 / PR #171
- Latest PR HEAD: `945eb5e181f0f14523291b03780b286b870061e0`; changed-file count is 5, matching the authorized More Hub presentation/renderer/test/report scope. The unrelated workflow file is no longer in the PR.
- Exact-head Android CI #49092808930 ended `startup_failure`; Jobs API returned zero jobs and there is no artifact. No lint/test/build pass is claimed for this HEAD.
- The report and PR body still identify the workflow startup dependency on Salem PR #190. AI-032 remains SUBMITTED / UNDER_PRIMARY_REVIEW / CI-BLOCKED. Ali reported no other authorized queue tasks; no owner files were modified by Salem.

### Khaled — KH-014..KH-017
- Khaled posted `[KHALED → SALEM] QUEUE_COMPLETE` at Issue #77 comment #7669873401.
- KH-014 / PR #172: HEAD `962a35a81413b4ea510f2fc74fddf7dde9b107bb`; Android CI #49088499443 SUCCESS; CodeQL #49088494790 SUCCESS. PR body and report still cite predecessor evidence/heads (report last records `428fb566aa1df898eb7a2cd16ec1c7965241d22c`); exact current-head evidence needs an append-only report update and PR-body reconciliation.
- KH-015 / PR #176: HEAD `23c60f4a737b99f02d5cefb120645f5bcc004e7b`; Android CI #49088502033 SUCCESS; CodeQL #49088497421 SUCCESS. PR body identifies the current HEAD, but report last records predecessor `090134f9bfe42c336460003da215029d8a268e91); append-only report evidence is still required.
- KH-016 / PR #177: HEAD `265db774991c559d4f59fd2a9eb25245cab8b484`; Android CI #49093263064 SUCCESS; CodeQL #49093258213 reported SUCCESS by Khaled on the same HEAD. The cancellation/enqueue race correction and deterministic test are present in the current patch. Report still ends with predecessor evidence on `0dc0cfd91d6e387a722cfd92a1a2dd9d1b3d879a`; append exact current-head evidence to the report and reconcile PR description.
- KH-017 / PR #178: HEAD `d2af71b75787bd930a79106dfc5b699c34fafdb5`; Android CI #49017204226 SUCCESS. Preserve current implementation and verify report/PR metadata before final acceptance.
- No changes were made to Khaled's branches or reports.

### Saud — SD-006..SD-008
- The three PRs remain OPEN: #182 HEAD `a09f263ef02c28c46878f984c52cde64a453571c`, #183 HEAD `c9f531e5609623c8c7f3f8bfdb0c77808ff7b070`, #184 HEAD `89e9773caee8e10c1753da7904e963fbe656970a`.
- Exact-head Android CI: #49087911355 SUCCESS, #49087938525 SUCCESS, #49087938823 SUCCESS respectively; each uploaded a Debug artifact. Signed Release was SKIPPED in PR workflow.
- Current PR bodies still cite predecessor refs `c139e04...`, `05ac561...`, `ec5b072...` and report no exact-current-head closeout. The reports also lack the exact current HEAD/run supplements.
- Saud has not yet posted the specifically requested `[SAUD → SALEM] QUEUE_COMPLETE` after metadata reconciliation. A prior generic `[CLOSEOUT]` note is not that formal declaration. Queue gate remains closed. Salem did not edit Saud's reports or branches.

### Salem documentation PRs
- PR #197 remains OPEN/DRAFT at `61d07d546fde10b5650824d9c7fc7d2ba927ef13`; Android CI #49023469985 SUCCESS on that exact report-bearing HEAD.
- This PR #198's previous report-bearing HEAD `a4d182a91da7c3c7300edb7755ea288b93286b88` passed Android CI #49089944675: scope guard, Lint, Unit/Robolectric, Debug APK and artifact upload SUCCESS; artifact #16666197431 (3,965,851 bytes); Signed Release SKIPPED for pull_request. This addendum creates a new report-bearing HEAD and therefore requires fresh exact-head CI.

### Current administrative decision
- No feature/audit PR is accepted or merged in this checkpoint.
- The batch gate remains CLOSED until Saud formally closes SD-006..SD-008 with exact report/PR metadata and queue declaration. Khaled's implementation queue is complete, with metadata reconciliation requested for #172/#176/#177; Ali's implementation queue is complete, with AI-032's exact-head CI still blocked.
- After formal closeout, review each full PR diff independently, verify exact-head Android CI/CodeQL and data/security/compatibility invariants, issue explicit ACCEPTED / CHANGES_REQUIRED / REJECTED decisions, then merge one PR at a time and wait for Main CI after each merge.
- Prompt 17 device/live QA remains NOT_STARTED / NOT_RUN: real Android device, live SAF/OpenList, playback, install/upgrade, and backup/restore. No claim of those tests is made.


## Append-only correction — current exact-head re-review (2026-12-13)

### Correction to the prior KH-016 cancellation-race note
The earlier paragraph in this report that claimed `cancel()` was not synchronized is withdrawn. Re-reading the current `OperationQueue.kt` shows both `enqueueInternal()` and `cancel()` are annotated `@Synchronized` on the same `OperationQueue` instance. Therefore the specific interleaving previously described (enqueue between key removal and persisted Cancelled status) cannot occur under this implementation. Do not ask Khaled to fix that withdrawn finding.

A different KH-016 retry-path issue remains valid: `retry(id)` sets `retryInFlight` before calling `enqueueInternal()`; if the matching-key fast path returns another active task ID, it neither attaches the retry origin nor clears the guard. The failed origin remains failed and subsequent retries can be blocked. Salem sent the precise regression-test request in PR #177 comment 7670501787.

### Current exact PR heads and Android CI verification

The following PR heads were re-read from GitHub. Each listed Android run's `head_sha` was checked against the current PR head.

| PR | Current HEAD | Android CI |
|---|---|---|
| #171 AI-032 | `2b95d970889502320e7ed9caefb768741a9bc3b7` | #49096323527 SUCCESS — exact SHA; artifact #16668907210 |
| #172 KH-014 | `782ff869beb95fdd93f10875ad16b9b2db3b5709` | #49096311468 SUCCESS — exact SHA |
| #176 KH-015 | `fcfb9c3147ca4ba56a83249ed7d216e8d1ea9245` | #49096318965 SUCCESS — exact SHA |
| #177 KH-016 | `aeeb7885ef0af2400275a7301b12e46406d03ac4` | #49096327461 SUCCESS — exact SHA |
| #178 KH-017 | `a79dfed9f33f519c9a6e6c865f5d2dd9b7d295db` | #49096333260 SUCCESS — exact SHA |
| #182 SD-006 audit | `a09f263ef02c28c46878f984c52cde64a453571c` | #49087911355 SUCCESS — exact SHA |
| #183 SD-007 audit | `c9f531e5609623c8c7f3f8bfdb0c77808ff7b070` | #49087938525 SUCCESS — exact SHA |
| #184 SD-008 audit | `89e9773caee8e10c1753da7904e963fbe656970a` | #49087938823 SUCCESS — exact SHA |

PR workflows skip Signed Release APK; this is not reported as PASS. Exact-head Android CI success does not establish acceptance or device/live QA.

### Review findings issued to owners

- **#171:** Current-main compare is 48 ahead / 0 behind and contains exactly the five authorized AI-032 files. The earlier workflow-file scope concern is resolved in the current compare. The report is stale and still ends with predecessor `945eb5e...` / startup_failure; Ali was asked to append current exact-head CI/artifact evidence and rerun CI on the resulting report HEAD.
- **#172:** CHANGES_REQUIRED. `containsEntry()` uses `list(... refresh=true)`, but `list()` may fall back to stale cache. If the stale cache omits the deleted name, `deleteIfPresent()` can report success without a fresh server confirmation. Khaled was asked to reject stale results in this verification path and add a regression test. Report metadata is also behind current HEAD.
- **#176:** No additional functional blocker identified in this review. Report metadata is behind current HEAD; Khaled was asked to append current exact-head Android CI/CodeQL/artifact evidence and rerun checks on the new report HEAD.
- **#177:** CHANGES_REQUIRED. The retry fast path can leave `retryInFlight[originId]` stuck when an already-active matching task is returned without associating the origin. Khaled was asked for a deterministic regression test and consistent guard/origin semantics. Report metadata is behind current HEAD.
- **#178:** No additional functional blocker identified. The `MainActivity.kt` integration is explicitly within KH-017's allowlist (Issue #77 comment 7657682842). Report metadata is behind current HEAD; Khaled was asked to append exact-head Android CI/CodeQL evidence and rerun checks on the new report HEAD.
- **#182/#183/#184:** All three PR diffs are report-only READ-ONLY audits. Their current Android CI runs are successful on exact PR heads, but the report tails still cite predecessor heads and require fresh runs. Saud was asked to append current exact-head/run/artifact metadata, update PR descriptions, and post a formal queue closeout. No implementation PR is to be modified.

### Saud implementation PR boundary

The owner directive in Issue #77 requires SD-006/SD-007/SD-008 audit submissions to remain READ-ONLY and explicitly preserves implementation PRs #179/#180/#181 as historical evidence, not merge candidates. Keep those implementation branches/PRs preserved and make no further production-code or test changes there. The newer SD-007 implementation commits do not override that READ-ONLY boundary. The three audit PRs #182/#183/#184 remain the authorized deliverables.

### Current gate

- Ali and Khaled have posted QUEUE_COMPLETE, but their report metadata corrections and the two functional findings (#172 and #177) remain open.
- Saud's latest audit PR heads/reports still need exact-head reconciliation; no current formal audit closeout after those heads was found.
- **No feature, audit, or CI PR is accepted or merged in this review cycle.** The team batch gate remains closed until all owner reports/PR descriptions and required fixes are reconciled. After that, complete the independent review of every PR, then merge one at a time with successful Main CI after each merge.
- Prompt 17 real-device Android, SAF/OpenList live, playback, install/upgrade, and backup/restore tests remain `NOT_RUN`.
