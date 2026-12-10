# SAMAVOD — استراتيجية الاختبار وتغطية الميزات

- **مرجع اللقطة:** main عند commit ‏2e6d7a9b6c32a5b89d7a0800206fce2c97336222.
- **الجرد:** 42 ملف اختبار Kotlin في app/src/test، ولا يوجد مجلد app/src/androidTest في اللقطة المرجعية.
- **الهدف:** تحديد ما الذي تثبته الاختبارات الحالية وما الذي لا تثبته، وربط كل ميزة بمستوى تحقق واضح.

## 1. مستويات الاختبار

| المستوى | ما يثبته | أمثلة |
|---|---|---|
| Unit | صحة سياسة أو دالة معزولة | الفرز، الحساب، parsing، الحماية |
| Robolectric | أجزاء من سلوك Android ضمن JVM ومحاكاة بيئة Android | بعض سلوك الواجهة/قاعدة البيانات |
| Integration | تفاعل أكثر من طبقة معاً | Repository + DB، Backup + Restore |
| UI / Instrumentation | تفاعل واجهة حقيقي على Android | التنقل، الحوارات، RTL، SAF |
| Device QA | التطبيق المثبت على جهاز فعلي | التخزين، الإشعارات، دورة الحياة، الأداء |
| Live OpenList QA | اتصال بخادم OpenList حقيقي | المصادقة والرفع والتنزيل والحذف والفهرسة |

لا تساوِ بين هذه المستويات. CI الحالي يشغّل Lint واختبارات الوحدة وبناء Debug؛ ولا ينفذ تلقائياً اختبار هاتف المستخدم أو خادم OpenList حي.

## 2. ما الموجود في اللقطة المرجعية

تحتوي app/src/test على 37 ملف Test.kt. تغطي مجموعات مهمة، منها:
- الحسابات ونطاق المقارنة وسلامة الحساب.
- تصنيف أخطاء الاتصال وأمان النقل والتحويلات.
- تنقيح السجلات.
- النسخ الاحتياطي الكامل والتزايدي والانحدارات.
- سياسات تنظيف المكررات.
- OperationQueue ونطاق الحسابات.
- محرك قواعد التنظيم.
- الفرز والصفحات والقوائم والبحث.
- الفهرسة السحابية وترحيل SQLite.
- التنقل وبعض سياسات العرض.

لا يعني عدد ملفات الاختبار أن كل ميزة مغطاة بالكامل؛ راجع كل اختبار وassertions الخاصة به قبل إعلان التغطية.

## 3. مصفوفة التغطية المطلوبة

| المجال | Unit / Robolectric | Integration | UI / Device | OpenList حي |
|---|---|---|---|---|
| الحسابات والمصادقة | موجود جزئياً | مطلوب | مطلوب | مطلوب |
| عرض الملفات والتنقل | موجود جزئياً | مطلوب | مطلوب | مطلوب |
| الرفع والتنزيل والإلغاء | موجود جزئياً؛ راجع PR #58 المفتوح | مطلوب | مطلوب | مطلوب |
| عمليات النسخ والنقل والحذف | موجود جزئياً | مطلوب | مطلوب | مطلوب |
| طابور العمليات والاستعادة | موجود | توسيع مطلوب | مطلوب | مطلوب |
| الفحص المحلي SAF | موجود جزئياً | مطلوب | مطلوب | لا ينطبق |
| الفهرسة السحابية | موجود جزئياً | مطلوب | مطلوب | مطلوب |
| المكررات والتنظيف | موجود | مطلوب | مطلوب | مطلوب |
| النسخ الاحتياطي والاستعادة | موجود | توسيع مطلوب | مطلوب | حسب البيانات السحابية |
| التحليلات | موجود | مطلوب | مطلوب | مطلوب للتحقق من البيانات |
| القواعد والتنظيم | محرك القواعد موجود | مطلوب | واجهة الإدارة مطلوبة | مطلوب |
| اللغة وRTL وإمكانية الوصول | اختبارات سياسة/تنقل جزئية | مطلوب | مطلوب | لا ينطبق |
| الأداء والمجلدات الكبيرة | اختبارات سياسات جزئية | مطلوب | مطلوب | مطلوب |

حالة كل خانة تقديرية بحسب جرد ملفات الاختبار؛ يجب ربطها باختبار محدد عند إغلاق بند من القائمة الرئيسية.

## 4. CI الحالي

