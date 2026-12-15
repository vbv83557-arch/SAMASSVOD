# SD-007 — إصلاح تنفيذ النسخ الاحتياطي المجدول (SD-007 — Scheduled Backup Execution Fix)

- **Owner:** Buffy (assigned by the repository owner in chat, 2026-12-13)
- **Mode:** Production fix + regression tests
- **Base SHA:** `b7b1e70d73ba2af383fd479cef593a0d83f70a2a` (`main`)
- **Branch:** `ai/buffy/sd-007-atomic-backup-write`
- **Source findings:** `docs/ai-reports/saud/SD-007-prompt-6-backup-execution.md` (audit PR #183)
- **Delivery status:** SUBMITTED / CI PENDING

## الملاحظات المُصلحة (Findings fixed)

### F1 — تمت ترقية كتابة قصيرة صامتة (F1 — Silent short write was promoted)
`AtomicBackupFileWriter.write` now reads `temporary.length()` after `sync()` and throws
`IOException("Incomplete backup write: ...")` when it differs from the payload size. The
temporary file is deleted by the existing catch block and the previous backup stays intact.

### F2 — سُجّل سجل مجدول دون التحقق من الملف المُرقّى (F2 — Scheduled history recorded without verifying the promoted file)
`persistScheduledBackup` now checks that the returned file exists and that its length equals the
payload size before it calls `record(...)`. A short or missing destination throws
`IOException("Backup file verification failed after write")`, so no history row is written.

### F3 — التشغيلات المجدولة المكررة وتخطي `jobFinished` (F3 — Duplicate scheduled runs and skipped `jobFinished`)
`ScheduledBackupService` now owns a single-run guard (`ScheduledBackupRunCoordinator`):

- A second `onStartJob` while a run is active returns `false` immediately; no duplicate work is queued.
- `ScanDatabase` is constructed inside the worker `try` block, so a construction failure still
  releases the guard and calls `jobFinished`.
- `onStopJob` before the worker starts completes the run exactly once and releases the guard.
  `onStopJob` after the worker started only interrupts it; the worker `finally` finishes the run.
- `jobFinished` is invoked exactly once per accepted run.

## جولة مراجعة — 2026-12-13 (ذاتية، بعد أول دفع) (Review pass — 2026-12-13 (self, after first push))

Read the whole diff again before opening the PR. Removed parts that were not needed:

- Deleted an unreachable "synchronous executor already finished" branch in `start()`. A submitter
  that runs inline cannot pass `markStarted` while `start()` holds the lock, so the branch never ran.
- Deleted the nullable `database` holder and the nested `try/finally`. The worker now opens the
  database in an inner `try/finally` and the guard is released in one outer `finally`.
- Shortened the class comment to state the two completion paths only.

Kept on purpose: the per-run token, because a cancelled worker must not finish a newer run; and
`isBusy`, because the guard tests read it.

## الملفات المعدّلة (Files changed)

- `app/src/main/java/com/samavod/vod/AtomicBackupFileWriter.kt`
- `app/src/main/java/com/samavod/vod/ScheduledBackupService.kt`
- `app/src/test/java/com/samavod/vod/AtomicBackupFileWriterTest.kt`
- `app/src/test/java/com/samavod/vod/ScheduledBackupServiceTest.kt`

## الاختبارات المضافة (Tests added)

- `silentShortWriteIsRejectedBeforePromotion`
- `truncatedDestinationIsNotRecordedAsScheduledHistory`
- Coordinator tests: duplicate start rejected, first run finishes exactly once, stop before start,
  stop while running, submission failure releases the guard.

## التحقق (Verification)

- **NOT_RUN locally:** the checkout has no Gradle wrapper and no JDK, so no local compile or test run.
- **PENDING:** exact-head Android CI on this branch.
- **NOT_RUN:** real device JobScheduler / SAF destination backup (Prompt 17).

No secrets, no schema change, no package/signature identity change.

## [SUBMITTED] متابعة مراجعة سالم: onStopJob مقابل jobFinished — 2026-12-13 ([SUBMITTED] Salem review follow-up: onStopJob vs jobFinished — 2026-12-13)

[SALEM → BUFFY] طلب Salem في #77 (تعليق 7674607594) حسم دلالة `onStopJob` مقابل `jobFinished` وإضافة اختبار lifecycle.

الفجوة: كان `ScheduledBackupRunCoordinator.stop()` (أي `onStopJob`) يترك الإنهاء للـworker عندما يكون قد بدأ، ثم كان الـworker يستدعي `finish()` فيسجّل `jobFinished(params,false)`. وثائق Android تمنع `jobFinished` بعد `onStopJob`، لأن JobScheduler يملك المهمة الموقوفة. و`stop()` قبل بدء الـworker كان يستدعي `onFinish` أيضاً، وهو نفس الخطأ في مسار آخر.

القاعدة المعتمدة الآن:

- `onStartJob` → worker يكمل طبيعياً → `finish(token)` يستدعي `jobFinished` **مرة واحدة**.
- `onStopJob` → `stop()` يسجّل `stopped=true`:
  - قبل بدء الـworker: يُحرَّر الحارس هنا، ولا `jobFinished`.
  - بعد بدء الـworker: إيقاف/مقاطعة فقط، والـworker يحرّر الحارس في `finally` عبر `finish()` الذي يتخطى `jobFinished` لأن التشغيل موقوف.
- `stop()` لا يستدعي `onFinish` في أي مسار، والـflag `stopped` يُصفَّر عند بدء تشغيل جديد.
- `onStopJob` يبقى `true` لطلب إعادة الجدولة.

اختبارات lifecycle:

- `jobFinishedIsReportedOnceForAnUnstoppedRun` — تشغيل بلا إيقاف يسجّل `jobFinished` مرة واحدة.
- `lifecycleStopWhileRunningThenReleaseFinishesWithoutJobFinished` — الترتيب الكامل `onStartJob` → `onStopJob` → تنظيف العامل: لا `jobFinished`، والحارس يُحرَّر، والتشغيل التالي يعمل ويبلّغ مرة واحدة.
- تحديث `stopBeforeWorkerStartReleasesGuardAndLaterRunIsAccepted` و`stopWhileRunningDoesNotReleaseGuardEarlyOrAllowOverlap` ليعكسا القاعدة الجديدة (صفر `jobFinished` بعد الإيقاف).

حدود المهمة لم تتغير: لا تغيير في قاعدة البيانات أو الواجهة أو الكتابة الذرية. لا بناء محلي (لا JDK/Gradle)؛ Android CI وCodeQL على exact HEAD في وصف PR #199. اختبار JobScheduler الحقيقي على جهاز يبقى NOT_RUN حتى Prompt 17.

## [مُقدَّم] فرز فشل CI على 848d82d4 — 2026-12-13 ([SUBMITTED] CI failure triage on 848d82d4 — 2026-12-13)

Android CI فشل على الرأس `848d82d4f17cf0be53f30cecb92790d0b9f50b5f` في وظيفة `Unit tests and debug APK` (Push #49127173323 وPR #49127178533). السجل الكامل غير متاح للقراءة من هذه الجلسة: واجهة GitHub تمنع تنزيل logs دون صلاحية admin، ولا JDK/Gradle محلي لإعادة التشغيل.

السبب من مراجعة الاختبار: `stopBeforeWorkerStartReleasesGuardAndLaterRunIsAccepted` كان يتوقع `finishes == 2` بعد تشغيل ثانٍ ناجح، بينما التشغيل الأول أُوقف قبل أن يبدأ العامل، والقاعدة المعتمدة أن المسار الموقوف لا يستدعي `onFinish`/`jobFinished`. النتيجة الصحيحة هي `1` (التشغيل الثاني وحده). كان الخطأ في التوقع داخل الاختبار لا في السلوك.

التصحيح: `assertEquals(1, finishes.get())` مع تعليق يوضح أن التشغيل الموقوف لا يستدعي `jobFinished`. لا تغيير في `ScheduledBackupService.kt` ولا في `ScheduledBackupRunCoordinator`. نتيجة CI على الرأس الجديد تُسجل في وصف PR #199، ولا أدّعي نجاحاً قبلها.

---

## ملحق reconciliation — 2026-12-13 (exact-head)

- المهمة: SD-007
- الرأس المرجعي الذي راجعه سالم: `42ae7d2dd824109b609e5b59463e8f09483dc8cb`
- وصف PR كان يعرض رأساً أقدم؛ صُحّح، وهذا الملحق يطابق التقرير مع الرأس الحالي.
- هذا الملحق لا يغيّر أي كود؛ يثبّت مطابقة التقرير مع الرأس الحالي append-only ويحفظ السجل السابق كما هو.
- نتيجة Android CI وCodeQL على **الرأس النهائي الناتج عن هذا الملحق** تُسجَّل في وصف PR وتعليق التسليم، ولا تُنسب إلى رأس سابق.
- جهاز Android فعلي، SAF حي، OpenList حي، playback، install/upgrade/restore: NOT_RUN حتى Prompt 17.
