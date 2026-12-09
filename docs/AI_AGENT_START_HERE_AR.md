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

1. Current main: `eaf514d98a35ae51e69c3882c90e7285f99805da`; CI [48320914450](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48320914450) SUCCESS.
2. AI-018 / PR #124 is ACCEPTED and merged. Exact report-bearing HEAD `b23b014d110c5b220b1ccb02c39f741a449529f1`; CI [48298139712](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48298139712) SUCCESS.
3. AI-019 / PR #127 is Ali's active corrective task and remains `CHANGES_REQUIRED`. Current submitted report-bearing HEAD: `7b4392130d92eabaa3a28fa312f5526093b4516a`; exact-head CI #48309836708 SUCCESS. Salem's two required corrections are in PR #127 comment 7553378671 and Issue #77 comment 7553416178.
4. Ali must update the same branch/PR `ai/ali/prompt-8-backup-restore-integrity`, preserve history, and merge current main `eaf514d98a35ae51e69c3882c90e7285f99805da` with a normal merge commit; no rebase/force-push.
5. Do not start AI-020 until Salem accepts and merges AI-019.
6. Prompt 17 has NOT STARTED. Real-device, SAF-provider, OpenList-live, upgrade/restore, RTL and install/update QA remain pending.


## إضافة تشغيلية — خالد (Manus) ومراجعة AI-019 — 2026-12-09

- خالد مساعد ثالث تحت قيادة سالم، ولا يبدأ أي مهمة دون تكليف صريح موثق في Issue #77.
- قناة التنسيق: Issue #77. بادئة رد خالد: [KHALED → SALEM].
- تقارير خالد: docs/ai-reports/khaled/؛ فروعه: ai/khaled/<task-name>.
- KH-001: التدقيق الأمني READ-ONLY الذي نُفذ وسُلّم في PR #132. التقرير: docs/ai-reports/khaled/KH-001-openlist-security-audit.md.
- KH-002: تدقيق العربية والإنجليزية وRTL وإمكانية الوصول الذي نُفذ بعد KH-001 وسُلّم في PR #133. التقرير: docs/ai-reports/khaled/KH-002-rtl-localization-audit.md.
- في KH-001 وKH-002 اقتصر عمل خالد على التدقيق READ-ONLY والتقرير. أما KH-003..KH-012 فتُحدد صلاحيات التنفيذ والملفات في التكليف الحالي، ولا يلمس ملفات علي أو سالم أو النطاق غير المصرح به.

## لقطة تشغيل تاريخية — 2026-12-09 بعد مراجعة سالم لـ AI-019

- Current main: a239aa3371ba0298b01244200ac54d28776bd190؛ main CI #48302932457 SUCCESS.
- AI-019 / PR #127 الحالي: HEAD 7b4392130d92eabaa3a28fa312f5526093b4516a؛ exact report-bearing CI #48309836708 SUCCESS.
- سالم راجع diff وأصدر CHANGES_REQUIRED بسبب نقص استعادة تفضيلات SettingsRepository، وعدم اكتمال rollback لمفاتيح SharedPreferences التي لم تكن موجودة في snapshot السابق. التفاصيل في PR #127 comment 7553378671 وIssue #77 comments 7553386419 و7553416178.
- علي يملك الإصلاح على نفس الفرع وPR؛ لا يبدأ AI-020 قبل قبول سالم ودمج AI-019.
- Prompt 17 لم يبدأ؛ لا يوجد ادعاء باختبار جهاز حقيقي أو SAF provider أو OpenList حي.


## لقطة تاريخية بعد قبول تدقيقي خالد — 2026-12-09

- KH-001 report accepted and merged via PR #132 at a91072028f9a6d779b0990797cff4a3912d5532b; exact PR CI #48318165864 SUCCESS.
- KH-002 report accepted and merged via PR #133 at eaf514d98a35ae51e69c3882c90e7285f99805da; exact PR CI #48319113122 SUCCESS.
- القبول يخص تقارير التدقيق فقط؛ لا يوجد إصلاح تطبيق ضمن PR #132 أو #133. الثغرات وملاحظات RTL/accessibility تبقى مفتوحة للتخطيط.
- لقطة تاريخية قبل نقل SD-001..SD-005: كان خالد ينتظر تكليفاً جديداً بعد KH-001 وKH-002. الحالة الحالية الحاكمة هي ملكيته للمهام KH-003..KH-012 وفق آخر ملحق تسليم.
- Current main: eaf514d98a35ae51e69c3882c90e7285f99805da. Main CI #48320914450 كان IN_PROGRESS عند هذا التحديث؛ لا تسجل نجاحاً قبل إعادة فحصه.
- AI-019 / PR #127 ما زال CHANGES_REQUIRED؛ لا يبدأ AI-020 قبل قبول سالم ودمج AI-019.


