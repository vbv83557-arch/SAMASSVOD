# AI-030 — Prompt 2: File Manager UI interactions and states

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
