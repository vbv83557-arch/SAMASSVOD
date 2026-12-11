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


## [Unreleased] — 2026-12-10

- Reassigned Prompts 1–5 into ten bounded, non-overlapping task packages across Khaled, Ali and Salem.
- Preserved already-started tasks and historical branches/PRs; paused unstarted legacy queues without deleting records.
- Defined Prompt 17 as final QA/verification only; automated CI quality gates remain mandatory for every implementation PR.


## تصحيح حالة AI-023 بعد الدمج — 2026-12-10

- PR #149 / AI-023 قُبل كتقرير تسوية فقط بعد مراجعة سالم ودمج بدمج عادي عند `6595b5e314e8abb80e4876390168b1b0b54f28ad`.
- Exact-head CI #48546343962 SUCCESS على `273f3c5bae6b56d8c859df06e09fa1a581ab9789`؛ Debug artifact #16405244872 (3,878,952 bytes). Signed Release SKIPPED في PR workflow.
- لا تغييرات تطبيقية في #149. تبقى فجوتا KH-010 فقط ضمن ملكية خالد: UI Add Favorite للملف/المجلد، وRecent row metadata assertions للـlabel/kind/account/path/opened timestamp.
- AI-023 لم يعد مهمة نشطة؛ لا يبدأ AI-029 قبل إغلاق KH-003/#136 وKH-005/#146 ومراجعة توثيقات سالم PR #151، ثم بوابة Prompt 1.
- آخر main بعد الدمج: `6595b5e314e8abb80e4876390168b1b0b54f28ad`؛ يجب إعادة التحقق من CI على هذا SHA قبل تسجيل main post-merge PASS.


## Main verification — 2026-12-10

- Main `6595b5e314e8abb80e4876390168b1b0b54f28ad` passed CI #48548706061: scope guard, Lint, Unit/Robolectric, Debug APK and Signed Release APK.
- Debug artifact #16407102470 (3,875,845 bytes); Release artifact #16406142302 (2,673,193 bytes).
- Physical-device and live SAF/OpenList QA remain deferred to Prompt 17.


## [Unreleased] — 2026-12-11

### Added
- دمج مكوّن File Manager UI presentation/renderer مستقل عبر PR #159؛ يشمل حالات العرض والبحث والفرز والتحديد وواجهات callbacks. المكوّن غير مربوط بعد بواجهة الإنتاج، والتكامل ينتظر KH-014 وseam معتمدة.

### Verification
- PR #159 merged at `517b0ed728014fe754e48c53efd85c2adda0bb53` بعد CI #1134 / run `48737199045` SUCCESS على exact pre-merge HEAD `0f3d7f003843ffbae82eac81a5d5dc98762937a3`.
- Main post-merge CI run `48742113144` كان IN_PROGRESS عند آخر تحديث؛ لا يسجل PASS حتى اكتماله.


## [Unreleased] — 2026-12-11 (متابعة)

### Added
- دمج AI-031 / PR #161: ثمانية اختبارات Robolectric مستقلة لـOperations Center (عرض التقدم والحالات، RTL، وعمليتا cancel/retry عبر queue). القبول اختبار-only؛ لا يعلن اكتمال Prompt 4 أو تكامل KH-016.

### Verification
- PR #161 exact-head CI #1158 / run `48750083081` SUCCESS على `9dbddc2d9c882549fffcd4dff77e946ad6432e10`.
- Main merge SHA `fb6b6756399bdef864a46080d22e61e81a2d6d9f` اجتاز CI #1184 / run `48753877228` بما في ذلك Signed Release.

## [Unreleased] — تحديث 2026-12-11 بعد دمج AI-031

### Added
- دمج AI-031 / PR #161 كاختبارات Robolectric مستقلة لمركز العمليات؛ لا تغيير إنتاجي ولا إغلاق Prompt 4.

### Verification
- Main `fb6b6756399bdef864a46080d22e61e81a2d6d9f` post-merge CI run `48753877228`: SUCCESS.
- KH-013 وAI-029 وSA-002 ما زالت بواباتها الفردية مفتوحة كما هو مفصل في handoff؛ لا قبول أو دمج لمجرد نجاح CI على رأس سابق.

## Project execution status — 2026-12-11

- KH-013 Dashboard data contract merged into main (PR #155); production integration remains pending.
- AI-029 remains CHANGES_REQUIRED despite successful CI because UI ownership and metric semantics are not yet correct.
- SA-002 received an additional cloud cancellation-propagation fix and regression test; exact-head CI pending.
- Main SHA: `6e070508a82e29e970ce4ff3181ba72a1c2f9656` (CI `48760239304` SUCCESS).

## Operational handoff update — 2026-12-11

- KH-013 merged as contract only; AI-029 and SA-002 remain under review with exact-head CI states recorded below.
- KH-014 audit accepted; implementation waits for SA-002 merge to avoid MainActivity overlap.
- SA-002 cloud deletion now checkpoints after snapshot verification and immediately before delete; 26 targeted tests.

## Latest verified operational handoff — 2026-12-11

- Main `6e070508a82e29e970ce4ff3181ba72a1c2f9656`; Main CI `48760239304` SUCCESS.
- KH-013 / PR #155 MERGED (DashboardData contract only).
- AI-029 / PR #156 HEAD `ab7c7121a4f341ed7653c16300dbd28fdddf4f61`; exact-head CI `48768724423` IN_PROGRESS after enum and assertNull import corrections. Earlier failures #1247/#1259 belong to predecessors.
- SA-002 / PR #162 code HEAD `b0752e5b2ff14ee3f798ed3a189562d1472faa49`; CI `48768247193` SUCCESS, artifact #16515670278 (3,944,123 bytes). 26 tests. Report-bearing HEAD `5a4fa53ea848c7f5f89ea8c42f6b2972d3e5e2d3`; exact-head CI `48769091001` IN_PROGRESS.
- KH-014 audit accepted; implementation waits for SA-002 merge due MainActivity ownership. Findings: refresh stale-cache fallback, pagination no-progress, missing host navigation integration tests.
- KH-015/KH-016/KH-017 and Prompt 17 NOT_STARTED. Live SAF/OpenList/device/playback/install/restore NOT_RUN/DEFERRED.