## لقطة تاريخية — تصحيح نقطة التشغيل — 2026-12-09

- Current main: eaf514d98a35ae51e69c3882c90e7285f99805da؛ main CI #48320914450 SUCCESS.
- AI-019 / PR #127 ما زال CHANGES_REQUIRED؛ HEAD المقدم 7b4392130d92eabaa3a28fa312f5526093b4516a وCI #48309836708 SUCCESS؛ ينتظر تنفيذ علي للتصحيحين المسجلين في Issue #77 comment 7553416178.
- PR #134 (توثيق سالم) HEAD قبل هذا التصحيح f5daba6a5b4af93ade36426329c3d7decac844e4؛ CI #48323138696 SUCCESS على ذلك الرأس. أي commit توثيقي جديد يحتاج CI جديد على exact HEAD النهائي.
- KH-001/#132 وKH-002/#133 مقبولان ومدمجان كتقارير فقط؛ findings التطبيق مفتوحة. خالد WAITING_FOR_ASSIGNMENT.


## لقطة تاريخية — انضمام سعود وتفعيل خالد قبل نقل مهامه — 2026-12-09

أضيف سعود كمنفذ مستقل، وعاد خالد (Manus) من التدقيق فقط إلى التنفيذ المستقل وفق تكليفات سالم. اقرأ `docs/AI_TEAM_ROLES_AND_TASKS_AR.md` وسجل Issue #77 قبل أي عمل.

- سالم: قائد التنفيذ والمراجعة والاعتماد والدمج النهائي؛ `docs/ai-reports/salem/` و`ai/salem/<prompt>-<task>`.
- علي: مالك AI-019/#127 حالياً؛ تقاريره `docs/ai-reports/ali/` وفروعه `ai/ali/<prompt>-<task>`. لا AI-020 قبل قبول #127.
- خالد: KH-003..KH-007؛ تقاريره `docs/ai-reports/khaled/` وفروعه `ai/khaled/<prompt>-<task>`.
- سعود: SD-001..SD-005؛ تقاريره `docs/ai-reports/saud/` وفروعه `ai/saud/<prompt>-<task>`.

كل مهمة بفرع وPR مستقلين، ومهمة واحدة نشطة لكل مساعد. يعلن المساعد الملفات المقترحة والاختبارات في Issue #77 قبل التعديل. يمكن إعداد تحليل وخطة اختبار للمراحل اللاحقة، لكن لا يبدأ تنفيذها قبل ترتيب Prompt والاعتماديات. لا يتشارك المساعدون ملفات أو فروع بعضهم.


## تصحيح حالة AI-019 بعد تسليم علي — 2026-12-09

- علي دمج main `eaf514d98a35ae51e69c3882c90e7285f99805da` في فرع AI-019 بعملية merge عادية، وأصبح الفرع 0 commits behind.
- كود الإصلاحات المقدم: `da88643d838bd012293d77c75aba5576666973ed`.
- التغييرات المبلغ عنها: استكمال whitelist غير السرية من SettingsRepository في backup/restore، التطبيع عبر SettingsPolicy، إزالة مفاتيح whitelist غير الموجودة في snapshot لضمان rollback دقيق، واختبارات round-trip وfault injection بعد تطبيق settings تشمل DB/baseline/SharedPreferences.
- CI #48327961797 على exact HEAD أعلاه كان IN_PROGRESS عند تحديث هذه اللقطة؛ Unit/Robolectric وDebug APK لم تكن قد بدأت. لا تسجل PASS قبل إعادة الفحص.
- الحالة SUBMITTED / UNDER_PRIMARY_REVIEW مبدئياً، وليست ACCEPTED. سالم يعيد مراجعة diff والاختبارات بعد اكتمال CI. لا merge ولا AI-020 حتى قرار القبول النهائي.
- لا يغيّر ذلك طابور سعود وخالد: التحليل وخطط الاختبار مسموحة، والتنفيذ البرمجي يظل تابعاً لترتيب Prompts وتثبيت ملكية الملفات.


## تصحيح CI بعد تسليم AI-019 — 2026-12-09

