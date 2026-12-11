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
