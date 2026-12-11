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



## قرار المالك الحاكم — توزيع Prompts 1–5 وحدود Prompt 17 (2026-12-10)

### نقطة الأساس وحالة الأعمال التي بدأت
- Current main: `457de715207c760617cf7ee84ca19a62804aaa6e`; Main CI #48538432883 SUCCESS على exact SHA.
- KH-003 / PR #136: مهمة بدأت بالفعل، تستمر حتى التسليم. HEAD الحالي وقت التحديث `8fa5d7a9dce77957d76e415ed5091c603faac568` وCI #48519779227 SUCCESS على رأس سابق للمزامنة؛ ما زال مطلوباً دمج main الحالي بدمج عادي، الحفاظ على KH-003 وKH-004 في MainActivity، ثم CI على exact synchronized HEAD. لا تُعلن ACCEPTED قبل مراجعة سالم.
- KH-005 / PR #146: مهمة بدأت بالفعل، تحليل/تقرير فقط. HEAD `1533f42b65d7b438315a67fcf4158591f7a6fcd7` مبني على main الحالي؛ CI #48546258880 كان IN_PROGRESS عند آخر تحقق. لا صلاحية production code.
- AI-023 / PR #149: مهمة بدأت بالفعل، تقرير تسوية فقط. HEAD `273f3c5bae6b56d8c859df06e09fa1a581ab9789` على main الحالي؛ CI #48546343962 SUCCESS. التقرير يحصر الفجوتين المتبقيتين في KH-010: إضافة Favorite من UI للملف/المجلد، وعرض Recent metadata (label/kind/account/path/opened timestamp). لا تعديل ملفات خالد أو التطبيق.
- Salem PR #148: نسخة توثيق تاريخية محفوظة، CI #48544583346 SUCCESS على HEAD `3a9d22547a21784507ce6667e438e544f2d5ff62`، لكنها متفرعة من تاريخ قديم (65 ahead / 99 behind main). لا تدمجها. يستمر العمل التوثيقي على فرع نظيف مبني على main الحالي؛ لا حذف للفرع أو PR #148.

### إيقاف الطوابير القديمة غير المبدوءة
- Khaled KH-006..KH-012 وAli AI-024..AI-026: PAUSED / SUPERSEDED FOR SEQUENCING. لا يبدأ التنفيذ القديم بهذه الأرقام.
- لا حذف للفروع أو التقارير أو PRs التاريخية، بما فيها #134/#135/#140. تبقى أدلة تاريخية ولا تُدمج snapshots قديمة.

