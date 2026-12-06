# مراجعة Prompts 3–10 — SAMASSVOD Native Android

**تاريخ المراجعة:** 2026-12-06  
**المرجع:** مواصفات المالك الأصلية Prompts 3–10. هذه المراجعة تسجل ما هو موجود ومختبر وما بقي؛ لا تستبدل نص المواصفات الكاملة ولا تختصرها.

## Prompt 3 — Duplicate Finder

### المنجز
- DuplicateManager يقارن بصمة المحتوى عندما يتوفر hash صالح.
- عند غياب hash يستخدم normalized name + size كمرشح ضعيف، لا كإثبات تطابق.
- اختلاف الحجم يمنع التجميع بالاسم وحده.
- المجلدات المتشابهة تُعرض للمراجعة فقط ولا تُعامل كملفات قابلة للحذف الآلي.
- إزالة الصفوف المكررة على مستوى account/path.
- PR #29 أضاف اختبارات hash match، weak candidate، اختلاف الحجم، المجلدات، وإزالة الصفوف المكررة.
- PR #37 أضاف `DuplicateCleanupPolicy` وربطه بمسار الحذف الجماعي: عند تحديد كل عناصر المجموعة تُحمى أحدث نسخة مفهرسة؛ يظل حذف subset مسموحاً إذا بقيت نسخة. الاختبارات تغطي مجموعة واحدة ومجموعات متعددة.

### المتبقي
- اختبارات UI لاختيار المكررات والتأكيد البصري قبل الحذف.
- تجربة حذف فعلية على خادم اختبار للتحقق من سلوك المزود وعدم حذف المجلدات تلقائياً.

**الحالة:** منطق المطابقة والحماية من حذف آخر نسخة مغطى باختبارات وحدة؛ تحقق UI والحذف الفعلي على الخادم غير منفذين.

## Prompt 4 — Operations Center

### المنجز
- OperationQueue يستخدم عاملاً واحداً لتسلسل عمليات OpenList mutation.
- حالات Waiting/Running/Paused/Completed/Failed/Cancelled محفوظة في قاعدة البيانات.
- pause/resume/cancel، وإعادة المحاولة مشروطة بسلامة retry policy.
- OperationsCenter يعرض الحالة والتقدم بالعناصر، تفاصيل المصدر والوجهة، ورسائل الخطأ، مع مرشحات الحالة.
- PR #30 أضاف اختبارات Robolectric لإكمال العملية وحفظ التقدم، وإعادة المحاولة الآمنة بعد الفشل، وإلغاء مهمة منتظرة ومنع تشغيلها.
- CI PR #30: [47625719600](https://github.com/SACM871/SAMASSVOD/actions/runs/47625719600) — success؛ CI main بعد الدمج [47626083609](https://github.com/SACM871/SAMASSVOD/actions/runs/47626083609) — success.
- PR #38 اختبر استعادة قاعدة البيانات بعد مهمة persisted بحالة Running، وتحويلها إلى Failed برسالة توقف آمنة، ثم canRetry وإنشاء retry جديد وإكماله عبر recovery resolver. CI PR [47628727928](https://github.com/SACM871/SAMASSVOD/actions/runs/47628727928) — success؛ CI main [47629354318](https://github.com/SACM871/SAMASSVOD/actions/runs/47629354318) — success.

### المتبقي
- اختبار process death فعلي على جهاز Android؛ اختبار PR #38 يعيد إنشاء ScanDatabase/OperationQueue ضمن Robolectric ولا يثبت قتل عملية Android حقيقية.
- اختبار upload/download/copy/move على OpenList test server.
- التقدم الحالي معروض بعدد العناصر؛ لا تدّعي byte throughput أو ETA بالبايت.

**الحالة:** الطابور والواجهة واختبارات completion/retry/cancel/recovery لقاعدة البيانات موجودة؛ process death الفعلي والنقل الحي ما زالا مطلوبين.

## Prompt 5 — More

