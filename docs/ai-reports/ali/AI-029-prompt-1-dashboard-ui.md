# AI-029 — Prompt 1: عرض UI للوحة التحكم (AI-029 — Prompt 1: Dashboard UI presentation)

## الحالة

SUBMITTED — تنفيذ مستقل لطبقة العرض القابلة للاختبار؛ ربطها داخل Activity ما زال محجوباً بحدود ملكية الملف المشترك.

## أساس التنفيذ والتكليف

- Base SHA: `3be0aebb24138d923d5f5df991b2d7d2de3e9b99`
- Branch: `ai/ali/prompt-1-dashboard-ui`
- Task: AI-029 / Prompt 1
- Owner: Ali
- Salem authorization: Issue #77 comment [7590368466](https://github.com/vbv83557-arch/SAMASSVOD/issues/77#issuecomment-7590368466)
- Ownership declaration: Issue #77 comment [7590551559](https://github.com/vbv83557-arch/SAMASSVOD/issues/77#issuecomment-7590551559)
- KH-013 dependency reference: PR #155, branch `ai/khaled/prompt-1-dashboard-data`, contract HEAD `ab89f3aa540787b2f363dda1eb9aa94a5ce290e7`.

## ما فُحص قبل التنفيذ

- آخر `main` ورأسه الدقيق أعلاه، مع نجاح Main CI #1086 على exact SHA.
- `MainActivity.home()` وملف `DashboardMoreUiTest.kt` لفهم العرض الحالي والسلوك الذي لا ينبغي إعادة بنائه.
- `UiKit.kt` لاستخدام مكونات العرض المعتمدة.
- جرد سالم في Issue #77 للأعمال التاريخية المدمجة: PRs #23 و#26 و#27 و#99، وتغطية الاختبارات القائمة.
- عقد KH-013 المنشور في فرع خالد، دون نسخه أو تعديله أو الاعتماد على كود غير مدمج داخل هذا الفرع.

## ما أُنجز

- إضافة `DashboardUiPresentation` لتكوين نموذج عرض مستقل عن قاعدة البيانات والشبكة وAndroid Activity.
- الحفاظ على الفروق بين Connected/Connecting/Offline/Session Expired/Error، وحالات الفهرس الست.
- التمييز بين unavailable والقيمة صفر؛ القيم السالبة/غير الصالحة لا تعرض كأرقام صحيحة.
- تسمية الحجم صراحةً Indexed file size واستخدام وحدات ثنائية؛ لا ادعاء بسعة خادم أو quota.
- إضافة ست بطاقات مؤشرات مع وجهات تنقل ثابتة وستة اختصارات متوافقة مع الوجهات الموجودة.
- إضافة قرار Refresh قابل للاختبار: تعطيل أثناء Connecting، اختيار الحساب النشط الصحيح، fallback لأول حساب محفوظ، وعدم محاولة اتصال عند غياب الحسابات.
- إضافة Renderer مستقل قابل لإعادة الاستخدام يعرض حالة الاتصال والحساب والفهرس والبطاقات والاختصارات ومركز العمليات، ويدعم RTL/LTR.
- لا ينفذ Renderer اتصالاً أو تنقلاً بنفسه؛ يمرر القرارات إلى callbacks يملكها المستدعي.

## الملفات المتغيرة

1. `app/src/main/java/com/samavod/vod/DashboardUiPresentation.kt`
2. `app/src/main/java/com/samavod/vod/DashboardUiRenderer.kt`
3. `app/src/test/java/com/samavod/vod/DashboardUiPresentationTest.kt`
4. `app/src/test/java/com/samavod/vod/DashboardUiRendererTest.kt`
5. `docs/ai-reports/ali/AI-029-prompt-1-dashboard-ui.md`

لا ملفات مشتركة أو تابعة لخالد/سالم ضمن التغيير.

## الاختبارات

أضيفت 13 حالة اختبار:
- 9 اختبارات presentation: حالات الاتصال، الحساب، الفهرس، وجهات البطاقات والاختصارات، unavailable مقابل zero، قرارات Refresh، حالات العمليات، وتنسيق indexed bytes.
- 4 اختبارات Robolectric للـRenderer: محتوى الشاشة، نقر بطاقات المؤشرات والملخص، الاختصارات ومركز العمليات، تعطيل Refresh أثناء الاتصال، ودعم RTL.

- Local Gradle/Unit/Lint/Debug: NOT_RUN؛ بيئة هذه الجولة لا تحتوي checkout محلياً مع `gradlew` أو Gradle نظامية.
- CI على exact final HEAD: PENDING عند إنشاء هذا التقرير؛ سيُحدّث التقرير بملخص run/artifact بعد التحقق من GitHub.
- هاتف فعلي وOpenList/SAF حي وتشغيل وسائط: NOT_RUN، مؤجلة إلى Prompt 17.

