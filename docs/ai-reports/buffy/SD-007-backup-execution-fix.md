# SD-007 — Scheduled Backup Execution Fix

- **Owner:** Buffy (assigned by the repository owner in chat, 2026-12-13)
- **Mode:** Production fix + regression tests
- **Base SHA:** `b7b1e70d73ba2af383fd479cef593a0d83f70a2a` (`main`)
- **Branch:** `ai/buffy/sd-007-atomic-backup-write`
- **Source findings:** `docs/ai-reports/saud/SD-007-prompt-6-backup-execution.md` (audit PR #183)
- **Delivery status:** SUBMITTED / CI PENDING

## Findings fixed

### F1 — Silent short write was promoted
`AtomicBackupFileWriter.write` now reads `temporary.length()` after `sync()` and throws
`IOException("Incomplete backup write: ...")` when it differs from the payload size. The
temporary file is deleted by the existing catch block and the previous backup stays intact.

### F2 — Scheduled history recorded without verifying the promoted file
`persistScheduledBackup` now checks that the returned file exists and that its length equals the
payload size before it calls `record(...)`. A short or missing destination throws
`IOException("Backup file verification failed after write")`, so no history row is written.

### F3 — Duplicate scheduled runs and skipped `jobFinished`
`ScheduledBackupService` now owns a single-run guard (`ScheduledBackupRunCoordinator`):

- A second `onStartJob` while a run is active returns `false` immediately; no duplicate work is queued.
- `ScanDatabase` is constructed inside the worker `try` block, so a construction failure still
  runs `finally` and releases the run.
- `onStopJob` before the worker starts completes the run exactly once and releases the guard.
  `onStopJob` after the worker started only interrupts it; the worker `finally` finishes the run.
- `jobFinished` is invoked exactly once per accepted run.

## Files changed

- `app/src/main/java/com/samavod/vod/AtomicBackupFileWriter.kt`
- `app/src/main/java/com/samavod/vod/ScheduledBackupService.kt`
- `app/src/test/java/com/samavod/vod/AtomicBackupFileWriterTest.kt`
- `app/src/test/java/com/samavod/vod/ScheduledBackupServiceTest.kt`

## Tests added

- `silentShortWriteIsRejectedBeforePromotion`
- `truncatedDestinationIsNotRecordedAsScheduledHistory`
- Coordinator tests: duplicate start rejected, first run finishes exactly once, stop before start,
  stop while running, submission failure releases the guard.

## Verification

- **NOT_RUN locally:** the checkout has no Gradle wrapper and no JDK, so no local compile or test run.
- **PENDING:** exact-head Android CI on this branch.
- **NOT_RUN:** real device JobScheduler / SAF destination backup (Prompt 17).

No secrets, no schema change, no package/signature identity change.
