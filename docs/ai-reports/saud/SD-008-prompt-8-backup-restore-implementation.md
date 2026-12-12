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

- [BLOCKED] CI result could not be read: the GitHub integration returns `403 Resource not accessible by integration` for both check-runs and combined-status endpoints. Salem: please read CI at the exact PR head in the GitHub UI before deciding.

## NOT_RUN

- Real device SAF restore / encrypted backup round-trip on hardware (Prompt 17).

## Remaining risks

- The Pre-Restore *history record* is still written after the file write; if the record insert failed, the file would exist unrecorded but rollback still uses the in-memory snapshot. Unchanged from current design.

## [BLOCKED] Issue #77 publication

Posting the `[SAUD → SALEM] [STARTED]` comment to Issue #77 is blocked by a GitHub integration 403 (credentials lack issue-comment write). The branch allowlist/denylist and plan are recorded in the PR description and PR comments instead. No secrets are included.

## Scope clarification and relayed CI (documentation-only update)

- **Scope conflict flagged by Salem on PR #179:** a READ-ONLY audit assignment for SD-008 recorded in Issue #77 (comment 7621591125, per Salem's PR comment) conflicts with Saud's implementation assignment for SD-008 (independent branch + PR, regression tests, report; Salem sole reviewer/merger, no self-merge/self-acceptance).
- **Saud's position:** Saud proceeds under the implementation assignment and does not expand this PR beyond its allowlist. This update changes documentation only — no production code is modified. If Salem rules that the READ-ONLY assignment governs, Salem may close/reject PR #179 without merging code; the verified-gap analysis above remains usable as the audit deliverable. Saud awaits Salem's `ACCEPTED` / `CHANGES_REQUIRED` / `REJECTED` decision and does not merge or approve this work himself.
- **Relayed CI (Salem, PR #179 comment 7633995117):** run `#48865057796` SUCCESS, artifact `#16563743759`, on predecessor HEAD `728f925043190aecdce6e62cf2a9746ab21c89d0`.
- **Caveat:** that relayed SUCCESS applies to the predecessor only and does **not** transfer to the current or final HEAD. This documentation commit creates a new exact HEAD; CI for that exact HEAD still needs to be read in the GitHub UI by Salem (Saud's integration read remains 403). The `[BLOCKED]` notes above are therefore superseded only to the extent of recording Salem's relay for the predecessor — they are not claimed as a PASS for the final HEAD.
- Status remains: **SUBMITTED / UNDER_PRIMARY_REVIEW**. NOT_RUN: real device SAF restore / encrypted round-trip (Prompt 17).
