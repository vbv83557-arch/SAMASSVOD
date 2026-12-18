# بروتوكول تشغيل أي ذكاء اصطناعي — SAMASSVOD

# حالة المشروع الحالية — 2026-12-16

- **نقطة تحقق `main`:** `a9b38b9553d5076208cbcbe13a4056ef9d463bae` (دمج #243؛ التوثيق **3/3** مدموج في #231 و#232 و#233، وسلسلة الأمان #234–#243 مدموجة متسلسلة)
- **CI على نقطة التحقق:** فحوصات ما بعد دمج #243 خضراء: Unit tests وSigned release APK وتحليلا CodeQL؛ أول تشغيل شبكي لـ`./gradlew` ما زال `NOT_RUN`.
- **التقدم الفعلي:** **98/139 (70.5%)** وفق `docs/CHECKLIST_RECONCILIATION_AR.md` بعد إغلاق البند 14 (Lint) بمعيار المعالجة حسب الأثر، والمتبقي 41 يشمل 31 بند Prompt 17 حيًا بحالة `NOT_RUN` والبندين 13 و15 المفتوحين (13 مؤجل بقرار المالك، 15 هيكل Instrumentation بحالة `NOT_RUN`).
- **الأدوار الحالية:** سالم غير متاح حاليًا وماهر مراجع بالإنابة لقرارات جاهزية الدمج؛ أُزيل `SACM871` من متعاوني المستودع بتاريخ 2026-12-16 ولم تعد موافقته جزءًا من الدمج (`Required approvals` صفر، والمالك وحده متعاون)؛ سالم يبقى صاحب ذاكرة المشروع عند عودته.
- **ضوابط:** تعديل `MainActivity` لماهر وحده بنفسه بشرائح صغيرة مختبرة، وكل الوكلاء الآخرين قراءة ومراجعة وتقرير فقط؛ دمج متسلسل بعد CI/CodeQL أخضر على exact head مع فحوصات ما بعد الدمج؛ لا اعتماد ذاتي ولا تجاوز branch protection.
- **قناة التنسيق:** Issue #77.
- **جاهزية الإصدار (تصحيح 2026-12-18):** فحص الأسرار كامل التاريخ منجز دون سر حقيقي مكشوف (المهمة 51)، و`LICENSE` كل الحقوق محفوظة مدموج في #407، و`SECURITY.md` و`.github/CODEOWNERS` مدموجان في #408، وCircleCI غير معتمد بقرار سابق (والتحقق من أي ارتباط خارجي به لم يُثبت بعد). أي ذكر لاحق في هذا الملف لهذه البنود بوصفها معلّقة يصف حالتها وقت كتابته ولا يُعتمد؛ ولا يغيّر هذا التصحيح عدّ 98/139 ولا حالة Prompt 17 الحي `NOT_RUN`.

> ما يلي في هذا الملف سجل تاريخي مؤرخ؛ عند التعارض يعتمد هذا الرأس وجدول المطابقة.

---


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

## أحدث حالة بدء — 2026-12-09 (موثوقة)

1. Current main: `69452b7cb7910d7f64a606de5212f37616b71c10`; CI [48300036401](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48300036401) SUCCESS.
2. AI-018 / PR #124 is ACCEPTED and merged. Exact report-bearing HEAD `b23b014d110c5b220b1ccb02c39f741a449529f1`; CI [48298139712](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48298139712) SUCCESS.
3. AI-019 / PR #127 is the active Ali task. Read the reactivation task in Issue #77 comment 7550781849 and the detailed findings on PR #127 before touching the branch.
4. AI-019 branch is `ai/ali/prompt-8-backup-restore-integrity`; current submitted HEAD `01bff4c0b0d5b4296fa4e59916e68ba5b2067544`; sync with current main by merge only, not rebase/force-push.
5. Do not start AI-020 until Salem accepts and merges AI-019.
6. Prompt 17 has NOT STARTED. Real-device, SAF-provider, OpenList-live, upgrade/restore, RTL and install/update QA remain pending.


---

## أحدث تسليم تشغيلي — 2026-12-10

Use docs/STATUS_HANDOFF_2026-12-10_AR.md as the current handoff. The previous 2026-12-09 status blocks are historical.

- Main: 9f9d9814ebe724eaa01df1dfc320c6437568d034 after PR #142; post-merge CI #48507248753 is still running. The previous main retry #48504076983 passed after an artifact-download IO failure on its first attempt.
- PR #142 is merged; docs/README.md now links docs/ai-reports/salem/README.md.
- Ali AI-027 / PR #91: final report-bearing HEAD 21e295fd831a8f4a3589cea8ef06617240be3f32 and CI #48506354204 SUCCESS. Salem's code review is positive, but the report contains an outdated pending-CI sentence; Ali must append a dated correction and run CI on the new exact HEAD. Do not mark ACCEPTED yet.
- Ali AI-028 / PR #99 remains CHANGES_REQUIRED: actual scroll range/scroll interaction, lifecycle/recreation and observable teardown findings remain open.
- Khaled KH-003 / PR #136 remains CHANGES_REQUIRED. Khaled KH-004 / PR #137 has a correct active-TEMP deletion guard but CI #48506122613 failed one test because the test fixture leaves account A's scan active. Correct the fixture, refresh report/PR body, then exact-head CI.
- Keep Ali, Khaled and Salem report paths separate. No task owner may self-accept or merge.
- Prompt 17 remains NOT STARTED; live device, SAF and OpenList QA remain NOT_RUN.


---

## تصحيح حالة المهمة الحالية — 2026-12-10

- Main: `9f9d9814ebe724eaa01df1dfc320c6437568d034`; post-merge CI #48507248753 SUCCESS.
- AI-027 / PR #91: report correction HEAD `1c574766e781a303dd864ce5bd367a1ff76a607a`; CI #48508201743 SUCCESS, artifact #16384658309 (3,858,690 bytes; SHA-256 2ac8308b20cebeafe1677af16318b6a7ac6133d501c90d0003843d6fa2f62660). Branch 22 ahead / 2 behind current main. Ali must merge main normally, update exact report/PR metadata and run CI again on synchronized HEAD. Salem code review positive; status UNDER_PRIMARY_REVIEW.
- AI-028 / PR #99 remains CHANGES_REQUIRED: actual compact scroll range/scroll interaction, lifecycle/recreation, observable teardown failure. Branch 28 ahead / 2 behind.
- KH-004 / PR #137: report-bearing HEAD `7263acbde8250a822701f7b2d1d08fb602783762`; CI #48508293946 SUCCESS, artifact #16384839781 (3,855,514 bytes; SHA-256 611bc1de6d52f2811e376d209452a187cff3b4d7861e907278711ea149d18ea2). Branch 11 ahead / 2 behind. Khaled must merge current main normally, update report/PR metadata and run exact-head CI again. Status UNDER_PRIMARY_REVIEW.
- KH-003 / PR #136 remains CHANGES_REQUIRED and is 6 ahead / 9 behind. After KH-004 is reconciled, continue KH-003 by merging current main normally, fixing query/filter and IME assertions, restoring 14dp spacing, and updating report/PR metadata.
- PR #143 status docs: CI #48508471555 SUCCESS on prior docs HEAD `00b138c3048ed48db268177fc3a830da408e70e9`; its branch is being updated with this latest dated delta and will need another exact-head CI.
- PR #140 is 28 ahead / 9 behind; PR #134 52 ahead / 57 behind; PR #135 64 ahead / 53 behind. Preserve history and reconcile unique content; do not merge stale snapshots.
- Prompt 17 remains NOT STARTED. Live device, SAF-provider and OpenList QA remain NOT_RUN.


---

## أحدث تصحيح للحالة الحية — 2026-12-10 (يحل محل اللقطات المؤرخة السابقة)

### القاعدة وmain الموثقان
- Current `main`: `9f9d9814ebe724eaa01df1dfc320c6437568d034`.
- Post-PR-142 main CI #48507248753: SUCCESS (Lint, Unit/Robolectric, Debug APK and Signed Release APK).
- The entries below are PR-head checks; Signed Release is skipped in Draft PR workflows and is not claimed as passing there.

### علي — Favorites/Recent وDashboard/More
- **AI-027 / PR #91:** synchronized report-bearing HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`, 24 commits ahead / 0 behind main. CI #48509430396 SUCCESS on that exact HEAD; Android scope guard, Lint, Unit/Robolectric, Debug APK and artifact upload PASS; Signed Release SKIPPED. Artifact #16385551643 (3,857,925 bytes). Code review is positive and test-only. However, the report still ends with a stale pending-CI statement and does not record this run/artifact. Status **UNDER_PRIMARY_REVIEW** until Ali corrects the report and PR body and CI passes on the resulting final report-bearing HEAD.
- **AI-028 / PR #99:** synchronized report-bearing HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`, 30 ahead / 0 behind. CI #48509437529 SUCCESS on exact HEAD; scope guard, Lint, Unit/Robolectric, Debug APK and artifact upload PASS; Signed Release SKIPPED. Artifact #16385234157 (3,869,147 bytes). Actual compact Dashboard/drawer scroll range and scroll interaction, Footer visibility, and observable teardown failures are now covered. Activity pause/resume is covered, but recreation is not; Ali must add recreation coverage or document evidence-based non-applicability. Report/PR metadata also need current run/artifact correction. Status **CHANGES_REQUIRED**.
- **AI-019 report correction / PR #144:** one documentation file only, HEAD `d2168872d46fc03348855951d3a8065e1a2047df`. CI #48511023694 was IN_PROGRESS at this snapshot. It appends the accepted/merged PR #127 decision and CI evidence without deleting the old historical block. Wait for exact-head CI, then record its outcome and rerun CI on the final report-bearing HEAD if the report changes.

### خالد — استخراج الفهرس دون اتصال والسجلات
- **KH-004 / PR #137:** synchronized HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`, 14 ahead / 0 behind main. CI #48510909204 SUCCESS on exact HEAD; Lint, Unit/Robolectric, Debug APK and artifact upload PASS; Signed Release SKIPPED. Artifact #16386357729 (3,856,472 bytes). Independent code review is positive: active-scan guard covers Running/Paused/Interrupted including TEMP; deletion checks again inside the SQLite transaction; child rows are removed by run_id; account isolation and bilingual UI are tested. The KH-004 report still records the previous CI/HEAD and PR body still describes INDEXING-only behavior. Khaled must update report and PR body to exact current HEAD/run/artifact and precise active states, then run CI on the final report-bearing HEAD. Status **UNDER_PRIMARY_REVIEW**, not accepted.
- **KH-003 / PR #136:** still **CHANGES_REQUIRED**, 6 ahead / 9 behind main. Findings remain real query/filter result assertions, IME submit callback, restoring 14dp bottom spacing, and report/PR synchronization. KH-003 and KH-004 both touch MainActivity.kt; Khaled was instructed to pause new KH-003 MainActivity edits until KH-004 is finalized to avoid shared-file overlap. After KH-004 merge, sync current main normally and continue KH-003. No rebase/force-push.

### توثيق سالم والفروع التاريخية
- **PR #143:** docs-only, 14 files, 27 commits at HEAD `a6c863d955a74bba9125daface31e8ba3d9d3f7d`; compare main: 27 ahead / 0 behind. CI #48510065392 SUCCESS on that exact HEAD (scope guard, Lint, Unit/Robolectric, Debug APK/artifact); artifact #16385761060 (3,851,660 bytes). This addendum creates a new docs HEAD, so CI must run again on the final PR head before merge.
- PR #140 remains 28 ahead / 9 behind; historical PR #134/#135 and branches #71/#83/#113/#122 remain preserved for unique-content reconciliation. Do not merge stale snapshots or delete historical refs.
- **Prompt 17 remains NOT STARTED.** Physical Android device, live SAF provider, live OpenList, install/upgrade/restore and external-player QA remain **NOT_RUN**.

### صلاحية المراجعة
- Green CI is necessary but not sufficient. No code PR is ACCEPTED or MERGED by this status update.
- Salem retains independent review, acceptance and merge authority. Preserve historical entries; this dated correction is the current operational reference.


---

## أحدث تصحيح للحالة الحية — 2026-12-10 (يحل محل اللقطات المؤرخة السابقة)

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

## أحدث CI موثق وتصحيح المهمة المستقلة — 2026-12-10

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

## أحدث حالة بدء — 2026-12-10 بعد دمج KH-004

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



## تصحيح المالك — تنفيذ الوكلاء المستقل بالتوازي (2026-12-10)

[VERIFIED] Current main baseline: `3be0aebb24138d923d5f5df991b2d7d2de3e9b99`; main post-merge CI #1086 / run `48573652117` SUCCESS.

This dated owner decision supersedes any older sentence in this file that makes Ali wait until Khaled completes an entire task/Prompt, including the previous "Ali remains READ-ONLY until KH-013 is complete" gate.

- Ali and Khaled are independent owners and MUST work in parallel whenever their file allowlists do not overlap.
- A dependency blocks only the specific integration point that consumes an unavailable contract; it does not block independent UI/presentation work, fixtures, tests, analysis, or other non-overlapping files.
- Ali may implement UI using documented fixtures/fakes matching the proposed contract, clearly isolated from production data. He integrates with Khaled's finalized contract only after it is reviewed. No invented production values or duplicate backend models.
- No shared-file concurrent editing. Each owner must publish exact base SHA, file allowlist/denylist, contract/fixture, test plan, branch and report path in Issue #77 before implementation.
- For real contract mismatch, block only the affected adapter/integration and continue all independent work; record the exact blocker with [BLOCKED].
- Prompt order remains the roadmap priority/coverage order, NOT a global time lock. Start any authorized independent task when its own prerequisites and file ownership are clear. Later tasks may run in parallel where there is no real dependency.
- No task is accepted/merged by its implementer. Salem retains independent diff review, exact-head CI, data/security/compatibility checks, acceptance and merge authority.

### التفعيل الفوري
- Khaled continues KH-013 / Prompt 1 data aggregation and contract on `ai/khaled/prompt-1-dashboard-data`.
- Ali starts AI-029 / Prompt 1 Dashboard UI NOW in parallel on `ai/ali/prompt-1-dashboard-ui`, limited to separately owned UI/presentation/test files. He must not modify `DashboardData.kt`, backend data sources, or shared `MainActivity.kt` without a separate written scope.
- AI-030 may start independent File Manager UI/fixture work alongside KH-014 and SA-001; only real API/navigation integration waits for the verified contracts.
- AI-031 may start independent Operations UI/presentation/fixture tests alongside KH-016; retry/cancel wiring waits for supported lifecycle operations.
- This decision does not reactivate paused/superseded task IDs or change report/branch ownership.

The binding decision is recorded in GitHub Issue #77 comment 7590368466.


## أحدث تسليم تشغيلي — 2026-12-14

The current handoff is `docs/STATUS_HANDOFF_2026-12-14_AR.md`. The latest main SHA is `1838ab97a7ad5a0697141c353175529a6195f0e4`; Android CI #49283797063 and Dynamic/CodeQL #49283795596 are SUCCESS on that exact SHA. Team queue closure and current PR dispositions are recorded in the handoff and Issue #77. Do not use the 2026-12-10 handoff as live state.

## تحديث تفويض المالك — 2026-12-14

The repository owner explicitly delegated Salem to remediate PR #209 and PR #201. Salem may update only these two named PR branches and directly required reports/metadata as a narrow exception to the default no-edit rule for another agent's branch. Preserve history; use normal merge commits; no rebase/force-push or direct main edits. Exact-head CI and post-merge Main CI remain mandatory.


---

## تصحيح الحالة بعد الدمج — PR #209 وSD-006 / PR #201 (2026-12-14)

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

### الفريق والعمل المتبقي
- Ali: QUEUE_COMPLETE. Khaled: QUEUE_COMPLETE. Saud's SD-006..SD-008 scope was closed by Salem under owner delegation; this is not attributed as Saud's personal declaration.
- PRs #209 and #201 are closed/merged. Sync PRs #210/#211 synchronized current main into the SD-006 task branch; #212 synchronized the accepted SD-006 merge into this documentation branch. These sync PRs did not write to main.
- Preserve all historical branches and reports. #179/#180/#181 remain historical Saud execution PRs, not merge candidates. Open documentation snapshots #202/#204/#205 are based on an older main and are not current merge candidates. #187 security hardening and #188 Prompt 18 remain separate workstreams.
- Prompt 17 remains NOT_STARTED. Physical-device Android, live SAF provider, live OpenList/auth/session, playback, install/upgrade and real backup/restore remain NOT_RUN. CI/Robolectric is not a substitute.
- No local Gradle result or live/device result is claimed by this documentation reconciliation.

Salem remains the sole ACCEPTED / CHANGES_REQUIRED / REJECTED and merge decision authority. After any later merge, wait for Main CI on its exact merge SHA before the next merge.


## التصحيح التشغيلي الحالي — 2026-12-14 (يحل محل مؤشرات main القديمة السابقة)

[VERIFIED] Production `main` is `31853b99fcb6006dcf5512f49d7fb46b60edd727`. Android Main CI #49324600572 and Dynamic/CodeQL #49324598897 both completed SUCCESS on that exact SHA. Earlier references in this file to main `1838ab97...` and CI #492837... are historical and must not be used as the current baseline.

- PR #216 / Prompt 18 was ACCEPTED and squash-merged at `31853b99...` after independent approval, full diff review and exact-head CI.
- PR #217 / SAH-012 remains OPEN and UNMERGED. Its current Salem-owned branch is `ai/salem/sah-012-post-pr215-main-ci-status`; the latest report-bearing HEAD is being validated independently. Do not merge until Android PR + Push + Dynamic/CodeQL pass on the exact latest HEAD, SACM871 supplies an active approval on that latest push, review threads are resolved, and Salem completes final review.
- Ali and Khaled are QUEUE_COMPLETE. Saud SD-006..SD-008 was closed under Salem's explicit owner delegation, not a personal completion declaration by Saud. Do not restart historical queues without a new owner assignment.
- Prompt 17 remains NOT_STARTED. Physical-device Android, live SAF/OpenList/auth/session, playback, install/upgrade and real backup/restore remain NOT_RUN.
- Repository visibility is Public by owner decision; public-release readiness remains NOT READY pending full-history/all-refs secret scan, LICENSE, verified SECURITY.md reporting contact, CODEOWNERS and external CircleCI disconnect verification.
- Preserve historical branches and reports. No teammate branch is to be modified without explicit owner delegation.

Use `docs/STATUS_HANDOFF_2026-12-14_AR.md` and Issue #77 for the newest operational state. Where an older dated paragraph conflicts with a newer verified correction, retain the historical paragraph but follow the latest correction.

## التحقق بعد الدمج — PR #217 / SAH-012 (2026-12-14)

[VERIFIED] Production `main` points to exact merge commit `e87c3bb8117d4a7cf35d666d37922a736c920253`; comparison from that commit to `main` is identical (0 ahead / 0 behind).

- Android Main CI run [#49333764436](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49333764436): SUCCESS on exact SHA `e87c3bb8117d4a7cf35d666d37922a736c920253`. Scope guard, Android Lint, Robolectric unit tests, Debug APK, Signed Release APK, signing-material cleanup and artifact uploads all succeeded.
- Dynamic/CodeQL run [#49333759990](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49333759990): SUCCESS on the same exact SHA; Analyze (actions) and Analyze (java-kotlin) both succeeded.
- Artifacts from Android Main CI: Debug `samavod-debug-e87c3bb8117d4a7cf35d666d37922a736c920253` (4,029,979 bytes); Release `samavod-release-e87c3bb8117d4a7cf35d666d37922a736c920253` (2,747,649 bytes). Both were reported unexpired at verification time.
- PR #217 / SAH-012 remains ACCEPTED and MERGED. No additional PR was merged in this checkpoint.
- Team state remains Ali `QUEUE_COMPLETE`, Khaled `QUEUE_COMPLETE`, Saud SD-006..SD-008 `SAUD_SCOPE_TAKEOVER_COMPLETE` under owner delegation (not a personal declaration by Saud).
- Prompt 17 remains `NOT_STARTED`; physical-device Android, live SAF/OpenList/auth/session, playback, install/upgrade and real backup/restore remain `NOT_RUN`.
- Repository visibility is Public by owner decision; public-release readiness remains `NOT_READY` pending full-history/all-refs secret scan, LICENSE, verified SECURITY.md contact, CODEOWNERS and external CircleCI disconnect verification.

This is a documentation/report-only reconciliation. No production code, tests, workflows, teammate-owned branches or historical records were changed. Preserve all historical PRs and branches. No subsequent merge is authorized by this status update.


## مرجع الحالة الأحدث — SAH-016 / 2026-12-14

أحدث نقطة تشغيل مؤكدة: `main` عند `ea6a10e893b4514c9ae724e8237986323fe31925` بعد دمج #220، وAndroid Main CI #49349453147 وDynamic/CodeQL #49349448527 كلاهما SUCCESS على SHA نفسه. جرد جميع PRs المفتوحة وقرارات تصنيفها في تقرير سالم `docs/ai-reports/salem/SAH-016-post-pr220-main-ci-batch-review-2026-12-14.md` وتعليق Issue #77. لا يوجد مرشح دمج حالي. #204/#205 CHANGES_REQUIRED، #188 CHANGES_REQUIRED/مسار قديم، وبقية اللقطات والفروع التاريخية محفوظة. Prompt 17 NOT_STARTED، والاختبارات الحية/الجهازية NOT_RUN، وجاهزية الإصدار العام NOT_READY. اتبع سياسة المراجعة الجماعية والدمج المتتابع ولا تستنتج حالة راهنة من الفقرات الأقدم.

## أحدث تسليم تشغيلي — 2026-12-14 (SAH-017)

The current production `main` is `f220a7c7d758316bda40481f6758da02d12b3597` after PR #222 / SAH-016. Android Main CI #49358400580 and Dynamic/CodeQL #49358398600 are SUCCESS on that exact SHA. The current handoff is `docs/STATUS_HANDOFF_2026-12-14_AR.md`; the append-only post-merge inventory is `docs/ai-reports/salem/SAH-017-post-pr222-main-ci-batch-refresh-2026-12-14.md`. There are 22 open PRs (the 21 previously inventoried PRs plus this SAH-017 / PR #223 documentation PR) and no current merge candidate. See Issue #77 and SAH-017 for the refreshed dispositions. Prompt 17 remains NOT_STARTED and physical/live QA remains NOT_RUN.
