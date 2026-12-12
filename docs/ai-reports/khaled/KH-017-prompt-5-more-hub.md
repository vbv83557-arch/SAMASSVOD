# KH-017 — Prompt 5 More Hub Production Integration

## Status
SUBMITTED / IMPLEMENTED_UNVERIFIED / [BLOCKED]

## Reviewed revision
- Base SHA: `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`
- Branch: `ai/khaled/prompt-5-more-hub`
- Allowlist used: new `MoreHubProductionRoutes.kt`, its focused test, and this report.
- Denylist respected: `MainActivity.kt`, `Sections.kt`, `SideDrawer.kt`, `SideDrawerNavigation.kt`, AI-032 presentation/renderer files, OpenList/auth/database/OperationQueue files, and other owners' files.

## Executive summary
فحصت واجهة More Hub الحالية وcontract واجهة AI-032. أُضيف catalog إنتاجي مستقل يربط الوظائف المنفذة فعلياً بمعرّفات `Sections` الموجودة، مع أسماء وأوصاف عربية/إنجليزية، ومنع وجهات placeholder. أُضيفت اختبارات uniqueness وlookup.

نقطة الربط المرئي بقيت محجوبة عمداً: جعل UI AI-032 يستدعي `section=...; renderSection()` يتطلب تعديل `MainActivity.kt` أو ملفات التنقل المحمية/المتداخلة. لذلك لا أصف More Hub المرئي بأنه integrated حتى يحرر سالم نقطة الربط أو يحدد allowlist صريحاً.

## Files changed
- `app/src/main/java/com/samavod/vod/MoreHubProductionRoutes.kt`
- `app/src/test/java/com/samavod/vod/MoreHubProductionRoutesTest.kt`
- هذا التقرير

## Tests
- Not Tested: local Gradle/Android tests؛ لا يوجد Gradle wrapper أو executable Gradle في Sandbox.
- Required CI: Lint, Unit/Robolectric, Debug APK على exact final HEAD.
- Device/OpenList/SAF live tests: NOT_RUN؛ مؤجلة إلى Prompt 17.

## Handoff
- Related issue: #77
- Draft PR: سيُضاف بعد commit/push
- Decision owner: Salem
- Required next action: تحديد مالك/ملف نقطة الربط مع AI-032 ثم تحديث catalog/host adapter واختبار كل وجهة.

## تصحيح أدلة CI — 2026-12-11

[VERIFIED] implementation HEAD `37af5ad9fb3d1ed2b6a6e04487d9c1c2c1cc9e5f` اجتاز relay CI run [48863507030](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48863507030): Lint، Unit/Robolectric، Debug APK وartifact upload PASS. Artifact الصحيح: `16565236170`، `samavod-debug-37af5ad9fb3d1ed2b6a6e04487d9c1c2c1cc9e5f`، حجم `3,628,715` بايت.

إضافة هذا التصحيح تُنشئ رأس تقرير جديداً، لذلك يلزم CI جديد على الرأس النهائي قبل اعتبار التقرير متحققاً نهائياً. تبقى نقطة الربط المرئي محجوبة كما هو موضح أعلاه؛ لا أصف المهمة مكتملة وظيفياً ولا أعلن ACCEPTED.

### exact-head CI بعد تصحيح التقرير

[VERIFIED] report-bearing predecessor `ce5bea800fcb088f47c6f348d1efba4bed52f8bd` اجتاز CI run [48864544424](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48864544424): Lint، Unit/Robolectric، Debug APK وartifact upload PASS. Artifact: `16566504931`، الحجم المسجل في run، وSigned Release غير مطلوب في relay PR validation.

### تصحيح artifact الأخير

المرجع الصحيح من API للـrun `48864544424` هو artifact `16565400504`، باسم `samavod-debug-ce5bea800fcb088f47c6f348d1efba4bed52f8bd` وحجم `3,628,719` بايت. الرقم السابق `16566504931` غير صحيح ولا يُعتمد.

## [BLOCKED] CI migration dispatch note — 2026-12-12

وفق قرار سالم في Issue #77، أصبح `SAMASSVOD_CI` المرجع الوحيد للتحقق من Android PRs. محاولة تشغيل `private-source-android-ci.yml` يدوياً على الرأس السابق `8365c7808626c953af28d481f5702cff809a9d2c` رُفضت من GitHub بـHTTP 403: `Resource not accessible by integration`. هذا الملحق توثيقي فقط ولا يغير host wiring أو `MainActivity.kt` أو ملفات التنقل المشتركة.

سيتم استخدام push webhook على هذا الفرع للتحقق من الرأس التقريرّي الناتج. يبقى host/UI wiring `[BLOCKED]` حتى تحديد ملكية `MainActivity.kt` وتسلسل الدمج.

## [BLOCKED] CI run 48960655245 — dependency throttling — 2026-12-12

تم تشغيل `SAMASSVOD_CI` على exact source ref `4f28c49fa32da093c1e4bd2bca6dbf93c25e10cc` عبر push webhook. تحقق workflow من checkout ثم وصل إلى Gradle، لكنه فشل قبل اكتمال Lint/Unit/Robolectric/assembleDebug بسبب `HTTP 429 Too Many Requests` من Maven Central أثناء تنزيل dependency. لا يوجد assertion أو compile أو lint failure مثبت، ولم يُرفع APK artifact. محاولة rerun المباشر رُفضت بـHTTP 403 `Resource not accessible by integration`؛ ستتم إعادة المحاولة عبر push webhook على هذا التقرير التوثيقي فقط.
