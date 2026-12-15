# AI-032 — Prompt 5 عرض UI لمركز المزيد (AI-032 — Prompt 5 More Hub UI presentation)

[ALI → SALEM] **Status: SUBMITTED — implementation isolated; exact-head CI and independent review pending.**

## 1. المهمة وPrompt (1. Task and Prompt)
- Task: AI-032.
- Prompt: 5 — More / More Hub UI presentation and renderer.
- Assignment: Issue #77 comment [7619058062](https://github.com/vbv83557-arch/SAMASSVOD/issues/77#issuecomment-7619058062); availability clarification comment [7619195814](https://github.com/vbv83557-arch/SAMASSVOD/issues/77#issuecomment-7619195814).
- Repository: `vbv83557-arch/SAMASSVOD`.

## 2. فحوصات ما قبل البدء (2. Preflight checks)
- Confirmed `main` is exactly `719722c945a7e838eb55bc7cff4f19c31be400a5`; compare `719722c... ` to `main` returned identical (0 ahead / 0 behind).
- Main CI #1184 / run [48769750152](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48769750152): SUCCESS on that exact main SHA.
- Read current `AGENTS.md`, `docs/AI_AGENT_START_HERE_AR.md`, `docs/AI_WORK_ASSIGNMENTS.md`, `docs/ALI_AUTONOMOUS_TASK_QUEUE_AR.md`, Prompt specification, roadmap, issue register, execution status and Issue #77 assignment/clarifications.
- Inspected current `SideDrawer.kt`, `SideDrawerNavigation.kt`, `Sections.kt`, `UiKit.kt`, and existing isolated Dashboard presentation/renderer tests for project conventions.
- Existing SideDrawer groups are Home, Library, Library tools, Organize, Index & backup, and System. Its navigation remains untouched.
- Confirmed the new branch name did not exist before creation; preserved the unrelated historical `ai/ali/prompt-5-sidedrawer-rtl-fix` branch as instructed.
- Confirmed no existing AI-032 PR/report existed before this work.

## 3. النطاق والتنفيذ (3. Scope and implementation)
- Base: `719722c945a7e838eb55bc7cff4f19c31be400a5`.
- Branch: `ai/ali/prompt-5-more-hub-ui`.
- Source/test implementation commits: initial `a6006ffdd08b02bd5b871f5f9bc3dc9aed662f4a`; duplicate-ID policy `44206491b9940c853b0c5ae50ef979567e3a009a`; duplicate-ID regression test `f264bf4bea65ed7dce154491574cc7fb22ad420d`; LTR renderer test `c279a1f3e2d4df896bbb79d6fe935e5b0c4af340` (latest source/test commit).
- More Hub is a host-consumable presentation/renderer component. It does not own navigation, network, repository, database, or feature execution.
- Categories are ordered: File tools, Scan tools, Organization, Backup, Analytics, Accounts, Help, Settings.
- Availability is host-driven. AVAILABLE entries require a host callback. UNAVAILABLE entries are included only when the host explicitly supplies a localized reason; they render disabled and their callback is discarded. Absent features are not synthesized.
- Invalid entries (blank ID/title/description, missing callback for AVAILABLE, or missing reason for UNAVAILABLE) are omitted. Duplicate IDs are rejected as a group: every occurrence of a duplicated ID is omitted, while unrelated unique entries remain.
- English/Arabic labels and descriptions are provided by host input; renderer applies RTL/LTR direction, accessibility descriptions, focusability only for actionable cards, and a minimum 76dp touch surface.
- Empty hub renders a localized empty state without placeholder controls.
- No static production feature catalogue or fake destination was introduced.

## 4. الملفات المعدّلة — القائمة المسموحة فقط (4. Changed files — allowlist only)
1. `app/src/main/java/com/samavod/vod/MoreHubUiPresentation.kt`
2. `app/src/main/java/com/samavod/vod/MoreHubUiRenderer.kt`
3. `app/src/test/java/com/samavod/vod/MoreHubUiPresentationTest.kt`
4. `app/src/test/java/com/samavod/vod/MoreHubUiRendererTest.kt`
5. `docs/ai-reports/ali/AI-032-prompt-5-more-hub-ui.md`

No changes to `MainActivity.kt`, `Sections.kt`, `SideDrawer.kt`, `SideDrawerNavigation.kt`, KH-017 files, repositories/APIs/database/operations, Gradle, Manifest, application ID, namespace, version or signing.

## 5. الاختبارات والتحقق (5. Tests and validation)
- Presentation JVM tests: 8 targeted cases (category order/stability, required callback, unavailable filtering/reason, empty state, duplicate-ID rejection without affecting unique entries, Arabic localization, invalid inputs).
- Renderer Robolectric tests: 10 targeted cases (host callback dispatch, unavailable no-action, category headings/order, empty state/no placeholders, RTL and LTR, long localized text/accessibility, focus/accessibility, invalid unavailable entry).
- Total targeted test cases: 18.
- Local Gradle/Lint: NOT_RUN in this environment; no local repository checkout/Gradle wrapper is available here.
- CI #48776527154 on preceding HEAD `c576ec8950819375f163d298082c56bdbe552869` was CANCELLED before test steps; it does not validate this revision. CI #48776691401 on report HEAD `e538e24e2a8b8c39135d7102b1ddb8d3d3ff7056` was also CANCELLED before test steps. Neither run is a test pass. A fresh exact-head CI run is required after this report correction.
- Physical Android device, live SAF/OpenList, and production navigation integration: NOT_RUN / OUT OF SCOPE (Prompt 17 or separately authorized host integration).