### المنجز
- SideDrawer يعرض مجموعات تنقل فعلية: Home، Library، Library tools، Organize، Index & backup، System.
- PR #36 استخرج تعريف المجموعات إلى `SideDrawerNavigation` واختبر أن كل Section يظهر مرة واحدة وأن العضوية لا تتغير بين العربية والإنجليزية. CI PR [47628104211](https://github.com/SACM871/SAMASSVOD/actions/runs/47628104211) — success.
- كل عنصر يوجّه إلى Section موجود داخل MainActivity؛ لا تعتمد القائمة على أزرار شكلية.
- اتجاه الواجهة يتبع LanguageManager.rtl، والعناصر تعرض العدادات عند توفرها.

### المتبقي
- UI tests لجميع وجهات التنقل.
- تحقق accessibility، أحجام الخطوط والشاشات، والتنقل بالرجوع على جهاز فعلي.

**الحالة:** جرد التنقل يؤكد وجود وجهات فعلية ودعم RTL؛ اختبارات UI/accessibility غير منفذة.

## Prompt 6 — Scan & Backup

### المنجز
- ScanEngine يمسح شجرة SAF التي يختارها المستخدم، ويحفظ metadata في قاعدة البيانات، ويدعم pause/cancel.
- يحسب SHA-256 للملفات الصغيرة فقط (حتى 8 MB) لتجنب قراءة ملفات ضخمة بلا داعٍ.
- RemoteLibraryScanner وScanDatabase يدعمان فهرسة OpenList، checkpointing، الصفحات، والـ inventory.
- BackupManager يدعم Full وIncremental backup مع baseline وdelta records وchecksum.
- PR #18 أضاف اختبارات Incremental Backup/Restore، وPR #20 أضاف Fault Injection للتحقق من rollback عند فشل كتابة remote_inventory. PR #35 يختبر معاملات inventory وعزل الحسابات، ولا يُعد اختباراً حياً لدورة Backup/Restore كاملة.

### المتبقي
- اختبار SAF فعلي مع أذونات Android وإغلاق/استئناف المسح على جهاز.
- اختبار scan/backup على OpenList حي ببيانات اختبار.
- التحقق من عدم إدخال محتوى الملفات أو الأسرار في النسخ الاحتياطي.

**الحالة:** الأساس الوظيفي واختبارات سلامة النسخ موجودة؛ QA الجهاز والخادم مؤجل.

## Prompt 7 — Offline Index

### المنجز
- remote_inventory مفهرس محلياً ومفتاحه account_url + path، ما يسمح بفصل بيانات الحسابات.
- شاشة Offline Index تعرض metadata فقط: الاسم والمسار والحجم والتاريخ والحساب، ولا تنزّل محتوى الملف.
- البحث محلي في الاسم والمسار واسم الحساب، ويحد العرض إلى أول 500 عنصر لحماية الذاكرة.
- فتح العنصر يتطلب اتصالاً بالحساب المناسب.

### المتبقي
- PR #34 اختبر البحث العربي في الاسم والمسار، البحث باسم الحساب، account scoping وحد 500 نتيجة. CI PR [47627507278](https://github.com/SACM871/SAMASSVOD/actions/runs/47627507278) — success.
- PR #35 اختبر عزل معاملات remote_inventory بين الحسابات وعدم حذف بيانات حساب عند استبدال فهرس حساب آخر. CI PR [47627867854](https://github.com/SACM871/SAMASSVOD/actions/runs/47627867854) — success.
- ما زالت stale-index وتحديث الفهرس وأداء الفهرس الكبير على جهاز فعلي بحاجة إلى QA.
- اختبار الأداء على فهرس كبير فعلي.

**الحالة:** البحث العربي وعزل الحسابات وحد النتائج ومعاملات inventory مغطاة باختبارات متخصصة في PRs #34/#35؛ stale-index وتجربة الفهرس الكبير على الجهاز ما زالت غير متحققة.

## Prompt 8 — Backup & Restore

