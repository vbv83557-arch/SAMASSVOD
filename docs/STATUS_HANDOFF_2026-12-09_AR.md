# تقرير التسليم والحالة الحالية — SAMASSVOD

**التاريخ:** 2026-12-09  
**المستودع:** `vbv83557-arch/SAMASSVOD`  
**آخر main:** `6860614ff9e7e2fda201aa5d4310609c935e4375`  
**حالة CI main وقت إعداد هذه اللقطة:** SUCCESS — [run 48263147169](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48263147169)

> المستودع التشغيلي الحالي هو `vbv83557-arch/SAMASSVOD`، وقناة التنسيق هي [Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77). الروابط القديمة التي تشير إلى `SACM871/SAMASSVOD` محفوظة فقط لتوثيق أحداث تاريخية، ولا تستخدم للتكليفات أو الإجراءات الجديدة.

## 1. ما تم اعتماده ودمجه

### AI-017 — Prompt 2 (شريحة اختبارات presentation edge)
- PR #125 مدمج في main بالـ commit أعلاه.
- CI على exact PR HEAD [48262155170](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48262155170) نجح في Android Lint وUnit/Robolectric وDebug APK ورفع artifact.
- CI بعد الدمج [48263147169](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48263147169) نجح في Lint وUnit/Robolectric وDebug APK وSigned Release APK.
- يغطي: empty directory، حدود large-directory لأحجام 50/100/200، رسائل ar/en، والتمييز بين HTTP 401 و403.
- PR #120 أغلق superseded؛ الفرع القديم محفوظ.
- **الحد:** هذا لا يغلق Prompt 2 بالكامل.

## 2. المهمة التي تحتاج تصحيحاً

### AI-018 — Prompt 6 / PR #124
- الحالة: Draft/Open — CHANGES_REQUIRED.
- HEAD: `d155107697a0bda58c8204341ecb206c52a8eae5`.
- CI [48257988072](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48257988072): Android Lint نجح، لكن 309 tests completed و2 failed في AtomicBackupFileWriterTest (assertThrows عند السطرين 39 و66). Debug APK بُني ورُفع، لكن workflow فشل بسبب الاختبارات.
- المطلوب: إصلاح حقن فشل الكتابة، partial UI ar/en واختبار success/error/cancelled/partial، streaming SAF traversal، فشل promotion/rename، ScheduledBackupService integration، وفصل DB checkpoint tests عن remote scanner end-to-end.
- لا دمج قبل exact-head CI أخضر ومراجعة مستقلة للكود والبيانات.

## 3. طلبات السحب المفتوحة التي تحتاج متابعة

| PR | الحالة | الإجراء |
|---|---|---|
| #124 | AI-018 / CHANGES_REQUIRED | انتظار إصلاح علي وإعادة CI |
| #91 | AI-009 / base قديم | إعادة reconciliation وCI؛ DB tests لا تغلق UI |
| #99 | AI-011 / base قديم | إعادة reconciliation وCI ونقل التقرير إلى مسار ali |
| #122 | توثيق Draft / base e550 قديم | تحديثه على main الحالي |
| #113 | توثيق قديم | لا يدمج؛ superseded عند اعتماد تحديث موحد |
| #71 | توثيق قديم | لا يدمج؛ superseded عند اعتماد تحديث موحد |
| #83 | خطة قديمة | لا يدمج؛ superseded عند اعتماد تحديث موحد |

## 4. قواعد العمل الحالية

- تقارير علي القديمة والجديدة تحت `docs/ai-reports/ali/`; المسار `docs/ai-reports/secondary-chatgpt/` متوقف.
- تقارير سالم تحت `docs/ai-reports/salem/` فقط.
- لا تعديل على فروع علي من سالم؛ التنسيق عبر [Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77).
- لا حذف لفروع أو تقارير تاريخية؛ أغلق PR متقادماً فقط بعد دمج بديله وتوثيق سبب الإغلاق.
- لا تعتبر CI/Robolectric دليلاً على اختبار هاتف أو SAF أو OpenList حي.

