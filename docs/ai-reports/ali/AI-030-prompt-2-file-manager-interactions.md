# AI-030 — Prompt 2: تفاعلات وحالات واجهة مدير الملفات (AI-030 — Prompt 2: File Manager UI interactions and states)

## الحالة

SUBMITTED — مكوّن UI مستقل قابل للمراجعة؛ لا يدّعي إكمال تكامل Prompt 2 الإنتاجي أو QA الحي.

## التكليف والأساس

- Task: AI-030 / Prompt 2.
- Owner: Ali.
- Base main SHA: `26b03c9b2180b562bacf830dcfcd2632d6c4f561`.
- Main CI: #1095 / run [48586087750](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48586087750) SUCCESS على exact base SHA.
- Branch: `ai/ali/prompt-2-file-manager-interactions`.
- Branch URL: https://github.com/vbv83557-arch/SAMASSVOD/tree/ai/ali/prompt-2-file-manager-interactions
- Salem scope declaration: Issue #77 comment [7592166379](https://github.com/vbv83557-arch/SAMASSVOD/issues/77#issuecomment-7592166379).
- SA-001 reference: PR #157 (open؛ تدقيق عقد OpenList، وليس دمجاً في هذا الفرع).
- KH-014 branch was not present at preflight; no Khaled-owned file is modified.

## ما فُحص قبل التنفيذ

- أحدث `main` والوثائق التشغيلية والتكليفات وملف Prompt 2 وسجل العيوب.
- PRs #29/#33/#44 المدمجة وسجل مراجعة File Manager؛ لم أعد تنفيذ البحث/الفرز/pagination والسياسات الموجودة.
- `MainActivity.fileManager()`, `remoteSelectionBar()`, `remoteItemMenu()`, `sortRemoteDialog()`, `debounceSearch()`, `performRemoteSearch()`, `remoteCard()` لفهم الوظائف الحالية وتجنب إعادة بنائها.
- `RemoteEntrySorter`, `RemoteSearchSpec`, `RemoteListingPresentation`, `RemotePagination` واختباراتها الحالية.
- وجد أن التطبيق يحتوي بالفعل على Breadcrumb، بحث مجلد/حساب مع debounce، sort name/date/size/type، list/grid، multi-selection، clipboard، item/selection actions، Load more، stale-cache وtyped auth/error states. الفجوة البرمجية المثبتة في السجل هي نقص UI/Robolectric coverage، بينما OpenList live/device QA مؤجل إلى Prompt 17.

## ما أُنجز

- إضافة `FileManagerUiPresentation` كطبقة عرض مستقلة تستعمل `RemoteEntry` و`RemoteEntrySorter` الموجودين، دون إنشاء نموذج بيانات backend مكرر.
- تمثيل Loading / Empty / Content / Offline cached / Error / Unauthorized / Refreshing / Partial، مع رسائل عربية وإنجليزية.
- إبقاء total unknown مختلفاً عن الصفر المعروف؛ وإذا لم توجد عناصر محملة في حالة Content لا يُدّعى أن المجلد فارغ.
- فرز العناصر عبر sorter الموجود، وحفظ query/sort state في النموذج دون تنفيذ بحث شبكي.
- حصر item/selection actions في القدرات التي يمررها host صراحةً؛ لا يعرض renderer عملية غير مدعومة، ويمنع أفعال الكتابة عند read-only، ويميز إجراءات الملف عن المجلد.
- إضافة `FileManagerUiRenderer` لعرض البحث والفرز والاتجاه والملخص والحالات وقائمة العناصر وcheckboxes وشريط التحديد وRefresh/Load more، مع RTL/LTR.
- جميع الأفعال والتنقل والبحث والتحديث تمر عبر callbacks؛ لا اتصال أو DB أو حذف/نقل/تنزيل أو Activity navigation داخل renderer.

## الملفات المتغيرة

1. `app/src/main/java/com/samavod/vod/FileManagerUiPresentation.kt`
2. `app/src/main/java/com/samavod/vod/FileManagerUiRenderer.kt`
3. `app/src/test/java/com/samavod/vod/FileManagerUiPresentationTest.kt`
4. `app/src/test/java/com/samavod/vod/FileManagerUiRendererTest.kt`
5. `docs/ai-reports/ali/AI-030-prompt-2-file-manager-interactions.md`

## الاختبارات والتحقق

