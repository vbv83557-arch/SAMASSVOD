# سجل التغييرات — SAMAVOD

يتبع هذا الملف تنسيقاً قريباً من Keep a Changelog. يسجل التغييرات التي أصبحت جزءاً من خط التطوير المعتمد؛ لا تُسجل طلبات السحب المفتوحة على أنها إصدارات أو ميزات مدمجة.

## [غير مُصدر]

### أُضيف (Added)
- مركز تعليمات مكتمل التغطية: 8 مواضيع ثنائية اللغة جديدة (22 دليلًا) مع اختبارات اكتمال (PR #225).
- مخطط إعادة تسمية متسلسلة لقواعد تعارض النقل (PR #226) — طبقة تخطيط، ربط التنفيذ لاحق.
- سجل QA موحد لـPrompt 17: 31 بندًا حيًا بحالة `NOT_RUN` (PR #227).
- سياسة مكتبة وسائط: بحث/فرز حلقات عربي/إنجليزي وسياسة thumbnails آمنة (PR #228) — ربط الواجهة لاحق.
- سياسة/تخزين إعدادات Prompt 16 موصولة بـCache/Notifications/Sorter/Backup (PR #229) — واجهة المفاتيح لاحقة.
- جدول مطابقة checklist وحسم التقدم 97/139، وتسليم حالة حالي (PR #231).
- تصحيح التوثيق التقني: SQLite 21 والنسخ الاحتياطي والتوقيع و`gradlew` (PR #232).
- ترجمة عناوين التوثيق إلى العربية ومصفوفة Prompt 17 الموحدة بحالة `NOT_RUN` (PR #233، شريحة التوثيق 3؛ التوثيق 3/3 مكتمل).
- إصلاحات SAH-006 المؤقتة المدموجة (PR #205) ومراجعة دفعة ماهر (PR #230).
- بوابة توقيع CI إلزامية مع التحقق من APK الموقّع بـ`apksigner` (PR #239).
- Gradle wrapper 9.9.3 (`gradlew` و`gradle-wrapper.jar`) (PR #240)؛ أول تشغيل شبكي له ما زال `NOT_RUN`.

### الأمان (Security)
- تحصين `SecureStore` بربط AAD واختباراته (PR #234).
- مفاتيح token بـSHA-256 مع ترحيل المفاتيح القديمة (PR #235)، وإصلاح قيمة `tokenKey` المحسوبة بدل النص الحرفي (PR #236).
- تصفير `sources.token` وترقية قاعدة البيانات إلى schema 22 (PR #237).
- تنزيل SAF عبر ملف مؤقت قبل الكتابة إلى الوجهة (PR #238).
- استثناء بيانات التطبيق من النسخ الاحتياطي للنظام ونقل النسخ الداخلية إلى `noBackupFilesDir` (PR #241).
- حجب أوسع للأسرار في السجلات وتوسيع `.gitignore` (PR #242).
- حد أقصى 16MB لحجم استجابة API (PR #243).

### غُيّر (Changed)
- الحوكمة الحالية: ماهر مراجع بالإنابة أثناء غياب سالم؛ أُزيل `SACM871` من المتعاونين بتاريخ 2026-12-16 وصار `Required approvals` صفرًا مع بقاء فحوصات exact-head CI/CodeQL والدمج المتسلسل وفحوصات ما بعد الدمج.
- تعديل `MainActivity` لماهر وحده بشرائح صغيرة مختبرة؛ بقية الوكلاء يقرأون ويراجعون ويبلغون فقط.
- إغلاق البند 14 (Android Lint) بمعيار المعالجة حسب الأثر: تقرير حديث 0 أخطاء و44 تحذيرًا مصنفة، فصار العدّ الرسمي 98/139 (70.5%) والمتبقي 41 وفق جدول المطابقة، وحُذفت الصيغة السابقة للعدّ من الوثائق المتداولة؛ البندان 13 و15 مفتوحان.

### أُضيف
- إضافة فهرس توثيق موحد ووثائق البنية المعمارية وقاعدة البيانات وOpenList والأمن والاختبارات والتطوير.
- إضافة سجل تغييرات منظم للمراحل التالية.
- إضافة محرك قواعد تنظيم الملفات مع شروط قابلة للتحقق وترتيب أولوية ومعاينة قبل التنفيذ.
- إضافة سياسة preflight مستقلة لتعارضات الوجهة والأسماء المكررة، وتسجيل نتيجة كل عنصر من عناصر العمليات الجماعية.
- إضافة حفظ واستعادة نتائج عناصر قواعد التنظيم في النسخ الاحتياطي.

### ما تغيّر
- توصيل إلغاء OperationQueue بطلبات OpenList النشطة في عمليات النقل same-server وcross-server.
- عرض جميع مسارات المعاينة والتعارضات بدلاً من الاقتصار على أول 30 عنصراً.

### تم الإصلاح
- منع تكرار معاينات/تأكيدات القاعدة نفسها، وإيقاف طلب OpenList الجاري عند إلغاء المعاينة.
- منع حذف المصدر في Move إذا أُلغي النقل قبل مرحلة حذف المصدر.
- استعادة automation_rule_item_results بعد استعادة Backup snapshot.
- إيقاف تنظيف stale SAF index عند فشل المسح أو إلغائه، ومعاملة null cursor كفشل صريح.

### الأمان
- التغييرات الأمنية المدمجة مسجلة في قسم «الأمان (Security)» أعلاه ضمن «غير مُصدر».
- أُغلقت بوابات جاهزية الإصدار التالية: فحص الأسرار كامل التاريخ منجز دون سر حقيقي مكشوف، و`LICENSE` كل الحقوق محفوظة مدموج (#407)، و`SECURITY.md` و`.github/CODEOWNERS` مدموجان (#408)، وCircleCI غير معتمد بقرار سابق فلا `.circleci/config.yml`؛ وبنود Prompt 17 الحية كلها `NOT_RUN`.

## [3.3] — 2026-12-06

### خط الأساس
- توثيق خط الأساس المعروف للتطبيق عند versionName 3.3 وversionCode 8.
- الحد الأدنى Android API 26، وcompileSdk/targetSdk 36.
- يحتوي خط الأساس على فهرسة محلية وسحابية، حسابات OpenList، إدارة عمليات الملفات، المفضلة والحديث، التحليلات، النسخ الاحتياطي الكامل والتزايدي، وسياسات المكررات والتنظيم بحسب حالة الكود والمواصفات.

### ملاحظات
- هذا أول سجل تغييرات منظم في المستودع، وليس إعادة بناء كاملة لكل تاريخ commits السابقة.
- راجع PROJECT_EXECUTION_STATUS.md وسجل PRs التاريخي لمعرفة تفاصيل التطوير السابقة.
- PRs المفتوحة لا تُدرج في سجل إصدار 3.3 حتى تدمج وتتحقق.




## 2026-12-09 — التحقق من main الحالي

- PR #125 merged the AI-017 File Manager presentation edge test slice; it does not close Prompt 2 in full.
- main is at `6860614ff9e7e2fda201aa5d4310609c935e4375`; CI [48263147169](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48263147169) passed Lint, Unit/Robolectric, Debug APK, and Signed Release APK.
- AI-018 / PR #124 and AI-019 / PR #127 remain open and are not release entries. Do not describe their code as merged until reviewed and merged.

## 2026-12-10 — KH-004 حذف الفهرس دون اتصال

- Merged KH-004 / PR #137 at af8588652b978bac1f13c7e2c2750d7350774871 after independent review.
- Added account-scoped transactional cleanup for remote inventory, scan staging, fingerprints, temporary scan rows, scan history, and checkpoint child rows.
- Deletion is blocked for unfinished Running/Paused/Interrupted scans, including TEMP; the transaction rechecks active state before deleting.
- Main CI #48521640724 passed Android Lint, Unit/Robolectric, Debug APK, and Signed Release APK. Debug artifact #16391998792; Release artifact #16392361648.
- No live-device, SAF-provider, or OpenList-server QA is claimed.


## [غير مُصدَر] — 2026-12-10

- Reassigned Prompts 1–5 into ten bounded, non-overlapping task packages across Khaled, Ali and Salem.
- Preserved already-started tasks and historical branches/PRs; paused unstarted legacy queues without deleting records.
- Defined Prompt 17 as final QA/verification only; automated CI quality gates remain mandatory for every implementation PR.


## تصحيح حالة AI-023 بعد الدمج — 2026-12-10

- PR #149 / AI-023 قُبل كتقرير تسوية فقط بعد مراجعة سالم ودمج بدمج عادي عند `6595b5e314e8abb80e4876390168b1b0b54f28ad`.
- Exact-head CI #48546343962 SUCCESS على `273f3c5bae6b56d8c859df06e09fa1a581ab9789`؛ Debug artifact #16405244872 (3,878,952 bytes). Signed Release SKIPPED في PR workflow.
- لا تغييرات تطبيقية في #149. تبقى فجوتا KH-010 فقط ضمن ملكية خالد: UI Add Favorite للملف/المجلد، وRecent row metadata assertions للـlabel/kind/account/path/opened timestamp.
- AI-023 لم يعد مهمة نشطة؛ لا يبدأ AI-029 قبل إغلاق KH-003/#136 وKH-005/#146 ومراجعة توثيقات سالم PR #151، ثم بوابة Prompt 1.
- آخر main بعد الدمج: `6595b5e314e8abb80e4876390168b1b0b54f28ad`؛ يجب إعادة التحقق من CI على هذا SHA قبل تسجيل main post-merge PASS.


## التحقق من main — 2026-12-10

- Main `6595b5e314e8abb80e4876390168b1b0b54f28ad` passed CI #48548706061: scope guard, Lint, Unit/Robolectric, Debug APK and Signed Release APK.
- Debug artifact #16407102470 (3,875,845 bytes); Release artifact #16406142302 (2,673,193 bytes).
- Physical-device and live SAF/OpenList QA remain deferred to Prompt 17.