ملف .github/workflows/android-ci.yml ينفذ:
1. فحص عدم وجود تكامل AppMama غير مرغوب في app/src/main.
2. إعداد JDK 21.
3. تثبيت Android platform 36 وBuild Tools 36.0.0.
4. إعداد Gradle 9.9.3.
5. تشغيل gradle lintDebug.
6. تشغيل gradle testDebugUnitTest assembleDebug --continue.
7. رفع APK Debug وتقارير الاختبار وLint كـ artifacts لمدة 30 يوماً.

هناك job منفصل لبناء Signed Release APK على push إلى main أو تشغيل workflow_dispatch على main، ويُتخطى بناء التوقيع إذا لم تكن أسرار التوقيع متاحة.

طلبات السحب لا تثبت نجاح Release signing لأن job الإصدار مقيّد بأحداث main.

## 5. قواعد كتابة الاختبارات

- اجعل الاختبار يثبت سلوكاً واحداً محدداً، وسمّه باسم يصف الشرط والنتيجة.
- اختبر النجاح والفشل والإلغاء والمدخلات الناقصة والحالات الحدية.
- اختبر عزل الحسابات، ولا تكتفِ باختبار حساب واحد.
- اختبر الاستعادة بعد إعادة فتح قاعدة البيانات وعند فشل خطوة وسط العملية.
- استخدم بيانات ومسارات وحسابات وهمية.
- لا تستخدم خادم OpenList إنتاجياً في الاختبارات الآلية.
- لا تكتب اختباراً يتجاوز الفشل أو يحول الخطأ إلى نجاح.
- لا تعدّل assertion فقط لجعل CI أخضر دون تفسير سبب تغير السلوك.

## 6. بوابة QA اليدوي

استخدم ANDROID_DEVICE_QA_CHECKLIST_AR.md وسجل:
- طراز الجهاز وإصدار Android.
- رقم إصدار التطبيق وversionCode.
- SHA-256 للـ APK وشهادة التوقيع.
- إصدار OpenList وإعدادات الخادم دون أسرار.
- خطوات إعادة الإنتاج.
- النتيجة المتوقعة والفعلية.
- سجلات منقحة أو تسجيل شاشة عند الحاجة.
- Pass / Fail / Blocked / Not Run لكل بند.

## 7. شروط إغلاق ميزة

لا تغلق ميزة لمجرد أن:
- الشاشة تظهر.
- الدالة موجودة.
- الاختبار لا يرمي استثناء.
- CI نجح في بناء Debug.

الإغلاق يحتاج: مطابقة المواصفة، اختبار آلي مناسب، معالجة حالات الفشل، اختبار واجهة/جهاز عند انطباقه، واختبار OpenList حي للوظائف السحابية، مع دليل قابل للمراجعة.


## تحديث التغطية بعد دمج Prompt 12 — 2026-12-06

- **ملفات الاختبار الحالية:** 42 ملف Kotlin في `app/src/test` بعد دمج PR #72؛ لا يزال `app/src/androidTest` غير موجود.
- **CI PR #72:** [47688011855](https://github.com/SACM871/SAMASSVOD/actions/runs/47688011855) — success في Android Lint وUnit Tests وDebug APK.
- اختبارات جديدة:
  - `RulePreviewExecutionTest`: منع تكرار المعاينة، cancellation checkpoints، وعدم اقتطاع المسارات والتعارضات.
  - `BulkTransferPreflightPolicyTest`: أسماء موجودة بالوجهة، duplicate names، والحالات الفريدة.
  - `CrossAccountTransferTest`: نجاح عنصر، فشل شبكة لعنصر تالٍ، وتسجيل Not attempted لبقية العناصر.
- اختبارات موسعة:
  - `ConnectionCancellationTest`: إلغاء HTTP download وupload وmutation نشطة.
  - `ScanDatabaseMigrationTest`: ترحيل schema20 واستعادة نتائج عناصر قواعد التنظيم.
  - `OrganizationRuleEngineTest`: حالة لا توجد نتائج مطابقة.
