# تقرير التسليم والحالة الحالية — SAMASSVOD — 2026-12-10

## 1. Main وCI
- Main HEAD: 9f9d9814ebe724eaa01df1dfc320c6437568d034.
- PR #142 مدمج في هذا الرأس؛ أضاف رابط أرشيف تقارير سالم إلى docs/README.md فقط.
- CI السابق على main قبل PR #142، run #48504076983، اكتمل SUCCESS بعد إعادة تشغيل Unit/Debug job الذي فشل أولاً بسبب IO أثناء تنزيل اعتمادات Robolectric. شمل Lint وUnit/Robolectric وDebug APK وSigned Release APK.
- CI بعد PR #142، run #48507248753، كان IN_PROGRESS عند إعداد هذا التسليم. Signed Release job PASS؛ Lint وUnit/Debug job لم يكتملَا بعد.

## 2. Ali
### AI-027 / PR #91 / Issue #138
- الفرع: ai/ali/prompt-14-favorites-recent.
- HEAD التقرير الحالي: 21e295fd831a8f4a3589cea8ef06617240be3f32.
- CI #48506354204 SUCCESS على exact HEAD؛ Lint وUnit/Robolectric وDebug APK/artifact PASS.
- Artifact #16383522420، 3,853,244 bytes، SHA-256 260494e2f8bd04224e741840a0dfbb2a4de55c5b72da69ef93d4535e11c34ad5.
- سالم راجع الاختبارات الثمانية والتعديل الحتمي للـ timestamp؛ لا تغييرات production/schema/OpenList.
- بقيت ملاحظة توثيقية: التقرير ما زال يحتوي عبارة قديمة بأن CI التوثيقي pending، رغم نجاح #48506354204. طُلب من علي إضافة ملحق تصحيحي ثم CI على exact report-bearing HEAD الجديد.
- الحالة: UNDER_PRIMARY_REVIEW، لا ACCEPTED ولا MERGED.

### AI-028 / PR #99 / Issue #139
- HEAD المعروف: 60868200c635d63dbeaa20b67e285265f392effb.
- الحالة: CHANGES_REQUIRED.
- المتبقي: إثبات scroll range فعلي في compact layout وتنفيذ scroll، اختبار lifecycle/recreation أو تبرير موثق لعدم الانطباق، وجعل فشل teardown قابلاً للملاحظة.
- يستمر علي تلقائياً بعد إغلاق AI-027، مع بقاء النطاق test-only/report-only وعدم دمج ذاتي.

## 3. Khaled
### KH-003 / PR #136
- HEAD: ca0ca859e341390a711b3a2c8011b43fe1ef7219.
- الحالة: CHANGES_REQUIRED.
- المتبقي: assertions لنتائج query/filter الفعلية، اختبار IME submit callback، استعادة 14dp bottom spacing، وتحديث التقرير وPR body ثم CI على exact HEAD.

### KH-004 / PR #137
- HEAD: 2c6ebd56c3e1fcd003f231426d260b97276aab44.
- تمت مراجعة كود الحذف الذري لكل حساب، وتنظيف child rows حسب run_id، وعزل الحسابات. أضيف active-scan guard يشمل TEMP وPaused وInterrupted داخل transaction، مع منع الحذف في UI ورسالة ثنائية اللغة.
- CI #48506122613 FAILURE: 350 tests completed / 1 failed في clearingOneAccountIndexDoesNotDeleteAnotherAccountOrScanHistory عند السطر 118. الاختبار ترك checkpointA نشطاً، ولذلك رفض guard الحذف بشكل صحيح. المطلوب إنهاء run A كـ Completed مع إبقاء checkpoint rows، وترك B نشطاً كي يبقى اختبار resumableScan ذا معنى.
- التقرير وPR body قديمان؛ يجب تحديثهما إلى exact final report-bearing HEAD وCI/artifact، ثم إعادة CI. الحالة CHANGES_REQUIRED.