- 9 اختبارات JVM لرسائل الحالات، unknown-vs-zero، empty-vs-no-loaded-entries، الفرز عبر sorter الموجود، file/folder action gating، host capabilities، write access، selection cardinality وLoad more.
- 7 اختبارات Robolectric للعرض، البحث، sort callbacks، selection checkbox/toolbar، item actions، refresh gating، loading، RTL/LTR وdelegated row click.
- Local Gradle/Lint/Debug: NOT_RUN؛ لا يوجد checkout محلي يحوي `gradlew` أو Gradle نظامية في بيئة التنفيذ.
- Exact final-head CI: PENDING؛ لا أسجل نجاح اختبارات لم تُشغّل بعد.
- هاتف فعلي وOpenList live وSAF/download على جهاز: NOT_RUN، مؤجلة إلى Prompt 17.

## حدود الملكية والتكامل

- لم يتغير `MainActivity.kt` أو `ApiResult.kt` أو `RemoteEntry` أو `OpenListApi.kt` أو `OpenListRepository.kt` أو سياسات البحث/الفرز/pagination/cancellation أو `ScanDatabase.kt` أو `UiKit.kt`.
- لم تُعدّل ملفات أو فروع خالد أو سالم.
- لم تُربط أي capability افتراضية بإنتاج التطبيق؛ `supportedActions` مدخل صريح من host فقط.
- ربط renderer بالـ Activity، وربط search/sort/selection/action callbacks بمسارات OpenList الفعلية، ينتظر KH-014 ونتائج SA-001 وتحديد seam/allowlist مستقل. لا يثبت هذا المكوّن وحده إكمال Prompt 2 الإنتاجي.

## التسليم

- Coordination: https://github.com/vbv83557-arch/SAMASSVOD/issues/77
- Branch: https://github.com/vbv83557-arch/SAMASSVOD/tree/ai/ali/prompt-2-file-manager-interactions
- PR: https://github.com/vbv83557-arch/SAMASSVOD/pull/159 (Draft/Open، mergeable=true عند الفحص).
- Code HEAD قبل تحديث التقرير: `3923833666cfb0a4f47ea1ce9a1ffd9682befb89`.
- المقارنة مع base main: 18 commits ahead / 0 behind؛ الملفات الخمسة فقط أعلاه في diff.
- Exact report-bearing HEAD CI: PENDING؛ تم فتح PR لتشغيل CI على الرأس النهائي بعد هذا التحديث.
- Local `git diff --check`: NOT_RUN لعدم توفر checkout محلي؛ راجعت قائمة الملفات ومحتوى المصادر والتغييرات عبر GitHub.
- الحالة الحالية: تنفيذ UI مستقل قيد المراجعة الذاتية؛ لا self-approval ولا merge.


## ملحق التسليم — 2026-12-10

[VERIFIED] تم فتح Draft PR #159: https://github.com/vbv83557-arch/SAMASSVOD/pull/159

- Branch: `ai/ali/prompt-2-file-manager-interactions`.
- Base: `main` عند SHA `26b03c9b2180b562bacf830dcfcd2632d6c4f561`.
- Code HEAD قبل تحديث هذا التقرير: `3923833666cfb0a4f47ea1ce9a1ffd9682befb89`.
- مقارنة الفرع: 18 commits ahead / 0 behind، وخمسة ملفات فقط ضمن diff.
- PR حالته Draft/Open؛ GitHub أظهر mergeable=true بعد تحديث metadata.
- CI على report-bearing HEAD الناتج من هذا التحديث مطلوب؛ لم تُحتسب أي نتيجة سابقة نجاحاً لهذا الرأس.
- لم يحدث merge أو self-approval. تبقى الحالة SUBMITTED للمراجعة المستقلة.


## ملحق تصحيح ومزامنة التسليم — 2026-12-11

[VERIFIED] أُغلقت فجوة عدم تطابق التقرير/PR مع HEAD، وتمت مزامنة الفرع مع آخر main بدمج عادي دون rebase أو force-push.

### المهمة والتكليف
- Task: AI-030 — Prompt 2، File Manager search/sort/selection/actions/UI states.
- Owner: Ali؛ التقرير SUBMITTED للمراجعة المستقلة فقط.
- Branch: `ai/ali/prompt-2-file-manager-interactions`.
- PR: https://github.com/vbv83557-arch/SAMASSVOD/pull/159.
- Base main قبل المزامنة: `26b03c9b2180b562bacf830dcfcd2632d6c4f561`.
- Latest main المزامَن: `202a7228c253a36e6c41871afb139be8c606cb75` (دمج SA-001).
- Normal merge commit على فرع AI-030: `4ae7d59f8209d2c60020886cafb33524659e8359`، والوالدان بالترتيب: code head السابق `a9190d71d06d677fee58bc6e1c13da2dcbf35729` ثم main `202a7228c253a36e6c41871afb139be8c606cb75`.
- لم تُعدّل ملفات العقد أو تقرير سالم؛ أُدرجت كما هي من main لإكمال المزامنة. المقارنة بعد المزامنة يجب أن تبقى بلا commits خلف main.

