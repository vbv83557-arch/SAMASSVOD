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


## Independent review delta and exact-CI checkpoint — 2026-12-13 13:14 +03

This append-only supplement supersedes earlier review summaries where the detailed diff pass below found additional issues. Source of truth: current GitHub PR heads, changed-file diffs, workflow runs and check-runs. Current `main` remains `d1edfd446921fc94b4d33803af8e941351798714`. No PR was merged.

### Ali — AI-032 / PR #171
- Current exact HEAD `2b95d970889502320e7ed9caefb768741a9bc3b7`; current-main compare contains exactly five authorized AI-032 files, with no workflow file.
- Android CI #49096323527 is SUCCESS on that exact SHA; Debug artifact #16668907210.
- The report still records predecessor `945eb5e...` and a prior startup_failure. Append the exact current-head CI/artifact evidence to the report, then run CI on the resulting report-bearing HEAD. No code-scope issue remains in the current compare; documentation/verification closeout remains outstanding.

### Khaled — KH-014..KH-017
- **#172 / KH-014 — CHANGES_REQUIRED.** In `OpenListRepository.containsEntry()`, the delete verification calls `list(..., refresh=true)`; that list path can return `DirectoryPage.fromStaleCache=true` after a refresh failure. `containsEntry()` does not reject stale pages. If the stale page omits the name, `resolveDeleteAfterPresenceCheck` can turn a failed delete into `Success(Unit)` without fresh server confirmation. Require a non-stale page for this verification path and add a regression test (delete fails + stale cache omits name => Failure). Review comment #7670500791. Exact predecessor HEAD `782ff869...` had Android CI #49096311468 SUCCESS; after the code fix and report update, rerun CI/CodeQL on the new exact HEAD.
- **#176 / KH-015 — CHANGES_REQUIRED (detailed review supersedes the earlier “no additional blocker” checkpoint).** Review comment #7670499471 records: (1) the new engine has no production caller and does not replace the current duplicate screen's existing discovery/grouping path; clarify and complete the assigned scan-engine delivery contract; (2) cancellation is checked during enumeration but not during grouping passes; (3) `scannedFiles` currently counts directories (the test explicitly expects this) despite the field name; either count files or rename the metric; (4) structured hash JSON becomes `algorithm:digest`, while an equivalent raw digest remains `digest`, so equivalent representations fail to match. Add deterministic regressions for cancellation during grouping, directory metrics and mixed hash representations. Exact predecessor HEAD `fcfb9c...` had Android CI #49096318965 and CodeQL #49096314411 SUCCESS; these do not waive the findings.
- **#177 / KH-016 — CHANGES_REQUIRED.** The retry path adds `originId` to `retryInFlight`, but if `enqueueInternal()` returns an already-active matching task (activeKeys or persisted-task fast path), it neither associates that task with the retry origin nor removes the origin guard. The original remains Failed and future retry attempts can be rejected indefinitely. Add a deterministic test for retrying a failed origin while an identical task is already active, define the returned-ID/origin semantics, and prove guard cleanup. Review comment #7670501787. Exact predecessor HEAD `aeeb788...` had Android CI #49096327461 and CodeQL #49096321562 SUCCESS; after correction, rerun on the new exact report-bearing HEAD.
- **#178 / KH-017 — no additional code blocker identified.** The production route catalog and MainActivity wiring are within the explicit KH-017 authorization (Issue #77 comment 7657682842). Current HEAD `a79dfed...` had Android CI #49096333260 and CodeQL #49096329544 SUCCESS. Report metadata remains behind and needs append-only reconciliation plus fresh CI on the resulting report-bearing HEAD.
- Khaled's QUEUE_COMPLETE declaration #7670328971 is recorded; it does not waive the open findings on #172/#176/#177 or metadata reconciliation.

### Saud — READ-ONLY audits #182/#183/#184
The authorized deliverables are the three audit-only PRs. Implementation PRs #179/#180/#181 are historical evidence and are not merge candidates; no further code/test changes are requested on them. My earlier code-change requests on #180 and #181 are explicitly superseded by scope-correction comments #7670537826 and #7670538235.
- **#182 / SD-006:** current report-bearing HEAD `36b6a1856724063bc8659c48b3e92c753013b6c9`; Android CI #49098062706 SUCCESS; CodeQL Analyze(actions) SUCCESS; Analyze(java-kotlin) was still IN_PROGRESS at this checkpoint.
- **#183 / SD-007:** current report-bearing HEAD `38620302c670c921579e6352517ecee8a3cf6d2a`; Android CI #49098062233 SUCCESS; CodeQL Analyze(actions) and Analyze(java-kotlin) SUCCESS.
- **#184 / SD-008:** current report-bearing HEAD `55840fe3bfcf52f31fcf95ae396a61d3e02421fd`; Android CI #49098062248 SUCCESS; CodeQL Analyze(actions) SUCCESS; Analyze(java-kotlin) was still IN_PROGRESS at this checkpoint.
- Android PR jobs skipped Signed Release as expected. No real-device/SAF/OpenList tests are claimed.
- Saud has not yet posted the requested formal `[SAUD → SALEM] QUEUE_COMPLETE` after these new report-bearing heads. Wait for #182/#184 Java-Kotlin CodeQL to complete, require all three PR descriptions to match their current report heads and evidence, then obtain the explicit queue closeout. Until then the batch gate remains CLOSED.

