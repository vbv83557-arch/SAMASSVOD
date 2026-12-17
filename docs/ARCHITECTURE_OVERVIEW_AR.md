# SAMAVOD — نظرة عامة على البنية المعمارية

## تصحيح حالي — 2026-12-15
- البنية الحالية: وحدة Gradle واحدة، Kotlin + Android Views، سياسات/محركات مستخرجة حول `MainActivity` (2,875 سطرًا، 28.7% من كود الإنتاج) — **ليست Clean Architecture مكتملة**.
- شرائح مدموجة حديثًا خارج `MainActivity`: Help Center (#225)، مخطط إعادة تسمية النقل (#226)، سياسة مكتبة الوسائط (#228)، سياسة/تخزين الإعدادات (#229)؛ ربط واجهاتها متبقٍ وموثق جزئيًا في مطابقة checklist.
- لا لمس `MainActivity` إلا بقرار مالك لاستخراج مرحلي محدد.
---


- **مرجع اللقطة:** فرع main عند commit ‏2e6d7a9b6c32a5b89d7a0800206fce2c97336222.
- **تاريخ إعداد الوثيقة:** 2026-12-06.
- **نطاقها:** وصف البنية الظاهرة في الكود، لا وصفاً مثالياً أو ادعاءً بأن كل الطبقات مفصولة بالكامل.
- **قاعدة الصيانة:** عند تغيير مسؤولية مكوّن أو إضافة طبقة، حدّث هذه الوثيقة في طلب السحب نفسه.

## 1. ملخص النظام

SAMAVOD تطبيق Android أصلي مكتوب بـ Kotlin، يعمل في وحدة Gradle واحدة هي app، ويستخدم Android Views وSQLite وSAF للتعامل مع الملفات المحلية، ويتصل بخادم OpenList عبر HTTP(S).

هوية البناء في اللقطة المرجعية:
- applicationId وnamespace: com.samavod.vod
- versionName: 3.3
- versionCode: 8
- minSdk: 26
- compileSdk وtargetSdk: 36
- Java compatibility: 17
- CI يستخدم JDK 21 وGradle 9.9.4.

لا توجد في اللقطة المرجعية وحدات Gradle مستقلة للـ data أو domain أو presentation؛ لذلك لا ينبغي وصف التطبيق بأنه Clean Architecture مكتمل. توجد ملفات Kotlin مستقلة لعدد من السياسات والمحركات والمستودعات، لكن MainActivity ما زالت نقطة تجميع وتنسيق كبيرة.

## 2. خريطة المكونات ومسؤولياتها

### واجهة التطبيق ودورة الحياة
- MainActivity: نقطة دخول الواجهة، تحميل التفضيلات، إنشاء المكونات، استعادة حالة الفحص، الاتصال بالحساب النشط، التنقل وعرض الأقسام. ما زالت تحتوي على قدر كبير من تنسيق الواجهة وربط العمليات.
- UiKit وDs وTr وLanguageManager وContrast: عناصر مساعدة للعرض، المظهر، النصوص، اللغة/RTL والتباين.
- SideDrawer وSideDrawerNavigation وSections: تعريف مجموعات التنقل والوجهات.
- SamavodApp: Application class، وتهيئة AppLog.

### الحسابات والأمان
- AccountRepository: حفظ ملفات الحسابات وقراءة الملفات المحفوظة، والتحقق من URL قبل الحفظ، واسترجاع رمز المصادقة من SecureStore.
- SecureStore: تخزين القيم المشفرة باستخدام AES/GCM ومفتاح من Android Keystore.
- AccountSafety: سياسات حماية الحسابات وتصنيفها.
- AppLog: تسجيل الأحداث مع تنقيح أنماط شائعة للأسرار.

### الاتصال السحابي
- Connection: نقل HTTP، فرض HTTPS على الخوادم البعيدة، تقييد HTTP على localhost و127.0.0.1، إدارة التحويلات، وتمرير Authorization.
- OpenListApi: استدعاءات واجهة OpenList وتحليل غلاف الاستجابة.
- OpenListRepository: واجهة أعلى للعمليات، وإرجاع ApiResult وتحديث/إبطال CacheManager.
- CacheManager: تخزين مؤقت مرتبط بالحساب والمسار.
- RemoteListingPresentation وRemotePagination وRemoteEntrySorter وRemoteSearchSpec: سياسات عرض القوائم والصفحات والفرز والبحث.

### العمليات والنقل
- OperationQueue: طابور عامل واحد لتسلسل عمليات التعديل، وحفظ حالتها في SQLite، ودعم الإيقاف المؤقت والإلغاء وإعادة المحاولة والاستعادة عبر recovery resolver.
- OperationContext: نقاط فحص الإلغاء والإيقاف المؤقت والتقدم والسرعة والوقت المتوقع.
- OperationNotifications: تحديث إشعارات العمليات.
- FileOps وCrossAccountTransfer وRemoteTransferPathPolicy: منطق عمليات الملفات والنقل المحلي/بين الحسابات وسياسات المسارات.
- FileClipboard: حفظ حالة النسخ/القص محلياً.

### الفهرسة والفحص
- ScanEngine: فحص شجرة SAF المحلية باستخدام DocumentsContract وContentResolver.
- RemoteLibraryScanner: فحص مكتبة OpenList ومقارنة الجرد وتحديث بيانات الفهرس.
- RemoteScanService: خدمة أمامية لتشغيل الفحص السحابي واستعادته وإظهار تقدمه.
- ScanDatabase: مصدر التخزين المحلي، وسجل الفحوصات ونقاط الاستئناف والجرد.
- OfflineIndexSearch: البحث في البيانات المفهرسة محلياً.

### النسخ الاحتياطي والتحليلات والميزات
- BackupManager: تصدير واستيراد النسخ الكاملة والتزايدية، التحقق من SHA-256، التحقق من baseline ومحاولة rollback عند فشل الاستعادة.
- ScheduledBackupService وBackupScheduler: جدولة النسخ الاحتياطي.
- DuplicateManager وDuplicateCleanupPolicy وCloudDuplicateCleanupPolicy وDuplicateCleanupEngine: اكتشاف المكررات وسياسات التنظيف.
- AnalyticsSnapshotBuilder وAnalyticsDashboardBuilder وAnalyticsPageHost: تجميع وعرض التحليلات.
- OrganizationRuleEngine: محرك شروط قواعد التنظيم؛ واجهة الإدارة والتكامل النهائي لها ما زالا ضمن عمل Prompt 12.
- VodScanner وInsights: تصنيف وتحليل المحتوى المرئي.

## 3. تدفق البيانات الأساسي

### فتح حساب OpenList
1. تدخل الواجهة اسم الحساب وURL والرمز.
2. AccountRepository يتحقق من URL ويطلب من Connection رفض HTTP للخوادم البعيدة.
3. يُحفظ الرمز عبر SecureStore، بينما تحفظ بيانات تعريف الحساب في ScanDatabase.
4. عند الاتصال، تسترجع الواجهة الرمز من SecureStore وتنشئ ConnectionConfig.
5. OpenListApi ينفذ الطلب، ثم OpenListRepository يحول النتيجة إلى ApiResult ويحدّث التخزين المؤقت عند التعديلات.

### نقل ملف
1. الواجهة تتحقق من الحساب والمسار والوجهة والتعارضات.
2. تُضاف المهمة إلى OperationQueue وتُحفظ بيانات الاستعادة ونطاق الحساب.
3. العامل الوحيد ينفذ OperationWork عبر OperationContext.
4. تُسجل الحالة والتقدم في SQLite وتُحدّث الإشعارات.
5. عند إعادة تشغيل التطبيق، يمكن استعادة بعض أنواع العمل فقط إذا كانت بيانات الاستعادة والمصدر المحلي/الحساب والصلاحيات ما زالت متاحة.

### الفهرسة السحابية
1. يبدأ RemoteScanService فحصاً لحساب ومسار ونمط محدد.
2. RemoteLibraryScanner يستخدم OpenListRepository لقراءة الصفحات والمجلدات.
3. تحفظ نقاط الاستئناف والصفحات والعناصر المؤقتة في جداول الفحص.
4. عند اكتمال الفحص فقط تُعتمد نتائج الجرد وفق سياسة المحرك.
5. الفحص الفاشل أو الملغى لا ينبغي اعتباره جرداً كاملاً.

### الفهرسة المحلية
1. يختار المستخدم شجرة ملفات عبر Storage Access Framework.
2. ScanEngine يمر على المستندات باستخدام ContentResolver.
3. تُخزن بيانات الملفات المحلية في ScanDatabase.
4. يجب أن يكون حذف السجلات القديمة مقيداً بالشجرة التي اكتمل فحصها بنجاح؛ راجع PR #60 المفتوح وقت إعداد الوثيقة قبل اعتماد هذه السياسة في main.

## 4. التخزين والملكية

- قاعدة SQLite الأساسية: samavod.db، ونسختها في main هي 19.
- التفضيلات: SharedPreferences باسم samavod_settings.
- الرموز: SecureStore / Android Keystore.
- النسخة المرجعية للفهرس التزايدي تحفظ في ملف داخلي samavod-incremental-baseline.json.
- سجلات العمليات والفهرسة والجرد مفصولة بحسب account_url أو operation_accounts حيث تنطبق.
- ملفات النسخ الاحتياطي التي يختار المستخدم مكانها عبر SAF هي ملفات خارجية يحددها المستخدم؛ لا تفترض أن التطبيق يتحكم في صلاحياتها أو مدة الاحتفاظ بها.

## 5. التزامن والإلغاء

- OperationQueue يستخدم single-thread executor واحداً لعمليات التعديل المجدولة داخله.
- RemoteScanService يستخدم عاملاً منفصلاً للفحص السحابي.
- ScanEngine المحلي يستخدم Thread خاصاً بالفحص.
- لا تشارك كائناً قابلاً للتغيير بين العمال دون مزامنة أو ضمان ملكية واضح.
- يجب أن تكون كل عملية طويلة قابلة للإلغاء عند نقاط آمنة، وأن تغلق اتصال الشبكة أو stream النشط، لا أن تكتفي بتغيير حالة واجهة المستخدم.
- في لقطة main المرجعية، RequestCancellation مربوط بمسار Connection.request؛ أما إلغاء upload/download النشط فكان موضوع PR #58 المفتوح، لذلك راجع الكود بعد دمج ذلك الطلب قبل تحديث هذا القسم.

## 6. الحدود المعمارية المعروفة

1. MainActivity كبيرة جداً وتجمع العرض والتنسيق وبعض منطق التطبيق؛ خطة تفكيكها في MAINACTIVITY_EXTRACTION_ROADMAP_AR.md.
2. التطبيق وحدة Android واحدة؛ لا توجد حدود Gradle modules تفرض فصل الطبقات.
3. بعض سياسات المجال مستخرجة إلى ملفات مستقلة، لكن ليس كل منطق التطبيق.
4. اختبارات الوحدة وRobolectric موجودة، لكن لا توجد Android Instrumentation Tests في اللقطة المرجعية.
5. نجاح CI لا يثبت عمل SAF على جهاز حقيقي أو اتصال OpenList حي.

## 7. قواعد التعديل

- لا تغيّر schema دون Migration واختبار ScanDatabaseMigrationTest وتحديث وثيقة قاعدة البيانات.
- لا تغيّر عقد الشبكة دون تحديث OPENLIST_API_CONTRACT_AR.md واختبارات Connection/OpenListApi ذات الصلة.
- لا تنقل مسؤولية من MainActivity دون تحديث خريطة المكونات واختبارات السلوك.
- لا تسجل token أو Authorization أو بيانات اعتماد في السجلات أو رسائل PR.
- كل PR يوضح النطاق، الاختبارات المنفذة، وما لم يُختبر يدوياً.
- لا تعتبر فرعاً أو PR مفتوحاً جزءاً من main حتى يدمج.

## 8. مراجع المصدر

- app/src/main/java/com/samavod/vod/MainActivity.kt
- ScanDatabase.kt, ScanEngine.kt, RemoteLibraryScanner.kt, RemoteScanService.kt
- Connection.kt, OpenListApi.kt, OpenListRepository.kt
- OperationQueue.kt, SecureStore.kt, AccountRepository.kt
- BackupManager.kt, ScheduledBackupService.kt
- app/build.gradle.kts وAndroidManifest.xml


## تحديث البنية بعد دمج Prompt 12 — 2026-12-06

- `OrganizationRuleEngine`: منطق مستقل للتحقق من القواعد وترتيب الأولوية وتحديد الملفات المطابقة، بعيداً عن بناء الواجهة.
- `BulkTransferPreflightPolicy`: سياسة مستقلة لتحديد العناصر المسموح بها وتعارضات الوجهة/الأسماء المكررة، ولا تسمح بالكتابة فوق التعارضات.
- `RulePreviewExecutionGate`: حارس ذري يمنع معاينات/تأكيدات متزامنة للقاعدة نفسها.
- `RulePreviewCancellation`: يربط إلغاء واجهة المعاينة بـ `RequestCancellation`، مع نقاط فحص بين المجلدات والصفحات.
- **مسار إلغاء النقل:** OperationContext.onCancel → RequestCancellation → Connection/OpenListApi/OpenListRepository؛ في النقل بين حسابين يوجد token مستقل للمصدر وآخر للوجهة، ويُفحص الإلغاء قبل حذف المصدر في Move.
- **نتائج التنفيذ:** `automation_rule_item_results` تسجل نتيجة كل عنصر، ويشمل Backup/Restore هذه النتائج.
- **قاعدة البيانات:** schema version 20؛ migration 19→20 أضاف جدول نتائج عناصر القواعد.
- لم تتغير طبقات Gradle أو هوية الحزمة أو endpoint OpenList. لا يزال التطبيق وحدة Android واحدة؛ هذه مكونات/سياسات داخل الوحدة الحالية.



## تحديث مرجع البنية بعد PR #125 — 2026-12-09

- مرجع main الحالي: `6860614ff9e7e2fda201aa5d4310609c935e4375`. PR #125 أضاف ملف اختبار presentation edge واحداً دون تغيير كود الإنتاج أو البنية؛ لذلك تبقى ملاحظات MainActivity والمكونات أعلاه وصفاً للبنية في main.
- لقطة الجرد السابقة عند e550 أصبحت تاريخية. أضيف إلى main بعد تلك اللقطة ملف اختبار Kotlin واحد عبر #125؛ لا تستخدم أعداد الاختبارات السابقة بوصفها جرداً حديثاً دون إعادة عدّ.
- تغييرات `ScanEngine` و`LocalScanResultPresenter` و`AtomicBackupFileWriter` الموجودة في PR #124 ليست جزءاً من main حتى الآن. لا تصف iterative SAF traversal أو partial-result presenter على أنها بنية مدمجة.
- PR #127 يحتوي تغييرات Backup/Restore قيد المراجعة فقط؛ لا تنسب `insertOrThrow` أو إصلاحات restore إلى main قبل الدمج.
- لا تزال QA على جهاز Android فعلي أو SAF provider حقيقي أو OpenList حي غير مثبتة.
