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

## 2026-12-10 — KH-004 Offline Index deletion

- Merged KH-004 / PR #137 at af8588652b978bac1f13c7e2c2750d7350774871 after independent review.
- Added account-scoped transactional cleanup for remote inventory, scan staging, fingerprints, temporary scan rows, scan history, and checkpoint child rows.
- Deletion is blocked for unfinished Running/Paused/Interrupted scans, including TEMP; the transaction rechecks active state before deleting.
- Main CI #48521640724 passed Android Lint, Unit/Robolectric, Debug APK, and Signed Release APK. Debug artifact #16391998792; Release artifact #16392361648.
- No live-device, SAF-provider, or OpenList-server QA is claimed.

## 2026-12-10 — Post-merge documentation reconciliation

- Merged Salem documentation PR #143 at 3613e524bb9fc75a39d989f581ad8a15e7880df0.
- 21 documentation/instruction files, 2,060 additions, 0 deletions; no application source or schema changes.
- Main CI #48526302431 SUCCESS on the merge SHA, including Lint, Unit/Robolectric, Debug APK and Signed Release APK.
- Debug artifact #16398435246; Release artifact #16395481596.

---

## Testing coverage update — 2026-12-10
- Merged regression-test slices: AI-021/#145 (Analytics accuracy/lifecycle), AI-027/#91 (Favorites/Recent database behavior), AI-028/#99 (Dashboard/More UI and Activity recreation), and AI-022/#147 (account-comparison isolation/unknown states). These merges add tests/reports only; they do not change production behavior or DB schema.
- Main CI #48536320448 passed on `43cd331e2ebbc9623bee20d01f958f6a92824cc1`, including Lint, Unit/Robolectric, Debug APK and Signed Release APK.

---

## Documentation status correction — 2026-12-10
- AI-019 post-merge report correction (PR #144) merged at `457de715207c760617cf7ee84ca19a62804aaa6e`; documentation only, no application behavior or schema changes.
- Main CI #48538432883 was running after this documentation merge at the time of this entry.

---

## Integration verification — 2026-12-10
- Main after AI-019 report correction PR #144: `457de715207c760617cf7ee84ca19a62804aaa6e`.
- CI #48538432883 SUCCESS: Lint, Unit/Robolectric, Debug APK and Signed Release APK; Debug #16401643294, Release #16401652690.
- PR #144 changed only Ali's historical report; no application behavior/schema change.


## [Unreleased] — 2026-12-10

- Reassigned Prompts 1–5 into ten bounded tasks across Khaled, Ali and Salem.
- Preserved active work and paused unstarted legacy queues without deleting historical records.
- Defined Prompt 17 as final QA/verification only; automated CI remains required for each implementation PR.