## 5. ما لم يُنفذ

- Prompt 17 لم يبدأ.
- هاتف حقيقي، SAF provider حي، OpenList live، اختبار ترقية/استعادة على جهاز، وتحقق release install/update: DEFERRED / NOT_RUN.
- لا يوجد ادعاء بأن التطبيق اكتمل أو أن كل Prompts 0–16 مغلقة بالكامل.


## 6. أحدث ملحق حالة — 2026-12-09، 09:05 UTC

هذه اللقطة أحدث من بيانات AI-018 في القسم 2 أعلاه:

- main الحالي: 6860614ff9e7e2fda201aa5d4310609c935e4375؛ CI main 48263147169 SUCCESS.
- PR #124 / AI-018: HEAD 013744ac3a52dc4e021a04034f13963e9266d823 على base current main نفسه؛ Draft/Open، CHANGES_REQUIRED.
- تم في HEAD الجديد: BackupOutput injection seam، اختبارات partial write، اختبار failed promotion، وSAF cursor streaming/cancellation.
- CI 48266500079 cancelled أثناء Android Lint؛ Unit tests لم تبدأ. لا PASS ولا code failure.
- ما زال مطلوباً: ربط isPartial/unreadableCount بواجهة MainActivity بالعربية والإنجليزية؛ اختبار حالات success/error/cancelled/partial وerror مع unreadableCount؛ اختبار ScheduledBackupService لترتيب كتابة الملف/التحقق ثم تسجيل DB؛ تحديث تقرير علي؛ ثم CI أخضر على exact final HEAD.
- PR #119 مغلق وغير مدمج، فلا يوجد تعارض PR نشط يمنع MainActivity.
- PR #126 (هذا التوثيق) CI 48265242116 نجح في Lint وUnit/Robolectric وDebug APK ورفع artifact؛ Signed Release skipped. يجب إعادة CI بعد تحديث هذه اللقطة.
- PR #91 و#99 ما زالا على base 37cc5d06... وغير قابلين للدمج حالياً؛ يلزم reconciliation على current main.



## 7. أحدث مراجعة مستقلة — 2026-12-09

**main:** `6860614ff9e7e2fda201aa5d4310609c935e4375`; CI main [48263147169](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48263147169) SUCCESS.

| PR | HEAD | CI على HEAD | قرار سالم |
|---|---|---|---|
| #124 / AI-018 | `4a5c71b6fdf2d14dbe1f2b8ae33e2b93d63b74c3` | [48269240991](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48269240991) SUCCESS | CHANGES_REQUIRED: combined-state test وSAF cursor nesting |
| #127 / AI-019 | `01bff4c0b0d5b4296fa4e59916e68ba5b2067544` | [48275336202](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48275336202) SUCCESS | CHANGES_REQUIRED: unchecked restore inserts وfault injection وrollback settings/baseline |
| #126 / docs | `e2d9034e09b2a92834f200949761216761bf2df6` قبل هذا التحديث | [48267550388](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48267550388) SUCCESS على HEAD القديم فقط | يحتاج CI جديد بعد تحديث هذا الفرع |

### ملاحظات المراجعة

- في #124، اختبار Presenter الحالي يغطي الحالات منفصلة فقط؛ لا يوجد اختبار يجمع cancellation + traversal error + unreadableCount. كما أن `ScanEngine.walk()` يستدعي walk للابن داخل callback قبل إغلاق Cursor الأب. المطلوب traversal iterative/غير متداخل مع اختبار depth/cancellation.
- في #127، `insertOrThrow` أضيف لبعض الإدخالات، لكن `insertWithOnConflict` ما زال مستخدماً دون التحقق من نتيجة الكتابة في عدة جداول ضمن Full/Incremental restore. يجب عدم إسقاط صفوف بصمت، مع الحفاظ على سياسة التعارض المتوقعة. اختبارات rollback الحالية لا تثبت settings وincremental baseline.
- #91/#99 لا تزال فروعها على base قديم؛ لا إغلاق أو حذف. PRs التوثيق القديمة #122/#113/#83/#71 تبقى محفوظة حتى نقل المحتوى الفريد.
- Prompt 17 لم يبدأ؛ لا يوجد اختبار جهاز حقيقي أو SAF provider حي أو OpenList live ضمن هذه الجولة.

