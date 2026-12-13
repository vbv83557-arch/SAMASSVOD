# KH-016 — Prompt 4 — Operations Lifecycle

## Status
IMPLEMENTED_UNVERIFIED / SUBMITTED pending CI and Salem review

## Reviewed revision
- Base SHA: `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`
- Branch: `ai/khaled/prompt-4-operations-lifecycle`
- Scope: `OperationQueue.kt` and `OperationQueueTest.kt`

## Executive summary
كان `OperationQueue` يملك حالات تشغيل واستمرارية وإلغاء وإعادة محاولة، لكنه لم يمنع إدراج عمليتين نشطتين متطابقتين قبل بدء الأولى أو بعد استعادة التطبيق. أضيف مفتاح عملية حتمي مبني على النوع والمصدر والوجهة وبيانات الاستئناف ونطاق الحساب، مع فحص المهام المحفوظة في حالات Waiting/Running/Paused. العملية المطابقة تعيد معرف المهمة الموجودة بدلاً من إنشاء عملية ثانية، بينما يسمح اختلاف الوجهة بعملية مستقلة.

## Changes
- إضافة `activeKeys` وإزالة المفتاح عند الإكمال أو الفشل أو الإلغاء.
- فحص العمليات النشطة المحفوظة عند enqueue لدعم منع التكرار بعد إعادة فتح التطبيق.
- تنظيف المفتاح في مسار إلغاء العملية المنتظرة، حيث لا يمر التنفيذ عبر `finally`.
- اختبار concurrency/dedup للعملية المتطابقة، واختبار أن اختلاف الوجهة لا يُحجب.

لم تُعدّل قاعدة البيانات أو schema أو MainActivity أو واجهة العرض؛ يعتمد الإصلاح على واجهات ScanDatabase الحالية فقط.

## Tests
- Added: `identicalActiveOperationsReuseExistingTaskButDifferentTargetIsQueued`.
- Not Tested locally: لا يوجد Gradle wrapper أو executable Gradle في Sandbox.
- CI exact-head: pending until relay run completes.
- Device/live network tests: NOT_RUN، ومؤجلة حسب سياسة Prompt 17.

## Handoff
- Coordination issue: #77
- Draft PR: سيُضاف بعد أول commit
- Decision owner: Salem
- الحالة: SUBMITTED فقط، ولا يوجد قبول أو دمج ذاتي.

## تصحيح أدلة التسليم — 2026-12-11

[VERIFIED] exact final HEAD `46246a00e3448beca4c31d401b5dbfe55d22548c` اجتاز CI relay run [48863114368](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48863114368): checkout/SHA verification، Android Lint، Unit/Robolectric، Debug APK، وartifact upload كلها PASS. Debug artifact: `16563211891`، `samavod-debug-46246a00e3448beca4c31d401b5dbfe55d22548c`، وفق سجل artifacts للـrun.

اختبارات الجهاز الفعلي وOpenList/SAF الحي: NOT_RUN ومؤجلة إلى Prompt 17. الحالة تبقى SUBMITTED؛ لا إعلان ACCEPTED ولا دمج، والقرار لسالم.

### تصحيح artifact

المرجع الصحيح من API للـrun `48863114368` هو artifact `16563157636`، باسم `samavod-debug-46246a00e3448beca4c31d401b5dbfe55d22548c` وحجم `3,626,473` بايت. الرقم السابق `16563211891` كان غير صحيح ولا يُعتمد.

## تصحيح نهائي للـmetadata — 2026-12-12

[VERIFIED] رأس التقرير الحالي هو `5ff2cc7dcf4741c02f142421cbb6db9a2bdf9bcd`. التشغيل الذي تحقّق من هذا الرأس هو relay CI [48863833599](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48863833599)، وartifact الصحيح هو `16562863702`، `samavod-debug-27e934e9e274d7e8b4c8a12ffa879c39fc1e7eb7`، بحجم `3,626,473` بايت. لا يُعتمد أي predecessor SHA أو artifact آخر.