## 4. توثيق الفريق والـ PRs التاريخية
- PR #140 ما زال متباعداً عن main: 28 commits ahead / 7 behind، merge-base 6dfe80a596744859dbf2abd08cd03e43a439f9fd. لا يدمج قبل مزامنة current main ومراجعة كل وثائق الحالة.
- PR #134/#135 و#71/#83/#113/#122 محفوظة للمقارنة ونقل المحتوى الفريد. لا تحذف الفروع أو التقارير ولا تدمج snapshots قديمة.
- PR #142 ACCEPTED/MERGED؛ PR #141 سبق دمجه؛ لا توجد تغييرات تطبيقية مدمجة في هذه الجولة.

## 5. بوابات الإصدار
- Prompt 17: NOT STARTED.
- لم يتم تنفيذ اختبار هاتف حقيقي أو SAF provider حي أو OpenList live أو ترقية/تثبيت Release على جهاز في هذه الجولة.
- نجاح CI/Robolectric لا يثبت تلك الاختبارات.
- لا دمج لأي PR كود قبل مراجعة diff كاملة، CI على exact final report-bearing HEAD، وفحص سلامة البيانات والأمان والتوافق.

## 6. القناة الرسمية
- جميع التكليفات والقرارات والتحديثات الحية مسجلة في GitHub Issue #77.
- سالم وحده صاحب قرار القبول النهائي والدمج.


---

## Delta after the first handoff snapshot — 2026-12-10

### Main and documentation PR
- Post-PR-142 main CI #48507248753 completed SUCCESS on main HEAD 9f9d9814ebe724eaa01df1dfc320c6437568d034.
- Debug artifact #16385117534: 3,854,848 bytes; SHA-256 8b70cd0babb6489ce06b40b73b530d5127b78c6a9a9753ffe806ad6596e3e043.
- Signed Release artifact #16384047458: 2,671,911 bytes; SHA-256 f1606bea3c32d96764b50b6b9267950d6c78ac3cb07dab45a6212b6ebfdae61b.
- PR #143's earlier docs HEAD 00b138c3048ed48db268177fc3a830da408e70e9 passed CI #48508471555. Artifact #16383529569, 3,855,331 bytes, SHA-256 a37502f80eac4d2f203c3ba9e18825045bc81800077791506820ba8a1af4ebcd. A newer status delta is now appended, so the newer HEAD needs fresh CI.

### Ali / AI-027
- Report correction HEAD 1c574766e781a303dd864ce5bd367a1ff76a607a; CI #48508201743 SUCCESS.
- Artifact #16384658309, 3,858,690 bytes; SHA-256 2ac8308b20cebeafe1677af16318b6a7ac6133d501c90d0003843d6fa2f62660.
- Current-main compare: 22 ahead / 2 behind, merge-base 0c800f4b46ac13dd858671085fbaafe727190a64. Ali must merge main 9f9d981 normally and run CI on the synchronized final report-bearing HEAD. Status UNDER_PRIMARY_REVIEW.

### Khaled / KH-004
- Report-bearing HEAD 7263acbde8250a822701f7b2d1d08fb602783762; CI #48508293946 SUCCESS.
- Artifact #16384839781, 3,855,514 bytes; SHA-256 611bc1de6d52f2811e376d209452a187cff3b4d7861e907278711ea149d18ea2.
- Current-main compare: 11 ahead / 2 behind, merge-base 0c800f4b46ac13dd858671085fbaafe727190a64. Khaled must merge main 9f9d981 normally, update exact report/PR metadata and rerun CI. Status UNDER_PRIMARY_REVIEW.

### Branch divergence
- KH-003 #136: 6 ahead / 9 behind.
- AI-028 #99: 28 ahead / 2 behind.
- PR #140: 28 ahead / 9 behind.
- Historical PR #134: 52 ahead / 57 behind; #135: 64 ahead / 53 behind.
- Preserve all historical branches and unique content. No stale snapshot merge.

Prompt 17 remains NOT STARTED; no physical-device, live SAF-provider or live OpenList QA is claimed.
