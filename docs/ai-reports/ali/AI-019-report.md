# AI-019 — تقرير Prompt 8: سلامة النسخ والاستعادة والتوافق

**المنفذ:** علي  
**الحالة:** قيد التحقق الآلي — Draft PR بانتظار CI ومراجعة سالم  
**الفرع:** `ai/ali/prompt-8-backup-restore-integrity`  
**Base:** `main` عند `6860614ff9e7e2fda201aa5d4310609c935e4375`  
**PR:** [#127](https://github.com/vbv83557-arch/SAMASSVOD/pull/127)  
**آخر implementation commit قبل التقرير:** `4b231805ce3190ed76e888404a8995ec7b79e7b5`

## 1. ما فُحص قبل التنفيذ

- آخر `main` الموثق: `6860614ff9e7e2fda201aa5d4310609c935e4375`.
- `docs/ALI_AUTONOMOUS_TASK_QUEUE_AR.md` و`docs/AI_WORK_ASSIGNMENTS.md`، بما فيها حدود AI-019 وقواعد عدم تغيير schema دون migration واختبار.
- Prompt 8 في `docs/SAMAVOD_NATIVE_ANDROID_PROMPTS_AR.md` وسجل Prompts 0–17.
- `BackupManager.kt`, `ScanDatabase.kt`, واختبارات `BackupManagerRegressionTest` و`BackupManagerIncrementalTest`.
- الفروع وPRs المفتوحة. PR #124 (AI-018) ما زال مفتوحاً، ويحتوي تغييرات على `BackupManager.kt`؛ PR #126 وثائقي تابع لسالم. لم أعدل أي ملف من نطاق PR #124 أو PR #126.
- أكدت أن مسار الاستعادة الحالي يتحقق من format/schemaVersion/checksum/recordCounts قبل استبدال البيانات، ويستخدم `restoreSnapshotReplacing` ومعالجة rollback. التصدير يستبعد access tokens، ويعيد الحسابات المستوردة دون token.

## 2. ما أُنجز

أضفت مجموعة Robolectric جديدة مستقلة لاختبار سلامة النسخ والاستعادة، دون تعديل production code أو database schema:

1. `futureFormatVersionIsRejectedBeforeExistingLibraryChanges`: ملف يحمل schemaVersion مستقبلياً مع checksum صحيح يُرفض، وتبقى بيانات المكتبة الحالية كما هي.
2. `truncatedBackupIsRejectedWithoutMutatingExistingLibrary`: JSON مبتور يُرفض قبل المساس بالفهرس المحلي.
3. `checksumMismatchIsRejectedBeforeExistingLibraryChanges`: تغيير محتوى الملف دون إعادة حساب SHA-256 يؤدي إلى رفض الاستعادة مع الحفاظ على البيانات السابقة.
4. `legacyVersionOneBackupWithoutNewerManifestFieldsRemainsReadable`: اختبار payload قديم متوافق مع version 1 دون manifest/حقول الإصدارات الأحدث أو checksum، والتحقق من استعادة الملف والمفضلة.
5. `fullRestoreRoundTripPreservesFavoritesRulesIndexAndMetadata`: round-trip للفهرس المحلي وhash، الحسابات دون أسرار، remote inventory، المفضلة، Recent paths/files، قواعد التنظيم ونتائج عناصرها، fingerprints، scan runs، whitelisted display settings.
6. `failedFullRestoreRollsBackLocalFavoritesAndRulesTogether`: trigger اختباري يحقن فشلاً أثناء إدخال إحدى قواعد التنظيم بعد معالجة مجموعات سابقة؛ يتحقق من رجوع الملفات والمفضلة والقواعد إلى حالتها السابقة.

لم أضف تشفيراً جديداً أو تغييراً في صيغة الإنتاج؛ لم يثبت الفحص وجود آلية تشفير/كلمة مرور ضمن المسار الحالي، ولذلك لا أدعي اختبار دعم ملف مشفر أو كلمة مرور. كذلك لم أغيّر schema أو migrations.

## 3. الملفات المتغيرة

- `app/src/test/java/com/samavod/vod/BackupRestoreIntegrityTest.kt` — ملف جديد، 6 اختبارات.
- `docs/ai-reports/ali/AI-019-report.md` — هذا التقرير.

لا توجد تغييرات على ملفات الإنتاج، `BackupManager.kt`، schema، migrations، أو ملفات سالم.

## 4. الاختبارات ونتائجها

- أُنشئت اختبارات deterministic باستخدام Robolectric وSQLite trigger لفشل الاستعادة.
- لم أشغّل Gradle محلياً؛ لا أدعي نتيجة اختبار محلي.
- CI الأول على implementation commit `f6cb375c8e812892b8412abd518cd77ba3596815` بدأ في run [48271413620](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48271413620): Android Lint نجح، ووصل job إلى Unit tests/Debug APK، لكن run ظل قيد التنفيذ ولم يُستخدم كدليل نجاح نهائي.
- بعد إضافة checksum-tampering وlegacy compatibility، بدأ CI run [48272315874](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48272315874) على commit `4b231805ce3190ed76e888404a8995ec7b79e7b5`; كانت حالته PENDING عند إعداد هذا التقرير. يجب اعتماد نتيجة CI على آخر HEAD فقط.
- Signed Release job متوقع أن يكون skipped في حدث pull_request؛ هذا لا يمثل نجاح توقيع Release.

## 5. المراجعة الذاتية والمخاطر

- اختبارات rollback الحالية تثبت استعادة المجموعات المحلية التي يغطيها الاختبار؛ لا تدعي تغطية كل fault point أو تلف نظام الملفات.
- التوافق القديم اختُبر على payload version 1 مبسط مولّد من export الحالي بعد إزالة حقول الإصدارات الحديثة؛ ليس بديلاً عن ملف تاريخي أصلي من إصدار منشور.
- لم أختبر ملفات مشفرة أو كلمات مرور خاطئة؛ دعمها غير مثبت في التنفيذ الذي راجعته.
- لم أنفذ ترقية على تثبيت Android حقيقي أو SAF أو OpenList حي؛ مؤجل إلى Prompt 17.
- لا تغيير في secrets أو signing أو OpenList auth/session أو بيانات المستخدم.
- لم أعدل `main`، ولم أدمج أو أعتمد PR، ولم ألمس فرع سالم.

## 6. روابط التسليم

- الفرع: [ai/ali/prompt-8-backup-restore-integrity](https://github.com/vbv83557-arch/SAMASSVOD/tree/ai/ali/prompt-8-backup-restore-integrity)
- PR: [#127](https://github.com/vbv83557-arch/SAMASSVOD/pull/127) — Draft / Open
- Commit التقرير: سيُسجل في GitHub بعد إنشائه؛ يجب تحديث هذا السطر/الـ PR عند تثبيت HEAD النهائي.
- CI النهائي ونتيجة آخر commit: قيد الانتظار عند إنشاء هذا التقرير.

## 7. الخطوة التالية

انتظار CI على آخر HEAD. إذا فشل أي اختبار، أصلح السبب على الفرع نفسه وأعيد تشغيل CI. بعد نجاح lint وunit/Robolectric وassembleDebug، أرسل تحديثاً نهائياً إلى Issue #77 وأسلّم المهمة إلى سالم للمراجعة المستقلة. لا أبدأ AI-020 قبل استيفاء شروط إغلاق AI-019 في الطابور.
