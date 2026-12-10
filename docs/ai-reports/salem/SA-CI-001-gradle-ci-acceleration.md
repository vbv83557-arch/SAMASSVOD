# SA-CI-001 — تسريع Gradle وتقليل تشغيلات CI

**المالك:** سالم  
**الحالة:** IMPLEMENTED / MERGED؛ Main post-merge CI جزئي التحقق وقت إعداد هذا التقرير.  
**المستودع:** vbv83557-arch/SAMASSVOD  
**PR:** #152 — https://github.com/vbv83557-arch/SAMASSVOD/pull/152  
**فرع التنفيذ:** ai/salem/ci-gradle-single-invocation  
**Commit التنفيذ:** 4c6347f9e7aa8b47db6fb3bfd3ead6f6f973d477  
**Merge SHA:** 51df6ce89f0b5a37c7bedd7af389e606ad6cad11

## الفحص قبل التعديل
- راجعت .github/workflows/android-ci.yml على main قبل التعديل.
- كان Android Lint ينفذ في أمر Gradle مستقل، ثم تنفذ Unit/Robolectric وDebug APK في أمر ثانٍ.
- ظل PR CI مطلوباً، كما أن push إلى main يشغل CI ما بعد الدمج ويتضمن Debug وSigned Release.

## التغيير
تم استبدال استدعاءي Gradle باستدعاء واحد:

    gradle lintDebug testDebugUnitTest assembleDebug --continue --stacktrace

لم يتم حذف Lint أو الاختبارات أو Debug APK. لم يتغير Gradle version أو SDK أو التطبيق أو Manifest أو قاعدة البيانات أو التوقيع أو الأسرار.

## التحقق
### PR validation — CI #1065
- Run ID: 48555229540 — SUCCESS.
- Lint: PASS.
- Unit/Robolectric: PASS.
- Debug APK: PASS.
- Artifact upload: PASS.
- Debug artifact: #16410986458، 3,877,929 bytes.
- Signed Release: SKIPPED في PR workflow وفق السياسة الحالية.

### Main post-merge — CI #1066
- Run ID: 48556700557 على merge SHA 51df6ce89f0b5a37c7bedd7af389e606ad6cad11.
- Signed Release APK: PASS.
- Release artifact: #16410783295، 2,673,193 bytes.
- Unit/Robolectric + Debug APK: IN_PROGRESS عند كتابة التقرير؛ لا أصف Main CI كاملاً بأنه PASS قبل اكتماله.

## أثر التغيير وحدوده
- المؤكد: تقليل استدعاءات Gradle من اثنين إلى واحد داخل job التحقق الأساسي.
- غير المثبت بعد: مقدار التوفير الفعلي في زمن التنفيذ؛ يلزم مقارنة زمن jobs قبل/بعد من سجلات مكتملة.
- لم يُلغَ post-merge CI. إلغاء push-to-main قد يقلل تشغيلات Actions، لكنه قد يضعف ضمانات الدمج إذا كانت Branch Protection تتطلب checks؛ إعدادات Branch Protection/Rulesets لم تكن قابلة للفحص عبر أداة GitHub المتاحة، لذلك لم أغيّر triggers.
- #1065 PR validation و#1066 main post-merge حدثان مختلفان؛ لا ينبغي احتسابهما كإعادة تشغيل لنفس الرأس.

## سياسة التشغيل
- تجميع تغييرات المهمة قبل Push النهائي.
- CI واحد على exact final PR HEAD.
- إعادة تشغيل failed jobs فقط عند فشل دون تغيير الكود، إن أمكن.
- أي commit جديد يستلزم CI جديداً على الرأس الجديد.
- إبقاء main post-merge checks حتى التحقق من Branch Protection.

## الحالة التالية
- انتظار اكتمال Unit/Robolectric وDebug في CI #1066.
- مراجعة KH-003/#136 وKH-005/#146 بعد normal sync إلى main 51df6ce، ثم قرار سالم المستقل.
- لا ادعاء باختبار هاتف أو OpenList/SAF live؛ هذه خارج نطاق PR #152.


## تصحيح نتيجة Main post-merge CI #1066 — [VERIFIED] — 2026-12-10