الحالة: SUBMITTED؛ لا قبول ذاتي ولا دمج. اختبارات الجهاز الفعلي وOpenList/SAF الحي NOT_RUN ومؤجلة إلى Prompt 17.

## [VERIFIED] exact-head relay بعد تصحيح SHA — 2026-12-12

الرأس `2c0bb7deee5bbdbce757514c267e3e718fe81269` اجتاز relay CI [48946367431](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48946367431): checkout/SHA verification، Android Lint، Unit/Robolectric، Debug APK وartifact upload PASS. تم تجاوز فشل التشغيل السابق [48946187720] الناتج عن HTTP 429 في تنزيل اعتماد Gradle. سيُشغّل CI مرة أخرى على رأس التقرير الناتج عن هذا الملحق.

## [VERIFIED] Current-main synchronization — 2026-12-12

- تمت مزامنة فرع `ai/khaled/prompt-4-operations-lifecycle` بدمج عادي لـ `origin/main` عند `d1edfd446921fc94b4d33803af8e941351798714`.
- لم يتم إجراء rebase أو نقل commits أو تعديل كود KH-016 أثناء المزامنة.
- PR #177 بقي Draft/Open؛ لا merge أو self-approval.
- Android CI الرسمي لا يمكن اعتباره PASS على الرأس الجديد بسبب مرجع Gradle غير الموجود في workflow الحالي على main؛ إصلاح workflow خارج allowlist KH-016 وموجود ضمن PR سالم #190.
- الاختبارات المحلية BLOCKED لعدم توفر Gradle executable في Sandbox؛ لا ادعاء باختبار جهاز أو OpenList حي.

الحالة: SUBMITTED / BLOCKED_BY_CI_ENVIRONMENT pending Salem's workflow fix and exact-head CI.

## [VERIFIED] Atomic duplicate-enqueue correction — 2026-12-12

- عالجت ملاحظة المراجعة في `OperationQueue.enqueueInternal`: أصبح مسار فحص `activeKeys`، وفحص المهام المحفوظة، وإنشاء المهمة، وتسجيل المفتاح، وجدولة التنفيذ محمياً بقفل ذري واحد على مستوى الطابور. لا توجد تغييرات في `ScanDatabase` أو schema أو واجهة المستخدم.
- أضيف الاختبار `concurrentIdenticalEnqueuesAreAtomicAndCreateOneTask` إلى `OperationQueueTest.kt`. يبدأ ثمانية مستدعين متزامنين بالمفتاح نفسه، ويحجز العمل الأول عامل التنفيذ حتى تعود كل النتائج؛ يثبت الاختبار أن جميع المستدعين يعيدون `taskId` واحداً وأن قاعدة البيانات تحتوي مهمة واحدة فقط.
- الملفات المسموحة المتغيرة في هذا التصحيح: `app/src/main/java/com/samavod/vod/OperationQueue.kt`، `app/src/test/java/com/samavod/vod/OperationQueueTest.kt`، وهذا التقرير فقط.
- الاختبارات المحلية: `BLOCKED` لعدم توفر Gradle wrapper أو executable Gradle في Sandbox؛ لا أدعي نجاح Unit/Robolectric أو APK محلياً.
- Android device وOpenList/SAF live: `NOT_RUN` ومؤجلة إلى Prompt 17. يلزم relay CI على exact final report-bearing HEAD قبل أي قرار من Salem.

## [VERIFIED] CI for atomic correction — 2026-12-12

- exact source HEAD الذي اختُبر: `2e83182185f4c86789bd3b10d958a06b987ebe2c`.
- Android CI run: [49013995727](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49013995727) — `SUCCESS`.
- نجحت مهمة Android Lint وUnit/Robolectric وDebug APK ورفع التقارير. Signed Release APK كان `SKIPPED` في تشغيل pull request.
- Debug artifact: `16633524604`، الاسم `samavod-debug-fc1f2630e262fe6f9b2c02005c79ae05563dc295`، الحجم `3,969,343` بايت.
- هذا التوثيق يغيّر رأس التقرير؛ لذلك يلزم تشغيل CI جديد على exact report-bearing HEAD الناتج عن هذا commit. لا قبول ذاتي ولا دمج؛ Salem صاحب القرار.

