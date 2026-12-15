# KH-015 — Prompt 3 — كشف التكرارات (KH-015 — Prompt 3 — Duplicate Detection)

## الحالة (Status)
IMPLEMENTED_UNVERIFIED / SUBMITTED pending CI and Salem review

## النسخة المراجعة (Reviewed revision)
- Base SHA: `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`
- Branch: `ai/khaled/prompt-3-duplicate-detection`
- Scope: duplicate detection engine and focused JVM tests

## الملخص التنفيذي (Executive summary)
تمت إضافة محرك مستقل لاكتشاف مرشحي التكرار مع ترتيب الأدلة من الأقوى إلى الأضعف: Hash، ثم الاسم والحجم، ثم الحجم وحده. لا يعتبر المحرك تطابق الاسم وحده دليلاً، ولا ينفذ حذفاً أو يختار نسخة أصلية. الإلغاء والفشل يعيدان حالات صادقة ولا يعرضان مجموعات جزئية كأنها نتيجة مكتملة.

## الملفات المعدّلة (Files changed)
- `app/src/main/java/com/samavod/vod/DuplicateDetectionEngine.kt`
- `app/src/test/java/com/samavod/vod/DuplicateDetectionEngineTest.kt`
- هذا التقرير

## قائمة السماح / قائمة الحظر (Allowlist / denylist)
النطاق المسموح محصور بمحرك الاكتشاف والاختبارات والتقرير. لم تُعدّل `MainActivity.kt` أو `OperationQueue` أو قاعدة البيانات أو OpenList/auth/session أو ملفات SA-002 الخاصة بالحذف الآمن أو ملفات AI-032. ربط واجهة/مسار مشترك خارج هذا النطاق يبقى BLOCKED حتى يحدد سالم ملكية ملف غير متداخل.

## السلوك المنفّذ (Implemented behavior)
- Hash صالح يجمع الملفات حتى مع اختلاف الاسم، ويأخذ أعلى مستوى ثقة.
- الاسم والحجم ينتجان مرشحاً ضعيفاً فقط؛ إزالة لاحقة `copy` لا تحول النتيجة إلى إثبات.
- الحجم وحده ينتج مرشحاً أضعف وموسوماً `SIZE_ONLY`، وليس قرار حذف.
- المجلدات لا تدخل فحص الملفات.
- منع تداخل المجموعات: تُحجز العناصر أولاً لمجموعة Hash ثم الاسم/الحجم ثم الحجم.
- الإلغاء يعيد `CANCELLED` مع مجموعات فارغة، والفشل يعيد `FAILED` مع عدد الملفات المقروءة ورسالة الخطأ.
- لا يوجد حذف تلقائي ولا إعادة تنفيذ لحماية SA-002.

## الاختبارات (Tests)
- Not Tested locally: لا يوجد Gradle wrapper أو executable Gradle في Sandbox.
- Added tests for hash matches with different names, weak name+size candidates, size-only candidates, directories, cancellation, and provider failure.
- CI exact-head مطلوب قبل إعلان PASS.
- Device/OpenList/SAF live tests: NOT_RUN، مؤجلة إلى Prompt 17 حسب سياسة المشروع.

## التسليم (Handoff)
- Coordination issue: #77
- Draft PR: سيُضاف بعد أول commit
- Decision owner: Salem
- الحالة: SUBMITTED فقط؛ لا قبول أو دمج ذاتي.

## أدلة CI — 2026-12-11 (CI evidence — 2026-12-11)

[VERIFIED] relay run [48860962760](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48860962760) checked out exact source `16e9d06101cbea466ed7ab32113ae5d6fffbe97f` and succeeded. Android Lint، unit/Robolectric tests، Debug APK build، and artifact upload all passed. Artifact: [samavod-debug-16e9d06101cbea466ed7ab32113ae5d6fffbe97f](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48860962760/artifacts/16563666715)، ID `16563666715`، الحجم `3,632,421` bytes.

هذا الملحق يغيّر رأس التقرير؛ لذلك يلزم تشغيل relay جديد على exact report-bearing HEAD قبل إعلان التسليم النهائي. لا تزال الحالة `SUBMITTED` وليست `ACCEPTED`.

## [VERIFIED] تصحيح metadata النهائي — 2026-12-12

