# AI-018 — تقرير Prompt 6: موثوقية Scan & Backup

**المنفذ:** علي  
**الحالة:** SUBMITTED — بانتظار مراجعة سالم  
**الفرع:** `ai/ali/prompt-6-scan-backup-reliability`  
**Base الحالي:** `6860614ff9e7e2fda201aa5d4310609c935e4375`  
**PR:** [#124](https://github.com/vbv83557-arch/SAMASSVOD/pull/124)  
**Implementation HEAD الذي اجتاز CI:** `281131f3edb1b0250947a5969c201552326ec1b5`  
**CI:** run [48267986970](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48267986970), attempt 2 — SUCCESS على exact implementation HEAD أعلاه. Android Lint وUnit/Robolectric وDebug APK ورفع artifact نجحت.

## ما فُحص قبل التنفيذ

- آخر `main` بعد دمج AI-017: `6860614ff9e7e2fda201aa5d4310609c935e4375`.
- `docs/AI_WORK_ASSIGNMENTS.md` و`docs/ALI_AUTONOMOUS_TASK_QUEUE_AR.md` من main.
- PR #124 ومراجعتي سالم عليه، بما فيها نتيجة CI run `48257988072` التي نفذت 309 اختبارات وفشلت حالتين في AtomicBackupFileWriterTest.
- PR #119: مغلق وغير مدمج؛ لا يوجد تعارض ملكية نشط يمنع تعديل MainActivity.
- PR #126: مفتوح كتحديث وثائقي من سالم؛ لم أعدل فرعه أو ملفاته.
- ملفات `ScanEngine`, `ScanDatabase`, `MainActivity`, `AtomicBackupFileWriter`, `BackupManager`, `ScheduledBackupService` والاختبارات المرتبطة.

## ما أُنجز لمعالجة ملاحظات المراجعة

1. **حقن فشل الكتابة الذرية:** استبدلت seam الاختبار المعتمد على subclass من `FileOutputStream` بواجهة `BackupOutput` قابلة للحقن. الاختبار يكتب bytes جزئية فعلياً ثم يرمي `IOException`؛ يتحقق من بقاء النسخة السابقة ومن حذف temp.
2. **فشل promotion:** أضفت seam مستقلاً لعملية promotion واختباراً يعيد فشل rename، ويتحقق من بقاء النسخة السابقة وحذف الملف المؤقت المكتمل.
3. **Scheduled Backup ordering:** أضفت `persistScheduledBackup`؛ ينفذ التحقق أولاً، ثم الكتابة/الترقية الذرية، وبعد نجاحهما فقط يسجل history في قاعدة البيانات. أضفت اختبار فشل كتابة يتحقق من عدم إنشاء history row، واختبار نجاح يتحقق من وجود الملف قبل التسجيل.
4. **نتيجة المسح الجزئية:** أضفت `LocalScanResultPresenter` بحالات صريحة SUCCESS/PARTIAL/ERROR/CANCELLED ورسائل عربية وإنجليزية. حالة traversal error تحتفظ بأولوية ERROR وتعرض أيضاً عدد المحتويات التي تعذرت قراءتها. ربطت `MainActivity.startScan()` بالمحول بدلاً من عرض النجاح الكامل لكل نتيجة غير ملغاة/غير فاشلة.
5. **Streaming SAF:** استبدلت `children(): List<LocalScanDocument>` بعقد `forEachChild`. التطبيق Android يقرأ Cursor صفاً بصف ويبقيه داخل `use` حتى انتهاء callback، ويفحص cancellation قبل قراءة الصف التالي؛ لا يجمع جميع أبناء المجلد في قائمة بالذاكرة.
6. **دقة checkpoint:** اختبارات `RemoteScanCheckpointRecoveryTest` هي اختبارات DB/checkpoint persistence/recovery فقط. لا أدعي أنها تثبت استئناف `RemoteLibraryScanner` end-to-end عبر الخدمة أو الشبكة.

## الملفات المتغيرة في PR #124

- `app/src/main/java/com/samavod/vod/AtomicBackupFileWriter.kt`
- `app/src/main/java/com/samavod/vod/BackupManager.kt` (تغيير سابق ضمن نفس المهمة)
- `app/src/main/java/com/samavod/vod/LocalScanResultPresenter.kt`
- `app/src/main/java/com/samavod/vod/MainActivity.kt`
- `app/src/main/java/com/samavod/vod/ScanEngine.kt`
- `app/src/main/java/com/samavod/vod/ScheduledBackupService.kt`
- `app/src/test/java/com/samavod/vod/AtomicBackupFileWriterTest.kt`
- `app/src/test/java/com/samavod/vod/LocalScanResultPresenterTest.kt`
- `app/src/test/java/com/samavod/vod/RemoteScanCheckpointRecoveryTest.kt`
- `app/src/test/java/com/samavod/vod/ScanEngineReliabilityTest.kt`
- `app/src/test/java/com/samavod/vod/ScheduledBackupServiceTest.kt`
- `docs/ai-reports/ali/AI-018-report.md`

## الاختبارات ونتائجها

- `AtomicBackupFileWriterTest`: ثلاث حالات سابقة مع إصلاح seam الاختبار، وإضافة حالة رابعة لفشل promotion. لم أصفها PASS قبل نتيجة CI.
- `ScanEngineReliabilityTest`: أربع حالات deterministic؛ fake source يستخدم عقد streaming الجديد.
- `LocalScanResultPresenterTest`: أربع حالات تشمل success وpartial وerror مع unreadableCount وcancelled باللغتين.
- `ScheduledBackupServiceTest`: حالتان تتحققان من عدم التسجيل عند فشل الكتابة ومن ترتيب validate → promote → record عند النجاح.
- `RemoteScanCheckpointRecoveryTest`: ثلاث حالات DB-level؛ ليست end-to-end.
- CI run `48257988072` على HEAD السابق نفذ Android Lint بنجاح، لكن Unit Tests فشلت في اختبارين من 309 بسبب seam الحقن غير الفعال؛ تم تعديل seam والاختبارات استجابة لملاحظة سالم.
- CI run `48267324235` أُلغي أثناء Android Lint بعد تحديث التقرير، ولم يصل إلى Unit Tests. المحاولة الأولى من run `48267986970` أُلغيت أثناء Android Lint أيضاً؛ أعدت تشغيل job نفسه (attempt 2) دون تغيير الكود.
- CI attempt 2 على HEAD `281131f3edb1b0250947a5969c201552326ec1b5`: Android Lint SUCCESS؛ `gradle testDebugUnitTest assembleDebug --continue --stacktrace` SUCCESS؛ artifact upload SUCCESS (artifact ID `16265514414`). Signed Release skipped في PR workflow. لم أشغّل Gradle محلياً؛ الاعتماد على CI.
- لا اختبار هاتف حقيقي أو SAF حي أو OpenList حي؛ جميعها مؤجلة إلى Prompt 17.

## المراجعة الذاتية والمخاطر

- لم أعدّل `main` أو فروع سالم، ولم أدمج PR.
- لم أغير schema أو OpenList auth/session أو signing أو بيانات المستخدم.
- فشل التحقق أو الكتابة أو promotion يمنع تسجيل backup history. الاختبار يثبت هذا الترتيب عبر seam نفسه الذي تستخدمه الخدمة.
- streaming يبقي Cursor مفتوحاً أثناء معالجة كل عنصر ويغلقه عبر `use` حتى عند exception/cancellation؛ يجب مراقبة نتائج lint/unit لأي مشكلة provider-specific.
- لا يزال remote scan resume عبر `RemoteLibraryScanner`/الخدمة end-to-end غير مثبت آلياً ضمن هذه الشريحة.
- نتيجة CI النهائية ومراجعة سالم الجديدة هما شرطان مفتوحان؛ لا أعتبر المهمة مقبولة أو مكتملة.

## الخطوة التالية

انتظار CI الأخضر على exact HEAD، ثم طلب مراجعة سالم الجديدة. إذا ظهرت أي إخفاقات، أصلحها على الفرع نفسه وأعيد تشغيل CI. لا أبدأ AI-019 قبل إغلاق AI-018 وفق شروط الطابور.

**التسليم:** SUBMITTED — الاعتماد والدمج من صلاحية سالم فقط.
