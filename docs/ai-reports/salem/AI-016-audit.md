# AI-016 — تدقيق المطابقة التنفيذية لـ Prompts 6–11

**المالك:** سالم  
**النطاق:** Prompts 6–11 (Scan & Backup, Offline Index, Backup & Restore, Movies & Series, Analytics, Account Comparison)  
**الفرع:** `ai/salem/prompts-6-11-compliance-audit`  
**الأساس:** مواصفات المالك الأصلية في `برومبتات SAMAVOD – بناء واختبار APK chatgpt.md`، وملفات التوثيق الحالية على `main`، ومراجعة مصدر Kotlin الفعلي.  
**الحالة:** AUDIT IN PROGRESS — لا توجد تغييرات تطبيقية في هذا التقرير، ولا يعني التدقيق قبول أي Prompt.

## 1. النتيجة التنفيذية

الميزات الأساسية موجودة بدرجات متفاوتة، لكن Prompts 6–11 ليست مغلقة من البداية إلى النهاية. يجب الفصل بين:
- منطق Kotlin واختبارات JVM/Robolectric التي يمكن إثباتها في CI.
- تحقق واجهة Android الفعلي.
- اختبار SAF/OpenList الحي وبيانات فعلية.
- اختبار الاستعادة والترقية على جهاز.

لم يتم تشغيل Emulator/Instrumentation أو OpenList/SAF live أو جهاز حقيقي في هذا التكليف؛ جميعها تظل مؤجلة إلى QA النهائي وفق توجيه المالك.

## 2. نتائج كل Prompt

### Prompt 6 — المسح والنسخ الاحتياطي (Prompt 6 — Scan & Backup)

**الموجود في المصدر**
- `ScanEngine` و`RemoteLibraryScanner` و`RemoteScanService` و`ScanDatabase` تنفذ مسارات فحص محلي/سحابي، حفظ metadata، checkpointing، وإيقاف/استئناف الفحص.
- `BackupManager` يدعم Full وIncremental snapshots وdelta records وbaseline وSHA-256، مع مسارات تحقق/استعادة.
- `ScanDatabase.exportSnapshot()` يصدر بيانات الحساب غير السرية (الاسم والرابط والمستوى) ولا يصدر token من جدول المصادر. النص في واجهة النسخ يوضح عدم تضمين كلمات المرور/رموز الحسابات.
- سجل المراجعة السابق يوثق اختبارات Fault Injection وrollback وInventory account scoping.

**المتبقي**
- SAF tree permission persistence وإعادة فتح URI بعد restart على جهاز فعلي.
- Full scan ثم تغيير فعلي ثم Incremental backup على بيانات اختبار حقيقية، مع مطابقة checkpoint والجرد.
- اختبار مساحة غير كافية/فشل الكتابة على جهاز، وفحص النسخة الناتجة عملياً.
- لا توجد دعوى بأن كل ملفات الخادم قابلة للوصول؛ الفحص مقيد بما تسمح به واجهة OpenList والصلاحيات.

**الحالة:** منطق واختبارات آلية موجودة؛ دورة SAF/OpenList الحية وQA جهاز مؤجلة.

### Prompt 7 — الفهرس دون اتصال (Prompt 7 — Offline Index)

**الموجود في المصدر**
- `remote_inventory` معزول بمفتاح `account_url + path`.
- `OfflineIndexSearch.filter` يبحث في الاسم والمسار واسم الحساب، ويطبق account scope وحد النتائج؛ توجد اختبارات للبحث العربي وعزل الحسابات وحد 500 نتيجة.
- الشاشة تقرأ metadata المحفوظة محلياً ولا تنزل محتوى الملفات.
- `lastIndexedScan(account)` موجود ويستبعد TEMP scans، كما أن مسار فهرسة Remote Scan لا يستبدل inventory إلا عند اكتمال المسح.

**فجوة مؤكدة**
- الشاشة الحالية تعرض إجمالي الفهرس وآخر حساب تمت مزامنته، لكنها لا تعرض حالة واضحة لكل حساب من حالات Prompt 7 (Empty / Indexing / Up To Date / Outdated / Sync Failed / Offline)، ولا تحذر بوضوح أن نتائج البحث قديمة وغير مضمونة التزامن مع الخادم.
- الملخص الحالي يعتمد `lastScan` في موضع عرض آخر مزامنة؛ هذا قد يلتقط TEMP أو آخر محاولة غير مكتملة، وليس بالضرورة آخر فهرس مكتمل.
- issue register الحالي يترك stale-index correctness مفتوحاً.

**المطلوب قبل القبول**
- سياسة حالة واضحة مبنية على scan history الفعلي، دون اختراع TTL أو ادعاء أن الفهرس حديث دون دليل.
- اختبارات Running / Completed / Completed With Errors / Failed / Cancelled / no scan، وحماية الحسابات.
- عرض تنبيه صريح بأن البيانات المحفوظة قد لا تعكس آخر حالة على الخادم، مع عرض آخر فحص مفهرس وليس آخر محاولة TEMP.
- اختبارات refresh/delete/reindex وعدم فقد inventory السابق عند فشل المسح.

