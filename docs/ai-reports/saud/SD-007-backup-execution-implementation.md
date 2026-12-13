# SD-007 — Prompt 6: Backup Execution Implementation

- **Owner:** Saud
- **Base SHA:** `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`
- **Branch:** `ai/saud/sd-007-backup-execution-implementation`
- **Delivery status:** SUBMITTED / UNDER_PRIMARY_REVIEW
- **PR:** #181 — https://github.com/vbv83557-arch/SAMASSVOD/pull/181
- **Implementation HEAD SHA:** `2e59b69894a7c55d7a59de774a3b98b4d5b18691`
- **Guard-leak fix commit:** `42f9ff7404b997f8198ab5be35703f9db822391f`
- **Exact final HEAD:** the report-update commit containing this file (report-only change on top of the guard-leak fix; code HEAD above). The exact SHA is recorded in PR #181.

## Verified gaps addressed

1. **Silent short write could be promoted.**
   `AtomicBackupFileWriter` synced and promoted the temp file without verifying its length. A partial flush that returns without throwing (e.g. ENOSPC mid-write) would replace a good backup with a truncated one. The writer now verifies `temporary.length() == bytes.size` before promotion and throws `IOException("Incomplete backup write: ...")`, deleting the temp file and leaving the previous backup untouched.

2. **Scheduled history recorded without verifying the promoted file.**
   `persistScheduledBackup` recorded history based only on the writer returning. It now verifies the saved file exists and its length equals the payload size; otherwise it throws and records nothing.

3. **Duplicate scheduled runs.**
   A second `onStartJob` while a backup is running queued a duplicate. An `AtomicBoolean` guard now rejects the duplicate immediately (returns `false`, so no `jobFinished` is owed and the first run keeps ownership of its params).
   Self-review fix (42f9ff7): the guard is released only after database close and `jobFinished`, inside nested `finally` blocks so it can never leak — including when `ScanDatabase` construction or `executor.submit` itself throws (submission failure returns `false` and releases the guard). Previously a setup failure before the inner `try` would have left the guard stuck `true` forever and skipped `jobFinished`.

## Files changed

- `app/src/main/java/com/samavod/vod/AtomicBackupFileWriter.kt`
- `app/src/main/java/com/samavod/vod/ScheduledBackupService.kt`
- `app/src/test/java/com/samavod/vod/AtomicBackupFileWriterTest.kt` (+1 test)
- `app/src/test/java/com/samavod/vod/ScheduledBackupServiceTest.kt` (+1 test)
- `docs/ai-reports/saud/SD-007-backup-execution-implementation.md`

## Tests

- `silentShortWriteIsRejectedBeforePromotion`: short silent write rejected, previous backup intact, no `.tmp` left.
- `truncatedDestinationIsNotRecordedAsScheduledHistory`: a writer returning a short file → no history entry.

## CI status

