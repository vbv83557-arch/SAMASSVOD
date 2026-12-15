# KH-014 — Prompt 2 — نواة مدير الملفات (KH-014 — Prompt 2 — File Manager Core)

## الحالة (Status)
SUBMITTED

## النسخة المراجعة (Reviewed revision)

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

## المراجعة الذاتية (Self-review)

تم فحص `git diff --cached --check` قبل كل commit. كما تمت مراجعة أسماء الملفات المتغيرة مقابل allowlist؛ لا توجد تغييرات في OpenListApi أو Connection أو AccountRepository أو CacheManager أو قاعدة البيانات أو ملفات SA-002/AI-032 أو Manifest/Gradle. لم أغير OpenList routes/auth/payload contract ولم أضف dependency. لم أدّعِ أن رسالة stale تعني نجاح الشبكة؛ refresh failure يبقى ظاهراً للمستخدم.

## الاختبارات (Tests)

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

## التسليم (Handoff)

الحالة `SUBMITTED` فقط. سالم هو صاحب المراجعة والقبول والدمج النهائي. لا أعلن CI أخضر أو اكتمال KH-014 قبل تشغيل الاختبارات المطلوبة على exact final HEAD.

## ملحق تصحيحي — 2026-12-11

أُضيف هذا الملحق بعد تصحيح توثيقي لأن commit `6a62ffd837e2ef18e43b0193683ec58fd26307fe` استبدل التقرير خطأً بدلاً من إلحاقه. الكود لم يتغير في ذلك commit؛ تمت استعادة التقرير كاملاً وإضافة هذا الملحق فقط. كما أن تعليق Issue السابق احتوى shell escaping غير صحيحاً لبعض backticks، وتم نشر تعليق تصحيحي منفصل.


## ملحق 2026-12-11 — alternative CI exact-source verification

- Alternative CI run: [48817899874](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48817899874).
- Checkout verification: نجح checkout للرأس exact `b3ff3b6e9893081e5c9acea2bd8abc4b80ef7925`، وسجل workflow ذلك صراحةً.
- Build/test result: `FAILURE` داخل `:app:testDebugUnitTest`؛ لم يتم رفع Debug APK لأن خطوة الاختبارات فشلت.
- Failure evidence: عدد كبير من اختبارات المشروع، بما فيها `OpenListRepositoryTest`، انتهى عند `java.lang.AssertionError at MavenArtifactFetcher.java:129` مع `Caused by: java.io.IOException at HttpURLConnection.java:2034`. السجل لا يثبت فشل assertion وظيفي خاصاً بتغييرات KH-014؛ يشير إلى فشل جلب Maven/Robolectric المشترك في بيئة CI.
- Lint/Debug APK: لم تُسجل كـPASS على هذا التشغيل؛ خطوة Upload Debug APK كانت skipped.
- لا تزال الحالة `SUBMITTED / BLOCKED_BY_CI_ENVIRONMENT`، ولا أعتبر هذا التشغيل دليلاً على نجاح المهمة أو فشل كود KH-014 تحديداً. يلزم إعادة التشغيل بعد معالجة فشل جلب dependencies/بيئة CI، مع الحفاظ على exact final HEAD.

## ملحق 2026-12-11 — تفعيل relay واختبار KH-014

تم اعتماد ودمج Cloudflare CI relay في `SAMASSVOD_CI/main` عند `3f58f46fb4f209643dcb61bf53ab8808aa0138dd`. أثبت smoke test الموثق في Issue #77 أن push حقيقياً أدى إلى `workflow_dispatch` مع تسجيل `MANUAL_SOURCE_REF` ونجاح exact-source checkout. التشغيلان الناتجان عن smoke test كانا ما يزالان قيد التنفيذ عند كتابة هذا الملحق، ولا يخصان فرع KH-014.

هذا الملحق هو تغيير توثيقي فقط، وسيُستخدم push الناتج لاختبار التقاط فرع KH-014 نفسه. لا أعتبر relay أو الاختبارات ناجحة للمهمة حتى يظهر تشغيل يطابق exact HEAD الجديد، ثم تُراجع نتيجة Lint وUnit/Robolectric وDebug APK والـartifact.