### التكليف الجديد — عشر مهام لإكمال Prompts 1–5
| المالك | المهمة | النطاق | الفرع | التقرير |
|---|---|---|---|---|
| Khaled | KH-013 / P1 | Dashboard data aggregation, truthful account/session/files/operations/storage states | `ai/khaled/prompt-1-dashboard-data` | `docs/ai-reports/khaled/KH-013-prompt-1-dashboard-data.md` |
| Khaled | KH-014 / P2 | File Manager browsing, path/breadcrumb, pagination, stale-request/cancellation safety | `ai/khaled/prompt-2-file-manager-core` | `docs/ai-reports/khaled/KH-014-prompt-2-file-manager-core.md` |
| Khaled | KH-015 / P3 | Duplicate scan orchestration, hash/weak confidence, grouping, cancellation and result truthfulness | `ai/khaled/prompt-3-duplicate-detection` | `docs/ai-reports/khaled/KH-015-prompt-3-duplicate-detection.md` |
| Khaled | KH-016 / P4 | Operations queue lifecycle, persistence, recovery, retry safety and progress state | `ai/khaled/prompt-4-operations-lifecycle` | `docs/ai-reports/khaled/KH-016-prompt-4-operations-lifecycle.md` |
| Khaled | KH-017 / P5 | More hub grouping and routes to implemented destinations only | `ai/khaled/prompt-5-more-hub` | `docs/ai-reports/khaled/KH-017-prompt-5-more-hub.md` |
| Ali | AI-029 / P1 | Dashboard presentation, refresh, cards and navigation interactions; depends on KH-013 contract | `ai/ali/prompt-1-dashboard-ui` | `docs/ai-reports/ali/AI-029-prompt-1-dashboard-ui.md` |
| Ali | AI-030 / P2 | File Manager search/sort/selection/actions and UI states; depends on KH-014 and SA-001 contracts | `ai/ali/prompt-2-file-manager-interactions` | `docs/ai-reports/ali/AI-030-prompt-2-file-manager-interactions.md` |
| Ali | AI-031 / P4 | Operations UI/details/progress and supported retry/cancel/error actions; depends on KH-016 | `ai/ali/prompt-4-operations-ui` | `docs/ai-reports/ali/AI-031-prompt-4-operations-ui.md` |
| Salem | SA-001 / P2 | Verify real OpenList API/auth/session/error/cancellation contract; no guessed routes or fields | `ai/salem/prompt-2-openlist-integration` | `docs/ai-reports/salem/SA-001-prompt-2-openlist-integration.md` |
| Salem | SA-002 / P3 | Destructive duplicate-cleanup safety, confirmation, path visibility, revalidation, partial failure and last-copy protection | `ai/salem/prompt-3-duplicate-safety` | `docs/ai-reports/salem/SA-002-prompt-3-duplicate-safety.md` |

### الترتيب العام الملزم
- P1: KH-013 + AI-029.
- P2: KH-014 + SA-001 + AI-030.
- P3: KH-015 + SA-002.
- P4: KH-016 + AI-031.
- P5: KH-017.
لا يبدأ أي مالك تنفيذ Prompt لاحق قبل اكتمال وتسليم جميع مهام Prompt السابق للمراجعة. يبدأ التالي تلقائياً فور إغلاق البوابة، دون طلب ACK جديد. يسمح بالقراءة والتحليل غير المعدل للكود أثناء انتظار dependency فقط. داخل Prompt الواحد، تُنسق ملفات الملكية الحصرية ولا يوجد تعديل متزامن على ملف مشترك.

### الحفاظ على التنفيذ المدمج ومنع التكرار
- هذه مهام gap-closure وليست إعادة بناء. افحص main وكل PR مدمج/مفتوح قبل التنفيذ، ونفذ الفجوات المثبتة فقط.
- حافظ على التنفيذ المدمج في PRs #23/#27 Dashboard، #29/#33 File Manager، #37 Duplicate safety، #30/#38/#87 Operations، و#36 More.
- PR #86 مغلق وغير مدمج؛ مرجع تاريخي فقط. لا تدمج فرعه القديم؛ أعد تنفيذ أي gap مثبتة على فرع جديد.
- قبل الكود: أرسل إلى Issue #77 قائمة ملفات دقيقة، dependency contract، والاختبارات الآلية المسموح بها. عند تداخل حقيقي، أوقف الجزء المتداخل فقط وسجل [BLOCKED].
- تقارير علي حصراً في `docs/ai-reports/ali/`، خالد في `docs/ai-reports/khaled/`، سالم في `docs/ai-reports/salem/`.

### سياسة الاختبارات
- Prompts 0–16: CI الآلي لكل PR (compile, Android Lint, Unit/Robolectric, Debug build) يظل إلزامياً؛ يجوز إضافة regression tests مرتبطة بالتغيير لحماية السلوك.
- لا اختبارات جهاز Android فعلي، أو SAF provider حي، أو OpenList live، أو playback واقعي، أو تثبيت/ترقية/استعادة على جهاز ضمن Prompts 0–16. تبقى هذه البنود NOT_RUN حتى Prompt 17.
- Prompt 17 هو QA/verification النهائي فقط، دون feature coding أو redesign أو تغييرات إنتاجية. يجمع instrumentation/UI/device/live SAF/OpenList/playback/install-upgrade/backup-restore/data-preservation/signing/release-artifact checks. كل finding يعود إلى مالك Prompt الأصلي في PR إصلاح مستقل، ثم يعاد الاختبار.
- لا يعتبر CI أو Robolectric بديلاً عن الاختبار الواقعي ولا يُدّعى نجاح اختبار لم يُنفذ.

