# تقرير AI-010 — Prompt 15: مركز التعليمات

**المساعد:** علي  
**المهمة:** AI-010  
**الحالة:** SUBMITTED  
**حالة التنفيذ:** IMPLEMENTED — اختبارات CI على آخر commit البرمجي ناجحة؛ ينتظر التقرير CI على commit التقرير ومراجعة سالم  
**الفرع:** `ai/ali/prompt-15-help-center`  
**Pull Request:** [#92 — Feature: add navigable Help Center topic pages](https://github.com/SACM871/SAMASSVOD/pull/92) — Draft / Open / غير مدمج  
**مرجع main عند بدء المتابعة الحالية:** `37cc5d06b3c53fda67fa376aaf438b93b57763ed`  
**آخر commit برمجي تم التحقق منه:** `bccf494dc1f2c7eda1b000456c0c29b0eefeb8d2`

## 1. ما تمت مراجعته

- جلبت آخر commit من `main` وقرأت أحدث تعليمات `AGENTS.md` و`docs/AI_AGENT_START_HERE_AR.md` و`docs/AI_WORK_ASSIGNMENTS.md` ومواصفات Prompt 15 وسجل المشاكل وطابور مهام علي.
- راجعت سجل Issue #77 وتعليقات سالم السابقة، بما فيها أدلة فشل RTL المتكررة، وطلب عدم تغيير اتجاهات الإنتاج بالتخمين.
- راجعت PR #92 ونتائج CI وArtifacts السابقة قبل تحديد سبب مشكلة RTL.
- راجعت ملفات PR المتغيرة وحدود الملكية. تعديل `MainActivity.kt` محصور في ربط `helpCenter()` وفق التفويض السابق. لم أعدل أي ملف من PR #94 أو ملفات PR #86.

## 2. ما تم تنفيذه

- توسيع كتالوج مركز التعليمات ثنائي اللغة بموضوعات وروابط داخلية وأيقونات توضيحية.
- إنشاء فهرس موضوعات قابل للبحث وصفحات تفاصيل مستقلة مع خطوات مرقمة وأمثلة وتحذيرات ومواضيع مرتبطة.
- إضافة مكدس تنقل داخلي يدعم العودة إلى الموضوع السابق ثم الفهرس، ويرفض معرفات الموضوعات غير المعروفة.
- إضافة قيود أبعاد متجاوبة ومحتوى قابل للتمرير.
- ربط `MainActivity.helpCenter()` بالحوار الجديد وفق نطاق التفويض.
- تطبيق اتجاه اللغة على عناصر الحوار وإعادة تطبيقه بعد إظهار الحوار عبر `OnShowListener`.
- إضافة اختبارات تنقل وبحث وحالة فارغة وحجم الحوار والعربية/الإنجليزية واتجاه RTL/LTR.

## 3. تشخيص RTL وإصلاح إعداد الاختبارات

كانت الإخفاقات السابقة متسقة: قيمة تفضيل اللغة عربية، لكن قيم decor والجذر والبحث بقيت LTR. بعد فحص Artifacts، ظهر أن إعداد Robolectric لم يكن يحمّل Manifest التطبيق المدمج، ولذلك لم يرَ إعداد دعم RTL كما يحدث في التطبيق المبني.

التغيير الأخير في test harness:
- تفعيل `unitTests.isIncludeAndroidResources = true` لتحميل موارد وManifest التطبيق في Robolectric.
- إضافة `app/src/test/resources/com/samavod/vod/robolectric.properties` بقيمة `sdk=35` حتى يعمل Robolectric ضمن SDK المدعوم، مع تفادي فشل runner السابق عند targetSdk 36.
- إزالة overrides اليدوية لـ manifest/application من اختبار Help Center بعد أن أصبح تحميل موارد التطبيق متاحاً.
- الإبقاء على assertions الفعلية لاتجاه العربية والإنجليزية دون حذفها أو إضعافها.

هذا التغيير يخص إعداد الاختبارات؛ لا يغير منطق الاتجاه في الإنتاج.

## 4. الملفات المتغيرة في PR #92

- `app/build.gradle.kts`
- `app/src/main/AndroidManifest.xml` — يتضمن `android:supportsRtl="true"`، أضيف سابقاً على الفرع كمتطلب منصة أساسي.
- `app/src/main/java/com/samavod/vod/HelpCenterCatalog.kt`
- `app/src/main/java/com/samavod/vod/HelpCenterDialog.kt`
- `app/src/main/java/com/samavod/vod/HelpCenterNavigation.kt`
- `app/src/main/java/com/samavod/vod/MainActivity.kt` — نقطة ربط `helpCenter()` فقط ضمن التفويض.
- `app/src/test/java/com/samavod/vod/HelpCenterDialogTest.kt`
- `app/src/test/java/com/samavod/vod/HelpCenterNavigationTest.kt`
- `app/src/test/resources/com/samavod/vod/robolectric.properties`
- `docs/ai-reports/ali/AI-010-report.md` — هذا التقرير.

لم أغير `AnalyticsPageHostTest` أو قاعدة البيانات أو OpenList API أو ملفات PR #94.

## 5. الاختبارات ونتيجة CI على آخر commit برمجي

**GitHub Actions run #564:** [47947159670](https://github.com/SACM871/SAMASSVOD/actions/runs/47947159670)  
**Exact HEAD:** `bccf494dc1f2c7eda1b000456c0c29b0eefeb8d2`  
**النتيجة:** SUCCESS

من Artifact رقم `16115848963`:

- Android Lint: PASS.
- `testDebugUnitTest`: **243 tests، 0 failures، 0 skipped**.
- `HelpCenterDialogTest`: **5/5 PASS**.
- الاختبار الحاسم `dialogRendersArabicRtlAndEnglishLtr`: PASS للعربية والإنجليزية.
- `AnalyticsPageHostTest`: PASS، ما يثبت أن إعداد SDK 35 حل تعارض targetSdk السابق دون تعديل الاختبار.
- Debug APK: build ورفع artifact بنجاح.
- Signed Release APK: SKIPPED وفق إعداد CI لطلبات السحب.

تقرير Lint يتضمن تحذيرات المشروع القائمة، منها OldTargetApi وUnusedAttribute وAppBundleLocaleChanges وتحديثات dependencies؛ لم تكن أخطاء تمنع CI من النجاح، ولم أوسع نطاق AI-010 لمعالجتها.

## 6. المراجعة الذاتية والحدود

- راجعت قائمة الملفات المتغيرة: لا توجد تغييرات خارج نطاق PR #92 أعلاه.
- تحققت من بقاء assertions الفعلية لاتجاه RTL/LTR وعدم تخفيفها.
- لا يوجد اختبار emulator/instrumentation أو هاتف حقيقي أو اتصال حي بـ OpenList؛ هذه الفحوص مؤجلة إلى Prompt 17.
- الفرع لا يزال مبنياً على base قديم `66889b2deef652128bfe326e567bee42e2ffbc18`، ويظهر compare مع main تباعداً (59 ahead / 9 behind) وتداخلاً في `MainActivity.kt` مع PR #94 المملوك لسالم. لم أنفذ rebase أو merge أو cherry-pick لتجنب الكتابة فوق عمل سالم. يلزم تنسيق دمج هذا التداخل قبل الدمج النهائي.
- PR #92 ما زال Draft/Open وغير مدمج، والقرار النهائي بيد سالم.

## 7. التسليم

تم إثبات نجاح إصلاح إعداد الاختبارات على آخر commit برمجي: 243/243 اختباراً، بما فيها RTL/LTR، ونجاح Lint وDebug APK.

**حالة التقرير: SUBMITTED.**  
**المتبقي:** CI أخضر على commit هذا التقرير، ثم مراجعة سالم للتقرير والـ diff، وتسوية تداخل `MainActivity.kt`/base قبل أي دمج. لا أدمج PR ولا أغيّر main.