اكتمل CI #1066 / Run ID 48556700557 بنجاح على main SHA 51df6ce89f0b5a37c7bedd7af389e606ad6cad11. جميع الخطوات PASS: scope guard، Android Lint، Unit/Robolectric، Debug APK، Signed Release APK، ورفع Artifacts.
- Debug artifact #16410789224 — 3,877,472 bytes.
- Signed Release artifact #16410783295 — 2,673,193 bytes.
- هذا يثبت CI على main بعد الدمج فقط؛ لا يثبت اختبار هاتف أو OpenList/SAF live.


## تصحيح حالة KH-003 وKH-005 وبوابة Dashboard — [VERIFIED] — 2026-12-10

المرجع الحالي لـmain: `51df6ce89f0b5a37c7bedd7af389e606ad6cad11`. اكتمل Main CI #1066 بنجاح على هذا SHA، بما في ذلك Lint وUnit/Robolectric وDebug APK وSigned Release APK؛ أدلة artifacts مسجلة أعلاه.

### KH-003 / PR #136 — ما زال تحت المراجعة
- الفرع متزامن مع main: 20 ahead / 0 behind؛ HEAD الحالي وقت هذا التصحيح: `d7ba9441819bb9dc13d2b58f8b973a652fa92d85`.
- النطاق: `LogsScreen.kt` و`MainActivity.kt` (Logs wiring فقط) و`LogsScreenTest.kt` وتقرير KH-003.
- CI #1071 / run `48562352521` نجح على هذا الرأس: Android Lint وUnit/Robolectric وDebug APK PASS؛ Signed Release SKIPPED. Debug artifact #16411949283، 3,885,294 bytes.
- ما زال تسليم التقرير غير مكتمل: يجب أن يعكس قسم changed files ملف MainActivity، وأن يضاف ملحق exact-head CI/artifact إلى التقرير نفسه. لذلك لا يُعد PR مقبولاً أو مدموجاً، ولا يُنقل دليل CI إلى رأس لاحق.

### KH-005 / PR #146 — ما زال تحت المراجعة
- الفرع متزامن مع main: 9 ahead / 0 behind؛ HEAD الحالي وقت هذا التصحيح: `5aa4cd09183456584369b8e8145b0c4b5b9b06a0`.
- النطاق تقرير KH-005 فقط، دون تغييرات إنتاجية.
- CI #1070 / run `48560504192` نجح على هذا الرأس: Unit/Robolectric وDebug APK PASS؛ Signed Release SKIPPED. Artifact #16411378830، 3,875,277 bytes، SHA-256 `ff35117855d8b9ad8a4a112f1460c365e8ac2b4a4dbdfd4a7d5f1fb9c6b2bffc`.
- ما زال التقرير يحتاج ملحق exact-head CI/artifact وتصحيح عبارة CI pending، ثم CI جديد على الرأس الذي يحمل التقرير النهائي. لا قبول أو دمج حتى اكتمال ذلك والمراجعة المستقلة.

### بوابة KH-013 / AI-029
- لم يظهر فرع تنفيذ KH-013 `ai/khaled/prompt-1-dashboard-data` ولا فرع AI-029 `ai/ali/prompt-1-dashboard-ui` في فحص الفروع الحالي.
- بعد اكتمال تسليم KH-003 وKH-005 بالتقرير وCI النهائيين، يبدأ خالد KH-013 تلقائياً، وينشر على Issue #77 قائمة الملفات المسموح بها، عقد البيانات، خطة الاختبار وحدود الملكية قبل التنفيذ.
- علي يواصل التحليل read-only فقط؛ يبدأ AI-029 بعد توفر عقد KH-013 وحدود ملفات غير متداخلة. لا تعديل على MainActivity المشترك أو ملفات خالد قبل توثيق seam والملكية.
- سالم وحده يراجع ويقرر ACCEPTED/CHANGES_REQUIRED/REJECTED ويدمج. لا ادعاء باختبار جهاز أو OpenList/SAF حي؛ تلك الاختبارات تبقى NOT_RUN حتى بوابة Prompt 17.