### بوابات التسليم
لكل مهمة فرع وPR وتقرير منفصل، قائمة ملفات متفق عليها، self-review كامل، CI على exact final HEAD، وتحقق من عدم فقد البيانات أو كشف الأسرار أو كسر الهوية/التوقيع/قاعدة البيانات/OpenList/RTL. لا self-approval ولا merge من المنفذ. سالم وحده يقرر ACCEPTED / CHANGES_REQUIRED / REJECTED والدمج النهائي.


## تصحيح حالة AI-023 بعد الدمج — 2026-12-10

- PR #149 / AI-023 قُبل كتقرير تسوية فقط بعد مراجعة سالم ودمج بدمج عادي عند `6595b5e314e8abb80e4876390168b1b0b54f28ad`.
- Exact-head CI #48546343962 SUCCESS على `273f3c5bae6b56d8c859df06e09fa1a581ab9789`؛ Debug artifact #16405244872 (3,878,952 bytes). Signed Release SKIPPED في PR workflow.
- لا تغييرات تطبيقية في #149. تبقى فجوتا KH-010 فقط ضمن ملكية خالد: UI Add Favorite للملف/المجلد، وRecent row metadata assertions للـlabel/kind/account/path/opened timestamp.
- AI-023 لم يعد مهمة نشطة؛ لا يبدأ AI-029 قبل إغلاق KH-003/#136 وKH-005/#146 ومراجعة توثيقات سالم PR #151، ثم بوابة Prompt 1.
- آخر main بعد الدمج: `6595b5e314e8abb80e4876390168b1b0b54f28ad`؛ يجب إعادة التحقق من CI على هذا SHA قبل تسجيل main post-merge PASS.


## نتيجة Main CI بعد دمج AI-023 — 2026-12-10

[VERIFIED] Main SHA `6595b5e314e8abb80e4876390168b1b0b54f28ad` اجتاز CI #48548706061 بنجاح: Android scope guard، Lint، Unit/Robolectric، Debug APK، وSigned Release APK كلها PASS. Debug artifact #16407102470 (3,875,845 bytes)؛ Release artifact #16406142302 (2,673,193 bytes). هذه نتيجة main exact SHA وليست اختبار هاتف فعلي أو OpenList/SAF live؛ تبقى تلك الاختبارات NOT_RUN حتى Prompt 17.


## تصحيح حوكمة الفريق — إعادة تفعيل سعود، 2026-12-11

[VERIFIED] أعيد تفعيل سعود بتكليف سالم المسجل في GitHub Issue #77 comment 7621400268. نطاقه الجديد SD-006..SD-010 تدقيق READ-ONLY لPrompts 6 و8 فقط، بفروع مستقلة ai/saud/<prompt>-<task> وتقارير docs/ai-reports/saud/. لا يبدأ تعديل التطبيق أو الاختبارات قبل مراجعة سالم للتقارير وإصدار تكليف تنفيذ محدد.

- SD-006: Prompt 6 scan engine correctness/failure semantics.
- SD-007: Prompt 6 backup execution/atomicity/scheduling.
- SD-008: Prompt 8 backup contents/credentials/privacy.
- SD-009: Prompt 8 restore atomicity/rollback/data preservation.
- SD-010: Prompt 8 format/encryption/compatibility.

SD-001..SD-005 القديمة ليست عائدة؛ نُقلت ملكيتها إلى خالد تحت KH-008..KH-012. لا يعيد سعود تنفيذ Prompt 10/11/14/15/16 ولا يلمس نطاقات خالد KH-014 وما بعدها أو AI-032 أو PR #160. لكل مهمة تقرير وPR منفصل، والحالة SUBMITTED/UNDER_PRIMARY_REVIEW فقط؛ القبول والدمج لسالم حصراً. التنسيق الرسمي في Issue #77.