### الخطوة التالية

1. علي يصلح AI-018 على فرعه الحالي ويقدم الاختبارات وCI على exact final HEAD.
2. بعد إغلاق AI-018 يعاد تفعيل AI-019 لمعالجة بقية مسارات restore واختبارات rollback.
3. سالم يعيد مراجعة diff وCI مستقلاً قبل أي اعتماد أو دمج.



## 8. تحديث متابعة AI-018 — 2026-12-09

- PR #124 HEAD `5a3176f891d877d41b329ded2714f867024cbff9`؛ CI [48278297997](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48278297997) SUCCESS على exact HEAD، Artifact ID `16269384443`.
- تمت مراجعة الكود: iterative SAF traversal، اختبار 1,200 مستوى/cancellation، combined-state presenter بالعربية والإنجليزية، atomic backup failure/promotion، وScheduledBackupService ordering.
- **قرار سالم:** الملاحظات البرمجية السابقة اجتازت المراجعة؛ لا يزال تحديث تقرير AI-018 ثم CI جديد على exact report-bearing HEAD شرطاً قبل ACCEPTED/merge.
- AI-019/#127 لا يزال CHANGES_REQUIRED/PAUSED حتى إغلاق AI-018؛ لا تزال restore insert paths وrollback settings/baseline غير مكتملة.
- PR #126 هذا الفرع التوثيقي يحتاج CI جديداً على أحدث HEAD بعد الإضافات الحالية.



## 9. تحديث متابعة التنفيذ — 2026-12-09 (آخر تحقق)

- **main/base المؤكد:** `6860614ff9e7e2fda201aa5d4310609c935e4375`.
- **AI-018/#124:** HEAD `5a3176f891d877d41b329ded2714f867024cbff9`; CI `48278297997` SUCCESS على exact HEAD. مراجعة سالم للكود/الاختبارات اجتازت ملاحظات traversal وcombined-state وatomic backup/scheduled backup. بقي تحديث تقرير علي بالـ CI/artifact ثم CI جديد على exact report-bearing HEAD. لا يزال UNDER_PRIMARY_REVIEW.
- **AI-019/#127:** HEAD `01bff4c0b0d5b4296fa4e59916e68ba5b2067544`، PAUSED / CHANGES_REQUIRED. findings: account metadata replacement مع حفظ token، incremental stale rule-item results، rollback settings/baseline بعد تطبيق الإعدادات، وبقية insert error paths.
- **Docs/#126:** HEAD `d38281b28053a0b2429c2c844ac1eb4762363a9c`; CI `48283579735` IN_PROGRESS في آخر فحص. لا دمج قبل اكتماله ومراجعة الوثائق.
- **#91/#99** مفتوحان وفريدان؛ ينتظران تسوية base/CI بعد إغلاق AI-018.
- لم يحدث اختبار جهاز أو SAF حي أو OpenList حي في هذه الجولة.



## 10. أحدث نقطة تسليم — 2026-12-09

- main = `7912ac24c87f084a723353a4fd11c0f4c5e85a50`.
- PR #126 و#128 مدمجان. CI #126 [48284585936](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48284585936) وCI #128 [48286882357](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48286882357) نجحا على exact PR HEAD لكل منهما. لا يوجد CI مستقل ظاهر على merge commit main.
- AI-018/#124: HEAD `5a3176f...`; CI #48278297997 SUCCESS؛ مراجعة الكود ناجحة مبدئياً، ينتظر تحديث تقرير علي ثم CI على exact report-bearing HEAD قبل ACCEPTED.
- AI-019/#127: PAUSED / CHANGES_REQUIRED. تفاصيل findings في Issue #77 وPR #127؛ لا commits حتى إعادة تفعيل سالم.
- #91/#99: فروع فريدة لكنها 9 commits behind main وCI السابق فشل؛ تسوية بعد AI-018.
- #122/#113/#83/#71: محفوظة ومفتوحة حتى مقارنة المحتوى التاريخي؛ تم حفظ خطة #113 وأرشيف #83 في main.
- لا ادعاء باختبار هاتف أو SAF حي أو OpenList حي.

