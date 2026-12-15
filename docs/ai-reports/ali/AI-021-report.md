# AI-021 — تقرير Prompt 10: دقة التحليلات ودورة الحياة

**المنفذ:** علي  
**الحالة:** SUBMITTED — اختبارات تحليلية مستقلة أضيفت على فرع منفصل؛ CI على الرأس النهائي قيد التحقق.  
**المهمة:** AI-021 / Prompt 10 — Analytics accuracy and lifecycle  
**الفرع:** `ai/ali/prompt-10-analytics-accuracy-lifecycle`  
**Base:** `main` عند `9f9d9814ebe724eaa01df1dfc320c6437568d034`  
**PR:** [#145](https://github.com/vbv83557-arch/SAMASSVOD/pull/145) — Draft / Open / غير مدمج  
**آخر commit برمجي:** `c7006b2c3ec5ce2f7bdd04ead681feacbde967db`

## 1. المهمة وPrompt

- **رقم المهمة:** AI-021
- **Prompt:** 10 — Analytics accuracy and lifecycle.
- **الهدف:** زيادة التغطية الآلية لدقة snapshot والفلاتر والفترة، حالات empty/partial، رفض النتائج القديمة، وملاءمة التنفيذ على worker thread، دون اختراع بيانات تاريخية أو أرقام غير موجودة.

## 2. ما فُحص قبل التنفيذ

- قرأت أحدث `main` وملفات `AGENTS.md` و`docs/AI_AGENT_START_HERE_AR.md` و`docs/AI_WORK_ASSIGNMENTS.md` و`docs/ALI_AUTONOMOUS_TASK_QUEUE_AR.md` ومواصفات Prompt 10 وسجل المشاكل ذي الصلة.
- تحققت أن AI-020 / Prompt 9 سبق تنفيذه عبر PR سالم #108، المدمج عند `f524a944821b1469cc843935ab296e1e9f54cf0b`، مع CI #48003700668 SUCCESS على رأسه البرمجي؛ لم أكرر هذا العمل.
- راجعت PR #93 الخاص بتحويل تجميع التحليلات إلى الخلفية، وهو مدمج. راجعت `AnalyticsRequestGate` و`AnalyticsSnapshotBuilder` و`AnalyticsDashboardBuilder` واختباراتها ومواضع استدعائها في `MainActivity.kt`.
- فحصت الفروع النشطة ومقارنة الملفات. PRs خالد #136 و#137 يغيران `MainActivity.kt`، لذلك لم أعدّل هذا الملف أو `ScanDatabase.kt` أو أي ملف تنفيذ يملكه خالد.
- أنشأت فرع المهمة من main الحالي مباشرة؛ لم أعدّل main ولم أدمج أي PR.

## 3. ما أُنجز

أضيف ملف اختبار مستقل `AnalyticsAccuracyLifecycleTest.kt` يغطي:

1. شمول الحد الزمني للفترة، واستبعاد العناصر التي لا تملك تاريخ تعديل موثوقاً عند تطبيق فلتر الفترة.
2. تركيب فلاتر الحساب والنوع والمسار والفترة مع مراعاة عدم حساسية حالة الأحرف.
3. فصل المجلدات عن الملفات، وعدم إدخال حجم المجلد في مجموع أحجام الملفات.
4. صدق empty/partial snapshots: لا أعداد أو نشاط تاريخي مخترع.
5. مصالحة type/size/account breakdowns مع نفس مجموعة الملفات بعد الفلترة.
6. نشاط العمليات من السجلات المحفوظة فقط ضمن نافذة الأيام السبعة، مع ملء الأيام الخالية واستبعاد السجلات المستقبلية أو غير المؤرخة.
7. سباق طلبات التحليلات: يبقى جيل واحد فقط صالحاً للنشر بعد طلبات متزامنة.
8. إبطال نتائج الشاشة والفلترة قيد التنفيذ عند invalidation، والتحقق من قبول جيل الشاشة الجديدة.
9. تشغيل builders النقية على worker thread مخصص في الاختبار.

لم أغير خوارزميات الإنتاج. مراجعة الكود الحالي أظهرت أن جلب البيانات والتصفية والتجميع يجري داخل Threads منفصلة، وأن النشر إلى الواجهة مشروط بالقسم المرئي وبـ generation الحالي وبحالة Activity؛ كما أن `onDestroy()` يبطل الجيل. هذه مراجعة مصدر، وليست اختبار جهاز أو قياس أداء فعلي.

## 4. الملفات المتغيرة

- `app/src/test/java/com/samavod/vod/AnalyticsAccuracyLifecycleTest.kt` — ملف اختبارات جديد فقط.
- `docs/ai-reports/ali/AI-021-report.md` — هذا التقرير.

لا تغييرات في الإنتاج أو قاعدة البيانات أو schema/migrations أو workflow أو signing أو OpenList API.

## 5. الاختبارات ونتائج CI

- الاختبارات الجديدة: 8 اختبارات JUnit تغطي الفلاتر والملخصات والنشاط وسباقات generation والتنفيذ على worker thread.
- لم أشغّل Gradle محلياً.
- CI على exact report-bearing HEAD سيُسجل بعد اكتمال GitHub Actions على PR #145؛ لا أسجل PASS قبل اكتماله.
- Signed Release APK متوقع أن يكون خارج مسار pull_request؛ لا يُدعى نجاح توقيع من CI الخاص بالـ PR.
- لم يُنفذ emulator/instrumentation أو هاتف حقيقي أو SAF provider حي أو OpenList live QA.

## 6. الفرع وPR والـ commits

- الفرع: [ai/ali/prompt-10-analytics-accuracy-lifecycle](https://github.com/vbv83557-arch/SAMASSVOD/tree/ai/ali/prompt-10-analytics-accuracy-lifecycle)
- PR: [#145](https://github.com/vbv83557-arch/SAMASSVOD/pull/145) — Draft / Open / غير مدمج.
- Base: `9f9d9814ebe724eaa01df1dfc320c6437568d034`.
- Commit الاختبارات: `329bb4496b7e77fc13724fdf8ddba5e80d422c7b`.
- Commit تصحيح حتمية assertions المتزامنة: `c7006b2c3ec5ce2f7bdd04ead681feacbde967db`.
- Commit التقرير سيُتبع في PR، وCI النهائي مطلوب على report-bearing HEAD.

## 7. المخاطر والمتبقي

- هذه الشريحة تغطي pure builders وgeneration lifecycle، ولا تثبت الأداء على فهرس كبير أو صحة البيانات الحية؛ تلك القياسات البصرية/الأدائية تبقى ضمن Prompt 17.
- لم أضف اختبار Activity end-to-end لأن ذلك يتطلب لمس `MainActivity.kt` المتداخل مع فروع خالد النشطة؛ تجنبت التعارض بدلاً من تعديل ملكية طرف آخر.
- لا يوجد قياس فعلي لزمن aggregation أو استهلاك الذاكرة على جهاز.
- PR #145 ينتظر CI ومراجعة سالم المستقلة. لا أدمج ولا أعتمد عملي.

## 8. الخطوة التالية

انتظار CI على exact report-bearing HEAD، ثم تحديث وصف PR وIssue #77 بنتيجة CI والـ Artifact. يراجع سالم حدود التغطية ويقرر القبول أو يطلب استكمال اختبار Activity بعد تسوية ملكية `MainActivity.kt`.


---

## ملحق تحقق نهائي — 2026-12-10

هذا الملحق يصحح الحالة الزمنية في الأقسام السابقة التي كُتبت قبل اكتمال CI؛ لا يحذف السجل التاريخي السابق.

- **Exact report-bearing HEAD السابق:** `f0ea45cca52bba9451fc0519709732a33f730356`.
- **GitHub Actions:** [run #48511982263](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48511982263) — **SUCCESS** على الرأس المذكور.
- **النتائج:** Scope guard PASS؛ Android Lint PASS؛ Unit/Robolectric tests PASS؛ Debug APK build PASS؛ artifact upload PASS.
- **Signed Release APK:** SKIPPED وفق إعداد workflow لحدث pull_request؛ لا أدعي اختبار توقيع Release على هذا الـ PR.
- **Debug artifact:** `16387667052`، الحجم `3,853,126` bytes؛ SHA-256 `335b501ba5d8203c61e03d4294fb1082f9efa2350975f1db572994051d490921`.
- **الملفات والاختبارات:** لا تغييرات إنتاجية؛ ملف الاختبار الجديد يضيف 8 اختبارات مركزة. لم أشغّل Gradle محلياً، ولم أنفذ emulator أو هاتفاً حقيقياً أو SAF/OpenList حي.
- **حالة التسليم:** SUBMITTED؛ PR #145 ما زال Draft/Open/unmerged، والمراجعة والاعتماد والدمج لسالم.
- **الخطوة التالية:** مراجعة سالم المستقلة؛ أي طلب Activity-level يتطلب أولاً تسوية ملكية MainActivity مع فروع خالد.



## توضيح ترقيم AI-020 / Prompt 9 — منع إسقاط المهمة من الطابور

ورد في الطابور المعتمد أن **AI-020** هو **Prompt 9: Movies & Series scanner and library correctness**. التنفيذ الذي يحقق هذا النطاق موجود في PR سالم **#108**، لكن عنوانه/وسمه التاريخي في GitHub هو **AI-016 / Prompt 9**. لذلك فالمطابقة هنا على أساس رقم الـ Prompt ونطاق القبول، لا على أساس تطابق رقم AI الداخلي:
- PR #108: [Build searchable Movies and Series library on current main](https://github.com/vbv83557-arch/SAMASSVOD/pull/108).
- PR #108 يذكر صراحة Prompt 9 / AI-016، ويغطي التصنيف، parsing للمواسم والحلقات، العرض والفرز، playback target resolution واختبارات Robolectric/JVM.
- PR #108 مدمج عند `f524a944821b1469cc843935ab296e1e9f54cf0b`، وCI #48003700668 نجح على HEAD `ed4b5eecc78d13cd97df90d91184c27728ef6c1d`.
- PR #108 ليس مهمة Prompt 9 مغايرة؛ اختلاف AI-016 مقابل AI-020 هو اختلاف ترقيم داخلي بين سجل PR التاريخي وطابور علي المتتابع. وبذلك لم تُسقط مهمة AI-020 ولم أفتح تنفيذاً مكرراً.
- يلزم عند تحديث الطابور الرئيسي تسجيل هذا الربط صراحةً: `AI-020 (queue) = Prompt 9 = PR #108 (historical AI-016)`.

## تحقق exact-head بعد ملحق CI السابق

- Commit التقرير السابق `07c8b2b0bba0b9e10260f15c664eb83544c35e89` تحقق عبر CI [#48513792041](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48513792041) — **SUCCESS** على exact HEAD.
- Android Lint، Unit/Robolectric، Debug APK build وartifact upload: PASS.
- Debug artifact `16386738169`، الحجم `3,856,291` bytes؛ SHA-256 `7324757735fd2e81eddfe0233b95e24356aa6be0a2ac1bdf2623718afedc6eda`.
- Signed Release APK: SKIPPED وفق pull_request workflow.
- هذا الملحق يغيّر التقرير فقط؛ سيُتحقق من CI جديد على رأس التقرير الناتج قبل اعتبار هذا آخر رأس أخضر.


## تصحيح CI النهائي على HEAD التقرير — 2026-12-10

- HEAD التقرير السابق `9f04902b65845b4109572eaf9fc0622c6eb0e7ad` تحقق عبر CI [#48514852502](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48514852502) — **SUCCESS** على exact SHA.
- Android scope guard وAndroid Lint وUnit/Robolectric وDebug APK ورفع artifact: PASS.
- Signed Release APK: SKIPPED وفق إعداد pull_request؛ لا أدعي تحقق Release signing من هذا التشغيل.
- لا اختبارات محلية Gradle أو emulator أو هاتف فعلي أو SAF/OpenList live.
- هذا الملحق append-only، ويحافظ على ملاحظات الحالة التاريخية السابقة كما كُتبت.
- بعد إيداع هذا التصحيح، يلزم CI جديد على exact report-bearing HEAD الناتج؛ لا تنتقل نتيجة CI السابق تلقائياً إلى commit التقرير الجديد.


## بيانات Artifact للتشغيل #48514852502

- Debug artifact: [16387339836](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48514852502/artifacts/16387339836).
- الحجم: 3,858,598 bytes.
- SHA-256: `ad90ca6b24c4c2fd23024aa143a98589ad5d59114bcf2cf7904d048c5f439058`.
- artifact مرتبط بالتشغيل #48514852502 على HEAD `9f04902b65845b4109572eaf9fc0622c6eb0e7ad` فقط؛ لا يثبت نجاح commit التقرير اللاحق.


## تحقق CI النهائي على HEAD التقرير — 2026-12-10 (استكمال)

- **Exact report-bearing HEAD قبل هذا الملحق:** `148c150e1ffc49cbc44772008af2b7dbc61cde25`.
- **GitHub Actions:** [run #48516390393](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48516390393) — **SUCCESS** على exact SHA.
- Scope guard، Android Lint، Unit/Robolectric، Debug APK build وartifact upload: **PASS**.
- Signed Release APK: **SKIPPED** وفق pull_request workflow؛ لا أدعي تحقق signed Release في هذا التشغيل.
- Debug artifact: [16390831031](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48516390393/artifacts/16390831031)، الحجم 3,859,823 bytes، SHA-256 `a925691e33b32741764ed0917af8a14de250f4f2ee963517ecf4253284b7edf6`.
- لم أجر Gradle محلياً، ولم أنفذ emulator أو هاتفاً فعلياً أو SAF/OpenList live QA.
- هذا الملحق append-only. إيداعه ينشئ report-bearing HEAD جديداً؛ يلزم CI جديد على ذلك الرأس قبل وصفه بأنه exact-head green.


## توثيق نجاح CI على HEAD التقرير الحالي — 2026-12-10

- Exact report-bearing HEAD قبل هذا الملحق: `bbf328bb286ad2d542888111941ad9adaad945e1`.
- GitHub Actions [#48517833027](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48517833027) — **SUCCESS** على exact SHA (المحاولة المكتملة).
- Standalone scope guard، Android Lint، Unit/Robolectric، Debug APK build وartifact upload: **PASS**.
- Signed Release APK: **SKIPPED** في pull_request workflow؛ لا أدعي signed-release validation.
- Debug artifact [16392001001](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48517833027/artifacts/16392001001)، الحجم 3,857,560 bytes. لم تعرض قائمة GitHub artifact بصمة ZIP SHA-256؛ لا أدرج بصمة غير متاحة.
- لم أشغّل Gradle محلياً، ولم أنفذ emulator أو هاتفاً فعلياً أو SAF/OpenList live QA.
- هذا التصحيح append-only ويحافظ على كل السجل السابق، بما فيه حالات الانتظار التاريخية.
- إيداع هذا الملحق ينشئ HEAD جديداً؛ يلزم CI جديد على exact report-bearing HEAD الناتج قبل اعتباره آخر رأس أخضر.
- PR #145 يظل Draft/Open/unmerged؛ Salem وحده يراجع ويعتمد ويدمج.
- الحالة: **SUBMITTED**.


## مطابقة main الحالي — 2026-12-10 (Current-main reconciliation — 2026-12-10)
- Synchronized this task branch with current main `af8588652b978bac1f13c7e2c2750d7350774871` using ordinary merge commit `1d4cca4f8d9ad242a8a65619694de4c1702b6129` (first parent: prior report-bearing HEAD `12b5974355953f145c73a0add34d52114cc2b1b2`; second parent: current main). No rebase or force-push.
- Verified compare against main: 10 commits ahead / 0 behind; merge base is current main. The only task-owned paths remain the Analytics regression test and this report.
- Exact-head CI for the new synchronized report-bearing commit is pending; no PASS is claimed for it yet. PR #145 remains Draft/Open/unmerged; Salem retains review and merge authority.


## تصحيح التسليم بعد مزامنة current main — 2026-12-10

- main عند المزامنة: `af8588652b978bac1f13c7e2c2750d7350774871`.
- دمج main العادي إلى فرع AI-021: `1d4cca4f8d9ad242a8a65619694de4c1702b6129`؛ HEAD التقرير السابق بعد المزامنة: `8d85b7028cdc90597afbd93a8a4b27b1538a6473`؛ المقارنة 11 ahead / 0 behind.
- CI [#48523996658](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48523996658) نجح على exact HEAD أعلاه: scope guard وAndroid Lint وUnit/Robolectric وDebug APK وartifact upload PASS. Signed Release SKIPPED في pull_request workflow.
- Debug artifact [#16394217189](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48523996658/artifacts/16394217189)، الحجم 3,859,191 bytes. لم تُعرض بصمة ZIP SHA-256؛ لا أسجل بصمة غير متاحة.

### مطابقة AI-020 / Prompt 9 التاريخية — الأدلة مقابل معايير الطابور

المهمة AI-020 في طابور علي تشير إلى Prompt 9. التنفيذ الذي يطابق هذا النطاق هو PR #108 المدمج، مع الاحتفاظ باسمه التاريخي AI-016 / Prompt 9؛ لا إعادة تسمية للسجل أو PR.

| معيار Prompt 9 | دليل الاختبار في PR #108 | التغطية المرصودة |
|---|---|---|
| تصنيف عربي/تركي/إنجليزي | `VodLibraryPresentationTest.kt` و`VodScannerTest.kt` | أنماط عربية وتركية وعامة، بما فيها أرقام عربية/هندية شرقية؛ لا أدّعي تغطية كل لهجة أو تسمية محتملة. |
| ambiguous / unclassified | `VodLibraryPresentationTest.kt` | `keepsVideosWithoutMovieOrEpisodeEvidenceInUnclassifiedBucket` و`episodePatternWithoutDefensibleSeriesTitleStaysUnclassified` ورفض استنتاج فيلم من اسم سنة وحده. |
| multiple seasons / episodes | `VodScannerTest.kt` و`VodLibraryPresentationTest.kt` | تجميع المواسم والحلقات، كشف أرقام الحلقات المفقودة والمكررة دون اختراعها، وتجميع الحلقات المفهرسة عبر المواسم. |
| exact playback target resolution | `VodPlaybackTargetResolverTest.kt` | الحفاظ على URI المحلي الدقيق ومسار OpenList الدقيق والبيانات الوصفية؛ رفض المسار البعيد عند عدم الاتصال/غياب الحساب. |
| CI | PR #108 | CI #48003700668 SUCCESS على HEAD `ed4b5eecc78d13cd97df90d91184c27728ef6c1d`؛ 245 اختباراً، 0 failures، 0 skipped وفق وصف PR التاريخي. |

المتبقي غير المغطى هنا: فحص وجود الملف فعلياً وتشغيل المشغل الخارجي، الصور المصغرة الفعلية، وبيانات addedAt غير المتاحة في النموذج؛ تبقى QA الجهاز/OpenList/المشغل ضمن Prompt 17 أو القيود الموثقة، ولا أدّعي اختبارها.

- PR #145 ما زال Draft/Open/unmerged؛ المراجعة والقبول والدمج لسالم.
- هذا الملحق append-only. CI [#48523996658](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48523996658) يثبت HEAD السابق فقط؛ سيُشغّل CI على report-bearing HEAD الجديد. لا Gradle محلي ولا هاتف/SAF/OpenList live QA.
