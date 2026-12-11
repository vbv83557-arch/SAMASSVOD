# SD-008 — Prompt 8: Backup & Restore Integrity Implementation

- **Owner:** Saud
- **Base SHA:** `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`
- **Branch:** `ai/saud/sd-008-backup-restore-implementation`
- **Delivery status:** SUBMITTED / UNDER_PRIMARY_REVIEW
- **PR:** #179 — https://github.com/vbv83557-arch/SAMASSVOD/pull/179
- **Implementation HEAD SHA:** `b709406b258b0f07e99155f0341625bc25b6e9da`
- **Exact final HEAD:** the report-update commit containing this file (report-only change; code HEAD above). The exact SHA is recorded in PR #179.

## Verified gap addressed

**Pre-Restore safety snapshot was written non-atomically.**
`BackupManager.restore()` wrote the rollback snapshot with a direct `FileOutputStream`. An interruption mid-write (process kill, ENOSPC) left a truncated safety file that could not be used for rollback. The snapshot is now written through `AtomicBackupFileWriter` (temp-write → sync → size check → atomic rename), the same mechanism already used for the incremental baseline.

Verified-not-repeated: PBKDF2/AES-GCM `BackupEncryption`, SHA-256 manifest + record-count checks in `preview()`, whitelist settings snapshot/restore, and in-memory rollback in Full/Incremental restore were already correct in `main` (AI-018/AI-019), so they are unchanged.

## Files changed

- `app/src/main/java/com/samavod/vod/BackupManager.kt`
- `app/src/test/java/com/samavod/vod/PreRestoreAtomicTest.kt` (new: 1 test)

## Tests

- `restoreWritesACompletePreRestoreSnapshotFile`: after a restore, the recorded Pre-Restore file exists, has the recorded size, and passes `preview()` with a valid checksum and full (non-incremental) format.

## CI status

- [BLOCKED] CI result could not be read: the GitHub integration returns `403 Resource not accessible by integration` for both check-runs and combined-status endpoints on this HEAD. PR `mergeable_state` was `unstable` at last read (checks not completed/accessible). Salem: please read CI at the exact PR head before deciding.

## NOT_RUN

- Real device SAF restore / encrypted backup round-trip on hardware (Prompt 17).

## Remaining risks

- The Pre-Restore *history record* is still written after the file write; if the record insert failed, the file would exist unrecorded but rollback still uses the in-memory snapshot. Unchanged from current design.

## [BLOCKED] Issue #77 publication

Posting the `[SAUD → SALEM] [STARTED]` comment to Issue #77 is blocked by a GitHub integration 403 (credentials lack issue-comment write). The branch allowlist/denylist and plan are recorded in the PR description instead. No secrets are included.