### Salem CI/documentation PRs and main baseline
- **main:** SHA `d1edfd446921fc94b4d33803af8e941351798714`. Android workflow_dispatch #49001748738 SUCCESS on exact main; dynamic run #48996848015 SUCCESS on the same SHA; push run #48996849223 ended `startup_failure`. Do not attribute that startup_failure to a specific workflow line without runner evidence.
- **PR #190:** current HEAD `e875db6bf36367a74e312ca06945b7b1c2c3410f`; Android CI #49003240269 SUCCESS. Its report still records predecessor `b072a66...`, so exact-head metadata needs reconciliation. The old Gradle action SHA is currently unresolved by the upstream commit lookup, but main's successful workflow_dispatch/dynamic runs show that the earlier push startup_failure is not proven to have been caused by that reference. PR #190 changes both the action pin and the push trigger to include `ai/**`; review those as separate, explicit changes. PR remains Draft/Open and unmerged.
- **PR #197:** docs-only status refresh at HEAD `61d07d546fde10b5650824d9c7fc7d2ba927ef13`; Android CI #49023469985 SUCCESS on that exact SHA. Its status text is superseded by this newer PR #198 report; do not merge stale status text.
- **PR #198:** report-bearing HEAD `06d0887a2b4d3750cc52b24580318879e3e6f188`; Android CI #49098113627 SUCCESS on exact SHA; CodeQL Analyze(actions) SUCCESS and Analyze(java-kotlin) was still IN_PROGRESS. This addendum creates a new report-bearing HEAD and requires fresh exact-head CI/checks.
- **PR #187** (narrow .gitignore hygiene) and **PR #188** (Prompt 18 workflow/public-readiness hardening) are outside the current team batch. #188 is based on older main and is not mergeable; preserve both for separate review after the batch gate. Do not let their workflow changes overwrite PR #190 without a fresh comparison.

### Current decision
- No PR is ACCEPTED for merge in this checkpoint; no merge was performed.
- Open functional review blockers: #172, #176, #177. #171/#178 have no current code blocker identified but require report/PR metadata closeout. Saud's three READ-ONLY audit PRs require exact-current-head CodeQL completion, PR-body reconciliation and formal QUEUE_COMPLETE.
- After all three owner queues are formally closed and the requested fixes/metadata are complete, perform the final independent diff/security/data/compatibility review and merge one PR at a time, waiting for successful Main CI after every merge.
- Prompt 17 physical-device Android, SAF/OpenList-live, playback, install/upgrade, and backup/restore remain NOT_RUN.


---

## Queue closeout reconciliation — 2026-12-13 (append-only)

### Formal owner declarations
- Ali: `[ALI → SALEM] QUEUE_COMPLETE` received in Issue #77 comment #7670316136. AI-032 / PR #171 remains SUBMITTED / UNDER_PRIMARY_REVIEW.
- Khaled: `[KHALED → SALEM] QUEUE_COMPLETE` received in Issue #77 comment #7670328971. KH-014..KH-017 remain submitted; this declaration closes the owner queue, not the review findings below.
- Saud: `[SAUD → SALEM] QUEUE_COMPLETE` received in Issue #77 comment #7670610251. Audit-only PRs #182/#183/#184 remain submitted and unmerged.

### Outstanding independent review actions
- **AI-032 / PR #171:** branch HEAD `2b95d970889502320e7ed9caefb768741a9bc3b7`; Android CI #49096323527 SUCCESS and artifact #16668907210 on exact HEAD. Report still carries predecessor startup-failure status; Ali must append exact-head evidence and run CI on the new report-bearing HEAD. Review note: PR #171 comment #7670500386.
- **KH-014 / PR #172:** HEAD `782ff869beb95fdd93f10875ad16b9b2db3b5709`; Android CI #49096311468 SUCCESS on exact HEAD. CHANGES_REQUIRED: stale-cache fallback can be mistaken for live confirmation in delete verification. Khaled must reject stale pages in this path and add the regression test described in PR comment #7670500791.
- **KH-016 / PR #177:** HEAD `aeeb7885ef0af2400275a7301b12e46406d03ac4`; Android CI #49096327461 SUCCESS on exact HEAD. CHANGES_REQUIRED: retry fast-path can return an existing active ID without associating/clearing retry origin, leaving retry guard stuck. Khaled must add deterministic regression coverage and correct the path per PR comment #7670501787.
- **KH-015 / PR #176** and **KH-017 / PR #178:** no additional functional blocker in this review pass; their reports/PR metadata need exact-head reconciliation and CI after report updates. No acceptance decision yet.
- **Saud audits #182/#183/#184:** formal queue closeout received. Current report-bearing heads are #182 `36b6a1856724063bc8659c48b3e92c753013b6c9`, #183 `38620302c670c921579e6352517ecee8a3cf6d2a`, #184 `55840fe3bfcf52f31fcf95ae396a61d3e02421fd`; Android CI and CodeQL succeeded on each exact head. Saud's closeout is recorded in Issue #77 comment #7670610251; exact-head corrections are in PR comments #7670608895/#7670608891/#7670608924. Implementation PRs #179/#180/#181 remain historical and are not merge candidates.

