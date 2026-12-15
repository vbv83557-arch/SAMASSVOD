# SD-007 — Prompt 6: تنفيذ النسخ الاحتياطي (تدقيق READ-ONLY) (SD-007 — Prompt 6: Backup Execution (READ-ONLY Audit))

- **Owner:** Saud
- **Mode:** READ-ONLY audit only — no production code, no new tests in this PR
- **Base SHA:** `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23` (`main`)
- **Branch:** `ai/saud/sd-007-backup-execution-audit`
- **Delivery status:** SUBMITTED / UNDER_PRIMARY_REVIEW
- **Scope decision:** Salem `CHANGES_REQUIRED — SCOPE DECISION` on PR #181 (comment 7648611397). PR #181 and its branch are preserved unchanged as historical evidence; no acceptance or merge is requested for that implementation PR.

## نطاق التدقيق (Scope of audit)

`AtomicBackupFileWriter.kt` and `ScheduledBackupService.kt` on `main`, plus existing tests `AtomicBackupFileWriterTest.kt` and `ScheduledBackupServiceTest.kt`. `BackupManager` restore paths belong to SD-008 and were not modified or re-audited here beyond the shared writer's call sites.

## النتائج الموثّقة على `main` (Verified findings on `main`)

### F1 — كتابة قصيرة صامتة كانت ستُرقّى (F1 — A silent short write would be promoted)

`AtomicBackupFileWriter.write` writes the payload to a `.tmp` file, calls `sync()`, then promotes with `renameTo`. Throwing failures are handled correctly (temp deleted, previous backup untouched). However, there is **no length verification** between sync and promotion: if a flush ever returned without throwing while writing fewer bytes than the payload (e.g. partial flush on ENOSPC), the truncated temp file would be promoted over a good backup.

### F2 — يُسجَّل السجل المجدول دون التحقق من الملف المرقّى (F2 — Scheduled history is recorded without verifying the promoted file)

`persistScheduledBackup` validates the payload with `preview()`, calls the injected writer, then records history using `bytes.size` from the in-memory payload — it never checks that the returned file exists or that its length equals the payload size. With the production atomic writer this only matters together with F1, but a writer returning a short file would still produce a history entry claiming the full size. (A throwing writer correctly records nothing — covered by existing tests.)

### F3 — استدعاءات `onStartJob` المكررة تُصفّ في الانتظار، وفشل الإعداد قد يتخطى `jobFinished` (F3 — Duplicate `onStartJob` calls are queued, and setup failure can skip `jobFinished`)

`ScheduledBackupService.onStartJob` submits to a single-thread executor and overwrites `current`; a second start while a backup runs queues a duplicate run instead of being rejected, and `onStopJob` only cancels the most recent `Future`. Additionally, `ScanDatabase(this)` is constructed inside the submitted lambda but **before** the `try` block: if construction throws, the `finally` (DB close + `jobFinished`) never runs for that job.

## السلوك الصحيح الموجود أصلًا في `main` (Correct behavior already present in `main`)

- Temp file is written beside the destination with a UUID name and synced before promotion.
- Any thrown write/promotion failure deletes the temp file and leaves the previous backup intact.
- `persistScheduledBackup` runs validation before writing, and records history only after the writer returns normally.
- Failed promotion (`renameTo == false`) throws and preserves the previous backup.

## أدلة الاختبار الحالية على `main` (Existing test evidence on `main`)

`AtomicBackupFileWriterTest` (4 tests):

- `completedWriteReplacesDestinationWithExactPayload`
- `interruptedWritePreservesPreviousBackupAndRemovesPartialFile` (throwing partial write)
- `failedFirstWriteDoesNotLeaveAUsableLookingBackup`
- `failedPromotionPreservesPreviousBackupAndRemovesCompletedTemporaryFile`

`ScheduledBackupServiceTest` (2 tests):

- `failedFileWriteDoesNotCreateScheduledBackupHistoryEntry` (throwing writer)
- `scheduledBackupIsRecordedOnlyAfterVerifiedFilePromotion` (test writer itself checks promoted length before recording)

There is **no** test on `main` for a silent short write (no throw), for a writer returning a short file to `persistScheduledBackup`, or for duplicate `onStartJob` rejection. Those cases were covered only in preserved PR #181 and are not merged.

