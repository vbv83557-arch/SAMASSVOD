# SD-008 — Prompt 8: Backup & Restore Integrity Implementation

- **Owner:** Saud
- **Base SHA:** `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`
- **Branch:** `ai/saud/sd-008-backup-restore-implementation`
- **Delivery status:** SUBMITTED / UNDER_PRIMARY_REVIEW
- **PR:** #179 — https://github.com/vbv83557-arch/SAMASSVOD/pull/179
- **Implementation HEAD SHA:** `9cc54c5c79007200c4e8f5e22cf9145407e3e79b` (code `da2f8a9`/`b709406` + second test)
- **Exact final HEAD:** the report-update commit containing this file. The exact SHA is recorded in PR #179.

## Verified gap addressed

**Pre-Restore safety snapshot was written non-atomically.**
`BackupManager.restore()` wrote the rollback snapshot with a direct `FileOutputStream`. An interruption mid-write (process kill, ENOSPC) left a truncated safety file that could not be used for rollback. The snapshot is now written through `AtomicBackupFileWriter` (temp-write → sync → size check → atomic rename), the same mechanism already used for the incremental baseline.

Verified-not-repeated: PBKDF2/AES-GCM `BackupEncryption`, SHA-256 manifest + record-count checks in `preview()`, whitelist settings snapshot/restore, and in-memory rollback in Full/Incremental restore were already correct in `main` (AI-018/AI-019), so they are unchanged.

## Files changed

- `app/src/main/java/com/samavod/vod/BackupManager.kt`
- `app/src/test/java/com/samavod/vod/PreRestoreAtomicTest.kt` (new: 2 tests)
- `docs/ai-reports/saud/SD-008-prompt-8-backup-restore-implementation.md`

## Tests

- `restoreWritesACompletePreRestoreSnapshotFile` — after a successful restore, the recorded Pre-Restore file exists, matches the recorded size, and passes `preview()` with a valid checksum.
- `failedRestoreStillLeavesACompletePreRestoreSnapshotFile` — fault injected after DB + settings restore (baseline promotion): the restore fails and rolls back, yet the Pre-Restore snapshot is still complete and checksum-valid, and the previous library is intact. This covers the exact moment the snapshot is the only rollback source.

## CI status

