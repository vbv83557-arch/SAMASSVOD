# SAMASSVOD — تعليمات الوكلاء البرمجيين

**المستودع التشغيلي المعتمد:** `vbv83557-arch/SAMASSVOD` — https://github.com/vbv83557-arch/SAMASSVOD  
**قناة التنسيق:** https://github.com/vbv83557-arch/SAMASSVOD/issues/77  
**قاعدة المراجع التاريخية:** `SACM871/SAMASSVOD` اسم المالك السابق؛ يُحفظ داخل السجلات التي توثق أحداثاً وPRs وCI تاريخية كما وقعت. لا تستخدمه في الروابط التشغيلية الجديدة أو التكليفات الحالية. لا تفترض أن وجود المستودع الجديد يثبت وحده تنفيذ GitHub Transfer رسمياً.


هذه التعليمات تنطبق على كل مساعد يعمل في المستودع. أسماء التشغيل الحالية:
- **سالم:** ChatGPT الرئيسي؛ قائد التنفيذ والتكامل والمراجعة والاعتماد النهائي.
- **علي:** ChatGPT الثاني؛ منفذ مستقل للمهام التي يكلفه بها سالم فقط.

الأسماء القديمة «ChatGPT الرئيسي» و«ChatGPT الثاني» تعني سالم وعلي على الترتيب. لا تعني هذه التسمية وجود اتصال مباشر بين الجلستين؛ قناة التواصل المشتركة المعتمدة حصراً هي GitHub Issue #77:
https://github.com/vbv83557-arch/SAMASSVOD/issues/77

قبل أي عمل:
1. اقرأ بالكامل `docs/AI_AGENT_START_HERE_AR.md`.
2. اقرأ بالكامل `docs/AI_WORK_ASSIGNMENTS.md`.
3. اقرأ مواصفات `docs/SAMAVOD_NATIVE_ANDROID_PROMPTS_AR.md`.
4. اقرأ أحدث حالة وخارطة الطريق وسجل المشاكل والميزات ذات الصلة من GitHub `main`.

**مزامنة GitHub إلزامية:** قبل كل مهمة جديدة، اجلب أحدث commit من `main`، ثم اقرأ أحدث نسخ الملفات المرجعية مباشرة من المستودع. ملفات Project Sources المرفوعة قديمة وليست مصدراً للحقيقة ولا تتزامن تلقائياً. إذا تعذر الوصول إلى GitHub، لا تبدأ التنفيذ اعتماداً على نسخة محلية قديمة؛ أبلغ المالك.

**توزيع الأدوار:**
- سالم: يحدد المهام والنطاق والمالك والفرع والملفات ومعايير القبول، يراجع عمل علي، ويملك قرار الاعتماد والدمج النهائي.
- علي: ينفذ التكليف المسجل باسمه فقط، يجري self-review، ويرفع PR وتقريراً بحالة SUBMITTED؛ لا يختار مهمة من تلقاء نفسه ولا يعتمد تقريره ولا يدمج.
- Claude أو أي مساعد إضافي: لا يملك مهمة إلا بتكليف صريح موثق من سالم.

**قناة التواصل:**
- جميع رسائل التنسيق والتكليف والتسليم بين سالم وعلي تكون في Issue #77 أو تعليقات PR المرتبطة بها.
- يبدأ رد علي بـ `[ALI → SALEM]`، ويبدأ تكليف/رد سالم بـ `[SALEM → ALI]`.
- استخدم `[BLOCKED]` للعوائق و`[VERIFIED]` للنتائج التي تم التحقق منها.
- لا تفترض أن أحد المساعدين يرى محادثة الآخر؛ يجب نقل كل معلومة لازمة إلى GitHub.