## الفجوات / NOT_RUN (Gaps / NOT_RUN)

- **NOT_RUN:** real device JobScheduler / SAF destination backup (Prompt 17).
- **NOT_RUN in this PR:** test execution — this is a docs-only audit PR; CI on the exact HEAD must be read by Salem in the GitHub UI (Saud's integration check-run read returns 403).
- `renameTo` promotion relies on same-directory atomic rename semantics on Android (AI-018 design, unchanged).

## أدلة التنفيذ التاريخية (محفوظة، غير مطلوبة للدمج) (Historical implementation evidence (preserved, not requested for merge))

PR #181 at HEAD `ba0d32b5ceedaec8ae1bcedf5a0f054fb6b7eeb1` contains a proposed fix (temp-length check before promotion, promoted-file size check before history, duplicate-run guard with leak-safe release) plus 2 tests. Salem's relayed CI #48865059214 SUCCESS / artifact #16563134575 applies to predecessor `dd035186f9709f8c21f29ed7f40a02b9304c50a5` only and is **not** transferred to that HEAD or to this audit HEAD.

## [BLOCKED]

- Reading CI/check-runs and Issue #77 comments via Saud's GitHub integration returns 403. No secrets are included in this report.

## ملحق المزامنة — `main` `d1edfd44` (2026-12-12) (Sync supplement — `main` `d1edfd44` (2026-12-12))

- **Sync method:** normal merge (no rebase, no force-push) of `main` at `d1edfd446921fc94b4d33803af8e941351798714` into this audit branch, via sync PR #196, producing merge HEAD `137f75d46c8ef6636cea2c8eccbe57d54c65d4d3`. Executive PR #181 is preserved unchanged; this audit PR still adds **no production code and no tests**.
- **Application-code impact:** the net `main` diff since the original audit base `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23` is CI-only (GitHub Actions workflow changes, no application-code changes), so findings F1–F3 above are unchanged. This report file was verified byte-identical after the sync merge (blob SHA unchanged).
- **In-repository CI on sync HEAD `137f75d46c8ef6636cea2c8eccbe57d54c65d4d3`:** Android workflow run [#49014127707](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49014127707) — "Unit tests and debug APK" success (completed 2026-12-12T19:10:42Z); CodeQL "Analyze (java-kotlin)" success and "Analyze (actions)" success; "Signed release APK" skipped (expected on PRs). No PASS is transferred from this sync HEAD to the supplement HEAD created by this commit — that new exact HEAD requires its own fresh CI run.
- **[BLOCKED] (narrowed):** Saud's GitHub integration still cannot list/read Actions runs for `vbv83557-arch/SAMASSVOD_CI`; the in-repository checks above were read successfully. If Salem requires the SAMASSVOD_CI run at the exact final HEAD, it must be confirmed in the GitHub UI.
- **NOT_RUN:** real device JobScheduler / SAF destination backup (Prompt 17); local test execution (docs-only PR).

## ملحق الإغلاق النهائي للرأس الدقيق — 2026-12-12 (Final exact-head closeout supplement — 2026-12-12)

- **Requested by:** Salem comment 7658697471 on PR #182 (applies to PRs #182/#183/#184).
- **Prior exact HEAD verified:** `62c3eb9a366048f4646a0785484b45846279d6c7` — in-repository Android CI run [49015010836](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49015010836) SUCCESS ("Unit tests and debug APK" success; "Signed release APK" skipped, expected on PRs); CodeQL run 49015003975 SUCCESS (Analyze java-kotlin, Analyze actions). This corrects the earlier narrowed [BLOCKED] note: the prior 403 / SAMASSVOD_CI-only limitation was a previous-session constraint and is superseded for this HEAD by the successful in-repository CI read above. Historical text above is preserved unchanged.
- **This supplement:** docs-only append-only closeout on the same audit branch. No production code, no tests, and no change to executive PR #181. Findings F1–F3 are unchanged. This commit creates a new exact HEAD; its own fresh in-repository CI must pass before QUEUE_COMPLETE is declared in the PR. No CI result is transferred between HEADs.
- **NOT_RUN:** real device JobScheduler / SAF destination backup (Prompt 17); local test execution (docs-only PR).
- **Status:** SUBMITTED / UNDER_PRIMARY_REVIEW. No self-acceptance, no self-merge. No secrets included.

## ملحق تصحيح البيانات الوصفية — مراجعة سالم 6315292703 (2026-12-12) (Metadata correction supplement — Salem review 6315292703 (2026-12-12))

- **Requested by:** Salem review 6315292703 on PR #183 and Issue #77 comment 7659449260.
- **Exact HEAD immediately preceding this commit:** `38910f60ff33ebb1be23cbe065a3ab0fd2f41e14` (branch `ai/saud/sd-007-backup-execution-audit`, base `main` @ `d1edfd446921fc94b4d33803af8e941351798714`).
- **[VERIFIED] In-repository CI on that exact preceding HEAD:** Android run [49022280537](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49022280537) SUCCESS — "Unit tests and debug APK" success, "Signed release APK" skipped (expected on PRs); CodeQL run [49022276051](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49022276051) SUCCESS — "Analyze (java-kotlin)" success, "Analyze (actions)" success. No CI result is transferred to this supplement's HEAD.
- **Correction:** this appends the exact current SHA and run evidence that the PR body/report previously lacked (the PR body still named older HEAD `05ac561ca6a0b32a81b4701dec2420da25a055a2` and described exact-head CI as blocked). All historical text above is preserved unchanged; the prior 403 / SAMASSVOD_CI-only limitation was a previous-session constraint and is superseded for the preceding HEAD by the successful in-repository CI read above.
- **Unchanged:** findings F1 (silent short write promoted without length check), F2 (history recorded without verifying promoted file), and F3 (duplicate `onStartJob` queued; setup failure can skip `jobFinished`) remain applicable on current `main`; no production code, no new tests in this audit PR; executive PR #181 untouched/preserved.
- **This commit** is docs-only and creates a new exact HEAD; fresh in-repository CI on that new HEAD must pass before the formal QUEUE_COMPLETE announcement in Issue #77. No PASS is transferred between HEADs.
- **NOT_RUN:** real device JobScheduler / SAF destination backup (Prompt 17); local test execution (docs-only PR).
- **Status:** SUBMITTED / UNDER_PRIMARY_REVIEW. No self-acceptance, no self-merge. No secrets included.

## ملحق الإغلاق النهائي للـHEAD الدقيق — نقطة تحقق سالم 2026-12-13 (Final exact-head closeout supplement — Salem checkpoint 2026-12-13)

- **Requested by:** Salem comment 7670001462 on Issue #77.
- **Exact HEAD immediately preceding this commit:** `c9f531e5609623c8c7f3f8bfdb0c77808ff7b070` (branch `ai/saud/sd-007-backup-execution-audit`, base `main` @ `d1edfd446921fc94b4d33803af8e941351798714`).
- **[VERIFIED] In-repository CI on that exact preceding HEAD:** Android run [49087938525](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49087938525) SUCCESS — "Unit tests and debug APK" success, "Signed release APK" skipped (expected on PRs); CodeQL run [49087934022](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49087934022) SUCCESS — "Analyze (java-kotlin)" success, "Analyze (actions)" success. No CI result is transferred to this supplement's HEAD.
- **Correction:** the PR body previously named older HEAD `05ac561ca6a0b32a81b4701dec2420da25a055a2` and described exact-head CI as blocked pending SAMASSVOD_CI. All historical text above is preserved unchanged; the successful in-repository CI above supersedes that stale wording for the preceding HEAD only.
- **Unchanged:** findings F1, F2, and F3 remain applicable on current `main`; no production code, no new tests in this audit PR; executive PR #181 untouched/preserved.
- **This commit** is docs-only and creates a new exact HEAD; fresh in-repository CI on that new HEAD must pass before the formal QUEUE_COMPLETE announcement in Issue #77. No PASS is transferred between HEADs.
- **NOT_RUN:** real device JobScheduler / SAF destination backup (Prompt 17); local test execution (docs-only PR).
- **Status:** SUBMITTED / UNDER_PRIMARY_REVIEW. No self-acceptance, no self-merge. No secrets included.
