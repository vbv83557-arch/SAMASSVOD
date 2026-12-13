# خطة إغلاق Prompts 0–16 قبل Prompt 17

**تاريخ التحديث:** 2026-12-08  
**المستودع:** [vbv83557-arch/SAMASSVOD](https://github.com/vbv83557-arch/SAMASSVOD)  
**main المرجعي:** `37cc5d06b3c53fda67fa376aaf438b93b57763ed`  
**المالك التنفيذي الحالي:** سالم  
**قناة الحالة:** [Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77)

## 1. قرار الاختبارات الواقعية

لا يبدأ Prompt 17 الآن. Android Instrumentation/Emulator والهاتف الحقيقي وSAF الفعلي وOpenList الحي واختبار المشغل الخارجي وRelease signing/install QA كلها `DEFERRED / NOT_RUN` حتى المرحلة النهائية مباشرة قبل Prompt 17. لا تعتبر Unit/Robolectric أو Debug APK دليلاً على هذه الاختبارات.

## 2. الطلبات الحالية

| PR | النطاق | الدليل الحالي | الخطوة التالية |
|---:|---|---|---|
| #99 | Dashboard/More UI tests | CI #610 SUCCESS؛ 239 tests، 9/9 DashboardMoreUiTest | مراجعة test-only diff |
| #105 | SideDrawer RTL/LTR | CI #607 SUCCESS؛ direct view RTL/LTR test | مراجعة production fix مع #109 |
| #91 | Favorites/Recent DB tests | CI #602 SUCCESS؛ 238 tests، 8/8 DB | مراجعة DB coverage |
| #107 | Favorites/Recent UI tests | CI #598 SUCCESS؛ 242 tests | مراجعة UI acceptance |
| #108 | Movies/Series | CI #601 SUCCESS؛ 245 tests | مراجعة التصنيف والتشغيل والحدود |
| #109 | Help Center + supportsRtl | CI #603 SUCCESS | مراجعة المحتوى والتنقل وManifest |
| #110 | File Manager cancellation/pagination | CI #605 SUCCESS | مراجعة epochs/cancellation/page gate |
| #111 | Settings | CI #613 قيد التنفيذ على HEAD `05b023262a4beff4252519fdc8748bd7257a3c8a` | إغلاق CI وإصلاح أي فشل |
| #112 | File Manager presentation edge tests | CI #611 قيد التنفيذ | مراجعة الحدود والرسائل واختبارات 401/403 |
| #113 | تحديث الوثائق والحالة | CI #612 قيد التنفيذ | مراجعة الاتساق مع الأدلة |

كل PR أعلاه مفتوح وغير مدمج عند تاريخ إعداد هذه الخطة. لا تعدّ PR مفتوحاً إنجازاً مدمجاً.

## 3. الطلبات القديمة المستبدلة

- #80 Settings القديم يستبدله #111 المبني على current main.
- #86 File Manager القديم يستبدله #110.
- #92 Help Center القديم يستبدله #109.
- #94 Movies/Series القديم يستبدله #108.
- #98 Favorites/Recent UI القديم يستبدله #107.
- #101 SideDrawer المكرر يستبدله #105.
- #71 و#83 توثيق تاريخي متقادم يستبدله #113 بعد نجاح CI والمراجعة.

## 4. ترتيب الإغلاق

1. إنهاء CI الحالي على #99 و#105 و#111 و#112 و#113، وتوثيق exact HEAD لكل نتيجة.
2. مراجعة كل diff على حدة، مع مراجعة مستقلة لطبقات DB/UI وعدم دمج PRs المتداخلة معاً دون ترتيب واضح.
3. إغلاق الطلبات القديمة فقط عندما يكون البديل الحديث موجوداً وCI أخضر، مع تعليق يشرح سبب الاستبدال.
4. مطابقة كل معيار في Prompts 0–16 مع ملف/اختبار/CI أو دليل جهاز، وتسجيل ما هو IMPLEMENTED / PARTIAL / BLOCKED / DEFERRED.
5. تحديث سجل المشاكل وخارطة الطريق وتقرير المطابقة النهائي على أحدث main.
6. بعد إغلاق Prompts 0–16، تنفيذ Prompt 17: Emulator Instrumentation، هاتف فعلي، SAF، OpenList حي، المشغل الخارجي، Release موقّع، اختبار التثبيت والتحديث فوق نسخة سابقة، وفحص package/version/signature.

## 5. قواعد التنفيذ

- سالم يتولى التنفيذ والمراجعة المباشرة؛ لا تنتظر تسليمات من منفذ آخر.
- لا تعديل مباشر على main، ولا دمج قبل مراجعة diff وCI أخضر على exact HEAD.
- لا تغيّر package/applicationId أو مفاتيح التوقيع أو schema أو OpenList contract دون ضرورة واختبارات.
- لا تستخدم أسرار أو بيانات اعتماد حقيقية في تقارير CI أو screenshots.
- لا تُسجل PASS لأي اختبار لم يُنفذ فعلياً.

**الحالة:** العمل البرمجي/الآلي قيد الإغلاق. Prompt 17 مؤجل.


---

## 6. تحديث الحالة بعد نقل الملكية ودمج PR #126 — 2026-12-09

هذه الإضافة هي المرجع التشغيلي الحالي؛ الأقسام السابقة تحفظ لقطة تاريخية بتاريخ 2026-12-08 ولا تعكس حالة PRs الحالية.

### حالة main وCI

- آخر commit على `main`: `87abeadfe35472e189c89063164918445b4e5706` (دمج توثيق PR #126).
- PR #126 دمج بعد نجاح CI [48284585936](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48284585936) على exact head `519dfc222f098b41a09bb33f6663209c25c48d87`؛ شمل Android Lint وUnit/Robolectric وDebug APK/artifact upload. Signed Release skipped لأن الحدث pull_request.
- لم يظهر CI run على merge commit نفسه عند إعداد هذا التحديث؛ لا نسجل CI main بعد الدمج PASS دون run مستقل.

### بوابات AI-018 وAI-019

| المهمة | الحالة الحالية | الدليل / المطلوب |
|---|---|---|
| AI-018 / Prompt 6 / PR #124 | UNDER_PRIMARY_REVIEW — لا دمج بعد | HEAD `5a3176f891d877d41b329ded2714f867024cbff9`؛ CI [48278297997](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48278297997) SUCCESS على exact HEAD. الكود اجتاز مراجعة سالم للـ iterative SAF traversal وcombined-state والـ atomic writer وScheduledBackupService. المطلوب تحديث تقرير علي بنتيجة CI/artifact ثم CI جديد على exact report-bearing HEAD. |
| AI-019 / Prompt 8 / PR #127 | PAUSED / CHANGES_REQUIRED | HEAD `01bff4c0b0d5b4296fa4e59916e68ba5b2067544`. لا commits جديدة قبل إعادة تفعيل سالم. findings: account metadata update مع حفظ token، rule IDs في Incremental restore، stale automation_rule_item_results، recent_files label/kind، insert failure handling، appVersion/compatibility، encryption/password tests، وrollback بعد settings apply. إصلاح baseline atomic writer موجود في AI-018 وسيأتي عبر دمجه. |

### PRs التي تنتظر التسوية بعد إغلاق AI-018

- **#91 — AI-009 Favorites/Recent:** HEAD `00094e9c2d087d762efbc73c6b4f3fd96e328513`، base `37cc5d06b3c53fda67fa376aaf438b93b57763ed`؛ 8 commits ahead / 9 behind current main عند آخر compare. CI السابق [48015001850](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48015001850) FAILURE على HEAD قديم. الاختبار فريد وغير موجود في main. بعد AI-018: دمج main إلى الفرع دون force-push/rebase/cherry-pick، ثم CI جديد ومراجعة exact HEAD.
- **#99 — AI-011 Dashboard/More:** HEAD `8e7814a16245537dc8d5c1de7515b813704040b9`، base `37cc5d06b3c53fda67fa376aaf438b93b57763ed`؛ 20 ahead / 9 behind current main. CI السابق [48014995198](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48014995198) FAILURE على HEAD قديم. الاختبارات التسعة فريدة. بعد AI-018: دمج main إلى الفرع دون force-push/rebase/cherry-pick، نقل التقرير من المسار التاريخي `docs/ai-reports/secondary-chatgpt/` إلى `docs/ai-reports/ali/` مع حفظ المحتوى، ثم CI جديد ومراجعة.
- **#122:** يبقى مفتوحاً حتى إتمام مقارنة المحتوى الفريد بعد دمج #126؛ لا حذف لفرعه أو سجله.
- **#113 و#83:** يحتويان هذه الخطة ومقاطع حالة تاريخية. هذا الملف حُفظ الآن في main عبر PR سالم مستقل؛ لا تغلقهما قبل مقارنة بقية الملفات والتأكد من عدم فقد محتوى فريد.
- **#71:** لا يغلق قبل إكمال مقارنة الوثائق وحفظ أي محتوى فريد.

### شروط بدء Prompt 17

لا يبدأ Prompt 17 حتى إغلاق Prompts 0–16 بمراجعة مستقلة لكل PR وCI على exact HEAD، مع توثيق العناصر غير القابلة للاختبار آلياً. يظل Android Instrumentation/Emulator والهاتف الحقيقي وSAF provider الفعلي وOpenList live والمشغل الخارجي وترقية APK فوق نسخة مثبتة `DEFERRED / NOT_RUN` حتى المرحلة النهائية، ولا تُحوّل إلى PASS بناءً على CI أو Robolectric.

### قاعدة حفظ الوثائق

هذه الخطة كانت موجودة في PR #113 وPR #83 ولم تكن ضمن PR #126 المدمج؛ لذلك نُقلت كملف مستقل دون إسقاط محتواها التاريخي. لا يُغلق #113 أو #83 لمجرد وجود هذا الملف؛ يجب مقارنة بقية التغييرات والاحتفاظ بكل سجل أو معلومة فريدة.


---

## Status update — 2026-12-10

- PR #142 merged the Salem report archive link; current main is 9f9d9814ebe724eaa01df1dfc320c6437568d034 and post-merge CI #48507248753 is pending.
- Prompt 0 / KH-003 and Prompt 7 / KH-004 remain CHANGES_REQUIRED pending their specific test/report fixes and exact-head CI.
- Prompt 14 / AI-027 database tests have passed code review and CI #48506354204, but final acceptance awaits correction of stale report status and a new exact-head CI. AI-028 UI tests remain CHANGES_REQUIRED.
- Prompt 17 remains NOT STARTED. Real-device, live SAF, live OpenList, installation/update, signing verification on device, and data-preservation QA must remain NOT_RUN until performed with evidence.


## Latest status evidence — 2026-12-10

- Main post-PR-142 CI #48507248753 SUCCESS on 9f9d9814ebe724eaa01df1dfc320c6437568d034.
- AI-027 / PR #91 report correction HEAD 1c574766e781a303dd864ce5bd367a1ff76a607a; CI #48508201743 SUCCESS. Branch 22 ahead / 2 behind main; merge main and rerun CI before acceptance.
- KH-004 / PR #137 report-bearing HEAD 7263acbde8250a822701f7b2d1d08fb602783762; CI #48508293946 SUCCESS. Branch 11 ahead / 2 behind main; merge main and rerun CI before acceptance.
- AI-028 / PR #99 and KH-003 / PR #136 remain CHANGES_REQUIRED.
- Prompt 17 remains NOT STARTED; physical device, SAF provider, OpenList live, install/update and data-preservation QA remain NOT_RUN.


---

## أحدث تصحيح موحد للحالة — 2026-12-10 (بعد CI الساعة 09:44 UTC)

- main ثابت عند `9f9d9814ebe724eaa01df1dfc320c6437568d034`؛ CI main بعد PR #142 رقم #48507248753 SUCCESS.
- **PR #143 (توثيق سالم):** أحدث HEAD `0c362ac465ec403c1b14d0c7465a94ffbafe00df`، 14 ملفاً، 67 ahead / 0 behind، 0 deletions. CI #48516914490 SUCCESS على exact HEAD؛ Artifact #16391244718. المراجعة الحالية لا تسمح بالدمج قبل فحص كامل diff وتأكيد أن جميع الوثائق المرجعية متزامنة.
- **AI-021 / PR #145:** HEAD `148c150e1ffc49cbc44772008af2b7dbc61cde25`؛ CI #48516390393 SUCCESS، Artifact #16390831031 (3,859,823 bytes). الكود/الاختبارات مقبولة مبدئياً؛ التقرير ووصف PR يحتاجان ملحق exact-run/artifact ثم CI جديد على report-bearing HEAD.
- **AI-027 / PR #91:** HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`؛ CI #48509430396 SUCCESS؛ التقرير يحتاج تصحيحاً append-only وCI على الرأس الناتج.
- **AI-028 / PR #99:** HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`؛ CI #48509437529 SUCCESS؛ CHANGES_REQUIRED حتى اختبار Activity recreation أو تبرير تقني موثق، ثم تحديث التقرير/PR وCI.
- **AI-019 report correction / PR #144:** HEAD `d2168872d46fc03348855951d3a8065e1a2047df`؛ CI #48511023694 SUCCESS؛ تقرير AI-019 يحتاج تسجيل هذا التشغيل بدلاً من الاكتفاء بالتشغيل السابق، ثم CI على آخر HEAD.
- **KH-004 / PR #137:** HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`؛ CI #48510909204 SUCCESS؛ الكود اجتاز مراجعة سالم، لكن التقرير يحتاج ملحقاً exact-head/run/artifact وCI جديداً.
- **KH-003 / PR #136:** HEAD `3c322355dd76124e4d2a9dab84a6a9917edda8da`؛ CI #48517155836 IN_PROGRESS. الكود يعالج query/filter وIME و14dp؛ التقرير الحالي حذف محتوى تاريخياً ويذكر SHA أقدم، لذلك طُلب استعادة التاريخ وإضافة تصحيح append-only، وتحديث PR body ثم CI جديد.
- Prompt 17 NOT STARTED؛ هاتف حقيقي وSAF provider وOpenList live والترقية/الاستعادة الواقعية ومشغل خارجي NOT_RUN/DEFERRED.
- لا يوجد قبول أو دمج لأي PR برمجي من هذا التحديث. سالم وحده يقرر القبول والدمج النهائي.


---

## تصحيح مرجع Artifact لتشغيل توثيق سالم — 2026-12-10

[VERIFIED] CI #48516914490 SUCCESS على exact HEAD `0c362ac465ec403c1b14d0c7465a94ffbafe00df`: Android scope guard وLint وUnit/Robolectric وDebug APK ورفع artifact PASS؛ Signed Release SKIPPED لحدث pull_request.
- Artifact الصحيح: #16391466868، الاسم `samavod-debug-58e6188961d991ec43b59a6a1afd5cdead8c8739`، الحجم 3,854,777 bytes.
- أي رقم Artifact مختلف في ملحق سابق كان غير صحيح؛ هذا التصحيح هو المرجع المعتمد ويحافظ على السجل التاريخي.
- هذا الملحق يغير التقرير؛ يلزم CI جديد على exact report-bearing HEAD الناتج قبل الدمج.

## تحديث الحالة بعد دمج KH-004 — 2026-12-10

- main = af8588652b978bac1f13c7e2c2750d7350774871؛ main CI #48521640724 SUCCESS مع Lint وUnit/Robolectric وDebug APK وSigned Release APK.
- KH-004 / PR #137: ACCEPTED/MERGED، merge SHA af8588652b978bac1f13c7e2c2750d7350774871. Debug artifact #16391998792، Release artifact #16392361648.
- KH-003 / PR #136: HEAD 8fa5d7a9dce77957d76e415ed5091c603faac568؛ CI #48519779227 SUCCESS؛ artifact #16390799479. المراجعة البرمجية إيجابية مبدئياً، لكن الفرع يحتاج دمج main الحالي ثم CI جديد وتحديث تقرير KH-003.
- KH-005 / PR #146: تحليل فقط، HEAD 7d3df41289bae18187e1689db1e31ee9264d8c1c؛ CI #48521623851 SUCCESS؛ artifact #16393421050. لا كود ولا تفويض لتعديل MainActivity.
- AI-021/#145: HEAD 12b5974355953f145c73a0add34d52114cc2b1b2؛ CI #48521120535 SUCCESS؛ artifact #16392965933.
- AI-027/#91: HEAD c1498de00f904e724986fc0d683385e6f3575a67؛ CI #48521133747 SUCCESS؛ artifact #16391701983.
- AI-028/#99: HEAD b234d71668f8548fe644a30780648f66f94beacd؛ CI #48521142286 SUCCESS؛ artifact #16393210586.
- فروع علي الثلاثة مبنية على main السابق وتحتاج مزامنة current main بدمج عادي ثم CI نهائي. لا قبول أو دمج قبل مراجعة سالم.
- Prompt 9 ما زال مفتوحاً: Grid والبحث/الفرز العام موجودة؛ thumbnail rendering وبحث/فرز تفاصيل المسلسل واختبارات التشغيل/الفشل ما زالت فجوات. لا يوجد addedAt في FileItem/RemoteEntry؛ التاريخ المعروض هو modified.
- Prompt 17 NOT STARTED؛ جهاز فعلي وSAF/OpenList live وتشغيل وسائط وترقية/استعادة APK NOT_RUN/DEFERRED.

## تصحيح الحالة بعد مزامنة فروع علي وفتح AI-022 — 2026-12-10

- main = af8588652b978bac1f13c7e2c2750d7350774871؛ main CI #48521640724 SUCCESS (Lint، Unit/Robolectric، Debug APK، Signed Release APK).
- KH-004/#137 ACCEPTED وMERGED عند af8588652b978bac1f13c7e2c2750d7350774871.
- AI-021/#145: synchronized HEAD 8d85b7028cdc90597afbd93a8a4b27b1538a6473، 11 ahead / 0 behind، CI #48523996658 SUCCESS، artifact #16394217189 (3,859,191 bytes).
- AI-027/#91: synchronized HEAD d55e854335b93755e9eb776e632c7956e55e42f6، 29 ahead / 0 behind، CI #48524007600 SUCCESS، artifact #16393917874 (3,857,636 bytes).
- AI-028/#99: synchronized HEAD f406360a513e39b92581ed8a7b77e29ca9fae5a9، 37 ahead / 0 behind، CI #48524017418 SUCCESS، artifact #16394042226 (3,873,586 bytes).
- AI-022/#147: HEAD 44bd7f8cc6337e01a5eea4446bc0862b26a20cd3، 4 ahead / 0 behind، CI #48524030568 SUCCESS، artifact #16394212570 (3,855,888 bytes). Test-only/report-only.
- تقارير علي الثلاثة AI-021/027/028 تحتاج ملحقاً يربط merge commit الحالي ونتيجة CI/artifact، ثم CI على exact report-bearing HEAD النهائي؛ لا تغييرات production مطلوبة حالياً. AI-022 يحتاج تحديث تقريره بنتيجة CI ثم CI على report-bearing HEAD.
- KH-003/#136 ما زال على HEAD 8fa5d7a9... المبني على main السابق؛ CI #48519779227 SUCCESS على الرأس القديم. يجب دمج main الحالي بدمج عادي وحفظ تغييري KH-004 وKH-003 في MainActivity، ثم تحديث التقرير وCI.
- KH-005/#146 تحليل Prompt 9 فقط، CI #48521623851 SUCCESS على HEAD 7d3df412... المبني على main السابق. يلزم تحديث التحليل على main بعد KH-004؛ لا كود ولا ملكية ملفات ممنوحة.
- PR #144 تقرير AI-019 بعد الدمج: CI #48511023694 SUCCESS على HEAD d2168872...، artifact #16387206167؛ يبقى Draft/Open للمراجعة.
- PR #143 توثيق سالم: HEAD f8d88ea6ffc715782c625f60f7df852e04f6edce، CI #48524156934 SUCCESS، artifact #16394272524 (3,858,991 bytes). هذا CI يخص الرأس السابق قبل ملحق AI-022 التالي؛ يلزم CI جديد على الرأس الناتج.
- AI-022 / PR #147 يملك حصرياً ملفي AccountComparisonIndexPolicyTest.kt وAccountComparisonOperationOwnershipTest.kt وتقرير AI-022. KH-009 لاحقاً يقتصر على فجوات UI/state في ملفات اختبار منفصلة، ولا يحرر الملفين أو يعيد هذه assertions.
- Prompt 9: Grid والبحث/الفرز العام موجودة؛ FileItem.thumbnail يُقرأ لكنه لا يُعرض؛ تفاصيل المسلسل بلا بحث/فرز داخلي؛ FileItem/RemoteEntry لا يحتويان addedAt والفرز الزمني يعتمد modified؛ اختبارات التشغيل الحي وفشل الاتصال غير مكتملة.
- Prompt 17 NOT STARTED؛ هاتف فعلي وSAF provider وOpenList live وتشغيل الوسائط والترقية/الاستعادة NOT_RUN/DEFERRED. لا دمج لأي PR من أعمال علي أو خالد في هذا التحديث.


## تحديث الخطة قبل Prompt 17 — 2026-12-10

تُستكمل Prompts 1–5 أولاً بالتوزيع KH-013..017 / AI-029..031 / SA-001..002 وبالترتيب العام P1 ثم P2 ثم P3 ثم P4 ثم P5. تستمر المهام التي بدأت KH-003/#136 وKH-005/#146 وAI-023/#149 حتى التسليم. لا تبدأ الطوابير القديمة غير المبدوءة KH-006..012 وAI-024..026.

Prompt 17 ليس مرحلة تطوير ميزات أو دمج كود جديد. هو QA/verification فقط: instrumentation/UI، هاتف فعلي، SAF/OpenList live، playback، install/upgrade، backup/restore/data preservation، signing/release artifacts. CI الآلي يظل مطلوباً في كل PR قبل ذلك. أي عيب يعاد إلى مالك المهمة الأصلية في PR مستقل.


## تحديث الحالة التنفيذية لبوابة Prompt 17 — 2026-12-12

- Prompts 0–5 ليست كلها مكتملة إنتاجياً؛ Prompt 0 مكتمل ضمن التأسيس والاختبارات الآلية، أما P1–P5 فتوجد شرائح منفذة ومقبولة/مدمجة وتسليمات مستقلة لا تزال تحت المراجعة.
- التسليمات المفتوحة المصرح بها: AI-032/#171، KH-014/#172، KH-015/#176، KH-016/#177، KH-017/#178، وتقارير سعود READ-ONLY #182/#183/#184.
- علي أعلن QUEUE_COMPLETE، وخالد أعلن QUEUE_COMPLETE. سعود مطالب بتحديث التقارير الثلاثة وأوصاف PR بنتائج exact-head CI الحالية ثم إعلان QUEUE_COMPLETE.
- لا دمج قبل إغلاق طوابير الثلاثة ومراجعة سالم المستقلة. PRs التنفيذية #179/#180/#181 محفوظة تاريخياً ولا تُدمج لأنها خارج التفويض READ-ONLY.
- Prompt 17 لم يبدأ: الجهاز الفعلي وSAF/OpenList live وplayback/install-upgrade/backup-restore/data-preservation NOT_RUN.


## حالة التحقق والتسليم — 2026-12-13

راجع [التسليم التشغيلي الموحد](STATUS_HANDOFF_2026-12-13_AR.md) لمراجع PR/CI الدقيقة. الدفعة ما زالت BATCH_MERGE_BLOCKED ولا يعني نجاح Android CI اكتمال Prompt أو قبول PR. لا تُعلن اختبارات جهاز/SAF/OpenList/playback/install-upgrade/restore؛ كلها NOT_RUN حتى Prompt 17.


## حالة التحقق والتسليم — 2026-12-13

راجع [التسليم التشغيلي الموحد](STATUS_HANDOFF_2026-12-13_AR.md) لمراجع PR/CI الدقيقة. الدفعة ما زالت BATCH_MERGE_BLOCKED ولا يعني نجاح Android CI اكتمال Prompt أو قبول PR. لا تُعلن اختبارات جهاز/SAF/OpenList/playback/install-upgrade/restore؛ كلها NOT_RUN حتى Prompt 17.
