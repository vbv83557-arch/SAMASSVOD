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


## تحديث إغلاق طوابير الفريق — 2026-12-14

- علي: `QUEUE_COMPLETE` وفق Issue #77 comment 7647411679؛ لا مهمة لاحقة مصرح بها حالياً.
- خالد: `QUEUE_COMPLETE` وفق Issue #77 comment 7647487867؛ تسليم KH-013..KH-017 موثق. #177 و#178 محفوظتان مغلقتين دون دمج واستُبدلتا بـ#208 و#206.
- سعود: `SAUD_SCOPE_TAKEOVER_COMPLETE` أعلنه سالم بتفويض المالك في comment 7693720973؛ لا يُنسب الإعلان إلى سعود شخصياً. #182–184 audits مدمجة، و#179–181 فروع تنفيذ تاريخية محفوظة.
- سالم يحتفظ بقرار ACCEPTED / CHANGES_REQUIRED / REJECTED والدمج النهائي. لا كتابة على فروع المنفذين.

آخر main `1838ab97a7ad5a0697141c353175529a6195f0e4`؛ Android CI #49283797063 وDynamic/CodeQL #49283795596 SUCCESS. الحالة التشغيلية الحالية في STATUS_HANDOFF_2026-12-14_AR.md.

## Owner-delegated remediation authority — 2026-12-14

The owner explicitly delegated Salem to repair PRs #209 and #201. This narrow exception applies only to those two branches and directly related reports/metadata. It does not authorize changes to any other agent branch. Use normal merge commits only; no rebase, force-push, or direct main writes. Full review, exact-head CI, and post-merge Main CI remain required.


---

## Post-merge status correction — PR #209 and SD-006 / PR #201 (2026-12-14)

**Operational checkpoint:** production `main` at `ddeb12ce28d9f05c6c3341a6ac8ceaa457924e03`, immediately after SD-006 merge and before this documentation-refresh PR. This SHA is an as-of checkpoint, not a claim about the future merge SHA of this documentation update.

### PR #209 — SAH-009
- Merged to main at `1ad2a863bebfdd3d4433cb289259f26b1946b9b5`.
- Exact PR head `32aee4306f0cce92b056aefd2b0c64792a87f28b`: Android PR #49288516304 SUCCESS; Android Push #49288508598 SUCCESS; Dynamic/CodeQL #49288508008 SUCCESS.
- Post-merge main checks on `1ad2a863...`: Android Push #49289305899 SUCCESS and Dynamic/CodeQL #49289305065 SUCCESS.
- The handoff and project status files in that merge were documentation-only; this addendum corrects their now-historical main pointer.

### SD-006 / PR #201
- Salem's owner-delegated full review disposition: ACCEPTED.
- Exact report-bearing PR head `2edbfbffbf846a3789113cf6e7b8f04fdce6baa4`: Android PR #49289490441 SUCCESS; Android Push #49289477617 SUCCESS; Dynamic/CodeQL #49289479445 SUCCESS. Signed Release was SKIPPED by PR policy.
- Merged to main at `ddeb12ce28d9f05c6c3341a6ac8ceaa457924e03`.
- Post-merge Main CI on that exact merge SHA: Android Push #49290302344 SUCCESS (Lint, Unit/Robolectric, Debug APK and Signed Release APK); Dynamic/CodeQL #49290300361 SUCCESS.
- SD-006 changes remain limited to scanner/service lifecycle, atomic root-scoped inventory/fingerprint publication, regression tests and the task report. No schema/migration, applicationId, namespace, signing, OpenList/auth/session, account credential or user-data format changes.

### Team and remaining work
- Ali: QUEUE_COMPLETE. Khaled: QUEUE_COMPLETE. Saud's SD-006..SD-008 scope was closed by Salem under owner delegation; this is not attributed as Saud's personal declaration.
- PRs #209 and #201 are closed/merged. Sync PRs #210/#211 synchronized current main into the SD-006 task branch; #212 synchronized the accepted SD-006 merge into this documentation branch. These sync PRs did not write to main.
- Preserve all historical branches and reports. #179/#180/#181 remain historical Saud execution PRs, not merge candidates. Open documentation snapshots #202/#204/#205 are based on an older main and are not current merge candidates. #187 security hardening and #188 Prompt 18 remain separate workstreams.
- Prompt 17 remains NOT_STARTED. Physical-device Android, live SAF provider, live OpenList/auth/session, playback, install/upgrade and real backup/restore remain NOT_RUN. CI/Robolectric is not a substitute.
- No local Gradle result or live/device result is claimed by this documentation reconciliation.