## Handoff update after AI-018 merge — 2026-12-09

- Current main: `69452b7cb7910d7f64a606de5212f37616b71c10`; CI [48300036401](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48300036401) SUCCESS with Lint, Unit/Robolectric, Debug and signed Release artifacts.
- AI-018 / PR #124 ACCEPTED and merged. Exact report-bearing PR HEAD `b23b014d110c5b220b1ccb02c39f741a449529f1`; CI [48298139712](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48298139712) SUCCESS.
- AI-019 / PR #127 is ACTIVE / CHANGES_REQUIRED. Ali must merge current main into the existing branch without rebase/force-push, then address the full findings recorded in Issue #77.
- Prompt 6 and Prompt 8 remain PARTIAL until their remaining code/spec and live QA gates are satisfied. Prompt 17 has NOT STARTED.
- No real-device, live SAF-provider, or live OpenList test is claimed.


---

## الحالة التشغيلية المعتمدة — 2026-12-09، بعد دمج AI-019

- **main:** `6dfe80a596744859dbf2abd08cd03e43a439f9fd`، وهو merge commit لـ AI-019 / PR #127. CI main [#48350627529](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48350627529) SUCCESS: Android Lint وUnit/Robolectric وDebug APK وSigned Release APK ورفع artifacts.
- **AI-019 / PR #127:** ACCEPTED ومُدمج؛ merge commit أعلاه. آخر branch HEAD قبل الدمج `5f3dbfca04080ec4096c624cd0c9d80a18d872bd`. لا توجد مهام AI-019 مفتوحة.
- **AI-027 / PR #91:** تكليف علي الجديد لإكمال/تثبيت شريحة Favorites & Recent database tests (test-only). Issue [#138](https://github.com/vbv83557-arch/SAMASSVOD/issues/138)، PR [#91](https://github.com/vbv83557-arch/SAMASSVOD/pull/91)، HEAD عند التكليف `42467d57fe753930f2befe20f7429b0947cb92c4)، CI [#48358664030](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48358664030) SUCCESS على exact HEAD.
- **AI-028 / PR #99:** تكليف علي الجديد لإكمال/تثبيت Dashboard + More navigation UI tests (test-only). Issue [#139](https://github.com/vbv83557-arch/SAMASSVOD/issues/139)، PR [#99](https://github.com/vbv83557-arch/SAMASSVOD/pull/99)، HEAD عند التكليف `60868200c635d63dbeaa20b67e285265f392effb)، CI [#48358673191](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48358673191) SUCCESS على exact HEAD.
- **KH-003 / PR #136:** Draft/Open وCHANGES_REQUIRED. HEAD `ca0ca859e341390a711b3a2c8011b43fe1ef7219`، CI [#48356381826](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48356381826) SUCCESS على exact HEAD (Lint، 350 Unit/Robolectric tests، Debug APK/artifact). لم يُقبل بعد: يلزم assertions فعلية لنتائج query/filter وsubmit callback، استعادة 14dp bottom spacing، وتحديث تقرير KH-003 وPR body المتقادمَين. سالم وحده يقرر القبول والدمج.
- **KH-004** يجوز البدء به قبل قبول/دمج KH-003 إذا كان مستقلاً ولا يعتمد على كوده ولا يتداخل معه؛ إذا ظهرت dependency فعلية، يوثقها خالد ويواصل الأجزاء المستقلة فقط. بعده ترتيب خالد: KH-004 → KH-005 → KH-008 → KH-009 → KH-006 → KH-007 → KH-010 → KH-011 → KH-012.
- **PR #135** توثيق onboarding ما زال Draft/Open؛ compare مع main: 64 commits ahead / 44 behind، وملفاته توثيقية فقط. لا يُدمج كما هو؛ تتم تسوية محتواه الفريد مع هذا التحديث.
- **Prompt 17:** لم يبدأ. الهاتف الحقيقي وSAF provider الحي وOpenList live واختبار الترقية/الاستعادة على جهاز حقيقي تظل NOT_RUN/DEFERRED.