الرأس النهائي الحالي هو `091dc5dc4e1b38730f16993cabb5df4830259034`. التشغيل البديل الذي تحقّق من هذا الرأس هو relay CI [48861917758](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48861917758)، ونجحت فيه Lint وUnit/Robolectric وDebug APK ورفع artifact. Artifact: `16563083567`، بحجم `3,632,421` بايت.

هذا الملحق يغيّر رأس التقرير؛ يلزم relay جديد على الرأس الناتج قبل إعلان التسليم النهائي. لا يوجد حذف تلقائي، وحماية SA-002 خارج نطاق هذا المحرك وتبقى المرجع الحاكم.

## [VERIFIED] مزامنة main الحالي — 2026-12-12 ([VERIFIED] Current-main synchronization — 2026-12-12)

- تمت مزامنة فرع `ai/khaled/prompt-3-duplicate-detection` بدمج عادي لـ `origin/main` عند `d1edfd446921fc94b4d33803af8e941351798714`.
- لم يتم إجراء rebase أو نقل commits أو تعديل كود KH-015 أثناء المزامنة.
- PR #176 بقي Draft/Open؛ لا merge أو self-approval.
- Android CI الرسمي لا يمكن اعتباره PASS على الرأس الجديد بسبب مرجع Gradle غير الموجود في workflow الحالي على main؛ إصلاح workflow خارج allowlist KH-015 وموجود ضمن PR سالم #190.
- الاختبارات المحلية BLOCKED لعدم توفر Gradle executable في Sandbox؛ لا ادعاء باختبار جهاز أو OpenList حي.

الحالة: SUBMITTED / BLOCKED_BY_CI_ENVIRONMENT pending Salem's workflow fix and exact-head CI.

## [VERIFIED] تصحيح البيانات الوصفية للـHEAD الحالي — 2026-12-13 ([VERIFIED] Current-head metadata correction — 2026-12-13)

استجابة لملاحظة سالم في PR #176 comment `6315292002`، هذا ملحق توثيقي append-only يثبت البيانات الحالية دون تغيير كود KH-015:

