# AI-022 — Prompt 11: عزل مقارنة الحسابات والحالات غير المعروفة (AI-022 — Prompt 11: Account comparison isolation and unknown states)

**الحالة:** SUBMITTED  
**المالك:** علي  
**الفرع:** `ai/ali/prompt-11-account-comparison-isolation`  
**الأساس:** `main` عند `af8588652b978bac1f13c7e2c2750d7350774871`  
**نطاق المهمة:** اختبارات فقط + هذا التقرير؛ لا تغييرات إنتاجية أو schema أو OpenList.

## 1. ما فُحص قبل التنفيذ

- قرأت طابور `docs/ALI_AUTONOMOUS_TASK_QUEUE_AR.md` وتكليفات `docs/AI_WORK_ASSIGNMENTS.md` على main، وحددت AI-022 / Prompt 11 باعتبارها المهمة التالية في الطابور.
- راجعت سجل `docs/ISSUE_REGISTER_PROMPTS_0_TO_17_AR.md` ومواصفات Prompt 11، وسجل التدقيق `docs/ai-reports/salem/AI-016-audit.md`.
- راجعت `AccountComparisonSnapshotBuilder` و`AccountComparisonSelection` و`AccountComparisonIndexPolicy` والاختبارات الحالية المرتبطة بها.
- راجعت `ScanDatabase.operationCountForAccount()`، و`operation_scope_known` و`operation_accounts`، واختبارات `OperationQueueTest` و`ScanDatabaseMigrationTest`.
- راجعت PRs المفتوحة ذات الصلة وحدود الملكية. لم ألمس `MainActivity.kt` أو `ScanDatabase.kt` أو ملفات خالد؛ PR #136 يملك تغييرات حالية في MainActivity، ولذلك بقي هذا التكليف معزولاً في ملفات الاختبارات.

## 2. نتائج المراجعة الذاتية

كانت التغطية السابقة تثبت بالفعل:
- إبقاء قيم inventory المجهولة `null` بدلاً من تحويلها إلى صفر، وتمييز inventory الفارغ المعروف كصفر حقيقي.
- عزل snapshots لعدة حسابات، وعدم تغيير snapshot حساب آخر عند تحديث حساب واحد.
- حفظ حالات الاتصال والمصادقة المختلفة، وتصفية الحسابات المستبعدة دون حذفها.
- رفض المقارنة عند غياب فهرس أو عدم اكتماله في الحالات المغطاة سابقاً.
- ربط العمليات بحساب أو أكثر، وإبقاء العمليات غير المعروفة النطاق غير منسوبة.

الفجوة الاختبارية المتبقية التي عالجتها: لا يوجد assertion مباشر على رفض حالات الفهرس الجزئي/الملغى/المجهول، ولا اختبار واحد يجمع عدّ العمليات المشتركة بين الحسابات مع ضمان عدم تسرب العدد عند وجود عملية غير محددة النطاق.

## 3. ما أُنجز

1. أضفت `AccountComparisonOperationOwnershipTest`:
   - عملية مشتركة بين حسابين تُحسب مرة واحدة لكل حساب، مع إزالة تكرار روابط الحسابات.
   - عمليات A وB لا تتسرب إلى حساب ثالث.
   - عملية بلا نطاق حساب تجعل عدد العمليات `null` لكل الحسابات، ولا تُنسب تخميناً لأي حساب.
2. وسّعت `AccountComparisonIndexPolicyTest` للتحقق من رفض `Completed With Errors` و`Cancelled` و`Unknown` و`not_scanned` والحالة الفارغة في طرفي المقارنة.
3. أبقيت التغييرات محصورة في الاختبارات والتقرير. لم أغير الإنتاج أو قاعدة البيانات أو Manifest أو Gradle أو OpenList API.

## 4. الملفات المتغيرة

- `app/src/test/java/com/samavod/vod/AccountComparisonOperationOwnershipTest.kt` — ملف Robolectric جديد.
- `app/src/test/java/com/samavod/vod/AccountComparisonIndexPolicyTest.kt` — تغطية إضافية لحالات الفهرس الجزئي والمجهول.
- `docs/ai-reports/ali/AI-022-report.md` — هذا التقرير.

## 5. الاختبارات ونتائجها