### Salem-owned Android CI repair PR #190
- Report-bearing HEAD updated to `3293227339d00330513827003aa2f35e9974772c` after appending exact predecessor evidence.
- Android PR CI #49099045732, push CI #49099040264, and dynamic CI #49099041504 are running on that exact HEAD at the time of this addendum. No result is claimed yet.
- Predecessor HEAD `83a95747a0ac4ea73a208875da77b8dd9aa7f432` passed Android PR #49098494392, push #49098490127, dynamic #49098490118, and CodeQL; artifact #16669761165 (3,968,015 bytes). This is not transferred to `3293227...`.
- Main remains `d1edfd446921fc94b4d33803af8e941351798714`; push run #48996849223 remains startup_failure. Workflow_dispatch #49001748738 succeeded on that SHA. Root cause of the push startup failure remains unconfirmed.

### Gate decision
All three owner queues are formally closed, but the review batch is **not accepted**. No feature/audit PR is merged. The merge gate remains closed until AI-032 report reconciliation, KH-014 and KH-016 fixes, exact-head metadata/CI reconciliation, full-diff/security/data/compatibility review, and the required Main CI sequence are complete. Prompt 17 real-device, live SAF/OpenList, playback, install/upgrade, and backup/restore remain NOT_RUN.


---

## تصحيح نتيجة CI على تقرير متابعة سالم — 2026-12-13 (append-only)

- **Exact report-bearing HEAD قبل هذا الملحق:** `c30304f6a573f8362a13523b88c3578aa05be0b6` على `ai/salem/prompt-0-5-batch-review-followup`.
- **Android CI run #49099111686 — attempt 1:** FAILURE داخل `:app:testDebugUnitTest`. فشلت عدة اختبارات غير مترابطة في `MavenArtifactFetcher.java:129` مع `ExecutionException` و`IOException` من `HttpURLConnection`. السجل لا يثبت HTTP status أو dependency محددة؛ لذلك لا أصنفها كفشل assertions وظيفية ولا أنسبها إلى 429 دون دليل.
- **Android CI run #49099111686 — attempt 2 (failed jobs only):** SUCCESS على SHA نفسه. Unit tests and debug APK = SUCCESS؛ Signed release APK = SKIPPED حسب سياسة pull_request.
- **Debug artifact:** #16673644852، `samavod-debug-ef1a39872d45bfc2840e286aa55389cf9b984ec7`, 3,966,022 bytes، SHA-256 `8bd8b711d7d61094afd5694164bb9efc0e0cb0f458a2f4f01062da74feecfe53`.
- **CodeQL على SHA نفسه:** Analyze(actions) SUCCESS، Analyze(java-kotlin) SUCCESS، وCodeQL summary SUCCESS.
- **الدلالة:** إعادة المحاولة نجحت دون تعديل source أو tests؛ وهذا يرجح أن فشل المحاولة الأولى كان عارضاً في جلب مورد اختبار/اعتماد خارجي، لكنه لا يثبت سبب HTTP الدقيق.
- **هذا الملحق ينشئ HEAD جديداً**؛ لذلك لا تُنقل إليه نتائج CI/CodeQL أعلاه. يلزم تشغيل Android CI وCodeQL على exact report-bearing HEAD الجديد قبل اعتماد PR #198.
- لا تغيير في كود التطبيق أو الاختبارات أو DB أو التوقيع أو بيانات المستخدم. PR #198 يبقى Draft/Open وغير مدمج.



---

## تصحيح الحالة الحية ونتائج exact-head — 2026-12-13 (append-only)

هذا الملحق أحدث من حالة المراجعة السابقة أعلاه، ويصححها عند التعارض دون حذف السجل التاريخي.

### تصحيح سبب فشل AI-032
- PR #171 / AI-032 على HEAD الحالي `db4e88ebb7d2ef7268a0ff8a7f06d249f1d6ffa9` ما زال يحتوي على أربعة Action tags عائمة `@v4` في `.github/workflows/android-ci.yml` (checkout/setup-java/setup-gradle/upload-artifact). هذا يخالف سياسة المستودع التي تشترط Full-length commit SHA.
- Android CI #49103666759 انتهى `startup_failure` بصفر Jobs؛ Dynamic/CodeQL #49103660736 نجح لكنه لا ينفذ Android build.
- **أسحب الادعاء السابق بأن Gradle SHA `0b6dd653ba04f4f93bf581ec31e66cbd7dcb644d` غير موجود.** Runner #49099111686 على main نزّله وأكمل Set up Gradle بنجاح؛ استعلام API السابق لم يكن دليلاً كافياً.
- PR #190 هو إصلاح workflow المشترك. بعد إدخاله في main، على علي دمج main إلى فرعه بدمج عادي ثم تشغيل Android CI على exact report-bearing HEAD. لا تُنقل نتائج #190 إلى #171.

