# سجل التغييرات — SAMAVOD

يتبع هذا الملف تنسيقاً قريباً من Keep a Changelog. يسجل التغييرات التي أصبحت جزءاً من خط التطوير المعتمد؛ لا تُسجل طلبات السحب المفتوحة على أنها إصدارات أو ميزات مدمجة.

## [Unreleased]

### Added
- إضافة فهرس توثيق موحد ووثائق البنية المعمارية وقاعدة البيانات وOpenList والأمن والاختبارات والتطوير.
- إضافة سجل تغييرات منظم للمراحل التالية.
- إضافة محرك قواعد تنظيم الملفات مع شروط قابلة للتحقق وترتيب أولوية ومعاينة قبل التنفيذ.
- إضافة سياسة preflight مستقلة لتعارضات الوجهة والأسماء المكررة، وتسجيل نتيجة كل عنصر من عناصر العمليات الجماعية.
- إضافة حفظ واستعادة نتائج عناصر قواعد التنظيم في النسخ الاحتياطي.

### Changed
- توصيل إلغاء OperationQueue بطلبات OpenList النشطة في عمليات النقل same-server وcross-server.
- عرض جميع مسارات المعاينة والتعارضات بدلاً من الاقتصار على أول 30 عنصراً.

### Fixed
- منع تكرار معاينات/تأكيدات القاعدة نفسها، وإيقاف طلب OpenList الجاري عند إلغاء المعاينة.
- منع حذف المصدر في Move إذا أُلغي النقل قبل مرحلة حذف المصدر.
- استعادة automation_rule_item_results بعد استعادة Backup snapshot.
- إيقاف تنظيف stale SAF index عند فشل المسح أو إلغائه، ومعاملة null cursor كفشل صريح.

### Security
- تُسجل هنا التغييرات الأمنية بعد دمجها.

## [3.3] — 2026-12-06

### Baseline
- توثيق خط الأساس المعروف للتطبيق عند versionName 3.3 وversionCode 8.
- الحد الأدنى Android API 26، وcompileSdk/targetSdk 36.
- يحتوي خط الأساس على فهرسة محلية وسحابية، حسابات OpenList، إدارة عمليات الملفات، المفضلة والحديث، التحليلات، النسخ الاحتياطي الكامل والتزايدي، وسياسات المكررات والتنظيم بحسب حالة الكود والمواصفات.

### Notes
- هذا أول سجل تغييرات منظم في المستودع، وليس إعادة بناء كاملة لكل تاريخ commits السابقة.
- راجع PROJECT_EXECUTION_STATUS.md وسجل PRs التاريخي لمعرفة تفاصيل التطوير السابقة.
- PRs المفتوحة لا تُدرج في سجل إصدار 3.3 حتى تدمج وتتحقق.




## 2026-12-09 — Current-main verification

- PR #125 merged the AI-017 File Manager presentation edge test slice; it does not close Prompt 2 in full.
- main is at `6860614ff9e7e2fda201aa5d4310609c935e4375`; CI [48263147169](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48263147169) passed Lint, Unit/Robolectric, Debug APK, and Signed Release APK.
- AI-018 / PR #124 and AI-019 / PR #127 remain open and are not release entries. Do not describe their code as merged until reviewed and merged.


## 2026-12-09 — تصحيح حالة الدمج والتوثيق

- **AI-019 / Prompt 8 / PR #127:** مدمج في `main` بالـ merge commit `6dfe80a596744859dbf2abd08cd03e43a439f9fd`. CI بعد الدمج [#48350627529](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48350627529) SUCCESS، وشمل Android Lint وUnit/Robolectric وDebug APK وSigned Release APK ورفع artifacts.
- هذا التصحيح يحل محل الملاحظة التاريخية أسفل الملف التي قالت إن PR #127 ما زال مفتوحاً؛ احتُفظ بالملاحظة القديمة كسجل زمني ولم تعد تصف الحالة الحالية.
- لم تُسجل PR #91 أو #99 أو #136 أو #140 كميزات مدمجة؛ كلها كانت مفتوحة وقت إعداد هذا التصحيح.
- تحديث سياسة استمرار المنفذين وتحديث سجل المشاكل بعد كل دمج موثق في PR التوثيق #140، ولا يعد ذلك دمجاً بحد ذاته حتى ينجح CI ويُراجع PR.