- أضيف اختبارا Robolectric لعزل عدّ العمليات متعددة الحسابات والحالة غير المعروفة.
- أضيف اختبار سياسة واحد يختبر رفض الحالات الجزئية والملغاة والمجهولة.
- اختبارات snapshot وselection وoperation ownership وmigration الموجودة راجعتها ولم أغيرها.
- **لم أشغّل Gradle محلياً** في بيئة التنفيذ هذه.
- **CI على exact report-bearing HEAD: PENDING** عند إعداد هذا التقرير؛ لن أسجل PASS قبل اكتمال GitHub Actions.

## 6. الفرع وPR وCommit

- Branch: https://github.com/vbv83557-arch/SAMASSVOD/tree/ai/ali/prompt-11-account-comparison-isolation
- PR: سيُسجل رابطه بعد فتحه.
- آخر commit قبل هذا التقرير: `7c1f8f43327f901b2c862e395bf3ecbd40944e00`.
- Commit التقرير وHEAD النهائي ونتيجة CI ستضاف إلى وصف PR بعد فتحه. لا يوجد merge أو self-approval.

## 7. المخاطر والمتبقي

- لا يثبت CI اتصال OpenList حياً أو حالة حساب حقيقية؛ لم تُنفذ أي اتصالات حية.
- اختبار UI الفعلي لمحددات A/B وفتح الحساب المختار، وترقية قاعدة بيانات موجودة على جهاز، تبقى ضمن Prompt 17 وفق سجل المشروع.
- يبقى Prompt 11 جزئياً على مستوى QA الحي حتى تنفيذ اختبارات الجهاز والخادم المصرح بها.
- لا توجد تغييرات إنتاجية أو migrations في هذا التسليم.

## 8. الخطوة التالية

تشغيل CI على exact final HEAD، فحص Lint وUnit/Robolectric وDebug APK وartifact، ثم تسليم النتائج إلى سالم للمراجعة المستقلة. بعد ذلك أتابع AI-023 فقط إذا لم يظهر تعارض ملكية أو تكليف أحدث.

**[ALI → SALEM] SUBMITTED — لا أدّعي ACCEPTED أو merge.**


## تحديث تسجيل PR — 2026-12-10 (PR registration update — 2026-12-10)
- Draft PR opened: [#147](https://github.com/vbv83557-arch/SAMASSVOD/pull/147).
- Initial report-bearing HEAD `5c28e4eb99baeec955647f7227fa9aad3b4479d0`; initial exact-head CI [#48523152493](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48523152493) was still running when this append-only correction was prepared. No PASS is inherited or claimed for the new report commit.
- This documentation-only correction triggers a fresh exact-head CI run; PR remains Draft/Open/unmerged, with Salem retaining review and merge authority.


## تصحيح نتيجة CI والتسجيل النهائي — AI-022 / 2026-12-10

- Draft PR: [#147](https://github.com/vbv83557-arch/SAMASSVOD/pull/147)، الفرع `ai/ali/prompt-11-account-comparison-isolation`.
- Exact report-bearing HEAD السابق: `44bd7f8cc6337e01a5eea4446bc0862b26a20cd3`؛ main الأساسي `af8588652b978bac1f13c7e2c2750d7350774871`؛ الفرع 4 ahead / 0 behind.
- CI [#48524030568](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48524030568) SUCCESS على exact HEAD السابق: Android scope guard وLint وUnit/Robolectric وDebug APK وartifact upload PASS. Signed Release SKIPPED في pull_request workflow.
- Debug artifact [#16394212570](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48524030568/artifacts/16394212570)، الحجم 3,855,888 bytes؛ لا ZIP SHA-256 متاح في artifact listing.
- يظل نطاق AI-022 test-only/report-only. يملك AI-022 حصرياً ملفي الاختبار `AccountComparisonIndexPolicyTest.kt` و`AccountComparisonOperationOwnershipTest.kt` والتقرير؛ KH-009 محصور في ملفات UI/state اختبارية منفصلة.
- لا Gradle محلي ولا device/instrumentation/SAF/OpenList live QA. PR #147 يظل Draft/Open/unmerged وUNDER_PRIMARY_REVIEW؛ سالم يحتفظ بقرار القبول والدمج.
- هذا الملحق append-only؛ CI السابق يثبت HEAD المذكور فقط، ويلزم CI جديد على report-bearing HEAD الناتج.