### PR #190 — آخر فحوص exact HEAD
- Current HEAD: `6ba647e91ef3cec9752ab58d2ddcc17b92410647`.
- Android PR CI #49108733093: **SUCCESS** على SHA نفسه؛ Lint وUnit/Robolectric وDebug APK وartifact upload PASS، وSigned Release SKIPPED حسب سياسة pull_request.
- CodeQL/Dynamic #49108728807: **SUCCESS** على SHA نفسه؛ Analyze(actions) وAnalyze(java-kotlin) كلاهما SUCCESS.
- Push CI #49108729109: المحاولة الأولى فشلت في Gradle dependency resolution مع عدد كبير من الاعتماديات غير المحلولة؛ المحاولة الثانية كانت IN_PROGRESS عند آخر تحقق. لا أصنف ذلك فشل assertion في كود التطبيق، ولا أسجل Push CI PASS قبل اكتمال المحاولة الثانية.
- Diff #190 محصور في `.github/workflows/android-ci.yml` وتقرير سالم. يثبت SHA كامل لمرجع Gradle ويضيف push trigger إلى `ai/**` بالإضافة إلى main. يجب مراجعة تكلفة التشغيل المزدوج عند وجود PR مفتوح، لكن لا يوجد تغيير في كود التطبيق أو قاعدة البيانات أو التوقيع أو بيانات المستخدم.
- PR #190 ما زال Draft/Open وغير مدمج؛ exact PR CI وCodeQL ناجحان لا يعنيان القبول النهائي.

### PR #198 — تقرير سالم
- Report-bearing HEAD السابق: `c30304f6a573f8362a13523b88c3578aa05be0b6`.
- Android CI #49099111686، attempt 2: **SUCCESS** على SHA نفسه؛ Lint وUnit/Robolectric وDebug APK وartifact upload PASS، وSigned Release SKIPPED.
- CodeQL/Dynamic #49099105609: **SUCCESS** على SHA نفسه؛ Analyze(actions) وAnalyze(java-kotlin) PASS.
- Debug artifact #16673644852: `samavod-debug-ef1a39872d45bfc2840e286aa55389cf9b984ec7`, 3,966,022 bytes، غير منتهي الصلاحية عند التحقق.
- هذا الملحق ينشئ report-bearing HEAD جديداً؛ لذلك يلزم Android CI وCodeQL جديدان على الرأس الناتج قبل اعتبار PR #198 جاهزاً.

### مراجعة الدفعة — الحالة المحدثة
- علي أعلن `QUEUE_COMPLETE` في Issue #77 comment #7670316136.
- خالد أعلن `QUEUE_COMPLETE` في comment #7670328971.
- سعود أعلن `QUEUE_COMPLETE` في comment #7670610251.
- KH-014 / PR #172: HEAD `9d14ef7ee467c98d6bae8bbdd569636a03bd68c8`; Android CI #49100403912 SUCCESS. فحصت stale-cache delete verification والاختبار الانحداري على الفرع؛ لا blocker وظيفي إضافي ظهر في هذه النقطة.
- KH-015 / PR #176: HEAD `4647ee7efa802ef6aeb2464def3871f53ac7b746`; Android CI #49100410953 SUCCESS. **CHANGES_REQUIRED**: ربط المحرك بمسار الإنتاج، cancellation checkpoints أثناء grouping، صحة scannedFiles، وتوحيد hash canonicalization. التفاصيل في PR comment #7671428001.
- KH-016 / PR #177: HEAD `b93753831ec179bf3a86be67721b578624f295df`; Android CI #49100419649 SUCCESS. **CHANGES_REQUIRED**: active-duplicate retry fast-path يعيد task ID أخرى بينما يظل origin Failed؛ يجب حسم العقد واختباره. التفاصيل في PR comment #7671438316.
- KH-017 / PR #178: HEAD `bfceda81d864c63b820f267b4a8b8b8de7238ede`; Android CI #49100426110 SUCCESS. لم يظهر blocker وظيفي إضافي في المراجعة الحالية؛ يبقى ضمن full-diff review النهائي.
- Saud READ-ONLY audits: #182 HEAD `36b6a1856724063bc8659c48b3e92c753013b6c9`, #183 HEAD `38620302c670c921579e6352517ecee8a3cf6d2a`, #184 HEAD `55840fe3bfcf52f31fcf95ae396a61d3e02421fd`. Android CI وCodeQL على exact heads SUCCESS بحسب تسليم سعود الرسمي #7670610251. لا تغييرات إنتاجية؛ #179/#180/#181 تبقى تاريخية وخارج التفويض.
- PR #197 وثيقة handoff أقدم من PR #198؛ لا تُدمج اللقطة القديمة بدلاً من التقرير الأحدث.

