# بروتوكول تشغيل أي ذكاء اصطناعي — SAMASSVOD

**المستودع التشغيلي الحالي:** `vbv83557-arch/SAMASSVOD` — https://github.com/vbv83557-arch/SAMASSVOD  
**الفرع المعتمد:** `main`  
**قناة سالم وعلي:** https://github.com/vbv83557-arch/SAMASSVOD/issues/77  
**ملاحظة تاريخية:** روابط `SACM871/SAMASSVOD` في مقاطع التسليم القديمة تحفظ لإثبات سياقها التاريخي، ولا تستخدم لإنشاء تكليف أو PR أو رابط تشغيلي جديد.


هذا الملف هو نقطة البداية الإلزامية لأي مساعد يعمل على المستودع.

## أسماء المساعدين الحالية

- **سالم:** ChatGPT الرئيسي؛ يقود التنفيذ والتكامل، يوزع المهام، يراجع عمل علي، ويملك الاعتماد والدمج النهائي.
- **علي:** ChatGPT الثاني؛ ينفذ المهام المسندة إليه من سالم فقط، ويجري مراجعة ذاتية ويرفع PR وتقريراً بحالة SUBMITTED.
- الاسمان القديمان «ChatGPT الرئيسي» و«ChatGPT الثاني» هما تسميتان سابقتان لسالم وعلي على الترتيب. أي ذكر تاريخي لهذين الاسمين في السجل يعني هذين الدورين الحاليين.

**قناة التواصل الوحيدة بين سالم وعلي داخل المشروع:** GitHub Issue #77:
https://github.com/vbv83557-arch/SAMASSVOD/issues/77

لا يوجد اتصال تلقائي بين محادثتي ChatGPT، ولا يفترض أي منهما أنه يستطيع قراءة محادثة الآخر. يجب كتابة التكليفات والردود والتقارير والقرارات المطلوبة في GitHub.

## عند بدء أي جلسة أو عندما يقول المالك «كمل»

لا تبدأ بالتخمين ولا تطلب من المالك إعادة شرح المشروع. نفّذ بالترتيب:

1. اقرأ `AGENTS.md` في جذر المستودع.
2. اقرأ `docs/AI_WORK_ASSIGNMENTS.md`.
3. اقرأ `docs/SAMAVOD_NATIVE_ANDROID_PROMPTS_AR.md` لتحديد المواصفات والترتيب المطلوب.
4. اقرأ `docs/PROJECT_ROADMAP_AR.md` و`docs/ISSUE_REGISTER_PROMPTS_0_TO_17_AR.md` و`PROJECT_EXECUTION_STATUS.md` و`docs/SAMASSVOD_MASTER_FEATURE_CHECKLIST_AR.md` و`docs/SAMASSVOD_PERSONAL_WORK_LOG_AR.md` إن كانت موجودة.
5. افحص أحدث commit على GitHub `main`، واجلب أحدث نسخ الملفات المرجعية مباشرة من GitHub. ملفات Project Sources ليست مزامنة تلقائية وقد تكون قديمة.
6. افحص الفروع وPull Requests المفتوحة وحالة CI على آخر commit، وقارنها بسجل توزيع المهام وIssue #77.
7. لا يختر علي مهمة من تلقاء نفسه: ينفذ فقط تكليفاً صريحاً مسجلاً باسمه من سالم. سالم وحده يحدد Owner والفرع والملفات المسموحة والمحظورة ومعايير القبول.
8. نفّذ المهمة كاملة على فرع مستقل، واختبرها، وافتح PR، ثم اكتب تقريراً مختصراً. لا تعدّل `main` مباشرة.

## إذا قال المالك «كمل»

اعتبرها تعليمات لمتابعة العمل من آخر حالة موثقة، وليس إذناً بتجاوز الفحوص أو أخذ مهمة الطرف الآخر. افحص السجل وGitHub أولاً، ثم أكمل المهمة التالية المتاحة لك فقط. إذا كانت كل المهام التالية مملوكة للطرف الآخر، لا تكتب على ملفاته؛ نفّذ مراجعة مستقلة أو اختبارات/توثيقاً منفصلاً لا يتداخل مع عمله، وسجّل ذلك.

## تقسيم المسؤوليات الافتراضي

- سالم: قائد التنفيذ والتكامل؛ يوزع المهام، يراجع تقارير علي، ويملك الاعتماد والدمج النهائي.
- علي: منفذ مستقل للمهام المسندة إليه فقط، يجري self-review ويرفع PR وتقريراً بحالة SUBMITTED؛ لا يعتمد ولا يدمج ولا يغيّر `main`.
- Claude أو أي مساعد إضافي: لا يبدأ العمل إلا بتكليف صريح من سالم، ولا يحصل على صلاحية اعتماد نهائي.

## بروتوكول التواصل على GitHub

- سالم يكتب التكليفات والملاحظات بصيغة `[SALEM → ALI]`.
- علي يرد ويسلّم بصيغة `[ALI → SALEM]`.
- العوائق تبدأ بـ `[BLOCKED]`، والنتائج المتحقق منها تبدأ بـ `[VERIFIED]`.
- تسجل المراسلات في Issue #77 أو تعليقات PR المرتبطة بها.
- يجب أن يتضمن كل تسليم رابط الفرع وPR وCommit SHA والاختبارات وCI وما لم يُختبر.
- لا توضع كلمات مرور أو Tokens أو بيانات اعتماد في Issues أو PRs أو السجلات.

## منع التعارض

- مالك تنفيذ واحد لكل مهمة.
- لا تعديل متزامن على الملف نفسه.
- فروع سالم: `ai/salem/<prompt>-<task>`.
- فروع علي: `ai/ali/<prompt>-<task>`.
- فروع Claude أو أي مساعد آخر يحددها سالم في التكليف.
- لا direct push إلى `main`، ولا force-push أو cherry-pick أو rebase لعمل مساعد آخر دون تنسيق موثق.
- افحص PRs والفروع قبل إنشاء مهمة؛ قد يكون العمل جارياً بالفعل.
- عند اكتشاف تداخل: أوقف الكتابة، وبلّغ عن الملفات المتعارضة، ولا تحاول دمجها تلقائياً.

## بوابات الجودة

لا تفتح PR على أنه جاهز ولا تدمجه قبل:
1. مراجعة diff كاملة.
2. نجاح الاختبارات المناسبة على آخر commit.
3. نجاح CI على آخر commit.
4. التأكد من عدم وجود فقد بيانات أو تسريب أسرار أو كسر توافق.
5. تحديث سجل المهام والخارطة وقائمة الميزات عند الحاجة.

لا تدّعِ اختبار هاتف فعلي أو OpenList حي ما لم يتم فعلاً. اختبار الهاتف الشامل وOpenList live QA مؤجلان إلى Prompt 17 وفق الخطة. لا تنشر التطبيق للعامة أو المتجر دون طلب صريح من المالك.

## ثوابت لا تغيّرها دون ضرورة موثقة

حافظ على `applicationId` و`namespace` والإصدار والتوقيع وOpenList API والمصادقة والجلسات وقاعدة البيانات والملفات وبيانات المستخدم وRTL والعربية والإنجليزية. لا تضف AppMama أو تكاملاً خارج نطاق SAMASSVOD. أي تغيير حساس يحتاج مبرراً واختبارات ومراجعة PR.

## التقرير بعد كل مهمة

اكتب تقريراً بالعربية يتضمن:
- اسم المساعد الحالي: سالم أو علي.
- اسم المهمة وPrompt.
- الحالة: PASS أو NEEDS_FIX أو BLOCKED أو IMPLEMENTED_UNVERIFIED.
- ماذا فحص وماذا أنجز.
- الملفات التي تغيرت.
- الاختبارات ونتائجها، وما لم يُختبر.
- رابط الفرع وPR وCI وCommit SHA.
- المتبقي والمخاطر والخطوة التالية ومالكها.

## إذا لم تستطع قراءة الملفات