**قواعد العمل:**
- لا تعدّل `main` مباشرة. استخدم فرعاً وPR مستقلين.
- لا تعدّل ملفات أو فروع يملكها مساعد آخر. لكل مهمة Owner واحد ونطاق ملفات مسموح ومحظور.
- فروع سالم: `ai/salem/<prompt>-<task>`.
- فروع علي: `ai/ali/<prompt>-<task>`.
- جميع تقارير علي، بما فيها التقارير القديمة التي كُتبت عندما كان اسمه ChatGPT الثاني أو secondary-chatgpt، تحفظ تحت `docs/ai-reports/ali/`. المسار `docs/ai-reports/secondary-chatgpt/` متوقف ولا تُنشأ فيه تقارير جديدة. تُحفظ أسماء المهام والتواريخ والبصمات والمراجع التاريخية داخل التقارير كما هي.
- حالة تقرير علي بعد التسليم `SUBMITTED` فقط؛ سالم وحده يقرر `ACCEPTED` أو `CHANGES_REQUIRED` أو `REJECTED`.
- لا دمج قبل مراجعة diff كاملة ونجاح الاختبارات وCI على آخر commit والتحقق من عدم وجود مخاطر بيانات أو أسرار أو كسر توافق.
- التزم بترتيب Prompts 0–17 ولا تتجاوز ترتيب المشروع الموثق.
- حافظ على ثوابت الحزمة والإصدار والتوقيع وOpenList وقاعدة البيانات والبيانات وRTL واللغتين. لا تضف AppMama أو تكاملاً خارج نطاق SAMASSVOD.
- لا تدّعِ اختبار هاتف فعلي أو OpenList حي ما لم يحدث فعلاً. الاختبار الشامل يبقى ضمن Prompt 17.
- أرسل تقريراً بالعربية بعد كل مهمة يوضح الفحص والتغيير والاختبارات وPR/CI والمتبقي.

عند قول المالك «كمل»، افحص GitHub والمهام النشطة أولاً. علي لا يبدأ إلا إذا وجد تكليفاً صريحاً باسمه ونطاقه في سجل توزيع المهام أو Issue #77.


## Operational authority update — 2026-12-10

- The current operational handoff is docs/STATUS_HANDOFF_2026-12-10_AR.md. Older handoffs and dated status blocks remain historical; use the newest dated block when statements conflict.
- Salem is the project lead and final acceptance/merge authority. Salem reports belong under docs/ai-reports/salem/.
- Ali is the same assistant identity formerly called secondary-chatgpt. New reports belong only under docs/ai-reports/ali/; the retired docs/ai-reports/secondary-chatgpt/ path must not receive new reports.
- Khaled is an independent implementation owner for his explicitly assigned KH tasks; his reports belong under docs/ai-reports/khaled/. Keep his branch and file scope separate from Ali and Salem.
- Every merge requires a review of the full diff, exact-head CI, data/security/compatibility checks, and updates to the issue register, execution status, roadmap, handoff, compliance audit and relevant report. Do not treat a green CI as acceptance.
- Preserve historical PRs, branches, reports and issue comments unless a documented decision explicitly supersedes them. Never force-push or rebase task branches where the assignment requires normal merge synchronization.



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

## Latest operational handoff — 2026-12-11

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

## Latest operational handoff — 2026-12-11 13:36 (+03:00)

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

## Latest verified handoff after KH-014 audit — 2026-12-11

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



## تصحيح تشغيلي — 2026-12-11 بعد دمج SA-002

[VERIFIED] main المعتمد في لقطة PR #160/#171 هو `719722c945a7e838eb55bc7cff4f19c31be400a5`، وMain CI #1184 / run `48769750152` SUCCESS على هذا SHA. SA-002 / PR #162 مدمج عند `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`، وMain CI بعد الدمج #48780177959 SUCCESS على exact merge SHA. ثم دُمج AI-029 / PR #156 ضمن نطاق presentation المحدود.