Salem remains the sole ACCEPTED / CHANGES_REQUIRED / REJECTED and merge decision authority. After any later merge, wait for Main CI on its exact merge SHA before the next merge.


## Salem live status — PR #187 post-merge and Prompt 18 gate (2026-12-14)

- Production `main` is `f83148e9f110ecc2365bcb1b9ce40eb0385ac2dc`, the squash merge of PR #187. PR #187 was accepted only for its bounded preventive `.gitignore` hardening; it does not prove that tracked/history secrets are absent or rotate credentials.
- Post-merge Android CI run [#49302440141](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49302440141) completed SUCCESS on this exact main SHA. Both jobs passed: Unit tests and debug APK; Signed release APK.
- Post-merge Dynamic/CodeQL run [#49302438395](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49302438395) completed SUCCESS on the same exact SHA. Analyze (java-kotlin) and Analyze (actions) passed.
- Team batch gate: Ali and Khaled are recorded QUEUE_COMPLETE; Saud SD-006..SD-008 scope was closed under Salem's owner delegation, not represented as Saud's personal declaration. Preserve all historical branches/reports.
- PR #188 / Prompt 18 remains OPEN and Draft, decision CHANGES_REQUIRED. Its head `85b0cfdedda7e2574850898934c286cf9a32980e` is based on `e73fa2e2ff26929c93de28d26a4d71dececdebb7`, and diverges from current main by 6 commits ahead / 19 behind (merge-base remains the old base). No independent review is recorded.
- Exact-head Android run [#48989498545](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48989498545) failed before runner allocation (`runner_id: 0`, empty steps, no retrievable job log). This is NOT an Android test/build failure diagnosis, but it is also NOT a passing validation. No Lint, Robolectric, Debug APK or Release result is claimed for PR #188.
- Preserve PR #188's useful workflow hardening (immutable action SHAs, least-privilege job permissions, checkout credential persistence disabled, fork artifact upload restriction, shorter debug artifact retention, and always-run release keystore cleanup). Reconcile the branch against current main without dropping these controls; then obtain independent review and exact-final-head CI.
- Public readiness remains NOT READY. Repository remains PRIVATE. Full-history/all-refs secret scanning, owner-approved LICENSE, verified SECURITY.md reporting contact, CODEOWNERS mapping, and external CircleCI disconnect verification remain open/not verified as applicable. Prompt 17 physical-device/live SAF/OpenList/auth/session/playback/install/restore QA remains NOT_RUN.
- No additional PR was merged in this cycle. The next merge still requires an independent full-diff review and exact-head checks, followed by Main CI on that merge SHA before another merge.


## Owner decision correction — repository visibility (2026-12-14)

[VERIFIED] The repository owner explicitly confirmed that changing SAMASSVOD to **Public** was intentional. GitHub's repository API reports `private=false` / `visibility=public`; this matches the owner's decision. Any earlier statement in this document saying the repository remains PRIVATE is superseded by this correction.

This visibility decision does **not** mean public-release readiness is complete. Full-history/all-refs secret scanning remains NOT RUN; LICENSE ownership/selection, verified SECURITY.md reporting contact, CODEOWNERS mapping, and external CircleCI disconnect verification remain open or not verified. Prompt 17 physical-device and live-service QA remains NOT_RUN. Do not claim these gates passed based only on repository visibility or CI.


## تصحيح تشغيلي حاكم بعد دمج PR #215 ومراجعة PR #216 — 2026-12-14

### main ونتائج ما بعد الدمج
- Production `main` الحالي عند `4625926cd33ad3d0b1f60d31ffbc06297e418539`، وهو Squash merge لـPR #215.
- Android CI على exact merge SHA: [run #49316914454](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49316914454) — SUCCESS.
- Dynamic/CodeQL على exact merge SHA: [run #49316911308](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49316911308) — SUCCESS.
- تم التحقق أن ref `main` يشير إلى SHA نفسه بعد اكتمال التشغيلين. هذه نتائج CI آلية فقط وليست اختبارات جهاز أو خدمات حية.

### PR #215
- ACCEPTED / MERGED بطريقة Squash عند `4625926cd33ad3d0b1f60d31ffbc06297e418539`.
- النطاق توثيقي فقط؛ لم تُحذف فروع أو تقارير تاريخية.

### PR #216 — Prompt 18 workflow hardening
- HEAD الذي تمت مراجعته: `619b916a945892d950fb530cc2bcc084df81b141`.
- موافقة SACM871 الرسمية مسجلة على هذا الرأس، ولا توجد review threads مفتوحة.
- Android PR [#49312287195](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49312287195)، Android Push [#49312275653](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49312275653)، وDynamic/CodeQL [#49312276237](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49312276237) كلها SUCCESS على exact HEAD أعلاه.
- قرار سالم: CHANGES_REQUIRED، ولا دمج. مقارنة الفرع مع main الحالي تُظهر DIVERGED: 4 ahead / 1 behind، وPR base ما زال يشير إلى `f83148e9f110ecc2365bcb1b9ce40eb0385ac2dc`.
- تقرير Public Readiness في PR #216 ما زال يحتوي عبارات متقادمة مثل `Keep repository PRIVATE` وادعاء PRIVATE، رغم أن GitHub يؤكد `visibility=public` وقرار المالك يجعل ذلك مقصوداً. توجد فقرة تصحيح لاحقة، لكن يجب إزالة الالتباس بسجل تصحيحي واضح دون حذف التاريخ.
- سُجلت ملاحظات سالم في محادثة PR #216 وIssue #77 comment 7703720541. لا يمكن لصاحب PR إرسال REQUEST_CHANGES على PR نفسه عبر GitHub؛ التعليق يسجل قرار CHANGES_REQUIRED. المطلوب: مزامنة الفرع مع main الحالي، تحديث التقرير ووصف PR، تشغيل Android PR + Push + Dynamic/CodeQL على exact HEAD الجديد، ثم إعادة طلب موافقة SACM871 على الرأس الجديد.

### الفريق والاختبارات والجاهزية العامة
- Ali: QUEUE_COMPLETE. Khaled: QUEUE_COMPLETE. نطاق Saud SD-006..SD-008 مغلق بتفويض سالم، وليس إعلاناً شخصياً من سعود.
- Prompt 17: NOT_STARTED. Physical-device Android، live SAF، live OpenList/auth/session، real playback، install/upgrade، وreal backup/restore: NOT_RUN.
- المستودع Public بقرار المالك؛ Public-release readiness ما زالت NOT READY. Full-history/all-refs secret scan NOT RUN؛ LICENSE ownership/selection، SECURITY.md reporting contact، CODEOWNERS mapping، وexternal CircleCI disconnect verification ما زالت مفتوحة/غير متحققة.
- PRs #202/#204/#205 وPRs الأقدم المبنية على قواعد main قديمة محفوظة كسجلات تاريخية، ولا تُدمج كـsnapshots قديمة. فروع #179/#180/#181 التاريخية محفوظة. لا حذف لفروع أو تقارير.

هذه الإضافة أحدث من أي وصف سابق في هذا الملف يتعارض معها، وتُستخدم كمرجع الحالة التشغيلية بعد دمج #215. لا دمج لـ#216 قبل إغلاق CHANGES_REQUIRED والمراجعة المستقلة وCI على exact final HEAD.


## تصحيح تشغيلي أحدث — دمج PR #216 وتحقق main بعد الدمج (2026-12-14)

[VERIFIED] أحدث production main هو `31853b99fcb6006dcf5512f49d7fb46b60edd727`، ناتج دمج PR #216 بطريقة Squash.
- PR #216 / Prompt 18: ACCEPTED وMERGED بعد مراجعة diff كاملة، موافقة مستقلة SACM871 على الرأس النهائي، فحص review threads وقواعد الحماية، ونجاح exact-head CI.
- PR #216 exact HEAD: `96307d5fe368a79e201c015578185a0534b87281`; Android PR #49323034970 SUCCESS، Android Push #49323009672 SUCCESS، Dynamic/CodeQL #49323009712 SUCCESS. Signed Release كان SKIPPED وفق سياسة أحداث PR/non-main.
- Post-merge main CI على exact merge SHA `31853b99fcb6006dcf5512f49d7fb46b60edd727`: Android CI #49324600572 SUCCESS وDynamic/CodeQL #49324598897 SUCCESS. لا يُستنتج من ذلك نجاح اختبارات الجهاز أو الخدمات الحية.
- تصحيح الرؤية: المستودع Public بقرار المالك الصريح. هذا لا يعني اكتمال Public-release readiness.

### PR #217 / SAH-012 — الحالة بعد المزامنة
- تمت مزامنة فرع سالم `ai/salem/sah-012-post-pr215-main-ci-status` مع main الحالي بدمج عادي ثنائي الوالدين، commit `33b3351b29dbfdc64bb5a4ce95f01f05769c6e96`، دون rebase أو force-push.
- PR #217 ما زال مفتوحاً وغير مدمج. محتواه توثيقي فقط؛ لا تغييرات تطبيقية أو اختبارات إنتاجية.
- تحديث هذه الوثائق والتقرير سيولد HEAD جديداً؛ لذلك لا تُنسب إليه نتائج CI السابقة. يلزم Android PR + Push + Dynamic/CodeQL على exact final HEAD، ثم موافقة مستقلة من SACM871 على آخر push ومراجعة سالم النهائية. لا دمج قبل ذلك.

### الطوابير والبوابات المتبقية
- Ali: QUEUE_COMPLETE. Khaled: QUEUE_COMPLETE. نطاق Saud SD-006..SD-008 مغلق بتفويض المالك عبر سالم، وليس تصريح إكمال شخصياً من سعود.
- Prompt 17: NOT_STARTED. Physical-device Android، live SAF، live OpenList/auth/session، real playback، install/upgrade، وreal backup/restore: NOT_RUN.
- Public-release readiness: NOT READY. Full-history/all-refs secret scan NOT RUN؛ اختيار/اعتماد LICENSE، جهة اتصال SECURITY.md، تعيين CODEOWNERS، والتحقق من فصل CircleCI الخارجي ما زالت مفتوحة أو غير متحققة.
- حافظ على كل الفروع والتقارير التاريخية. لا تغييرات على فروع الفريق أو ثوابت التطبيق/البيانات/التوقيع.


## تصحيح نتائج exact-head ومراجعة PR #217 — 2026-12-14

[VERIFIED] على report-bearing HEAD السابق `fbff5f12f0dbaf10f00f623548f9f14e6594bbda`:
- Android pull_request #49326365007: SUCCESS؛ Android Lint وRobolectric Unit Tests وDebug APK نجحت. Signed Release SKIPPED وفق سياسة PR.
- Android push #49326354401: SUCCESS؛ Lint وRobolectric وDebug APK نجحت. Signed Release SKIPPED وفق سياسة الحدث.
- Dynamic/CodeQL #49326354469: SUCCESS؛ Analyze (actions) وAnalyze (java-kotlin) نجحا.
- Main CI ما زال SUCCESS على exact main SHA `31853b99fcb6006dcf5512f49d7fb46b60edd727`: Android #49324600572 وDynamic/CodeQL #49324598897.

### مراجعة مستقلة وحالة PR
- فحص GitHub REST الخام للمراجعات يُظهر أن مراجعتَي SACM871 على HEAD السابق حالتهما DISMISSED؛ لا توجد موافقة APPROVED فعالة حالياً. قائمة review threads فارغة. لا يُعامل أي status normalized متعارض على أنه موافقة فعالة.
- يلزم طلب موافقة مستقلة جديدة على آخر HEAD بعد هذا التحديث.
- يوجد عدم اتساق في metadata الخاصة بـPR #217: base ref هو `main` لكن `base.sha` المعروض ما زال `4625926cd33ad3d0b1f60d31ffbc06297e418539`، بينما ref `main` الحالي هو `31853b99fcb6006dcf5512f49d7fb46b60edd727`.
- المقارنة المباشرة الموثوقة بين current main `31853b99...` وHEAD `fbff5f12...` تُظهر 15 commits ahead / 0 behind و7 ملفات توثيق فقط. ملف workflow `.github/workflows/android-ci.yml` وملف SA-PUBLIC-READINESS-ADDENDUM موجودان بالفعل على main وبـblob SHA مطابق لفرع PR؛ ظهورهما ضمن قائمة ملفات PR القديمة مرتبط بقاعدة المقارنة القديمة ولا يمثل اختلافاً حالياً عن main.
- لا دمج قبل تحديث هذا السجل، CI على الرأس الجديد، تحديث/تأكيد قاعدة PR على current main، وموافقة مستقلة فعالة على الرأس النهائي، ثم مراجعة سالم الكاملة.

### حدود الاختبارات والجاهزية
- Prompt 17: NOT_STARTED. اختبارات جهاز Android وSAF/OpenList/auth/session الحية والتشغيل والترقية والنسخ الاحتياطي/الاستعادة الواقعية: NOT_RUN.
- Public-release readiness: NOT READY رغم أن المستودع Public بقرار المالك؛ secret scan كامل التاريخ، LICENSE، SECURITY contact، CODEOWNERS، وفصل CircleCI الخارجي لم تُغلق بعد.
- هذه الإضافة توثيقية فقط، ولا تغيّر التطبيق أو فروع الفريق أو ثوابت الهوية والتوقيع والبيانات.


## تصحيح نهائي للحالة بعد اكتمال CI والتحقق من PR metadata — 2026-12-14

[VERIFIED] تم تحديث التحقق على GitHub بعد الفقرة السابقة، وكانت النتائج كما يلي:

### قاعدة PR والمقارنة المباشرة
- ref `main` الحالي: `31853b99fcb6006dcf5512f49d7fb46b60edd727`، وهو نفسه `base.sha` الذي يعيده GitHub حالياً لـPR #217. لذلك لم يعد هناك اختلاف فعلي في base metadata؛ الإشارة السابقة إلى `4625926...` أصبحت تاريخية/متقادمة وتم تصحيحها هنا.
- المقارنة المباشرة من current main `31853b99...` إلى HEAD السابق `43f41feae2bf5eec38e13c325e461d7e3180805e`: 22 commits ahead / 0 behind، و7 ملفات توثيق فقط. لا ملفات تطبيق أو workflow ضمن الفرق الحالي.

### exact-head CI — كل الفحوص المطلوبة ناجحة
على HEAD السابق `43f41feae2bf5eec38e13c325e461d7e3180805e`:
- Android pull_request #49328988370: SUCCESS — Android Lint، Debug APK، وRobolectric unit tests نجحت. Signed Release SKIPPED وفق سياسة PR.
- Android push #49328979334: SUCCESS — Android Lint، Debug APK، وRobolectric unit tests نجحت. Signed Release SKIPPED وفق سياسة الحدث.
- Dynamic/CodeQL #49328978467: SUCCESS — Analyze (actions) وAnalyze (java-kotlin) نجحا.
- هذه النتائج تخص هذا الرأس السابق فقط؛ أي تعديل توثيقي لاحق ينشئ HEAD جديداً ويتطلب CI جديداً عليه.

### المراجعة والقرار
- PR #217 ما زال OPEN وغير مدمج.
- طلب المراجعة المستقلة إلى SACM871 قائم. سجل GitHub الحالي لا يحتوي APPROVED فعالة؛ المراجعتان المسجلتان سابقاً DISMISSED. Review threads فارغة.
- لا يوجد blocker فني أو CI ظاهر في فرق التوثيق الحالي، لكن شرط المراجعة المستقلة لم يتحقق. قرار سالم: **UNDER_PRIMARY_REVIEW — NOT MERGEABLE** حتى وصول موافقة مستقلة فعالة على آخر HEAD، ثم إتمام مراجعة سالم النهائية.
- لا دمج الآن، ولا تغيير على main أو فروع الفريق.

### الحدود
- PR #217 توثيقي فقط؛ لا يثبت اختبارات هاتف حقيقي أو SAF/OpenList/auth/session الحية أو playback أو install/upgrade أو backup/restore الواقعية.
- Prompt 17 يبقى NOT_STARTED والاختبارات الميدانية المذكورة NOT_RUN.
- Public-release readiness يبقى NOT READY رغم أن visibility=public بقرار المالك؛ full-history/all-refs secret scan وLICENSE وSECURITY contact وCODEOWNERS والتحقق من CircleCI الخارجي ما زالت بوابات مفتوحة/غير متحققة.


## تصحيح نهائي لنتائج exact-head — PR #217 / SAH-012 (2026-12-14)

[VERIFIED] على report-bearing HEAD السابق `671f69c7a475cd9029a6147b597fe63905e7d879`، اكتملت الفحوص الثلاثة بنجاح:
- Android pull_request #49330218047: SUCCESS — Lint وRobolectric unit tests وDebug APK؛ Signed Release SKIPPED وفق سياسة PR.
- Android Push #49330200042: SUCCESS — Lint وRobolectric unit tests وDebug APK؛ Signed Release SKIPPED وفق سياسة push event.
- Dynamic/CodeQL #49330200613: SUCCESS — Analyze (actions) وAnalyze (java-kotlin).
- Production main `31853b99fcb6006dcf5512f49d7fb46b60edd727` ما زال على Android CI #49324600572 SUCCESS وDynamic/CodeQL #49324598897 SUCCESS.

هذه النتائج تخص HEAD `671f69c7...` فقط. هذا التحديث append-only ينشئ HEAD جديداً؛ لذلك لا تُنقل إليه نتائج CI السابقة، ويجب تشغيل Android PR + Push + Dynamic/CodeQL على exact final HEAD الجديد قبل أي قرار دمج.

PR #217 يبقى OPEN وغير مدمج. SACM871 ما زال المراجع المستقل المطلوب، والمراجعتان السابقتان DISMISSED ولا توجد موافقة APPROVED فعالة؛ review threads فارغة. لا دمج قبل CI على الرأس النهائي وموافقة مستقلة فعالة على آخر push ومراجعة سالم النهائية.

Prompt 17 يبقى NOT_STARTED؛ اختبارات الجهاز الفعلي وSAF/OpenList/auth/session والتشغيل والترقية والنسخ الاحتياطي/الاستعادة الواقعية تبقى NOT_RUN. Public-release readiness يبقى NOT READY حتى إغلاق full-history/all-refs secret scan وLICENSE وSECURITY.md contact وCODEOWNERS والتحقق من فصل CircleCI الخارجي.

## قرار المالك — استقلال سلطة سالم وإلغاء اشتراط SACM871 (2026-12-14)

[OWNER-AUTHORIZED POLICY]
- سالم هو المراجع الداخلي النهائي وصاحب قرارات المشروع لكل PR: `ACCEPTED` / `CHANGES_REQUIRED` / `REJECTED`، وصاحب قرار الدمج النهائي وفق بوابات الجودة والتسلسل المعتمدة.
- لا يُشترط طلب مراجعة أو موافقة من SACM871 أو أي حساب خارجي كشرط حاكم لقبول سالم أو دمجه. لا تطلبوا SACM871 كمراجع للمهام الحالية أو المستقبلية.
- يبقى فحص diff كاملاً، والاختبارات، وCI على exact HEAD، والتحقق الأمني/البياني/التوافقي، وفحوص حماية main، ونجاح Main CI وDynamic/CodeQL بعد كل دمج، إلزامياً. هذا القرار لا يعطل قواعد الحماية أو الاختبارات ولا يجيز الدمج لمجرد أن CI أخضر.
- لا يملك علي أو خالد أو سعود صلاحية قبول أعمالهم أو دمجها؛ يستمر كل منهم في نطاقه المستقل، وسالم لا يعدّل فروعهم أو ملفاتهم دون تفويض مالك محدد.
- موافقات SACM871 وتعليقاته وPRs والفروع والتقارير السابقة سجلات تاريخية؛ لا تحذف ولا تُرفض بأثر رجعي ولا تُستخدم كشرط اعتماد حالي. طلبات المراجعة النشطة إلى SACM871 يجب ألا تُنشأ. عند تاريخ هذا القرار لم يظهر أي طلب مراجعة نشط منه على PRs المفتوحة الـ22.
- فحص GitHub أظهر أن SACM871 يملك صلاحية `write` على المستودع. سحب صلاحية collaborator لم يكتمل من واجهة GitHub في هذه الدورة؛ أداة GitHub المتاحة لا تعرض عملية DELETE collaborator. لا تدّعِ أن الوصول أُلغي. على مالك المستودع إزالة `SACM871` من Settings → Collaborators (أو People) → Remove access، ثم إعادة فحص الصلاحية والتأكد من عدم وجود وصول عبر فريق/منظمة أو مفتاح deploy أو تطبيق GitHub منفصل.
- المستودع Public؛ إزالة صلاحية الكتابة لا تمنع القراءة العامة أو إنشاء forks وفق إعدادات GitHub. لا تشارك كلمة مرور المالك أو 2FA أو PAT أو SSH private keys أو جلسة المتصفح مع أي منفذ.
- هذا القرار لا يمنح سالم أو أي منفذ بيانات اعتماد حساب المالك الشخصية، ولا يحوّل صلاحية المستودع إلى صلاحية حساب شخصي.

هذا القسم أحدث وحاكم عند التعارض مع أي سياسة سابقة تطلب موافقة SACM871، بما فيها سياسة SAH-014. تُحفظ نصوص السياسات والتقارير التاريخية كما كُتبت؛ ويُعمل بهذا التصحيح ابتداءً من 2026-12-14.