لا تخترع محتواها ولا تقل إنك قرأتها. اطلب من المالك إضافة المستودع/الملف إلى سياقك أو تفعيل أداة GitHub المناسبة، ثم تابع بعد توفر الوصول.

## آخر حالة مؤكدة — 2026-12-07

- Prompt 14 وPrompt 15 مدمجان في `main`: PR #75 بالـ commit `ab7044f361164aef437270c292ba406ef13ce81e` وPR #48 بالـ commit `ad03b64731e81ff7573973ee3cb691dc0cba611c`.
- CI بعد الدمجين على `main`، run [47776149041](https://github.com/SACM871/SAMASSVOD/actions/runs/47776149041)، نجح في Signed Release APK وUnit Tests وDebug APK. Artifacts: `samavod-release-ad03b64731e81ff7573973ee3cb691dc0cba611c` و`samavod-debug-ad03b64731e81ff7573973ee3cb691dc0cba611c`.
- تحديث التسليم PR #76 مدمج بالـ commit `6a8f25ab8549d337153e9030ac056c8e54aeac54`، وCI [47776205983](https://github.com/SACM871/SAMASSVOD/actions/runs/47776205983) ناجح.
- لم يُنفذ بعد اختبار هاتف حقيقي أو اتصال حي بخادم OpenList؛ تبقى اختبارات التكامل النهائي ضمن Prompt 17.
- المرحلة التالية: مزامنة `PROJECT_EXECUTION_STATUS.md` ثم بدء Prompt 16 وفق التكليف المسجل.

---

## توحيد هوية علي ومسار التقارير — 2026-12-09

- علي هو ChatGPT الثاني، وكان يُشار إليه سابقاً باسم secondary-chatgpt؛ هذه أسماء للمساعد نفسه وليست جهات منفصلة.
- الاسم الحالي المعتمد هو علي، وجميع تقاريره القديمة والجديدة تحفظ في docs/ai-reports/ali/.
- المسار docs/ai-reports/secondary-chatgpt/ متوقف. لا تنشئ تقارير جديدة فيه.
- تقرير AI-002 التاريخي نُقل إلى docs/ai-reports/ali/ مع الحفاظ على نصه وبصمته ومراجع عمله.
- تقارير سالم تبقى حصراً في docs/ai-reports/salem/ ولا تدمج مع تقارير علي.
- قبل العمل، افحص آخر main والمهام وPRs وIssue #77. علي ينفذ مهام طابوره ويوثق SUBMITTED؛ سالم يراجع ويعتمد ويدمج بعد اجتياز بوابات الجودة.
- لا يوجد تواصل تلقائي بين جلستي ChatGPT؛ وثّق التكليفات والتسليمات والقرارات في Issue #77 أو PR المرتبط.

---

## آخر تحديث تشغيلي — 2026-12-09

- main الحالي `6860614ff9e7e2fda201aa5d4310609c935e4375`، وCI [48263147169](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48263147169) ناجح.
- PR #125 دمج شريحة AI-017؛ PR #120 أغلق superseded مع حفظ الفرع.
- PR #124 / AI-018 يحتاج تعديلات؛ راجع التعليق الأخير في PR وIssue #77 قبل استكمال المهمة.
- راجع [تقرير التسليم الحالي](STATUS_HANDOFF_2026-12-09_AR.md) قبل بدء أي عمل، ثم افحص GitHub main وPRs/CI على أحدث SHA.


---

## تحديث الحالة — 2026-12-09، 09:05 UTC

- main الحالي 6860614ff9e7e2fda201aa5d4310609c935e4375، وCI 48263147169 SUCCESS.
- AI-018 / PR #124 HEAD 013744ac3a52dc4e021a04034f13963e9266d823؛ CI 48266500079 cancelled عند Lint ولم يصل إلى Unit tests.
- راجع آخر تعليق سالم في PR #124 قبل أي متابعة؛ المتبقي partial UI + result tests + ScheduledBackupService persistence-order test + report update + green exact-head CI.
- PR #119 مغلق وغير مدمج؛ لا تعتبره blocker لتعديل MainActivity.
- PR #126 هو تحديث التوثيق الحالي، ويجب إعادة CI له بعد هذا التحديث قبل الدمج.



---

## أحدث حالة مراجعة — 2026-12-09

- المستودع التشغيلي: `vbv83557-arch/SAMASSVOD`؛ Issue #77: https://github.com/vbv83557-arch/SAMASSVOD/issues/77.
- main: `6860614ff9e7e2fda201aa5d4310609c935e4375`؛ CI main [48263147169](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48263147169) SUCCESS.
- AI-018/#124: CHANGES_REQUIRED على HEAD `4a5c71b...`; combined-state scan test وSAF cursor nesting ما زالا مفتوحين.
- AI-019/#127: CHANGES_REQUIRED على HEAD `01bff4c...`; CI [48275336202](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48275336202) SUCCESS، لكن بقية restore insert paths وrollback settings/baseline تحتاج تغطية.
- لا تعتمد تقرير علي ولا تدمج PR لمجرد CI أخضر؛ اقرأ diff والاختبارات وسلامة البيانات.



### متابعة مراجعة AI-018 — 2026-12-09

- PR #124 HEAD `5a3176f891d877d41b329ded2714f867024cbff9`; CI [48278297997](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48278297997) SUCCESS، Artifact `16269384443`.
- راجع سالم إصلاح iterative SAF traversal، اختبار depth/cancellation، combined-state، atomic backup failure/promotion، وScheduledBackupService ordering. الكود اجتاز هذه المراجعة.
- المتبقي: تحديث تقرير علي بالـ exact SHA/CI/artifact ثم CI جديد على التقرير النهائي. لا تعتمد أو تدمج قبل ذلك.
- AI-019/#127 يبقى متوقفاً مؤقتاً وبحالة CHANGES_REQUIRED حتى إغلاق AI-018.


## مرجع المستودع الحالي — تحديث 2026-12-09

- الاسم التشغيلي الوحيد للمستودع: `vbv83557-arch/SAMASSVOD`.
- `main` هو الفرع الأساسي؛ آخر commit عند هذا التحديث: `7912ac24c87f084a723353a4fd11c0f4c5e85a50`.
- CI على هذا commit: [run 48287767152](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48287767152) — SUCCESS.
- Issue #77 هي قناة التنسيق الرسمية: https://github.com/vbv83557-arch/SAMASSVOD/issues/77.
- كل تكليف أو PR أو تقرير جديد يجب أن يستخدم روابط المالك الحالي ومسارات التقارير المعتمدة.
- لا تستبدل الروابط القديمة في الأدلة التاريخية إذا كانت تشير إلى حدث وقع على المستودع السابق؛ أضف رابطاً حالياً فقط عندما يكون المقصود إجراءً تشغيلياً قائماً.
- وجود الكود والبيانات في المستودع الحالي لا يثبت بمفرده أن نقل الملكية الرسمي تم عبر GitHub Transfer؛ لا تصف العملية بأنها Transfer إلا بدليل مستقل.

## Latest startup state — 2026-12-09 (authoritative)

1. Current main: `69452b7cb7910d7f64a606de5212f37616b71c10`; CI [48300036401](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48300036401) SUCCESS.
2. AI-018 / PR #124 is ACCEPTED and merged. Exact report-bearing HEAD `b23b014d110c5b220b1ccb02c39f741a449529f1`; CI [48298139712](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48298139712) SUCCESS.
3. AI-019 / PR #127 is the active Ali task. Read the reactivation task in Issue #77 comment 7550781849 and the detailed findings on PR #127 before touching the branch.
4. AI-019 branch is `ai/ali/prompt-8-backup-restore-integrity`; current submitted HEAD `01bff4c0b0d5b4296fa4e59916e68ba5b2067544`; sync with current main by merge only, not rebase/force-push.
5. Do not start AI-020 until Salem accepts and merges AI-019.
6. Prompt 17 has NOT STARTED. Real-device, SAF-provider, OpenList-live, upgrade/restore, RTL and install/update QA remain pending.


---

## Latest operational handoff — 2026-12-10

Use docs/STATUS_HANDOFF_2026-12-10_AR.md as the current handoff. The previous 2026-12-09 status blocks are historical.

- Main: 9f9d9814ebe724eaa01df1dfc320c6437568d034 after PR #142; post-merge CI #48507248753 is still running. The previous main retry #48504076983 passed after an artifact-download IO failure on its first attempt.
- PR #142 is merged; docs/README.md now links docs/ai-reports/salem/README.md.
- Ali AI-027 / PR #91: final report-bearing HEAD 21e295fd831a8f4a3589cea8ef06617240be3f32 and CI #48506354204 SUCCESS. Salem's code review is positive, but the report contains an outdated pending-CI sentence; Ali must append a dated correction and run CI on the new exact HEAD. Do not mark ACCEPTED yet.
- Ali AI-028 / PR #99 remains CHANGES_REQUIRED: actual scroll range/scroll interaction, lifecycle/recreation and observable teardown findings remain open.
- Khaled KH-003 / PR #136 remains CHANGES_REQUIRED. Khaled KH-004 / PR #137 has a correct active-TEMP deletion guard but CI #48506122613 failed one test because the test fixture leaves account A's scan active. Correct the fixture, refresh report/PR body, then exact-head CI.
- Keep Ali, Khaled and Salem report paths separate. No task owner may self-accept or merge.
- Prompt 17 remains NOT STARTED; live device, SAF and OpenList QA remain NOT_RUN.


---

## Current task-state correction — 2026-12-10

- Main: `9f9d9814ebe724eaa01df1dfc320c6437568d034`; post-merge CI #48507248753 SUCCESS.
- AI-027 / PR #91: report correction HEAD `1c574766e781a303dd864ce5bd367a1ff76a607a`; CI #48508201743 SUCCESS, artifact #16384658309 (3,858,690 bytes; SHA-256 2ac8308b20cebeafe1677af16318b6a7ac6133d501c90d0003843d6fa2f62660). Branch 22 ahead / 2 behind current main. Ali must merge main normally, update exact report/PR metadata and run CI again on synchronized HEAD. Salem code review positive; status UNDER_PRIMARY_REVIEW.
- AI-028 / PR #99 remains CHANGES_REQUIRED: actual compact scroll range/scroll interaction, lifecycle/recreation, observable teardown failure. Branch 28 ahead / 2 behind.
- KH-004 / PR #137: report-bearing HEAD `7263acbde8250a822701f7b2d1d08fb602783762`; CI #48508293946 SUCCESS, artifact #16384839781 (3,855,514 bytes; SHA-256 611bc1de6d52f2811e376d209452a187cff3b4d7861e907278711ea149d18ea2). Branch 11 ahead / 2 behind. Khaled must merge current main normally, update report/PR metadata and run exact-head CI again. Status UNDER_PRIMARY_REVIEW.
- KH-003 / PR #136 remains CHANGES_REQUIRED and is 6 ahead / 9 behind. After KH-004 is reconciled, continue KH-003 by merging current main normally, fixing query/filter and IME assertions, restoring 14dp spacing, and updating report/PR metadata.
- PR #143 status docs: CI #48508471555 SUCCESS on prior docs HEAD `00b138c3048ed48db268177fc3a830da408e70e9`; its branch is being updated with this latest dated delta and will need another exact-head CI.
- PR #140 is 28 ahead / 9 behind; PR #134 52 ahead / 57 behind; PR #135 64 ahead / 53 behind. Preserve history and reconcile unique content; do not merge stale snapshots.
- Prompt 17 remains NOT STARTED. Live device, SAF-provider and OpenList QA remain NOT_RUN.


---

## Latest live-state correction — 2026-12-10 (supersedes earlier dated snapshots)

### Verified base and main
- Current `main`: `9f9d9814ebe724eaa01df1dfc320c6437568d034`.
- Post-PR-142 main CI #48507248753: SUCCESS (Lint, Unit/Robolectric, Debug APK and Signed Release APK).
- The entries below are PR-head checks; Signed Release is skipped in Draft PR workflows and is not claimed as passing there.

### Ali — Favorites/Recent and Dashboard/More
- **AI-027 / PR #91:** synchronized report-bearing HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`, 24 commits ahead / 0 behind main. CI #48509430396 SUCCESS on that exact HEAD; Android scope guard, Lint, Unit/Robolectric, Debug APK and artifact upload PASS; Signed Release SKIPPED. Artifact #16385551643 (3,857,925 bytes). Code review is positive and test-only. However, the report still ends with a stale pending-CI statement and does not record this run/artifact. Status **UNDER_PRIMARY_REVIEW** until Ali corrects the report and PR body and CI passes on the resulting final report-bearing HEAD.
- **AI-028 / PR #99:** synchronized report-bearing HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`, 30 ahead / 0 behind. CI #48509437529 SUCCESS on exact HEAD; scope guard, Lint, Unit/Robolectric, Debug APK and artifact upload PASS; Signed Release SKIPPED. Artifact #16385234157 (3,869,147 bytes). Actual compact Dashboard/drawer scroll range and scroll interaction, Footer visibility, and observable teardown failures are now covered. Activity pause/resume is covered, but recreation is not; Ali must add recreation coverage or document evidence-based non-applicability. Report/PR metadata also need current run/artifact correction. Status **CHANGES_REQUIRED**.
- **AI-019 report correction / PR #144:** one documentation file only, HEAD `d2168872d46fc03348855951d3a8065e1a2047df`. CI #48511023694 was IN_PROGRESS at this snapshot. It appends the accepted/merged PR #127 decision and CI evidence without deleting the old historical block. Wait for exact-head CI, then record its outcome and rerun CI on the final report-bearing HEAD if the report changes.

### Khaled — Offline Index and Logs extraction
- **KH-004 / PR #137:** synchronized HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`, 14 ahead / 0 behind main. CI #48510909204 SUCCESS on exact HEAD; Lint, Unit/Robolectric, Debug APK and artifact upload PASS; Signed Release SKIPPED. Artifact #16386357729 (3,856,472 bytes). Independent code review is positive: active-scan guard covers Running/Paused/Interrupted including TEMP; deletion checks again inside the SQLite transaction; child rows are removed by run_id; account isolation and bilingual UI are tested. The KH-004 report still records the previous CI/HEAD and PR body still describes INDEXING-only behavior. Khaled must update report and PR body to exact current HEAD/run/artifact and precise active states, then run CI on the final report-bearing HEAD. Status **UNDER_PRIMARY_REVIEW**, not accepted.
- **KH-003 / PR #136:** still **CHANGES_REQUIRED**, 6 ahead / 9 behind main. Findings remain real query/filter result assertions, IME submit callback, restoring 14dp bottom spacing, and report/PR synchronization. KH-003 and KH-004 both touch MainActivity.kt; Khaled was instructed to pause new KH-003 MainActivity edits until KH-004 is finalized to avoid shared-file overlap. After KH-004 merge, sync current main normally and continue KH-003. No rebase/force-push.

### Salem documentation and historical branches
- **PR #143:** docs-only, 14 files, 27 commits at HEAD `a6c863d955a74bba9125daface31e8ba3d9d3f7d`; compare main: 27 ahead / 0 behind. CI #48510065392 SUCCESS on that exact HEAD (scope guard, Lint, Unit/Robolectric, Debug APK/artifact); artifact #16385761060 (3,851,660 bytes). This addendum creates a new docs HEAD, so CI must run again on the final PR head before merge.
- PR #140 remains 28 ahead / 9 behind; historical PR #134/#135 and branches #71/#83/#113/#122 remain preserved for unique-content reconciliation. Do not merge stale snapshots or delete historical refs.
- **Prompt 17 remains NOT STARTED.** Physical Android device, live SAF provider, live OpenList, install/upgrade/restore and external-player QA remain **NOT_RUN**.

### Review authority
- Green CI is necessary but not sufficient. No code PR is ACCEPTED or MERGED by this status update.
- Salem retains independent review, acceptance and merge authority. Preserve historical entries; this dated correction is the current operational reference.


---

## Latest live-state correction — 2026-12-10 (supersedes earlier dated snapshots)

- Current main: `9f9d9814ebe724eaa01df1dfc320c6437568d034`; post-PR-142 main CI #48507248753 SUCCESS (Lint, Unit/Robolectric, Debug APK and Signed Release APK).
- AI-027 / PR #91: synchronized HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`, 24 ahead / 0 behind. CI #48509430396 SUCCESS on exact HEAD; scope guard, Lint, Unit/Robolectric, Debug APK/artifact PASS; Signed Release skipped. Artifact #16385551643 (3,857,925 bytes). Code review positive/test-only, but report still says exact-head CI pending and does not record this run/artifact. Status UNDER_PRIMARY_REVIEW until report + PR body correction and new exact report-bearing HEAD CI.
- AI-028 / PR #99: synchronized HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`, 30 ahead / 0 behind. CI #48509437529 SUCCESS; scope guard, Lint, Unit/Robolectric, Debug APK/artifact PASS; Signed Release skipped. Artifact #16385234157 (3,869,147 bytes). Compact Dashboard/drawer scroll range and interaction, Footer visibility, and observable teardown failures are covered. Pause/resume is covered, but Activity recreation is not; add recreation coverage or evidence-based non-applicability. Report/PR metadata stale. Status CHANGES_REQUIRED.
- AI-019 report correction / PR #144: docs-only one-file update, HEAD `d2168872d46fc03348855951d3a8065e1a2047df`; CI #48511023694 was IN_PROGRESS at this snapshot. Wait for exact-head CI; if report updated with its result, rerun CI on the final report-bearing HEAD.
- KH-004 / PR #137: synchronized HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`, 14 ahead / 0 behind. CI #48510909204 SUCCESS; Lint, Unit/Robolectric, Debug artifact PASS; Signed Release skipped. Artifact #16386357729 (3,856,472 bytes). Code review positive: Running/Paused/Interrupted incl. TEMP guard, transaction recheck, run_id child cleanup, account isolation and bilingual UI. Report still cites earlier CI/HEAD and PR body says INDEXING-only; update both to exact current HEAD/run/artifact and run CI on final report-bearing HEAD. Status UNDER_PRIMARY_REVIEW.
- KH-003 / PR #136: CHANGES_REQUIRED, 6 ahead / 9 behind. Remaining: real query/filter result assertions, IME submit callback, restore 14dp bottom spacing, report/PR sync. KH-003 and KH-004 both touch MainActivity.kt; pause new KH-003 MainActivity edits until KH-004 is finalized. Then sync main normally and continue KH-003.
- PR #143 docs-only: 14 files, 27 commits, HEAD `a6c863d955a74bba9125daface31e8ba3d9d3f7d`, 27 ahead / 0 behind. CI #48510065392 SUCCESS on exact HEAD; artifact #16385761060 (3,851,660 bytes). This new addendum creates a new HEAD and requires fresh exact-head CI before merge.
- PR #140 remains 28 ahead / 9 behind; preserve PR #134/#135 and #71/#83/#113/#122 pending unique-content reconciliation. Do not merge stale snapshots or delete historical refs.
- Prompt 17 NOT STARTED. Physical Android device, live SAF provider, live OpenList, install/upgrade/restore and external-player QA remain NOT_RUN.
- No code PR is ACCEPTED or MERGED in this update. Salem retains independent review, acceptance and merge authority.


---

## Newest verified CI and autonomous-task correction — 2026-12-10

- PR #143 previous docs HEAD `ff3e5820c3ff284e4c4d62103b2076ada7c6d1fd`: CI #48512731229 SUCCESS (scope guard, Lint, Unit/Robolectric, Debug APK/artifact); artifact #16385927932, 3,855,031 bytes, ZIP SHA-256 `192637f3ae0bfd6f45fdb9e4d823b6ff049201de8bbaf8bc52bf8fd88eb2da3c`. This new addendum makes another docs HEAD and requires a fresh exact-head CI.
- AI-021 / PR #145 / Prompt 10: exact HEAD `f0ea45cca52bba9451fc0519709732a33f730356`; CI #48511982263 SUCCESS (scope guard, Lint, Unit/Robolectric, Debug APK/artifact); artifact #16387667052, 3,853,126 bytes, ZIP SHA-256 `335b501ba5d8203c61e03d4294fb1082f9efa2350975f1db572994051d490921`. Test-only diff, 3 ahead / 0 behind; code review positive. AI-021 report still says CI pending and must record the run/artifact, then exact report-bearing CI. It also needs to reconcile why PR #108 (historically labelled AI-016 / Prompt 9) is counted as satisfying queue item AI-020 / Prompt 9; preserve historical IDs and map criteria explicitly. Do not silently skip AI-020.
- AI-019 report correction / PR #144: exact HEAD `d2168872d46fc03348855951d3a8065e1a2047df`; CI #48511023694 SUCCESS, artifact #16387206167 (3,855,337 bytes; SHA-256 `018eaa0347547afb62879f63a49ae7b3975db2b5105c95672292a24b0adcb5b6`). PR body records success; report still records the prior run and requires an exact correction plus new CI.
- AI-027 / PR #91 remains UNDER_PRIMARY_REVIEW: HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`, CI #48509430396 SUCCESS, artifact #16385551643; report still has stale pending-CI ending.
- AI-028 / PR #99 remains CHANGES_REQUIRED: HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`, CI #48509437529 SUCCESS, artifact #16385234157; compact scrolling and teardown coverage pass review, but Activity recreation must be tested or excluded with evidence; report remains stale.
- KH-004 / PR #137 remains UNDER_PRIMARY_REVIEW: HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`, CI #48510909204 SUCCESS, artifact #16386357729; code review positive, but report/PR metadata need exact CI/HEAD correction and new CI.
- KH-003 / PR #136 remains CHANGES_REQUIRED; pause MainActivity edits until KH-004 is finalized due shared-file overlap. Then sync main and close query/filter, IME, 14dp and report findings.
- PR #140 remains 28 ahead / 9 behind; preserve historical #134/#135 and #71/#83/#113/#122.
- Prompt 17 NOT_STARTED; physical-device, SAF-provider, OpenList-live, install/upgrade and external-player QA remain NOT_RUN. No code PR accepted or merged in this update; Salem retains final authority.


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

## Latest startup state — 2026-12-10 after KH-004 merge

1. Current main: af8588652b978bac1f13c7e2c2750d7350774871; main CI #48521640724 SUCCESS including signed Release.
2. KH-004 / PR #137 is ACCEPTED and merged. Do not reopen or duplicate it.
3. KH-003 / PR #136 remains under Salem review; sync current main by normal merge, preserve both KH-004 Offline Index and KH-003 Logs changes in MainActivity, then exact-head CI.
4. KH-005 / PR #146 is analysis-only. No code ownership for MainActivity/Vod*/OpenList/DB until Salem assigns an exclusive scope.
5. Ali's AI-021/#145, AI-027/#91, AI-028/#99 have successful CI on their current report-bearing heads but still need normal merge of current main and exact-head CI.
6. Prompt 17 remains NOT STARTED. Real-device, SAF provider, live OpenList, playback, upgrade/restore QA remain NOT_RUN.


## نقطة البدء الحاكمة — 2026-12-10

اقرأ current main وIssue #77 قبل أي عمل. آخر main موثق `457de715207c760617cf7ee84ca19a62804aaa6e` وCI #48538432883 SUCCESS. استمر في المهام التي بدأت فقط: KH-003/#136 (يلزم sync main عادي وCI جديد)، KH-005/#146 (analysis-only، CI #48546258880 كان جارياً)، AI-023/#149 (report-only، CI #48546343962 SUCCESS)، وتحديث توثيقات سالم عبر الفرع النظيف الحالي. لا تبدأ KH-013 أو AI-029 أو SA-001 أو أي تكليف جديد قبل إغلاق الأعمال النشطة السابقة وبوابة المالك. تفاصيل التوزيع والاعتماديات والاختبارات في `docs/AI_WORK_ASSIGNMENTS.md` وIssue #77. Prompt 17 QA-only؛ اختبارات الهاتف والخدمات الحية مؤجلة له، بينما CI الآلي مطلوب لكل PR.


## تصحيح حالة AI-023 بعد الدمج — 2026-12-10

- PR #149 / AI-023 قُبل كتقرير تسوية فقط بعد مراجعة سالم ودمج بدمج عادي عند `6595b5e314e8abb80e4876390168b1b0b54f28ad`.
- Exact-head CI #48546343962 SUCCESS على `273f3c5bae6b56d8c859df06e09fa1a581ab9789`؛ Debug artifact #16405244872 (3,878,952 bytes). Signed Release SKIPPED في PR workflow.
- لا تغييرات تطبيقية في #149. تبقى فجوتا KH-010 فقط ضمن ملكية خالد: UI Add Favorite للملف/المجلد، وRecent row metadata assertions للـlabel/kind/account/path/opened timestamp.
- AI-023 لم يعد مهمة نشطة؛ لا يبدأ AI-029 قبل إغلاق KH-003/#136 وKH-005/#146 ومراجعة توثيقات سالم PR #151، ثم بوابة Prompt 1.
- آخر main بعد الدمج: `6595b5e314e8abb80e4876390168b1b0b54f28ad`؛ يجب إعادة التحقق من CI على هذا SHA قبل تسجيل main post-merge PASS.


## نتيجة Main CI بعد دمج AI-023 — 2026-12-10

[VERIFIED] Main SHA `6595b5e314e8abb80e4876390168b1b0b54f28ad` اجتاز CI #48548706061 بنجاح: Android scope guard، Lint، Unit/Robolectric، Debug APK، وSigned Release APK كلها PASS. Debug artifact #16407102470 (3,875,845 bytes)؛ Release artifact #16406142302 (2,673,193 bytes). هذه نتيجة main exact SHA وليست اختبار هاتف فعلي أو OpenList/SAF live؛ تبقى تلك الاختبارات NOT_RUN حتى Prompt 17.



## Owner correction — parallel independent agent execution (2026-12-10)

[VERIFIED] Current main baseline: `3be0aebb24138d923d5f5df991b2d7d2de3e9b99`; main post-merge CI #1086 / run `48573652117` SUCCESS.

This dated owner decision supersedes any older sentence in this file that makes Ali wait until Khaled completes an entire task/Prompt, including the previous "Ali remains READ-ONLY until KH-013 is complete" gate.

- Ali and Khaled are independent owners and MUST work in parallel whenever their file allowlists do not overlap.
- A dependency blocks only the specific integration point that consumes an unavailable contract; it does not block independent UI/presentation work, fixtures, tests, analysis, or other non-overlapping files.
- Ali may implement UI using documented fixtures/fakes matching the proposed contract, clearly isolated from production data. He integrates with Khaled's finalized contract only after it is reviewed. No invented production values or duplicate backend models.
- No shared-file concurrent editing. Each owner must publish exact base SHA, file allowlist/denylist, contract/fixture, test plan, branch and report path in Issue #77 before implementation.
- For real contract mismatch, block only the affected adapter/integration and continue all independent work; record the exact blocker with [BLOCKED].
- Prompt order remains the roadmap priority/coverage order, NOT a global time lock. Start any authorized independent task when its own prerequisites and file ownership are clear. Later tasks may run in parallel where there is no real dependency.
- No task is accepted/merged by its implementer. Salem retains independent diff review, exact-head CI, data/security/compatibility checks, acceptance and merge authority.

### Immediate activation
- Khaled continues KH-013 / Prompt 1 data aggregation and contract on `ai/khaled/prompt-1-dashboard-data`.
- Ali starts AI-029 / Prompt 1 Dashboard UI NOW in parallel on `ai/ali/prompt-1-dashboard-ui`, limited to separately owned UI/presentation/test files. He must not modify `DashboardData.kt`, backend data sources, or shared `MainActivity.kt` without a separate written scope.
- AI-030 may start independent File Manager UI/fixture work alongside KH-014 and SA-001; only real API/navigation integration waits for the verified contracts.
- AI-031 may start independent Operations UI/presentation/fixture tests alongside KH-016; retry/cancel wiring waits for supported lifecycle operations.
- This decision does not reactivate paused/superseded task IDs or change report/branch ownership.

The binding decision is recorded in GitHub Issue #77 comment 7590368466.

## أحدث حالة تشغيلية — 2026-12-11

استخدم هذه الحالة مع أحدث GitHub main؛ جميع المقاطع المؤرخة الأقدم في هذا الملف تاريخية ولا تتغلب على هذا الملحق.

## Latest operational status — 2026-12-11 (supersedes earlier dated snapshots)

- Current main: `fb6b6756399bdef864a46080d22e61e81a2d6d9f`; main post-merge CI `48753877228` SUCCESS, including Debug and Signed Release.
- Official coordination: [GitHub Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77).

### Active work
- KH-013 / [PR #155](https://github.com/vbv83557-arch/SAMASSVOD/pull/155): contract only, exactly three files; normal main sync completed. Report-bearing HEAD `5656728dbb6153105c473f46922e0e40a2e723d7`; exact-head CI rerun `48757452262` is IN_PROGRESS after a prior cancellation. No acceptance until exact-head SUCCESS and Salem review.
- AI-029 / [PR #156](https://github.com/vbv83557-arch/SAMASSVOD/pull/156): CI `48754577116` SUCCESS on HEAD `05b544a50afe939b2fc1e5894f9c3eba5656f59c`, but CHANGES_REQUIRED. Preserve Active Operations = Running+Waiting+Paused when all are known; retain Duplicate groups as host-owned UI metric input only (not KH-013); remove duplicate host-owned header/status/account/Operations cards from Renderer. No MainActivity wiring.
- SA-002 / [PR #162](https://github.com/vbv83557-arch/SAMASSVOD/pull/162): current report-bearing HEAD `140e562d0fb29d53bf9c10152337c596c906ed62`; CI `48757628609` IN_PROGRESS. 23 targeted tests. Per-item Cloud cleanup failures continue safely; cancellation stops the batch.
- Documentation reconciliation / [PR #160](https://github.com/vbv83557-arch/SAMASSVOD/pull/160): 14+ documentation/record files on a branch synced with current main; current diff and CI must be rechecked before merge.

### Completed, limited scope
- AI-031 / PR #161 merged as independent Operations UI tests only; it does not close Prompt 4/KH-016.
- AI-030 / PR #159 and SA-001 / PR #157 merged within their previously recorded limited scopes.

### Not started / not tested
- KH-014 File Manager core and KH-016 Operations lifecycle remain not started at this status check.
- Prompt 17 remains NOT_STARTED.
- Physical device, live SAF/OpenList, playback, install/upgrade/restore remain NOT_RUN/DEFERRED.
- Signed Release is PASS only on the main push CI noted above; pull_request runs skip it.


## Latest verified handoff — 2026-12-11 (supersedes earlier status snapshots)

- main `fb6b6756399bdef864a46080d22e61e81a2d6d9f`; post-AI-031 main CI #1184 / `48753877228` SUCCESS including Signed Release.
- AI-031 / PR #161 ACCEPTED / MERGED as test-only; merge SHA is current main. Prompt 4/KH-016 remains open.
- KH-013 / PR #155: current report-bearing HEAD `2f54ee0bca25b93597c98c7bd979c02a832f0ced`; CI #1230 / `48758822111` IN_PROGRESS. Prior #1217 SUCCESS is on predecessor `5656728...` only. Code review complete for the three-file data contract; acceptance awaits exact-head CI. No production adapter or MainActivity wiring.
- AI-029 / PR #156: HEAD `05b544a50afe939b2fc1e5894f9c3eba5656f59c`; CI #1186 SUCCESS on this old revision. CHANGES_REQUIRED: Renderer metrics+shortcuts only; Active Operations = Running+Waiting+Paused if all valid, else Unavailable; Duplicate groups is UI fixture input only, not KH-013; remove duplicate header/status/account/Operations cards. No MainActivity or production adapter.
- SA-002 / PR #162: current report-bearing HEAD `db68423ac2ec7c8895850f53b2008f59bb3ba70d`; CI #1231 / `48758925554` IN_PROGRESS. Current test inventory is 24 (7 local policy + 7 local engine + 10 cloud policy). Cloud auto-select restricted to hash-confirmed groups; weak name+size matches require manual selection and explicit warning; retained URIs recalculated from existing copies; batch executor continues after per-item failures and propagates cancellation.
- Docs PR #160: prior report-bearing HEAD `76531bfe302e2b732b4eb8fe6cfbf6015f73d501` CI #1229 / `48758457895` SUCCESS; current documentation update will create a new exact-head CI gate.
- KH-014 File Manager core, KH-015 duplicate discovery, KH-016 lifecycle remain not started; SA-001/PR #157 and AI-030/PR #159 merged in their bounded scopes. Prompt 17 NOT_STARTED; live device/SAF/OpenList/playback/install/upgrade/restore NOT_RUN/DEFERRED.

Official coordination and detailed exact-head decisions: GitHub Issue #77. Do not transfer CI success from predecessor commits to newer report-bearing heads.

## أحدث تسليم تشغيلي — 2026-12-11 13:36 (+03:00)

عند استئناف العمل، هذه الحالة أحدث من كل اللقطات الأقدم في الملف، مع بقاء Issue #77 المصدر الحي للتكليفات.

## [VERIFIED] أحدث حالة تشغيلية — 2026-12-11 13:36 (+03:00)

- Current `main`: `6e070508a82e29e970ce4ff3181ba72a1c2f9656`.
- Main CI `48760239304`: SUCCESS على SHA نفسه.
- KH-013 / PR #155: MERGED؛ القبول يخص DashboardData contract فقط، ولا يعني اكتمال ربط Dashboard بالإنتاج.
- AI-029 / PR #156: HEAD `d1a37de5c2d701d83f7d203c8d00924182873c23`؛ CI `48760490890` SUCCESS، لكن CHANGES_REQUIRED. ما زال Renderer يرسم header/status/account/Operations cards، Active Operations يستخدم runningCount وحده، وDuplicate groups metric مفقود. راجع أحدث تعليق سالم في PR.
- SA-002 / PR #162: branch `ai/salem/prompt-3-duplicate-safety`، متزامن 50 ahead / 0 behind، diff تسعة ملفات مسموحة. أضيف تصحيح إلغاء Cloud verification واختبار regression؛ 25 اختباراً مخصصاً (7 local policy + 7 local engine + 11 cloud policy). Code HEAD `3ff6d9f33f92de118d2fb43785351f99ed230d1a`؛ CI `48765810159` IN_PROGRESS. التقرير يحتاج ملحقاً بنتيجة هذا التشغيل ثم exact-head CI جديد.
- Docs / PR #160: HEAD الحالي قبل هذا التحديث `c5eee04a11c0dc108290d7f1fd42df68f22dbfed`؛ CI `48760573295` SUCCESS، compare 73 ahead / 0 behind. هذا الملحق ينشئ HEAD جديداً ويستلزم CI جديداً.
- KH-014 / Prompt 2: لم يبدأ. لا تنشئ فرعاً أو تعدل MainActivity قبل إغلاق SA-002 لأنه يملك MainActivity حالياً. بعد دمج SA-002، يبدأ خالد KH-014 وفق allowlist مستقلة. AI-030 ينتظر KH-014.
- KH-015 وKH-016 وKH-017 لم تبدأ؛ Prompt 17 NOT_STARTED.
- Physical device, live SAF/OpenList, playback, install/upgrade/restore: NOT_RUN / DEFERRED إلى Prompt 17.

لا تُحسب نتيجة CI القديمة على SHA سابق نجاحاً للرأس الحالي. لا merge قبل diff كامل وCI exact-head ومراجعة سالم. Issue #77 هو سجل التنسيق الرسمي.

## أحدث نقطة بدء بعد تدقيق KH-014 — 2026-12-11

هذه اللقطة أحدث من المقاطع الأقدم في الملف؛ افحص Issue #77 وGitHub مباشرة قبل أي تغيير.

## Latest verified operational handoff — 2026-12-11 (after KH-014 audit)

- Current `main`: `6e070508a82e29e970ce4ff3181ba72a1c2f9656`; Main CI `48760239304` SUCCESS on exact SHA.
- KH-013 / PR #155: MERGED. Acceptance is limited to the DashboardData contract; production Dashboard adapter/Activity integration remains incomplete.
- AI-029 / PR #156: current report-bearing HEAD `ab7c7121a4f341ed7653c16300dbd28fdddf4f61`; exact-head CI `48768724423` IN_PROGRESS. The missing enum and assertNull import have been corrected. Earlier failures `48766172367` (DUPLICATE_GROUPS enum) and `48767730049` (assertNull import) remain historical failures on predecessor heads. Targeted tests: 13 Presentation JVM + 4 Renderer Robolectric = 17. No merge before exact-head CI and Salem review.
- SA-002 / PR #162: code HEAD `b0752e5b2ff14ee3f798ed3a189562d1472faa49`; CI `48768247193` SUCCESS (Scope Guard, Lint, Unit/Robolectric, Debug APK/artifact PASS; Signed Release skipped in PR). Artifact #16515670278, 3,944,123 bytes. Added a post-verification checkpoint immediately before cloud deletion and regression coverage. Targeted tests: 26 (7 local policy + 7 local engine + 12 cloud policy). Current report-bearing HEAD `5a4fa53ea848c7f5f89ea8c42f6b2972d3e5e2d3`; exact-head CI `48769091001` IN_PROGRESS.
- KH-014 / Prompt 2: Khaled's read-only audit is ACCEPTED. Verified gaps: (1) refresh clears current listing and refresh failure bypasses stale cache; (2) repeated/empty pages can keep Load more alive without progress; (3) no MainActivity host-integration tests prove breadcrumb/open/parent/refresh/search/load-more/account-switch wiring. Implementation remains NOT_STARTED until SA-002 merges because MainActivity is currently owned by Salem. Proposed allowlist/denylist and tests are recorded in Issue #77.
- SA-001 / PR #157 and AI-030 / PR #159: merged within their bounded scopes; this does not close all Prompt 2 integration requirements. AI-031 / PR #161 is a test-only slice; it does not close KH-016 / Prompt 4.
- KH-015, KH-016, KH-017 remain NOT_STARTED. Prompt 17 remains NOT_STARTED.
- Live SAF/OpenList, physical Android device, playback, install/upgrade/restore remain NOT_RUN / DEFERRED to Prompt 17.
- Docs PR #160 before this refresh: HEAD `c16d0071d226e7e5f6e16fc0a377ef1919bd1cca`, 86 ahead / 0 behind, 15 documentation/report files; CI `48766536615` SUCCESS (Debug artifact #16513608426, 3,922,373 bytes). This new dated refresh creates a new HEAD and requires its own exact-head CI.

No merge is authorized by a green CI alone. Salem retains independent review, acceptance and merge authority; preserve all historical reports, branches and PRs.

## الحالة الحاكمة الأحدث — 2026-12-11 (بعد دمج AI-029 ومزامنة SA-002)

هذه اللقطة هي المرجع التشغيلي الأحدث، وتعلو على أي snapshots أقدم داخل هذا الملف. راجع Issue #77 وGitHub قبل كل تغيير.

- **main:** `719722c945a7e838eb55bc7cff4f19c31be400a5`; Main CI `48769750152` SUCCESS على exact merge SHA، Debug وSigned Release artifacts موجودان.
- **KH-013 / PR #155:** MERGED؛ قبول عقد DashboardData فقط، لا production adapter.
- **AI-029 / PR #156:** ACCEPTED / MERGED عند `719722c945a7e838eb55bc7cff4f19c31be400a5`. القبول خمسة ملفات presentation/renderer/tests/report فقط؛ لا MainActivity wiring، ولا إغلاق Prompt 1 الإنتاجي.
- **SA-002 / PR #162:** UNDER_PRIMARY_REVIEW؛ branch `ai/salem/prompt-3-duplicate-safety`; synchronized code HEAD `1c3707ce4771bc16b6c84f2ec3321413c84acea8`, 56 ahead / 0 behind main. CI `48770915717` SUCCESS؛ Scope Guard/Lint/Unit-Robolectric/Debug artifact PASS، Signed Release SKIPPED. Artifact #16516761962 (3,964,931 bytes). Targeted tests 26 (7 local policy + 7 local engine + 12 cloud policy). أحدث report-bearing HEAD `a1473cd3f95d16318cc5d5993d77c5b3d8f421c8`; exact-head CI `48772610178` IN_PROGRESS. لا قبول/دمج قبل نجاحه والمراجعة النهائية.
- **KH-014 / Prompt 2:** تدقيق خالد read-only مقبول؛ التنفيذ NOT_STARTED ومحجوب فقط عن MainActivity حتى دمج SA-002. الفجوات المؤكدة: refresh stale-cache fallback، pagination no-progress، host/controller integration tests؛ التكليف الكامل ومعايير Prompt 2 في Issue #77.
- **SA-001 / PR #157، AI-030 / PR #159، AI-031 / PR #161:** MERGED ضمن النطاقات المحدودة المسجلة؛ لا يعني ذلك إكمال Prompt 2 أو Prompt 4.
- **KH-015 / KH-016 / KH-017:** NOT_STARTED. **Prompt 17:** NOT_STARTED.
- **QA الواقعي:** هاتف فعلي، SAF/OpenList live، playback، install/upgrade/restore = NOT_RUN / DEFERRED إلى Prompt 17.
- **Docs PR #160:** فرع `ai/salem/status-reconcile-2026-12-11`, base main `719722c945a7e838eb55bc7cff4f19c31be400a5`. HEAD قبل هذا التحديث `d76e9787ebd3802958e3606dfb7af4cdb21ed544`; CI `48771469419` SUCCESS؛ Debug artifact #16516898769 (3,940,445 bytes). تحديث هذه اللقطة ينشئ HEAD جديداً ويستلزم exact-head CI جديداً.
- PRs الوثائق القديمة #158/#153/#140/#135/#134 محفوظة تاريخياً، ليست مهاماً نشطة ولا تُدمج دون reconciliation مستقل.

لا دمج لمجرد CI أخضر. سالم وحده يراجع diff كاملاً، exact-head CI، سلامة البيانات والأمان والتوافق، ويقرر القبول والدمج. لا تحذف فروعاً أو تقارير تاريخية.

## تكليف AI-032 — Prompt 5 More Hub UI presentation — 2026-12-11

[SALEM → ALI] تم تكليف علي بمهمة UI مستقلة بالتوازي مع SA-002/KH-014، دون تعديل الملفات المشتركة:
- Branch: `ai/ali/prompt-5-more-hub-ui`؛ base main `719722c945a7e838eb55bc7cff4f19c31be400a5`.
- Allowlist: `MoreHubUiPresentation.kt`, `MoreHubUiRenderer.kt`, `MoreHubUiPresentationTest.kt`, `MoreHubUiRendererTest.kt`, `docs/ai-reports/ali/AI-032-prompt-5-more-hub-ui.md` فقط.
- Denylist: `MainActivity.kt`, `Sections.kt`, `SideDrawer.kt`, `SideDrawerNavigation.kt`، وأي production navigation/API/DB/operations logic.
- المخرَج شريحة presentation/renderer host-consumable فقط؛ KH-017 ما زال ملك خالد للتكامل/الوظيفة، ولا يعد AI-032 إكمال Prompt 5.
- يجب أن تعرض الشريحة فقط الميزات المتاحة التي يمررها host، مع وصف وحالة availability وcallbacks للميزات المدعومة فقط؛ RTL/LTR، accessibility، long text، empty states، واختبارات JVM/Robolectric.
- الحالة: ASSIGNED / IMPLEMENTATION NOT YET VERIFIED. علي يفحص Prompt 5 وSideDrawer الحالي قبل الكود، ويرفع Draft PR وتقرير SUBMITTED؛ سالم وحده يراجع ويقبل ويدمج.

القرار الرسمي ونطاق الملفات مسجلان في Issue #77 comment 7619058062.

## لقطة تاريخية قبل دمج SA-002 — 2026-12-11 (تحديث 14:39 +03)

هذه لقطة تاريخية تم تجاوزها باللقطة الحية النهائية في نهاية هذا الملف. المرجع الحي هو GitHub وIssue #77.

- **main:** `719722c945a7e838eb55bc7cff4f19c31be400a5`; CI بعد الدمج `48769750152` SUCCESS على SHA نفسه، مع Debug وSigned Release artifacts.
- **KH-013 / PR #155:** MERGED؛ القبول يخص DashboardData contract فقط، ولا يثبت production adapter.
- **AI-029 / PR #156:** ACCEPTED / MERGED عند `719722c945a7e838eb55bc7cff4f19c31be400a5`؛ خمسة ملفات presentation/renderer/tests/report. Prompt 1 production integration ما زال OPEN.
- **SA-002 / PR #162:** Draft / UNDER_PRIMARY_REVIEW؛ الفرع `ai/salem/prompt-3-duplicate-safety`، report-bearing HEAD `09ebbca377d2cb4feff427b2903217308d92694f`، 61 ahead / 0 behind، وتسعة ملفات allowlist بالضبط. CI `48775481430` على exact HEAD كان IN_PROGRESS عند آخر فحص؛ CI السابق `48774644084` على predecessor `999b9d9efeb33d99f3197ac404d59988e03551be` SUCCESS (Scope Guard/Lint/Unit-Robolectric/Debug artifact PASS، Release SKIPPED). 26 targeted tests: 7 local policy + 7 local engine + 12 cloud policy/executor. لا قبول أو دمج قبل exact-head CI النهائي ومراجعة المخاطر.
- **KH-014 / Prompt 2:** read-only audit ACCEPTED؛ التنفيذ NOT_STARTED حتى دمج SA-002. الفجوات المعتمدة: refresh stale-cache fallback، pagination no-progress termination، وhost/controller integration coverage. كل حالات Prompt 2 الكاملة في Issue #77 comment 7618752640.
- **AI-032 / Prompt 5 UI slice:** ASSIGNED لعلي على فرع جديد `ai/ali/prompt-5-more-hub-ui`؛ حتى 14:39 لم يظهر الفرع بعد. النطاق خمسة ملفات presentation/renderer/tests/report فقط؛ لا MainActivity أو SideDrawer أو navigation wiring. KH-017 يبقى ملك خالد للتكامل؛ AI-032 لا يغلق Prompt 5.
- **SA-001 / PR #157، AI-030 / PR #159، AI-031 / PR #161:** MERGED ضمن النطاقات المحدودة فقط. AI-031 اختبار UI مستقل ولا يغلق KH-016/Prompt 4.
- **KH-015 / KH-016 / KH-017:** NOT_STARTED. **Prompt 17:** NOT_STARTED.
- **الاختبارات الحية:** جهاز فعلي، SAF/OpenList live، playback، install/upgrade/restore = NOT_RUN / DEFERRED إلى Prompt 17.
- **Docs PR #160:** هذا الفرع هو reconciliation للتوثيق فقط؛ بعد هذا التحديث يجب CI على exact report-bearing HEAD قبل الدمج. لا ملفات source/tests/DB/Gradle/Manifest/signing ضمن النطاق.
- **تقارير علي:** تبقى في `docs/ai-reports/ali/` ويملك علي محتواها؛ لا يضاف قرار سالم داخل تقرير علي. قرارات سالم تحفظ في `docs/ai-reports/salem/` وIssue #77.

لا merge لمجرد CI أخضر. سالم وحده يراجع diff وCI exact-head ومخاطر البيانات والأمان ويصدر قرار القبول والدمج. تحفظ الفروع والتقارير التاريخية.

## Current verified operational state — 2026-12-11

- Current main: 254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23.
- Post-merge main CI run 48780177959 SUCCESS on this exact SHA: Scope Guard, Android Lint, Unit/Robolectric, Debug APK and Signed Release APK all PASS.
- SA-002 / Prompt 3: PR #162 ACCEPTED and merged by normal merge commit 254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23. Exact report-bearing HEAD 2231f32b11ffa0694404a75baf2b4250cb71d528 passed CI run 48779135484; 30 targeted tests (9 local policy + 9 local engine + 12 cloud policy/executor). Live SAF/OpenList and physical-device QA remain NOT_RUN until Prompt 17.
- KH-014 / Prompt 2: Khaled's audit is ACCEPTED. Implementation is authorized on branch ai/khaled/prompt-2-file-manager-core, report docs/ai-reports/khaled/KH-014-prompt-2-file-manager-core.md; no implementation commit has yet been verified.
- AI-032 / More Hub UI: PR #171 remains Draft / CHANGES_REQUIRED. Submitted HEAD 713104ddf8e174ba64a694626efd6cc478f3dab2 passed CI 48776743842 (18 tests), but requires single-node TalkBack grouping, an explicit empty-category omission test, and a narrow-screen/scroll test. It does not complete KH-017 or production navigation.
- KH-015 remains NOT_STARTED / BLOCKED until KH-014 completes and is accepted. AI-031 is merged; KH-016 remains pending. KH-017 remains Khaled-owned and pending. Prompt 17 remains NOT_STARTED.
- Official coordination and acceptance decisions remain in GitHub Issue #77. Salem retains final review, acceptance and merge authority.



## أحدث تصحيح تشغيلي — 2026-12-11

[VERIFIED] current main = `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`; post-merge Main CI #48780177959 SUCCESS على exact SHA، بما يشمل Signed Release. SHA `719722c945a7e838eb55bc7cff4f19c31be400a5` هو baseline السابق قبل SA-002، وليس main الحالي.

- SA-002 / PR #162 مدمج ومقبول؛ KH-015 discovery ما زال مفتوحاً.
- KH-014 مفوض لخالد على base 254bf64 الحالي وفق Issue #77 comment 7620214799.
- AI-032 / PR #171 Draft/CHANGES_REQUIRED؛ exact HEAD 713104dd... اجتاز CI #48776743842، لكن accessibility grouping واختبار empty-category واختبار 320x480dp والتقرير تحتاج إغلاقاً قبل القبول.
- راجع Issue #77 وآخر main قبل كل commit؛ إذا تقدم main، ادمجه عادياً ولا تستخدم rebase/force-push.


## أحدث تصحيح لحالة AI-032 — 2026-12-11 (بعد مزامنة Ali مع main)

[VERIFIED] PR #171 / AI-032 أصبح على report-bearing HEAD `cbf12be481a159b1a737864f901b63399239ac7f`، بعد دمج main `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23` بدمج عادي عند `d9f3781b9266ce5a889faf3ba7ec2f056fb25688`. Compare الحالي 21 ahead / 0 behind، والـdiff ما زال خمسة ملفات فقط.

- علي أصلح accessibility grouping للبطاقة، وأضاف اختبار empty-category مستقل واختبار 320×480dp للتمرير والوصول إلى الفئة الأخيرة.
- بقيت نقطة مراجعة واحدة: اختبار Robolectric مستقل لبطاقة UNAVAILABLE يثبت أن البطاقة نفسها عقدة وصول واحدة قابلة للاكتشاف مع contentDescription كامل (title/description/unavailable status/reason)، وأن title/description/status descendants مخفية عن شجرة الوصول، مع بقاء البطاقة disabled/non-clickable وعدم تنفيذ callback.
- Exact-head CI #1323 / run `48782354560` على `cbf12be481a159b1a737864f901b63399239ac7f` SUCCESS؛ Scope Guard وAndroid Lint وUnit/Robolectric وDebug APK وartifact upload PASS. Debug artifact `16520163836` (3,981,847 bytes)؛ Signed Release SKIPPED في PR workflow.
- تقرير علي يسجل الآن 21 اختباراً (9 Presentation JVM + 12 Renderer Robolectric) ومزامنة main العادية. بقي اختبار Robolectric مستقل لبطاقة UNAVAILABLE يثبت single-node TalkBack/contentDescription الكامل مع disabled/non-clickable وعدم callback؛ بعده يحدث علي التقرير ويشغّل CI على exact report-bearing HEAD الجديد.
- PR #171 يبقى Draft / CHANGES_REQUIRED؛ لا merge ولا self-approval. KH-017 يبقى ملك خالد.

هذا التصحيح يحل محل ملحق AI-032 السابق الذي ذكر ثلاث نقاط مفتوحة، ولا يحذف سجل المراجعات أو CI السابق.

ملاحظة حالة: هذا آخر تحديث تشغيلي بعد نجاح CI على AI-032 HEAD cbf12؛ يحل محل أي سطر سابق يقول إن CI ما زال IN_PROGRESS أو إن الاختبارات الثلاثة السابقة لم تُنجز.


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


---

## ملحق تشغيل حاكم — 2026-12-11

عند قول المالك «كمل»، افحص أحدث GitHub `main` والوثائق والفروع والـPRs وCI قبل أي قرار. لا تستخدم ملفات Project Sources القديمة كمصدر حقيقة.

### الفريق والاستقلالية
- سالم مدير المشروع والمراجع وصاحب قرار ACCEPTED / CHANGES_REQUIRED / REJECTED والدمج.
- علي وخالد وسعود ينفذون طوابيرهم بالتوازي وباستقلالية. لا تعدّل فروعهم أو ملفاتهم، ولا توقف مهمة مستقلة بسبب اعتماد جزئي.
- امنع الكتابة المتزامنة على الملف نفسه بتثبيت allowlist/denylist وملكية واضحة. أرسل ملاحظات الإصلاح إلى صاحب المهمة.
- تقارير سالم حصراً في `docs/ai-reports/salem/`.

### CI المعتمد
- استخدم `vbv83557-arch/SAMASSVOD_CI` لفحوص المهام: exact-source checkout/SHA verification وLint وUnit/Robolectric وDebug APK/artifact.
- لا تصف هذا المسار بأنه Signed Release؛ التوقيع ما زال مسؤولية CI الخاص في مستودع المصدر. لا توقفه قبل بديل آمن ومختبر.
- webhook relay يستقبل push ويطلق exact-SHA dispatch؛ polling الحالي كل 10 دقائق. PR #3 لتغيير polling إلى 5 دقائق ما زال مفتوحاً وغير مدمج.
- لا تعتبر نجاح run على SHA أقدم نجاحاً لـPR HEAD، ولا تكرر manual dispatch إذا وصل push run.
- راجع [تقرير سالم SA-CI-003](ai-reports/salem/SA-CI-003-live-ci-migration-and-team-status-2026-12-11.md) و[تقرير التسليم 2026-12-11](STATUS_HANDOFF_2026-12-11_AR.md).

### بوابة الدمج
لا دمج حتى يعلن علي وخالد وسعود اكتمال طوابيرهم وتسليم جميع PRs والتقارير ونتائج CI. بعد ذلك راجع كل diff كاملاً وCI exact-head وسلامة البيانات والأمان والتوافق؛ ادمج PR واحداً في كل مرة وانتظر نجاح Main CI بعد كل دمج.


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