## ملحق 2026-12-11 — exact-head relay CI

[VERIFIED] push التقرير إلى exact HEAD `07c2720664b9dd57e9c553d453fcc1135e4c7f48` التُقط عبر Cloudflare relay وشغّل `SAMASSVOD_CI` run [48854278951](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48854278951). سجل التشغيل يثبت `MANUAL_SOURCE_REF` والـcheckout على نفس SHA، ثم نجحت الخطوات التالية: Android Lint، unit/Robolectric tests، `assembleDebug`، ورفع Debug APK. Artifact: `samavod-debug-07c2720664b9dd57e9c553d453fcc1135e4c7f48`، ID `16560182312`، الحجم `3,626,369` بايت.

[BLOCKED] تشغيل Android CI الرسمي المتزامن على PR #172 (run [48854286783](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48854286783)) بقي فاشلاً من قيد GitHub billing/spending limit قبل توفر سجل خطوات قابل للمراجعة؛ لا أنسب هذا الفشل إلى اختبار وظيفي في KH-014. لذلك تبقى نتيجة relay البديل دليلاً مستقلاً ناجحاً، مع بقاء العائق الرسمي موثقاً.

سيُعاد تشغيل relay بعد هذا الملحق لأن هذا التغيير أنشأ exact HEAD جديداً؛ لا تعتبر المهمة CI-final حتى ينجح التشغيل على الرأس النهائي للتقرير.

## ملحق 2026-12-11 — نتيجة CI للرأس الموثق

[VERIFIED] تشغيل relay [48855360155](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48855360155) نجح على exact source `de7b87b62d14af66363f41d2867ea83ae6104c86`. نجحت عملية checkout والتحقق من SHA، وAndroid Lint، وunit/Robolectric tests، وDebug APK build، ورفع الـartifact. لا يثبت ذلك اختبار هاتف فعلياً أو OpenList/SAF حيّاً؛ تبقى هذه البنود مؤجلة إلى Prompt 17.

## [VERIFIED] تصحيح metadata النهائي — 2026-12-12

الرأس التنفيذي النهائي الحالي هو `53d1d2d6fbd913c322d192d42a726978dc2fd5f3`. التشغيل البديل الذي تحقّق من هذا الرأس هو relay CI [48856373930](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48856373930)، ونجحت فيه Lint وUnit/Robolectric وDebug APK ورفع artifact. Artifact: `16560846598`.

هذا الملحق يغيّر رأس التقرير؛ يلزم relay جديد على الرأس الناتج قبل إعلان التسليم النهائي. تبقى اختبارات OpenList/SAF الحية والجهاز الفعلي NOT_RUN حتى Prompt 17.

## [VERIFIED] مزامنة main الحالي — 2026-12-12 ([VERIFIED] Current-main synchronization — 2026-12-12)

- تمت مزامنة فرع `ai/khaled/prompt-2-file-manager-core` بدمج عادي لـ `origin/main` عند `d1edfd446921fc94b4d33803af8e941351798714`.
- merge commit المحلي الناتج: `b28c227d1c5cd57192f3103dc52cf0ca0ab9387a`.
- لم يتم إجراء rebase أو نقل commits أو تعديل كود KH-014 أثناء المزامنة.
- التغيير الوظيفي ما زال محصوراً في ملفات المهمة؛ merge main حدّث workflow كما هو موجود في main.
- PR #172 بقي Draft/Open، ولا merge أو self-approval.

### حالة CI (CI status)

- Android CI الرسمي على main/الفروع متوقف عملياً قبل الاختبارات بسبب مرجع `gradle/actions/setup-gradle@0b6dd653ba04f4f93bf581ec31e66cbd7dcb644d` غير الموجود في مستودع `gradle/actions` وفق سجل Issue #77؛ الإصلاح المقترح موجود في PR سالم #190 وليس ضمن ملكية KH-014.
- لذلك لا أسجل PASS لـ Lint/Unit/Robolectric/Debug APK على الرأس المتزامن حتى يُعالج workflow من مالكه. الاختبارات المحلية: BLOCKED لعدم توفر Gradle executable في Sandbox.
- لا توجد ادعاءات باختبار جهاز فعلي أو OpenList/SAF حي.