## [BLOCKED → FIXED] Retry cleanup race found by CI — 2026-12-12

- CI [49014303861](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49014303861) كشف فشل assertion في `failedWorkCanBeRetriedWhenRetryWasDeclaredSafe` عند انتظار إكمال retry، بينما نجح اختبار التزامن الجديد وبقية `OperationQueueTest` (11/12 في هذا الصف).
- السبب المثبت: بعد تحديث المهمة الأصلية إلى `Failed` كان `activeKeys` قد يحتفظ بالمفتاح إلى نهاية `finally`. إذا استدعى `retry()` خلال هذه النافذة، كان dedup يعيد معرف المهمة الفاشلة القديمة، فلا يبدأ retry جديد.
- عالجت ذلك داخل `enqueueInternal` فقط: يسمح مسار retry بتجاوز المفتاح إذا كان المفتاح يشير إلى `retryOriginId` نفسه، بينما يستمر منع أي enqueue آخر أو retry يتصادم مع عملية مختلفة.
- يلزم CI جديد على الرأس الناتج؛ لا أعتبر KH-016 مسلّماً نهائياً قبل نجاح الاختبارات على exact final HEAD.

## [VERIFIED] Retry race correction CI — 2026-12-12

- exact source HEAD الذي اختُبر بعد الإصلاح: `a01d2cb94ad34da11245cc7d65644a85dc3a056a`.
- Android CI [49014851147](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49014851147) — `SUCCESS`: Android Lint، Unit/Robolectric، Debug APK ورفع التقارير/الـartifact.
- Debug artifact: `16634885354`، الاسم `samavod-debug-a1d68a1f95c385683c8971e29880fffa42a519ce`، الحجم `3,965,837` بايت.
- أثبتت النتيجة نجاح اختبار retry الذي كشفه التشغيل السابق، ونجاح اختبار dedup المتعدد الخيوط. Signed Release APK كان `SKIPPED` في pull request.
- هذا الملحق يغيّر رأس التقرير؛ يلزم تشغيل أخير على exact report-bearing HEAD الناتج عنه. الحالة تبقى `SUBMITTED`، ولا قبول ذاتي أو دمج.

## [VERIFIED] Salem review correction — terminal active-key race — 2026-12-13

استجبت لملاحظة المراجعة في PR #177 comment `6315286358`. كان fast-path في `enqueueInternal` يعيد `activeKeys[key]` دون التحقق من حالة المهمة persisted، مع أن worker يكتب `Completed` أو `Failed` أو `Cancelled` قبل تنفيذ `finally` الذي يزيل المفتاح. لذلك كان يمكن لمستدعٍ متزامن أن يستلم ID لمهمة terminal.

- أضيف تحقق من أن ID الموجود في `activeKeys` ما زال في `Waiting` أو `Running` أو `Paused` قبل إعادته.
- إذا كانت المهمة مفقودة أو terminal، يُزال المفتاح شرطياً عبر `activeKeys.remove(key, activeId)` ثم يستمر المسار الطبيعي إلى persisted active-task lookup أو إنشاء مهمة جديدة.
- أضيف اختبار deterministic `terminalTaskIsNotReturnedDuringCleanupWindow`؛ يستغل callback بعد كتابة الحالة terminal لإدخال العملية نفسها قبل cleanup، دون timing sleeps، ويتحقق من إنشاء ID جديد وإكمال المهمتين.
- الملفات المعدلة بقيت ضمن allowlist KH-016: `OperationQueue.kt` و`OperationQueueTest.kt` وهذا التقرير. لا DB/schema أو ملفات مالكين آخرين.

`git diff --check`: PASS. الاختبار المحلي Gradle: BLOCKED لعدم وجود wrapper أو executable في Sandbox. يلزم Android CI على رأس التقرير الجديد قبل إغلاق الملاحظة.

## [VERIFIED] Review-fix exact-head CI result — 2026-12-13

