# تقرير AI-011 — اختبارات Dashboard وMore وإصلاح RTL للـ SideDrawer

- **المنفذ:** علي (ChatGPT الثاني)
- **المهمة:** AI-011
- **Prompts:** 1 — Dashboard، و5 — More / SideDrawer
- **الحالة:** SUBMITTED
- **حالة التنفيذ:** IMPLEMENTED — اختبارات الواجهة وRTL ناجحة على CI لأحدث رؤوس الفروع. PRs ما زالت Draft/Open وغير مدمجة، بانتظار مراجعة سالم.
- **تاريخ التحديث:** 2026-12-08
- **مرجع main:** `37cc5d06b3c53fda67fa376aaf438b93b57763ed`
- **PR الاختبارات:** [#99 — Test: cover Dashboard and More navigation UI](https://github.com/SACM871/SAMASSVOD/pull/99)
- **فرع الاختبارات:** `ai/ali/prompt-1-5-dashboard-more-ui`
- **Exact test HEAD:** `953b33db84fc20e535c7ac4421684f30ccda8345`
- **PR إصلاح الإنتاج المنفصل:** [#101 — Fix SideDrawer RTL for app language preference](https://github.com/SACM871/SAMASSVOD/pull/101)
- **فرع إصلاح الإنتاج:** `ai/ali/prompt-1-5-sidedrawer-rtl`
- **Exact production HEAD:** `9128801e86b0276da853e6abf808d3624b9ae313`

## 1. التكليف والنطاق

تابعت تكليف سالم المسجل في Issue #77، مع فصل اختبارات القبول عن إصلاح الإنتاج:
- PR #99 يظل اختبارياً فقط؛ لا يحتوي تعديلات على MainActivity أو SideDrawer أو Manifest أو Gradle.
- PR #101 مستقل لإصلاح اتجاه ScrollView وجذر محتوى SideDrawer وإضافة regression tests.
- لا دمج من جانبي، ولا تعديل على main أو ملفات PRs المملوكة لسالم.

## 2. ما تم تنفيذه

### PR #99 — اختبارات Dashboard وMore

تسعة اختبارات Robolectric على MainActivity الحقيقي تغطي:
1. Dashboard فارغ وحالات عدم وجود حساب/مسح/عمليات/ملفات والاتصال Offline.
2. Refresh دون حساب وعدم إنشاء OpenList client، وتعطيل Refresh أثناء Connecting.
3. التمييز بين Session Expired وخطأ اتصال عام.
4. تنقل بطاقات المقاييس والاختصارات إلى Sections الفعلية.
5. فتح More ووجود الوجهات مرة واحدة، والتنقل وإغلاق القائمة والرجوع.
6. العربية والإنجليزية واتجاه root/body/footer وSideDrawer.
7. Compact screen والتمرير.
8. عرض البيانات الجزئية دون الادعاء بالاتصال بالخادم.
9. عرض عملية جارية والتنقل إلى Operations.

**اختبار العربية يعزل لغة التطبيق عن لغة الجهاز:**
- app preference = `ar`.
- device Resources locale = `en`.
- device `Configuration.layoutDirection = LTR`.
- يثبت الاختبار `LanguageManager.rtl(activity) == true`، ثم يتحقق من اتجاه root/body/footer والـ drawer فعلياً.
- لأن الاختبار يستخدم `Config.NONE` وManifest غير محمّل، يفعّل fixture علم `FLAG_SUPPORTS_RTL` فقط لتمكين قدرة المنصة؛ لا يغير لغة/اتجاه Resources. إثبات Manifest الفعلي `android:supportsRtl` مغطى بصورة مستقلة في AI-010/PR #92.

### PR #101 — إصلاح SideDrawer الإنتاجي

- قراءة `LanguageManager.rtl(context)` مرة واحدة في `SideDrawer.view()`.
- تعيين `layoutDirection` و`textDirection` صراحةً على ScrollView وجذر المحتوى، RTL للعربية وLTR للإنجليزية.
- إضافة `SideDrawerDirectionTest` لاختبار app preference العربية مع Resources إنجليزية/LTR، واختبار الإنجليزية LTR.
- fixture يفعّل `FLAG_SUPPORTS_RTL` مع إبقاء device Resources LTR؛ Manifest الفعلي موثق ومختبر في PR #92.

## 3. الملفات المتغيرة

**PR #99:**
- `app/src/test/java/com/samavod/vod/DashboardMoreUiTest.kt`
- `docs/ai-reports/secondary-chatgpt/AI-011-report.md` — هذا التقرير.

**PR #101:**
- `app/src/main/java/com/samavod/vod/SideDrawer.kt`
- `app/src/test/java/com/samavod/vod/SideDrawerDirectionTest.kt`

لا تغييرات في PR #99 على الإنتاج أو Manifest أو Gradle أو قاعدة البيانات. PR #101 لا يغير MainActivity أو Manifest أو قاعدة البيانات أو OpenList API.

## 4. الاختبارات ونتائج CI

### PR #99 — أحدث رأس الاختبارات

- CI: [Run 48001886182](https://github.com/SACM871/SAMASSVOD/actions/runs/48001886182) — **SUCCESS**.
- Exact HEAD: `953b33db84fc20e535c7ac4421684f30ccda8345`.
- Android Lint: PASS.
- Unit/Robolectric: **239 tests, 0 failures, 0 skipped**.
- `DashboardMoreUiTest`: **9/9 PASS**.
- Debug APK build/artifact upload: PASS.
- Artifact: `16140683895`.
- Signed Release APK: SKIPPED وفق إعداد PR workflow.

### PR #101 — أحدث رأس إصلاح الإنتاج

- CI: [Run 48001891007](https://github.com/SACM871/SAMASSVOD/actions/runs/48001891007) — **SUCCESS**.
- Exact HEAD: `9128801e86b0276da853e6abf808d3624b9ae313`.
- Android Lint: PASS.
- Unit/Robolectric: **232 tests, 0 failures, 0 skipped**.
- `SideDrawerDirectionTest`: **2/2 PASS**.
- Debug APK build/artifact upload: PASS.
- Artifact: `16141982449`.
- Signed Release APK: SKIPPED وفق إعداد PR workflow.

التشغيلات السابقة التي فشلت كانت fixtures لا تفعّل قدرة RTL في Manifest-free Robolectric. بعد الإبقاء على Resources إنجليزية/LTR وتفعيل `FLAG_SUPPORTS_RTL` في fixture فقط، نجحت الاختبارات دون تخفيف assertions أو حذفها.

## 5. المراجعة الذاتية وحدود التحقق

- راجعت diff لكل PR على حدة وتأكدت من فصل test-only PR #99 عن production PR #101.
- راجعت تقارير Robolectric HTML من Artifacts للتحقق من عدد الاختبارات وعدم وجود failures/skips.
- لا يوجد اختبار Emulator/Instrumentation أو هاتف Android حقيقي أو OpenList حي.
- لا يدّعي هذا التقرير اختبار TalkBack أو قياساً بصرياً على جهاز فعلي؛ هذه البنود تبقى ضمن Prompt 17.
- PR #99 وPR #101 كلاهما Draft/Open وغير مدمجين. لم أعدّل main ولم أدمج أي PR.
- يجب على سالم مراجعة diff النهائي وتنسيق الدمج مع PR #92/إثبات Manifest RTL عند دمج التغييرات ذات الصلة.

## 6. النتيجة والتسليم

التغطية الآلية لـ Dashboard وMore نجحت على أحدث رأس PR #99، وإصلاح SideDrawer المستقل نجح على أحدث رأس PR #101. نتائج CI خضراء على exact heads أعلاه.

**حالة التقرير: SUBMITTED.**  
**قرار القبول والدمج:** لسالم وحده.


## Reconciliation update — 2026-12-08

The production SideDrawer RTL work formerly tracked in PR #101 is superseded by current Salem PR #105, which tests the actual SideDrawer view with English/LTR device resources and explicitly sets layout and first-strong text direction on the popup ScrollView and content root. Current exact production HEAD: `aedb1097fe249f31d57de1c4dacfa969a2d04324`; CI run #607 is pending.

The merged-manifest RTL capability and Help Center work formerly tracked in PR #92 are superseded by current-main integration PR #109, exact HEAD `b0bf48f22ce4bfd806506eff7ee21ca231f50f3e`; Android CI run #603 passed. Neither PR is merged. The Dashboard/More test code in this report remains test-only; no production source is included in PR #99.


## Current-main reconciliation — 2026-12-09

تم نقل هذا التقرير كما هو من المسار التاريخي `docs/ai-reports/secondary-chatgpt/AI-011-report.md` إلى المسار التشغيلي الحالي `docs/ai-reports/ali/AI-011-report.md`، مع إبقاء النص والتفاصيل التاريخية أعلاه دون حذف أو إعادة كتابة. المسار القديم لم يعد مستخدماً لتقارير علي الجديدة.

### مزامنة PR #99

- Current main عند المزامنة: `6dfe80a596744859dbf2abd08cd03e43a439f9fd`.
- رأس فرع PR قبل المزامنة: `8e7814a16245537dc8d5c1de7515b813704040b9`.
- تمت المزامنة بدمج main إلى الفرع الحالي عبر merge commit عادي؛ دون rebase أو force-push أو cherry-pick.
- اختبار `DashboardMoreUiTest.kt` بقي محفوظاً من فرع المهمة دون تغيير.
- لا توجد تغييرات إنتاج ضمن PR #99؛ إصلاح SideDrawer الإنتاجي مدمج مسبقاً في main ويظل خارج نطاق هذا PR.
- ملفات PR بعد المصالحة: `app/src/test/java/com/samavod/vod/DashboardMoreUiTest.kt` و`docs/ai-reports/ali/AI-011-report.md`.
- لا يشمل هذا النطاق Prompt 14 UI acceptance ولا QA جهاز فعلي أو OpenList/SAF حي.

### حالة التحقق بعد المصالحة

نتائج CI المذكورة في الأقسام التاريخية أعلاه تخص رؤوسها المحددة ولا تُعد إثباتاً على الرأس الجديد. يلزم تشغيل CI على الرأس المتزامن ثم تحديث هذا القسم بنتيجته الدقيقة قبل إعلان SUBMITTED النهائي.
