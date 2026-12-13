# SD-008 — Pre-Restore Snapshot Atomicity Fix

- **Owner:** Buffy (assigned by the repository owner in chat, 2026-12-13)
- **Mode:** Production fix + regression test
- **Base SHA:** `b7b1e70d73ba2af383fd479cef593a0d83f70a2a` (`main`)
- **Branch:** `ai/buffy/sd-008-pre-restore-atomic`
- **Source finding:** `docs/ai-reports/saud/SD-008` (audit PR #184)
- **Delivery status:** SUBMITTED / CI PENDING

## Finding fixed

The Pre-Restore snapshot is the rollback source for a failed restore, but `BackupManager.restore`
wrote it with a direct `FileOutputStream` and `sync()`. A crash or interruption could leave a
truncated file that looks like a usable backup.

`restore` now calls `AtomicBackupFileWriter.write(file, bytes)`: the payload goes to a temporary
file in the same directory, is synced, checked against the payload size, and only then promoted.
A failed write deletes the temporary file and never replaces or creates a partial snapshot.

The history row is still recorded only after the atomic write returns, with the real payload size.

## Files changed

- `app/src/main/java/com/samavod/vod/BackupManager.kt`
- `app/src/test/java/com/samavod/vod/PreRestoreAtomicTest.kt`

## Tests added

- `restoreWritesACompletePreRestoreSnapshotFile` — snapshot exists, is checksum-valid, is a full
  backup, and its file length matches the recorded size.
- `failedRestoreStillLeavesACompletePreRestoreSnapshotFile` — after an injected baseline-promotion
  failure the snapshot is still complete and the restored rows are correct.

## Verification

- **NOT_RUN locally:** no Gradle wrapper and no JDK in the checkout, so no local compile or test run.
- **PENDING:** exact-head Android CI on this branch.
- **NOT_RUN:** real device SAF restore and encrypted round-trip (Prompt 17).

Unchanged on purpose: manifest/integrity checks, secret exclusion, account metadata preservation,
Full/Incremental rollback order, encryption, and legacy v1 compatibility.

---

## ملحق reconciliation — 2026-12-13 (exact-head)

- المهمة: SD-008
- الرأس المرجعي الذي راجعه سالم: `96474246738de07ca18db962812816fb3b639532`
- الاعتماد على #199 محفوظ كما هو: لا دمج قبل #199 ثم sync عادي وCI جديد.
- هذا الملحق لا يغيّر أي كود؛ يثبّت مطابقة التقرير مع الرأس الحالي append-only ويحفظ السجل السابق كما هو.
- نتيجة Android CI وCodeQL على **الرأس النهائي الناتج عن هذا الملحق** تُسجَّل في وصف PR وتعليق التسليم، ولا تُنسب إلى رأس سابق.
- جهاز Android فعلي، SAF حي، OpenList حي، playback، install/upgrade/restore: NOT_RUN حتى Prompt 17.
