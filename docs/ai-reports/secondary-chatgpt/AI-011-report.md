# تقرير AI-011 — Dashboard & More UI Acceptance

**المساعد:** علي  
**المهمة:** AI-011  
**النطاق:** Prompt 1 — Dashboard، وPrompt 5 — More / SideDrawer  
**الحالة:** SUBMITTED  
**حالة التنفيذ:** TESTS IMPLEMENTED — 8/9 اختبارات المهمة ناجحة؛ اختبار RTL للـ More drawer كشف عيباً في عرض الإنتاج ويحتاج إصلاحاً من سالم أو تفويضاً منفصلاً قبل إغلاق المهمة  
**الفرع:** `ai/ali/prompt-1-5-dashboard-more-ui`  
**Pull Request:** [#99 — Test: cover Dashboard and More navigation UI](https://github.com/SACM871/SAMASSVOD/pull/99) — Draft / Open / غير مدمج  
**Base main:** `37cc5d06b3c53fda67fa376aaf438b93b57763ed`  
**آخر commit للاختبارات:** `e0b48acd940bc62bdff43b21b78edd4557153f76`

## 1. ما تمت مراجعته

- جلبت أحدث `main` وقرأت تعليمات المشروع والتكليف ومواصفات Prompts 1 و5 وسجل المشاكل وطابور العمل.
- راجعت `MainActivity.kt` و`SideDrawer.kt` و`SideDrawerNavigation.kt` وعناصر الاختبار الحالية قبل إضافة التغطية.
- تحققت من أن فرع AI-011 بدأ من أحدث `main`، وأن PR #99 لا يتضمن ملفات إنتاجية.

## 2. التنفيذ

أضيفت تسعة اختبارات Robolectric UI على `MainActivity` الحقيقي، وتغطي:

1. Dashboard فارغ: لا حسابات، لا مسح سابق، لا عمليات حديثة، لا ملفات حديثة، وحالة Offline.
2. Refresh لا ينشئ OpenList client عند عدم وجود حساب، ويصبح disabled أثناء Connecting.
3. التمييز بين Session Expired وأخطاء الاتصال العامة.
4. تنقل بطاقات المقاييس والاختصارات إلى Sections الفعلية.
5. More footer يفتح SideDrawer الحقيقي، ووجهات القائمة موجودة مرة واحدة، والتنقل يغلقه، وBack يغلقه قبل مغادرة القسم.
6. العربية والإنجليزية: labels محلية، واتجاه root/body/footer.
7. Compact screen: يبقى Dashboard scrollable وMore drawer قابلاً للتمرير.
8. Partial index data مع إبقاء حالة Session Expired وعدم الادعاء بالاتصال.
9. بطاقة عملية Download جارية تعرض الملخص وتفتح Operations.

اختبارات البيانات تستخدم قاعدة Robolectric معزولة، وتُنظف قبل وبعد كل اختبار. لا تستخدم حسابات فعلية أو credentials أو OpenList حي. لا يوجد أي تعديل في production source أو Gradle أو Manifest.

## 3. إعداد Robolectric

- تثبيت SDK الاختبار على 35.
- تحديد `SamavodApp` صراحةً مع `Config.NONE` وpackageName لتفادي فشل Robolectric السابق عند محاولة حل اسم Application النسبي من manifest بلا package.
- حفظ اللغة بشكل متزامن قبل إنشاء Activity.
- في اختبار RTL فقط، يُفعّل `ApplicationInfo.FLAG_SUPPORTS_RTL` داخل appInfo الخاص ببيئة الاختبار لعزل اختبار اتجاه UI عن إعلان manifest. التحقق الحقيقي من `android:supportsRtl` في merged manifest يقع ضمن AI-010/PR #92، ولا يُدّعى أن هذا الاختبار يثبت إعداد manifest.

## 4. الملفات المتغيرة

- `app/src/test/java/com/samavod/vod/DashboardMoreUiTest.kt`
- `docs/ai-reports/secondary-chatgpt/AI-011-report.md` — هذا التقرير.

لا توجد تغييرات على `MainActivity.kt` أو `SideDrawer.kt` أو `SideDrawerNavigation.kt` أو Manifest أو Gradle أو قاعدة بيانات الإنتاج.

## 5. نتائج CI

**GitHub Actions run #579:** [47992428771](https://github.com/SACM871/SAMASSVOD/actions/runs/47992428771)  
**Exact test HEAD:** `e0b48acd940bc62bdff43b21b78edd4557153f76`  
**Artifact:** `16137012913`

- Android Lint: PASS.
- إجمالي Unit/Robolectric: 239 tests، 1 failure، 0 skipped.
- `DashboardMoreUiTest`: 9 tests، 8 PASS، 1 FAILURE.
- Debug APK: build/artifact upload PASS.
- Signed Release: SKIPPED وفق إعداد CI لطلبات السحب.

## 6. الفشل المتبقي — عيب إنتاجي في اتجاه More drawer

الاختبار الوحيد الفاشل هو `arabicDashboardFooterAndMoreDrawerUseRtlAndLocalizedNavigationLabels`.

نجحت فيه:
- تهيئة اللغة العربية و`LanguageManager.rtl(activity)`.
- اتجاه root وbody وfooter إلى RTL.
- نصوص Dashboard وMore العربية.
- فتح الـ drawer وإظهار عنوانه والوجهات العربية.

لكنه يفشل عند assertion اتجاه الـ drawer نفسه:
- المتوقع: `View.LAYOUT_DIRECTION_RTL (1)`
- الفعلي: `View.LAYOUT_DIRECTION_LTR (0)`
- موضع assertion: `DashboardMoreUiTest.kt:310`.

مراجعة المصدر الحالي على main تُظهر أن `SideDrawer.kt:19` ينشئ `ScrollView(context)` ويضبط `isFillViewport` والخلفية فقط، ولا يحدد `layoutDirection` للـ ScrollView أو root. كما أن `SideDrawerNavigation.groups(LanguageManager.rtl(context))` يختار النصوص/المجموعات المحلية لكنه لا يضبط اتجاه view hierarchy. لذلك labels عربية، لكن حاوية drawer بقيت LTR.

هذا عيب إنتاجي خارج نطاق تكليف AI-011 test-only. لم أعدل `SideDrawer.kt` ولم أضعف assertion أو أغير المتوقع إلى LTR. يحتاج الأمر إلى إصلاح إنتاجي معتمد من سالم، ثم إعادة CI على هذا الفرع.

## 7. حدود الاختبار

- لا يوجد اختبار emulator/instrumentation أو هاتف حقيقي.
- لا يوجد اتصال حي بـ OpenList أو اختبار credentials فعلية.
- لا يتم الادعاء بأن test fixture الذي يرفع `FLAG_SUPPORTS_RTL` يثبت manifest؛ AI-010 يغطي إعلان manifest بشكل مستقل.
- PR #99 يبقى Draft/Open وغير مدمج حتى إصلاح drawer RTL ونجاح CI ومراجعة سالم.

## 8. التسليم

تم تنفيذ التغطية المطلوبة للـ Dashboard وMore، ونجحت 8 من 9 اختبارات المهمة. الاختبار المتبقي كشف أن حاوية More drawer لا تتحول إلى RTL رغم صحة لغة النصوص واتجاه بقية Dashboard.

**حالة التقرير: SUBMITTED.**  
**المتبقي:** إصلاح `SideDrawer` الإنتاجي بواسطة سالم أو بعد تفويض صريح، ثم إعادة CI للتأكد من نجاح 239+ اختباراً على exact head. لا أدمج PR ولا أغير `main`.