### المنجز
- BackupManager يتحقق من JSON وchecksum قبل الاستعادة.
- بيانات اعتماد الحساب لا تُصدر كجزء من backup.
- دعم Full baseline وIncremental deltas وmetadata وtombstones.
- PR #18 أضاف اختبارات Incremental Backup/Restore، وPR #20 أضاف fault injection للتحقق من rollback المحلي والسحابي عند فشل الكتابة.

### المتبقي
- اختبار استعادة كاملة على جهاز فعلي، ومقارنة كل الجداول والفهرس.
- اختبار ترقية نسخة مثبتة والتوقيع المتوافق، مع الاحتفاظ بنسخة احتياطية قبل أي إجراء.
- لا تحذف التطبيق القديم عند اختلاف شهادة التوقيع.

**الحالة:** أساس سلامة البيانات مختبر عبر CI؛ اختبار الترقية والجهاز مؤجل إلى Prompt 17.

## Prompt 9 — Movies & Series

### المنجز
- VodScanner يصنف الفيديوهات إلى أفلام ومرشحات حلقات ومسلسلات بالاعتماد على أسماء/مسارات العناصر المفهرسة الفعلية.
- يحدد أرقام المواسم والحلقات، الفجوات والحلقات المكررة، وملفات الترجمة.
- PR #29 أضاف اختبارات تصنيف الفيلم/المسلسل/الترجمة والفجوات والتكرار. لم تتغير آلية تشغيل الوسائط في PRs #32–#38.

### المتبقي
- اختبار عرض النتائج على واجهة التطبيق.
- اختبار تشغيل ملفات فعلية عبر المشغل الخارجي الحالي.
- لا توجد بيانات أفلام/مسلسلات وهمية أو اعتماد على metadata خارجي غير متوفر.

**الحالة:** منطق التصنيف واختباراته موجودان؛ اختبار UI والمشغل على الجهاز لم ينفذ.

## Prompt 10 — Analytics

### المنجز
- AnalyticsSnapshotBuilder يجمع الإحصاءات من الفهرس المحلي وفهارس OpenList، لا من أرقام افتراضية.
- PR #29 أضاف أكبر الملفات المحلية والسحابية مع استبعاد المجلدات وترتيب ثابت عند تساوي الحجم.
- PR #31 أضاف فلاتر الحساب ونوع الملف والمسار/الاسم وفترة تعديل الملف (كل الوقت/7/30/90 يوماً).
- أضاف توزيع أنواع الملفات وأحجامها، أكبر الملفات بعد تطبيق الفلاتر، وعدّادات حسب الحساب.
- أضيف مخطط نشاط آخر 7 أيام فقط إذا وجدت عمليات مسجلة حديثة فعلاً، ووقت آخر تحديث للملخص.
- CI PR #31: [47626152821](https://github.com/SACM871/SAMASSVOD/actions/runs/47626152821) — success؛ Unit Tests وDebug APK. CI بعد الدمج على main: [47626332839](https://github.com/SACM871/SAMASSVOD/actions/runs/47626332839) — success؛ Unit Tests وDebug APK وSigned Release APK.

### المتبقي
- التحقق البصري والتفاعلي للفلاتر والرسوم على جهاز Android.
- أي trend تاريخي يبقى محصوراً في سجلات العمليات الموجودة؛ لا يتم إنشاء تاريخ افتراضي أو تخمين نشاط غير مسجل.

**الحالة:** الفلاتر والتجميعات والرسوم الأساسية مضافة واختباراتها ناجحة في CI؛ اختبار الواجهة على الجهاز مؤجل.

## تحديث التنفيذ اللاحق — PRs #32–#38