## حدود الملكية والدمج

- لم يُعدل `MainActivity.kt` لأنه ملف مشترك ومحظور دون تفويض مكتوب.
- لم يُعدل `DashboardData.kt` أو `DashboardDataTest.kt` أو مصادر البيانات؛ هذه ملكية KH-013.
- يستخدم التنفيذ `DashboardUiFixture` كمدخل presentation مؤقتاً، ولا يزعم أنه مصدر إنتاجي.
- adapter الذي يحول `DashboardData` إلى fixture/model، وربط Renderer فعلياً بـ`MainActivity.home()` وcallback الاتصال والتنقل في Activity، ينتظر توفر عقد KH-013 على main وتحديد seam/ملكية واضحة. لا أدمج فرع خالد ولا أنسخ كوده غير المدمج إلى هذا الفرع.
- إلى حين ذلك، هذه شريحة UI مستقلة قابلة للاختبار وليست ادعاءً بأن Dashboard الحالي استبدل Renderer.

## التسليم

- Coordination: https://github.com/vbv83557-arch/SAMASSVOD/issues/77
- Branch: https://github.com/vbv83557-arch/SAMASSVOD/tree/ai/ali/prompt-1-dashboard-ui
- PR: سيُسجل بعد فتحه.
- Final HEAD وCI/artifact: سيُستكملان بملحق بعد فتح PR وتشغيل CI.
- Decision owner: Salem فقط؛ الحالة SUBMITTED وليست ACCEPTED أو MERGED.


## ملحق التسليم — 2026-12-10

- Draft PR: https://github.com/vbv83557-arch/SAMASSVOD/pull/156
- بعد المراجعة الذاتية، تم تثبيت أن حالة None/Failed/Completed تعني صفراً معروفاً للعمليات النشطة، بينما تبقى القيمة السالبة غير صالحة/Unavailable. أضيفت assertions لذلك، كما أصبح Refresh يتجاهل active account ID غير الموجود ضمن الحسابات المحفوظة ويختار أول حساب محفوظ صالح.
- مقارنة GitHub مع main: التغيير محصور في ملفات العرض والاختبارات والتقرير الخمسة أعلاه؛ 0 commits behind عند آخر مقارنة.
- CI #1089 / run `48577691216` أُلغي أثناء تحديثات الفرع، وكان `head_sha` المسجل له `c18daa201649d69903d172ff84c9c49171481204`، وليس الرأس النهائي الحالي؛ لذلك لا يُحتسب تحققاً لهذا التسليم.
- Exact final-head CI: PENDING، ولا أسجل PASS قبل ظهور تشغيل مكتمل على SHA النهائي.
- Local `git diff --check` وGradle لم يُنفذا في بيئة هذه الجولة؛ لا أزعم نجاحهما. يلزم اعتماد CI النهائي لتغطية compile/Lint/Unit/Robolectric/Debug.


## ملحق التحقق من CI — 2026-12-10

[VERIFIED] اكتمل تشغيل Android CI رقم **#1092** (Run ID: `48578246038`) بنجاح بعد ربطه بالـcommit المحدد `f8fa3f3d6edb8307d79f3e41253c3d0c0284979c` عبر استعلام تشغيلات هذا الرأس وحدث `pull_request`.

- Job `Unit tests and debug APK`: SUCCESS.
- Android scope guard: SUCCESS.
- Android Lint + Unit/Robolectric tests + Debug APK build: SUCCESS.
- Upload debug APK and test reports: SUCCESS.
- Debug artifact: #16419799146، الاسم `samavod-debug-1271bc08af3d28f58007e5ab853be267a85eb572`، الحجم 3,901,268 bytes.
- Signed release APK: SKIPPED في حدث Pull Request؛ لا أدعي نجاح توقيع/إصدار من هذا التشغيل.
- PR #156 ما زال Draft/Open، ولم توجد مراجعات مستقلة مسجلة عند التحقق.
- المقارنة مع `main`: 11 commits ahead / 0 behind؛ خمسة ملفات فقط في diff، وهي الملفات الأربعة المملوكة لعلي والتقرير.
- لا اختبارات Gradle محلية أو هاتف فعلي أو OpenList/SAF حي أو playback؛ الأخيرة NOT_RUN ومؤجلة إلى Prompt 17.

هذا الملحق يغير التقرير وبالتالي ينشئ commit توثيقياً جديداً؛ لذلك CI #1092 يثبت كود الرأس السابق فقط. يلزم CI جديد على exact report-bearing HEAD قبل اعتبار بوابة CI الحالية مكتملة. لا تزال المهمة SUBMITTED، والربط داخل Activity/adapter الإنتاجي BLOCKED بحدود الملكية والتكامل الموضحة أعلاه.


## رد المراجعة المستقلة وخطة التكامل — 2026-12-10

