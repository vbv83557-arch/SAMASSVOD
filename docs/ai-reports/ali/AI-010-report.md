# تقرير AI-010 — Prompt 15: مركز التعليمات

**المساعد:** علي  
**المهمة:** AI-010  
**الحالة:** SUBMITTED  
**حالة التنفيذ:** IMPLEMENTED — اختبارات CI ناجحة على exact code HEAD وعلى exact report HEAD؛ ينتظر مراجعة سالم  
**الفرع:** `ai/ali/prompt-15-help-center`  
**Pull Request:** [#92 — Feature: add navigable Help Center topic pages](https://github.com/SACM871/SAMASSVOD/pull/92) — Draft / Open / غير مدمج  
**مرجع main عند بدء المتابعة الحالية:** `37cc5d06b3c53fda67fa376aaf438b93b57763ed`  
**Exact report HEAD:** `ebba79e67871442b4f5e03a45527b72568c3bacc`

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
- إضافة assertion صريح مستقل يثبت أن `RuntimeEnvironment.getApplication().applicationInfo.flags` يحتوي `ApplicationInfo.FLAG_SUPPORTS_RTL`؛ نجح ضمن CI #567.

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

**GitHub Actions run #567:** [47989362733](https://github.com/SACM871/SAMASSVOD/actions/runs/47989362733)  
**Exact HEAD:** `d64fd01651f6ddf8b81ee2d8f5fc68ac0f47b57f`  
**النتيجة:** SUCCESS

من Artifact رقم `16135114370`:

- Android Lint: PASS.
- `testDebugUnitTest`: **243 tests، 0 failures، 0 skipped**.
- `HelpCenterDialogTest`: **5/5 PASS**.
- الاختبار الحاسم `dialogRendersArabicRtlAndEnglishLtr`: PASS للعربية والإنجليزية.
- assertion `FLAG_SUPPORTS_RTL` الجديدة: PASS، مع بقاء assertions السابقة للـ root/search/paragraph/window configuration.
- `AnalyticsPageHostTest`: PASS، ما يثبت أن إعداد SDK 35 حل تعارض targetSdk السابق دون تعديل الاختبار.
- Debug APK: build ورفع artifact بنجاح.
- Signed Release APK: SKIPPED وفق إعداد CI لطلبات السحب.

تقرير Lint يتضمن تحذيرات المشروع القائمة، منها OldTargetApi وUnusedAttribute وAppBundleLocaleChanges وتحديثات dependencies؛ لم تكن أخطاء تمنع CI من النجاح، ولم أوسع نطاق AI-010 لمعالجتها.

## 6. متابعة ملاحظة سالم — إثبات دعم RTL من Manifest

على commit `d64fd01651f6ddf8b81ee2d8f5fc68ac0f47b57f` أضيف assertion مستقل إلى `HelpCenterDialogTest.dialogRendersArabicRtlAndEnglishLtr` يثبت أن التطبيق الذي حمّله Robolectric يعلن `ApplicationInfo.FLAG_SUPPORTS_RTL` فعلياً:

```kotlin
assertTrue(
    "Merged application manifest must explicitly enable RTL support (flags=${appInfo.flags})",
    appInfo.flags and ApplicationInfo.FLAG_SUPPORTS_RTL != 0
)
```

أُبقيت جميع assertions السابقة على اتجاه dialog decor والجذر والبحث، اتجاه موارد context، واتجاه الفقرة ومحاذاة حقل البحث دون حذف أو تخفيف.

**CI على exact HEAD d64fd016:**
- Run [47989362733](https://github.com/SACM871/SAMASSVOD/actions/runs/47989362733): SUCCESS.
- Android Lint: PASS.
- `testDebugUnitTest`: **243 tests، 0 failures، 0 skipped**.
- `HelpCenterDialogTest`: **5/5 PASS**، بما فيها assertion `FLAG_SUPPORTS_RTL` واختبار RTL/LTR.
- Debug APK: build ورفع Artifact رقم `16135114370` بنجاح.
- Signed Release APK: SKIPPED وفق إعداد PR workflow.

لم يتغير أي ملف إنتاجي في هذا follow-up؛ التغيير الإضافي محصور في اختبار Manifest/RTL.

## 7. المراجعة الذاتية والحدود

- راجعت قائمة الملفات المتغيرة: لا توجد تغييرات خارج نطاق PR #92 أعلاه.
- تحققت من بقاء assertions الفعلية لاتجاه RTL/LTR وعدم تخفيفها.
- لا يوجد اختبار emulator/instrumentation أو هاتف حقيقي أو اتصال حي بـ OpenList؛ هذه الفحوص مؤجلة إلى Prompt 17.
- الفرع لا يزال مبنياً على base قديم `66889b2deef652128bfe326e567bee42e2ffbc18`، ويظهر compare مع main تباعداً (63 ahead / 9 behind) وتداخلاً في `MainActivity.kt` مع PR #94 المملوك لسالم. لم أنفذ rebase أو merge أو cherry-pick لتجنب الكتابة فوق عمل سالم. يلزم تنسيق دمج هذا التداخل قبل الدمج النهائي.
- PR #92 ما زال Draft/Open وغير مدمج، والقرار النهائي بيد سالم.

## 8. CI على exact report HEAD

بعد تحديث التقرير، نجح CI على رأس الفرع الحالي `ebba79e67871442b4f5e03a45527b72568c3bacc`:

- Run [47990032816](https://github.com/SACM871/SAMASSVOD/actions/runs/47990032816): SUCCESS.
- Android Lint: PASS.
- Unit/Robolectric: **243 tests, 0 failures, 0 skipped**.
- HelpCenterDialogTest: **5/5 PASS**.
- Debug APK build وArtifact upload: PASS — artifact `16136751268` (SHA-256 `2ad76e2ec32797a804daa468a8dee8fa2df7151e87ba9e158fa6dfcaf0ae7725`).
- Signed Release APK: SKIPPED وفق إعداد PR workflow.

## 9. التسليم

تم إثبات نجاح إصلاح إعداد الاختبارات وإضافة assertion دعم RTL على exact code HEAD `d64fd01651f6ddf8b81ee2d8f5fc68ac0f47b57f`: 243/243 اختباراً، بما فيها RTL/LTR وFLAG_SUPPORTS_RTL، ونجاح Lint وDebug APK.

**حالة التقرير: SUBMITTED.**  
**المتبقي:** مراجعة سالم للتقرير والـ diff، وتسوية تداخل `MainActivity.kt`/base قبل أي دمج. لم أنفذ rebase أو merge؛ PR #94 يملك ملف `MainActivity.kt` المشترك. لا أدمج PR ولا أغيّر main.