- علي سلّم الإصلاحات على HEAD `da88643d838bd012293d77c75aba5576666973ed` بعد دمج main؛ لكن CI #48327961797 انتهى `CANCELLED` أثناء Android Lint، ولم تبدأ Unit/Robolectric وDebug APK (SKIPPED).
- طلب سالم من علي إعادة CI كاملاً على exact HEAD أو رأس نهائي جديد. لا يُسجل AI-019 PASS أو ACCEPTED، ولا merge ولا AI-020 حتى نجاح CI ومراجعة سالم المستقلة.
- سعود وخالد يستمران في التحليل وخطط الاختبار؛ أي تنفيذ كود يبقى مشروطاً بترتيب Prompts وتحديد ملكية الملفات. لا يلمس أي منهما ملفات AI-019.
- PR #135 / فريق سعود وخالد: HEAD `78ad45ae510aba446c708ef8627b299d30d7173b`، CI #48329136359 IN_PROGRESS عند آخر تحقق؛ المقارنة مع main `eaf514d98a35ae51e69c3882c90e7285f99805da` أظهرت 13 ملفاً توثيقياً/تقارير فقط، ahead 13 / behind 0.


## Latest startup correction — AI-019 round-three review — 2026-12-09

- Current operational main: `eaf514d98a35ae51e69c3882c90e7285f99805da`; main CI #48320914450 SUCCESS.
- AI-019 / PR #127 remains Ali-owned and Draft/Open. Latest reviewed report-bearing HEAD: `71e5d89a89855693a80d2e2f0c9354fbe3f42bcd`; exact-head CI #48328641316 SUCCESS; Debug artifact #16296878991.
- Salem independently reviewed the six-file PR diff. The latest settings snapshot/restore and SharedPreferences whitelist rollback changes appear present, but a new account-metadata rollback defect remains: accounts inserted by a failed restore are not removed when the pre-restore snapshot is reapplied.
- Required correction is recorded in Issue #77 comment 7555470430. Ali must fix Full and Incremental rollback while preserving existing local credentials/session/path/active state, update the report, and run CI on the exact final report-bearing HEAD.
- Decision remains CHANGES_REQUIRED / UNDER_PRIMARY_REVIEW. Do not merge PR #127 or start AI-020.
- PR #135 is Salem's docs/team-onboarding branch; its previous exact-head CI #48329470463 succeeded on HEAD 9d4875505a8a2c2004ef96fd400b8f21c2d2b040. A documentation refresh is being added, so that CI must be rerun on the resulting exact HEAD before merge.
- No real-device, live SAF-provider, or live OpenList QA is claimed. Prompt 17 remains NOT STARTED.


## نقطة بدء حاكمة — بعد إعادة توزيع سعود إلى خالد — 2026-12-09

هذا القسم هو أحدث نقطة تشغيل ويعلو على أي وصف تاريخي سابق في هذا الملف:

1. المستودع `vbv83557-arch/SAMASSVOD`؛ main المرجعي `eaf514d98a35ae51e69c3882c90e7285f99805da`؛ main CI #48320914450 SUCCESS.
2. سعود PAUSED مؤقتاً؛ لا SD task أو commit أو PR جديد حتى إعادة تفعيل صريحة. احتفظ بفروعه وتقاريره وتحليلاته وتعليقاته دون حذف أو نقل.
3. خالد يملك عشر مهام تنفيذية KH-003..KH-012 بعد نقل SD-001..SD-005 إلى KH-008..KH-012. ابدأ KH-003 فقط بتحليل Prompt 0 وخطة الملفات/الاختبارات، دون كود قبل موافقة سالم. اقرأ `docs/AI_TEAM_ROLES_AND_TASKS_AR.md`.
4. ترتيب خالد حسب Prompt: KH-003 → KH-004 → KH-005 → KH-008 → KH-009 → KH-006 → KH-007 → KH-010 → KH-011 → KH-012.
5. تحليل سعود SD-001 محفوظ في Issue #77 comment 7555637859. KH-008 لا يعيد worker/generation guard المدمج في PR #93؛ يركز على reconciliation وfilter matrix والحالات الناقصة.
6. علي يملك AI-019 / PR #127 فقط. أحدث HEAD `a40ba8e799bbb2e031db9ec0ae06b9c716bef47f`; exact-head CI #48331712846 SUCCESS. مع ذلك، finding rollback للحسابات الجديدة ما زال CHANGES_REQUIRED حسب PR comment 7556074993 وIssue #77 comment 7556076015. لا merge ولا AI-020.
7. سالم يواصل مراجعة AI-019 وقيادة التكامل والتوثيق. PR #135 يوثق إعادة توزيع الفريق؛ أحدث HEAD قبل هذا الملحق `a70ba61af1849b76e969dab2f4bdbcd3f1050119` وCI #48335842185 قيد التنفيذ؛ تحقق من أحدث run على exact HEAD قبل أي merge.
8. لا اختبار جهاز حقيقي أو SAF provider حي أو OpenList live مدعى. Prompt 17 لم يبدأ.
