# AI-018 — تقرير Prompt 6: موثوقية Scan & Backup

**المنفذ:** علي  
**الحالة:** SUBMITTED — بانتظار مراجعة سالم  
**الفرع:** `ai/ali/prompt-6-scan-backup-reliability`  
**Base الحالي للـ PR:** `6860614ff9e7e2fda201aa5d4310609c935e4375`  
**PR:** [#124](https://github.com/vbv83557-arch/SAMASSVOD/pull/124)  
**Implementation HEAD:** `5a3176f891d877d41b329ded2714f867024cbff9`  
**Current report commit:** `4a5f20abcb7112b2d819e2b2d1b11e21f07eecd9` (CI trigger not observed yet)

## ما فُحص قبل التنفيذ

- آخر `main` المسجل كأساس لهذه المهمة بعد دمج AI-017: `6860614ff9e7e2fda201aa5d4310609c935e4375`.
- `AGENTS.md` و`docs/AI_AGENT_START_HERE_AR.md` و`docs/AI_WORK_ASSIGNMENTS.md` وطابور `docs/ALI_AUTONOMOUS_TASK_QUEUE_AR.md` من main.
- PR #124 وملاحظات سالم في Issue #77، ونتائج CI السابقة، بما فيها إخفاق اختبارات الكتابة الذرية وملاحظات traversal.
- PR #126 التابع لسالم وملفاته؛ لم أعدّل فرعه أو وثائقه.
- ملفات `ScanEngine` و`ScanDatabase` و`MainActivity` و`AtomicBackupFileWriter` و`BackupManager` و`ScheduledBackupService` والاختبارات المرتبطة.

## ما أُنجز

1. **حقن فشل الكتابة الذرية:** استبدلت seam الاختبار المعتمد على subclass من `FileOutputStream` بواجهة `BackupOutput` قابلة للحقن. الاختبار يكتب bytes جزئية فعلياً ثم يرمي `IOException`؛ ويتحقق من بقاء النسخة السابقة ومن حذف temp.
2. **فشل promotion:** أضفت seam مستقلاً لعملية promotion واختباراً يعيد فشل rename، ويتحقق من بقاء النسخة السابقة وحذف الملف المؤقت المكتمل.
3. **Scheduled Backup ordering:** أضفت `persistScheduledBackup`؛ ينفذ التحقق أولاً، ثم الكتابة/الترقية الذرية، وبعد نجاحهما فقط يسجل history في قاعدة البيانات. الاختبارات تغطي عدم إنشاء history row عند فشل الكتابة وترتيب validate → promote → record عند النجاح.
4. **نتيجة المسح الجزئية:** أضفت `LocalScanResultPresenter` بحالات SUCCESS/PARTIAL/ERROR/CANCELLED ورسائل عربية وإنجليزية، وربطته بـ `MainActivity.startScan()`. traversal error يبقى ERROR ويعرض عدد المحتويات التي تعذرت قراءتها.
5. **Streaming SAF:** استبدلت materialization لقائمة الأبناء بعقد `forEachChild` الذي يقرأ Cursor صفاً بصف ويغلقه عبر `use`.
6. **دقة checkpoint:** اختبارات `RemoteScanCheckpointRecoveryTest` تثبت DB/checkpoint persistence/recovery فقط؛ لا أدعي أنها تثبت استئناف `RemoteLibraryScanner` end-to-end.
7. **مراجعة lifecycle لـ SAF cursor — إصلاح إضافي:** أزلت traversal المتداخل الذي كان يفتح Cursor الابن قبل إغلاق Cursor الأب. أصبح اجتياز المجلدات iterative باستخدام طابور/مكدس لمعرفات المجلدات؛ تتم معالجة بيانات الملفات فوراً أثناء streaming، ولا يبدأ استعلام مجلد تالٍ إلا بعد رجوع `forEachChild` وإغلاق Cursor الحالي. هذا يزيل تراكم Cursors مع عمق الشجرة ويجنب recursion stack growth.
8. **الحالة المركبة لنتيجة المسح:** أضفت اختباراً صريحاً يجمع `cancelled=true` و`error="Provider failed"` و`unreadableCount=2` في النتيجة نفسها باللغتين. يثبت أن ERROR يظل الأولوية، وأن رسالة traversal error وعدد الملفات غير المقروءة لا يختفيان.

## الملفات المتغيرة في PR #124

- `app/src/main/java/com/samavod/vod/AtomicBackupFileWriter.kt`
- `app/src/main/java/com/samavod/vod/BackupManager.kt`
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

- `AtomicBackupFileWriterTest`: حالات فشل الكتابة الجزئية وفشل promotion والحفاظ على النسخة السابقة وحذف temp.
- `ScanEngineReliabilityTest`: حالات permission denial، unreadable content، cancellation وعدم prune، hashing، اجتياز 1,200 مستوى مجلد دون تداخل Cursors، وإيقاف اجتياز المجلدات المعلقة بعد cancellation.
- `LocalScanResultPresenterTest`: success وpartial وerror وcancelled، إضافة إلى الحالة المركبة error + cancelled + unreadableCount باللغتين.
- `ScheduledBackupServiceTest`: عدم تسجيل history عند فشل الكتابة وترتيب التسجيل بعد نجاح الترقية.
- `RemoteScanCheckpointRecoveryTest`: اختبارات DB-level فقط.

### نتائج CI

- CI run [48257988072](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48257988072) على HEAD سابق: Lint نجح، لكن فشل اختباران من 309 بسبب seam الحقن غير الفعال؛ عولج ذلك.
- CI run [48267986970](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48267986970), attempt 2، نجح على implementation HEAD `281131f3edb1b0250947a5969c201552326ec1b5`: Android Lint وUnit/Robolectric وDebug APK وartifact upload.
- CI run [48269240991](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48269240991) نجح على HEAD `4a5c71b6fdf2d14dbe1f2b8ae33e2b93d63b74c3` قبل ملاحظات المراجعة الجديدة؛ لا يغطي اختبارات الحالة المركبة أو cursor lifecycle المضافة في الجولة التالية.
- **CI على exact implementation HEAD `5a3176f891d877d41b329ded2714f867024cbff9`:** run [48278297997](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48278297997) — **SUCCESS**. Android Lint وUnit/Robolectric وDebug APK وartifact upload: SUCCESS. Artifact ID `16269384443`، الحجم 3,838,023 bytes، SHA-256 `8f7efff35d518b2de964c190e3f62b47c4c15443a68497ca83935a947b890772`. Signed Release APK: SKIPPED في pull_request.
- **CI على exact report-bearing HEAD `3cc32ff8957092421c6804dfeb96c1fda84178e4`:** run [48295002370](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48295002370) — **SUCCESS**. GitHub Actions أكد `head_sha` مطابقاً لهذا الـ commit، والحدث `pull_request`، والفرع `ai/ali/prompt-6-scan-backup-reliability`. Android Lint: SUCCESS؛ Unit tests + Debug APK (Robolectric mirror): SUCCESS؛ artifact upload: SUCCESS. Artifact ID `16278924185`، الحجم 3,843,114 bytes، SHA-256 `c4c347cdfebf3f1ccc20333b17b75e64200ab18fb4218e39476721208fedd27e`. Signed Release APK: SKIPPED في pull_request.

- **CI على exact report-bearing HEAD `37c3e8badbd76d91b02dcd9304cdf22746bab4da`:** run [48296502081](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48296502081) — **SUCCESS** (run #733، event `pull_request`). GitHub Actions أكد تطابق `head_sha` مع هذا الـ HEAD. Android Lint: SUCCESS؛ Unit tests + Debug APK (Robolectric mirror): SUCCESS؛ artifact upload: SUCCESS. Artifact ID `16280431614`، الحجم 3,848,236 bytes، SHA-256 `96dc0b5730bcc91005381a69e027e26cc7603c04305c47f472b6edf2eee1fdae`. Signed Release APK: SKIPPED في pull_request.

- لم أشغّل Gradle محلياً؛ لا أدعي ذلك.

## مراجعة ذاتية وحدود التحقق

- لم أعدّل `main` أو فروع سالم، ولم أدمج PR أو أعتمده.
- لم أغير schema أو OpenList auth/session أو signing أو بيانات المستخدم.
- فشل التحقق أو الكتابة أو promotion يمنع تسجيل backup history.
- اجتياز SAF أصبح iterative، ولا يفتح Cursor ابن قبل إغلاق Cursor الأب. اختبارات lifecycle تستخدم fake deterministic؛ لا تثبت توافق كل مزودي SAF الفعليين.
- لا يزال remote scan resume عبر `RemoteLibraryScanner`/الخدمة end-to-end غير مثبت في هذه المهمة.
- لا اختبار هاتف حقيقي أو SAF حي أو OpenList حي؛ جميعها مؤجلة إلى Prompt 17.
- AI-019 يبقى PAUSED وفق استثناء الطابور حتى إعادة تفعيل صريحة من سالم.

## التسليم

- **Branch:** `ai/ali/prompt-6-scan-backup-reliability`
- **PR:** [#124](https://github.com/vbv83557-arch/SAMASSVOD/pull/124)
- **آخر report-bearing HEAD الذي تحقق عليه CI:** `37c3e8badbd76d91b02dcd9304cdf22746bab4da`  
**Current report commit:** `4a5f20abcb7112b2d819e2b2d1b11e21f07eecd9` — لم يظهر له workflow run بعد؛ لا أعتبر CI ناجحاً على هذا الـ commit.
- **Status:** SUBMITTED / Draft / Open؛ لا اعتماد أو دمج.
- **الخطوة التالية:** سالم يراجع آخر HEAD ونتيجة CI/artifact أعلاه، ثم يقرر ACCEPTED أو يحدد ملاحظات جديدة. لا يبدأ AI-019 قبل إعادة تفعيل صريحة من سالم.