## [2026-12-11] قرار المالك — التوازي الكامل واستبدال طابور سعود

[VERIFIED] سجل مالك المشروع في Issue #77 comment 7621591125 سياسة تنفيذ متوازية لعلي وخالد وسعود. يبدأ كل منفذ مهامه المستقلة دون انتظار الآخرين أو ACK/قبول سالم، ويمكنه فتح فروع متعددة إذا لم تتداخل الملفات. عند dependency حقيقية يتوقف adapter/الربط المعتمد عليها فقط، وتستمر الأجزاء المستقلة باستخدام fixtures/fakes اختبارية موثقة. لا تعديل متزامن على الملف نفسه.

### علي
- يكمل AI-032 / PR #171 مع تحديث التقرير وCI على exact HEAD الحالي، ثم يكمل AI-029 وAI-030 وAI-031 فقط إذا بقي أي منها غير مكتمل، بعد فحص الفروع/PRs لمنع تكرار العمل المدمج.
- يسمح بإنجاز UI/presentation/tests المستقلة بfixtures دون انتظار عقود خالد؛ لا يلمس ملفات backend أو KH-014..KH-017 أو الملفات المشتركة خارج allowlist.
- لا يبدأ Prompt 17 قبل اكتمال بوابته.

### خالد
- يكمل KH-014 وKH-015 وKH-016 وKH-017 بالتوازي على فروع مستقلة عندما تكون الملفات غير متداخلة.
- KH-014 يحتفظ حصراً بملفاته المصرح بها في Issue #77 comment 7620214799.
- لا يكتب بالتزامن على MainActivity/Sections/SideDrawer أو OperationQueue أو ScanEngine؛ يعزل كل نطاق في ملفات/طبقات مملوكة أو يسجل [BLOCKED] للجزء المتداخل فقط.
- يحافظ على SA-002 ولا يعيد تنفيذ منطق الحذف الآمن المدمج.

### سعود — القائمة الجديدة الملزمة (3 مهام فقط)
القائمة السابقة SD-006..SD-010 ذات الخمس مهام superseded. القائمة الحالية:
1. SD-006 / Prompt 6: Scan Engine correctness & failure semantics. التقرير: docs/ai-reports/saud/SD-006-prompt-6-scan-correctness.md.
2. SD-007 / Prompt 6: Backup execution, atomicity & scheduling. التقرير: docs/ai-reports/saud/SD-007-prompt-6-backup-execution.md.
3. SD-008 / Prompt 8: Backup/Restore integrity, privacy & compatibility (يجمع نطاقات الخصوصية والذرية والتراجع والتوافق السابقة). التقرير: docs/ai-reports/saud/SD-008-prompt-8-backup-restore-integrity.md.
- الثلاث مهام تدقيق READ-ONLY؛ لا تعديل تطبيق/اختبارات في هذه المرحلة. كل تقرير على فرع وPR مستقل، ويمكنه بدء المهمة التالية دون انتظار مراجعة السابقة. SD-009 وSD-010 لم تعودا مهمتين مستقلتين؛ محتواهما ضمن SD-008.
- تقارير سعود حصراً docs/ai-reports/saud/، وفروعه ai/saud/<prompt>-<task>.

### دفعة الدمج
سالم يؤجل بدء الدمج النهائي إلى أن يعلن علي وخالد وسعود اكتمال كل مهامهم المسندة وتسليم PRs والتقارير وCI. أثناء التنفيذ يجوز لسالم متابعة الفروع، مراجعة diff وإرسال ملاحظات مبكرة وتحديث الوثائق، دون بدء الدمج. بعد اكتمال الدفعة يراجع كل PR كاملاً ويدمج واحداً في كل مرة بدمج عادي، مع Main CI SUCCESS على كل merge SHA قبل التالي. لا self-approval أو merge من المنفذين.