### Prompt 8 — النسخ الاحتياطي والاستعادة (Prompt 8 — Backup & Restore)

**الموجود في المصدر**
- `BackupManager.export()` يكتب format/backupId/schemaVersion/createdAt/recordCounts وSHA-256.
- `exportIncremental()` يعتمد Full baseline ويتتبع local/remote upserts/deletes.
- `applyIncremental()` يتحقق من baseBackupId ومطابقة حالة baseline الحالية قبل التطبيق، ويحفظ safety snapshot لمعالجة الفشل.
- `ScanDatabase.restoreSnapshotReplacing()` ينفذ استبدال المجموعات داخل SQLite transaction.
- الحسابات المصدرة لا تتضمن token/كلمة المرور؛ الاستعادة لا تستبدل بيانات اعتماد الحسابات.
- توجد اختبارات checksum/rollback/migration حسب سجل المراجعة الحالي.

**المتبقي**
- لا يوجد دليل من CI وحده على دورة Full backup → حفظ ملف → تحقق → Restore كامل على جهاز فعلي ومقارنة كل الجداول والفهرس.
- اختبار upgrade على نسخة مثبتة سابقاً يحتاج توثيق رقم APK والجهاز وإصدار Android والتحقق من البيانات والتوقيع في QA النهائي.
- لا تُعلن نجاح الاستعادة قبل التحقق النهائي من سلامة البيانات.

**الحالة:** أساس النسخ والاستعادة مختبر آلياً؛ الاستعادة الكاملة والترقية على جهاز مؤجلة.

### Prompt 9 — الأفلام والمسلسلات (Prompt 9 — Movies & Series)

**الموجود في المصدر**
- `VodScanner` يصنف ملفات الفيديو المفهرسة إلى أفلام/مسلسلات/حلقات اعتماداً على أسماء ومسارات فعلية، دون قاعدة بيانات سينمائية خارجية.
- توجد أقسام `moviesScreen()` و`seriesScreen()` في MainActivity، والمراجعة السابقة تسجل اختبارات تصنيف الفيلم/المسلسل/الترجمات/الفجوات والتكرار.
- لم يُستبدل مسار تشغيل الوسائط الحالي في التغييرات السابقة.

**المتبقي**
- مراجعة تفصيلية لمطابقة واجهة المكتبة مع كل بنود Prompt 9: grid، الصور المصغرة أو fallback، سنة الإصدار فقط إذا كانت متاحة، المواسم والحلقات، الملفات غير المصنفة، البحث والفرز، وحالة الملف.
- اختبار فتح المسار الصحيح وتشغيل ملفات فعلية عبر المشغل الحالي على جهاز؛ لا يجوز ادعاء دعم صيغة دون إثبات من المشغل.
- issue register يترك اكتمال وظائف المكتبة مفتوحاً.

**الحالة:** التصنيف الآلي موجود؛ مطابقة الواجهة والتشغيل الفعلي غير مغلقين.

### Prompt 10 — التحليلات (Prompt 10 — Analytics)

**الموجود في المصدر**
- `AnalyticsSnapshotBuilder` و`AnalyticsDashboardBuilder` يبنيان الأرقام من بيانات inventory والعمليات المسجلة، مع filtering حسب الحساب والنوع والمسار والفترة.
- المجاميع تتضمن ملفات/مجلدات/أحجام/أنواع/أكبر الملفات/الحسابات، ومخطط النشاط لا يظهر عند غياب تاريخ عمليات حقيقي.
- يوجد اختبار يدوي سابق من المالك أكد إصلاح تكرار الشاشة عند Apply/Clear filters (موثق في issue register).

**فجوة أداء مؤكدة من MainActivity.kt**
- تحميل الحسابات والـ inventory يحدث داخل Thread في `analyticsScreen()`، لكن `renderAnalyticsContent(snapshot)` يستدعي `AnalyticsDashboardBuilder.filter()` و`summarize()` مباشرة بعد العودة إلى UI thread.
- عند تطبيق الفلاتر، يعاد استدعاء `renderAnalyticsContent(snapshot)` من مسار الواجهة؛ لذلك قد تتكرر عمليات filter/sort/aggregation على Main Thread مع نمو الفهرس.

**المتبقي**
- نقل filter/summarize إلى worker أو تصميم snapshot محسوب مسبقاً، مع إلغاء/تجاهل النتائج القديمة عند تغيير الفلاتر.
- مصالحة مستقلة للأرقام مع SQL inventory وسجلات العمليات لحالات empty/partial/stale/multi-account، بما فيها القيم الكبيرة والبيانات غير المعروفة.
- إثبات أن الفلاتر تغير جميع المؤشرات والرسوم معاً، وأن حسابات منفصلة لا تتداخل.
- فحص أداء وواجهة RTL/themes على جهاز.
- لا تُنشأ trends تاريخية من فحص واحد ولا تعرض أرقام غير متوفرة كأنها صفر.

