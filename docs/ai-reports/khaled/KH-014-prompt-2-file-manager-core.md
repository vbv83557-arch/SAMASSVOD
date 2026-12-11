# KH-014 — Prompt 2 — File Manager Core

## Status
SUBMITTED

## Reviewed revision

- Base SHA: `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`
- Implementation branch: `ai/khaled/prompt-2-file-manager-core`
- Implementation HEAD before the report correction: `337ff11748b348f27c6344fd3639b2ae61f2f10c`
- Related issue: [#77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77)
- Draft PR: [#172](https://github.com/vbv83557-arch/SAMASSVOD/pull/172)

## ما فُحص قبل التنفيذ

تمت قراءة `AGENTS.md` و`docs/AI_AGENT_START_HERE_AR.md` و`docs/AI_WORK_ASSIGNMENTS.md` ومواصفات Prompt 2، ثم فحص `main` بعد دمج SA-002 عند base SHA أعلاه، ومسار `MainActivity.fileManager()` و`OpenListRepository` وطبقات epoch/gate/pagination والاختبارات الحالية. التزمت بالـallowlist المنشورة في تعليق Salem رقم `7620214799` ولم أعدل أي ملف من denylist.

## ما أُنجز

1. عند فشل refresh غير الإلغائي، يعيد `OpenListRepository` استخدام stale cache المطابق لمفتاح الحساب والمسار والصفحة والحجم، مع `fromStaleCache=true`. لا يتحول الإلغاء إلى نجاح stale.
2. لا تمسح `MainActivity` القائمة الحالية أثناء refresh. عند فشل refresh مع وجود قائمة معروضة تبقى القائمة موجودة، وتظهر رسالة فشل تحديث واضحة؛ أما الاستجابة الأحدث الناجحة فتستبدلها كالمعتاد.
3. يمنع `RemotePageLoadGate` طلبات load-more بعد صفحة فارغة أو صفحة مكررة لا تضيف أي `path` جديد. يعاد فتح pagination عند بدء listing/search/refresh جديد.
4. أضيفت اختبارات repository باستخدام HTTP محلي اختباري لـstale fallback وعزل الحساب والإلغاء، واختبارات gate وpagination للصفحة الفارغة والمكررة والمختلطة.

## الملفات المتأثرة

- `app/src/main/java/com/samavod/vod/MainActivity.kt`
- `app/src/main/java/com/samavod/vod/OpenListRepository.kt`
- `app/src/main/java/com/samavod/vod/RemotePageLoadGate.kt`
- `app/src/test/java/com/samavod/vod/OpenListRepositoryTest.kt`
- `app/src/test/java/com/samavod/vod/RemotePageLoadGateTest.kt`
- `app/src/test/java/com/samavod/vod/RemotePaginationTest.kt`
- هذا التقرير

## Self-review

تم فحص `git diff --cached --check` قبل كل commit. كما تمت مراجعة أسماء الملفات المتغيرة مقابل allowlist؛ لا توجد تغييرات في OpenListApi أو Connection أو AccountRepository أو CacheManager أو قاعدة البيانات أو ملفات SA-002/AI-032 أو Manifest/Gradle. لم أغير OpenList routes/auth/payload contract ولم أضف dependency. لم أدّعِ أن رسالة stale تعني نجاح الشبكة؛ refresh failure يبقى ظاهراً للمستخدم.

## Tests

- Tested: اختبارات regression المضافة موجودة في `OpenListRepositoryTest`, `RemotePageLoadGateTest`, و`RemotePaginationTest`.
- Tested: `git diff --cached --check` نجح قبل commits.
- Not Tested: Gradle/Unit/Robolectric/Lint/Debug APK محلياً؛ لا يوجد Gradle wrapper ولا executable `gradle` في بيئة Sandbox.
- Deferred / Not Run: OpenList live، SAF provider حي، جهاز Android فعلي، وتجارب RTL على جهاز فعلي؛ مؤجلة إلى Prompt 17 حسب تكليف المشروع.

## CI / APK / Artifact

- التشغيل [48814118350](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48814118350) استهدف exact report-bearing HEAD `337ff11748b348f27c6344fd3639b2ae61f2f10c`.
- النتيجة: `FAILURE / NOT STARTED`؛ لم يبدأ job التنفيذ فعلياً. Annotation GitHub يذكر: `The job was not started because recent account payments have failed or your spending limit needs to be increased.`
- لذلك لا أسجل Unit/Robolectric/Lint/Debug APK كـPASS، ولا يوجد artifact لهذا التشغيل. هذا عائق حسابي خارجي، وليس دليلاً على فشل الاختبارات أو نجاحها.
- التشغيل البديل [SAMASSVOD_CI#1](https://github.com/vbv83557-arch/SAMASSVOD_CI/pull/1) ما زال `OPEN / NOT MERGED / NOT RUNTIME-VERIFIED`، لذلك لا يمكن استخدامه كبديل exact-head حالياً.

## المتبقي والمخاطر

يلزم إعادة تشغيل CI على exact final report-bearing HEAD بعد معالجة قيد billing أو دمج/تحقق مسار CI البديل ذي `source_ref`. كما يلزم استكمال/توسيع اختبارات host integration المطلوبة في التكليف: breadcrumb، فتح المجلد، parent/back، search، load-more، account switch، stale response، وحالات empty/partial/offline/401/403 وRTL/Arabic. لا live OpenList أو هاتف فعلي ضمن هذه المهمة.

## Handoff

الحالة `SUBMITTED` فقط. سالم هو صاحب المراجعة والقبول والدمج النهائي. لا أعلن CI أخضر أو اكتمال KH-014 قبل تشغيل الاختبارات المطلوبة على exact final HEAD.

## ملحق تصحيحي — 2026-12-11

أُضيف هذا الملحق بعد تصحيح توثيقي لأن commit `6a62ffd837e2ef18e43b0193683ec58fd26307fe` استبدل التقرير خطأً بدلاً من إلحاقه. الكود لم يتغير في ذلك commit؛ تمت استعادة التقرير كاملاً وإضافة هذا الملحق فقط. كما أن تعليق Issue السابق احتوى shell escaping غير صحيحاً لبعض backticks، وتم نشر تعليق تصحيحي منفصل.