### بوابات الجودة والثوابت
كل PR مستقل وله self-review واختبارات مناسبة وCI على exact HEAD وتقرير محدث. لا merge قبل مراجعة الكود والبيانات والأمان والتوافق. لا حذف لفروع/تقارير تاريخية، ولا force-push/rebase. تحافظ جميع المهام على applicationId/namespace/signing/version وDB/migrations وبيانات المستخدم وOpenList/auth/session واللغتين وRTL. Prompt 17 وحده يملك اختبارات الجهاز/SAF/OpenList الحية/playback/install-upgrade/restore الواقعية؛ تبقى NOT_RUN قبل تنفيذها فعلياً.


## [2026-12-11] قرار المالك — التوازي الكامل واستبدال طابور سعود

[VERIFIED] Issue #77 comment 7621591125 هو المرجع الحاكم: علي وخالد وسعود ينفذون بالتوازي، ولا ينتظر أي منفذ الآخر أو ACK/قبول سالم لبدء مهمة مستقلة. يمكن فتح فروع متعددة لكل مالك إذا لم تتداخل الملفات. عند dependency يتوقف الربط المعتمد عليها فقط، وتستمر الأجزاء المستقلة باستخدام fixtures/fakes اختبارية موثقة. لا تعديل متزامن على الملف نفسه.

- **علي:** يكمل AI-032 / PR #171 مع تحديث التقرير وCI على exact HEAD، ثم يكمل AI-029/AI-030/AI-031 فقط إن بقيت غير مكتملة بعد فحص PRs والفروع. يسمح بإنجاز UI/presentation/tests المستقلة بfixtures دون انتظار عقود خالد؛ لا يلمس backend أو KH-014..KH-017 أو الملفات المشتركة خارج allowlist. Prompt 17 يظل محجوباً حتى اكتمال Prompts 0–16.
- **خالد:** يكمل KH-014..KH-017 بالتوازي على فروع مستقلة متى لم تتداخل الملفات. KH-014 يلتزم بتكليف Issue #77 comment 7620214799. لا كتابة متزامنة على MainActivity/Sections/SideDrawer أو OperationQueue أو ScanEngine؛ اعزل الملفات أو سجل BLOCKED للجزء المتداخل. لا تعِد منطق الحذف الآمن المدمج في SA-002.
- **سعود — ثلاث مهام فقط:** القائمة السابقة SD-006..SD-010 superseded. SD-006 Prompt 6 scan correctness (docs/ai-reports/saud/SD-006-prompt-6-scan-correctness.md)؛ SD-007 Prompt 6 backup execution/atomicity/scheduling (docs/ai-reports/saud/SD-007-prompt-6-backup-execution.md)؛ SD-008 Prompt 8 backup/restore integrity/privacy/compatibility (يجمع الخصوصية والذرية والتراجع والتوافق؛ docs/ai-reports/saud/SD-008-prompt-8-backup-restore-integrity.md). كلها تدقيق READ-ONLY، لكل مهمة فرع وPR مستقل، ويبدأ التالية دون انتظار مراجعة السابقة. SD-009/SD-010 لم تعودا مهام منفصلة.
- تقارير سعود حصراً docs/ai-reports/saud/؛ فروعه ai/saud/<prompt>-<task>. تقارير علي في docs/ai-reports/ali/، خالد في docs/ai-reports/khaled/، سالم في docs/ai-reports/salem/.

**دفعة الدمج:** سالم يؤجل بدء الدمج النهائي حتى يعلن علي وخالد وسعود اكتمال كل مهامهم وتسليم PRs والتقارير وCI. أثناء التنفيذ يمكنه المراقبة والمراجعة المبكرة وإرسال الملاحظات وتحديث الوثائق دون دمج. بعد اكتمال الدفعة يراجع كل diff وCI exact HEAD ومخاطر البيانات والأمان والتوافق، ثم يدمج PR واحداً في كل مرة بدمج عادي وينتظر Main CI SUCCESS على كل merge SHA قبل التالي. لا self-approval أو merge من المنفذين.