- Current exact HEAD: `e1b2bf17e061afb65e5923fb91f5776c4c619d42` على `ai/khaled/prompt-3-duplicate-detection`.
- Base: `d1edfd446921fc94b4d33803af8e941351798714`.
- Android CI [#49005265424](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49005265424): SUCCESS على exact HEAD؛ Lint وUnit/Robolectric وDebug APK/artifact PASS.
- CodeQL [#49005258709](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49005258709): SUCCESS على exact HEAD.
- لا توجد تغييرات تطبيقية جديدة في هذا الملحق؛ لا device/OpenList/SAF live tests، وهي NOT_RUN حتى Prompt 17.

إضافة هذا الملحق تنشئ رأس تقرير جديداً؛ يلزم Android CI وCodeQL على الرأس الناتج قبل اعتبار metadata النهائي متحققاً.

## [VERIFIED] نتيجة CI لتصحيح البيانات الوصفية — 2026-12-13 ([VERIFIED] Metadata correction CI result — 2026-12-13)

على exact report-bearing HEAD `090134f9bfe42c336460003da215029d8a268e91` نجح Android CI [#49088037791](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49088037791) وCodeQL [#49088033060](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49088033060). مرّت scope guard وLint وUnit/Robolectric وDebug APK وartifact upload وتحليلات CodeQL. Artifact: `16664982634`، `samavod-debug-18b9e5a6df260f559508b9ca8ba66256c9071acb`، `3,977,706` bytes.

## [VERIFIED] تسوية البيانات الوصفية النهائية للرأس الدقيق — 2026-12-13 ([VERIFIED] Final exact-head metadata reconciliation — 2026-12-13)

- Current report-bearing/source HEAD before this append-only supplement: `23c60f4a737b99f02d5cefb120645f5bcc004e7b` on `ai/khaled/prompt-3-duplicate-detection`.
- Android CI [#49088502033](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49088502033): `SUCCESS` on that exact HEAD.
- CodeQL [#49088497421](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49088497421): `SUCCESS` on that exact HEAD.
- No application code or tests changed in this supplement; local Gradle remains `BLOCKED`, and device/OpenList/SAF live tests are `NOT_RUN` until Prompt 17. Signed Release is `SKIPPED` for pull_request. Destructive duplicate cleanup remains governed by SA-002 and is not reimplemented here.

إضافة هذا الملحق توثيقية append-only، وتحتاج CI جديداً على رأس التقرير الناتج قبل قرار Salem النهائي.

## [VERIFIED] إغلاق CI النهائي على HEAD الدقيق — 2026-12-13 ([VERIFIED] Final exact-HEAD CI closure — 2026-12-13)

- Final report-bearing HEAD before this evidence append: `6c28cd3a553380e3edc1aec03b9f71938525f080`.
- Android CI [#49095850646](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49095850646): `SUCCESS` on exact HEAD; lint, unit/Robolectric tests, and Debug APK completed successfully. Signed Release was skipped by pull-request policy.
- CodeQL [#49095846976](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49095846976): `SUCCESS` on exact HEAD.
- This supplement is append-only documentation; no application code or tests changed. Duplicate cleanup safety remains governed by SA-002 and is not reimplemented here.

حالة التسليم: `[KHALED → SALEM] [VERIFIED]`؛ PR remains OPEN/DRAFT/SUBMITTED pending Salem review and merge decision.

## [مُقدَّم] مطابقة البيانات الوصفية الحاملة للتقرير بعد المراجعة — 2026-12-13 ([SUBMITTED] Report-bearing metadata reconciliation after review — 2026-12-13)

- الرأس المصدر السابق قبل هذا الملحق: `fcfb9c3147ca4ba56a83249ed7d216e8d1ea9245` على `ai/khaled/prompt-3-duplicate-detection`.
- Android CI [#49096318965](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49096318965) وCodeQL [#49096314411](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49096314411) نجحا على ذلك الرأس السابق، ولا تُنقل النتيجة تلقائياً إلى رأس التقرير الجديد.
- هذا الملحق توثيقي فقط؛ لا يغيّر محرك الاكتشاف أو الاختبارات، وتبقى حماية الحذف الآمن ضمن SA-002.
- بعد دفع هذا الملحق سيُتحقق من Android CI وCodeQL على exact final HEAD الناتج، مع إبقاء الحالة `SUBMITTED` وPR مفتوحاً/Draft ودون merge أو self-approval.

## [VERIFIED] أدلة CI لإصلاح البيانات الوصفية — 2026-12-13 ([VERIFIED] Metadata-fix CI evidence — 2026-12-13)

- Exact source HEAD: `c40f084fc51a2305e269371f9387cececc6272c3`.
- Android CI [#49099968999](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49099968999): SUCCESS; Lint, Unit/Robolectric, Debug APK, and artifact upload passed.
- Debug artifact: [#16669908304](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49099968999/artifacts/16669908304), `samavod-debug-6b3260048c7e2023e91435580d2bb5e8a8450f7b`, 3,973,760 bytes.
- CodeQL [#49099964138](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49099964138): SUCCESS on the same HEAD. Signed Release: SKIPPED by pull-request policy.
- هذا الملحق توثيقي فقط؛ سيُتحقق مرة أخيرة من الرأس الناتج عن هذا الملحق نفسه.


## [SUBMITTED] تنفيذ إصلاح المراجعة — 2026-12-13 ([SUBMITTED] Review-fix implementation — 2026-12-13)

استجبت لملاحظات Salem في PR #176 comment `7671428001` ضمن allowlist KH-015:

- رُبط `DuplicateManager.remoteGroups()`، وهو مستهلك إنتاجي تستدعيه `MainActivity`، بمحرك `DuplicateDetectionEngine` بدلاً من إعادة تنفيذ grouping مستقل للملفات. بقي مسار المجلدات المنفصل موسوماً للمراجعة فقط.
- أضيفت نقاط إلغاء أثناء كل مرحلة grouping؛ عند الإلغاء لا تُنشر مجموعات جزئية وتعود النتيجة `CANCELLED` مع قائمة مجموعات فارغة.
- أصبح `scannedFiles` يعد الملفات غير المجلدات فقط، بينما لا تدخل المجلدات في فحص الملفات.
- وُحّدت canonicalization للهاش عبر الصيغ الخام، و`algorithm:digest`، وحقول JSON المسماة أو `algorithm`/`digest`، مع إبقاء الاسم وحده غير كافٍ لإثبات التكرار.
- يغطي `DuplicateManagerTest` الاستهلاك الإنتاجي: hash قوي مع اختلاف الأسماء، مرشح الاسم/الحجم الضعيف، اختلاف الحجم، المجلدات، وإزالة الصفوف المكررة. وتغطي `DuplicateDetectionEngineTest` صيغ الهاش المختلطة والإلغاء أثناء grouping وفشل المصدر والعداد.

الملفات المتغيرة في هذا التصحيح: `DuplicateDetectionEngine.kt`، `DuplicateManager.kt`، `DuplicateDetectionEngineTest.kt`، `DuplicateManagerTest.kt` (الاختبار الإنتاجي كان موجوداً مسبقاً ولم يحتج تعديلاً)، وهذا التقرير. لا تغيير في OpenListApi أو Connection أو AccountRepository أو CacheManager أو ScanDatabase أو SA-002 أو AI-032.

الاختبارات المحلية وAPK: `BLOCKED` لعدم توفر Gradle wrapper أو executable في Sandbox. يلزم Android CI وCodeQL على exact final HEAD بعد الدفع. اختبارات الجهاز الفعلي وOpenList/SAF الحي: `NOT_RUN` ومؤجلة إلى Prompt 17. الحالة تبقى `SUBMITTED`؛ Salem وحده يراجع ويعتمد ويدمج.


## [BLOCKED → FIXED] تصحيح انحدار CI للرأس الدقيق — 2026-12-13 ([BLOCKED → FIXED] Exact-head CI regression correction — 2026-12-13)

كشف Android CI [#49111016072](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49111016072) على الرأس `fc0ef33f43a82a9c63d1db32299d2a5dc96efbf3` فشل اختبارين في `DuplicateDetectionEngineTest`: كان الهاش الخام ذو 64 محرفاً يستخدم namespace `raw` فلا يتساوى مع `sha256` المهيكل، كما كان اختبار الإلغاء أثناء grouping يلغي أثناء مرحلة القراءة بدلاً من مرحلة التجميع.

تم التصحيح على الفرع نفسه: canonicalization للهاش الخام ذي الشكل hex تستخدم `sha256:<digest>`، واختبار grouping يرفع حد الإلغاء إلى ما بعد قراءة الملفات الأربعة، مع إبقاء اختبار إلغاء القراءة الأساسي كما هو. لم تتغير حدود المهمة أو حماية SA-002. يلزم تشغيل Android CI وCodeQL جديد على exact final HEAD؛ الحالة تبقى `SUBMITTED` ولا قبول أو دمج ذاتي.


## [VERIFIED] نتيجة CI لإصلاح المراجعة — 2026-12-13 ([VERIFIED] Review-fix CI result — 2026-12-13)

- exact source HEAD المصحح: `3593b2c569ab8c19053c2a3f3d8d3025813d3811`.
- Android CI [#49111570987](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49111570987): `SUCCESS`؛ نجحت Lint وUnit/Robolectric وDebug APK ورفع artifact.
- CodeQL [#49111567384](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49111567384): `SUCCESS` في تحليلي Actions وJava/Kotlin. Signed Release `SKIPPED` وفق سياسة pull request.
- Debug artifact: [#16675097019](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49111570987/artifacts/16675097019)، `samavod-debug-2ab1cbe111132f7003cfa303153345ac8d9c8663`، الحجم `3,974,879` bytes.

إضافة هذا الدليل تغيّر رأس التقرير؛ سيُعاد تشغيل Android CI وCodeQL على exact report-bearing HEAD الناتج. الحالة تبقى `SUBMITTED`، ولا merge أو self-approval. Device/OpenList/SAF live tests تبقى `NOT_RUN` حتى Prompt 17.


## [مُقدَّم] مزامنة main العادية — 2026-12-13 ([SUBMITTED] Normal main synchronization — 2026-12-13)

تحرك `main` إلى `b7b1e70d73ba2af383fd479cef593a0d83f70a2a` بعد إصلاح workflow في PR #190. تمت مزامنة فرع KH-015 بدمج عادي دون rebase أو force-push؛ رأس الفرع الناتج هو `d2dc367abea2c3babaf934fd7b294327758cc951`. الدمج أضاف فقط تغييرات main الخاصة بـworkflow وتقرير سالم، ولم يغير ملفات تنفيذ KH-015. ستُعاد فحوص Android CI وCodeQL على exact report-bearing HEAD التالي. الحالة تبقى `SUBMITTED`، والقبول والدمج من صلاحية سالم فقط.


## [VERIFIED] أدلة CI بعد مزامنة main — 2026-12-13 ([VERIFIED] Post-main-sync CI evidence — 2026-12-13)

على رأس المزامنة `420ff2a01a61d6bf26ebea06ebdf34afb3fd7d8a` نجح Android CI PR [#49118430410](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49118430410) وAndroid CI push [#49118424968](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49118424968)، بما في ذلك Lint وUnit/Robolectric وDebug APK ورفع artifact. نجح CodeQL [#49118425316](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49118425316) في تحليلي Actions وJava/Kotlin. Artifact: [#16677853884](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49118430410/artifacts/16677853884)، `samavod-debug-0ac4c66f71fd84b23e68e954355ed83480edde56`، بحجم `3,975,048` bytes. Signed Release كان `SKIPPED` بسياسة CI.

هذا الملحق يغيّر رأس التقرير، لذلك سيُتحقق من CI مرة أخرى على exact report-bearing HEAD الناتج. الحالة تبقى `SUBMITTED`، ولا قبول أو دمج ذاتي.


## [REVIEW] بقية فجوة تطبيع hash — 2026-13 (Buffy)

[SALEM → KHALED] finding 4 طلب توحيد تمثيل algorithm/digest. الإصلاح السابق وحّد الحالة الخام ذات 64 محرفاً فقط، وأسند لها `sha256` دائماً. بقيت نفس الفجوة لباقي الأطوال:

- digest خام من 32 محرفاً (MD5) كان يصبح `sha256:<hex>`.
- `{"md5":"<hex>"}` و`MD5:<hex>` يصبحان `md5:<hex>`.
- فلا يتطابق التمثيلان لنفس الـdigest.

الإصلاح: `algorithmForDigest` يستنتج الخوارزمية من الطول — 32=md5، 40=sha1، 64=sha256، 128=sha512، وغير ذلك `digest`. أُضيف اختبار `rawMd5AndSha1DigestsReuseTheStructuredAlgorithmForm` يجمع الشكل الخام وJSON والنص لمنطقتين md5 وsha1.

لا تغيير في حدود المهمة، ولا في حماية SA-002، ولا في منطق الحذف. لا بناء محلي (لا JDK/Gradle). الاختبارات وCI تُتحقق على GitHub فقط. الحالة `SUBMITTED`؛ لا قبول أو دمج ذاتي.


## [VERIFIED] متابعة مراجعة سالم: مطابقة HEAD الدقيق — 2026-12-13 ([VERIFIED] Salem review follow-up: exact-head reconciliation — 2026-12-13)

[SALEM → KHALED] لاحظ Salem أن وصف PR #176 وتقرير KH-015 ما زالا يذكران `4647ee7efa802ef6aeb2464def3871f53ac7b746` وأن التقرير لا يوثق commit تطبيع hash الحالي. هذا الملحق يطابق التقرير مع الواقع.

- الرأس الفعلي للفرع وقت المراجعة، ويشمل إصلاح `algorithmForDigest`: `c55e668b5204530740ad7ed944de2b43d92ff0d8`.
- Android CI [#49120612397](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49120612397): SUCCESS على ذلك الـSHA — Lint، Unit/Robolectric، Debug APK، ورفع artifact.
- CodeQL [#49120606901](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49120606901): SUCCESS على الـSHA نفسه، بلا تنبيهات جديدة.
- Debug artifact: [#16679175913](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49120612397/artifacts/16679175913)، بحجم `3,975,367` bytes، SHA-256 `d53175509827b8cec31997d25e5e1bdbfae534c58a340e22d9377850da56eaab`.
- Signed Release: `SKIPPED` بسياسة CI لحدثي push/PR؛ لا يُدّعى Release PASS.

حدود المهمة لم تتغير: المحرك discovery-only، ولا يعيد تنفيذ حماية الحذف SA-002، ولا تغيير في DB/schema أو OpenList أو RTL. لا اختبار جهاز أو SAF أو OpenList حي؛ يبقى NOT_RUN حتى Prompt 17.

هذا الملحق يغيّر رأس التقرير؛ لذلك تُسجل نتيجة Android CI وCodeQL على exact report-bearing HEAD الناتج في وصف PR #176. الحالة `SUBMITTED`، ولا قبول أو دمج ذاتي.


## [مُقدَّم] متابعة مراجعة سالم: هوية الحساب + المسار المركبة — 2026-12-13 ([SUBMITTED] Salem review follow-up: composite account + path identity — 2026-12-13)

[SALEM → KHALED] طلب Salem في #77 (تعليق 7674607594) إصلاح هوية الحساب المركبة (account + path) وإضافة اختبار cross-account قبل أي إعلان QUEUE_COMPLETE.

الفجوة كانت في `DuplicateManager.remoteGroups`، وهو المسار الإنتاجي الذي تستدعيه `MainActivity`:

- `byPath = filePairs.associateBy { it.second.path }` كان يخزّن الحساب المالك بمفتاح المسار وحده. فمسار واحد موجود في حسابين كان يفقد أحد الحسابين.
- محرك `DuplicateDetectionEngine` كان يستخدم `path` كهوية وحيدة في `used` و`distinctBy`. فالمسار نفسه في حسابين كان يُدمج كإدخال واحد، ويضيع التكرار الحقيقي بين الحسابين.

الإصلاح:

1. المحرك صار يقبل `identity: (FileItem) -> String = { it.path }` ويستخدمه في فحص التداخل وفي إزالة التكرار. القيمة الافتراضية تُبقي سلوك الفحص المحلي كما هو حرفياً.
2. `DuplicateManager` يمرر هوية مركبة `remoteIdentity(account, file)` = `account.id` + `account.baseUrl` + `path`.
3. ربط كل إدخال بحسابه يتم عبر `IdentityHashMap<FileItem, Pair<AccountProfile, FileItem>>` على نفس النسخ التي يعيدها المحرك، حتى لا تُدمج إدخالات متطابقة القيم من حسابين مختلفين.

الاختبارات المضافة في `DuplicateManagerTest`:

- `samePathInTwoAccountsIsOneCrossAccountGroup` — مسار واحد في حسابين ينتج مجموعة واحدة بعنصرين وحسابين.
- `identicalMetadataInTwoAccountsKeepsBothOwners` — تطابق المسار والاسم والحجم والتاريخ لا يُسقط الحساب المالك.
- `repeatedEntryOfOneAccountIsCountedOncePerAccount` — التكرار داخل الحساب نفسه يُحسب مرة.
- `oneAccountKeepsItsOwnGroupAcrossItsFolders` — تكرار داخل حساب واحد عبر مجلداته يبقى مجموعة صحيحة.
- `localEngineDefaultIdentityStaysPathBased` — الفحص المحلي يحتفظ بهوية المسار الافتراضية.

حدود المهمة لم تتغير: discovery فقط، بلا حذف، وبلا تغيير في DB/schema أو OpenList أو RTL أو ملفات مالك آخر. لا بناء محلي (لا JDK/Gradle)؛ Android CI وCodeQL على exact HEAD يُسجلان في وصف PR #176. لا اختبار جهاز أو SAF أو OpenList حي؛ NOT_RUN حتى Prompt 17. الحالة `SUBMITTED`، ولا قبول أو دمج ذاتي.

---

## ملحق reconciliation — 2026-12-13 (exact-head)

- المهمة: KH-015
- الرأس المرجعي الذي راجعه سالم: `7d48f4cff5ec23e379479a0a65acbf30a488f116`
- الهوية المركّبة account+path والاختبارات الخمسة موجودة في `DuplicateManager`/`DuplicateDetectionEngine` على هذا الرأس، ولا blocker وظيفياً أضافياً.
- هذا الملحق لا يغيّر أي كود؛ يثبّت مطابقة التقرير مع الرأس الحالي append-only ويحفظ السجل السابق كما هو.
- نتيجة Android CI وCodeQL على **الرأس النهائي الناتج عن هذا الملحق** تُسجَّل في وصف PR وتعليق التسليم، ولا تُنسب إلى رأس سابق.
- جهاز Android فعلي، SAF حي، OpenList حي، playback، install/upgrade/restore: NOT_RUN حتى Prompt 17.


---

## ملحق مزامنة main ومطابقة الرأس — KH-015 / 2026-12-14

- Production main عند المزامنة: `668ec83928a0dcf7e522b9e0d98eae6942281d70`.
- تمت مزامنة main بدمج عادي إلى فرع المهمة؛ لم يتغير نطاق الكود الوظيفي المقبول. لا يُعاد استخدام CI السابق بعد المزامنة.
- Merge/sync commit: `b64cd67cfd25aacbbdbc81c5e31482d070cb1fbd`.
- CI على report-bearing HEAD الناتج: PENDING وقت كتابة هذا الملحق؛ لا PASS مدعى.
- لا rebase أو force-push أو حذف لفروع/تقارير تاريخية. الحالة تبقى SUBMITTED/UNDER_PRIMARY_REVIEW بحسب قرار سالم السابق.