- KH-014 مفوض لخالد عبر Issue #77 comment 7620214799، لكن base المذكور في التكليف أقدم من main الحالي؛ يجب دمج main `719722c...` عادياً في فرعه قبل أي commit، ثم نشر SHA والملفات والاختبارات في Issue #77. لا rebase أو force-push.
- AI-032 / PR #171 يبقى Draft / CHANGES_REQUIRED على HEAD `713104ddf8e174ba64a694626efd6cc478f3dab2`. CI #48776743842 SUCCESS على exact HEAD (18 targeted tests؛ Debug artifact #16519437825؛ Signed Release SKIPPED). لا قبول قبل accessibility grouping، empty-category omission test، narrow/short-screen scroll test 320x480dp، وتحديث تقرير علي ثم exact report-bearing CI جديد.
- KH-015/KH-016/KH-017 ما زالت مفتوحة. Prompt 17 NOT_STARTED؛ الجهاز الفعلي وSAF/OpenList live والوسائط والتثبيت/الترقية/الاستعادة NOT_RUN/DEFERRED.

يحفظ هذا التصحيح التاريخ السابق ولا يستبدله.

## تصحيح مرجع main — 2026-12-11 (أحدث من الملحق السابق مباشرة)

[VERIFIED] فحص Git ref المباشر `refs/heads/main` يثبت أن SHA الحالي هو `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`. هذا هو merge commit الخاص بـ SA-002 / PR #162، وMain CI #48780177959 SUCCESS على exact SHA مع Scope Guard وLint وUnit/Robolectric وDebug APK وSigned Release APK PASS. أما `719722c945a7e838eb55bc7cff4f19c31be400a5` فهو baseline السابق قبل دمج SA-002، وCI #48769750152 يخص ذلك الرأس السابق فقط.

[VERIFIED] تكليف KH-014 في Issue #77 comment 7620214799 يحدد base `254bf64...` وهو current main الصحيح؛ لا يلزم sync إضافي قبل بدء خالد إذا لم يتحرك main. إذا تقدم main قبل أول commit، يجب دمج أحدث main بدمج عادي وتشغيل CI على exact HEAD. هذا التصحيح يحل محل أي سطر في الملحق السابق وصف 719722c بأنه current main، مع إبقاء ذلك السجل التاريخي محفوظاً.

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

## ملحق حاكم — استقلال الفريق وCI — 2026-12-11

- فريق التنفيذ الحالي: سالم (مدير المشروع وصاحب قرار المراجعة والدمج)، علي، خالد، سعود. يعمل المنفذون الثلاثة بالتوازي على المهام والفروع والملفات المسندة إليهم.
- لا يتدخل سالم في تنفيذ مهام علي أو خالد أو سعود، ولا يعدّل فروعهم أو ملفاتهم. لا كتابة متزامنة على الملف نفسه؛ يُعالج التعارض بتحديد الملكية وإرسال الملاحظة لصاحب المهمة.
- لا يحتاج المنفذ إلى موافقة جديدة للانتقال إلى مهمة مستقلة مصرح بها في طابوره. الاعتماد التقني الجزئي لا يوقف الأعمال المستقلة.
- تقارير سالم حصراً في `docs/ai-reports/salem/`. قناة التنسيق الرسمية Issue #77.
- `SAMASSVOD_CI` هو CI اليومي لمهام التطبيق: Lint + Unit/Robolectric + Debug APK. CI الخاص بالمصدر يظل مسؤولاً عن Signed Release؛ لا توقفه قبل بديل توقيع آمن ومختبر.
- كل تقرير تسليم يسجل الفرع وPR وexact source SHA ورابط CI ونتيجته وDebug artifact والاختبارات غير المنفذة. CI على SHA أقدم لا يثبت HEAD الحالي.
- لا دمج قبل إعلان علي وخالد وسعود اكتمال طوابيرهم وتسليم كل PR والتقرير ونتيجة CI. بعد اكتمال الدفعة يراجع سالم كل PR مستقلاً، ثم يدمج واحداً في كل مرة وينتظر Main CI بعد كل دمج.
- اللقطة التفصيلية المؤرخة 2026-12-11: [SA-CI-003](docs/ai-reports/salem/SA-CI-003-live-ci-migration-and-team-status-2026-12-11.md).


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