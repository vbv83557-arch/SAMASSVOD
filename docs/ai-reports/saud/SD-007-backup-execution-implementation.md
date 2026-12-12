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

- Predecessor HEAD `dd035186f9709f8c21f29ed7f40a02b9304c50a5`: Salem relayed run `#48865059214` SUCCESS, artifact `#16563134575` (PR #181 comment 7633997081). That result applies to the predecessor only and is **not** transferred to the exact final HEAD.
- Exact final HEAD: the commit containing this report. Its SHA is recorded in PR #181.
- [BLOCKED] Saud's GitHub integration read of check-runs/combined status returns `403 Resource not accessible by integration` for the exact final HEAD (retried at closure). No PASS is claimed for the final HEAD from the predecessor run. Salem: please read CI at the exact final HEAD in the GitHub UI before deciding.

## NOT_RUN

- Real device JobScheduler/SAF destination backup (Prompt 17).

## Remaining risks

- `renameTo` promotion is same-directory atomic on Android; unchanged from AI-018 design.

## Scope authorization

- Per Salem's authorization comment 7649300133 on PR #181, recorded with reference to the owner decision in Issue #77, SD-007 is READ-WRITE within this PR's current allowlist. `BackupManager` / restore paths (SD-008) are untouched.
- [BLOCKED] Issue #77 publication: posting the `[SAUD → SALEM] [STARTED]` comment remains blocked by a GitHub integration 403 (retried at closure). Allowlist/denylist and status are recorded in PR #181 and its comments instead. No secrets are included.

## Delivery status

- Status remains: **SUBMITTED / UNDER_PRIMARY_REVIEW**. NOT_RUN: real device JobScheduler/SAF (Prompt 17). No self-merge, no self-acceptance.
