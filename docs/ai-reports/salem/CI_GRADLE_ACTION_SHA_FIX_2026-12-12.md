# تقرير سالم — إصلاح مرجع Gradle Action في Android CI

**التاريخ:** 2026-12-12  
**المستودع:** vbv83557-arch/SAMASSVOD  
**PR:** #190  
**الفرع:** `ai/salem/android-ci-team-branches-2026-12-12`

## السبب المثبت
كان ملف `.github/workflows/android-ci.yml` يشير إلى:

`gradle/actions/setup-gradle@0b6dd653ba04f4f93bf581ec31e66cbd7dcb644d`

المرجع طوله 40 خانة، لكنه غير موجود كـ commit في مستودع `gradle/actions` (GitHub API أعاد `No commit found for SHA`). لذلك كان المرجع غير صالح، رغم أن اسم الـ Action موجود ضمن قائمة السماح.

## الإصلاح
استبدال المرجع فقط بـ commit صالح ومثبت بالكامل:

`gradle/actions/setup-gradle@e8fca55a592a1b6a1217db26eec54c8faaf5aceb`

تم التحقق من GitHub API أن هذا هو commit الخاص بإصدار `gradle/actions v6.5.0`، وأن الملف `setup-gradle/action.yml` موجود في ذلك المرجع. لم تتغير خطوات Android أو إصدار Gradle المحدد أو triggers أو إعدادات التوقيع.

## التغيير في هذا التسليم
- `c6489d25003e1ce2dda41c7f2e9ef7c5a9189b61` — إصلاح مرجع setup-gradle.
- يبقى توسيع push trigger إلى `main` و`ai/**` كما هو في PR #190.
- تبقى pull_request إلى main وworkflow_dispatch كما هما.

## التحقق
- [x] التحقق من أن SHA القديم غير موجود في مستودع Gradle.
- [x] التحقق من أن SHA الجديد موجود كـ commit كامل.
- [x] التحقق من وجود تعريف Action في SHA الجديد.
- [ ] CI على HEAD النهائي بعد إضافة هذا التقرير — بانتظار GitHub Actions.
- [ ] مراجعة نتيجة Lint وUnit/Robolectric وDebug APK؛ لا يُدّعى نجاحها قبل ظهور نتيجة فعلية.

## القرار
لا دمج قبل نجاح CI على exact final HEAD ومراجعة نتيجة التشغيل. لا تغيير في كود التطبيق أو قاعدة البيانات أو التوقيع أو OpenList.
