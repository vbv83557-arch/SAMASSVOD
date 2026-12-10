# خطة استخراج MainActivity تدريجياً — SAMAVOD 3.3

> **حالة الخطة:** المرحلة B — الخطوة الأولى (استخراج `AnalyticsSnapshotBuilder`) اكتملت في PR #14 بعد نجاح اختبارات الوحدة وبناء Debug. الخطوة التالية هي المرحلة C: استخراج شاشات القراءة منخفضة المخاطر. المرجع التنفيذي الحالي: [PROJECT_ROADMAP_AR.md](PROJECT_ROADMAP_AR.md).


## الهدف والحدود

يحتوي `MainActivity.kt` في النسخة التي تمت مراجعتها على 231,783 حرفاً موزعة على 1,233 سطراً فعلياً (بعد دمج PR #44)، مع أسطر طويلة جداً تجمع عدة عمليات وتعريفات. المشكلة الأساسية ليست عدد الأسطر فقط؛ بل تركّز التنقل وحالة الواجهة والاتصال والملفات والنسخ الاحتياطي والتحليلات والعمليات داخل Activity واحدة.

هذه خطة استخراج تدريجي وليست موافقة على إعادة كتابة التطبيق. يبقى المشروع Kotlin + Android Views، وتبقى `applicationId` ونسخة التطبيق وقاعدة البيانات وعقد OpenList كما هي.

## خريطة المسؤوليات الحالية

| النطاق | الدوال / المناطق الحالية | الارتباطات والمخاطر |
|---|---|---|
| دورة حياة التطبيق والغلاف والتنقل | `onCreate`, `onDestroy`, `registerBackHandler`, `handleBack`, `registerNetworkCallback`, `render`, `renderSection`, `renderFooter`, `openDrawer`, `applySystemBars` | تعتمد على Activity lifecycle وwindow وpermissions وnavigation؛ لا تُنقل دفعة واحدة |
| Dashboard | `home`, `showQuickActions`, helpers الخاصة بالبطاقات والصفحات | قراءة عدة مصادر حالة، وعناصر واجهة كثيرة؛ يحتاج اختبار عرض ومراجعة RTL |
| مدير ملفات OpenList | `fileManager`, `remoteCard`, `loadRemote`, `performRemoteSearch`, `loadNextPage`, `remoteItemMenu`, `uploadRemote`, `downloadRemote`, `createRemoteFolder`, `deleteRemoteSelected`, `transferDialog` | يعتمد على الحساب النشط وAPI وrepository والاختيار والـ clipboard ونتائج Activity |
| العمليات والاستعادة | `restoreTransferWork` ومساعدات restore للرفع والتنزيل والنقل والحذف وإنشاء المجلد، `enqueueAccountTransfer`, `showTransferProgress`, `operations` | يعتمد على OperationQueue وSQLite واستعادة عمليات بعد قتل العملية؛ مخاطرة عالية |
| الفهرسة والمسح | `beginRemoteVodScan`, `startRemoteScanMonitor`, `scanCenter`, `startScan`, `localVod` | lifecycle لخدمة الخلفية وحالة scan checkpoints والتحديث الدوري |
| التحليلات | `analyticsScreen`, `renderAnalyticsContent`, `analyticsBar` | التجميع يجري حالياً في worker thread، لكن snapshot وقراءة قواعد البيانات ودوال MIME ما زالت مرتبطة بـ MainActivity |
| الفهرس المحلي والمفضلة والحديث | `offlineIndex`, `favoritesScreen`, `recentScreen`, `openRecentFile` | مصادر SQLite والبحث والتنقل؛ يمكن فصل data queries أولاً |
| النسخ الاحتياطي والاستعادة | `writeInternalBackup`, `createBackup`, `createIncrementalBackup`, `chooseBackup`, `readBackup`, `showBackupPreview`, `selectiveRestore`, `restoreBackupData` | عمليات ملفات وSQLite وchecksum وrollback؛ لا تغيّرها أثناء استخراج UI |
| المكررات | `duplicates`, `showDuplicateGroupReview`, `confirmCloudDuplicateDelete` | إجراءات حذف سحابية وحماية الحسابات؛ يلزم الحفاظ على بوابات التأكيد |
| الحسابات والاتصال | `sources`, `connect`, `connectionLabel` | SecureStore وAccountRepository وHTTP policy وإعادة الاتصال التلقائي؛ لا تغيّر سلوك الاتصال ضمن refactor واجهة |
| السجل والتعليمات والإعدادات | `logs`, `helpCenter`, `settings`, `refreshTheme` | بعض الأجزاء مستقلة نسبياً، لكن إعدادات اللغة والثيم تعيد إنشاء الواجهة |

## ترتيب الاستخراج الآمن

### المرحلة A — تثبيت السلوك قبل النقل

1. تسجيل مسارات التنقل الحالية لكل قسم، خصوصاً الرجوع من Drawer ومدير الملفات.
2. إضافة اختبارات وحدات للدوال النقية التي يمكن فصلها دون Android Context: تصنيف الملفات، تحويل وحدات الأحجام، حساب إحصاءات التحليلات، وتفسير حالة العملية.
3. توثيق عقد `MainActivity` مع `ScanDatabase`, `AccountRepository`, `OpenListRepository`, `OperationQueue`, `BackupManager` و`RemoteScanService`.
4. لا تضف بيانات تجريبية إلى التطبيق؛ أي fixtures تكون في الاختبارات فقط.

### المرحلة B — أول استخراج منخفض المخاطر

1. استخراج `AnalyticsSnapshot` واحتساب الإحصاءات إلى `AnalyticsSnapshotBuilder` مستقل يستقبل بيانات مقروءة بالفعل ولا يعرف Activity أو Views.
2. تمرير نتيجة builder إلى `renderAnalyticsContent` كما هي حالياً، مع إبقاء تحميل الخلفية وgeneration guard في طبقة التنسيق إلى أن تتوفر اختبارات lifecycle.
3. اختبار الأعداد وحدود empty data والحسابات المتعددة والملفات غير المصنفة.
4. لا تغيّر تعريف ما يُعد ملفاً أو مجلداً أو مرشح تكرار في هذا الاستخراج.

### المرحلة C — فصل شاشات القراءة

1. نقل محتوى Help Center إلى مصدر بيانات/عارض مستقل مع الحفاظ على النصوص والتحذيرات.
2. فصل شاشات Favorites وRecent وOffline Index إلى screen renderers تعتمد على واجهة host صغيرة بدلاً من الوصول المباشر إلى كل حقول Activity.
3. تمرير callbacks صريحة للتنقل وفتح الملف وإعادة العرض.
4. لا تنقل عمليات حذف أو نقل أو اتصال في هذه المرحلة.

### المرحلة D — فصل مدير الملفات

1. تقديم `FileBrowserState` يصف المسار والفرز والبحث والاختيار وحالة stale listing.
2. فصل pagination والبحث والفرز وتجهيز العناصر إلى controller/repository مستقل مع اختبارات للصفحات المتعددة والبحث الملغى والنتائج القديمة.
3. إبقاء عمليات الرفع والتنزيل والنسخ والنقل والحذف في طبقة العمليات الحالية حتى يثبت عقدها واختباراتها.
4. لا تغيّر HTTP requests أو headers أو redirect policy أو retry semantics.

### المرحلة E — العمليات والفهرسة والنسخ الاحتياطي

تؤجل هذه المناطق إلى تغييرات منفصلة بعد بناء اختبارات استعادة العملية بعد قتل التطبيق، واستمرار scan checkpoints، وFull/Incremental backup rollback. لا تجمع نقلها مع أي إعادة تصميم مرئية.

## شروط قبول كل استخراج

- لا تغيير في `applicationId`, `namespace`, `versionCode`, `versionName`, signing config أو SQLite schema.
- لا تغيير في endpoint أو authentication أو redirect behavior لـ OpenList.
- لا فقدان لحالة الاختيار أو المسار أو البحث أو الرجوع.
- اختبارات الوحدة الحالية والجديدة ناجحة، ثم `testDebugUnitTest assembleDebug` ناجح.
- مراجعة diff للتأكد من أن النقل لا يغيّر منطق الأعمال ولا يكرر الكود.
- اختبار يدوي على جهاز Android قبل اعتبار أي شاشة مستخرجة مكتملة بصرياً.

## ما لا ينبغي فعله

- عدم إعادة كتابة `MainActivity` بالكامل.
- عدم نقل كل الدوال إلى ملفات جديدة مع الإبقاء على الاعتماد على حقول Activity بشكل خفي.
- عدم إدخال Compose أو Flutter أو React أو مكتبات Navigation جديدة لهذا الغرض.
- عدم تعديل قاعدة البيانات أو توكنات الحسابات أو endpoint المحلي كجزء من استخراج الواجهة.
- عدم إعلان اكتمال الاختبار اليدوي اعتماداً على CI.

## نقطة البدء المقترحة

أول تغيير برمجي بعد اعتماد هذه الخطة يكون استخراج `AnalyticsSnapshotBuilder` فقط؛ فهو محدود نسبياً، وتجميع التحليلات يعمل بالفعل في thread خلفي، ويمكن الحفاظ على واجهة العرض الحالية. لا يبدأ التنفيذ قبل تجهيز اختبارات characterization للنتائج الحالية.

## تحديث التقدم — 2026-12-06

- ما زال الإنجاز المعماري المؤكد في هذه الخطة هو استخراج `AnalyticsSnapshotBuilder` عبر PR #14، مع اختبارات الوحدة وبناء CI.
- أعمال PRs #29 و#31 حسّنت وظائف الفرز والتحليلات واختباراتها، لكنها لا تعني بحد ذاتها اكتمال استخراج شاشات إضافية من `MainActivity`.
- لا يوجد في سجل PRs الموثق حتى PR #42 دليل يثبت اكتمال المرحلة C أو استخراج شاشات القراءة منخفضة المخاطر؛ كان PR #42 توثيقياً فقط ولم يغيّر `MainActivity`. لذلك تبقى الخطوة التالية كما هي: characterization tests ثم استخراج تدريجي صغير، مع تحديث هذا المستند عند دمج كل خطوة.
- لا تبدأ إعادة كتابة شاملة أو تغيير قاعدة البيانات أو عقد OpenList ضمن أعمال الاستخراج.


## تحديث القياس والتدقيق — 2026-12-06 بعد PR #44

- القياس الحالي من main: `MainActivity.kt` = 231,783 حرفاً و1,233 سطراً؛ ما زالت نقطة تركّز عالية للمسؤوليات وليست بنية شاشات مفصولة.
- جرد المستودع: 51 ملف Kotlin إنتاجي، 30 ملف Unit Tests، و0 Android Instrumentation Tests.
- PR #44 أضاف سياسات مستقلة واختباراتها للمكررات السحابية، pagination، ومسارات النقل؛ هذه تحسينات منطقية وليست استخراجاً لشاشات أو إغلاقاً للمرحلة C.
- لا يوجد دليل أن Help Center أو Favorites أو Recent أو Offline Index قد استخرجت من MainActivity. تبقى المرحلة C غير منجزة.
- التقرير الشامل: [FULL_PROMPT_COMPLIANCE_AUDIT_AR.md](FULL_PROMPT_COMPLIANCE_AUDIT_AR.md).


### تحقق CI بعد PR #44

CI PR [47641482693](https://github.com/SACM871/SAMASSVOD/actions/runs/47641482693) وCI main [47641945758](https://github.com/SACM871/SAMASSVOD/actions/runs/47641945758) — success. لم يستخرج PR #44 أي شاشة إضافية من MainActivity؛ كان تركيزه على سياسات حماية واختبارات وCI.



## مرجع القياس بعد PR #125 — 2026-12-09

- مرجع main الحالي: `6860614ff9e7e2fda201aa5d4310609c935e4375`.
- PR #125 أضاف اختباراً فقط، ولم يغير `MainActivity.kt`؛ يظل قياس 336,243 بايت من لقطة e550 تاريخياً حتى إعادة قياس blob على main الحالي.
- تعديل `MainActivity.startScan()` لعرض partial/error/cancelled عبر `LocalScanResultPresenter` موجود في PR #124 فقط، وليس في main بعد.
- لا تستنتج اكتمال استخراج MainActivity من حجم الملف؛ حافظ على خطة الاستخراج التدريجي والاختبارات قبل كل نقل مسؤولية.

## تحديث خارطة استخراج MainActivity بعد KH-004 وKH-003 — 2026-12-10

- KH-004 / PR #137 أضاف عرض freshness وحذف Offline Index إلى MainActivity مع عمليات SQLite محمية؛ تم دمجه عند af8588652b978bac1f13c7e2c2750d7350774871. هذا ليس استخراج شاشة من MainActivity.
- KH-003 / PR #136 أضاف LogsScreen.kt وفصل بناء واجهة Logs عن MainActivity مع إبقاء الحالة والتنقل وAppLog في MainActivity. HEAD الحالي 8fa5d7a9dce77957d76e415ed5091c603faac568؛ CI #48519779227 SUCCESS، لكن الفرع يحتاج مزامنة main بعد KH-004 وإعادة CI قبل القبول.
- بعد المزامنة، راجع الحفاظ على تغييرات Offline Index وLogs في MainActivity وعدم فقد أي callback أو RTL/spacing behavior.
- لا يبدأ KH-005 تعديل MainActivity حتى قرار ملكية حصري من سالم. مراحل استخراج بقية الشاشات ما زالت مفتوحة؛ لا تدّعِ اكتمال extraction العام.

## تحديث الملكية بعد KH-004 merge — 2026-12-10

- KH-004 Offline Index UI/DB wiring مدمج عند af8588652b978bac1f13c7e2c2750d7350774871.
- KH-003 LogsScreen extraction ما زال في PR #136 على فرع قديم؛ يجب دمج main الحالي 3613e524... بدمج عادي وحفظ تغييرات KH-004 وKH-003 معاً في MainActivity، ثم CI.
- KH-005 لا يملك MainActivity؛ تحليل فقط حتى يقرر سالم نطاقاً حصرياً بعد KH-003.
- لا تعتبر استخراج Logs وحده إكمالاً لخطة فصل MainActivity بالكامل.

---

## تحديث ملكية MainActivity — 2026-12-10
- بعد دمج PRs #145/#91/#99/#147 لا توجد تغييرات إنتاجية في MainActivity ضمن هذه الدمجات.
- KH-003/#136 ما زال المالك الوحيد لتغييرات LogsScreen/MainActivity في PR المفتوح؛ يجب أن يدمج main الحالي `43cd331e2ebbc9623bee20d01f958f6a92824cc1` بدمج عادي ويحافظ على تغييرات KH-004 المدمجة، ثم يشغّل CI على exact head.
- لا يمنح KH-005 أو علي ملكية متزامنة لـMainActivity. أي extraction إضافي يتطلب تكليفاً منفصلاً.