**الحالة:** aggregation/filtering الأساسي موجود، لكن هناك حسابات فعلية داخل UI thread؛ التحقق الشامل من الدقة والأداء ما زال مفتوحاً.

### Prompt 11 — مقارنة الحسابات (Prompt 11 — Account Comparison)

**الموجود في المصدر**
- `AccountComparisonSnapshotBuilder` يستخدم rows immutable ويمثل البيانات غير المعروفة بـ null بدلاً من صفر.
- `AccountComparisonIndexPolicy` و`AccountComparisonSelection` و`AccountConnectionFailureClassifier` موجودة في المصدر.
- issue register يوثق روابط operation-to-account وaccount_scope_known، وحماية تحديث حساب واحد دون تغيير snapshots الحسابات الأخرى.
- المقارنة لا تحتاج إلى عرض token/كلمة المرور.

**المتبقي**
- اختبار واجهة حي للحساب الواحد/حسابين/عدة حسابات، offline/expired/permission-denied، مع التأكد أن تحديث حساب لا يغير الآخرين.
- التحقق على جهاز من استبعاد حساب من المقارنة دون حذفه، وفتح مدير الملفات للحساب الصحيح.
- ترقية قاعدة بيانات قائمة والتحقق من بقاء البيانات ضمن QA النهائي.

**الحالة:** النماذج والعزل والاختبارات الآلية موثقة؛ UI/خادم حي وترقية الجهاز مؤجلة.

## 3. ترتيب إغلاق مقترح — دون دمج أو تداخل

1. **P7 stale-index correctness:** سياسة freshness وحالاتها + اختبارات DB/policy + تحذير واضح في واجهة Offline Index. يتطلب تنسيقاً مع PR #86 لأن كليهما قد يلمس MainActivity؛ لا تعديلات متزامنة على الملف نفسه.
2. **P9 library acceptance:** تدقيق الواجهة الحالية وكتابة اختبارات تصنيف/فتح المسار، ثم توثيق فحص المشغل على الجهاز في Prompt 17.
3. **P10 analytics reconciliation:** اختبارات حسابية مستقلة تقارن builder بنتائج inventory/operation snapshots، ثم قياس أداء/واجهة في QA.
4. **P6/P8 backup safety:** توسيع اختبارات حالات الفشل والنسخة غير الصالحة/المساحة، مع الحفاظ على عدم تصدير الأسرار والـ rollback.
5. **P11 comparison:** إكمال مصفوفة الحالات والـ UI navigation test دون المساس ببيانات الحسابات أو رموزها.

تُنفذ الإصلاحات في PRs صغيرة منفصلة بحسب ملكية الملفات، مع Unit/Robolectric وLint وDebug APK. لا تُجرى تغييرات schema إلا مع migration واختبارها. لا تنفذ اختبارات live أو Emulator/Instrumentation قبل QA النهائي.

## 4. بوابات القبول

- لا تُغلق أي ميزة اعتماداً على اسم الشاشة أو تقرير سابق فقط؛ يلزم source + test + latest-head CI.
- لا تُحسب القيم المجهولة صفراً.
- لا يُفترض وجود incremental API في OpenList؛ Incremental backup المحلي لا يعني أن الخادم يدعم incremental listing.
- لا تُصدر كلمات مرور أو tokens أو مفاتيح تشفير داخل backup.
- لا تُستبدل البيانات الحالية بصمت، ولا يُقبل restore إذا فشل checksum/format validation.
- لا يُعلن تشغيل الوسائط أو الوصول الكامل إلى OpenList دون اختبار فعلي.
- كل اختبارات Android Instrumentation/Emulator وSAF/OpenList live وphysical-device تبقى DEFERRED / NOT_RUN حتى المرحلة النهائية.

## 5. مراجع المصدر التي تمت مراجعتها

- `docs/PROMPTS_3_TO_10_REVIEW_AR.md`
- `docs/FULL_PROMPT_COMPLIANCE_AUDIT_AR.md`
- `docs/ISSUE_REGISTER_PROMPTS_0_TO_17_AR.md`
- `app/src/main/java/com/samavod/vod/ScanDatabase.kt`
- `app/src/main/java/com/samavod/vod/BackupManager.kt`
- `app/src/main/java/com/samavod/vod/OfflineIndexSearch.kt`
- `app/src/main/java/com/samavod/vod/AnalyticsSnapshotBuilder.kt`
- `app/src/main/java/com/samavod/vod/AnalyticsDashboardBuilder.kt`
- `app/src/main/java/com/samavod/vod/AccountComparisonSnapshotBuilder.kt`
- `app/src/main/java/com/samavod/vod/VodScanner.kt`
- `app/src/main/java/com/samavod/vod/MainActivity.kt`

**النتيجة:** AI-016 بدأ بتدقيق موثق. لا توجد تغييرات تطبيقية في هذا الـ PR، ولا يعتبر أي من Prompts 6–11 مكتملاً نهائياً حتى إغلاق الفجوات واختبارات QA المؤجلة.
