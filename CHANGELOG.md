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




## 2026-12-09 — Documentation synchronization

- Refreshed active project handoff, execution status, roadmap, architecture, SQLite schema, testing strategy, issue register, and AI task guidance against current main.
- Recorded PR #120 / #121 and CI limitation accurately; no production code, database migration, app identity, or signing configuration changed.
- Added docs/STATUS_HANDOFF_2026-12-09_AR.md.