### ما فُحص قبل هذه المزامنة
- آخر `docs/ALI_AUTONOMOUS_TASK_QUEUE_AR.md` و`docs/AI_WORK_ASSIGNMENTS.md` و`AGENTS.md` و`docs/AI_AGENT_START_HERE_AR.md` وسجل المشاكل وملف Prompt، إضافة إلى handoff المتاح على main.
- تأكدت من أن commits الستة التي تقدّم بها main منذ قاعدة AI-030 تعدّل فقط `docs/OPENLIST_API_CONTRACT_AR.md` وتضيف `docs/ai-reports/salem/SA-001-prompt-2-openlist-integration.md`؛ لا يوجد تداخل مع ملفات كود/اختبار AI-030 أو تقريره.
- فُحصت تعليقات Issue #77 وPR #159 ومراجعاته؛ طلب سالم صراحةً تحديث التقرير وPR body إلى CI #1116 وartifact وعدد الاختبارات 9+9 ثم تشغيل CI جديد على report-bearing HEAD.
- SA-001 قُبل ودُمج بواسطة سالم في main عند `202a7228c253a36e6c41871afb139be8c606cb75`. هذا يثبت توفر عقد موثق من فحص source/tests، ولا يثبت OpenList live. ولا يمنح AI-030 صلاحية تعديل Activity أو ربط backend.

### نتائج الاختبارات والـ CI
- اختبارات presentation: **9 JVM tests**.
- اختبارات renderer: **9 Robolectric tests**.
- CI #1116 / run [48595228254](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48595228254): **SUCCESS** على code/test HEAD الدقيق `a9190d71d06d677fee58bc6e1c13da2dcbf35729`.
- Android scope guard: PASS.
- Android Lint: PASS.
- Unit/Robolectric: PASS.
- Debug APK build وartifact upload: PASS.
- Debug artifact #16427693029، الاسم `samavod-debug-7475eb13b3fc9ff0e54e1b3d349a1036ad7df272`، الحجم 3,905,717 bytes، SHA-256 `588f6abde20aba849b0868b8ffec9eb44a8a7d64499c8ae54be0bec0d9a3ea6d`.
- Signed Release APK: SKIPPED بصورة متوقعة في حدث pull_request؛ لا أسجلها PASS.
- هذا التشغيل #1116 يثبت code/test HEAD فقط، وليس report-bearing HEAD الناتج عن هذا الملحق. يجب انتظار CI جديد على الرأس التقريرّي النهائي.
- Local Gradle/Lint: NOT_RUN محلياً؛ CI هو دليل التنفيذ الفعلي أعلاه.
- جهاز Android فعلي، SAF provider حي، OpenList live، تنزيل فعلي وتشغيل وسائط: NOT_RUN/DEFERRED إلى Prompt 17.

### الملفات التي تخص AI-030
1. `app/src/main/java/com/samavod/vod/FileManagerUiPresentation.kt`
2. `app/src/main/java/com/samavod/vod/FileManagerUiRenderer.kt`
3. `app/src/test/java/com/samavod/vod/FileManagerUiPresentationTest.kt`
4. `app/src/test/java/com/samavod/vod/FileManagerUiRendererTest.kt`
5. `docs/ai-reports/ali/AI-030-prompt-2-file-manager-interactions.md`

تبقى تغييرات AI-030 محصورة في هذه الملفات الخمسة عند المقارنة مع main؛ لم يتغير MainActivity أو API أو Repository أو DB أو Gradle/Manifest أو ملفات سالم/خالد.