- CI migration (per Salem comment 7649478780 on PR #179, referencing the full CI decision in Issue #77 comment 7649476052): validation now runs exclusively in `vbv83557-arch/SAMASSVOD_CI`, workflow `.github/workflows/private-source-android-ci.yml`, dispatched via the Cloudflare push webhook (scheduled branch poller / `workflow_dispatch` as fallback) with `inputs.source_ref` = exact source SHA and `inputs.source_branch` = branch name. The old in-repository workflow is no longer used, waited on, or re-run.
- That workflow checks out the exact private source revision, verifies the checked-out SHA equals `source_ref`, then runs Android Lint (`lintDebug`), unit/Robolectric tests (`testDebugUnitTest`), and Debug APK assembly (`assembleDebug`), uploading artifact `samavod-debug-<exact SHA>`. An HTTP 429 from Maven Central, if encountered, is classified as a dependencies/infrastructure failure (not a code failure), recorded, and retried moderately.
- Predecessor HEAD `728f925043190aecdce6e62cf2a9746ab21c89d0`: Salem relayed run `#48865057796` SUCCESS, artifact `#16563743759` (PR #179 comment 7633995117). Historical only; **not** transferred to the exact final HEAD.
- Exact final HEAD: the commit containing this report (docs-only CI-status update on top of `bf6c7afc`; production code and tests unchanged from implementation HEAD `9cc54c5c79007200c4e8f5e22cf9145407e3e79b` / code `da2f8a9` / `b709406`). Its exact SHA is recorded in PR #179. The SAMASSVOD_CI run link and result for this exact SHA are recorded in the superseding comment on PR #179, because embedding them in this file would create a newer HEAD and invalidate them. No PASS is claimed here until that run is verified at the exact SHA.
- [BLOCKED] Saud's GitHub integration read of the old check-runs/combined status returns `403 Resource not accessible by integration`. Salem: please verify the SAMASSVOD_CI run at the exact final HEAD above in the GitHub UI before deciding.
- Previous exact HEAD `e0b131e1d6843ac38d55c122bacf83de996b6ad1` (docs-only CI-status update on top of `bf6c7afc`; production code and tests unchanged from implementation HEAD `9cc54c5c79007200c4e8f5e22cf9145407e3e79b` / code `da2f8a9` / `b709406`): Salem verified in `vbv83557-arch/SAMASSVOD_CI` (workflow `private-source-android-ci.yml`) run `#48960951343` SUCCESS at the matching source SHA — Android Lint + Unit/Robolectric + Debug APK upload PASS; artifact `#16611197753`, `samavod-debug-e0b131e1d6843ac38d55c122bacf83de996b6ad1`, 3,625,355 bytes (PR #179 comment 7649789772). Appended per Salem's reconciliation instruction; this `[VERIFIED]` evidence is attached to predecessor `e0b131e1` only and is **not** transferred to the new exact final HEAD (the report-update commit containing this file, docs-only; production code and tests unchanged). That new exact HEAD receives its own SAMASSVOD_CI run on push; its verbatim run URL/artifact will be recorded in the superseding comment on PR #179, and Salem's verification remains requested since Saud's integration cannot list/read Actions runs (`403` on check-runs / Issue #77).

## NOT_RUN

- Real device SAF restore / encrypted backup round-trip on hardware (Prompt 17).

## Remaining risks

- The Pre-Restore *history record* is still written after the file write; if the record insert failed, the file would exist unrecorded but rollback still uses the in-memory snapshot. Unchanged from current design.

## Scope authorization

- Per Salem's authorization comment 7649299281 on PR #179, recorded with reference to the owner decision in Issue #77, SD-008 is READ-WRITE within this PR's current allowlist. `AtomicBackupFileWriter` / `ScheduledBackupService` (SD-007) and the scan engine (SD-006) are untouched by this PR.
- [BLOCKED] Issue #77 publication: posting the `[SAUD → SALEM] [STARTED]` comment remains blocked by a GitHub integration 403 (retried at closure). Allowlist/denylist and status are recorded in PR #179 and its comments instead. No secrets are included.

## Delivery status

- Status remains: **SUBMITTED / UNDER_PRIMARY_REVIEW**. NOT_RUN: real device SAF restore / encrypted round-trip (Prompt 17). No self-merge, no self-acceptance.

---

## Append-only review reconciliation — 2026-12-12

This section supersedes inaccurate/stale wording above without rewriting the historical record.

### Exact-head CI verification

Per Salem's verification in PR #179 comment `7650270394`, the exact source HEAD `7ff3195db0803741f167f6b7dda1e9ef41967ef9` was checked out and SHA-verified by `vbv83557-arch/SAMASSVOD_CI`:

- Run `#48963595281`, attempt 1: dependency/infrastructure failure caused by Maven Central HTTP 429 while resolving `org.robolectric:nativeruntime-dist-compat:1.0.16`; no artifact was produced by that attempt.
- Run `#48963595281`, attempt 2: **SUCCESS** on the same exact source SHA.
- Exact-source checkout verification: PASS.
- Android Lint (`lintDebug`): PASS.
- Unit/Robolectric tests (`testDebugUnitTest`): PASS.
- Debug APK assembly (`assembleDebug`): PASS.
- Artifact upload: PASS; artifact `#16613365423`, `samavod-debug-7ff3195db0803741f167f6b7dda1e9ef41967ef9`, 3,625,362 bytes.
- Artifact SHA-256: `33f2576e9b987b5ffbbd8c221d72842f9f71ad39697da3eed593e6348eed52f4`.
- Run URL: https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48963595281

This PASS applies only to source HEAD `7ff3195db0803741f167f6b7dda1e9ef41967ef9`; it is not transferable to this report-update commit or any later HEAD. A new exact-head CI run is required after this append-only update.

### Correction — AtomicBackupFileWriter guarantee

The earlier sentence in **Verified gap addressed** saying `AtomicBackupFileWriter` performs a “size check” is inaccurate. Inspection of the implementation shows that it writes the temporary file, calls `fd.sync()`, closes the stream, and promotes the temporary file; there is no explicit `temporary.length() == bytes.size` check in the current writer. The report therefore makes no claim that such a size check exists. This is a documentation correction only: `AtomicBackupFileWriter` is outside this PR's allowlist/owned SD-007 scope and was not modified. The two Pre-Restore tests independently verify the resulting snapshot's recorded size and checksum after the restore paths they exercise; they do not test simulated partial temporary-file writes.

### Current review boundaries

- PR #179 remains OPEN and SUBMITTED / UNDER_PRIMARY_REVIEW; no self-approval or merge.
- The allowlist remains exactly `BackupManager.kt`, `PreRestoreAtomicTest.kt`, and this report. No SD-006/SD-007 files were changed.
- Real-device SAF restore and encrypted backup round-trip remain NOT_RUN (Prompt 17).

---

## Append-only continuation — 2026-12-12 (main sync to d1edfd4)

- Synced with current `main` `d1edfd446921fc94b4d33803af8e941351798714` by normal merge PR #193 (merge commit `45f084cb6faa004f09c4b19e5a34b96fde05fd95`); no rebase/force-push. Net tree change from the main side since base `254bf64a`: `.github/workflows/android-ci.yml` (Actions pinned to immutable SHAs; temporary CI dispatch relay added and removed on main — net zero). No SD-008 production/test files changed by the sync.
- Previous verified exact HEAD `45f084cb6faa004f09c4b19e5a34b96fde05fd95`: in-repository Android CI run `49009404066` — job "Unit tests and debug APK" SUCCESS, CodeQL SUCCESS (Signed release APK skipped, as expected on PRs). That PASS is attached to `45f084cb` only and is **not** transferred to this new report-bearing HEAD.
- Correction restated for the synced tree: on this branch `AtomicBackupFileWriter` is the `main` version (temp-write → `fd.sync()` → close → atomic rename) with **no** explicit `temp.length() == bytes.size` check. Any "size check" wording above is superseded by the correction section above. The size check exists only on the SD-007 branch (PR #181), which is not part of this PR. Documentation correction only; `AtomicBackupFileWriter.kt` is outside this PR's allowlist and was not modified.
- This appendix is docs-only beyond the sync; production code and tests are unchanged from implementation HEAD `9cc54c5c79007200c4e8f5e22cf9145407e3e79b` (code `da2f8a9`/`b709406`).
- Exact final HEAD: the commit containing this appendix. The original Android CI (`.github/workflows/android-ci.yml`, `pull_request` to `main`) must pass and be verified on this exact HEAD before any QUEUE_COMPLETE declaration; no PASS is claimed here until verified. Its verbatim run will be recorded in a comment on PR #179 (comments do not change HEAD).
- Salem checkpoint (Issue #77 comment 7656410237 §4) requires: reports/PR descriptions matching code and current HEAD, normal main sync, then original Android CI on exact final HEAD per PR. History is preserved append-only; allowlist is not expanded.
- Status remains: **SUBMITTED / UNDER_PRIMARY_REVIEW**. NOT_RUN: real device SAF restore / encrypted round-trip (Prompt 17). No self-merge, no self-acceptance.