- **CI main بعد الدمج:** [47688559498](https://github.com/SACM871/SAMASSVOD/actions/runs/47688559498) — success في Unit Tests وDebug APK وSigned Release APK.
- CI لا يثبت سلوك dialogs وRTL وSAF providers أو OpenList حي؛ تبقى هذه ضمن UI/Device/Live OpenList QA في Prompt 17.



## تحديث استراتيجية الاختبار بعد PR #125 — 2026-12-09

- مرجع main: `6860614ff9e7e2fda201aa5d4310609c935e4375`.
- PR #125 أضاف `RemoteListingPresentationEdgeTest.kt`، وهو test-only: empty directory، حدود large-directory، رسائل العدد ar/en، والتمييز بين 401/403.
- CI main [48263147169](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48263147169) SUCCESS، ويشمل Lint وUnit/Robolectric وDebug APK وSigned Release APK.
- اختبارات AI-018 الجديدة في PR #124 ليست ضمن main؛ CI الخاص بها يثبت فقط exact PR HEAD ولا يحولها إلى تغطية مدمجة.
- Unit/Robolectric لا يثبت SAF provider حقيقياً أو OpenList live أو UI على جهاز؛ تبقى هذه ضمن Prompt 17.



### تصحيح عدد ملفات الاختبار — 2026-12-09

- رقم 66 ملف اختبار Kotlin يعود إلى لقطة ما قبل دمج PR #125.
- أضاف PR #125 ملف `RemoteListingPresentationEdgeTest.kt` إلى main؛ لذلك أصبح العدد **67 ملف اختبار Kotlin** تحت `app/src/test` في لقطة main عند `6860614ff9e7e2fda201aa5d4310609c935e4375`. مقارنة Git بين e550 و686 أظهرت إضافة ملف اختبار واحد فقط، دون ملفات اختبار أخرى في الفترة.
- لا تدخل ملفات اختبارات PR #124 أو #127 في هذا العدد لأنها ما زالت على فروع مفتوحة ولم تُدمج في main.

## أحدث الحالة التشغيلية بعد دمج KH-004 — 2026-12-10

### main والدمج
- main الحالي: af8588652b978bac1f13c7e2c2750d7350774871.
- KH-004 / PR #137: ACCEPTED وMERGED في af8588652b978bac1f13c7e2c2750d7350774871 بعد مراجعة سالم المستقلة. أضاف حذفاً ذرياً لفهرس الحساب وسجلات الفحص مع منع الحذف أثناء Running/Paused/Interrupted، بما في ذلك TEMP.
- Main CI #48521640724 SUCCESS على exact merge SHA؛ Android Lint وUnit/Robolectric وDebug APK وSigned Release APK PASS. Debug artifact #16391998792 (3,854,429 bytes)، Release artifact #16392361648 (2,673,198 bytes).

### المهام النشطة
- KH-003 / PR #136: HEAD 8fa5d7a9dce77957d76e415ed5091c603faac568؛ CI #48519779227 SUCCESS، artifact #16390799479. المراجعة البرمجية الأولية إيجابية: query/filter results وIME submit once و14dp spacing وRTL/LTR. الفرع ما زال قديماً بالنسبة إلى main الجديد؛ خالد مطالب بدمج main af858865 بدمج عادي، والحفاظ على تغييرات KH-004 في MainActivity، ثم تحديث التقرير وتشغيل CI على الرأس النهائي. الحالة UNDER_PRIMARY_REVIEW.
- KH-005 / PR #146: تحليل Prompt 9 فقط، HEAD 7d3df41289bae18187e1689db1e31ee9264d8c1c؛ CI #48521623851 SUCCESS، artifact #16393421050 (3,851,483 bytes). التقرير يحدد فجوات thumbnail rendering وبحث/فرز حلقات المسلسل ودلالة modified مقابل addedAt واختبارات التشغيل. يجب تحديث التحليل بعد main الجديد. لا كود ولا ملكية MainActivity مفوضة.
- AI-021 / PR #145: HEAD 12b5974355953f145c73a0add34d52114cc2b1b2؛ CI #48521120535 SUCCESS، artifact #16392965933 (3,854,475 bytes). مراجعة اختبارات Analytics/lifecycle إيجابية مبدئياً؛ يلزم مزامنة الفرع مع main الجديد ثم CI نهائي.
- AI-027 / PR #91: HEAD c1498de00f904e724986fc0d683385e6f3575a67؛ CI #48521133747 SUCCESS، artifact #16391701983 (3,855,526 bytes). مراجعة اختبارات Favorites/Recent DB إيجابية مبدئياً؛ يلزم مزامنة main ثم CI نهائي.
- AI-028 / PR #99: HEAD b234d71668f8548fe644a30780648f66f94beacd؛ CI #48521142286 SUCCESS، artifact #16393210586 (3,870,957 bytes). الاختبارات تشمل compact scrolling/footer وpause/resume وActivity recreation؛ المراجعة إيجابية مبدئياً؛ يلزم مزامنة main ثم CI نهائي.
- AI-019 report correction / PR #144: تقرير ما بعد دمج AI-019/PR #127، HEAD d2168872d46fc03348855951d3a8065e1a2047df، CI #48511023694 SUCCESS، artifact #16387206167. PR توثيقي فقط، Draft/Open، محفوظ للمراجعة.

### بوابات وتعارضات
- لا قبول نهائي لـKH-003 أو AI-021/027/028 حتى مزامنة current main وCI على exact final HEAD ومراجعة سالم.
- KH-003 وKH-005 لا يملكان حالياً حق تعديل MainActivity بالتوازي؛ لا يبدأ تنفيذ KH-005 حتى تثبيت ملكية الملفات بقرار سالم.
- Prompt 9 ما زال مفتوحاً: Grid موجود، لكن thumbnails المتاحة لا تُعرض؛ تفاصيل المسلسل لا توفر بحثاً/فرزاً داخلياً؛ addedAt غير موجود في نموذج البيانات؛ اختبار التشغيل الحي مؤجل.
- Prompt 17 NOT STARTED. هاتف فعلي وSAF provider وOpenList live وتشغيل وسائط حقيقية والترقية/الاستعادة على جهاز NOT_RUN/DEFERRED.
- PR #140/#134/#135/#122/#113/#83/#71 محفوظة ولا تُحذف؛ تتم تسوية المحتوى الفريد لاحقاً.

## تصحيح الحالة بعد مزامنة فروع علي وفتح AI-022 — 2026-12-10

- main = af8588652b978bac1f13c7e2c2750d7350774871؛ main CI #48521640724 SUCCESS (Lint، Unit/Robolectric، Debug APK، Signed Release APK).
- KH-004/#137 ACCEPTED وMERGED عند af8588652b978bac1f13c7e2c2750d7350774871.
- AI-021/#145: synchronized HEAD 8d85b7028cdc90597afbd93a8a4b27b1538a6473، 11 ahead / 0 behind، CI #48523996658 SUCCESS، artifact #16394217189 (3,859,191 bytes).
- AI-027/#91: synchronized HEAD d55e854335b93755e9eb776e632c7956e55e42f6، 29 ahead / 0 behind، CI #48524007600 SUCCESS، artifact #16393917874 (3,857,636 bytes).
- AI-028/#99: synchronized HEAD f406360a513e39b92581ed8a7b77e29ca9fae5a9، 37 ahead / 0 behind، CI #48524017418 SUCCESS، artifact #16394042226 (3,873,586 bytes).
- AI-022/#147: HEAD 44bd7f8cc6337e01a5eea4446bc0862b26a20cd3، 4 ahead / 0 behind، CI #48524030568 SUCCESS، artifact #16394212570 (3,855,888 bytes). Test-only/report-only.
- تقارير علي الثلاثة AI-021/027/028 تحتاج ملحقاً يربط merge commit الحالي ونتيجة CI/artifact، ثم CI على exact report-bearing HEAD النهائي؛ لا تغييرات production مطلوبة حالياً. AI-022 يحتاج تحديث تقريره بنتيجة CI ثم CI على report-bearing HEAD.
- KH-003/#136 ما زال على HEAD 8fa5d7a9... المبني على main السابق؛ CI #48519779227 SUCCESS على الرأس القديم. يجب دمج main الحالي بدمج عادي وحفظ تغييري KH-004 وKH-003 في MainActivity، ثم تحديث التقرير وCI.
- KH-005/#146 تحليل Prompt 9 فقط، CI #48521623851 SUCCESS على HEAD 7d3df412... المبني على main السابق. يلزم تحديث التحليل على main بعد KH-004؛ لا كود ولا ملكية ملفات ممنوحة.
- PR #144 تقرير AI-019 بعد الدمج: CI #48511023694 SUCCESS على HEAD d2168872...، artifact #16387206167؛ يبقى Draft/Open للمراجعة.
- PR #143 توثيق سالم: HEAD f8d88ea6ffc715782c625f60f7df852e04f6edce، CI #48524156934 SUCCESS، artifact #16394272524 (3,858,991 bytes). هذا CI يخص الرأس السابق قبل ملحق AI-022 التالي؛ يلزم CI جديد على الرأس الناتج.
- AI-022 / PR #147 يملك حصرياً ملفي AccountComparisonIndexPolicyTest.kt وAccountComparisonOperationOwnershipTest.kt وتقرير AI-022. KH-009 لاحقاً يقتصر على فجوات UI/state في ملفات اختبار منفصلة، ولا يحرر الملفين أو يعيد هذه assertions.
- Prompt 9: Grid والبحث/الفرز العام موجودة؛ FileItem.thumbnail يُقرأ لكنه لا يُعرض؛ تفاصيل المسلسل بلا بحث/فرز داخلي؛ FileItem/RemoteEntry لا يحتويان addedAt والفرز الزمني يعتمد modified؛ اختبارات التشغيل الحي وفشل الاتصال غير مكتملة.
- Prompt 17 NOT STARTED؛ هاتف فعلي وSAF provider وOpenList live وتشغيل الوسائط والترقية/الاستعادة NOT_RUN/DEFERRED. لا دمج لأي PR من أعمال علي أو خالد في هذا التحديث.

## تصحيح ما بعد دمج PR #143 — 2026-12-10

- main الحالي: 3613e524bb9fc75a39d989f581ad8a15e7880df0؛ PR #143 MERGED. Main CI #48526302431 SUCCESS على exact SHA، بما فيه Signed Release APK. Debug artifact #16398435246، Release artifact #16395481596.
- KH-004/#137 مدمج؛ KH-003/#136 يحتاج مزامنة main الحالي بدمج عادي وحل MainActivity مع الحفاظ على التغييرين، ثم تقرير وCI جديد.
- KH-005/#146 تحليل فقط، findings مؤكدة على main الجديد؛ يلزم تحديث التقرير، ولا كود أو ملكية MainActivity.
- AI-021/#145 وAI-027/#91 وAI-028/#99 متزامنة مع main وCI ناجح؛ التقارير/PR metadata تحتاج تصحيحاً نهائياً.
- AI-022/#147 test-only، CI #48524030568 SUCCESS؛ ملكية ملفي AccountComparisonIndexPolicyTest.kt وAccountComparisonOperationOwnershipTest.kt لعلي حصرياً، وKH-009 UI/state بملفات منفصلة.
- PR #144 تقرير AI-019 يحتاج تسجيل CI #48511023694 داخل التقرير نفسه قبل القبول.
- Prompt 9 gaps: thumbnail لا تعرض، بحث/فرز تفاصيل المسلسل غير موجود، addedAt غير متاح؛ Prompt 17 NOT STARTED والـ live QA NOT_RUN.
- PRs التاريخية #140/#135/#134/#122/#113/#83/#71 محفوظة للمحتوى الفريد. سالم وحده يقرر القبول والدمج.

---

## تغطية الاختبارات المضافة بعد دمج 2026-12-10
- AI-021/#145: filter cutoff/unknown dates، folders vs files bytes، empty/partial snapshots، reconciliation of type/size/account breakdowns، recent persisted operations، request-generation concurrency، lifecycle invalidation، worker-thread builders.
- AI-027/#91: favorite duplicate/update، account isolation، recent file timestamp/metadata refresh، recent folders dedup/account scope، clear-history preservation، stale-path retention، DB recreation.
- AI-028/#99: Dashboard truth states/navigation/refresh/session expiry، More drawer destinations، Arabic RTL/English LTR، compact scroll range/actual scroll/footer visibility، pause/resume، Activity recreation with local DB persistence.
- AI-022/#147: reject partial/cancelled/unknown/not-scanned indexes; multi-account operation ownership and unknown unscoped counts.
- All four PR heads passed exact-head CI; Main CI #48536320448 passed on combined main. No physical-device/SAF/OpenList live QA is inferred.
- Prompt 14 remaining KH-010 tests: Add Favorite UI for file/folder; Recent row metadata fields label/kind/account/path/opened. Prompt 17 remains NOT STARTED.

---

## أحدث تحقق للتكامل — 2026-12-10
- Test code baseline remains main `43cd331e2ebbc9623bee20d01f958f6a92824cc1`; subsequent PR #144 is report-only. Current main is `457de715207c760617cf7ee84ca19a62804aaa6e`.
- Main CI #48538432883 SUCCESS على current main، بما في ذلك Unit/Robolectric وLint وDebug وSigned Release.
- PR #149 retry CI #48536576626 SUCCESS, but its report still needs the Salem-requested scope correction. No device/live QA is implied.


## سياسة الاختبارات النهائية — قرار 2026-12-10

- Unit/Robolectric/Lint/compile/Debug build اللازمة للتحقق من كل PR تبقى ضمن CI قبل الدمج؛ أضف regression tests عند الحاجة لحماية التغيير.
- يمنع اختبار جهاز حقيقي أو SAF provider حي أو OpenList live أو playback واقعي أو install/upgrade/restore على جهاز ضمن Prompts 0–16.
- Prompt 17 هو مرحلة الاختبارات والتحقق النهائي فقط، بلا feature coding: يشغل الاختبارات المجمعة وinstrumentation/UI والاختبارات الحية على الهاتف والخادم ومزود SAF، ويثبت upgrade/restore/data preservation والتوقيع والـ artifacts. تسجل كل نتيجة بدليل، وكل غير منفذ NOT_RUN. أي عيب يرجع إلى مالك Prompt الأصلي في PR إصلاح منفصل.