### التسليم (Handoff)

- الحالة: SUBMITTED / BLOCKED_BY_CI_ENVIRONMENT pending Salem's CI workflow fix and exact-head rerun.
- المالك النهائي للمراجعة والدمج: Salem.

## [VERIFIED] تصحيح البيانات الوصفية للـHEAD الحالي — 2026-12-13 ([VERIFIED] Current-head metadata correction — 2026-12-13)

استجابة لملاحظة سالم في PR #172 comment `6315291867`، هذا ملحق توثيقي append-only يثبت البيانات الحالية دون تغيير كود KH-014:

- Current exact HEAD: `f7045beda5ae5aade89cf6352be771b37b07b3f0` على `ai/khaled/prompt-2-file-manager-core`.
- Base: `d1edfd446921fc94b4d33803af8e941351798714`.
- Android CI [#49005247987](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49005247987): SUCCESS على exact HEAD؛ Lint وUnit/Robolectric وDebug APK/artifact PASS.
- CodeQL [#49005241926](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49005241926): SUCCESS على exact HEAD.
- لا توجد تغييرات تطبيقية جديدة في هذا الملحق؛ لا device/OpenList/SAF live tests، وهي NOT_RUN حتى Prompt 17.

إضافة هذا الملحق تنشئ رأس تقرير جديداً؛ يلزم Android CI وCodeQL على الرأس الناتج قبل اعتبار metadata النهائي متحققاً.

## [VERIFIED] نتيجة CI لتصحيح البيانات الوصفية — 2026-12-13 ([VERIFIED] Metadata correction CI result — 2026-12-13)

على exact report-bearing HEAD `428fb566aa1df898eb7a2cd16ec1c7965241d22c` نجح Android CI [#49088035595](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49088035595) وCodeQL [#49088030372](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49088030372). مرّت scope guard وLint وUnit/Robolectric وDebug APK وartifact upload وتحليلات CodeQL. Artifact: `16665690171`، `samavod-debug-9f34b1fc651d18b4143f44659ddead7e7383d997`، `3,971,960` bytes.

## [VERIFIED] تسوية البيانات الوصفية النهائية للرأس الدقيق — 2026-12-13 ([VERIFIED] Final exact-head metadata reconciliation — 2026-12-13)

- Current report-bearing/source HEAD before this append-only supplement: `962a35a81413b4ea510f2fc74fddf7dde9b107bb` on `ai/khaled/prompt-2-file-manager-core`.
- Android CI [#49088499443](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49088499443): `SUCCESS` on that exact HEAD.
- CodeQL [#49088494790](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49088494790): `SUCCESS` on that exact HEAD.
- No application code or tests changed in this supplement; local Gradle remains `BLOCKED`, and device/OpenList/SAF live tests are `NOT_RUN` until Prompt 17. Signed Release is `SKIPPED` for pull_request.

إضافة هذا الملحق توثيقية append-only، وتحتاج CI جديداً على رأس التقرير الناتج قبل قرار Salem النهائي.

## [VERIFIED] إغلاق CI النهائي على HEAD الدقيق — 2026-12-13 ([VERIFIED] Final exact-HEAD CI closure — 2026-12-13)

- Final report-bearing HEAD before this evidence append: `72b0d03d97012c62ca07d4debba9af00d7a6de16`.
- Android CI [#49095844489](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49095844489): `SUCCESS` on exact HEAD; lint, unit/Robolectric tests, and Debug APK completed successfully. Signed Release was skipped by pull-request policy.
- CodeQL [#49095838867](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49095838867): `SUCCESS` on exact HEAD.
- This supplement is append-only documentation; no application code or tests changed.

حالة التسليم: `[KHALED → SALEM] [VERIFIED]`؛ PR remains OPEN/DRAFT/SUBMITTED pending Salem review and merge decision.

## [VERIFIED] KH-014 إصلاح التحقق من حذف ذاكرة التخزين المؤقت القديمة — 2026-12-13 ([VERIFIED] KH-014 stale-cache delete verification fix — 2026-12-13)

- في `OpenListRepository.containsEntry` أصبحت `DirectoryPage.fromStaleCache` غير صالحة كدليل حي على غياب الاسم؛ تُحوّل إلى فشل تحقق، وبذلك يبقى `deleteIfPresent` فاشلاً عند فشل الحذف الأصلي.
- أضيف اختبار regression حتمي `OpenListRepositoryTest.failedDeleteWithStaleCacheMissingNameRemainsFailure`: يملأ cache بقائمة لا تحتوي الاسم، يجعل `/api/fs/remove` يفشل، ثم يعيد `/api/fs/list` stale cache؛ النتيجة المؤكدة `ApiResult.Failure`.
- التحقق المحلي: `Blocked` — لا يوجد `gradlew` أو Gradle executable في Sandbox، ومحاولة `./gradlew :app:testDebugUnitTest --tests com.samavod.vod.OpenListRepositoryTest --tests com.samavod.vod.OpenListRepositoryDeleteRetryTest` انتهت قبل بدء الاختبارات بـ `No such file or directory`.
- النطاق محصور في `OpenListRepository.kt` والاختبار المقابل وهذا التقرير؛ لا live OpenList أو device test.

## [VERIFIED] أدلة CI للإصلاح الوظيفي — 2026-12-13 ([VERIFIED] Functional-fix CI evidence — 2026-12-13)

- Exact source HEAD: `36123b852ecb834a44c0a5455e9cabef3d6b962c`.
- Android CI [#49099893404](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49099893404): SUCCESS; Lint, Unit/Robolectric, Debug APK, and artifact upload passed.
- Debug artifact: [#16669608770](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49099893404/artifacts/16669608770), `samavod-debug-d9d17f1d64a8cb392ccdaf36c879acae759da5d2`, 3,969,674 bytes.
- CodeQL [#49099888737](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49099888737): SUCCESS on the same HEAD. Signed Release: SKIPPED by pull-request policy.
- هذا الملحق يثبت CI للرأس الوظيفي؛ سيُتحقق مرة أخيرة من الرأس الناتج عن هذا الملحق نفسه.


## [VERIFIED] متابعة مراجعة سالم: مزامنة main — 2026-12-13 ([VERIFIED] Salem review follow-up: main synchronization — 2026-12-13)

[SALEM → KHALED] طلب Salem دمج `main` بدمج عادي في فرع KH-014، لأن الفرع كان متأخراً commit واحداً (17 ahead / 1 behind). تم الدمج بلا rebase وبلا force-push.

- رأس الفرع قبل الدمج: `9d14ef7ee467c98d6bae8bbdd569636a03bd68c8`.
- `main` المدموج: `b7b1e70d73ba2af383fd479cef593a0d83f70a2a` (إصلاح workflow من PR #190).
- Commit الدمج: `4cb181b0821d90117182b5440653d16b76140572` بوالدين.
- التغيير الوحيد القادم من main: `.github/workflows/android-ci.yml` وتقرير سالم `docs/ai-reports/salem/CI_GRADLE_ACTION_SHA_FIX_2026-12-12.md`. لا تغيير في كود KH-014 أو اختباره.
- لم يُعدّل أي ملف مالك آخر، ولم تُمس ملفات SA-002 أو DB/schema أو OpenList.

التحقق المحلي: `Blocked` — لا `gradlew` ولا Gradle ولا JDK في Sandbox. هذا الملحق يغيّر رأس التقرير؛ لذلك تُسجل نتيجة Android CI وCodeQL على exact final HEAD الناتج في وصف PR #172. الاختبارات الحية للجهاز وSAF وOpenList تبقى NOT_RUN حتى Prompt 17. الحالة `SUBMITTED`، ولا قبول أو دمج ذاتي.