### القرار
**NO MERGE.** جميع طوابير المالكين مغلقة رسمياً، لكن المراجعة لم تكتمل: #176 و#177 يحتاجان إصلاحات المالك، #171 ينتظر إصلاح workflow في main ثم CI جديداً، وPush CI للمحاولة الثانية في #190 لم يكن قد اكتمل عند آخر تحقق. لا تعديلات على فروع علي أو خالد أو سعود، ولا تغيير على main. Prompt 17 واختبارات الهاتف الحقيقي وSAF/OpenList الحي والتشغيل والترقية والاستعادة تبقى NOT_RUN.


---

## Current governance checkpoint — 2026-12-13 15:31 +03 (append-only)

This checkpoint supersedes earlier pending-status statements where newer GitHub evidence exists. Historical entries above are retained.

### Main and branch protection
- Current `main` remains `d1edfd446921fc94b4d33803af8e941351798714`; no merge has occurred.
- GitHub reports the `main` branch as protected. The branch-protection detail endpoint returned 403 to this integration, so required-check configuration was not independently enumerated.
- Main push CI #48996849223 on exact SHA `d1edfd446921fc94b4d33803af8e941351798714` is `startup_failure`; it did not establish an Android build/test result. The workflow repair PR #190 is intended to correct the shared Gradle action reference and enable team-branch push validation.
- All three owner queues are now formally closed: Ali (#7670316136), Khaled (#7670328971), Saud (#7670610251). This opens the independent batch-review stage; it does not waive findings or CI gates.

### Independent decisions after complete batch review
- **ACCEPTED — KH-014 / PR #172**, exact HEAD `9d14ef7ee467c98d6bae8bbdd569636a03bd68c8`; Android CI #49100403912 and CodeQL #49100399175 SUCCESS. The stale-cache delete-verification guard and regression test are present. Its MainActivity changes occupy file-manager/pagination areas.
- **CHANGES_REQUIRED — KH-015 / PR #176**, exact HEAD `4647ee7efa802ef6aeb2464def3871f53ac7b746`; Android CI #49100410953 and CodeQL #49100406741 SUCCESS. Required owner fixes remain: production consumption/integration of the duplicate engine, cancellation checkpoints during grouping, accurate scannedFiles semantics, and consistent mixed-format hash canonicalization. Salem's detailed findings are recorded in PR comment #7671428001; follow-up #7672337200 asks Khaled to continue independently.
- **CHANGES_REQUIRED — KH-016 / PR #177**, exact HEAD `b93753831ec179bf3a86be67721b578624f295df`; Android CI #49100419649 and CodeQL #49100415048 SUCCESS. The active-duplicate retry fast path still returns another task's ID while leaving the requested origin Failed. The owner must define and test the contract (link the active task to the origin, or reject with null and release the guard). Findings: PR comment #7671438316; follow-up #7672337591.
- **ACCEPTED — KH-017 / PR #178**, exact HEAD `bfceda81d864c63b820f267b4a8b8b8de7238ede`; Android CI #49100426110 and CodeQL #49100420250 SUCCESS. Routes resolve to concrete Sections and preserve the existing drawer. Its MainActivity changes occupy drawer/More Hub areas. It has no standalone test that clicks every host card; that remains an integration/QA check.
- **ACCEPTED — Saud READ-ONLY audits #182/#183/#184** at exact HEADs `36b6a1856724063bc8659c48b3e92c753013b6c9`, `38620302c670c921579e6352517ecee8a3cf6d2a`, and `55840fe3bfcf52f31fcf95ae396a61d3e02421fd`. Their Android CI and CodeQL exact-head results are recorded by Saud in Issue #77 comment #7670610251 and individually reviewed in PR comments #7672256639/#7672257142/#7672257651. These accept audit reports only; they do not accept or merge implementation PRs #179/#180/#181.
- **HISTORICAL / NOT MERGE CANDIDATES — implementation PRs #179/#180/#181.** Preserve branches, PRs and reports unchanged. The governing scope decision keeps SD-006/007/008 as READ-ONLY audit deliverables in #182–184; no new implementation work is authorized in #179–181.
- **ACCEPTED — shared CI repair PR #190**, exact HEAD `c2a0ff400d7a9cff9e93a664ec5b104561d7464b`. Android PR #49109475291, Android push #49109468578 and Dynamic/CodeQL #49109470044 all SUCCESS on that exact SHA. Push artifact #16674128632 (3,966,275 bytes; SHA-256 `eee0e50a3d1b2c773690d91608f0cd55373998129d33f1cfa04f868778223b0c`). Signed Release was SKIPPED as designed on PR/team-branch events.
- **CHANGES_REQUIRED — AI-032 / PR #171.** The current branch still includes `.github/workflows/android-ci.yml` in its diff, with four floating `@v4` references. Android CI #49103666759 is `startup_failure` with zero Jobs. This file is outside the five-file AI-032 allowlist. Ali was asked in PR comment #7672336753 to remove it from his diff, then normal-merge updated main after #190 is merged and run exact-head Android CI. No predecessor or PR #190 result transfers to #171.
- **ACCEPTED — PR #187** for preventive `.gitignore` hygiene only; prior independent source-CI evidence is documented in PR comment #7653521731. It remains unmerged and is based on an older main; normal-sync with current main and exact-head CI are required before merge.
- **NOT READY — PR #188** public-readiness workflow hardening. Its exact-head Android CI #48989498545 failed before runner allocation (root cause not established). Its workflow revision also lacks the `ai/**` push trigger added by #190; merging it later without reconciliation would remove team-branch push validation. The report correctly retains unresolved legal/security/operational risks; keep repository PRIVATE.
- **ACCEPTED — PR #198** as this report-only delivery. Its preceding exact HEAD `6e9897c52956fcf2279235247c6628bb3dd1d4dc` passed Android CI #49109261988 and Dynamic/CodeQL #49109255250; artifact #16674032247. This new addendum creates another report-bearing HEAD and therefore requires fresh exact-head Android CI and CodeQL.
- **PR #197** is an older 2026-12-12 operational documentation snapshot and is superseded for the latest batch checkpoint by this 2026-12-13 report. Do not merge the stale snapshot as the current handoff.
- Older documentation snapshots #134/#135/#140/#153/#158/#160/#174/#175 remain preserved. Their bases/status/CI are historical or stale; none is promoted to a current merge candidate by this checkpoint. In particular, #174/#175 exact-head Android PR runs #48824652868/#48869126909 failed, and their reports must not be represented as current operational status.

### Merge attempt and required independent GitHub approval
- PR #190 was marked Ready for Review after ACCEPTED review.
- A squash merge was attempted with expected head `c2a0ff400d7a9cff9e93a664ec5b104561d7464b`. GitHub rejected it with HTTP 405: `New changes require approval from someone other than the last pusher.`
- No merge occurred; no branch protection was bypassed or weakened. An independent GitHub approval is required before retrying the merge. This approval is a repository enforcement requirement and does not replace Salem's acceptance decision.
- After #190 is merged, wait for Main CI SUCCESS on the exact merge SHA. Only then ask each owner to normal-merge current main into their own dependent branch and rerun CI on the resulting exact HEAD. Do not modify owner branches from Salem.
- Integration order for the accepted MainActivity changes: merge one accepted PR, wait for Main CI, then have Khaled normal-sync the other MainActivity PR (#172/#178) and rerun exact-head CI before its merge. Their reviewed hunks are distinct, but the shared file requires sequential integration.

### Prompt 17 and invariants
- Prompt 17 remains NOT STARTED. Physical-device, live SAF provider, live OpenList, playback, install/upgrade, backup/restore and real data-preservation tests remain NOT_RUN; CI/Robolectric is not a substitute.
- No application source/tests, applicationId/namespace, signing identity, versioning, DB/schema/migrations, OpenList/auth/session behavior, or user data were changed by this Salem report update.
- No branches or historical reports were deleted. No PR other than #190 was merged; main remains unchanged at the SHA above.


### Exact report-head CI completion — 2026-12-13 (append-only)
- Latest report branch HEAD: `6f3e09a2c162c8d58bc3645f2b2ca64e9323c055`.
- Android PR CI #49110638045: **SUCCESS** on exact HEAD.
- Dynamic/CodeQL #49110633807: **SUCCESS** on exact HEAD.
- This closes the report-only CI gate for the current #198 content. It does not transfer to any other PR and does not change main.
- PR #190 remains ACCEPTED, open, unmerged, and waiting for an independent GitHub approval. Review list is currently empty; requested reviewer remains `SACM871`.
- Current main remains `d1edfd446921fc94b4d33803af8e941351798714`; its latest push CI #48996849223 is `startup_failure`.
- No branch protection setting was changed, no bypass used, and no application code/owner branch was modified by this checkpoint.



## إعادة تحقق سالم بعد إصلاح CI ومراجعة الدفعة — 2026-12-13 (append-only)

### Main الحالي وCI
- [VERIFIED] `main` = `b7b1e70d73ba2af383fd479cef593a0d83f70a2a`، بعد دمج PR #190.
- [VERIFIED] Android CI [#49112947576](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49112947576) = **SUCCESS** على exact main SHA أعلاه. لم تُنقل نتيجة Main CI إلى أي PR head.
- PR #190 لم يعد blocker لمزامنة الفروع؛ لا يزال يلزم من أصحاب الفروع دمج main بدمج عادي عند الحاجة، لا rebase ولا force-push.

### رؤوس PRs الحالية ونتائج CI الدقيقة
| PR | المهمة | Exact current HEAD | Android CI exact HEAD | CodeQL |
|---|---|---|---|---|
| #171 | AI-032 | `f8750890c4c7ee32628f17dd2b3a64bcde5aa7c5` | #49118730615 SUCCESS | #49118724894 SUCCESS |
| #172 | KH-014 | `9d14ef7ee467c98d6bae8bbdd569636a03bd68c8` | #49100403912 SUCCESS | يحتاج تحقق/تحديث على الرأس النهائي بعد sync |
| #176 | KH-015 | `c55e668b5204530740ad7ed944de2b43d92ff0d8` | #49120612397 SUCCESS | #49120606901 SUCCESS |
| #177 | KH-016 | `0a99e0f3e011ac7a0f45162193c80e9bb27be901` | #49119445304 SUCCESS | #49119440853 SUCCESS |
| #178 | KH-017 | `bfceda81d864c63b820f267b4a8b8b8de7238ede` | #49100426110 SUCCESS | يحتاج تحقق/تحديث على الرأس النهائي بعد sync |
| #182 | SD-006 audit | `36b6a1856724063bc8659c48b3e92c753013b6c9` | #49098062706 SUCCESS (مسجل في تقرير التدقيق) | SUCCESS (مسجل في تقرير التدقيق) |
| #183 | SD-007 audit | `38620302c670c921579e6352517ecee8a3cf6d2a` | #49098062233 SUCCESS (مسجل في تقرير التدقيق) | SUCCESS (مسجل في تقرير التدقيق) |
| #184 | SD-008 audit | `55840fe3bfcf52f31fcf95ae396a61d3e02421fd` | #49098062248 SUCCESS (مسجل في تقرير التدقيق) | SUCCESS (مسجل في تقرير التدقيق) |
| #199 | SD-007 fix | `4c0220cb2275ac083920c87cdf4402e5d9fe4ca1` | #49117533518 SUCCESS | لم يُسجل CodeQL |
| #200 | SD-008 fix | `211df7a8e107396d9a5ac7c816fb572f846c7416` | #49117534523 SUCCESS | لم يُسجل CodeQL |
| #201 | SD-006 fix | `c833656599d8a4304af57ac23aa5e1c44c8fd541` | #49117534982 SUCCESS | لم يُسجل CodeQL |

- PR workflows تخطّت Signed Release؛ SKIPPED ليس PASS. لا اختبار جهاز أو OpenList/SAF حي ثبت بهذه النتائج.
- PR descriptions/reports لبعض الفروع لا تزال تشير إلى predecessor SHAs رغم أن branch head الحالي أحدث؛ يجب reconciliation append-only قبل قرار القبول.

### Findings جديدة من مراجعة diff على الرؤوس الحالية
1. **KH-015 / PR #176 — CHANGES_REQUIRED:** `DuplicateManager.remoteGroups()` يحافظ أولاً على هوية `(baseUrl, path)` ثم يمرر `FileItem` وحده إلى المحرك الذي يستخدم `path` وحده في `distinctBy` و`used`. كما أن `byPath` يعيد إسقاط الهوية إلى path وحده. عناصر من حسابين مختلفين على المسار نفسه قد تختفي/تُربط بالحساب الخطأ. طلب اختبار cross-account على path متطابق وhash/size متطابق. التعليق: [#7674164261](https://github.com/vbv83557-arch/SAMASSVOD/pull/176#issuecomment-7674164261).
2. **KH-016 / PR #177 — CHANGES_REQUIRED:** `retry()` يفحص `retryOriginByTask[retryId]` بعد أن يرسل `enqueueInternal()` المهمة إلى executor. إذا انتهى worker بسرعة، فإن `finally` يحذف الربط قبل فحص المستدعي، فيُرجع `retry()` قيمة null رغم إنشاء retry فعلياً. طلب enqueue result متزامن واختبار deterministic. التعليق: [#7674104101](https://github.com/vbv83557-arch/SAMASSVOD/pull/177#issuecomment-7674104101).
3. **SD-006 fix / PR #201 — CHANGES_REQUIRED:** `RemoteScanService` ينشر `activeScanner` قبل استدعاء `scan()`؛ ويمكن لـACTION_CANCEL/ACTION_PAUSE أن يصل بينهما ثم يمحو reset بداية `scan()` الحالة/token. كما أن اختبار `pathScanPublishRemovesOnlyStalePathsUnderRoot` يستدعي helper وعمليات DB يدوياً ولا يشغّل `RemoteLibraryScanner.scan()`، فلا يثبت سلوك النشر أو عدم pruning عند cancellation/failure. طلب حسم lifecycle واختبارات deterministic لمسار scan الفعلي. التعليق: [#7674151619](https://github.com/vbv83557-arch/SAMASSVOD/pull/201#issuecomment-7674151619).
4. **SD-007 fix / PR #199 — REVIEW_REQUIRED:** `onStopJob()` يرجع `true` بينما مسار `coordinator.stop()/finish()` يستدعي `jobFinished(params, false)`. طلب توحيد دلالة reschedule/finish وفق عقد JobService واختبار قبل بدء worker وأثناءه. التعليق: [#7674180525](https://github.com/vbv83557-arch/SAMASSVOD/pull/199#issuecomment-7674180525).
5. **SD-008 fix / PR #200 — DEPENDENCY:** diff #200 يستدعي `AtomicBackupFileWriter` الموجود على main، لكن فحص silent short-write length لا يدخل main إلا عبر #199. ترتيب الدمج بعد فتح البوابة: #199 أولاً ثم Main CI، بعدها مزامنة #200 وCI جديد. لا تنسب length check إلى #200 منفرداً. التعليق: [#7674153842](https://github.com/vbv83557-arch/SAMASSVOD/pull/200#issuecomment-7674153842).
6. **KH-017 / PR #178 — INTEGRATION_REVIEW:** #178 يبني renderer يدوياً داخل MainActivity، بينما AI-032/#171 يضيف presentation/renderer host-driven منفصلاً. يلزم قرار تكامل واحد لتجنب renderer مزدوج أو مكون غير مستخدم؛ لا تعديل لفرع علي. كما أن #178 متأخر commit واحداً عن main الحالي، ويجب normal-sync ثم exact CI. التعليق: [#7674167792](https://github.com/vbv83557-arch/SAMASSVOD/pull/178#issuecomment-7674167792).
7. **KH-014 / PR #172 وKH-017 / PR #178:** المقارنة مع main الحالي تُظهر #172 = 17 ahead / 1 behind و#178 = 19 ahead / 1 behind؛ المطلوب normal merge لـmain إلى كل فرع من مالكه ثم exact-head CI.
8. **AI-032 / PR #171:** diff ما زال خمسة ملفات ضمن allowlist وAndroid/CodeQL ناجحان على exact head، لكن تقرير AI-032 ينتهي بعبارة pending على predecessor `aed33a2...`; مطلوب ملحق يثبت `f875089...` والنتائج/artifact ويطابق وصف PR.
9. **KH-015/#176 وKH-016/#177:** وصفا PR لا يطابقان GitHub branch heads الحاليين (`c55e668...` و`0a99e0f...` على الترتيب)، والتقارير لا تسجل أحدث commit/evidence. يلزم reconciliation؛ نجاح CI الحالي لا ينتقل تلقائياً إلى report-bearing head جديد.
10. **SD-006..SD-008 audits / #182–#184:** تظل READ-ONLY. رؤوس PR الحالية أحدث من SHA في أوصاف PR؛ حدّث الأوصاف والتقارير لتطابق exact heads وCI، مع الحفاظ على تقارير التدقيق التاريخية. PRs التنفيذية القديمة #179/#180/#181 ليست merge candidates.

### التعليقات الإدارية المنشورة
- Issue #77: [#7674130685](https://github.com/vbv83557-arch/SAMASSVOD/issues/77#issuecomment-7674130685) — ملخص رؤوس الفريق والـCI ومتطلبات الإغلاق.
- PR #176: [#7674164261](https://github.com/vbv83557-arch/SAMASSVOD/pull/176#issuecomment-7674164261).
- PR #177: [#7674104101](https://github.com/vbv83557-arch/SAMASSVOD/pull/177#issuecomment-7674104101).
- PR #178: [#7674167792](https://github.com/vbv83557-arch/SAMASSVOD/pull/178#issuecomment-7674167792).
- PR #199: [#7674180525](https://github.com/vbv83557-arch/SAMASSVOD/pull/199#issuecomment-7674180525).
- PR #200: [#7674153842](https://github.com/vbv83557-arch/SAMASSVOD/pull/200#issuecomment-7674153842).
- PR #201: [#7674151619](https://github.com/vbv83557-arch/SAMASSVOD/pull/201#issuecomment-7674151619).

### قرار سالم الحالي
- **BATCH_MERGE_BLOCKED — لا ACCEPTED ولا MERGE في هذه الجولة.**
- يبقى علي/Khaled/Saud مسؤولين عن إصلاح نطاقاتهم وتقاريرهم وفروعهم؛ سالم لم يكتب في أي فرع/تقرير يخصهم.
- بعد وصول التصحيحات وتحديث metadata: مراجعة diff كامل لكل PR، exact-head Android CI/CodeQL بحسب workflow، data/security/compatibility invariants، ثم دمج PR واحد فقط وانتظار Main CI على SHA الناتج قبل التالي.
- #199 و#200 و#201 لم تُقبل؛ #199/#200/#201 تحتاج مراجعة مستقلة كاملة بعد إغلاق findings/dependency.
- Prompt 17 ما زال NOT STARTED؛ Android device / live SAF / live OpenList / playback / install-upgrade / backup-restore كلها NOT_RUN.
- لم تتغير main في هذه المراجعة؛ آخر SHA يبقى `b7b1e70d73ba2af383fd479cef593a0d83f70a2a`.