### توزيع الملكية الحالي

- **علي:** AI-027 ثم AI-028؛ لا يدمج ولا يعتمد عمله. الطابور القديم AI-020..AI-026 لا يبدأ تلقائياً الآن لأن نطاق Prompt 9–16 موزع على خالد في KH-005 وKH-008 وKH-009 وKH-006 وKH-007 وKH-010 وKH-011 وKH-012؛ يمنع التداخل حتى يصدر تكليف منفصل جديد.
- **سالم:** المراجعة المستقلة والقبول/الرفض والدمج، مراجعة KH-003، مراجعة PR #91 و#99، تحديث السجل والتنسيق، وحماية عدم تداخل النطاقات. لا يعدّل فروع أو ملفات تنفيذ علي/خالد.
- **خالد:** يصلح KH-003 ويسلمه، ويبدأ أي مهمة تالية مستقلة ومصرح بها دون انتظار قبول/دمج السابق؛ dependencies الفعلية وحدها تحجب النطاق المعتمد عليها. يتبع طابور KH-004..KH-012 ولا يدمج أو يقبل عمله بنفسه.


---

## تفويض الاستمرار التلقائي وتحديث التوثيق — 2026-12-09 (ملحق حاكم)

### قاعدة الاستمرار لعلي وخالد
- لا يحتاج المنفذ إلى أمر جديد من سالم أو المستخدم للانتقال بعد تسليم المهمة: يصلح ملاحظات المراجعة ضمن نطاقه، يعيد الاختبارات وCI على exact HEAD، يحدث تقريره وPR، ثم يبدأ المهمة التالية المصرح بها في طابوره.
- يظل كل PR منفصلاً ومفتوحاً للمراجعة؛ **ممنوع على علي وخالد الدمج أو اعتماد عملهما أو إغلاق PR باعتباره مقبولاً**. سالم وحده يراجع ويقبل/يرفض ويدمج.
- لا يتوقف المنفذ لمجرد انتظار مراجعة سالم إذا كانت المهمة التالية مستقلة ولا تتعارض مع ملفات/واجهات المهمة المفتوحة. يمكنه التحضير أو التنفيذ على فرع منفصل، مع عدم إدخال اعتماد على كود غير مدمج.
- إذا كانت المهمة التالية تعتمد فعلياً على كود المهمة السابقة، أو يوجد تعارض ملكية/ملفات، أو خطر على البيانات/الثوابت، يسجل BLOCKED مع السبب الدقيق ويواصل أي عمل مستقل مصرح به؛ لا يخترع نطاقاً جديداً ولا يتجاوز بوابة الاعتماد الفني.
- بعد كل ملاحظة من سالم: المنفذ نفسه يصلحها ويعيد CI والتقرير؛ لا ينتظر سالم ليصلحها نيابة عنه.

### ترتيب خالد
- المهمة النشطة: KH-003 / PR #136. أصلح البنود المفتوحة في أحدث مراجعة: assertions حقيقية لنتائج query/filter وsubmit callback، هامش البطاقة السفلي 14dp، تحديث تقرير KH-003 ووصف PR إلى HEAD الحالي. CI الناجح وحده لا يعني قبول المهمة.
- بعد تسليم KH-003، ابدأ KH-004 ثم KH-005 ثم KH-008 ثم KH-009 ثم KH-006 ثم KH-007 ثم KH-010 ثم KH-011 ثم KH-012 دون انتظار أمر جديد. لا تدمج أياً منها. احتفظ بفروع وPR منفصلة، واذكر الاعتماديات التقنية التي تمنع التنفيذ فقط.