[VERIFIED] راجع سالم الملفات الخمسة وأكد أن طبقة presentation/renderer واختباراتها معزولة ومفيدة، لكنه أبقى AI-029 تحت المراجعة لأن Renderer غير مربوط بواجهة Activity الإنتاجية. لم تصدر موافقة على تعديل `MainActivity.kt`؛ لذلك لا أعد المهمة مكتملة ولا أغيّر هذا الملف.

### خطة التكامل المقترحة — تتطلب تفويض سالم قبل أي تعديل

1. **مصدر البيانات:** بعد تصحيح KH-013 وإتاحة عقده المعتمد، يضاف adapter صغير في ملف UI مملوك لعلي يحول الحالات الفعلية إلى model؛ لا تُستخدم fixtures في الإنتاج، ولا يُفسر unknown/unavailable على أنه صفر.
2. **نقطة الربط:** يحدد سالم allowlist منفصلة وseam صريحاً داخل `MainActivity.home()` أو يخصص ملف host/adapter مستقل. لن أعدل `MainActivity.kt` أو أي ملف مشترك قبل هذا التفويض.
3. **الحفاظ على الوظائف الحالية:** لا يستبدل التكامل الشاشة الحالية wholesale. يجب الحفاظ على Recent files وRecent videos، وdownload progress (بما فيه indeterminate)، وpartial-data/error alerts، والحساب/آخر scan summary، ومركز العمليات، والتنقل السفلي الحالي حيث يتوافق مع الوجهات الفعلية. لا يعاد بناء هذه المكونات الموجودة.
4. **ربط callbacks:** تربط metric/shortcut destinations فقط بوجهات موجودة ومتحقق منها؛ يربط Refresh بمسار الاتصال الحالي ذي single-flight guard، مع منع التكرار أثناء CONNECTING وعدم محاولة الاتصال دون حساب صالح.
5. **اختبارات التكامل:** تضاف اختبارات regression للضغط على status/account summary، كل metric/shortcut destination، refresh single-flight/CONNECTING/no-account، وبقاء recent/download/alerts/bottom navigation ظاهرة بعد تركيب renderer. تضاف Activity recreation وRTL/LTR ضمن الاختبارات الآلية المناسبة. لا تحل هذه الاختبارات محل Prompt 17 على جهاز فعلي.

### بوابة القرار

[BLOCKED] المطلوب من سالم هو تحديد أحد المسارين كتابةً في Issue #77 أو PR #156: (أ) allowlist دقيقة لملف/نقطة ربط التكامل مع إبقاء ملكية الملفات المشتركة واضحة، أو (ب) قبول PR #156 صراحةً كمكوّن UI مستقل محدود النطاق دون اعتباره إكمال Prompt 1 الإنتاجي. حتى ذلك الحين تبقى PR Draft/Open وAI-029 UNDER_PRIMARY_REVIEW؛ لا أبدأ AI-030 ولا أدعي اكتمال Dashboard الإنتاجية.

### حالة الرأس والتحقق بعد تحديث التقرير

- كود العرض اختُبر في CI #1092 / run `48578246038` بنجاح على `f8fa3f3d6edb8307d79f3e41253c3d0c0284979c`، مع Signed Release SKIPPED في PR workflow.
- هذا التحديث توثيقي فقط. الرأس الجديد بعده يحتاج تشغيل CI جديداً على exact HEAD؛ لا يُنقل نجاح #1092 تلقائياً إلى commit التقرير الجديد.



## تحديث مزامنة main والتحقق — 2026-12-10

[VERIFIED] تمت مزامنة فرع AI-029 مع أحدث `main` بدمج عادي دون rebase أو force-push:

- Main قبل المزامنة: `26b03c9b2180b562bacf830dcfcd2632d6c4f561` (دمج PR #154، تحديث سياسة العمل المتوازي).
- Merge commit على فرع علي: `508b7e3db692e807b0130bc405de51c51f1c6ac4`.
- Parents: branch HEAD السابق `9d32bc41660f03e392f39f5ed72a0d9e0943e2d1` ثم main `26b03c9b2180b562bacf830dcfcd2632d6c4f561`.
- المقارنة بعد المزامنة: 14 commits ahead / 0 behind؛ بقيت الملفات الخمسة نفسها فقط ضمن diff، ولم تتغير ملفات خالد أو سالم.
- PR: https://github.com/vbv83557-arch/SAMASSVOD/pull/156 — Draft/Open، دون دمج.

### أدلة CI (CI evidence)

- [VERIFIED] CI #1096 / run [48586189325](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48586189325) SUCCESS على exact code/report HEAD السابق `9d32bc41660f03e392f39f5ed72a0d9e0943e2d1`.
- Android scope guard: SUCCESS.
- Android Lint + Unit/Robolectric + Debug APK: SUCCESS.
- Debug artifact #16425210841، `samavod-debug-1cc2e4fe92101245880f378fec9741ed7000a57c`، الحجم 3,900,802 bytes.
- Signed Release APK: SKIPPED لحدث pull_request؛ لا أدعي نجاح توقيع إصدار.
- بعد مزامنة main بدأ CI #1099 على merge HEAD `508b7e3db692e807b0130bc405de51c51f1c6ac4`؛ كان IN_PROGRESS عند تحديث هذا التقرير. تحديث التقرير الحالي يغيّر HEAD مرة أخرى، ولذلك يلزم CI على exact report-bearing HEAD النهائي قبل التسليم النهائي.
- Gradle محلياً: NOT_RUN لعدم توفر checkout محلي مع `gradlew` أو Gradle نظامية. الهاتف الفعلي وOpenList/SAF الحي وتشغيل الوسائط: NOT_RUN، مؤجلة إلى Prompt 17.

### حدود التكامل

[BLOCKED] لا يزال ربط Renderer بواجهة Activity الإنتاجية خارج التفويض الحالي. لم يُعدّل `MainActivity.kt` أو أي ملف من نطاق KH-013. لا يبدأ AI-030 من هذا الفرع، ولا يُعلن Prompt 1 مكتملاً، قبل قرار سالم بخصوص allowlist/نقطة الربط أو قبول هذه الشريحة كمكوّن UI مستقل محدود النطاق.



## معالجة ملاحظات مراجعة سالم — 2026-12-11

[VERIFIED] عالجت ملاحظة stale active account في طبقة العرض المستقلة:

- `accountSummary()` لا يعرض `activeAccountName` كحساب نشط إلا إذا كان `activeAccountId` غير null وموجوداً فعلياً ضمن `accountIds`.
- عند وجود ID قديم غير موجود مع اسم قديم غير فارغ، تعرض الواجهة `No active account` بدلاً من اسم الحساب المحذوف/غير الموجود.
- أضيف assertion صريح للحالة `activeAccountId=99` و`accountIds=[3]` و`activeAccountName="Removed account"`.
- أبقيت اختبار أن ID نشطاً صالحاً (7 ضمن [3,7]) لا يُستبدل بحساب آخر.
- سلوك Refresh الحالي محفوظ: إذا لم يوجد active ID صالح، يختار أول حساب محفوظ صالح؛ وإذا لم توجد حسابات فلا يحاول الاتصال. هذا fallback متوافق مع مسار Reconnect الحالي، ولا يغيّر هوية الحساب النشط المعروضة.
- اختصار Backup بقي على `DashboardUiDestination.SCAN`؛ سالم تحقق من `MainActivity.scanCenter()` على main وأكد أن Scan & backup يحتوي بطاقة Backup & restore وأزرار Create/Incremental/Restore، وسحب هذا البند من الملاحظات في Issue #77 comment 7613230287. لم أخترع route جديداً.

### الملفات المعدلة في هذا الإصلاح
- `app/src/main/java/com/samavod/vod/DashboardUiPresentation.kt`
- `app/src/test/java/com/samavod/vod/DashboardUiPresentationTest.kt`

### المزامنة والاختبارات
- Base main الذي راجع عليه سالم: `202a7228c253a36e6c41871afb139be8c606cb75`.
- عند بدء هذه الجولة كان فرع AI-029 مبنياً على merge-base `26b03c9b2180b562bacf830dcfcd2632d6c4f561` ومتأخراً 6 commits عن main. لم أتمكن من تنفيذ normal merge عبر إجراءات GitHub المتاحة في هذه الجلسة؛ أوقفت محاولة إنشاء tree لأن GitHub رفض commit SHA كـtree SHA، ولم أستخدم force-push أو rebase أو cherry-pick.
- [BLOCKED] ما زالت مزامنة main مطلوبة قبل القبول. الكود والاختبار أعلاه أضيفا على فرع AI-029 الحالي فقط؛ لا أدعي أن branch synchronization اكتمل.
- CI على exact report-bearing HEAD بعد هذه التعديلات: PENDING حتى اكتمال التشغيل. لا أسجل اختباراً محلياً؛ Gradle/Lint المحلي NOT_RUN.
- لا تغيير في `MainActivity.kt` أو ملفات KH-013 أو أي ملفات أخرى خارج الملكية الخمسة.
- الحالة: SUBMITTED / CHANGES_REQUIRED حتى normal main sync، CI على exact report-bearing HEAD، ومراجعة سالم النهائية.



## متابعة بعد دمج AI-030 في main — 2026-12-11

[VERIFIED] أُعيد فحص current main وطابور العمل وPR #156 وIssue #77 بعد دمج AI-030.

- Current main الفعلي بحسب GitHub compare: `517b0ed728014fe754e48c53efd85c2adda0bb53` (merge AI-030).
- فرع AI-029 الحالي قبل هذا الملحق: `7e026d97e3fc03ebd66144b37e2551fb8d9ff421`.
- Compare إلى current main: 18 commits ahead / 33 commits behind؛ merge-base ما زال `26b03c9b2180b562bacf830dcfcd2632d6c4f561`.
- PR #156 لا يزال Draft/Open؛ لم يحدث merge أو self-approval.
- [BLOCKED] يلزم normal merge من current main إلى فرع AI-029. أدوات GitHub المتاحة في جلسة التنفيذ لا تعرض عملية merge-branch، ولا توفر Git tree SHA أو local git checkout لإنشاء merge commit صحيح. أوقفت أي محاولة قد تعيد كتابة تاريخ الفرع أو تستبدل شجرته؛ لم أستخدم rebase أو cherry-pick أو force-push.
- CI #1138 / run `48737503625` نجح على exact pre-sync HEAD `7e026d97e3fc03ebd66144b37e2551fb8d9ff421`، مع scope guard/Lint/Unit-Robolectric/Debug APK/artifact upload PASS وSigned Release SKIPPED. هذا CI لا يغطي أي merge لاحق، ولا يزيل شرط المزامنة.
- لا تغييرات على MainActivity أو ملفات KH-013 أو أي ملفات خارج ملكية AI-029 الخمسة.
- KH-013 / PR #155: compare الحالي مع main هو 15 ahead / 0 behind على فرعه `ai/khaled/prompt-1-dashboard-data`، لكنه ما زال Draft/Open بانتظار مراجعة سالم ونتيجة CI exact report-bearing HEAD. لا أعدل ملفات خالد.
- Main post-merge CI #1139 / run `48742113144` على merge SHA الخاص بـAI-030 كان ما زال قيد التنفيذ عند الفحص؛ Android Lint/unit/debug job IN_PROGRESS، وSigned Release job SUCCESS.
- لا يبدأ AI-031: بوابة Prompt 1 لم تُغلق بعد، كما أن Prompt 2 على مستوى المشروع لا يزال ينتظر KH-014 وتفويض seam للإنتاج.
- الحالة: SUBMITTED / CHANGES_REQUIRED حتى normal main sync، exact-head CI بعد المزامنة، ومراجعة/قرار سالم.


## مزامنة main بدمج عادي — 2026-12-11

[VERIFIED] بعد اكتمال CI #1143 / run `48742822596` بنجاح على exact pre-merge HEAD `1fd1489dd352d3fd7211f535e10217f5bede3a11`، نفذت توجيه سالم في Issue #77 comment 7614323287 عبر Git Data API:

- main قبل الدمج: `517b0ed728014fe754e48c53efd85c2adda0bb53`، tree `07d742fbe69a454f4f00b3d619514304f66a2d98`.
- AI-029 قبل الدمج: `1fd1489dd352d3fd7211f535e10217f5bede3a11`، tree `e885d84643bb893119bc8846ff2a183437991f4c`.
- compare قبل الدمج: 19 ahead / 33 behind، والملفات الخمسة كلها ADDED ولا يوجد ملف متداخل معدّل.
- أنشأت tree مبنياً على main مع إبقاء blobs الملفات الخمسة كما هي من AI-029: `8bcb071f6feff301043c16520042ceccb60d4223`.
- أنشأت normal two-parent merge commit `7a7fc578bce763905d28b1375bd80fe727a7bc62`، parent الأول branch HEAD السابق، والثاني main SHA أعلاه.
- حدّثت branch ref باستخدام `force=false` و`expected_sha=1fd1489dd352d3fd7211f535e10217f5bede3a11`؛ استجاب GitHub بالنجاح. لم يحدث rebase أو cherry-pick أو force-push.
- CI #1143 على pre-merge HEAD: scope guard/Lint/Unit-Robolectric/Debug APK/artifact upload SUCCESS؛ Signed Release SKIPPED لطبيعة pull_request.

[VERIFIED] المزامنة العادية تمت مع الحفاظ على تاريخ الفرع. هذا لا يعني قبول PR أو اكتمال Prompt 1؛ المطلوب الآن تحديث هذا التقرير وPR، ثم CI جديد على exact report-bearing HEAD بعد المزامنة ومراجعة سالم المستقلة. Gradle المحلي، الهاتف الفعلي، OpenList/SAF الحي وتشغيل الوسائط: NOT_RUN.

الحالة: SUBMITTED / CHANGES_REQUIRED حتى CI النهائي ومراجعة سالم وقراره.


## تصحيح نتيجة CI بعد المزامنة العادية — 2026-12-11

[VERIFIED] اكتمل CI #1146 / run [48743702556](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48743702556) بنجاح على exact report-bearing HEAD السابق `b864f125ebd6eea92545829db80a6a1b044903f6`.

- Android scope guard: PASS.
- Android Lint + Unit/Robolectric + Debug APK + artifact upload: PASS.
- Signed Release APK: SKIPPED بصورة طبيعية لحدث pull_request.
- هذا التشغيل يثبت الرأس السابق فقط؛ إضافة هذا الملحق تغيّر التقرير والـ HEAD، ولذلك يلزم CI جديد على exact report-bearing HEAD الناتج.
- لا اختبار Gradle محلي أو هاتف فعلي أو OpenList/SAF حي أو تشغيل وسائط ضمن هذا التحقق.
- تبقى Activity wiring خارج allowlist، وتبقى الحالة SUBMITTED / CHANGES_REQUIRED حتى قرار سالم بشأن قبول المكوّن المستقل أو تحديد seam/allowlist للتكامل.



## متابعة تنفيذ ملاحظات سالم — 2026-12-11

[VERIFIED] تمت مراجعة توجيه سالم في Issue #77 comment 7615760962، وحُصرت التغييرات في ملفات AI-029 الخمسة المصرح بها أعلاه. لا تعديل على `MainActivity.kt` أو ملفات KH-013 أو أي ملف مملوك لخالد.

### التغييرات
- حذف `DashboardUiMetricId.DUPLICATE_GROUPS` وحقل `duplicateGroupCount` من `DashboardUiFixture` وجميع حسابات/اختبارات metric التكرارات. اختصار Duplicates يبقى shortcut فقط، ولا يعرض عدداً غير موثق.
- استبدال نموذج عمليات الحالة المختزلة بنموذج عدادات مستقلة: `runningCount`, `waitingCount`, `pausedCount`, `failedCount`, `completedCount`. يعرض Active Operations قيمة `runningCount` وحدها؛ لا يضم Waiting أو Paused إلى Running. القيمة المجهولة تبقى Unavailable ولا تتحول إلى صفر.
- إضافة `DashboardUiDataState` الصريح: Loading وSuccess وEmpty وError وPartialData، وإظهار الحالة في Renderer واختبارها بالإنجليزية والعربية.
- إبقاء Offline وSession Expired ضمن `DashboardUiConnection` منفصلتين عن حالة تحميل بيانات اللوحة.
- الإبقاء على `savedAccountCount` و`accountIds` كمدخلين UI مؤقتين فقط؛ لا adapter إنتاجياً ولا استخدام fixtures كمصدر بيانات حي.
- توثيق أن `MainActivity.home()` الحالي يملك SAMAVOD hero/welcome وRecent files/videos وOperations Center وDownload Progress وalerts/partial-data، وأن `renderFooter()` يملك الأقسام الأربعة وMore. هذه مكونات host-owned لا يستبدلها Renderer المستقل ولا يكررها أو يحذفها.

### الاختبارات
- اختبارات Presentation: 12 حالة تشمل الحالات الخمس للتحميل، الفصل بين الاتصال وحالة البيانات، runningCount دون دمج waiting/paused، unavailable مقابل zero، الحسابات والفهرس وRefresh وRTL.
- اختبارات Renderer/Robolectric: 5 حالات تشمل عرض الحالة الصريحة لكل من Loading/Success/Empty/Error/PartialData، التفاعل والتنقل وRefresh وRTL.
- إجمالي الاختبارات المستهدفة: 17 JVM/Robolectric test cases.
- Gradle محلياً: NOT_RUN في بيئة التنفيذ الحالية؛ يعتمد التحقق التنفيذي على Android CI بعد هذا التحديث.
- هاتف فعلي وOpenList/SAF حي: NOT_RUN، مؤجل إلى Prompt 17.

### حالة التسليم
- Branch: `ai/ali/prompt-1-dashboard-ui`.
- PR: https://github.com/vbv83557-arch/SAMASSVOD/pull/156 (Draft/Open).
- التقرير وPR سيُحدّثان على exact report-bearing HEAD بعد هذه التغييرات، ثم CI جديد على ذلك الرأس.
- لا merge أو self-approval. تبقى AI-029 / Prompt 1 في SUBMITTED / CHANGES_REQUIRED حتى CI exact-head ومراجعة سالم.


## مزامنة main ونتيجة CI للتصحيحات — 2026-12-11

[VERIFIED] اكتمل CI #1179 / run [48753115626](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48753115626) بنجاح على exact pre-sync HEAD `7677d726694d86b2dbba1b382e66298b7c68c330`:
- Scope Guard وAndroid Lint وUnit/Robolectric وDebug APK ورفع artifact: PASS.
- Debug artifact #16504153095، الحجم 3,921,929 bytes، SHA-256 `56060ab6427de9d2d2d79744b652c0eb2040dc3d12e761ec5e15ec29c800fd55`.
- Signed Release APK: SKIPPED لحدث pull_request.
- CI لا يغطي commit المزامنة أو تحديث التقرير التالي.

[VERIFIED] main تقدم إلى `fb6b6756399bdef864a46080d22e61e81a2d6d9f` بعد دمج AI-031 / PR #161. تمت مزامنته بدمج عادي ثنائي الوالدين، لا rebase ولا cherry-pick ولا force-push:
- Merge commit: `66e4038c0d3e2b3adb1e9c5eb820ce736d1922cf`.
- Parent 1: AI-029 HEAD السابق `7677d726694d86b2dbba1b382e66298b7c68c330`.
- Parent 2: main `fb6b6756399bdef864a46080d22e61e81a2d6d9f`.
- Tree مبني على main الحالي مع إضافة ملفات AI-029 الخمسة المصرح بها فقط. مقارنة الفرع السابق مع main أكدت أن التغيير المعزول يخص هذه الملفات الخمسة؛ لم تُمس ملفات خالد أو MainActivity.
- بعد المزامنة، أُعيد فحص قائمة الملفات: ما زالت الملفات الخمسة فقط.

### الحالة الحالية
- فرع AI-029: `ai/ali/prompt-1-dashboard-ui`.
- PR #156: Draft/Open، بانتظار مراجعة سالم.
- Exact merge-synchronized HEAD قبل هذا الملحق: `66e4038c0d3e2b3adb1e9c5eb820ce736d1922cf`.
- هذا الملحق ينشئ commit تقرير جديداً؛ يلزم CI على exact report-bearing HEAD الجديد.
- لا production adapter أو Activity wiring؛ KH-013 / PR #155 ما زال بانتظار exact-head CI ومراجعة سالم. لا يُعلن Prompt 1 مكتملًا على مستوى المشروع قبل اعتماد عقد KH-013 وتحديد/اعتماد seam التكامل.
- لا هاتف فعلي أو OpenList/SAF حي تم اختباره؛ تبقى اختبارات Prompt 17 مؤجلة.


## تصحيح مراجعة سالم — عقد المقاييس وRenderer (2026-12-11)

[VERIFIED] عالجت توضيح سالم الأخير في PR #156 / Issue #77 ضمن ملفات AI-029 الخمسة فقط، دون تعديل MainActivity أو عقد KH-013 أو ملفات خالد.

- Active operations يحافظ على معنى Home الحالي: مجموع Running + Waiting + Paused فقط إذا كانت القيم الثلاث كلها معروفة وغير سالبة؛ تبقى الحقول مستقلة، وتكون القيمة Unavailable إذا نقص أي count أو كان سالباً.
- أُعيد Duplicate groups إلى قائمة metrics كمدخل UI مستقل `duplicateGroupCount: Int?` مصدره host-owned. لا يُضاف إلى `DashboardData` ولا ينفذ هذا المكوّن استعلاماً أو adapter.
- Renderer أصبح يرسم metrics وshortcuts فقط. أزيل Dashboard header/refresh وstatus/account card وOperations Center card لأنها عناصر host-owned موجودة في Home.
- بقيت حالات البيانات والاتصال وRefresh decision في presentation model لاستهلاك host المستقبلي؛ لا يدعي Renderer أنه يملكها أو يعيد رسمها.
- أضيفت اختبارات Active sum وnull/negative وDuplicate known/zero/unavailable، واختبارات Robolectric لعدم رسم بطاقات host-owned وللتنقل من metric/shortcut مع RTL/LTR.

### بوابة KH-013

[VERIFIED] قُبل KH-013 / PR #155 ودمج في main؛ current main عند بدء هذا التصحيح هو `6e070508a82e29e970ce4ff3181ba72a1c2f9656`. القبول محدود بعقد DashboardData فقط، ولا يمنح هذا الفرع صلاحية adapter أو MainActivity wiring. تبقى نقطة تكامل الإنتاج منفصلة وتحتاج تكليف/allowlist من سالم.

### التحقق والتسليم

- الملفات الخمسة فقط: Presentation، Renderer، اختبارات Presentation، اختبارات Renderer، وهذا التقرير.
- فرع: `ai/ali/prompt-1-dashboard-ui`; PR #156 Draft/Open.
- CI #1186 / run `48754577116` SUCCESS على الرأس السابق `05b544a50afe939b2fc1e5894f9c3eba5656f59c` فقط؛ لا يغطي هذا التصحيح.
- Gradle محلياً: NOT_RUN؛ لا يوجد checkout/Gradle wrapper في بيئة هذه الجلسة.
- CI على exact report-bearing HEAD الجديد: مطلوب بعد رفع التصحيح. الهاتف الفعلي وOpenList/SAF live: NOT_RUN ومؤجل إلى Prompt 17.
- الحالة: SUBMITTED / CHANGES_REQUIRED؛ لا self-approval ولا merge. سالم يحتفظ بقرار القبول والدمج وتحديد seam الإنتاج.


## تصحيح compile blocker ومزامنة التقرير — 2026-12-11

[VERIFIED] راجعت ملاحظة سالم الأخيرة على Issue #77 comment 7617993096 ونتيجة CI #1247 / run `48766172367` على HEAD السابق `015958276ba41aeb15db561358afccd28eac0e8d`. انتهى التشغيل FAILURE بسبب مرجع enum غير معرّف:
`DashboardUiPresentation.kt:210:37 Unresolved reference: DUPLICATE_GROUPS`.

### التصحيح المنفذ

- أضفت `DUPLICATE_GROUPS` إلى `DashboardUiMetricId` بما يتوافق مع metric builder الموجود بالفعل.
- أبقيت `duplicateGroupCount: Int?` مدخلاً host-owned لطبقة UI فقط؛ لم أضفه إلى KH-013 / `DashboardData` ولم أضف query أو adapter.
- تحققت من وجود اختبار `duplicateGroupsMetricPreservesKnownZeroAndUnavailable` الذي يغطي القيمة المعروفة، والصفر المعروف، وUnavailable.
- أعدت تسمية اختبار Active Operations إلى `activeOperationsAggregatesRunningWaitingAndPaused` حتى يطابق السلوك الذي يختبره فعلياً (2 + 5 + 3 = 10).
- بقي Active Operations مشتقاً من Running + Waiting + Paused فقط عندما تكون القيم الثلاث معروفة وغير سالبة؛ وتظل العدادات منفصلة.
- Renderer يظل مقتصراً على metrics وshortcuts، مع اختبارات صريحة لغياب header/status/account/Operations cards المملوكة للـhost.

### الاختبارات والنطاق

- Presentation JVM tests: 13.
- Renderer Robolectric tests: 4.
- الإجمالي: 17 اختباراً مستهدفاً؛ لم أضف حالات جديدة في هذا التصحيح، بل أصلحت enum ووضحت اسم assertion.
- الملفات المعدلة في هذه الجولة:
  - `app/src/main/java/com/samavod/vod/DashboardUiPresentation.kt`
  - `app/src/test/java/com/samavod/vod/DashboardUiPresentationTest.kt`
  - هذا التقرير.
- الملفات الخمسة الإجمالية المصرح بها في PR تبقى كما هي؛ لم يتغير Renderer أو Renderer tests.
- لا تعديل على `MainActivity.kt` أو adapter أو KH-013 أو ملفات خالد/سالم.

### التحقق

- CI السابق #1247 / `48766172367`: FAILURE على predecessor `015958276ba41aeb15db561358afccd28eac0e8d` بسبب enum المفقود؛ لا يُحسب نجاحاً.
- لم أشغل Gradle محلياً لعدم توفر checkout محلي/Gradle wrapper في بيئة الجلسة.
- يلزم CI جديد على exact final report-bearing HEAD بعد هذه التغييرات.
- هاتف Android فعلي وOpenList/SAF live وتشغيل وسائط: NOT_RUN، مؤجلة إلى Prompt 17.

### الحالة

SUBMITTED / CHANGES_REQUIRED بانتظار exact-head CI ومراجعة سالم المستقلة. لا self-approval ولا merge. قبول هذه الشريحة لا يغلق Prompt 1 الإنتاجي؛ Activity wiring ما زال خارج التفويض الحالي ويحتاج allowlist مستقلة من سالم.


## نتيجة CI #1259 وإصلاح compile blocker الاختباري — 2026-12-11

[VERIFIED] اكتمل CI #1259 / run `48767730049` على HEAD السابق `83c0cdc0625eb4db9f75fa5baaa8390ebdb0fa89` بنتيجة FAILURE. اجتاز Android Scope Guard وتهيئة JDK/SDK/Gradle، ثم فشل compile في:
`DashboardUiRendererTest.kt:93,94,95,128,129,130 — Unresolved reference: assertNull`.

### التصحيح
- أضفت الاستيراد الصريح `org.junit.Assert.assertNull` إلى `DashboardUiRendererTest.kt`.
- لم أغيّر assertions أو سلوك Renderer؛ أصلحت فقط import المفقود الذي كشفه Kotlin compiler.
- لم يتغير عدد الاختبارات المستهدفة (13 Presentation JVM + 4 Renderer Robolectric).
- Artifact debug الذي رفعه run الفاشل موجود، لكنه لا يمثل build ناجحاً: artifact ID `16514575016`, الحجم 3,761,827 bytes.

### الحالة الحالية
- إصلاح import على الفرع `ai/ali/prompt-1-dashboard-ui`؛ commit: `f9c2fbbdb9dfceb6e7d12292a977edd0e985ac05`.
- يلزم تحديث هذا التقرير ثم تشغيل CI جديد على exact report-bearing HEAD.
- CI #1259 يبقى FAILURE على predecessor، ولا يُعاد وصفه كنجاح.
- لا Gradle محلي، ولا هاتف حقيقي أو OpenList/SAF live؛ هذه البنود NOT_RUN/DEFERRED إلى Prompt 17.