## 6. الفرع / PR / commit (6. Branch / PR / commit)
- Branch: `ai/ali/prompt-5-more-hub-ui`.
- PR: [#171 — More Hub UI presentation](https://github.com/vbv83557-arch/SAMASSVOD/pull/171) (Draft/Open).
- Latest source/test commit: `c279a1f3e2d4df896bbb79d6fe935e5b0c4af340`.
- Latest source/test commit SHA: `c279a1f3e2d4df896bbb79d6fe935e5b0c4af340`. Earlier report-bearing HEAD before this review pass: `c576ec8950819375f163d298082c56bdbe552869`.

## 7. CI
- Main baseline CI #1184: SUCCESS on `719722c945a7e838eb55bc7cff4f19c31be400a5`.
- AI-032 exact report-bearing CI on the final HEAD after this report correction: PENDING.
- PR Signed Release job, if skipped under the normal pull_request workflow, will be reported as SKIPPED rather than PASS.

## 8. المخاطر والعمل المتبقي (8. Risks and remaining work)
- This is a presentation/renderer slice only. It does not wire the More destination into the production Activity or modify the existing SideDrawer.
- KH-017 remains Khaled-owned. This PR does not transfer ownership or claim Prompt 5 is complete.
- Salem's independent full-diff review and acceptance remain pending.
- Exact-head CI must pass on the final report-bearing HEAD. Any report update after CI requires another exact-head run.
- Live device and live-service behavior remain unverified and are not claimed.

## 9. الخطوة التالية (9. Next step)
PR #171 is already open as Draft. Await Android scope guard/Lint/Unit-Robolectric/Debug APK CI on the exact final report-bearing HEAD; review the result before handoff. No self-approval or merge.

## مراجعة سالم المستقلة — معالجة CHANGES_REQUIRED — 2026-12-11

[VERIFIED] بعد نجاح CI السابق على الرأس `713104ddf8e174ba64a694626efd6cc478f3dab2`، أصدر سالم ملاحظات مراجعة محددة في Issue #77 comment [7619755322](https://github.com/vbv83557-arch/SAMASSVOD/issues/77#issuecomment-7619755322). لم يكن CI السابق كافياً لقبول المهمة، وتم تنفيذ التصحيحات التالية داخل allowlist ذات الملفات الخمسة فقط:

1. **Accessibility grouping:** البطاقة الآن عقدة الوصول الوحيدة لمحتوى الميزة؛ عناصر title/description/status تستخدم `IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS`، وتُزال أوصاف الوصول المنفصلة عنها. يبقى `contentDescription` المجمع على البطاقة ويشمل العنوان والوصف والحالة وسبب عدم التوفر. أضيف اختبار Robolectric يؤكد إعدادات العقدة والاحتفاظ بالوصف الكامل.
2. **Empty categories:** أضيف اختبار Presentation مستقل يمرر ميزة واحدة في Backup ويثبت أن الفئات التي لا تحتوي ميزات host لا تظهر في groups.
3. **Small screen:** أضيف اختبار Robolectric يقيس/يرسم جميع الفئات على مساحة 320×480dp مع نصوص طويلة، ويتحقق من بقاء البطاقات ضمن عرض المحتوى وإمكانية التمرير والوصول إلى بطاقة Settings الأخيرة.

### جرد الاختبارات المستهدفة بعد المراجعة
- Presentation JVM: **9** حالات.
- Renderer Robolectric: **12** حالة.
- الإجمالي: **21** حالة مستهدفة.
- لم أشغّل Gradle محلياً؛ لا يوجد checkout محلي/Gradle wrapper في بيئة التنفيذ هذه. يلزم CI على exact report-bearing HEAD بعد المزامنة.

### نتيجة CI السابقة — لا تغطي التصحيحات الجديدة
- CI run `48776743842` / Android CI #1317: **SUCCESS** على predecessor `713104ddf8e174ba64a694626efd6cc478f3dab2` قبل ملاحظات سالم والتصحيحات أعلاه.
- Scope guard، Android Lint، Unit/Robolectric، Debug APK ورفع artifact: PASS على ذلك الرأس فقط.
- Debug artifact `16519437825`, `samavod-debug-ffefd17bfe542e42619bfc6f6f682c22dd49d096`, الحجم 3,955,234 bytes.
- Signed Release APK: SKIPPED في pull_request workflow، وليس PASS.
- هذا الدليل تاريخي للرأس السابق ولا يثبت نجاح التصحيحات الحالية.

### تغييرات الكود/الاختبارات في مراجعة سالم
- Renderer accessibility grouping commit: `997ac1d8e5ce81d531d4da1a5da5209c965970f0`.
- Presentation empty-category regression commit: `2dbccaa6a14b43c48b96baa514b8537ffbb592e2`.
- Renderer accessibility + 320×480dp regression tests commit: `00ce9de05ebaf1e7daafe883433bba65e2349dae`.
- لم تتغير ملفات الإنتاج/الاختبارات خارج allowlist؛ لم تُلمس MainActivity أو Sections أو SideDrawer أو SideDrawerNavigation أو أي ملف KH-017.

### المزامنة والبوابة التالية
- بعد دمج SA-002، أصبح main عند `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`؛ يجب دمج هذا main في فرع AI-032 بدمج عادي ثنائي الوالدين، لا rebase/cherry-pick/force-push، ثم تدقيق أن diff ما زال خمسة ملفات.
- لا تزال المهمة CHANGES_REQUIRED / UNDER_PRIMARY_REVIEW حتى نجاح Android CI على exact report-bearing HEAD المتزامن ومراجعة سالم النهائية.
- Prompt 5 production navigation وKH-017 لا يزالان خارج هذا النطاق وملكية خالد؛ لا self-approval ولا merge.
## مزامنة فرع AI-032 مع main الحالي — 2026-12-11

[VERIFIED] تمت مزامنة فرع AI-032 مع main الحالي بعد دمج SA-002 عند `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23` بدمج عادي ثنائي الوالدين:
- Sync merge commit: `d9f3781b9266ce5a889faf3ba7ec2f056fb25688`.
- Parent الأول: فرع AI-032 السابق `2478759c52da1e8600a24fdc31cb0df7550f7c8c`؛ parent الثاني: main `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`.
- Compare بعد المزامنة: 20 ahead / 0 behind.
- جرد PR #171 ما زال بالضبط خمسة ملفات مضافة، دون تعديل/حذف ملفات أخرى.
- لا rebase أو cherry-pick أو force-push؛ لم يتم تعديل ملفات سالم/KH-017 عند المزامنة.
- يجب تشغيل Android CI على exact report-bearing HEAD النهائي بعد تحديث هذا التقرير ووصف PR. لا تعتبر CI السابق بديلاً.

## استكمال ملاحظة الوصول لبطاقات UNAVAILABLE — 2026-12-11

[VERIFIED] أضيف اختبار Robolectric مستقل لمعالجة آخر بند CHANGES_REQUIRED الذي سجله سالم في Issue #77 comment [7620565400](https://github.com/vbv83557-arch/SAMASSVOD/issues/77#issuecomment-7620565400).

- Test commit: `247f185f6b77db9d0f58eb3fe9c74c501c39331a`.
- الاختبار الجديد: `unavailableCardIsSingleAccessibilityNodeWithFullReasonAndNoAction`.
- يتحقق الاختبار من أن بطاقة UNAVAILABLE نفسها تحمل `IMPORTANT_FOR_ACCESSIBILITY_YES` ووصفاً مجمعاً يتضمن العنوان والوصف وحالة عدم التوفر والسبب.
- يتحقق كذلك من أن descendants الخاصة بالعنوان والوصف والحالة تستخدم `IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS` ولا تحمل contentDescription منفصلاً، وأن البطاقة تظل disabled وغير clickable وغير focusable ولا تستدعي callback.
- Renderer Robolectric أصبح **13** حالة مستهدفة؛ Presentation JVM **9** حالات؛ الإجمالي **22** حالة مستهدفة.
- CI السابق #1330 / run `48782354560` SUCCESS على predecessor `cbf12be481a159b1a737864f901b63399239ac7f`، لكنه سبق إضافة الاختبار الجديد ولا يثبت نجاحه.
- Artifact السابق #16520163836 (3,981,847 bytes) يخص ذلك predecessor فقط.
- لم أشغّل Gradle محلياً؛ لا يوجد checkout محلي متاح. الاختبار الجديد لم يُعلن PASS بعد. يلزم CI على exact report-bearing HEAD الجديد، ثم مراجعة النتيجة. Signed Release في pull_request workflow يُسجل SKIPPED إذا تخطاه workflow.
- بقي PR #171 Draft وتحت مراجعة سالم؛ لا self-approval أو merge. Prompt 5 production navigation وKH-017 يظلان خارج النطاق وملكية خالد.


## تصحيح نتيجة CI على التقرير السابق — 2026-12-11

[VERIFIED] تم التحقق من GitHub Actions run **48784339355** (Android CI #1346) على exact report-bearing HEAD `27c91545e06645a45cfa4f970393e5410642b597`، وهو نفس HEAD الذي يحتوي اختبار UNAVAILABLE الأخير `unavailableCardIsSingleAccessibilityNodeWithFullReasonAndNoAction`.

- Workflow: `.github/workflows/android-ci.yml`; event: `pull_request`.
- Conclusion: **SUCCESS**.
- Debug artifact الصحيح: **16522369307**.
- Artifact name: `samavod-debug-5388a3f023b13f3cbb8d374c2953de75ac72f3f6`.
- Size: **3,981,892 bytes**.
- SHA-256: `ccb9d4082eebeee8abe2e7a79a6fa031cf89c0a03d1a28be018c820a9d1f1275`.
- Artifact مربوط في metadata بنفس run وبنفس branch وHEAD أعلاه.
- Signed Release: **SKIPPED** في PR workflow؛ لا أسجله PASS.
- هذه نتيجة CI تثبت Android scope guard/Lint/Unit-Robolectric/Debug APK وفق workflow، ولا تثبت اختبار جهاز فعلي أو SAF/OpenList live أو production navigation.

هذا الملحق يغيّر report-bearing HEAD؛ لذلك يلزم CI جديد على HEAD الناتج بعد هذا التحديث. تبقى الحالة **SUBMITTED / UNDER_PRIMARY_REVIEW**، وPR #171 Draft، دون self-approval أو merge.


## عائق تشغيل CI على التقرير النهائي — 2026-12-11

[BLOCKED] شُغّل Android CI على report-bearing HEAD `64b191dcd21f167582366b96daa5e4b58ba81321` عبر run `48813522562` (run attempt 1 ثم إعادة تشغيل الوظائف الفاشلة attempt 2). انتهت المحاولتان `failure` قبل تنفيذ أي خطوة:
- وظيفة Unit tests and debug APK انتهت خلال ثوانٍ، وGitHub Jobs API أظهر `runner_id: 0` و`runner_name: ""` و`steps: []`.
- وظيفة Signed release APK كانت `skipped` كما هو متوقع لحدث pull_request.
- لم ينتج Debug artifact لهذا التشغيل؛ لذلك لا يوجد دليل جديد على نجاح الاختبارات أو بناء APK على HEAD `64b191d...`.
- لا أصف ذلك بأنه فشل اختبار برمجي؛ لا يوجد Runner ولم تبدأ خطوات Lint/Unit/Debug.

تم توثيق المشكلة في PR body. البديل المشترك `SAMASSVOD_CI` ما زال يحتاج تفعيل مدخل source_ref/commit SHA عبر PR #1 ومراجعة/دمج سالم له؛ لا أغيّر مستودع CI أو أدمج PR يملكه سالم. بعد توفر Runner أو مسار CI بديل يقبل exact SHA، يجب تشغيله على أحدث report-bearing HEAD وتسجيل النتيجة والـartifact. الحالة تبقى **SUBMITTED / UNDER_PRIMARY_REVIEW — BLOCKED ON EXACT-HEAD CI INFRASTRUCTURE**، دون self-approval أو merge.


## نتيجة إعادة التحقق على HEAD 84d1 — 2026-12-11

[VERIFIED] Android CI run `48813763203` مرتبط مباشرةً بالـHEAD `84d1ae5419c0608e43b82da409fb1ff69153c676` (نفس HEAD هذا التقرير قبل هذا الملحق)، وانتهى `failure`. فحص Jobs API أكد أن Unit tests and debug APK لم يحصل على Runner: `runner_id=0`, `runner_name=""`, `steps=[]`; Signed release كان `skipped`. لم يبدأ Lint أو Unit/Robolectric أو Debug build ولم ينتج Artifact. لذلك هذا **عائق بنية CI** وليس فشل اختبار أو build. لا يوجد exact-head PASS على HEAD `84d1...`.

هذا التحديث ينشئ report-bearing HEAD جديداً، لكن إعادة تشغيل workflow الخاص قد تصطدم بنفس عدم تخصيص Runner. لا يُعتبر التسليم مكتملاً حتى يوجد تشغيل ناجح على exact final HEAD، إما بعد عودة GitHub Runner أو عبر البديل المعتمد بعد تمكينه من checkout exact source SHA. تبقى الحالة **SUBMITTED / UNDER_PRIMARY_REVIEW — [BLOCKED]**.


## تصحيح نتيجة اختبار UNAVAILABLE ومرجع CI — 2026-12-11

[VERIFIED] اكتمل اختبار بطاقة UNAVAILABLE الأخير `unavailableCardIsSingleAccessibilityNodeWithFullReasonAndNoAction` ضمن مجموعة Renderer Robolectric. يثبت الاختبار أن البطاقة عقدة وصول واحدة ذات وصف كامل يتضمن السبب، وأن descendants مخفية عن شجرة الوصول، والبطاقة disabled وغير clickable وغير focusable ولا تستدعي callback. جرد الاختبارات المستهدف عند هذا التغيير: 9 Presentation JVM + 13 Renderer Robolectric = 22.

[VERIFIED] Android CI run **48784339355** (Android CI #1346) اكتمل **SUCCESS** على source/test HEAD الدقيق `27c91545e06645a45cfa4f970393e5410642b597`، وهو commit الذي أضاف اختبار UNAVAILABLE. الـrun نفسه يثبت نجاح workflow scope guard وAndroid Lint وUnit/Robolectric وDebug APK ورفع artifact على ذلك الرأس. بيانات Artifact API تؤكد:
- Artifact ID: **16522369307**.
- الاسم: `samavod-debug-5388a3f023b13f3cbb8d374c2953de75ac72f3f6`.
- الحجم: **3,981,892 bytes**.
- SHA-256: `ccb9d4082eebeee8abe2e7a79a6fa031cf89c0a03d1a28be018c820a9d1f1275`.
- الـartifact مرتبط بنفس run والفرع `ai/ali/prompt-5-more-hub-ui` وHEAD `27c91545e06645a45cfa4f970393e5410642b597`.
- Signed Release كان **SKIPPED** في pull_request workflow، وليس PASS.

**حدود الدليل:** run 48784339355 يثبت كود/اختبارات UNAVAILABLE على HEAD `27c91545...`، لكنه لا يطابق report-bearing HEAD الأحدث `f22215bc422443321c65c3c5d32b54677c968788`؛ هذا الأخير أضاف سجلات CI runner failures فقط. لذلك لا أستخدم run 48784339355 كدليل exact-head على التقرير النهائي. بعد هذا التحديث، يجب أن يطلق push relay المعتمد في SAMASSVOD_CI فحصاً جديداً على commit التقرير الناتج، ويجب مطابقة source SHA حرفياً قبل تسجيل CI النهائي في وصف PR. لا تُجرى تعديلات تقرير أخرى بعد ذلك الفحص.

[VERIFIED] انتقل مسار CI اليومي بقرار سالم في Issue #77 comment 7632417658 إلى `vbv83557-arch/SAMASSVOD_CI` عبر push relay، مع checkout للـexact source SHA. هذا المسار يثبت Android Lint + Unit/Robolectric + Debug APK فقط؛ لا يثبت Signed Release. لا تزال اختبارات الجهاز الفعلي وSAF/OpenList live وplayback وinstall/upgrade/restore = **NOT_RUN**.

الحالة: **SUBMITTED / UNDER_PRIMARY_REVIEW**؛ لا self-approval ولا merge. قرار القبول والدمج لسالم.


## نتيجة CI النهائي على report-bearing HEAD — 2026-12-11

[VERIFIED] اكتمل SAMASSVOD_CI run **48861428415** بنتيجة **SUCCESS**. عنوان التشغيل يسجل فرع المهمة وsource SHA الدقيق `5aa3772ed311c5f79e95a9f1d91b58421507ba46`، كما تؤكد خطوات التشغيل نجاح `Checkout exact private source revision` و`Record and verify exact source commit` قبل بناء Android.

نجحت جميع الخطوات الأساسية في Android job: JDK 21، Gradle 9.9.3، تثبيت Android platform/build tools، إعداد SDK، تحقق Gradle/project، ثم **Android Lint + unit tests + Debug APK build**، وأخيراً **Upload Debug APK**.

Artifact الناتج من التشغيل نفسه:
- Artifact ID: **16561729521**.
- الاسم: `samavod-debug-5aa3772ed311c5f79e95a9f1d91b58421507ba46`.
- الحجم: **3,636,879 bytes**.
- SHA-256: `a69a57d7c77669bcf7103fe03c1fd2994ef30b4944caad20e082a74cd17d8c9e`.
- غير منتهي الصلاحية وقت التحقق.

رابط التشغيل: https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48861428415

**دقة الرأس:** هذا النجاح يخص exact report-bearing HEAD `5aa3772ed311c5f79e95a9f1d91b58421507ba46` قبل هذا الملحق. إضافة نتيجة CI إلى هذا التقرير تنشئ HEAD جديداً؛ لذلك يجب إعادة تشغيل push relay على commit التقرير الناتج والتحقق من SHA الجديد قبل إعلان اكتمال exact-final-HEAD validation. لا أستخدم التشغيل السابق لتغطية التعديل اللاحق.

الحالة المرحلية: **SUBMITTED / UNDER_PRIMARY_REVIEW**؛ لا self-approval ولا merge. اختبارات الجهاز الفعلي وSAF/OpenList live وplayback وinstall/upgrade/restore تبقى **NOT_RUN**، وSigned Release خارج نطاق هذا PR workflow.


## تصحيح التقرير وفق مراجعة سالم — exact-head CI على 4c7568 — 2026-12-12

[VERIFIED] استكملت مزامنة التقرير مع نتيجة CI التي تخص HEAD السابق مباشرة، بناءً على طلب سالم في PR #171 comment [7633990159](https://github.com/vbv83557-arch/SAMASSVOD/pull/171#issuecomment-7633990159).

- PR #171 السابق قبل هذا التصحيح: `4c7568a89902a7b3d53b28df609b053f50a932a3`.
- SAMASSVOD_CI run: [48862562968](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48862562968) — **SUCCESS**.
- تم التحقق من عنوان التشغيل أنه يحدد فرع `ai/ali/prompt-5-more-hub-ui` وsource SHA `4c7568a89902a7b3d53b28df609b053f50a932a3` حرفياً.
- نجح checkout للـsource revision المحدد والتحقق من commit، ثم JDK 21 وGradle 9.9.3 وإعداد Android SDK، وAndroid Lint + unit tests + Debug APK build ورفع artifact.
- Artifact الصحيح من التشغيل نفسه:
  - ID: **16565030214**.
  - Name: `samavod-debug-4c7568a89902a7b3d53b28df609b053f50a932a3`.
  - Size: **3,636,879 bytes**.
  - SHA-256: `81df959cc3139fc355b5de17ffde28217cc98c6b527f60da1f6c12d28513aeb7`.
  - Artifact API يؤكد أنه تابع إلى run 48862562968 وغير منتهي الصلاحية وقت التحقق.
- Signed Release: **SKIPPED / خارج هذا relay workflow**؛ لا يُسجل PASS.
- run `48784339355` وartifact `16522369307` يظلان دليلاً تاريخياً صحيحاً على source/test HEAD `27c91545e06645a45cfa4f970393e5410642b597` فقط، ولا يُستخدمان كدليل exact-head على رأس أحدث.
- تقرير هذه النتيجة يغيّر report-bearing HEAD؛ لذلك لا أدّعي أن run 48862562968 يختبر هذا التعديل التوثيقي الجديد. يجب أن يُشغّل push relay على SHA الناتج عن هذا التحديث، ثم يُطابق source SHA في عنوان التشغيل وخطوة checkout مع PR HEAD قبل إغلاق بوابة exact-final-HEAD.
- لا تغيير في نطاق التنفيذ أو ملفات الإنتاج؛ يبقى diff محصوراً في ملفات AI-032 الخمسة المسموح بها. PR #171 يظل Draft/Open، والحالة **SUBMITTED / UNDER_PRIMARY_REVIEW**. لا self-approval ولا merge؛ سالم يحتفظ بقرار القبول والدمج.


## متابعة فشل Android CI المحلي والتحقق البديل — 2026-12-12

[VERIFIED] وفق توجيه سالم في Issue #77 comment 7649325783، تم فحص Android CI run **48946153958** على source HEAD الدقيق `6ba6115265382cafacc0c449df15ed780b85356f`:
- GitHub Actions يعرض run conclusion = `failure` لوظيفة `Unit tests and debug APK`، ووظيفة Signed Release = `skipped`.
- Jobs API لا يعرض خطوات منفذة للوظيفة الفاشلة (`steps: null`) ولا يتوفر سجل job؛ محاولة جلب سجل التشغيل أعادت BlobNotFound، لذلك لا يمكن إثبات فشل Lint أو Unit أو build من هذا التشغيل.
- لا يوجد Artifact لهذا التشغيل.
- طلب إعادة تشغيل الوظائف الفاشلة رُفض من GitHub برسالة `Unable to retry disabled workflow` (HTTP 403). هذا يثبت أن Android CI workflow المحلي معطّل ولا يمكن إعادة تشغيله عبر واجهة Actions الحالية؛ لا أصف الحالة بأنها فشل اختبار تطبيقي.

[VERIFIED] يوجد تحقق بديل مستقل على **نفس source SHA حرفياً**:
- SAMASSVOD_CI run **48946148819**, attempt 2 — **SUCCESS**.
- خطوات Checkout exact private source revision وRecord and verify exact source commit وAndroid Lint + unit tests + Debug APK build وUpload Debug APK كلها PASS.
- Debug artifact **16604029852**، الاسم `samavod-debug-6ba6115265382cafacc0c449df15ed780b85356f`، الحجم 3,636,877 bytes.
- هذا relay هو دليل CI الناجح على exact source HEAD؛ لا يحوّل تشغيل Android CI المعطّل إلى PASS ولا يثبت Signed Release.

[BLOCKED] لم يتغير كود التطبيق أو الاختبارات بسبب run 48946153958؛ لم تُجرَ إعادة تشغيل محلية بسبب عدم توفر سجل/Runner وعدم وجود checkout محلي. يتطلب إصلاح Android CI المحلي إعادة تمكين workflow/صلاحياته من مالك المستودع. يبقى التسليم **SUBMITTED / UNDER_PRIMARY_REVIEW**، وقرار القبول/الدمج لسالم. اختبارات الجهاز الحقيقي وSAF/OpenList live وplayback وinstall/upgrade/restore تبقى NOT_RUN.


## CI النهائي على report-bearing HEAD الحالي — 2026-12-12

[VERIFIED] بعد قرار سالم في Issue #77 comment [7649476052](https://github.com/vbv83557-arch/SAMASSVOD/issues/77#issuecomment-7649476052)، تم التحقق من SAMASSVOD_CI workflow `.github/workflows/private-source-android-ci.yml` على الرأس النهائي الحالي دون أي تعديل لاحق على الفرع:

- PR #171 / branch `ai/ali/prompt-5-more-hub-ui` exact HEAD: `51d4ffab6774e21d719d1bed7caf61f86eb97809`.
- Run [48959507190](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48959507190), run #124, event `workflow_dispatch`, attempt 1 — **SUCCESS**.
- Run title يحدد اسم الفرع وsource SHA أعلاه حرفياً. سجل Android job يؤكد:
  - checkout للمستودع الخاص `vbv83557-arch/SAMASSVOD` باستخدام ref = `51d4ffab6774e21d719d1bed7caf61f86eb97809`.
  - `git rev-parse HEAD` أعاد SHA نفسه، وتحقق `EXPECTED_SOURCE_REF` نجح؛ الرسالة: `Checked out manual at exact source commit: 51d4ffab6774e21d719d1bed7caf61f86eb97809`.
  - JDK 21 وGradle 9.9.3 وAndroid SDK setup: PASS.
  - أمر التحقق `lintDebug testDebugUnitTest assembleDebug`: PASS، والسجل ينتهي بـ `BUILD SUCCESSFUL in 3m 39s`.
  - خطوات `Android Lint, unit tests, and Debug APK build` و`Upload Debug APK`: SUCCESS.
- Debug APK artifact من نفس التشغيل:
  - ID: **16610945559**.
  - Name: `samavod-debug-51d4ffab6774e21d719d1bed7caf61f86eb97809`.
  - Size: **3,636,879 bytes**.
  - SHA-256: `02642de0142e041b8a55067bf4b05df237c29c131f22f2c9a5c56a6fd5bffe35`.
  - Artifact API يؤكد أنه تابع إلى run 48959507190 وغير منتهي الصلاحية؛ تاريخ الانتهاء 2026-12-19 09:50:47 UTC.
- الـworkflow metadata `head_sha` يعود إلى controller repository commit `bcec37de018d8e8a35813431180cab046f8ff740`، وليس source repo. مطابقة المصدر مثبتة من run title وخطوات checkout والتحقق الفعلية أعلاه، ولا أخلط بينهما.
- Signed Release APK: **NOT_RUN / غير مشمول في relay**؛ يبقى حصراً في private source CI على main وفق قرار سالم.
- اختبارات الجهاز الفعلي، SAF/OpenList live، playback، install/upgrade/restore: **NOT_RUN**.

[VERIFIED] هذا التشغيل يطابق exact report-bearing HEAD الحالي ويغلق عائق exact-head CI لهذه المهمة. لا توجد حاجة إلى commit تقرير آخر بعد هذا التشغيل؛ أي تعديل لاحق سيستلزم CI جديداً على SHA الناتج.

الحالة: **SUBMITTED / UNDER_PRIMARY_REVIEW**؛ PR #171 يبقى Draft/Open بانتظار مراجعة سالم المستقلة وقرار القبول. لا self-approval ولا merge.


## توثيق مراجعة سالم لنتيجة exact-head CI — 2026-12-12

[VERIFIED] تم توثيق نتيجة التشغيل المعتمد على report-bearing HEAD السابق `caf9896a9f8e6e54af583c1434dd7932f8b6720b` وفق مراجعة سالم في PR #171 comment [7649791090](https://github.com/vbv83557-arch/SAMASSVOD/pull/171#issuecomment-7649791090):

- SAMASSVOD_CI run [48960581638](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48960581638), attempt 2: checkout والتحقق من source SHA وتهيئة JDK 21 وGradle 9.9.3 وAndroid SDK نجحت.
- `lintDebug` و`assembleDebug` اكتملتا بنجاح في سجل Gradle.
- `testDebugUnitTest` فشلت أثناء اختبارات Robolectric؛ تكرر stack signature عبر فئات اختبار مستقلة: `MavenArtifactFetcher.java:129` ثم `ExecutionException` ثم `java.io.IOException at HttpURLConnection.java:2034`. شمل ذلك `MoreHubUiRendererTest`.
- إعداد Robolectric في `app/build.gradle.kts` يحدد مستودع الاعتماديات `https://repo.maven.apache.org/maven2`. لذلك الآلية المشتركة المرصودة هي محاولة Robolectric جلب artifact من Maven عن بُعد.
- السجل المتاح لا يحتوي رسالة IOException الأصلية ولا artifact URL ولا HTTP response/status. لذلك السبب الجذري الدقيق على مستوى النقل **NOT ESTABLISHED**. لا يوجد دليل كافٍ لتصنيف محاولة الاختبار هذه HTTP 429، ولا أنسبها إلى assertion أو منطق التطبيق.
- لم يُرفع Debug APK في هذا التشغيل؛ لا يوجد artifact لهذا الـHEAD. لا أدّعي نجاح Unit/Robolectric أو exact-head CI.
- لم تتغير ملفات التطبيق أو الاختبارات في هذا التصحيح؛ هذا تحديث توثيقي فقط. تبقى الاختبارات المستهدفة 9 Presentation JVM + 13 Renderer Robolectric = 22، لكن نتائج تشغيلها على هذا الـHEAD غير ناجحة/غير مكتملة كما سبق.

[BLOCKED] يتطلب إغلاق بوابة CI إعادة تشغيل التحقق عبر `vbv83557-arch/SAMASSVOD_CI` على report-bearing HEAD الناتج عن هذا التحديث، مع مطابقة source SHA في عنوان التشغيل وخطوة checkout. لا يُنقل نجاح أي predecessor إلى الرأس الجديد. إذا تكرر IOException دون تفاصيل النقل، يُسجل العائق كما هو ولا تُجرى تغييرات إنتاجية تخمينية.

الحالة: **SUBMITTED / UNDER_PRIMARY_REVIEW — [BLOCKED] exact-head CI**. PR #171 يبقى Draft/Open؛ لا self-approval ولا merge. قرار المراجعة والقبول والدمج لسالم.


## إعادة محاولة CI على HEAD الدقيق الحامل للتقرير — 2026-12-12 (Exact report-bearing HEAD CI retry — 2026-12-12)

[VERIFIED] تم استكمال إعادة محاولة SAMASSVOD_CI run **48964154267 / attempt 2** على source SHA الدقيق `efc96e5234777309ce7bc11b00037e98d5466823` (فرع `ai/ali/prompt-5-more-hub-ui`). سجل التشغيل يثبت checkout للـSHA نفسه عبر `ref` و`git rev-parse` و`EXPECTED_SOURCE_REF`، ثم:

- JDK 21 وGradle 9.9.3 وAndroid SDK setup: PASS.
- `lintDebug`: PASS.
- `testDebugUnitTest`: PASS.
- `assembleDebug`: PASS.
- سجل Gradle: `BUILD SUCCESSFUL in 4m 37s`.
- خطوة Upload Debug APK: SUCCESS.

بيانات artifact من التشغيل نفسه:
- Run: https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48964154267
- Artifact ID: **16613330611**.
- Name: `samavod-debug-efc96e5234777309ce7bc11b00037e98d5466823`.
- Size: **3,636,874 bytes**.
- SHA-256: `165ea603630065c287e7a3e5d4edda14a66407271dd44c3bda1aeb8f62854d1f`.
- Artifact download: https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48964154267/artifacts/16613330611

المحاولة الأولى من run نفسه فشلت بسبب Maven Central HTTP 429 أثناء جلب `org.robolectric:nativeruntime-dist-compat:1.0.16`; لا تمثل فشل اختبار تطبيقي. إعادة المحاولة الثانية على نفس SHA أكملت جميع الاختبارات والبناء ورفع artifact بنجاح.

هذا التحديث يضيف نتيجة CI إلى التقرير وينشئ report-bearing HEAD جديداً؛ لذلك لا تُنقل نتيجة run أعلاه إلى commit التقرير الناتج. يلزم تشغيل SAMASSVOD_CI جديد على exact HEAD بعد هذا التحديث، ثم مطابقة SHA في عنوان التشغيل وسجل checkout قبل اعتبار التسليم نهائياً. لا تُجرى تعديلات تقرير إضافية بعد ذلك التحقق.

الحالة المرحلية: **SUBMITTED / UNDER_PRIMARY_REVIEW**؛ PR #171 يبقى Draft/Open، دون self-approval أو merge. اختبارات الجهاز الفعلي وSAF/OpenList live وplayback وinstall/upgrade/restore تبقى **NOT_RUN**، وSigned Release خارج نطاق relay.


## إغلاق CI الدقيق لـHEAD الحامل للتقرير — 2026-12-12 (Exact report-bearing HEAD CI closure — 2026-12-12)

[VERIFIED] تم التحقق من تشغيل SAMASSVOD_CI رقم **48965451766** على report-bearing source HEAD السابق `abb757ebbef3eada23264e7bde325531d5d9355e` لفرع `ai/ali/prompt-5-more-hub-ui`:

- سجل Android job يؤكد أن checkout ref و`git rev-parse HEAD` و`EXPECTED_SOURCE_REF` تطابقت جميعها مع `abb757ebbef3eada23264e7bde325531d5d9355e`.
- Android Lint: PASS.
- `testDebugUnitTest`: PASS.
- `assembleDebug`: PASS؛ سجل Gradle ينتهي بـ `BUILD SUCCESSFUL in 3m 10s`.
- رفع Debug APK: PASS.
- Artifact ID: **16622272957**.
- Artifact name: `samavod-debug-abb757ebbef3eada23264e7bde325531d5d9355e`.
- الحجم: **3,636,875 bytes**.
- SHA-256 للـartifact archive: `d6a58ddbef01b8ef4c119bee7762e692b06407f1884d2249372b90320de88b92`.
- Run: https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48965451766
- Artifact: https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48965451766/artifacts/16622272957

المحاولة الأولى واجهت Maven Central HTTP 429 وفق triage سالم في Issue #77؛ نتيجة التشغيل الناجحة أعلاه تثبت اجتياز الاختبارات والبناء على نفس source SHA. لا يُخلط `head_sha` الخاص بمستودع CI relay مع source SHA؛ مصدر التحقق هو سجل checkout و`EXPECTED_SOURCE_REF`.

هذا التحديث التوثيقي ينشئ report-bearing HEAD جديداً. لذلك فإن run **48965451766** دليل على source HEAD السابق فقط، ولا يُنقل تلقائياً إلى commit التقرير الجديد. يلزم CI جديد على exact report-bearing HEAD الناتج. لا تعديل على ملفات التطبيق أو الاختبارات.

الحالة: **SUBMITTED / UNDER_PRIMARY_REVIEW**؛ PR #171 يبقى Draft/Open. لا self-approval أو merge. Signed Release خارج نطاق relay، واختبارات الجهاز الفعلي وSAF/OpenList live وplayback وinstall/upgrade/restore تبقى NOT_RUN.


## مزامنة main وإغلاق مراجعة UNAVAILABLE — 2026-12-12

[VERIFIED] نُفذت مزامنة فرع AI-032 مع أحدث `main` بدمج عادي دون rebase أو force-push:

- Main SHA المدمج: `d1edfd446921fc94b4d33803af8e941351798714`.
- HEAD السابق للفرع: `1d0fa26ee4ee644d9b2060c7f720832ee8bc9547`.
- Merge commit: `e43039de80f5fd3b721d58ecc40d6544d548c8ae`؛ main هو الأب الأول وHEAD السابق للفرع هو الأب الثاني.
- المقارنة مع main: 35 commits ahead / 0 behind.
- ظل فرق المهمة محصوراً في ملفات AI-032 الخمسة المسموح بها؛ لم تُعدّل ملفات MainActivity أو SideDrawer أو Sections أو ملفات خالد/سعود أو backend/DB.

### تحقق UNAVAILABLE وAccessibility

[VERIFIED] تمت مراجعة اختبار Robolectric `unavailableCardIsSingleAccessibilityNodeWithFullReasonAndNoAction` في `MoreHubUiRendererTest.kt`. الاختبار يتحقق من:
- أن البطاقة هي عقدة Accessibility الوحيدة لمحتوى الميزة، وأن title/description/status مستبعدة من شجرة الأبناء.
- تضمين العنوان والوصف والحالة وسبب عدم التوفر الكامل في `contentDescription`.
- بقاء البطاقة disabled وغير clickable وغير focusable.
- أن `performClick()` لا ينفذ callback وأن عدد الاستدعاءات يبقى صفراً.
- عرض النص `Unavailable — Requires setup` للمستخدم.

كما يؤكد اختبار `unavailableFeatureIsVisibleDisabledAndNeverInvokesItsInputCallback` عدم تفعيل العنصر وعدم تنفيذ callback، ويغطي اختبار Presentation اشتراط سبب محلي صريح وإزالة callback من حالة UNAVAILABLE.

### جرد الاختبارات المستهدفة الحالي

- Presentation JVM: 9 اختبارات.
- Renderer Robolectric: 13 اختباراً.
- الإجمالي: 22 اختباراً مستهدفاً.
- هذه نتائج مراجعة ملفات الاختبار؛ لا تُعد بديلاً عن نتيجة تشغيل CI.

### CI بعد المزامنة

- تشغيل Android CI الأصلي PR run [49003913401](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49003913401) بدأ على merge commit `e43039de80f5fd3b721d58ecc40d6544d548c8ae`.
- عند إنشاء هذا الملحق، كان التشغيل ما يزال قيد التنفيذ؛ لذلك لا أسجل Lint أو Unit/Robolectric أو Debug APK كـPASS.
- هذا الملحق يغيّر report-bearing HEAD؛ لا تُنقل نتيجة run 49003913401 إلى الرأس الناتج. يلزم CI جديد على exact final HEAD بعد هذا التحديث.
- Signed Release في pull_request workflow متوقع أن يكون SKIPPED، ولا يُسجل PASS.
- اختبارات الجهاز الفعلي وSAF/OpenList live وplayback وinstall/upgrade/restore تبقى NOT_RUN حتى Prompt 17.

الحالة: **SUBMITTED / UNDER_PRIMARY_REVIEW**. لا self-approval ولا merge؛ سالم يحتفظ بالمراجعة والقبول والدمج النهائي.


## Android CI بعد مزامنة main والتحقق النهائي من UNAVAILABLE — 2026-12-12

[VERIFIED] اكتمل Android CI run **49004028302** (Android CI #1466) على report-bearing/source HEAD الدقيق `e1987293e431da7cdd7d2cc8818e6da780fb28f9` لفرع `ai/ali/prompt-5-more-hub-ui` وPR #171:
- Workflow: `.github/workflows/android-ci.yml`; event: `pull_request`; conclusion: **SUCCESS**.
- Job `Unit tests and debug APK`: **SUCCESS**.
- Scope guard: PASS.
- Android Lint + unit tests + Debug APK build (Robolectric mirror): PASS.
- رفع Debug APK وتقارير الاختبار: PASS.
- Debug artifact ID: **16630085034**.
- Artifact name: `samavod-debug-44ce58deb045144ce2da40a2636afd7f230e3258`.
- الحجم: **3,980,979 bytes**.
- SHA-256: `9a108fa62c0924dbe6b8cc7406f92cd383624ea9ba8fae9e8955a436c65f1b3f`.
- Artifact metadata تربطه بنفس run وsource SHA أعلاه؛ غير منتهي الصلاحية وقت الفحص.
- Run: https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49004028302
- Signed Release APK: **SKIPPED** في pull_request workflow، وليس PASS.

هذا التشغيل يثبت اجتياز بوابة Android CI على source/test/report HEAD المذكور، بما في ذلك اختبارات UNAVAILABLE ذات الـ22 حالة المستهدفة بعد مزامنة main. إضافة هذا الملحق تنشئ report-bearing HEAD جديداً؛ لذلك يجب أن ينجح Android CI تلقائياً على commit الناتج، وأن تتم مطابقة SHA حرفياً قبل إعلان أن هذا التقرير النهائي اجتاز CI. لا تُنقل نتيجة run 49004028302 إلى commit التقرير الجديد.

اختبارات الجهاز الفعلي وSAF/OpenList live وplayback وinstall/upgrade/restore: **NOT_RUN** (Prompt 17/تكامل المضيف). Signed Release خارج نتيجة هذا PR workflow.

الحالة: **SUBMITTED / UNDER_PRIMARY_REVIEW**؛ PR #171 يبقى Draft/Open. لا self-approval ولا merge؛ قرار المراجعة والقبول والدمج لسالم.


## إعادة محاولة Android CI على HEAD الحالي — 2026-12-12

[VERIFIED] اكتملت إعادة محاولة Android CI run **49004733243**, attempt **2**, على source HEAD الدقيق `d072b0726f59e43ba02039ee3837d53134fd898b` لفرع `ai/ali/prompt-5-more-hub-ui`:

- Run conclusion: **SUCCESS**.
- Job `Unit tests and debug APK`: **SUCCESS**.
- Scope guard: PASS.
- Android Lint: PASS.
- `testDebugUnitTest` / Robolectric: PASS.
- Debug APK build: PASS.
- Upload Debug APK and test reports: PASS.
- Signed Release APK: **SKIPPED** لحدث pull_request؛ ليس PASS.
- Run: https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49004733243

Artifact المرتبط بالتشغيل الناجح والمحاولة الثانية:
- Artifact ID: **16629928376**.
- Name: `samavod-debug-d5474438bc24c35e2d856df79dffa08107bad6f5`.
- Size: **3,977,316 bytes**.
- SHA-256: `f20aa281bac072dcf3a7b7d1e123ebc214e98bf44857ecaa920adcf03a2a3122`.
- Artifact metadata يؤكد run ID وbranch وsource SHA أعلاه، وهو غير منتهي الصلاحية وقت التحقق.
- Artifact #16630200562 يخص محاولة/رفعاً آخر ضمن run نفسه، ولا أخلطه مع artifact المحاولة الناجحة أعلاه.

المحاولة الأولى على نفس SHA واجهت IOException أثناء جلب Robolectric remote artifacts؛ لا تُنسب تلك النتيجة إلى التطبيق بعد نجاح إعادة المحاولة الثانية. نتيجة المحاولة الثانية تثبت نجاح lint/unit/Robolectric/debug build على SHA `d072b0726f59e43ba02039ee3837d53134fd898b`.

هذا الملحق يغيّر report-bearing HEAD؛ لذلك لا تُنقل نتيجة run 49004733243 إلى commit التقرير الناتج. يجب أن يعمل Android CI جديد تلقائياً على exact HEAD الناتج عن هذا التحديث، ثم تتم مطابقة SHA والنتيجة والـartifact قبل إغلاق بوابة CI النهائية.

الحالة المرحلية: **SUBMITTED / UNDER_PRIMARY_REVIEW**. PR #171 يبقى Draft/Open. لا self-approval ولا merge. اختبارات الجهاز الفعلي وSAF/OpenList live وplayback وinstall/upgrade/restore تبقى **NOT_RUN**؛ Signed Release خارج نطاق pull_request workflow.

## تصحيح التقرير النهائي — UNAVAILABLE + exact report-bearing CI — 2026-12-13

[VERIFIED] أُعيدت مطابقة حالة اختبار UNAVAILABLE مع كود الاختبار الموجود في HEAD الحالي، ثم تحققت من تشغيل Android CI الذي يطابق report-bearing HEAD السابق حرفياً:

- Branch: `ai/ali/prompt-5-more-hub-ui`.
- Source/report HEAD قبل هذا التصحيح: `023e0bbbae618153c6081ba85297dc14a1f8167e`.
- Android CI run **49009283794** — conclusion **SUCCESS**، event `pull_request`.
- Run head SHA يساوي source/report HEAD أعلاه حرفياً.
- Job `Unit tests and debug APK`: SUCCESS.
- Scope guard: PASS.
- JDK 21 / Android SDK / Gradle setup: PASS.
- Android Lint + `testDebugUnitTest` (Unit/Robolectric) + `assembleDebug`: PASS.
- Upload Debug APK and test reports: PASS.
- Signed release APK: **SKIPPED** في pull_request workflow؛ لا يُسجل PASS.
- Run: https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49009283794

### Artifact المرتبط بنفس التشغيل
- Artifact ID: **16630909737**.
- Name: `samavod-debug-ad2a385ce7a2796e1489ada89a6d6085060f064a`.
- Size: **3,978,204 bytes**.
- Artifact metadata: run ID وbranch وsource SHA مطابقون؛ artifact غير منتهي الصلاحية وقت الفحص.

### مراجعة UNAVAILABLE
- `unavailableCardIsSingleAccessibilityNodeWithFullReasonAndNoAction` يتحقق من عقدة Accessibility واحدة، والوصف الكامل، والحالة disabled/non-clickable/non-focusable، وعدم تنفيذ callback.
- اختبارات Presentation/Renderer المستهدفة: **9 + 13 = 22**.
- لا تُخلط هذه النتيجة باختبارات الجهاز أو تكامل المضيف؛ physical device وSAF/OpenList live وplayback وinstall/upgrade/restore تظل **NOT_RUN** حتى Prompt 17.

[VERIFIED] هذا التشغيل يثبت نجاح Android CI على HEAD `023e0bbbae618153c6081ba85297dc14a1f8167e` قبل إضافة هذا التصحيح التوثيقي. وبما أن هذا التحديث ينشئ report-bearing HEAD جديداً، فلا يُنقل نجاح run **49009283794** إلى commit التقرير الناتج. يلزم تشغيل Android CI جديد على exact report-bearing HEAD الجديد ومطابقة `head_sha` قبل اعتبار التقرير النهائي متحققاً.

الحالة: **SUBMITTED / UNDER_PRIMARY_REVIEW**. PR #171 يبقى Draft/Open؛ لا self-approval ولا merge. سالم يحتفظ بالمراجعة والقبول والدمج النهائي.

## CI النهائي الدقيق لـHEAD الحامل للتقرير — 2026-12-13 (Exact final report-bearing HEAD CI — 2026-12-13)

[VERIFIED] اكتمل Android CI على exact report-bearing/source HEAD الحالي قبل هذا الملحق:

- Branch: `ai/ali/prompt-5-more-hub-ui`.
- Source/report HEAD: `ce2f6b724d521b5036fc16a2e357ed32ebdfa721`.
- Android CI run **49091219173**, event `pull_request`, conclusion **SUCCESS**.
- Job `Unit tests and debug APK`: SUCCESS.
- Scope guard: PASS.
- Android Lint: PASS.
- `testDebugUnitTest` / Unit + Robolectric: PASS.
- `assembleDebug`: PASS.
- Upload Debug APK and test reports: PASS.
- Signed Release APK: **SKIPPED** for pull_request; not claimed PASS.
- Run: https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49091219173

### ملف APK الناتج للتصحيح — نفس التشغيل وSHA المصدر (Debug APK artifact — same run and source SHA)
- Artifact ID: **16665934000**.
- Name: `samavod-debug-2c45e0769fa4e0e27f521269b9e6da3ab59900c4`.
- Size: **3,979,207 bytes**.
- SHA-256: `03dd5a3819516f60e6928e379fbf6e796355e4ce31bf3c0235ee41aa223458c5`.
- Artifact metadata confirms run ID **49091219173**, branch `ai/ali/prompt-5-more-hub-ui`, and source SHA `ce2f6b724d521b5036fc16a2e357ed32ebdfa721`; not expired at verification.
- Artifact expires: 2027-01-12T09:13:41Z.

[VERIFIED] This run and artifact match the same source/report HEAD `ce2f6b724d521b5036fc16a2e357ed32ebdfa721`. This paragraph itself changes the report and creates a new report-bearing HEAD; therefore run **49091219173** is evidence for the immediately preceding HEAD only. A fresh Android CI run must pass on the new exact HEAD before the final report-bearing HEAD can be marked CI-verified. Do not transfer this result to the new commit.

الحالة: **SUBMITTED / UNDER_PRIMARY_REVIEW**. PR #171 remains Draft/Open. No self-approval or merge; independent review and merge authority remain with Salem. Physical-device, live SAF/OpenList, playback, install/upgrade/restore remain **NOT_RUN**; Signed Release remains **SKIPPED** for this workflow.

## تصحيح نطاق المراجعة المستقلة — 2026-12-13 (Independent review scope correction — 2026-12-13)

[VERIFIED] تم تنفيذ ملاحظة سالم على PR #171 بإزالة تغيير Workflow غير المصرح به بالكامل من فرق PR:

- Finding: `.github/workflows/android-ci.yml` كان يظهر ضمن changed files، ويحتوي فرع المهمة على pin غير صالح لـ`gradle/actions/setup-gradle`.
- الإجراء: استُعيد الملف حرفياً إلى محتوى base commit الخاص بـPR #171 `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`، دون تعديل Workflow أو محاولة إصلاحه داخل ملكية AI-032.
- Commit إزالة التغيير: `4a21432ec25f9dfb467c60f66774fdffb8d8bcb7`.
- إعادة فحص GitHub PR changed-files بعد التصحيح تؤكد بقاء الملفات الخمسة المصرح بها فقط:
  1. `app/src/main/java/com/samavod/vod/MoreHubUiPresentation.kt`
  2. `app/src/main/java/com/samavod/vod/MoreHubUiRenderer.kt`
  3. `app/src/test/java/com/samavod/vod/MoreHubUiPresentationTest.kt`
  4. `app/src/test/java/com/samavod/vod/MoreHubUiRendererTest.kt`
  5. `docs/ai-reports/ali/AI-032-prompt-5-more-hub-ui.md`
- `.github/workflows/android-ci.yml` لم يعد ضمن PR changed files. لا تغيير في ملفات سالم أو خالد أو سعود.
- تشغيل CI #49092091583 بدأ قبل إزالة الملف؛ لا يُستخدم كدليل تحقق للتصحيح الجديد ولا يُنقل إلى HEAD أحدث.

هذا الملحق يغير التقرير ويولد report-bearing HEAD جديداً؛ يجب انتظار Android CI على exact HEAD الناتج والتحقق من run/artifact قبل إغلاق بوابة CI النهائية.

الحالة: **SUBMITTED / UNDER_PRIMARY_REVIEW**؛ finding النطاق عولج في الفرع، وقرار المراجعة النهائي لسالم. PR #171 يبقى Draft/Open؛ لا self-approval ولا merge.

## إعادة محاولة بدء CI بعد تصحيح النطاق — 2026-12-13 (CI startup retry after scope correction — 2026-12-13)

[VERIFIED] أُنشئ Android CI run **49092221496** على report-bearing HEAD `40f03f6124bbf73ca8479c4271b04455c2a2332a` بعد إزالة ملف Workflow من PR. انتهى التشغيل بحالة **startup_failure** قبل إنشاء أي Job؛ endpoint الخاص بالـrun يعيد `jobs: []`. لذلك لا توجد نتيجة Lint أو Unit/Robolectric أو APK يمكن تسجيلها، ولا أتعامل مع startup_failure كفشل اختبار كود أو PASS.

- Run: https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49092221496
- Exact HEAD: `40f03f6124bbf73ca8479c4271b04455c2a2332a`.
- Job count: 0; workflow لم يبدأ تنفيذ خطوات البناء.
- The earlier #49092091583 was created before the scope correction and is not evidence for the corrected HEAD.

هذا التوثيق يغير report-bearing HEAD مجدداً؛ يلزم تشغيل Android CI جديد على exact HEAD الناتج. لا تُنقل أي نتيجة سابقة إلى هذا الرأس.

الحالة: **SUBMITTED / UNDER_PRIMARY_REVIEW**. نطاق الملفات المصحح يقتصر على ملفات AI-032 الخمسة؛ سالم يملك قرار المراجعة والقبول والدمج.

## عائق سير عمل CI الخارجي بعد تنظيف النطاق — 2026-12-13 (External CI workflow blocker after scope cleanup — 2026-12-13)

[VERIFIED] أُعيد تشغيل Android CI بعد تصحيح النطاق، لكن GitHub أنهى run **49092313367** بحالة **startup_failure** قبل إنشاء أي Job (`jobs=[]`) على report-bearing HEAD السابق `1ffbb32355b8b8307e579ffee14b8d03dc918ac8`. لا توجد خطوات build/test ولا Artifact في هذا التشغيل؛ لا أسجل PASS أو فشل اختبار تطبيق.

- Run: https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49092313367
- Exact predecessor HEAD: `1ffbb32355b8b8307e579ffee14b8d03dc918ac8`.
- PR #171 changed-files still excludes `.github/workflows/android-ci.yml`; the five-file AI-032 allowlist is preserved.
- Salem-owned PR #190 is the separate owner for Android CI workflow repair. AI-032 will not edit or copy changes to that workflow. The current CI startup blocker must be resolved through the workflow owner's PR before a meaningful exact-head Android CI result can be obtained.

الحالة: **SUBMITTED / UNDER_PRIMARY_REVIEW — CI BLOCKED BY EXTERNAL WORKFLOW STARTUP**. لا تعديل على Workflow سالم، ولا self-approval أو merge. بعد توفر workflow صالح من مالكه، يجب تشغيل Android CI على أحدث report-bearing HEAD exact ومطابقة النتيجة والـArtifact قبل اعتبار بوابة CI مغلقة.


## إعادة فحص CI للرأس الدقيق وتسوية العناصر المنتجة التاريخية — 2026-12-13 (Exact-head CI recheck and historical artifact reconciliation — 2026-12-13)

[VERIFIED] تمت إعادة مطابقة سجل CI التاريخي واختبار UNAVAILABLE مع GitHub Actions:

- Android CI run **#48784339355** (run #1346) — **SUCCESS** على exact source/report HEAD `27c91545e06645a45cfa4f970393e5410642b597`.
- يحتوي ذلك الرأس على اختبار `unavailableCardIsSingleAccessibilityNodeWithFullReasonAndNoAction`.
- Artifact المسجل في بيانات التسليم المعاصرة: **#16522369307**، الاسم `samavod-debug-5388a3f023b13f3cbb8d374c2953de75ac72f3f6`، الحجم **3,981,892 bytes**، SHA-256 `ccb9d4082eebeee8abe2e7a79a6fa031cf89c0a03d1a28be018c820a9d1f1275`.
- **ملاحظة الاحتفاظ:** فحص GitHub الحالي لقائمة artifacts الخاصة بالتشغيل #48784339355 أعاد قائمة فارغة، ومحاولة تنزيل artifact #16522369307 أعادت HTTP 404. لذلك نحفظ ID والاسم والحجم والبصمة كبيانات تاريخية سبق تسجيلها، لكن لا نزعم أن ملف ZIP ما زال متاحاً للتنزيل أو أن metadata أعيد التحقق منها من artifact حي في هذا الفحص.
- Signed Release APK: **SKIPPED** في pull_request؛ ليس PASS.

[VERIFIED] آخر تشغيل Android CI ظاهر على report-bearing HEAD السابق `e4c83aa700fbe661ea6368c1ac09762402b2cd94` هو **#49092367948**، وانتهى `startup_failure` قبل إنشاء أي Job (`jobs=[]`). لا توجد نتائج Lint/Unit/Debug ولا Artifact لهذا التشغيل. هذا عطل بدء workflow وليس فشل assertion في التطبيق.

[BLOCKED] سبب استمرار العائق خارجي عن نطاق AI-032: إصلاح Workflow مملوك لسالم في PR #190، وما زال PR غير مدمج وفق آخر تحقق. CI #49003240269 ناجح على HEAD الخاص بذلك PR، لكنه لا يثبت إصلاح `main` ما دام التغيير غير مدمج. لا أعدل Workflow سالم ولا أكرر عمله.

هذا الملحق ينشئ report-bearing HEAD جديداً. لذلك **لا يوجد حتى الآن CI ناجح على exact final report-bearing HEAD الناتج عن هذا الملحق**؛ يجب إعادة تشغيل Android CI بعد حل عائق Workflow ودمج إصلاحه، ثم مطابقة SHA والـArtifact حرفياً.

الحالة: **SUBMITTED / UNDER_PRIMARY_REVIEW — BLOCKED BY SALEM-OWNED WORKFLOW REPAIR**. لا self-approval ولا merge. اختبارات الجهاز الفعلي وSAF/OpenList live وplayback وinstall/upgrade/restore تبقى **NOT_RUN** حتى Prompt 17.


## محاولة CI الدقيقة لـ HEAD الحامل للتقرير بعد تسوية العناصر المنتجة — 2026-12-13 (Exact report-bearing HEAD CI attempt after artifact reconciliation — 2026-12-13)

[VERIFIED] Android CI run **#49092780900** was created for report-bearing HEAD `a840a11072a7814542736d0eef77dbb1596446d6` and ended **startup_failure** before any job was created. Jobs API returned an empty list; no Lint, Unit/Robolectric, Debug build, or Artifact exists for this run. This is not an application test failure.

- Run: https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49092780900
- Exact source HEAD: `a840a11072a7814542736d0eef77dbb1596446d6`.
- Conclusion: `startup_failure`; jobs: 0; artifact: none.

[BLOCKED] This is the latest observed exact-head CI attempt, but this report append itself creates a newer report-bearing HEAD. Since Salem-owned workflow repair PR #190 remains unmerged and main's Android workflow is still unable to start, no successful exact-head CI can currently be obtained. Do not transfer #49092780900 to the new HEAD. After the workflow is repaired on main, trigger and verify Android CI on the then-current report-bearing HEAD and record its artifact.

الحالة: **SUBMITTED / UNDER_PRIMARY_REVIEW — BLOCKED BY EXTERNAL WORKFLOW STARTUP**. لا self-approval ولا merge.


## تصحيح نطاق PR والتحقق من أحدث report-bearing HEAD — 2026-12-13

[VERIFIED] بعد إعادة المقارنة مع base الحالي لـPR #171 (`main` عند `d1edfd446921fc94b4d33803af8e941351798714`)، ظهر أن ملف `.github/workflows/android-ci.yml` ما زال ضمن diff رغم التصحيح السابق؛ كانت نسخة الفرع `fed0a50bc12aefc4d2cd5de127c5aca424782841` أقدم من نسخة base الحالية. تمت معالجة ذلك حصراً بإرجاع الملف في فرع AI-032 إلى محتوى base الحالي حرفياً، دون تعديل سلوك Workflow أو إصلاحه:
- تصحيح الاستعادة: commit `ee5b5f7818675564254953ce74ceef7eeadf3b3c`.
- Blob الفرع أصبح مطابقاً لـmain: `6712dea41c2a3202011ed7579383b334993fb333`.
- Compare بعد التصحيح: 47 ahead / 0 behind، والملفات المتغيرة بالضبط خمسة ضمن allowlist AI-032؛ `.github/workflows/android-ci.yml` غير موجود في diff.
- لم تتغير ملفات Salem/Khaled/Saud أو MainActivity أو backend أو database.

[VERIFIED] إعادة التحقق من التشغيل النهائي السابق:
- Report-bearing HEAD السابق: `945eb5e181f0f14523291b03780b286b870061e0`.
- Android CI #49092808930 مرتبط بهذا الرأس exact، لكنه انتهى `startup_failure` مع 0 jobs و0 artifacts؛ لم يبدأ Lint أو Unit/Robolectric أو Debug build. هذا عطل بدء Workflow وليس فشل اختبار تطبيق.
- لا تُنقل نتيجة أي تشغيل سابق إلى الرأس الناتج عن تصحيح النطاق أعلاه أو إلى أي report-bearing HEAD لاحق.

[VERIFIED] يظل الدليل التاريخي المطلوب لـUNAVAILABLE كما يلي: Android CI #48784339355 نجح على exact source HEAD `27c91545e06645a45cfa4f970393e5410642b597`، متضمناً الاختبار `unavailableCardIsSingleAccessibilityNodeWithFullReasonAndNoAction`. Artifact المسجل تاريخياً هو #16522369307، `samavod-debug-5388a3f023b13f3cbb8d374c2953de75ac72f3f6`، 3,981,892 bytes، SHA-256 `ccb9d4082eebeee8abe2e7a79a6fa031cf89c0a03d1a28be018c820a9d1f1275`. فحص GitHub الحالي لا يعيد هذا الـartifact (القائمة فارغة/HTTP 404 عند التنزيل)، لذلك يبقى مرجعاً تاريخياً ولا نزعم توفر ZIP للتنزيل. Signed Release كان SKIPPED في pull_request.

[BLOCKED] ما زال exact-head CI النهائي مطلوباً بعد هذا الملحق. main الحالي يحتفظ بمرجع setup-gradle غير الصالح؛ إصلاحه مملوك لسالم في PR #190، وهو OPEN/DRAFT وغير مدمج. CI الناجح على PR #190 لا يصلح main قبل الدمج، ولا أعدل Workflow أو PR سالم. بعد معالجة سالم للاعتماد، يجب تشغيل Android CI على أحدث report-bearing HEAD ومطابقة SHA والـArtifact حرفياً.

الحالة: SUBMITTED / UNDER_PRIMARY_REVIEW — scope diff مصحح إلى الملفات الخمسة المسموحة؛ exact-head CI ما زال BLOCKED باعتماد Workflow خارج ملكية AI-032. لا self-approval ولا merge.



## متابعة مراجعة سالم — مطابقة HEAD الدقيق الحالي للتقرير (2026-12-13) (Salem review follow-up — exact current report HEAD reconciliation (2026-12-13))

[VERIFIED] استجابةً لملاحظة سالم في Issue #77 comment بتاريخ 2026-12-13، تمت مطابقة سجل التقرير مع حالة PR وGitHub Actions الحالية:

- HEAD الذي اجتاز Android CI قبل هذا الملحق: `2b95d970889502320e7ed9caefb768741a9bc3b7` على الفرع `ai/ali/prompt-5-more-hub-ui`.
- Android CI run [#49096323527](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49096323527): **SUCCESS** على exact SHA أعلاه، event `pull_request`.
- Scope guard، إعداد JDK 21 وAndroid SDK وGradle، Android Lint، `testDebugUnitTest` (Unit/Robolectric)، `assembleDebug`، ورفع Debug APK وتقارير الاختبارات: **PASS**.
- Signed Release APK: **SKIPPED** في workflow الخاص بحدث pull_request؛ لا أسجلها PASS.
- Debug artifact **#16668907210**: `samavod-debug-c96b7af02bfedb1d743ecccd555a3da32d31690c`، الحجم **3,982,654 bytes**، SHA-256 `1ec15eaa1b6b44f5b256ce4466195de9d267b060fef3e3936e4fd3f70a0f33ab`. تؤكد metadata أن artifact تابع إلى run #49096323527 والفرع والرأس exact أعلاه؛ كان artifact غير منتهي الصلاحية عند الفحص (ينتهي 2027-01-12).
- هذا التشغيل هو الدليل الحالي الذي حل محل حالة startup_failure السابقة في الملحقات التاريخية. تبقى runs #49092808930 وما قبلها محفوظة كسجل تاريخي ولا تُنسب إلى HEAD الحالي.
- فحص compare من main الحالي `d1edfd446921fc94b4d33803af8e941351798714` إلى `2b95d970889502320e7ed9caefb768741a9bc3b7` أظهر **48 ahead / 0 behind** وخمسة ملفات فقط ضمن allowlist AI-032؛ لا يظهر `.github/workflows/android-ci.yml` في قائمة الملفات المقارنة. لا توجد تغييرات على MainActivity أو ملفات backend/database أو ملكية خالد/سعود/سالم.
- اختبار UNAVAILABLE accessibility `unavailableCardIsSingleAccessibilityNodeWithFullReasonAndNoAction` موجود ضمن تغطية Renderer (13 Robolectric tests)، مع 9 Presentation JVM tests؛ الإجمالي المستهدف 22 اختباراً.

هذا الملحق يحدّث التقرير فقط ولا يغيّر كود الإنتاج أو الاختبارات. ينشئ commit/report-bearing HEAD جديداً؛ لذلك CI #49096323527 **لا** يثبت هذا الرأس الجديد. يجب التحقق من Android CI على exact report-bearing HEAD الناتج بعد هذا التحديث، ثم تسجيل run/artifact الجديدين في وصف PR #171. لا يُستخدم CI تاريخي لإغلاق بوابة الرأس الجديد.

الحالة: **SUBMITTED / UNDER_PRIMARY_REVIEW**. سالم وحده يملك قرار القبول والدمج؛ لا self-approval ولا merge. اختبارات الهاتف الفعلي وSAF/OpenList الحي وplayback وinstall/upgrade/restore تبقى **NOT_RUN** حتى Prompt 17.


## مطابقة CI والملف الناتج عند السلف الدقيق الحامل للتقرير — 2026-12-13 (Exact report-bearing predecessor CI and artifact reconciliation — 2026-12-13)

[VERIFIED] The report-bearing HEAD immediately before this addendum, `d9566f1ae2643dc3acf1915030f4f08ab1bdeb24`, completed Android CI successfully:

- Android CI [run #49099575375](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49099575375): **SUCCESS**, event `pull_request`, exact `head_sha=d9566f1ae2643dc3acf1915030f4f08ab1bdeb24`.
- Job `Unit tests and debug APK`: **SUCCESS**. Scope guard, JDK 21, Android SDK/build tools, Gradle setup, Android Lint, unit tests/Robolectric, Debug APK build, and artifact/test-report upload all completed successfully.
- Job `Signed release APK`: **SKIPPED** by the pull_request workflow; it is not a PASS.
- Debug artifact [#16670436818](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49099575375): `samavod-debug-ac9a9cbe890276f2dc2a121f407d15cdd63c4f46`, **3,978,725 bytes**, SHA-256 `51a5d44c092699eb3a09c5fd64e6720b88e52cc0cea39ff1d96dab8bc7bc3087`. GitHub artifact metadata binds it to run #49099575375, branch `ai/ali/prompt-5-more-hub-ui`, and the exact SHA above; it was not expired at verification (expires 2027-01-12).
- Historical Android CI [#48784339355](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48784339355) is **SUCCESS** on exact source SHA `27c91545e06645a45cfa4f970393e5410642b597`, including the UNAVAILABLE accessibility regression coverage. Its historical artifact is #16522369307, `samavod-debug-5388a3f023b13f3cbb8d374c2953de75ac72f3f6`, 3,981,892 bytes, SHA-256 `ccb9d4082eebeee8abe2e7a79a6fa031cf89c0a03d1a28be018c820a9d1f1275`. The current GitHub run-artifact API returns `total_count=0` for #48784339355; the artifact metadata is retained as historical evidence only and no downloadable ZIP is claimed.
- The report addendum itself creates a new report-bearing commit. Therefore run #49099575375 is predecessor evidence only; a fresh Android CI run on the new report-bearing HEAD is required. The final exact-head run/artifact will be recorded in PR #171's description without another report mutation, avoiding a self-referential commit/CI loop.

[VERIFIED] Current-main comparison remains the scope authority: the effective net diff contains the five authorized AI-032 files (two More Hub UI files, two tests, and this report). The workflow file is byte-identical between current `main` and the AI-032 branch; it is not an effective changed file in the current-main comparison. No workflow, MainActivity, backend, database, or other-owner files are changed by this report update.

Status: **SUBMITTED / UNDER_PRIMARY_REVIEW**. No self-approval or merge. Prompt 17 real-device/live SAF/OpenList/playback/install-upgrade/restore checks remain **NOT_RUN**.


## فشل Android CI عند HEAD الدقيق الحامل للتقرير وإعادة محاولة محدودة — 2026-12-13 (Exact report-bearing HEAD Android CI failure and bounded retry — 2026-12-13)

[VERIFIED] Android CI [run #49100061355](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49100061355) was triggered on exact report-bearing/source HEAD `507c4c76df19291b725814cdb9a5e17c8b52f1cb`, branch `ai/ali/prompt-5-more-hub-ui`. The initial attempt and the bounded job-only retry both ended **FAILURE** in `:app:testDebugUnitTest`.

- Initial attempt: Unit tests and debug APK job #151035887013.
- Retry: job #151036811416; retry was executed on the same exact source SHA, without source changes.
- Both logs show multiple unrelated repository-wide Robolectric tests failing while Robolectric's `MavenArtifactFetcher` fetches its runtime dependency: `AssertionError at MavenArtifactFetcher.java:129`, caused by `ExecutionException`, then `FileNotFoundException` / `IOException` in `HttpURLConnection`. The available logs do not expose a reliable HTTP status or original transport response. The underlying cause is therefore **NOT ESTABLISHED**; this is not evidence of a More Hub assertion failure.
- Android Lint and Debug APK packaging completed before the test task's failure. The run is nevertheless **NOT PASS** because `:app:testDebugUnitTest` failed.
- Diagnostic artifact from the initial attempt: #16670237461, `samavod-debug-aa7e028d55c0063441f6a2e7a3e807594a43567c`, 4,545,647 bytes, SHA-256 `2f6d9b17def39f696793c3ab621d73038b9870e7ba9289f3f941b745add7a706`.
- Diagnostic artifact from the retry: #16669853495, `samavod-debug-aa7e028d55c0063441f6a2e7a3e807594a43567c`, 4,549,418 bytes, SHA-256 `2ee7bf2700d6d6760edcebe59e5ba39cdd830a55ddeed4c37744f90a17625039`.
- Both artifacts are associated with run #49100061355 and exact source SHA above. They are diagnostic outputs uploaded after test failure, **not passing CI artifacts**.
- CodeQL [run #49100057421](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49100057421) completed **SUCCESS** on the same exact SHA; Java/Kotlin and Actions analyses both passed.
- Signed Release APK was **SKIPPED** for the `pull_request` event, not PASS.

[BLOCKED] The report-bearing HEAD `507c4c76df19291b725814cdb9a5e17c8b52f1cb` has no successful exact-head Android CI because both attempts failed in the repository-wide Robolectric dependency-fetch stage. The retry was bounded to one job-only rerun; no further retries or unrelated infrastructure/test changes are made from AI-032 ownership. Salem-owned workflow/infrastructure work remains outside this task's allowlist. After the owner resolves the CI environment/dependency-fetch issue, Android CI must be rerun on the then-current report-bearing HEAD and the matching artifact verified before the CI gate can be marked PASS.

The addendum records the failed exact-head verification transparently; it does not change production code or tests. This report update itself creates a new report-bearing HEAD, so neither attempt above may be attributed to the new HEAD.

Status: **SUBMITTED / UNDER_PRIMARY_REVIEW — BLOCKED BY REPOSITORY-WIDE ROBOLECTRIC DEPENDENCY FETCH**. No self-approval or merge. Prompt 17 physical-device/live SAF/OpenList/playback/install-upgrade/restore checks remain **NOT_RUN**.



## مطابقة CI عند HEAD الدقيق الحامل للتقرير — 2026-12-13 (Exact report-bearing HEAD CI reconciliation — 2026-12-13)

[VERIFIED] The report-bearing predecessor HEAD `60da14a839a51d522a8b9154fc28ab2ccf34f902` completed Android CI successfully:

- Android CI [run #49100785925](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49100785925): **SUCCESS**, event `pull_request`, exact `head_sha=60da14a839a51d522a8b9154fc28ab2ccf34f902`.
- Job `Unit tests and debug APK`: **SUCCESS**. Standalone SAMAVOD scope guard, JDK 21/Android SDK/Gradle setup, Android Lint, unit tests/Robolectric, Debug APK build, and artifact/test-report upload all completed successfully.
- Job `Signed release APK`: **SKIPPED** for the pull_request event; it is not a PASS.
- Correct Debug artifact **#16670203177**: `samavod-debug-3d87e56d9292dac0de2211de9436719602dde29a`, **3,983,162 bytes**, SHA-256 `c80eb285588828c9da78d4f06e80718fe99646c508a571b816560afd6ead70b0`. GitHub artifact metadata binds it to run #49100785925, branch `ai/ali/prompt-5-more-hub-ui`, and the exact SHA above; it was not expired at verification (expires 2027-01-12).
- The historical UNAVAILABLE accessibility regression `unavailableCardIsSingleAccessibilityNodeWithFullReasonAndNoAction` remains explicitly covered by the targeted Renderer Robolectric tests. Historical Android CI [#48784339355](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48784339355) remains correctly recorded against its exact source SHA `27c91545e06645a45cfa4f970393e5410642b597`, with the verified artifact #16522369307, name `samavod-debug-5388a3f023b13f3cbb8d374c2953de75ac72f3f6`, 3,981,892 bytes, SHA-256 `ccb9d4082eebeee8abe2e7a79a6fa031cf89c0a03d1a28be018c820a9d1f1275`. That artifact belongs to the historical run/SHA only and is not attributed to this newer HEAD.
- The failed predecessor run #49100061355 and its diagnostic-only artifacts remain historical and are not overwritten by this later successful run.

This addendum records the verified successful CI/artifact for predecessor HEAD `60da14a839a51d522a8b9154fc28ab2ccf34f902`; it changes the report and creates a new report-bearing HEAD. Therefore run #49100785925 is **not** claimed for the new HEAD. A fresh Android CI run and artifact verification on the resulting exact report-bearing HEAD are required. PR #171 metadata will be updated to that final SHA/run/artifact after verification, without another report mutation.

Status: **SUBMITTED / UNDER_PRIMARY_REVIEW**. Salem retains independent review, acceptance and merge authority. No self-approval or merge. Prompt 17 physical-device/live SAF/OpenList/playback/install-upgrade/restore checks remain **NOT_RUN**.



## CI النهائي عند HEAD الدقيق الحامل للتقرير — 2026-12-13 (Final exact report-bearing HEAD CI — 2026-12-13)

[VERIFIED] Android CI #49101246579 completed **SUCCESS** on exact report-bearing HEAD `c4d099e0f42d0ade891409f19c9acafe218d3846` (event `pull_request`, branch `ai/ali/prompt-5-more-hub-ui`).

- `Unit tests and debug APK`: SUCCESS. Scope guard, JDK 21, Android platform/build tools, Gradle, Android Lint, unit tests/Robolectric, Debug APK build, and artifact/test-report upload all passed.
- Correct exact-HEAD Debug artifact **#16670712377**: `samavod-debug-681ee6d2400c903c4f370274f0ceb550c98a3f6a`; **3,982,107 bytes**; SHA-256 `3975a4e560c27f50672522329637634bbd2c61e406498f268cb75a21004d3de1`. GitHub artifact metadata explicitly binds run #49101246579, branch `ai/ali/prompt-5-more-hub-ui`, and exact SHA `c4d099e0f42d0ade891409f19c9acafe218d3846`. Artifact was not expired at verification; expires 2027-01-12.
- Signed Release APK job: **SKIPPED** for pull_request; not a PASS.
- This is the final exact report-bearing HEAD verification; no report/source mutation follows this CI evidence. PR metadata-only description is updated to this exact SHA/run/artifact.

Status: **SUBMITTED / UNDER_PRIMARY_REVIEW**. Salem retains independent review, acceptance and merge authority. No self-approval or merge. Prompt 17 physical-device/live SAF/OpenList/playback/install-upgrade/restore checks remain **NOT_RUN**.



## مطابقة HEAD التقرير — تصحيح (Report HEAD reconciliation — correction)

The preceding section's CI #49101246579 and artifact #16670712377 are valid and verified for exact HEAD `c4d099e0f42d0ade891409f19c9acafe218d3846`, not for the later report commit. The report was subsequently updated, producing report-bearing HEAD `f7c6d7b6bcacbf005b71da45fad36eeefa13af7e`. Therefore the preceding sentence calling c4d099e0... the "final exact report-bearing HEAD" and saying no later report mutation occurred is superseded by this correction.

[VERIFIED] A new Android CI run #49101682671 was observed for exact HEAD `f7c6d7b6bcacbf005b71da45fad36eeefa13af7e`; at this report update it was **IN_PROGRESS**, with scope guard and initial JDK/SDK steps passing, no artifact yet. A successful run on this SHA will still precede this corrective report commit, so the resulting new report-bearing HEAD must receive its own CI before final exact-HEAD verification can be claimed.

No claim of final exact-HEAD CI is made in this correction. Signed Release remains skipped on pull_request; Prompt 17 physical-device/live integration checks remain NOT_RUN.


## معالجة مراجعة سالم — إزالة فرق سير العمل غير ذي الصلة — 2026-12-13 (Salem review remediation — remove unrelated workflow diff — 2026-12-13)

[VERIFIED] Salem's review finding was reproduced against PR #171's actual base SHA `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`: `.github/workflows/android-ci.yml` was an effective sixth changed file. The branch version pinned external Actions, including the `gradle/actions/setup-gradle` SHA identified by Salem as nonexistent upstream. This workflow change is unrelated to AI-032 and outside Ali's ownership.

[VERIFIED] Reverted only `.github/workflows/android-ci.yml` to the byte-identical content/blob from PR base `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23` (restored blob SHA `fed0a50bc12aefc4d2cd5de127c5aca424782841`). The revert commit is `f01287f580b861dfba1a99d174d0f4327aaf0903`. A fresh compare from the PR base now reports 59 ahead / 0 behind and exactly five changed files: the two More Hub presentation files, their two dedicated test files, and this AI-032 report. No workflow file, MainActivity, backend/database, or other-owner files remain in the effective diff.

[VERIFIED — PRE-REMEDIATION CI, NOT FINAL GATE] Android CI #49101743417 completed SUCCESS on predecessor HEAD `1fa575db8adda5ba2ed89d4342621d5977d0a6c9`; its Unit tests and debug APK job succeeded and artifact #16671481225 was uploaded (`samavod-debug-006f8822ff810bcd13ee61361703aaf6d7e67321`, 3,985,063 bytes, SHA-256 `173a101cf7918e37f44a3f6f302f0cec206bf615f8e8bd46a649254ff4261d9a`). GitHub artifact metadata binds it to run #49101743417, branch `ai/ali/prompt-5-more-hub-ui`, and predecessor source SHA `1fa575db8adda5ba2ed89d4342621d5977d0a6c9`. Signed Release APK was SKIPPED for pull_request. Because that predecessor contained the out-of-scope workflow changes, this run/artifact are retained as historical evidence only and are NOT the final acceptance gate.

[BLOCKED / PENDING] The workflow restoration creates a new source HEAD, and this report addendum creates another report-bearing HEAD. A fresh Android CI run (and matching Debug artifact) must complete successfully on the final report-bearing HEAD before exact-head validation can be claimed. No predecessor CI result is carried forward.

Status: **SUBMITTED / UNDER_PRIMARY_REVIEW — exact-head CI pending after scope remediation**. Salem retains independent review, acceptance and merge authority. No self-approval or merge. Prompt 17 physical-device/live SAF/OpenList/playback/install-upgrade/restore checks remain **NOT_RUN**.


## CI على HEAD الدقيق الحامل للتقرير بعد معالجة نطاق سير العمل — 2026-12-13 (Exact report-bearing HEAD CI after workflow-scope remediation — 2026-12-13)

[VERIFIED] After restoring `.github/workflows/android-ci.yml` to the PR-base blob and confirming the effective diff contains only the five AI-032 files, Android CI run #49102415342 was created for exact report-bearing HEAD `01cc4204c885613de0d9fe3d9dc993599c57f739` (event `pull_request`, branch `ai/ali/prompt-5-more-hub-ui`, PR #171).

[BLOCKED] Run #49102415342 concluded `startup_failure`. GitHub returned zero workflow jobs and zero artifacts for this run. Therefore no scope-guard, lint, unit/Robolectric, Debug APK build, or artifact-upload step executed, and this run is not a test PASS. The failure occurred before job creation; available run metadata does not establish a code or workflow-step root cause. Do not infer a More Hub regression or claim the Android gate passed.

[VERIFIED] At the time of this run, the workflow file on the branch was byte-identical to PR base (blob SHA `fed0a50bc12aefc4d2cd5de127c5aca424782841`), and PR compare showed exactly five authorized AI-032 files. CI #49101743417 remains predecessor-only evidence because its source SHA contained the unrelated workflow edits. No predecessor CI or artifact is attributed to `01cc4204c885613de0d9fe3d9dc993599c57f739`.

This report addendum creates a new report-bearing HEAD; Android CI must be observed on that resulting exact HEAD. If the next run also fails before job creation, the exact-head gate remains blocked pending GitHub Actions startup/infrastructure recovery. No unrelated workflow or other-owner files will be modified from AI-032.

Status: **SUBMITTED / UNDER_PRIMARY_REVIEW — BLOCKED by exact-head GitHub Actions startup_failure**. Salem retains independent review, acceptance and merge authority. No self-approval or merge. Prompt 17 physical-device/live SAF/OpenList/playback/install-upgrade/restore checks remain **NOT_RUN**.


## فشل بدء Actions الثاني للـHEAD الدقيق — 2026-12-13 (Second exact-head Actions startup failure — 2026-12-13)

[VERIFIED] Android CI run #49102479351 was triggered for exact report-bearing HEAD `efca66639c84766096d15da5e5fb0c8ae7a72efd` (pull_request event, PR #171). GitHub reports conclusion `startup_failure`; the run has zero jobs and zero artifacts. The workflow did not reach checkout, scope guard, lint, unit/Robolectric tests, Debug APK packaging, or artifact upload.

[VERIFIED] The branch workflow remained restored to the PR-base content/blob `fed0a50bc12aefc4d2cd5de127c5aca424782841`, and the PR-base compare remained limited to the five AI-032 allowlisted files. The first startup failure (#49102415342) and this second startup failure (#49102479351) both occurred before job creation. The available GitHub run/job/artifact metadata does not establish a specific root cause; classify as **GitHub Actions startup failure / root cause not established**, not a source-code test failure.

[BLOCKED] The exact report-bearing HEAD has no passing Android CI and no corresponding Debug APK artifact. No test PASS is claimed. Do not modify the restored shared workflow or unrelated owner files from AI-032. A successful exact-head Android CI run and matching artifact remain required after Actions startup recovers.

Status: **SUBMITTED / UNDER_PRIMARY_REVIEW — BLOCKED by repeated GitHub Actions startup_failure before job creation**. Salem retains independent review, acceptance and merge authority. No self-approval or merge. Prompt 17 physical-device/live SAF/OpenList/playback/install-upgrade/restore checks remain **NOT_RUN**.


## فشل بدء GitHub Actions الثالث على HEAD الدقيق — 2026-12-13 (Third exact-head GitHub Actions startup failure — 2026-12-13)

[VERIFIED] Android CI run #49102531877 was created for exact report-bearing/source HEAD `35d8c83a18d5d1afefeb937490493adc6c465989` (event `pull_request`, branch `ai/ali/prompt-5-more-hub-ui`). GitHub reports `status=completed`, `conclusion=startup_failure`, and `run_attempt=1`.

[VERIFIED] The run has zero workflow jobs and zero artifacts. It did not reach checkout, scope guard, Android Lint, Unit/Robolectric tests, Debug APK packaging, or artifact upload. This is a pre-job GitHub Actions startup failure; available run/job/artifact metadata does not establish a root cause. It is not evidence of an application test failure and is not a PASS.

[BLOCKED] No passing Android CI or matching Debug APK artifact exists for exact HEAD `35d8c83a18d5d1afefeb937490493adc6c465989`. The prior exact-head startup failures #49102415342 and #49102479351 are retained as separate historical attempts. No predecessor CI or artifact is attributed to this SHA. Keep the restored shared workflow and five-file AI-032 scope unchanged; do not modify other owners' files to work around the Actions infrastructure failure.

Status: **SUBMITTED / UNDER_PRIMARY_REVIEW — BLOCKED by three repeated exact-head GitHub Actions startup failures before job creation**. Salem retains independent review, acceptance and merge authority. No self-approval or merge. Prompt 17 physical-device/live SAF/OpenList/playback/install-upgrade/restore checks remain **NOT_RUN**.


## فشل بدء GitHub Actions الرابع عند exact-head — 2026-12-13 (Fourth exact-head GitHub Actions startup failure — 2026-12-13)

[VERIFIED] Android CI run #49102614373 was triggered for exact report-bearing/source HEAD `57788fbccc5520d3833aa913fe29a5d9301d85c6` (event `pull_request`, branch `ai/ali/prompt-5-more-hub-ui`). GitHub reports conclusion `startup_failure`; workflow run metadata shows zero jobs and the artifact listing is empty.

[BLOCKED] No checkout, scope guard, lint, Unit/Robolectric test, Debug APK build, or artifact upload ran. This is a pre-job startup failure, not an application test failure or PASS. The four observed exact-head startup failures (#49102415342, #49102479351, #49102531877, #49102614373) provide no evidence of a root cause. No matching Debug APK artifact exists for HEAD `57788fbccc5520d3833aa913fe29a5d9301d85c6`.

The current report update will itself create a new report-bearing HEAD. Because Actions is repeatedly failing before job creation, exact-head CI for that resulting HEAD remains a required but infrastructure-blocked gate; no predecessor result is carried forward. Do not change the restored shared workflow or exceed the five-file AI-032 allowlist to bypass this failure.

Status: **SUBMITTED / UNDER_PRIMARY_REVIEW — BLOCKED by repeated GitHub Actions startup_failure before job creation**. Salem retains independent review, acceptance and merge authority. No self-approval or merge. Prompt 17 physical-device/live SAF/OpenList/playback/install-upgrade/restore checks remain **NOT_RUN**.


## تأكيد السبب الجذري وتسليم ملكية سير العمل — 2026-12-13 (Root-cause confirmation and workflow ownership handoff — 2026-12-13)

[VERIFIED] Salem's review comment on PR #171 (comment #7671266367) identifies the shared Android workflow's action pinning policy as the reason GitHub rejects workflow startup before job creation. I independently fetched `.github/workflows/android-ci.yml` at AI-032 HEAD `5f5d5025df783874b3022c8ce750f452da715ac2` and compared it with main. The exact branch file contains full commit pins for `actions/checkout`, `actions/setup-java`, and `actions/upload-artifact`; the Gradle action is pinned to the 40-character value `0b6dd653ba04f4f93bf581ec31e66cbd7dcb644d`, but Salem's PR #190 report documents that this commit is not resolvable in upstream `gradle/actions`. Thus, for the exact AI-032 branch content I inspected, the actionable invalid reference is the Gradle action SHA. Salem's comment lists four `@v4` tags; that list does not match the file content returned for this exact branch HEAD, so I am recording the directly verified file content rather than copying the differing tag list.

[VERIFIED] The shared workflow correction is owned by Salem in PR #190, branch `ai/salem/android-ci-team-branches-2026-12-12`, HEAD `3293227339d00330513827003aa2f35e9974772c`. It replaces the invalid Gradle action pin in both jobs with verified full SHA `e8fca55a592a1b6a1217db26eec54c8faaf5aceb` and extends the push trigger to `main` and `ai/**`. PR #190 remains Draft/Open/unmerged. Its reported successful predecessor runs are evidence for PR #190's own HEADs only, not AI-032.

[BLOCKED] AI-032 must not modify `.github/workflows/android-ci.yml`. Wait for Salem's shared workflow change to enter main through the normal review/merge process. After that, merge the updated main into `ai/ali/prompt-5-more-hub-ui` without force-push, verify the workflow's full-SHA references and five-file AI-032 ownership scope, then run Android CI on the exact resulting report-bearing HEAD and capture its matching Debug APK artifact. Until then, startup_failure runs #49102415342, #49102479351, #49102531877, #49102614373, and #49102651407 remain pre-job failures and no exact-current-head CI PASS is claimed.

Status: **SUBMITTED / UNDER_PRIMARY_REVIEW — BLOCKED pending Salem-owned PR #190 workflow correction entering main and subsequent exact-head CI**. No workflow or other-owner files changed in AI-032. Salem retains independent review, acceptance and merge authority. No self-approval or merge. Prompt 17 physical-device/live SAF/OpenList/playback/install-upgrade/restore checks remain **NOT_RUN**.


## مزامنة main بعد دمج إصلاح Android CI — 2026-12-13

[VERIFIED] PR #190 الخاص بإصلاح workflow المشترك دُمج رسمياً في `main` عند merge commit:
`b7b1e70d73ba2af383fd479cef593a0d83f70a2a`.

[VERIFIED] Main Android CI run #49112947576 اكتمل SUCCESS على exact merge SHA `b7b1e70d73ba2af383fd479cef593a0d83f70a2a`. نجحت وظيفتا Unit tests and debug APK وSigned release APK. Artifacts المطابقة:
- Debug #16675259127 — `samavod-debug-b7b1e70d73ba2af383fd479cef593a0d83f70a2a` — 3,962,684 bytes.
- Release #16675318507 — `samavod-release-b7b1e70d73ba2af383fd479cef593a0d83f70a2a` — 2,722,127 bytes.

[VERIFIED] تمت مزامنة `main` إلى فرع AI-032 بدمج Git عادي دون force-push. Merge commit:
`e5120418f610ca39b9729ba2299cac48a37fbda5`
والأب الأول هو AI-032 السابق `db4e88ebb7d2ef7268a0ff8a7f06d249f1d6ffa9`، والأب الثاني هو main `b7b1e70d73ba2af383fd479cef593a0d83f70a2a`.

[VERIFIED] مراجعة الدمج بعده:
- Compare من main `b7b1e70...` إلى فرع AI-032: **62 ahead / 0 behind**.
- الملفات المتغيرة في PR ما زالت الخمسة المصرح بها فقط: MoreHubUiPresentation.kt، MoreHubUiRenderer.kt، MoreHubUiPresentationTest.kt، MoreHubUiRendererTest.kt، وهذا التقرير.
- `.github/workflows/android-ci.yml` لم يعد ضمن diff الخاص بـAI-032؛ أصبح مطابقاً لنسخة main المدمجة (blob `a647447d33981ca074c4340e5fea2d4bf2b02d70`). يحتوي على full commit SHA pins لكل action مباشر، ويشمل push لفروع `ai/**`.
- أُضيف تقرير سالم الخاص بإصلاح CI إلى فرع AI-032 عبر دمج main، وليس كتغيير مملوك لعلي.

[VERIFIED] بدأت تشغيلات Android CI تلقائياً على merge commit `e5120418f610ca39b9729ba2299cac48a37fbda5`: Push #49114687095 وPull Request #49114690999. كانا IN_PROGRESS عند كتابة هذا الملحق. هذه التشغيلات تخص merge commit السابق لهذا الملحق ولا تُنقل إلى الرأس الناتج عن تحديث التقرير.

[BLOCKED / PENDING] هذا الملحق نفسه ينشئ report-bearing HEAD جديداً؛ يجب انتظار التشغيلات التي ستنشأ على exact final HEAD بعده، والتحقق من Android PR + push CI وDebug artifact المطابق. لا تُسجل نتائج predecessor على الرأس النهائي.

تصحيح تاريخي حاكم: نتائج startup_failure القديمة كانت على رؤوس سابقة قبل مزامنة إصلاح workflow. لم تعد تمثل الحالة الحالية. كذلك لا تُنسب نتائج PR #190 أو Main CI إلى AI-032. المرجع الحالي هو workflow المدمج من main، والبوابة الوحيدة المتبقية هي exact-head CI على report-bearing HEAD النهائي ومراجعة سالم.

الحالة: **SUBMITTED / UNDER_PRIMARY_REVIEW — exact-head CI بعد مزامنة main قيد الانتظار**. لا self-approval ولا merge. Prompt 17 physical-device/live SAF/OpenList/playback/install-upgrade/restore checks تبقى **NOT_RUN**.


## التحقق الدقيق من HEAD الحامل للتقرير بعد مزامنة main — 2026-12-13 (Exact report-bearing HEAD validation after main sync — 2026-12-13)

[VERIFIED] The current report-bearing HEAD before this addendum was `07fd22f8e5ac2814ded7ebea10f653d0c9b03b8e`, with PR base/main merge SHA `b7b1e70d73ba2af383fd479cef593a0d83f70a2a`. The effective PR diff contains exactly the five AI-032 allowlisted files; the shared Android workflow is inherited from main and is not an AI-032 change.

[VERIFIED] Android Pull Request CI run [#49114787508](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49114787508) completed SUCCESS on the exact source SHA `07fd22f8e5ac2814ded7ebea10f653d0c9b03b8e` (PR #171, branch `ai/ali/prompt-5-more-hub-ui`). The scope guard, JDK/SDK/Gradle setup, Android Lint, Unit/Robolectric tests, Debug APK build, and artifact upload all completed successfully. Signed Release APK was SKIPPED for the pull_request event and is not claimed as PASS.

[VERIFIED] Matching Debug artifact metadata:
- Artifact ID: `16677080775`.
- Name: `samavod-debug-e205b44f3e7e24e416bb34d6a22e81f16d5249e9`.
- Size: 3,982,891 bytes.
- SHA-256: `cd7b3fcffd97bec6b690c6d4172c3ef95965e5fb0fd0b99cad2e3bece6bf7660`.
- GitHub artifact metadata binds it to run #49114787508, branch `ai/ali/prompt-5-more-hub-ui`, and exact head SHA `07fd22f8e5ac2814ded7ebea10f653d0c9b03b8e`.

[VERIFIED] The separate Android Push run #49114780751 on the same exact SHA concluded FAILURE in the combined Android Lint/unit-test/Debug build step. The Pull Request run above independently completed SUCCESS on that same SHA. The Push failure is retained as a distinct event and is not hidden or relabeled; the exact-head PR validation and matching artifact are the successful evidence for this PR check.

[VERIFIED] The historical UNAVAILABLE accessibility regression remains covered by `unavailableCardIsSingleAccessibilityNodeWithFullReasonAndNoAction`. Historical Android CI #48784339355 succeeded on its exact historical source SHA `27c91545e06645a45cfa4f970393e5410642b597`; its historically recorded artifact is #16522369307, `samavod-debug-5388a3f023b13f3cbb8d374c2953de75ac72f3f6`, 3,981,892 bytes, SHA-256 `ccb9d4082eebeee8abe2e7a79a6fa031cf89c0a03d1a28be018c820a9d1f1275`. The artifact is retained as historical evidence only; GitHub's current artifact listing does not expose a downloadable copy. It is not attributed to the current HEAD.

[BLOCKED / PENDING] This append-only report update creates a new report-bearing HEAD. Android CI must run and be checked against that resulting exact SHA; run #49114787508 and artifact #16677080775 remain evidence for predecessor SHA `07fd22f8e5ac2814ded7ebea10f653d0c9b03b8e` only. The PR description must be synchronized to the resulting HEAD and its matching CI/artifact before this submission can be considered fully reconciled.

Status: **SUBMITTED / UNDER_PRIMARY_REVIEW — predecessor exact-head PR CI verified; final report-bearing HEAD CI pending**. No self-approval or merge. Salem retains independent review, acceptance and merge authority. Prompt 17 physical-device/live SAF/OpenList/playback/install-upgrade/restore checks remain **NOT_RUN**.


## مطابقة CI النهائية على HEAD الحامل للتقرير — 2026-12-13 (Final report-bearing HEAD CI reconciliation — 2026-12-13)

[VERIFIED] The report-bearing HEAD is `fe5ed3b1e127c07cace99dace20a3048c83a1661` (branch `ai/ali/prompt-5-more-hub-ui`, PR #171), based on main `b7b1e70d73ba2af383fd479cef593a0d83f70a2a`. Compare reports **64 ahead / 0 behind**. The PR diff is exactly the five AI-032 allowlisted files; no workflow, MainActivity, or other-owner file is changed.

[VERIFIED] Both Android CI events completed SUCCESS on exact report-bearing HEAD `fe5ed3b1e127c07cace99dace20a3048c83a1661`:
- Push run [#49115512876](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49115512876): SUCCESS.
- Pull Request run [#49115517895](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49115517895): SUCCESS.
- In both runs, the scope guard, JDK/SDK/Gradle setup, Android Lint + Unit/Robolectric + Debug APK build, and artifact upload steps completed SUCCESS.
- Signed Release APK job was SKIPPED for both events, as expected; no Release PASS is claimed.

[VERIFIED] Exact-HEAD Debug artifact from the Push run:
- Artifact ID: `16676852301`.
- Name: `samavod-debug-fe5ed3b1e127c07cace99dace20a3048c83a1661`.
- Size: 3,980,450 bytes.
- SHA-256: `fdb8e8c608150bfa9fb74e6e4d6bc0872afefa25798c05ae501bca1a257220f2`.
- GitHub artifact metadata confirms run #49115512876, branch `ai/ali/prompt-5-more-hub-ui`, and exact head SHA `fe5ed3b1e127c07cace99dace20a3048c83a1661`.
- PR run artifact #16675969897 is also associated with exact head SHA by GitHub metadata; Push artifact #16676852301 is selected as the canonical exact-branch-head artifact.

[VERIFIED] The previous addendum's pending statement is superseded: final report-bearing HEAD CI and matching Debug artifact are now reconciled. Earlier CI #49114787508 / artifact #16677080775 remain correctly classified as predecessor evidence only. Historical UNAVAILABLE CI #48784339355 / artifact #16522369307 remain historical evidence only.

Status: **SUBMITTED / UNDER_PRIMARY_REVIEW — exact report-bearing HEAD CI SUCCESS; awaiting Salem's independent review and acceptance.** No self-approval, merge, or claim of Prompt 17 completion. Prompt 17 physical-device/live SAF/OpenList/playback/install-upgrade/restore checks remain **NOT_RUN**.


## توثيق تسوية UNAVAILABLE ونتيجة CI على الرأس السابق — 2026-12-13

[VERIFIED] كان report-bearing/source HEAD قبل هذا الملحق هو `983f243de681c81afe7bee3bf5f4753f2a4084d0` على الفرع `ai/ali/prompt-5-more-hub-ui`. تم فحص تشغيلَي Android CI وبيانات Jobs وArtifacts مباشرة من GitHub:

- Push Android CI #49116204089 — SUCCESS على exact head `983f243de681c81afe7bee3bf5f4753f2a4084d0`.
- Pull Request Android CI #49116210025 — SUCCESS على exact head نفسه.
- نجحت في التشغيلين: scope guard، إعداد JDK/Android SDK/Gradle، Android Lint، Unit/Robolectric، بناء Debug APK، ورفع artifact.
- Push Debug artifact #16676513728: `samavod-debug-983f243de681c81afe7bee3bf5f4753f2a4084d0`، الحجم 3,981,905 bytes، SHA-256 `9a6e9df7c4c38f322beff8d396d613d37a89f3fafbeca911758f2a890bb0b74e`. GitHub metadata يربطه مباشرةً بـrun #49116204089 والفرع والـhead SHA المذكور.
- PR Debug artifact #16677102721: `samavod-debug-34fbae89b72c5bfac833ad2b297d8820636031f6`، الحجم 3,978,555 bytes، SHA-256 `0e82a85ced0af3f4a602a75a56d72674161877e276be0a95c0e6f382a4f8ec8d`. GitHub metadata يؤكد أن `head_sha` هو `983f243de681c81afe7bee3bf5f4753f2a4084d0`؛ اسم artifact يعكس PR merge ref.
- Signed Release APK: SKIPPED في حدثي push/PR؛ لا أسجل Release PASS.
- نتيجة UNAVAILABLE التاريخية تبقى موثقة أعلاه: CI #48784339355 SUCCESS على SHA `27c91545e06645a45cfa4f970393e5410642b597`، وDebug artifact الصحيح #16522369307 بالاسم والحجم وSHA-256 المسجلين في قسم التصحيح أعلاه. هذا artifact تاريخي ولا يُنسب إلى HEAD الحالي.

[BLOCKED / PENDING] هذا الملحق ينشئ report-bearing HEAD جديداً؛ لذلك لا تُنقل نتائج #49116204089 أو #49116210025 أو artifacts المرتبطة بهما إلى الرأس الناتج. يلزم تشغيل Android CI جديد والتحقق من Debug artifact المطابق على exact report-bearing HEAD الناتج. بعد ذلك يُحدّث وصف PR #171 إلى ذلك الـSHA ونتيجة CI النهائية دون أي commit إضافي.

الحالة: **SUBMITTED / UNDER_PRIMARY_REVIEW — exact-head CI للـreport-bearing HEAD الناتج قيد الانتظار**. لا self-approval ولا merge. Prompt 17 physical-device/live SAF/OpenList/playback/install-upgrade/restore checks تبقى **NOT_RUN**.


## ملحق إغلاق دورة الأدلة — 2026-12-13

[VERIFIED] report-bearing HEAD قبل هذا الملحق: `aed33a2ced304d142ab0caea0ee7806ee44d8299`، على main `b7b1e70d73ba2af383fd479cef593a0d83f70a2a`، بمقارنة 66 ahead / 0 behind. ملفات الـdiff الفعلية هي ملفات AI-032 الخمسة فقط؛ لا workflow ولا MainActivity ولا ملفات مالك آخر.

[VERIFIED] اكتمل Android CI على ذلك الـSHA نفسه:
- Push run #49117409093: SUCCESS.
- Pull Request run #49117414900: SUCCESS.
- نجحت في التشغيلين: scope guard، إعداد JDK/Android SDK/Gradle، Android Lint، Unit/Robolectric، بناء Debug APK، ورفع artifact.
- Push Debug artifact #16676869604: `samavod-debug-aed33a2ced304d142ab0caea0ee7806ee44d8299`، 3,980,484 bytes، SHA-256 `99c3a114275acfd9af61c9684f9bc0a7291e07a069b2977bfd3a5f5e0f6b3bd8`، وmetadata يربطه بالـrun والفرع والـhead SHA.
- PR Debug artifact #16677184207، 3,984,202 bytes، SHA-256 `201741142d13b0a58a586cdc3ce401219b78d1dd3361b64856dfe450882b9a09`؛ `head_sha` في metadata هو الـSHA نفسه، والاسم يعكس merge ref.
- Signed Release APK: SKIPPED لحدثي push/PR؛ لا يُدّعى Release PASS.

[VERIFIED] سبب startup_failure السابق كان نسخة workflow قديمة على الفرع. main الحالي `b7b1e70d` يحمل إصلاح workflow من #190، وملف `.github/workflows/android-ci.yml` على هذا الفرع مطابق تماماً لـmain، ولا يحتوي أي مرجع `@v` عائم. لا تغيير في workflow داخل AI-032.

[PENDING] هذا الملحق ينشئ report-bearing HEAD جديداً. لإنهاء دورة الملاحق، تُسجل نتيجة CI على الرأس الناتج في تعليق PR #171 فقط، دون commit تقرير إضافي. لا تعديل على كود العرض.

الحالة: **SUBMITTED / UNDER_PRIMARY_REVIEW — كود العرض والاختبارات ثابتة، وexact-head CI موثق للرأس السابق؛ نتيجة الرأس الناتج تُعلن في PR**. لا self-approval ولا merge. سالم يملك المراجعة والقبول والدمج. اختبارات Prompt 17 تبقى **NOT_RUN**.


## ملحق مطابقة التقرير مع الرأس `f875089` — 2026-12-13

[SALEM → ALI] طلب Salem ملحقاً append-only يثبت الرأس `f8750890c4c7ee32628f17dd2b3a64bcde5aa7c5` مع روابط Android/CodeQL والـartifact، ثم تحديث وصف PR ليطابق التقرير. هذا الملحق ينفذ الطلب؛ لا تغيير في كود العرض أو اختباراته.

[VERIFIED] على الرأس `f8750890c4c7ee32628f17dd2b3a64bcde5aa7c5` نفسه:

- Android CI Push [#49118724771](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49118724771): SUCCESS — scope guard، JDK/SDK/Gradle، Android Lint، Unit/Robolectric، Debug APK، ورفع artifact.
- Android CI Pull Request [#49118730615](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49118730615): SUCCESS على الـSHA نفسه.
- CodeQL/Dynamic [#49118724894](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49118724894): SUCCESS على الـSHA نفسه، في تحليلي Actions وJava/Kotlin.
- Push Debug artifact [#16678610449](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49118724771/artifacts/16678610449): `samavod-debug-f8750890c4c7ee32628f17dd2b3a64bcde5aa7c5`، 3,984,028 bytes، SHA-256 `6acf235275055dd7e327b79b3084ea222e62912dfcfde599d787ca6dd5fab194`.
- PR Debug artifact [#16677809313](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49118730615/artifacts/16677809313): 3,982,314 bytes، SHA-256 `6f3ae58f7f663c896ddaafe4123d2f30cfdd5b625c64632e08658d4924a9c5ab`؛ `head_sha` في metadata هو الـSHA نفسه، والاسم يعكس PR merge ref.
- Signed Release APK: SKIPPED لحدثي push/PR؛ لا يُدّعى Release PASS.
- المقارنة مع main `b7b1e70d73ba2af383fd479cef593a0d83f70a2a`: 67 ahead / 0 behind. الـdiff: ملفات AI-032 الخمسة المصرح بها فقط.

[PENDING] هذا الملحق ينشئ report-bearing HEAD جديداً. لإنهاء دورة الملاحق، تُسجل نتيجة CI على الرأس الناتج في وصف PR #171 وتعليقه فقط، دون commit تقرير إضافي. لا تعديل على `MoreHubUiPresentation` أو `MoreHubUiRenderer` أو اختباراتهما (9 JVM + 13 Robolectric = 22).

الحالة: **SUBMITTED / UNDER_PRIMARY_REVIEW**. لا self-approval ولا merge؛ سالم يملك المراجعة والقبول والدمج. اختبارات Prompt 17 (جهاز فعلي، SAF/OpenList حي، playback، تثبيت/ترقية/استعادة) تبقى **NOT_RUN**.

---

## ملحق reconciliation — 2026-12-13 (exact-head)

- المهمة: AI-032
- الرأس المرجعي الذي راجعه سالم: `eb0aee58fb865def6e0c68a911da95e3a19eb8cb`
- آخر ملحق في هذا التقرير كان ينتهي بأدلة SHA سابقة؛ هذا الملحق يثبّت المرجع الحالي. طبقة العرض غير مستهلكة بعد، والتكامل الإنتاجي محسوم في #178 بقرار renderer إنتاجي واحد ونقطة adapter في ملف واحد.
- هذا الملحق لا يغيّر أي كود؛ يثبّت مطابقة التقرير مع الرأس الحالي append-only ويحفظ السجل السابق كما هو.
- نتيجة Android CI وCodeQL على **الرأس النهائي الناتج عن هذا الملحق** تُسجَّل في وصف PR وتعليق التسليم، ولا تُنسب إلى رأس سابق.
- جهاز Android فعلي، SAF حي، OpenList حي، playback، install/upgrade/restore: NOT_RUN حتى Prompt 17.


---

## ملحق مزامنة main ومطابقة الرأس — AI-032 / 2026-12-14

- Production main عند المزامنة: `668ec83928a0dcf7e522b9e0d98eae6942281d70`.
- تمت مزامنة main بدمج عادي إلى فرع المهمة. المكوّن ما زال مقبولاً ضمن presentation component فقط؛ لا يثبت هذا اكتمال تكامل Prompt 5 الإنتاجي.
- Merge/sync commit: `479f9e13bddc77ec6a38ee00d27d93b0f01c92eb`.
- CI على report-bearing HEAD الناتج: PENDING وقت كتابة هذا الملحق؛ لا PASS مدعى.
- لا rebase أو force-push أو حذف لفروع/تقارير تاريخية. الحالة تبقى SUBMITTED/UNDER_PRIMARY_REVIEW بحسب قرار سالم السابق.
