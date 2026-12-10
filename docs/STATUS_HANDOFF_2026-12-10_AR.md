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