### المراجعة الذاتية والحدود
- التغطية الإضافية المثبتة: long-press selection دون navigation، زر Load more واحد منفصل عن selection toolbar، وتأكيد LTR بجانب تغطية RTL.
- إصلاحا الاختبار السابقان بقيا test-only: summary label يتبع presentation output، وcheckbox assertion يتحقق من callback/state بدلاً من قيمة return غير موثوقة في Robolectric.
- renderer لا ينفذ network/DB/mutation/navigation؛ جميع الأفعال delegated إلى callbacks وقدرات host الصريحة.
- رغم دمج SA-001، لا يوجد تكامل إنتاجي أو wiring مصرح به. يظل ربط المكوّن بالـ Activity والعمليات الحقيقية متوقفاً على KH-014 ومراجعة seam/allowlist مستقلة من سالم. لا تُستخدم مسارات API بالتخمين.
- لا self-approval ولا merge؛ Salem يحتفظ بقرار القبول والدمج.

### التسليم الحالي
- Normal merge commit: `4ae7d59f8209d2c60020886cafb33524659e8359`.
- Code/test CI evidence: run #1116 أعلاه على `a9190d71d06d677fee58bc6e1c13da2dcbf35729`.
- Report-bearing commit الناتج عن هذا الملحق: يُسجل في PR body وتعليق Issue #77 بعد إنشاء commit.
- CI على report-bearing HEAD: PENDING حتى اكتمال التشغيل الجديد.
- المخاطر/المتبقي: production adapter/wiring غير منفذ وغير مصرح؛ live QA مؤجل؛ Signed Release غير مشمول في PR workflow.
- الخطوة التالية: انتظار CI على exact report-bearing HEAD، ثم تسليم سالم لمراجعة نهائية؛ لا يبدأ AI-031 قبل بوابة Prompt 2 على مستوى المشروع وقرار سالم.


## ملحق نتيجة CI النهائي للرأس السابق — 2026-12-11

[VERIFIED] اكتمل CI #1130 / run [48734998077](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48734998077) بنجاح على exact report-bearing HEAD السابق `d7955de7bb75e04ad4c6764a020803555d46c445`.

- Android scope guard: PASS.
- Android Lint: PASS.
- Unit + Robolectric tests: PASS (التغطية المسجلة 9 JVM + 9 Robolectric).
- Debug APK build: PASS.
- Debug artifact upload: PASS.
- Artifact #16496737105، الاسم `samavod-debug-2c7546eb659a0ba0be6b71fe317bf9e26a9c0ea3`، الحجم 3,902,372 bytes، SHA-256 `304a78ce8b7de634a38f1d4b09fa3623824ff0b7291e1607abffb2a770d909d9`.
- Signed Release APK: SKIPPED في pull_request workflow، وليس PASS.

هذا الملحق يوثق نتيجة #1130 على SHA أعلاه فقط. وبما أن تحديث التقرير نفسه ينشئ commit جديداً، فإن CI على الرأس الناتج هو الذي يثبت التقرير النهائي؛ تسجل نتيجته في PR body وتعليق Issue #77 بعد التحقق، دون ادعاء أن #1130 اختبر commit لم يكن موجوداً وقت تشغيله.

الحالة: SUBMITTED / بانتظار CI على report-bearing HEAD الجديد ومراجعة سالم المستقلة. لا قبول ذاتي ولا دمج.



## ملحق نتيجة CI للرأس التقريرّي السابق — 2026-12-11

[VERIFIED] اكتمل CI #1132 / run [48735931011](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48735931011) بنجاح على exact report-bearing HEAD السابق `136f40e0c77401b1bf08cb2adf3df8b6af639bd6`.

- Android scope guard: PASS.
- Android Lint: PASS.
- Unit/Robolectric: PASS؛ 9 JVM + 9 Robolectric tests.
- Debug APK build: PASS.
- Debug artifact upload: PASS.
- Artifact #16496952681، الاسم `samavod-debug-47643323496814191bba218072bf343b73705ef6`، الحجم 3,906,994 bytes، SHA-256 `3bcc82714745715fc62b5b2e5d4c92bcdc15d99b5cb93f0fed2d8e4b3c0f2269`.
- Signed Release APK: SKIPPED بصورة متوقعة في pull_request؛ لا أسجلها PASS.
- Local Gradle/Lint: NOT_RUN في بيئة التنفيذ؛ CI هو دليل التشغيل.
- Physical Android device، live SAF provider، live OpenList، real download/playback: NOT_RUN/DEFERRED إلى Prompt 17.

هذا التشغيل يثبت SHA أعلاه فقط. تحديث التقرير ووصف PR ينشئان رأساً جديداً؛ لذلك يلزم CI آخر على exact final report-bearing HEAD قبل التسليم النهائي. الحالة تبقى SUBMITTED، ولا self-approval أو merge.