### ترتيب علي
- نفذ AI-027 ثم AI-028، أصلح ملاحظات المراجعة، وحدّث تقريري AI-009 وAI-011 وPR bodies، ثم سلّم كل PR للمراجعة دون دمج.
- بعد AI-028، افحص الطابور والملكية الحالية قبل اختيار التالية. AI-020..AI-026 القديمة تتداخل مع نطاقات خالد KH-003..KH-012، ولذلك لا تنفذها بالتوازي أو تحت نفس الملفات. انتقل تلقائياً فقط إلى مهمة مستقلة سبق اعتماد نطاقها؛ إذا لم توجد، أنشئ تقرير اقتراحات/فجوات غير منفذ وارفعه لسالم دون بدء كود غير مكلف.

### سجل المشاكل والتوثيق — إلزامي بعد كل دمج
- بعد **كل** PR يدمجه سالم، يجب على المنفذ صاحب PR وسالم تحديث: `docs/ISSUE_REGISTER_PROMPTS_0_TO_17_AR.md`، `PROJECT_EXECUTION_STATUS.md`، `docs/PROJECT_ROADMAP_AR.md`، تقرير المساعد تحت `docs/ai-reports/<owner>/`، و`CHANGELOG.md` إذا كان الدمج يغير سلوك/ميزة/اختباراً معتمداً؛ وكذلك `README.md` و`docs/README.md` و`docs/STATUS_HANDOFF_2026-12-09_AR.md` و`docs/FULL_PROMPT_COMPLIANCE_AUDIT_AR.md` عندما يتغير الوضع العام أو حكم المطابقة.
- لا تسجل PR مفتوحاً على أنه ميزة مدمجة، ولا تغلق finding بمجرد تعديل الكود أو التوثيق. يلزم commit الدمج + CI main بعد الدمج + دليل الاختبار المناسب. سجّل SHA الدقيق، PR، CI، artifacts، نتائج الاختبارات، والقيود/NOT TESTED.
- يجب تحديث سجل المشاكل بعد كل دمج في نفس دورة التسليم، مع إبقاء التاريخ القديم وإضافة ملحق مؤرخ؛ لا تمحُ أو تعِد كتابة السجل التاريخي.
- قبل أي تسليم، افحص فهرس docs وجميع الملفات المرجعية ذات الصلة بحثاً عن SHA/PR/CI/حالة قديمة، وأضف ملحق تصحيح يوضح أي لقطة تاريخية أصبحت superseded.

### حدود القدرة التشغيلية
هذا التفويض قاعدة دائمة للمساعدين عند استلامهم/تشغيلهم للتكليف؛ لا يعني أن GitHub أو جلسة ChatGPT ستشغل جلسة وكيل في الخلفية تلقائياً إذا لم تكن آلية التشغيل الخارجية نشطة.

### الحالة المرجعية الحالية
- main: `6dfe80a596744859dbf2abd08cd03e43a439f9fd`; AI-019 / PR #127 merged؛ main CI #48350627529 SUCCESS.
- AI-027 / Issue #138 / PR #91: open draft؛ HEAD `42467d57fe753930f2befe20f7429b0947cb92c4`; CI #48358664030 SUCCESS على exact HEAD.
- AI-028 / Issue #139 / PR #99: open draft؛ HEAD `60868200c635d63dbeaa20b67e285265f392effb`; CI #48358673191 SUCCESS على exact HEAD.
- KH-003 / PR #136: open draft؛ HEAD `ca0ca859e341390a711b3a2c8011b43fe1ef7219`; CI #48356381826 SUCCESS على exact HEAD؛ الحالة CHANGES_REQUIRED حتى إصلاح الملاحظات أعلاه.
- Docs PR #140: open draft؛ HEAD `bfe68a3b888594ff74b846d57f9d1f675715fd71`; CI #48362723913 كان قيد التنفيذ عند آخر تحقق، فلا يُدمج قبل SUCCESS ومراجعة سالم.
