# KH-013 — Prompt 1: Dashboard data aggregation

## Status

SUBMITTED

## Reviewed revision

- Base SHA: `3be0aebb24138d923d5f5df991b2d7d2de3e9b99`
- Branch: `ai/khaled/prompt-1-dashboard-data`
- Scope: عقد وتجميع بيانات Dashboard واختبارات JVM فقط
- Owner: Khaled

## Executive summary

أضيف عقد بيانات مستقل للـDashboard يميز حالات الحساب والجلسة والفهرس والملفات والعمليات والتخزين. يعتمد العقد على قيم يمررها مصدر التطبيق ولا يولد أرقاماً أو سعة خادم غير موجودة.

يعالج العقد فجوة `TEMP` بتوفير `hasSuccessfulIndex` و`lastIndexedAtMillis` كمدخلين منفصلين. وجود سجل scan عابر لا يكفي لإثبات توفر فهرس صالح.

لم يتغير `MainActivity.kt` أو `ScanDatabase.kt` أو أي ملف UI. نقطة الربط مع الواجهة مخصصة لـAI-029 وفق قرار سالم في Issue #77.

## Files changed

- `app/src/main/java/com/samavod/vod/DashboardData.kt`
- `app/src/test/java/com/samavod/vod/DashboardDataTest.kt`
- `docs/ai-reports/khaled/KH-013-prompt-1-dashboard-data.md`

## Implemented contract

`DashboardDataBuilder` ينتج نموذجاً immutable يتضمن:

- `DashboardAccountState`: لا حسابات، حسابات بلا حساب نشط، أو حساب نشط بمعرفه وعنوانه واسمه.
- `DashboardSessionState`: Connected وConnecting وOffline وSessionExpired وError.
- `DashboardIndexState`: Empty وIndexing وUpToDate وStale وFailed وOffline.
- `DashboardFilesState`: Empty وUnavailable وReady مع file count وfolder count وindexed bytes.
- `DashboardOperationsState`: None وActive وFailed وCompleted.
- `DashboardStorageState`: NoIndexedStorage أو IndexedStorage. لا توجد quota أو capacity غير مسندة إلى مصدر.

ترتيب أولوية حالات الفهرس هو Offline ثم Indexing ثم Failed ثم Empty عند غياب فهرسة ناجحة، وبعدها freshness بحسب `staleAfterMillis`. حالات العمليات النشطة تسبق الفشل والإكمال حتى لا تظهر العملية الجارية كعملية مكتملة.

## Tests

أضيفت اختبارات JVM تغطي:

- عدم وجود الحسابات والحسابات دون حساب نشط والحساب النشط.
- الفصل بين TEMP-only/غياب الفهرسة الناجحة وبين الفهرس المتاح.
- Offline وIndexing وFailed وUpToDate وStale.
- Empty وUnavailable وReady للملفات.
- عدم اختلاق storage quota أو أرقام سالبة.
- أولوية Running/Waiting/Paused على Failed وCompleted.
- قابلية بناء النموذج في حالة Offline دون UI أو شبكة.

## Verification

- Tested: `git diff --check` على محتوى المستودع الموجود؛ لم تظهر أخطاء whitespace في الملفات المتتبعة.
- Tested: فحص وجود الملفين الجديدين وحصر `git status` بهما قبل التقرير.
- Tested in CI run `48576611278` on initial HEAD `ab89f3aa540787b2f363dda1eb9aa94a5ce290e7`: Lint completed, but Unit tests failed because the test expected `IndexedStorage(0L)` while the contract correctly returns `NoIndexedStorage` for zero bytes.
- Fixed after CI: `DashboardDataTest.invalidOrMissingFileMetricsAreUnavailableAndNeverInvented` now expects `NoIndexedStorage` for zero bytes.
- Tested in CI run `48585476707` on exact final HEAD `d7f8bfdb72b69de0d8f2022ac57ad4b88199d5ae`: Android scope guard, Lint, Unit/Robolectric, Debug APK, and artifact upload passed. Signed Release APK was skipped for the pull-request workflow.
- Debug artifact: `16425460269`, `samavod-debug-4aaf3a9a8f290e8a4855299e7be0bcb9f2249c22`, 3,895,915 bytes.
- Tested in CI run `48586565046` on exact report-bearing HEAD `0681d9ffd9839fc70419f5ae23679f2880cb5d6b`: Android scope guard, Lint, Unit/Robolectric, Debug APK, and artifact upload passed. Signed Release APK was skipped for the pull-request workflow.
- Debug artifact: `16425361215`, `samavod-debug-d22ecd930f7df59f3ef47e590fc50831593651b1`, 3,899,650 bytes.
- Not Tested locally: Gradle Unit/Robolectric، Android Lint، compile، وDebug APK؛ لا يوجد `gradlew` أو Gradle نظامية في بيئة التنفيذ الحالية.
- Not Tested: هاتف Android فعلي، OpenList حي، SAF حي، playback واقعي؛ هذه الاختبارات مؤجلة إلى Prompt 17.
- Deferred: wiring داخل `MainActivity.kt` واختبارات rendering/navigation؛ الملف مشترك مع UI ownership وليس ضمن allowlist KH-013.

## Ownership and integration boundary

ملفات `MainActivity.kt` و`ScanDatabase.kt` و`DashboardConnectionPresentation.kt` وملفات UI الحالية لم تُعدّل. يستهلك AI-029 العقد من `DashboardData.kt` ويملك adapter والعرض ضمن ملفاته المصرح بها. إذا ظهر اختلاف في contract، يتوقف integration point وحده ولا يُعاد تعريف العقد في فرع UI.

## Handoff

- Coordination issue: https://github.com/vbv83557-arch/SAMASSVOD/issues/77
- Base main: `3be0aebb24138d923d5f5df991b2d7d2de3e9b99`
- Draft PR: سيُفتح بعد commit والمراجعة الذاتية.
- Decision owner: Salem
- Delivery state: SUBMITTED، وليست ACCEPTED أو MERGED.