تظل الثوابت: applicationId/namespace/signing/version وDB/migrations وبيانات المستخدم وOpenList/auth/session واللغتان وRTL؛ لا حذف للتاريخ أو force-push/rebase. اختبارات الجهاز وSAF/OpenList الحية وplayback/install-upgrade/restore الواقعية تبقى NOT_RUN حتى Prompt 17 والتنفيذ الفعلي.


---

## تحديث الأدوار والحالة الفعلية — 2026-12-11

### الصلاحيات الحالية
- **سالم:** قائد المشروع ومديره؛ يحدد الأولويات، يراقب التقدم، يراجع كل PR مستقلاً بعد اكتمال دفعة الفريق، ويصدر ACCEPTED / CHANGES_REQUIRED / REJECTED ويملك الدمج النهائي. لا ينفذ مهام علي أو خالد أو سعود نيابة عنهم ولا يعدل فروعهم.
- **علي:** منفذ مستقل لطابوره، يرفع PR وتقارير واختبارات وCI exact-head؛ لا يعتمد أو يدمج عمله.
- **خالد:** منفذ مستقل لطابوره؛ يستمر في المهام المستقلة المصرح بها دون انتظار مراجعة مهمة أخرى، مع احترام dependencies وملكية الملفات.
- **سعود:** منفذ مستقل لمهام SD-006..SD-008، يرفع PR وتقارير ونتائج CI، ولا يعتمد أو يدمج عمله.
- يمنع التعديل المتزامن على الملف نفسه. عند ظهور تداخل، يثبت المالك والـallowlist ويصلح صاحب المهمة تغييره.

### الحالة الحية
| المالك | PRs المفتوحة في دفعة 2026-12-11 | الحالة |
|---|---|---|
| علي | #171 / AI-032 | Draft/Open، exact-head CI SUCCESS، مراجعة سالم لم تبدأ كقرار قبول |
| خالد | #172 / KH-014، #176 / KH-015، #177 / KH-016، #178 / KH-017 | مفتوحة؛ exact-head CI SUCCESS للأربعة؛ #178 محجوب عند host/UI wiring |
| سعود | #179 / SD-008، #180 / SD-006، #181 / SD-007 | مفتوحة؛ exact-head CI SUCCESS للثلاثة؛ يلزم توضيح تعارض نطاق READ-ONLY مع تغييرات الكود |

لا تعني حالة SUBMITTED أو CI SUCCESS أن المهمة ACCEPTED أو أن Prompt اكتمل.

### قاعدة الدمج
لا دمج حتى إعلان علي وخالد وسعود اكتمال طوابيرهم وتسليم جميع PRs والتقارير ونتائج CI. بعد ذلك يراجع سالم كل diff والاختبارات وCI على exact HEAD والتوافق وسلامة البيانات والأمان؛ ثم يدمج PR واحداً في كل مرة وينتظر Main CI بعد كل دمج.


## تصحيح الحالة الحية — 2026-12-11 (لقطة ما بعد دفعة CI)

[VERIFIED] Current main: `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`; Main CI run `48780177959` SUCCESS على exact SHA، بما يشمل Lint وUnit/Robolectric وDebug APK وSigned Release APK.

لوحة التقدم التفصيلية، مصفوفة Prompts 0–16، أعداد المالكين، روابط PRs، والتعارضات موثقة في [`docs/ai-reports/salem/SA-PROGRESS-DASHBOARD-2026-12-11.md`](../docs/ai-reports/salem/SA-PROGRESS-DASHBOARD-2026-12-11.md).

