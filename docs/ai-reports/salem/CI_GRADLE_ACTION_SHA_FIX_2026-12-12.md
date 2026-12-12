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


---

## ملحق تحقق لاحق — 2026-12-12 / exact HEAD بعد إصلاح Gradle SHA

هذا الملحق يصحح حالة الانتظار أعلاه؛ لم تُحذف الملاحظات التاريخية.

- **Exact source HEAD:** `b072a66cbfd14b8112af09e48e89bb48be820f1b`.
- **Android CI Push:** [run #49002041273](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49002041273) — SUCCESS. اجتازت خطوات checkout وscope guard وJDK 21 وAndroid SDK وSet up Gradle ثم Android Lint + Unit/Robolectric + Debug APK ورفع التقارير/Artifact.
- **Android CI Pull Request:** [run #49002046564](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49002046564) — SUCCESS على SHA نفسه؛ اجتازت خطوات Lint + Unit/Robolectric + Debug APK ورفع Artifact.
- **CodeQL / PR checks:** اكتمل Analyze (actions) وAnalyze (java-kotlin) وCodeQL بنجاح على SHA نفسه.
- **Debug artifact:** #16628836566، `samavod-debug-b072a66cbfd14b8112af09e48e89bb48be820f1b`، الحجم 3,968,461 bytes.
- **Signed Release في PR:** SKIPPED حسب شرط workflow الذي يقصر التوقيع على main؛ لا يُعد هذا فشلاً.
- **Current main baseline:** `d1edfd446921fc94b4d33803af8e941351798714` اجتاز [workflow_dispatch run #49001748738](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49001748738)، بما في ذلك Signed Release APK. Debug artifact #16628387357 (3,963,804 bytes)، Signed Release artifact #16628403033 (2,722,137 bytes).

**تصحيح دقة:** التغيير في هذا PR لا يقتصر على Gradle SHA؛ فهو أيضاً يوسع push trigger إلى `main` و`ai/**`. لم تتغير خطوات البناء أو إصدار Gradle أو شروط التوقيع. لذلك فإن عبارة «لم تتغير triggers» في القسم التاريخي أعلاه غير دقيقة، ويُقرأ هذا الملحق كتوضيح حاكم.

هذه النتائج تثبت نجاح Android CI على exact HEAD المذكور، لكنها لا تعني قبول PR #190 أو دمجه. PR ما زال Draft/Open؛ لا دمج قبل اكتمال طوابير علي وخالد وسعود ومراجعة سالم المستقلة للدفعة.