- PR #32 مزامن وثائق Prompts 1–10 مع التنفيذ.
- PR #33 أغلق فجوتي Prompt 2 البرمجيتين: 401/403/429/5xx وLarge Directory؛ CI [47627157697](https://github.com/SACM871/SAMASSVOD/actions/runs/47627157697) — success.
- PR #34 اختبر Offline Index العربي وعزل الحسابات وحد النتائج؛ CI [47627507278](https://github.com/SACM871/SAMASSVOD/actions/runs/47627507278) — success.
- PR #35 اختبر معاملات inventory الكامل والتدريجي وعزل الحسابات؛ CI [47627867854](https://github.com/SACM871/SAMASSVOD/actions/runs/47627867854) — success.
- PR #36 اختبر تغطية مجموعات SideDrawer والتوطين؛ CI [47628104211](https://github.com/SACM871/SAMASSVOD/actions/runs/47628104211) — success.
- PR #37 منع الحذف الجماعي من إزالة آخر نسخة مفهرسة؛ CI [47628420235](https://github.com/SACM871/SAMASSVOD/actions/runs/47628420235) — success.
- PR #38 اختبر recovery لعمليات قاعدة البيانات بعد إعادة التشغيل وإعادة المحاولة الآمنة؛ CI PR [47628727928](https://github.com/SACM871/SAMASSVOD/actions/runs/47628727928) — success؛ CI main [47629354318](https://github.com/SACM871/SAMASSVOD/actions/runs/47629354318) — success.

## بوابة QA المشتركة

لا يوجد ادعاء باختبار هاتف المستخدم أو OpenList حي في هذه المراجعة. اختبارات الجهاز وOpenList الفعلي ودورة الاستعادة والترقية محفوظة إلى Prompt 17 وفق طلب المالك.


## تحديث مرجع المواصفات — PR #42

استعاد PR #42 النص الكامل المعدّل لمواصفات المالك من Prompt 0 إلى Prompt 17 في `docs/SAMAVOD_NATIVE_ANDROID_PROMPTS_AR.md` (2,107 أسطر و40,222 حرفاً). هذا التحديث توثيقي فقط؛ لا يغيّر نتائج التنفيذ أو الاختبارات المسجلة أعلاه، ولا يرفع أي قسم إلى «مكتمل» دون دليل برمجي. اختبار الهاتف الحقيقي واتصال OpenList الحي ما زالا مؤجلين إلى Prompt 17.


## تحديث حماية المكررات — PR #44 — 2026-12-06

- كان مسار حذف المكررات المحلية من واجهة التأكيد يستدعي `FileOps.delete` مباشرة، متجاوزاً سياسة الاحتفاظ بنسخة. أصبح يمر عبر `DuplicateCleanupPolicy.safeSelection` و`DuplicateCleanupEngine.remove`.
- كان الحذف السحابي يسمح بتحديد كل عناصر المجموعة وحذفها؛ أضيف `CloudDuplicateCleanupPolicy` ليحتفظ بعنصر واحد على الأقل من كل مجموعة.
- قبل أي حذف سحابي، يعاد التحقق من العناصر المحتفظ بها والمحددة عبر OpenList details، مع مقارنة النوع والحجم وHash عند توفره.
- اختيار «النسخ الأقدم» أصبح يستخدم parsed modification timestamps بدلاً من الترتيب النصي؛ أضيف اختبار للطوابع الرقمية التي يفشل فيها الترتيب النصي.
- اختبارات PR #44 تغطي تحديد كل النسخ، تحديد جزء من المجموعة، حماية المجلدات، والاختيار الزمني.
- CI PR [47641482693](https://github.com/SACM871/SAMASSVOD/actions/runs/47641482693) — success؛ 113 Unit Tests وLint وDebug APK.
- لا يوجد اختبار حذف حي على OpenList؛ لذلك تبقى الوظيفة جزئية حتى QA الواقعي في Prompt 17.


CI على main بعد دمج PR #44: [47641945758](https://github.com/SACM871/SAMASSVOD/actions/runs/47641945758) — success؛ Lint و113 Unit Tests وDebug APK وSigned Release APK. لا يوجد اختبار حذف حي على OpenList، ولا يُعد نجاح CI إثباتاً لذلك.