- CI migration (per Salem comment 7649479581 on PR #181, referencing the full CI decision in Issue #77 comment 7649476052): validation now runs exclusively in `vbv83557-arch/SAMASSVOD_CI`, workflow `.github/workflows/private-source-android-ci.yml`, dispatched via Cloudflare push webhook (scheduled branch poller / `workflow_dispatch` fallback) with `inputs.source_ref` = exact source SHA and `inputs.source_branch` = branch name. The old in-repository workflow is no longer used, waited on, or re-run.
- That workflow checks out the exact private source revision, verifies the checked-out SHA equals `source_ref`, then runs Android Lint (`lintDebug`), unit/Robolectric tests (`testDebugUnitTest`), and Debug APK assembly (`assembleDebug`), uploading artifact `samavod-debug-<exact SHA>`. An HTTP 429 from Maven Central, if encountered, is classified as a dependencies/infrastructure failure (not a code failure), recorded, and retried moderately.
- Predecessor HEAD `dd035186f9709f8c21f29ed7f40a50a5`: Salem relayed run `#48865059214` SUCCESS, artifact `#16563134575` (PR #181 comment 7633997081). Historical only; **not** transferred to the exact final HEAD.
- Exact final HEAD: the commit containing this report (docs-only CI-status update on top of `bcdc3bcc`; production code and tests unchanged from implementation HEAD `2e59b69894a7c55d7a59de774a3b98b4d5b18691` / guard-leak fix `42f9ff7404b997f8198ab5be35703f9db822391f`). Its exact SHA is recorded in PR #181. The SAMASSVOD_CI run link and result for this exact SHA are recorded in the superseding comment on PR #181, because embedding them in this file would create a newer HEAD and invalidate them. No PASS is claimed here until that run is verified at the exact SHA.
- [BLOCKED] Saud's GitHub integration read of the old check-runs/combined status returns `403 Resource not accessible by integration`. Salem: please verify the SAMASSVOD_CI run at the exact final HEAD above in the GitHub UI before deciding.
- Previous exact HEAD `21fe117f8b72b95a857534cd510992273efe3a66` (docs-only CI-status update on top of `bcdc3bcc`; production code and tests unchanged from implementation HEAD `2e59b69894a7c55d7a59de774a3b98b4d5b18691` / guard-leak fix `42f9ff7404b997f8198ab5be35703f9db822391f`): Salem verified in `vbv83557-arch/SAMASSVOD_CI` (workflow `private-source-android-ci.yml`) run `#48960951802` SUCCESS at the matching source SHA — Android Lint + Unit/Robolectric + Debug APK upload PASS; artifact `#16611541782`, `samavod-debug-21fe117f8b72b95a857534cd510992273efe3a66`, 3,625,911 bytes (PR #181 comment 7649790684). Appended per Salem's reconciliation instruction; this `[VERIFIED]` evidence is attached to predecessor `21fe117f` only and is **not** transferred to the new exact final HEAD (the report-update commit containing this file, docs-only; production code and tests unchanged). That new exact HEAD receives its own SAMASSVOD_CI run on push; its verbatim run URL/artifact will be recorded in the superseding comment on PR #181, and Salem's verification remains requested since Saud's integration cannot list/read Actions runs (`403 Resource not accessible by integration` on check-runs / Issue #77).

## NOT_RUN

- Real device JobScheduler/SAF destination backup (Prompt 17).

## Remaining risks

- `renameTo` promotion is same-directory atomic on Android; unchanged from AI-018 design.

## Scope authorization

- Per Salem's authorization comment 7649300133 on PR #181, recorded with reference to the owner decision in Issue #77, SD-007 is READ-WRITE within this PR's current allowlist. `BackupManager` / restore paths (SD-008) are untouched.
- [BLOCKED] Issue #77 publication: posting the `[SAUD → SALEM] [STARTED]` comment remains blocked by a GitHub integration 403 (retried at closure). Allowlist/denylist and status are recorded in PR #181 and its comments instead. No secrets are included.

## Delivery status

- Status remains: **SUBMITTED / UNDER_PRIMARY_REVIEW**. NOT_RUN: real device JobScheduler/SAF (Prompt 17). No self-merge, no self-acceptance.

---

## Append-only continuation — 2026-12-12 (main sync to d1edfd4)

- Synced with current `main` `d1edfd446921fc94b4d33803af8e941351798714` by normal merge PR #192 (merge commit `d3bbf14635711a7c6be1853575364da7abd651a2`); no rebase/force-push. Net tree change from the main side since base `254bf64a`: `.github/workflows/android-ci.yml` (Actions pinned to immutable SHAs; temporary CI dispatch relay added and removed on main — net zero). No SD-007 production/test files changed by the sync.
- Previous verified exact HEAD `02eb02042364b0300b4ca1d157273bd2c09087a4`: Salem verified SAMASSVOD_CI run `#48963616182` SUCCESS at that exact SHA — checkout/SHA verification, Android Lint, Unit/Robolectric, assembleDebug and artifact upload PASS; artifact `#16612330602`, `samavod-debug-02eb02042364b0300b4ca1d157273bd2c09087a4`, 3,625,351 bytes (PR #181 comment 7650192354). That PASS is attached to `02eb0204` only and is **not** transferred to this new report-bearing HEAD.
- This appendix is docs-only beyond the sync; production code and tests are unchanged from implementation HEAD `2e59b69894a7c55d7a59de774a3b98b4d5b18691` / guard-leak fix `42f9ff7404b997f8198ab5be35703f9db822391f`.
- Exact final HEAD: the commit containing this appendix. The original Android CI (`.github/workflows/android-ci.yml`, `pull_request` to `main`) must pass and be verified on this exact HEAD before any QUEUE_COMPLETE declaration; no PASS is claimed here until verified.
- Salem checkpoint (Issue #77 comment 7656410237 §4) requires: reports/PR descriptions matching code and current HEAD, normal main sync, then original Android CI on exact final HEAD per PR. History is preserved append-only; allowlist is not expanded.
- Status remains: **SUBMITTED / UNDER_PRIMARY_REVIEW**. NOT_RUN: real device JobScheduler/SAF destination backup (Prompt 17). No self-merge, no self-acceptance.

---

## Append-only continuation — 2026-12-13 (stop-before-start lifecycle fix)

Addresses Salem's preliminary review finding (PR #181 comment 7657780108): the previous `AtomicBoolean` guard could leak. `running` was set before `executor.submit`; if `onStopJob` cancelled the `Future` before the Runnable began, the worker's `finally` (which released the guard and called `jobFinished`) never executed, so the guard stayed stuck and every later job was rejected. The existing tests covered persist/write/history but not stop-before-worker-start or restart after cancel.

Fix (within the SD-007 allowlist only — `ScheduledBackupService.kt` + `ScheduledBackupServiceTest.kt` + this report):

- New internal `ScheduledBackupRunCoordinator` owns the single-run guard with a per-run token:
  - `start()` claims the run under a lock, submits the task and attaches the future atomically under the same lock, so a stop cannot slip between queueing and attachment. Submission failure releases the guard and returns `false` (no `jobFinished` owed).
  - The worker calls `markStarted(token)` first; if `onStopJob` already claimed the run, it returns without doing work and without finishing again.
  - `stop()` before worker start completes the run exactly once (cancel future → release guard → invoke finish/`jobFinished`) — the worker never starts, so nothing else could.
  - `stop()` while running only interrupts the future; the guard stays held until the worker's own `finally` (after DB close) calls `finish(token)`, which invokes `jobFinished` exactly once. No early release, no overlap.
  - `finish`/`stop` are idempotent per token; the finish action runs exactly once outside the lock.
- `ScheduledBackupService` now delegates start/stop to the coordinator; `onStartJob` returns the coordinator's accept/reject, `onStopJob` delegates to `coordinator.stop()` and still returns `true`.

New deterministic tests in `ScheduledBackupServiceTest` (now 6 tests):

- `stopBeforeWorkerStartReleasesGuardAndLaterRunIsAccepted`: queued-but-not-started task is stopped → finished exactly once, guard released, future cancelled; draining it runs no work and no second finish; a later run is accepted and completes.
- `stopWhileRunningDoesNotReleaseGuardEarlyOrAllowOverlap`: real single-thread executor; stop during execution interrupts but does not finish or release the guard, an overlapping start is rejected, and the worker's finally finishes exactly once after cleanup.
- `duplicateStartIsRejectedAndFirstRunFinishesExactlyOnce`: second start while queued is rejected; only one task queued; first run finishes exactly once.

Unchanged from prior sections: silent-short-write rejection, promoted-file verification before history, duplicate-run rejection semantics, and negative scope (no `BackupManager`/restore, scan-engine, DB/schema, OpenList or UI files touched).

- Previous exact HEAD `49ab435057bba37383dbfa5e4d1df4f976a71e51`: original Android CI run `49009363879` SUCCESS (Unit tests and debug APK), CodeQL run `49009359566` SUCCESS. That PASS is attached to `49ab4350` only and is **not** transferred to this new report-bearing HEAD.
- Exact final HEAD: the commit containing this appendix (plus the two preceding code/test commits `43091a33`, `9659a11d`/`a7b50c13`, `65a8b92d` on this branch). The original Android CI (`.github/workflows/android-ci.yml`) must pass on this exact HEAD; no PASS is claimed here until verified. Its verbatim run will be recorded in a comment on PR #181 (comments do not change HEAD).
- NOT_RUN: real device JobScheduler/SAF destination backup (Prompt 17).
- Status remains: **SUBMITTED / UNDER_PRIMARY_REVIEW**. No self-merge, no self-acceptance. No secrets included.