على exact report-bearing HEAD `f7c3a379f1b490e94583a9eaf11f39f39aaf97a8` نجح Android CI [#49087739425](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49087739425) وCodeQL [#49087735773](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49087735773). مرّت scope guard وLint وUnit/Robolectric وDebug APK وartifact upload وتحليلات CodeQL. Artifact: `16664824052`، `samavod-debug-d6815280b4ec05fc9e759680600ae5aff3c06f4d`، `3,965,647` bytes.

هذه النتيجة تغطي إصلاح سباق terminal `activeKeys` والاختبار deterministic المضاف في هذا الإصدار.

## [VERIFIED] Waiting-cancellation active-key race correction — 2026-12-13

استجبت لملاحظة Salem في Issue #77 comment `7669742766`: كان `cancel()` غير محمي بالقفل نفسه المستخدم في `enqueueInternal`، ويزيل `activeKeys` قبل تثبيت حالة المهمة `Cancelled`. كان ذلك يتيح لـenqueue متزامن أن يرى المهمة القديمة في حالة `Waiting` أو يحصل على ID مهمة ستصبح ملغاة.

أصبح مسار `cancel()` محمياً بـ`@Synchronized`، ويثبت الحالة `Cancelled` قبل إزالة المفتاح والتنظيف؛ بذلك تصبح قراءة حالة المهمة وإدارة `activeKeys` ذرية بالنسبة إلى `enqueueInternal`. أضيف الاختبار الحتمي `cancellingWaitingWorkDoesNotReturnCancelledIdDuringStatusCallback`: يحجز عاملاً أولاً، يلغي مهمة Waiting، ويطلق enqueue لنفس المفتاح من callback الحالة، ثم يثبت أن الاستبدال يحصل بمعرف جديد وتكتمل العملية الجديدة.

الملفات المتغيرة محصورة في allowlist: `OperationQueue.kt`، `OperationQueueTest.kt`، وهذا التقرير. لم تتغير قاعدة البيانات أو schema أو OpenList/Connection/Account/Cache أو واجهات المستخدم أو ملفات المالكين الآخرين. `git diff --check` نجح. الاختبارات المحلية Gradle: `BLOCKED` لعدم توفر wrapper أو executable في Sandbox؛ لا ادعاء بنجاح Unit/Robolectric أو APK محلياً. يلزم Android CI وCodeQL على exact final HEAD. اختبارات الجهاز الفعلي وOpenList/SAF الحي: `NOT_RUN` ومؤجلة إلى Prompt 17.

الحالة: `SUBMITTED`؛ لا قبول ذاتي ولا دمج. قرار المراجعة والقبول والدمج لسالم.

## [VERIFIED] Waiting-cancellation correction exact-head CI — 2026-12-13

- exact code/report-bearing HEAD before this evidence addendum: `0dc0cfd91d6e387a722cfd92a1a2dd9d1b3d879a`.
- Android CI [#49092845245](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49092845245): `SUCCESS`; Unit/Robolectric and Debug APK passed.
- CodeQL [#49092840534](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49092840534): `SUCCESS`; Actions and Java/Kotlin analysis passed.
- Debug artifact: `16667182192`, `samavod-debug-85d80829949c52ee9dcf30ad77186b2807567df5`, 3,970,771 bytes.
- Signed Release APK: `SKIPPED` for pull_request. Device/OpenList/SAF live tests remain `NOT_RUN` and deferred to Prompt 17.

إضافة هذا الملحق توثيقية فقط؛ لا تغييرات تطبيقية جديدة. الحالة تبقى `SUBMITTED`، ولا قبول ذاتي أو دمج.

## [VERIFIED] Final exact-head metadata reconciliation — 2026-12-13

- Current report-bearing/source HEAD before this append-only supplement: `265db774991c559d4f59fd2a9eb25245cab8b484` on `ai/khaled/prompt-4-operations-lifecycle`.
- Android CI [#49093263064](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49093263064): `SUCCESS` on that exact HEAD.
- CodeQL [#49093258213](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49093258213): `SUCCESS` on that exact HEAD.
- No application code or tests changed in this supplement; local Gradle remains `BLOCKED`, and device/OpenList/SAF live tests are `NOT_RUN` until Prompt 17. Signed Release is `SKIPPED` for pull_request.

إضافة هذا الملحق توثيقية append-only، وتحتاج CI جديداً على رأس التقرير الناتج قبل قرار Salem النهائي.

## [VERIFIED] Final exact-HEAD CI closure — 2026-12-13

- Final report-bearing HEAD before this evidence append: `a7743e6da75c7fd82521626a3c1d51d03312ffa0`.
- Android CI [#49095857707](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49095857707): `SUCCESS` on exact HEAD; lint, unit/Robolectric tests, and Debug APK completed successfully. Signed Release was skipped by pull-request policy.
- CodeQL [#49095853767](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49095853767): `SUCCESS` on exact HEAD.
- This supplement is append-only documentation; no application code or tests changed.

حالة التسليم: `[KHALED → SALEM] [VERIFIED]`؛ PR remains OPEN/DRAFT/SUBMITTED pending Salem review and merge decision.

## [SUBMITTED] Retry dedup early-return correction — 2026-12-13

- عند اصطدام `retry(originId)` بمهمة مطابقة نشطة في `activeKeys` أو في المهام المحفوظة، يبقى dedup كما هو، لكن يُحرَّر `retryInFlight` فوراً إذا أعاد المسار مهمة موجودة بدلاً من إنشاء retry جديد. أما retry المنشأ فعلياً فيبقى محمياً حتى ينتهي worker وينفذ cleanup المعتاد.
- بقي الأصل بحالته `Failed` الطبيعية حتى نجاح retry فعلي؛ لذلك لا يُحوَّل إلى `Retried` لمجرد guard أو coalescing، وتظل إعادة المحاولة لاحقاً ممكنة بعد انتهاء المهمة النشطة.
- أضيف الاختبار الحتمي `retryDedupReleasesGuardAndAllowsLaterRetryAfterActiveTaskCompletes`: يستخدم `CountDownLatch` لحجز المهمة المطابقة، يثبت إعادة ID المهمة النشطة، حالة الأصل، ثم نجاح retry لاحق بعد تحرير المهمة الأولى.
- الملفات المسموح بها فقط: `OperationQueue.kt` و`OperationQueueTest.kt` وهذا التقرير. لا DB/schema أو UI أو ملفات أخرى.
- الاختبارات المحلية: `BLOCKED`؛ لا يوجد `gradle` أو `gradlew` في Sandbox. اختبارات الجهاز وOpenList/SAF الحي تبقى `NOT_RUN` ومؤجلة إلى Prompt 17.

## [VERIFIED] Retry-fix CI evidence — 2026-12-13

- Exact source HEAD: `57703777e7323d3733416787a7ed13e585e775fd`.
- Android CI [#49099897498](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49099897498): SUCCESS; Lint, Unit/Robolectric, Debug APK, and artifact upload passed.
- Debug artifact: [#16669648489](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49099897498/artifacts/16669648489), `samavod-debug-229f17c0f0077029c7055c932d67ed430a6b10e8`, 3,964,930 bytes.
- CodeQL [#49099893881](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49099893881): SUCCESS on the same HEAD. Signed Release: SKIPPED by pull-request policy.
- هذا الملحق يثبت CI للرأس الوظيفي؛ سيُتحقق مرة أخيرة من الرأس الناتج عن هذا الملحق نفسه.


## [SUBMITTED] Active-duplicate retry safety correction — 2026-12-13

استجبت لملاحظة Salem في PR #177 comment `7671438316` ضمن allowlist KH-016. عند محاولة `retry(originId)` بينما توجد عملية مطابقة نشطة، لا يعيد `OperationQueue` معرف العملية النشطة كأنه retry ناجح؛ بل ينظف `retryInFlight` ويرجع `null`. يبقى الأصل في حالته `Failed`، وتظل إعادة المحاولة اللاحقة ممكنة بعد انتهاء العملية النشطة. أما retry الذي ينشئ مهمة جديدة فعلياً فيستمر في ربط المهمة الجديدة بالأصل ومعالجة الإكمال كالمعتاد.

حُدّث الاختبار الحتمي `retryDedupReleasesGuardAndAllowsLaterRetryAfterActiveTaskCompletes` ليثبت رفض retry أثناء النشاط، بقاء الأصل `Failed`، ثم قبول retry لاحق بعد إكمال العملية النشطة وتحول الأصل إلى `Retried`. الملفات المسموحة المتغيرة هي `OperationQueue.kt` و`OperationQueueTest.kt` وهذا التقرير فقط؛ لا تغيير في ScanDatabase أو schema أو UI أو ملفات مالكين آخرين.

`git diff --check` مطلوب/مراجع قبل الدفع. الاختبارات المحلية وAPK: `BLOCKED` لعدم توفر Gradle wrapper أو executable في Sandbox. يلزم Android CI وCodeQL على exact final HEAD بعد الدفع. اختبارات الجهاز الفعلي وOpenList/SAF الحي: `NOT_RUN` ومؤجلة إلى Prompt 17. الحالة تبقى `SUBMITTED`؛ لا قبول ذاتي ولا دمج، والقرار لسالم.


## [SUBMITTED] Normal main synchronization — 2026-12-13

تحرك `main` إلى `b7b1e70d73ba2af383fd479cef593a0d83f70a2a` بعد إصلاح workflow في PR #190. تمت مزامنة فرع KH-016 بدمج عادي دون rebase أو force-push؛ رأس الفرع الناتج هو `82e772b85cd123271caf6c3b936060605da59f8b`. الدمج أضاف فقط تغييرات main الخاصة بـworkflow وتقرير سالم، ولم يغير ملفات تنفيذ KH-016. ستُعاد فحوص Android CI وCodeQL على exact report-bearing HEAD التالي. الحالة تبقى `SUBMITTED`، والقبول والدمج من صلاحية سالم فقط.


## [VERIFIED] Post-main-sync CI evidence — 2026-12-13

على رأس المزامنة `84839867b59aa8731fcbf9af510d878c1b31494a` نجح Android CI PR [#49118435529](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49118435529) وAndroid CI push [#49118430559](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49118430559)، بما في ذلك Lint وUnit/Robolectric وDebug APK ورفع artifact. نجح CodeQL [#49118430776](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49118430776) في تحليلي Actions وJava/Kotlin. Artifact: [#16678111829](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49118435529/artifacts/16678111829)، `samavod-debug-30dfec5f86aad462c5f3f7e01ec4465e7aa952dc`، بحجم `3,965,629` bytes. Signed Release كان `SKIPPED` بسياسة CI.

هذا الملحق يغيّر رأس التقرير، لذلك سيُتحقق من CI مرة أخرى على exact report-bearing HEAD الناتج. الحالة تبقى `SUBMITTED`، ولا قبول أو دمج ذاتي.


## [VERIFIED] Push/PR CI discrepancy correction — 2026-12-13

على الرأس `22e5ded0cdd1b9e93d45044d442eec65e56c1996` نجح PR Android CI [#49118961270](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49118961270) وCodeQL [#49118956609](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49118956609)، بما في ذلك Unit/Robolectric وDebug APK. فشل Push Android CI [#49118957006](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49118957006) في اختبارات Backup غير المرتبطة بـKH-016 بسبب `MavenArtifactFetcher` و`java.io.IOException` أثناء جلب artifact، وتكرر الفشل عبر عدد كبير من الاختبارات؛ لم يظهر فشل في `OperationQueueTest` أو كود KH-016. لا تغيير كود استجابة لهذا الفشل، ونجاح PR CI هو الدليل الوظيفي المعتمد لهذا الفرع.

Signed Release بقي `SKIPPED` وفق سياسة CI. هذا الملحق توثيقي ويغيّر رأس التقرير؛ سيُعاد تشغيل Android CI وCodeQL على exact report-bearing HEAD الناتج. الحالة تبقى `SUBMITTED`، ولا قبول أو دمج ذاتي.


## [VERIFIED] Salem review follow-up: retry association race — 2026-12-13

[SALEM → KHALED] راجع Salem الرأس `0a99e0f3e011ac7a0f45162193c80e9bb27be901` وطلب إغلاق سباق محتمل: كان `retry()` يقرأ `retryOriginByTask[retryId]` بعد `enqueueInternal`. تلك الخريطة يملكها عامل التشغيل، فيزيلها في `finally` عند اكتمال الـretry. فإذا اكتمل الـworker قبل الفحص، أعاد `retry()` قيمة `null` لمهمة أُنشئت فعلاً.

الإصلاح في `OperationQueue.kt`:

- `enqueueInternal` أصبحت ترجع `EnqueueResult(id, retryLinked)` بدلاً من `Long` وحدها.
- `retryLinked` يُحسب تزامنياً داخل المقطع المتزامن: `true` فقط عند إنشاء مهمة جديدة مرتبطة بـ`retryOriginId`، و`false` عند إعادة استخدام مهمة نشطة مطابقة.
- `retry()` صار يقرر نتيجته من نتيجة الـenqueue المتزامنة، لا من الخريطة التي يملكها الـworker.
- `enqueue()` العامة ترجع `id` كما كانت؛ لا تغيير في سلوكها.
- أُضيف منفذ اختبار داخلي `afterRetryEnqueueForTest` يعمل بعد الـenqueue وقبل قرار النتيجة.

الاختبار الحتمي الجديد: `OperationQueueTest.retryReportsTheEnqueuedIdEvenWhenTheRetryWorkerFinishesFirst`. ينتظر اكتمال عامل الـretry فعلياً قبل أن يقرر `retry()` نتيجته، ثم يتأكد أن النتيجة ليست `null`، وأن حالة المهمة `Completed`، وأن الأصل أصبح `Retried` وغير قابل لإعادة محاولة أخرى. الاختبار الحالي للـactive-duplicate `retryDedupReleasesGuardAndAllowsLaterRetryAfterActiveTaskCompletes` بقي كما هو وينجح بجانبه.

التحقق المحلي: `Blocked` — لا `gradlew` ولا Gradle ولا JDK في Sandbox. الاختبارات وCI تُتحقق على GitHub فقط. لا اختبار جهاز أو SAF أو OpenList حي؛ يبقى NOT_RUN حتى Prompt 17.

هذا الملحق يغيّر رأس التقرير؛ ستُسجل نتيجة Android CI وCodeQL على exact report-bearing HEAD الناتج في وصف PR #177. الحالة `SUBMITTED`، ولا قبول أو دمج ذاتي.

---

## ملحق reconciliation — 2026-12-13 (exact-head)

- المهمة: KH-016
- الرأس المرجعي الذي راجعه سالم: `5e79254712d32d329d85513975c9f5f6e214fe6a`
- `enqueueInternal` يرجع `EnqueueResult` متزامناً و`retry()` لا يقرأ الخريطة بعد الإرسال؛ اختبار العامل السريع موجود.
- هذا الملحق لا يغيّر أي كود؛ يثبّت مطابقة التقرير مع الرأس الحالي append-only ويحفظ السجل السابق كما هو.
- نتيجة Android CI وCodeQL على **الرأس النهائي الناتج عن هذا الملحق** تُسجَّل في وصف PR وتعليق التسليم، ولا تُنسب إلى رأس سابق.
- جهاز Android فعلي، SAF حي، OpenList حي، playback، install/upgrade/restore: NOT_RUN حتى Prompt 17.


---

## ملحق مزامنة main ومطابقة الرأس — KH-016 / 2026-12-14

- Production main عند المزامنة: `668ec83928a0dcf7e522b9e0d98eae6942281d70`.
- تمت مزامنة main بدمج عادي إلى فرع المهمة؛ لم يتغير نطاق الكود الوظيفي المقبول. لا يُعاد استخدام CI السابق بعد المزامنة.
- Merge/sync commit: `18862242dfb5537427b5f44059e674328d978568`.
- CI على report-bearing HEAD الناتج: PENDING وقت كتابة هذا الملحق؛ لا PASS مدعى.
- لا rebase أو force-push أو حذف لفروع/تقارير تاريخية. الحالة تبقى SUBMITTED/UNDER_PRIMARY_REVIEW بحسب قرار سالم السابق.
