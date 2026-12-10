# أدوار فريق SAMASSVOD وتوزيع المهام

**تاريخ اللقطة:** 2026-12-09
**المستودع:** [vbv83557-arch/SAMASSVOD](https://github.com/vbv83557-arch/SAMASSVOD)
**قناة التنسيق:** [Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77)
**main:** `6dfe80a596744859dbf2abd08cd03e43a439f9fd`

## الصلاحيات

### سالم — قائد التكامل والمراجع النهائي
- يحدد نطاق كل مهمة ومعايير قبولها ويمنع تداخل الملفات والملكية.
- يراجع diff والاختبارات والتقارير وCI على exact HEAD.
- يصدر فقط قرارات UNDER_PRIMARY_REVIEW / ACCEPTED / CHANGES_REQUIRED / REJECTED.
- يملك قرار الدمج إلى main، ولا يعدّل فروع تنفيذ علي أو خالد.
- يتولى Prompt 17 QA الشامل والتسليم النهائي بعد اكتمال المتطلبات.

### علي — ChatGPT المنفذ
- ينفذ على الفروع المحددة، ويحافظ على تاريخ PR، ويحدّث تقريره تحت `docs/ai-reports/ali/`.
- يسلّم SHA وPR والملفات والاختبارات وCI/artifacts والقيود.
- لا يدمج ولا يعتمد عمله بنفسه.
- لا يبدأ مهمة متداخلة مع ملكية خالد قبل تكليف سالم.

### خالد — المنفذ المتتابع
- ينفذ طابور KH-003..KH-012 بالترتيب المعتمد أدناه.
- يرفع PR وتقريراً واختبارات وCI لكل مهمة، ولا يدمج أو يقبل عمله بنفسه.
- لا ينتظر قبول سالم لبدء المهمة التالية إذا كانت مستقلة ومصرحاً بها ولا تعتمد على كود غير مدمج؛ يواصلها على فرع/PR منفصل. أما المهمة المعتمدة على كود سابق غير مدمج فتظل محجوبة تقنياً حتى دمجه أو توفير أساس مستقل معتمد.

## المهام الحالية

| المالك | المهمة | الحالة | المرجع |
|---|---|---|---|
| علي | AI-019 / Prompt 8 Backup & Restore | ACCEPTED ومُدمج | [PR #127](https://github.com/vbv83557-arch/SAMASSVOD/pull/127) |
| علي | AI-027 — Favorites & Recent DB tests | نشطة؛ تسليم مطلوب | [Issue #138](https://github.com/vbv83557-arch/SAMASSVOD/issues/138) · [PR #91](https://github.com/vbv83557-arch/SAMASSVOD/pull/91) |
| علي | AI-028 — Dashboard + More UI tests | نشطة؛ تسليم مطلوب | [Issue #139](https://github.com/vbv83557-arch/SAMASSVOD/issues/139) · [PR #99](https://github.com/vbv83557-arch/SAMASSVOD/pull/99) |
| خالد | KH-003 — Prompt 0 Logs extraction | CHANGES_REQUIRED؛ لا يبدأ KH-004 بعد | [PR #136](https://github.com/vbv83557-arch/SAMASSVOD/pull/136) |
| سالم | مراجعة KH-003 وAI-027 وAI-028 + تحديث الوثائق + الدمج | مستمرة | [Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77) |

## طابور خالد بعد KH-003

1. KH-004 — Prompt 7: Offline Index.
2. KH-005 — Prompt 9: Movies & Series.
3. KH-008 — Prompt 10: Analytics (نقل SD-001).
4. KH-009 — Prompt 11: Account Comparison (نقل SD-002).
5. KH-006 — Prompt 12: Rules & Batch Operations.
6. KH-007 — Prompt 13: Transfer Integrity.
7. KH-010 — Prompt 14: Favorites & Recent UI (نقل SD-003).
8. KH-011 — Prompt 15: Help Center (نقل SD-004).
9. KH-012 — Prompt 16: Settings (نقل SD-005).

KH-004 لا يعتمد على استخراج Logs في KH-003 من حيث المبدأ، لكن لا يبدأ خالد به إلا بعد تسليم إصلاحات KH-003 وتأكيد عدم تداخل الملفات/الواجهات أو اعتماديات الكود. إذا كان مستقلاً فعلياً، يجوز التحضير والتنفيذ على فرع منفصل قبل قبول KH-003 وفق تفويض الاستمرار. KH-001 وKH-002 تقارير تدقيق مدمجة؛ هذا لا يعني إغلاق جميع findings، وتظل المعالجة حسب سجل المشكلات والتكليفات.

## حدود التكليفات الحالية لعلي

- AI-027 محصور في قاعدة البيانات والاختبارات في PR #91، ولا يتداخل مع KH-010 الذي يملك سلوك واجهة Favorites & Recent.
- AI-028 محصور في اختبار Dashboard/More في PR #99، ولا يتداخل مع مهام خالد الحالية.
- المهام القديمة AI-020..AI-026 التي تكرر نطاقات Prompt 9–16 المملوكة لخالد معلّقة/مستبدلة في هذا التوزيع؛ لا يبدأها علي دون تكليف جديد يحدد نطاقاً غير متداخل.

## بوابات التسليم والدمج

- كل CI يجب أن يكون على exact final HEAD؛ أي commit جديد يبطل الاستدلال بـ CI السابق.
- Draft/Open لا تعني ACCEPTED. نجاح CI وحده لا يغلق Prompt.
- لا rebase أو force-push ولا تعديل مباشر على main.
- لا أسرار أو tokens في التقارير.
- هاتف حقيقي وSAF provider حي وOpenList live واختبار install/update/restore تبقى NOT_RUN حتى Prompt 17.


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


---

## تصحيح سياسة التسلسل — 2026-12-09

هذا التصحيح يحسم أي تعارض مع قاعدة الاستمرار التلقائي: لا توجد قاعدة عامة تُلزم خالد بانتظار قبول/دمج المهمة السابقة قبل بدء كل مهمة تالية. يجوز له الانتقال إلى المهمة التالية إذا كانت مستقلة ومصرحاً بها ولا تعتمد على كود غير مدمج ولا تتداخل مع ملكية أو ملفات/واجهات قيد العمل. إذا ظهرت dependency فعلية، يوثقها ويواصل الأجزاء المستقلة فقط. تبقى صلاحية القبول والدمج لسالم حصراً.

الحالة المرجعية المصححة لـ PR #140: HEAD السابق `fb6c82a2a1eb9243f03f1cddc0de1206c20e5bf3` اجتاز CI #48365237497 بنجاح (Android Lint، Unit/Robolectric، Debug APK/artifact upload؛ Signed Release APK skipped). أي تعديل توثيقي لاحق يتطلب CI جديداً على exact HEAD الجديد.


---

## تصحيح الحالة المرجعية — 2026-12-10

هذه الإضافة أحدث من اللقطات التاريخية أعلاه، وتعلو عليها عند التعارض.

### Main وCI
- main الحالي: `9f9d9814ebe724eaa01df1dfc320c6437568d034` بعد دمج PR #142.
- post-merge CI #48507248753: SUCCESS في Android Lint وUnit/Robolectric وDebug APK وSigned Release APK.
- سالم وحده يقرر القبول والدمج، ولا يكفي CI الأخضر وحده.

### Ali
- AI-027 / PR #91 / Issue #138: report correction HEAD `1c574766e781a303dd864ce5bd367a1ff76a607a`; CI #48508201743 SUCCESS، artifact #16384658309. الفرع 22 ahead / 2 behind main. المطلوب دمج current main بالطريقة العادية ثم CI على exact final synchronized HEAD؛ الحالة UNDER_PRIMARY_REVIEW.
- AI-028 / PR #99 / Issue #139: CHANGES_REQUIRED، 28 ahead / 2 behind. المطلوب actual scroll range/scroll interaction، lifecycle/recreation، وobservable teardown failures.
- هوية Ali هي ChatGPT نفسه الذي كان يسمى secondary-chatgpt؛ تقاريره الجديدة حصراً في docs/ai-reports/ali/، والمسار القديم docs/ai-reports/secondary-chatgpt/ متوقف.

### Khaled
- KH-003 / PR #136: CHANGES_REQUIRED، 6 ahead / 9 behind. أصلح query/filter result assertions وIME submit callback وأعد 14dp spacing، ثم حدّث التقرير/PR body وادمج main قبل CI النهائي.
- KH-004 / PR #137: report-bearing HEAD `7263acbde8250a822701f7b2d1d08fb602783762`; CI #48508293946 SUCCESS، artifact #16384839781. الفرع 11 ahead / 2 behind. تم إصلاح TEMP active-scan race والـ test fixture؛ يلزم merge current main وتحديث report/PR metadata وCI على الرأس المتزامن قبل القبول.
- يواصل خالد الأعمال المصرح بها بالتتابع دون انتظار أمر جديد متى كانت المهمة التالية مستقلة ولا تتداخل مع ملفات/واجهات أو تعتمد على كود غير مدمج. لا يدمج أو يقبل عمله.

### وثائق تاريخية
- PR #140: 28 ahead / 9 behind؛ لا يدمج قبل reconciliation.
- PR #134: 52 ahead / 57 behind؛ PR #135: 64 ahead / 53 behind. احفظ الفروع والتقارير والمحتوى الفريد.
- PR #143 هو التحديث الحالي للتوثيق، ويجب أن يجتاز CI على exact final HEAD قبل الدمج.

Prompt 17: NOT STARTED. اختبارات الجهاز الحقيقي وSAF/OpenList الحي تبقى NOT_RUN حتى تنفيذها فعلياً.


---

## Live correction — 2026-12-10 (current operational state)

- main `9f9d9814ebe724eaa01df1dfc320c6437568d034`; post-merge CI #48507248753 SUCCESS.
- AI-027/#91: HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`; CI #48509430396 SUCCESS; artifact #16385551643. 24 ahead / 0 behind. Code review positive; report/PR metadata still stale, so UNDER_PRIMARY_REVIEW until report correction and exact final-head CI.
- AI-028/#99: HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`; CI #48509437529 SUCCESS; artifact #16385234157. 30 ahead / 0 behind. Compact scroll and teardown findings addressed; pause/resume exists but recreation still needs test or evidence-based non-applicability. CHANGES_REQUIRED.
- KH-004/#137: HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`; CI #48510909204 SUCCESS; artifact #16386357729. 14 ahead / 0 behind. Code review positive; report and PR body still need exact HEAD/run/artifact correction and final report-bearing CI. UNDER_PRIMARY_REVIEW.
- KH-003/#136: CHANGES_REQUIRED, 6 ahead / 9 behind; fix query/filter result assertions, IME submit callback, 14dp spacing and report/PR sync. Pause MainActivity edits while KH-004 is finalized because both tasks touch that file.
- PR #144: AI-019 post-merge report correction, docs-only; HEAD `d2168872d46fc03348855951d3a8065e1a2047df`; CI #48511023694 was IN_PROGRESS at this snapshot.
- PR #143: docs-only HEAD `a6c863d955a74bba9125daface31e8ba3d9d3f7d`; CI #48510065392 SUCCESS, artifact #16385761060. Current correction appended here creates a new head and requires another CI before merge.
- PR #140 remains 28 ahead / 9 behind. Preserve historical PR #134/#135 and #71/#83/#113/#122; do not merge stale snapshots or delete refs.
- Prompt 17 NOT STARTED; real-device, SAF-provider, OpenList-live and install/upgrade QA remain NOT_RUN. No code PR is accepted or merged by this update; Salem retains final authority.


---

## Newest live correction — 2026-12-10

- PR #143 previous docs HEAD `ff3e5820c3ff284e4c4d62103b2076ada7c6d1fd`: CI #48512731229 SUCCESS; artifact #16385927932 (3,855,031 bytes; SHA-256 `192637f3ae0bfd6f45fdb9e4d823b6ff049201de8bbaf8bc52bf8fd88eb2da3c`). This correction creates a new docs HEAD requiring fresh CI.
- AI-021 / PR #145 / Prompt 10: HEAD `f0ea45cca52bba9451fc0519709732a33f730356`; CI #48511982263 SUCCESS; artifact #16387667052 (3,853,126 bytes; SHA-256 `335b501ba5d8203c61e03d4294fb1082f9efa2350975f1db572994051d490921`). Code review positive, test-only, 3 ahead / 0 behind. Report/PR metadata still need exact CI correction and final report-bearing CI. AI-021 report must explain mapping: queue item AI-020 / Prompt 9 is attributed to PR #108 in the report, but PR #108 historically says AI-016 / Prompt 9. Map queue acceptance criteria explicitly; preserve historical IDs; do not silently skip AI-020.
- AI-019 report correction / PR #144: HEAD `d2168872d46fc03348855951d3a8065e1a2047df`; CI #48511023694 SUCCESS; artifact #16387206167 (3,855,337 bytes; SHA-256 `018eaa0347547afb62879f63a49ae7b3975db2b5105c95672292a24b0adcb5b6`). Report still needs this run recorded and another CI.
- AI-027/#91: HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`; CI #48509430396 SUCCESS; artifact #16385551643. Report still stale; UNDER_PRIMARY_REVIEW.
- AI-028/#99: HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`; CI #48509437529 SUCCESS; artifact #16385234157. Compact scroll and teardown findings addressed; recreation still requires test or evidence-based non-applicability; report stale; CHANGES_REQUIRED.
- KH-004/#137: HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`; CI #48510909204 SUCCESS; artifact #16386357729. Code review positive; report/PR body stale; UNDER_PRIMARY_REVIEW.
- KH-003/#136 remains CHANGES_REQUIRED; pause MainActivity edits until KH-004 is finalized due shared-file overlap, then sync current main and fix query/filter, IME and 14dp findings.
- PR #140 28 ahead / 9 behind; preserve historical PR #134/#135 and #71/#83/#113/#122. Prompt 17 NOT_STARTED; live device/SAF/OpenList/install/upgrade QA NOT_RUN. No code PR accepted/merged; Salem retains final authority.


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

## تحديث الملكية بعد دمج KH-004 — 2026-12-10

- سالم: يملك قرار قبول/رفض/دمج كل PR، ويراجع exact synchronized HEAD.
- خالد: KH-003/#136 يحتاج مزامنة main الجديد؛ KH-005/#146 تحليل فقط وملكية التنفيذ محجوبة حتى تكليف صريح. لا تعديل متزامن على MainActivity.
- علي: AI-021/#145 وAI-027/#91 وAI-028/#99 تحتاج دمج main الجديد بدمج عادي، ثم CI exact-head وتحديث PR descriptions. لا يلمس نطاق خالد.
- KH-004/#137 مدمج في main عند af8588652b978bac1f13c7e2c2750d7350774871.

## تصحيح الأدوار بعد دمج PR #143 — 2026-12-10

- الترتيب الفعلي للدمج: KH-004/#137 سبق KH-003 بسبب اشتراك MainActivity؛ KH-004 مدمج، وKH-003 الآن يجب أن يزامن main ويحافظ على التغييرين. أي نص سابق يقول إن KH-004 لم يبدأ أو ينتظر KH-003 هو لقطة تاريخية superseded.
- علي يملك AI-022/#147 في ملفي AccountComparisonIndexPolicyTest.kt وAccountComparisonOperationOwnershipTest.kt وتقرير AI-022.
- خالد KH-009 مستقبلاً يملك UI/state gaps فقط في ملفات اختبار منفصلة، ولا يحرر ملفات AI-022.
- علي يملك فروع AI-021/#145 وAI-027/#91 وAI-028/#99 المتزامنة مع main؛ لا يلمس MainActivity أو ScanDatabase ضمنها.
- سالم وحده يقرر القبول والدمج النهائي.

---

## تصحيح الملكية بعد دمج شرائح علي — 2026-12-10
- AI-021/#145، AI-027/#91، AI-028/#99، AI-022/#147: ACCEPTED/MERGED؛ التقارير باقية في `docs/ai-reports/ali/`.
- علي: #144 ينتظر exact-head CI #48536555306؛ #149 تقرير تسوية فقط، يحتاج تعديل حدود Prompt 14 وإعادة CI بعد فشل MavenArtifactFetcher. لا يبدأ AI-024/025/026 بسبب تداخلها مع KH-011/KH-012/KH-003؛ لا كود جديد قبل قرار سالم.
- خالد: KH-003/#136 هو المهمة النشطة؛ يزامن main `43cd331e2ebbc9623bee20d01f958f6a92824cc1` بدمج عادي ويحافظ على Logs وKH-004. KH-005/#146 تحليل فقط، لا تنفيذ إنتاجي.
- KH-010 / Prompt 14 يُحصر في الفجوات المتبقية فقط: اختبار UI لإضافة مفضلة لملف/مجلد، واختبار عرض Recent row للعنوان/النوع/الحساب/المسار/وقت الاستخدام. لا يكرر PR #107 أو AI-027/#91.
- سالم وحده يراجع ويقبل ويدمج. لا self-approval أو merge من علي/خالد.

---

## تصحيح ما بعد دمج PR #144 — 2026-12-10
- AI-019/#144 report correction: ACCEPTED/MERGED عند `457de715207c760617cf7ee84ca19a62804aaa6e`; لا تغييرات إنتاجية.
- AI-023/#149: retry CI #48536576626 SUCCESS على HEAD `f52a687fecf60d72351549537f5690cd2b2845b1`, لكنه CHANGES_REQUIRED لتصحيح نطاق التقرير. يجب مزامنة main 457de ثم exact-head CI جديد.
- KH-003/#136 وKH-005/#146: الأساس المطلوب الآن main 457de، لا 43cd. خالد يزامن بدمج عادي؛ KH-005 تحليل فقط.
- Main CI #48538432883 بعد PR #144 ما زال IN_PROGRESS عند هذا التحديث.

---

## آخر تحديث بعد تحقق main — 2026-12-10
- main `457de715207c760617cf7ee84ca19a62804aaa6e`; CI #48538432883 SUCCESS (Lint/Unit/Robolectric/Debug/Signed Release).
- AI-019/#144 report correction merged. AI-023/#149 retry CI passed, but Salem's CHANGES_REQUIRED review remains until report scope is corrected and branch syncs 457de.
- KH-003/#136 and KH-005/#146 must sync this latest main. KH-005 stays analysis-only. KH-010 remains limited to Add Favorite file/folder UI and Recent row metadata display; no overlap with #107/#91.


---

## قرار المالك — إعادة توزيع Prompts 1–5 وفصل الاختبارات النهائية (2026-12-10)

**Current main عند إصدار القرار:** `457de715207c760617cf7ee84ca19a62804aaa6e`.  
**Main CI:** #48538432883 SUCCESS على exact SHA.

### الأعمال التي بدأت وتستمر حتى التسليم
- KH-003 / PR #136: Prompt 0 Logs extraction؛ مزامنة main الحالي بدمج عادي، الحفاظ على التغييرات، ثم تحديث التقرير وCI.
- KH-005 / PR #146: Prompt 9 analysis-only؛ إكمال التقرير وCI، دون صلاحية production code.
- AI-023 / PR #149: تقرير reconciliation فقط؛ تضييق الفجوات المتبقية، مزامنة main، وCI.
- Salem PR #148: استكمال هذا التحديث التوثيقي ومراجعته.
لا تُلغَ هذه الأعمال ولا تُستبدل لأنها بدأت بالفعل.

### إيقاف الطوابير القديمة غير المبدوءة
- Khaled KH-006..KH-012: PAUSED / SUPERSEDED FOR SEQUENCING؛ لا يبدأ أي منها وفق تكليفه السابق.
- Ali AI-024..AI-026: PAUSED / SUPERSEDED FOR SEQUENCING؛ لا يبدأ أي منها وفق تكليفه السابق.
- لا حذف للفروع أو PRs أو التقارير التاريخية. لا يشمل الإيقاف أي مهمة بدأت فعلياً.

### التكليف الجديد — 10 مهام لإكمال Prompts 1–5

| المالك | المهمة | النطاق الحصري | الفرع | التقرير |
|---|---|---|---|---|
| Khaled | KH-013 / P1 Dashboard data | مصادر وتجميع البيانات وحالات الدقة | `ai/khaled/prompt-1-dashboard-data` | `docs/ai-reports/khaled/KH-013-prompt-1-dashboard-data.md` |
| Khaled | KH-014 / P2 File Manager core | التنقل، المسارات، pagination، request epoch/cancellation | `ai/khaled/prompt-2-file-manager-core` | `docs/ai-reports/khaled/KH-014-prompt-2-file-manager-core.md` |
| Khaled | KH-015 / P3 Duplicate detection | الفحص، confidence، hash/weak match، grouping | `ai/khaled/prompt-3-duplicate-detection` | `docs/ai-reports/khaled/KH-015-prompt-3-duplicate-detection.md` |
| Khaled | KH-016 / P4 Operations lifecycle | queue، persistence، recovery، retry safety | `ai/khaled/prompt-4-operations-lifecycle` | `docs/ai-reports/khaled/KH-016-prompt-4-operations-lifecycle.md` |
| Khaled | KH-017 / P5 More hub | grouping وتعريف الوجهات الموجودة فعلياً | `ai/khaled/prompt-5-more-hub` | `docs/ai-reports/khaled/KH-017-prompt-5-more-hub.md` |
| Ali | AI-029 / P1 Dashboard UI | presentation states، refresh، cards/navigation | `ai/ali/prompt-1-dashboard-ui` | `docs/ai-reports/ali/AI-029-prompt-1-dashboard-ui.md` |
| Ali | AI-030 / P2 File Manager UI | search/sort/selection/actions وحالات العرض | `ai/ali/prompt-2-file-manager-interactions` | `docs/ai-reports/ali/AI-030-prompt-2-file-manager-interactions.md` |
| Ali | AI-031 / P4 Operations UI | عرض العمليات والتقدم والتفاصيل والتحكم المدعوم | `ai/ali/prompt-4-operations-ui` | `docs/ai-reports/ali/AI-031-prompt-4-operations-ui.md` |
| Salem | SA-001 / P2 OpenList integration | عقد API الفعلي، auth/session، error mapping، cancellation | `ai/salem/prompt-2-openlist-integration` | `docs/ai-reports/salem/SA-001-prompt-2-openlist-integration.md` |
| Salem | SA-002 / P3 Duplicate safety | تأكيد الحذف، revalidation، partial failure، حماية آخر نسخة | `ai/salem/prompt-3-duplicate-safety` | `docs/ai-reports/salem/SA-002-prompt-3-duplicate-safety.md` |

**ترتيب الطوابير:** Khaled KH-013→014→015→016→017؛ Ali AI-029→030→031 بعد إغلاق AI-023؛ Salem SA-001→SA-002 بعد اكتمال PR #148. تُراعى الاعتماديات: KH-013 قبل AI-029؛ KH-014 وSA-001 قبل AI-030؛ KH-015 قبل SA-002؛ KH-016 قبل AI-031.

### حدود التنفيذ ومنع التداخل
- هذه مهام gap-closure وليست إعادة بناء. افحص current main وكل PR/implementation سابق، ونفّذ فقط ما ثبت نقصه.
- PR #23/#27 Dashboard، #29/#33 File Manager، #37 Duplicate safety، #30/#38/#87 Operations، و#36 More أدلة عمل مدمج يجب الحفاظ عليه.
- PR #86 File Manager مغلق وغير مدمج؛ مرجع تاريخي فقط. لا تعِد فتحه ولا تدمج فرعه القديم مباشرة. افحص ما ينقص main وأعد تنفيذ المطلوب على فرع جديد.
- قبل تعديل الكود، يرسل كل مالك قائمة ملفات دقيقة مسموح بها واعتمادياتها إلى Issue #77. لا كتابة على ملف يملكه طرف آخر. أي تداخل يوقف ذلك الجزء فقط ويُسجل [BLOCKED].
- تقارير علي الجديدة حصراً في `docs/ai-reports/ali/`، وتقارير خالد في `docs/ai-reports/khaled/`، وتقارير سالم في `docs/ai-reports/salem/`.

### سياسة الاختبارات
- في Prompts 0–16: تستمر فحوصات CI الآلية اللازمة لحماية التغييرات (compile، Lint، Unit/Robolectric، Debug build) ويجوز إضافة regression tests مرتبطة مباشرة بالتغيير.
- لا تنفذ ولا تدّعِ اختبار جهاز Android فعلي، أو SAF provider حي، أو OpenList live، أو playback واقعي، أو install/upgrade/restore على جهاز خلال Prompts 0–16.
- **Prompt 17 مرحلة الاختبارات والتحقق النهائي فقط**؛ لا feature coding أو redesign فيها. تنفذ فيها مصفوفة الاختبارات المجمعة، instrumentation/UI، الهاتف الفعلي، SAF/OpenList الحي، playback، الترقية والاستعادة وحفظ البيانات، وفحوصات التوقيع ونسخ الإصدار. كل عيب يعاد إلى مالك Prompt الأصلي في PR إصلاح منفصل؛ لا تُخفى إصلاحات كود داخل Prompt 17.
- تبقى اختبارات الجهاز والخدمات الحية NOT_RUN حتى تنفيذها فعلياً في Prompt 17.

### بوابات التسليم
كل مهمة لها فرع وPR وتقرير منفصل، مراجعة diff كاملة، CI على exact final HEAD، وحماية ثوابت التطبيق والبيانات والأسرار. لا self-approval أو merge من أي منفذ. سالم وحده يقرر ACCEPTED / CHANGES_REQUIRED / REJECTED والدمج.



## تصحيح حاكم — التسلسل العام للبرومبتات 1–5 (2026-12-10)

التوزيع متوازٍ داخل Prompt واحد فقط، لكنه متسلسل بين أرقام Prompts: لا يبدأ أي تنفيذ في Prompt 2 قبل اكتمال KH-013 + AI-029 (Prompt 1)؛ ولا يبدأ Prompt 3 قبل KH-014 + SA-001 + AI-030 (Prompt 2)؛ ولا يبدأ Prompt 4 قبل KH-015 + SA-002 (Prompt 3)؛ ولا يبدأ Prompt 5 قبل KH-016 + AI-031 (Prompt 4). يبدأ المالك المهمة التالية تلقائياً فور إغلاق بوابة Prompt السابق، دون طلب إذن جديد. يجوز التحليل/القراءة غير المعدلة للكود أثناء انتظار dependency، ولا يجوز بدء تنفيذ Prompt لاحق مبكراً. المرجع: Issue #77 comment #7585729052.