ملخص الدفعة: 14 مهمة مسندة (KH-013..017، AI-029..032، SA-001..002، SD-006..008)، منها 6 مدمجة و8 مسلّمة في PRs مفتوحة. PRs المفتوحة: #171، #172، #176، #177، #178، #179، #180، #181. لكل واحدة تشغيل CI بديل ناجح على exact HEAD المسجل في لوحة التقدم؛ لا يعني ذلك قبولها.

- علي: 4 مهام؛ 3 مدمجة (#156/#159/#161)، وAI-032/#171 مسلّمة.
- خالد: 5 مهام؛ KH-013/#155 مدمجة، وKH-014..KH-017 (#172/#176/#177/#178) مسلّمة.
- سعود: 3 مهام؛ SD-006..SD-008 (#180/#181/#179) مسلّمة. **[BLOCKED — scope reconciliation]** آخر قرار موثق يصف هذه المهام READ-ONLY audits، بينما PRs الحالية تعدّل كود الإنتاج؛ يلزم تفويض أحدث وصريح أو تعديل نطاق التسليم قبل القبول.
- سالم: SA-001/#157 وSA-002/#162 مدمجتان؛ SA-003/#175 تقرير بنية تحتية منفصل وما زال مفتوحاً.

[VERIFIED] لا يظهر تداخل مباشر في ملفات diff الحالية بين AI-032 وKH-017؛ KH-017 حجب نقطة host/navigation فقط، لا catalog المستقل. تستمر مهام علي وخالد غير المتداخلة بالتوازي. لا تعديل على فروعهم أو تقاريرهم من سالم.

الطوابير التاريخية المستبدلة: KH-006..KH-012 وAI-024..AI-026 وSD-009..SD-010 (12 IDs)؛ لا تُعاد ولا تُحذف فروعها وتقاريرها. Prompt 17 NOT STARTED؛ اختبارات الجهاز وSAF/OpenList live وplayback وinstall/upgrade/restore الواقعية تبقى NOT_RUN.

**قرار الدمج:** لا دمج حتى إعلان اكتمال طوابير علي وخالد وسعود وتسليم جميع التقارير والـPRs وCI؛ بعد ذلك مراجعة diff كامل ودمج PR واحد في كل مرة مع Main CI SUCCESS بعد كل دمج.


## أحدث متابعة إدارية — 2026-12-11 / 20:32 UTC

المرجع التفصيلي المحدّث: [تقرير المتابعة الإدارية](docs/ai-reports/salem/SA-ADMIN-FOLLOWUP-2026-12-11.md)؛ والتسليم الحالي في `docs/STATUS_HANDOFF_2026-12-11_AR.md`.

[VERIFIED] main `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23` وMain CI #48780177959 SUCCESS على exact SHA. CI توثيق سالم PR #160 (#48868990829) وSA-003 PR #175 (#48869119319) SUCCESS على source HEADs المسجلة؛ artifacts موثقة في التقرير.

دفعة التنفيذ: 14 مهمة (6 مدمجة، 8 PRs مفتوحة: #171/#172/#176/#177/#178/#179/#180/#181). كل الثمانية لها relay CI SUCCESS على exact PR HEAD الحالي؛ هذا لا يعني قبولاً.

- علي: AI-032/#171 PR body صحيح؛ تقريره يحتاج مزامنة exact HEAD/run/artifact.
- خالد: #172/#176/#177 PR body/report قديم؛ #178 body صحيح وتقريره قديم. KH-017 host wiring يحتاج `MainActivity.kt` المملوك حالياً ضمن KH-014/#172، وليس AI-032؛ لا يوجد تداخل مباشر مع ملفات علي.
- سعود: التكليف الحاكم SD-006..SD-008 READ-ONLY audits، بينما #179/#180/#181 تعدّل كود التطبيق والاختبارات؛ الحالة BLOCKED — scope mismatch، ولا قبول أو دمج قبل تسوية النطاق.
- لا يوجد إعلان اكتمال شامل لطوابير الفريق؛ المراجعة النهائية والدمج لم يبدآ. Prompt 17 NOT_STARTED والاختبارات الواقعية NOT_RUN.

لا يغيّر هذا التحديث ملكية فروع الفريق، ولا يجيز لسالم تعديل تقاريرهم أو كودهم. صاحب كل مهمة يحدث تقريره ووصف PR ويعيد CI على report-bearing HEAD الجديد.


## قرار المالك الحاكم — استقلال المنفذين الثلاثة وتصحيح نطاق سعود (2026-12-11)

[OWNER-CONFIRMED] علي وخالد وسعود ثلاثة منفذين مستقلين ومتوازيين، وليس سعود تابعاً أو منفذاً مشروطاً بإنهاء الآخرين. لكل واحد منهم:
- طابور مهام مستقل موثق باسمه، ويواصل جميع المهام المصرح بها تلقائياً دون انتظار ACK أو قبول/مراجعة سالم لمهمة مستقلة سابقة.
- فروع وPRs وتقارير مستقلة، وملكية واضحة للملفات؛ لا يكتب منفذان في الملف نفسه بالتزامن.
- مسؤولية التنفيذ وself-review والاختبارات والتقرير وCI على exact final HEAD، وإعلان QUEUE_COMPLETE عند إنهاء كل ما كُلّف به.
- حرية مواصلة كل جزء مستقل غير متعارض حتى إذا كان جزء تكاملي بعينه [BLOCKED] بسبب dependency أو ملكية ملف.

**تصحيح قرار سعود:** استقلال سعود كمنفذ مستقل حقيقة حاكمة، ويُلغى أي فهم إداري سابق يصوره كمنفذ أدنى أو يجعله ينتظر علياً أو خالداً. لكن الاستقلال لا يوسّع نطاق مهمة بعينها تلقائياً: التكليف الحالي SD-006/SD-007/SD-008 كما هو مسجل في Issue #77 comment 7621591125 هو READ-ONLY audit؛ لذلك تبقى هذه المهام الثلاث تدقيقاً وتوثيقاً فقط، ولا تمنح بذاتها إذناً لتعديل production code أو tests. يستطيع سعود إكمالها بالتوازي وباستقلال، كما يستطيع تنفيذ أي مهام تنفيذية أخرى مستقلة يكلفه بها المالك صراحةً أو يضيفها إلى طابوره. لا يُطلب منه إيقاف طابوره أو انتظار الآخرين بسبب هذا الحد الخاص بنطاق SD-006..008.

**تفسير PRs سعود الحالية:** نجاح CI لا يغير حدود التفويض. PRs #179/#180/#181 التي تحتوي تغييرات تنفيذية لا تصبح مصرحاً بها لمجرد أن سعود منفذ مستقل أو أن CI أخضر. لا يُطلب منه إتلاف عمله أو إعادة تنفيذه؛ تحفظ الفروع والـPRs والتقارير التاريخية كما هي، ويُفصل في قبول تغييرات التنفيذ بعد تفويض صريح يحددها. يواصل سعود الآن أعمال التدقيق المستقلة المصرح بها وأي مهام أخرى مستقلة سبق تكليفه بها، دون انتظار مراجعة أو دمج عمل غير مرتبط.

**قواعد الإدارة:** لا يغيّر سالم فروع المنفذين أو تقاريرهم ولا ينفذ مهامهم نيابة عنهم. لا توقف dependency إلا الجزء الذي يعتمد عليها. لا دمج قبل إعلان علي وخالد وسعود اكتمال طوابيرهم وتسليم PRs والتقارير ونتائج CI؛ وبعدها يراجع سالم كل PR مستقلاً ويملك وحده قرارات ACCEPTED / CHANGES_REQUIRED / REJECTED والدمج النهائي.

هذا الملحق يصحح أي صياغة سابقة توحي بأن علي وخالد وحدهما منفذان مستقلان، أو أن استقلال سعود يرفع تلقائياً قيد READ-ONLY عن مهام التدقيق الحالية.