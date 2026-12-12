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

- Predecessor HEAD `728f925043190aecdce6e62cf2a9746ab21c89d0`: Salem relayed run `#48865057796` SUCCESS, artifact `#16563743759` (PR #179 comment 7633995117). That result applies to the predecessor only and is **not** transferred to the exact final HEAD.
- Exact final HEAD: the commit containing this report. Its SHA is recorded in PR #179.
- [BLOCKED] Saud's GitHub integration read of check-runs/combined status returns `403 Resource not accessible by integration` for the exact final HEAD (retried at closure). No PASS is claimed for the final HEAD from the predecessor run. Salem: please read CI at the exact final HEAD in the GitHub UI before deciding.

## NOT_RUN

- Real device SAF restore / encrypted backup round-trip on hardware (Prompt 17).

## Remaining risks

- The Pre-Restore *history record* is still written after the file write; if the record insert failed, the file would exist unrecorded but rollback still uses the in-memory snapshot. Unchanged from current design.

## Scope authorization

- Per Salem's authorization comment 7649299281 on PR #179, recorded with reference to the owner decision in Issue #77, SD-008 is READ-WRITE within this PR's current allowlist. `AtomicBackupFileWriter` / `ScheduledBackupService` (SD-007) and the scan engine (SD-006) are untouched by this PR.
- [BLOCKED] Issue #77 publication: posting the `[SAUD → SALEM] [STARTED]` comment remains blocked by a GitHub integration 403 (retried at closure). Allowlist/denylist and status are recorded in PR #179 and its comments instead. No secrets are included.

## Delivery status

- Status remains: **SUBMITTED / UNDER_PRIMARY_REVIEW**. NOT_RUN: real device SAF restore / encrypted round-trip (Prompt 17). No self-merge, no self-acceptance.
