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


## مرجع الحالة التشغيلية الحالي — 2026-12-12

الحالة الحاكمة لأعمال Prompts 0–5 وتسليمات الفريق محفوظة في `docs/STATUS_HANDOFF_2026-12-12_AR.md` على فرع سالم `ai/salem/prompt-0-5-status-2026-12-12`. لا تعتمد على ملخصات Project Sources القديمة. آخر main تم فحصه: `d1edfd446921fc94b4d33803af8e941351798714`. لا دمج قبل إعلان علي وخالد وسعود اكتمال طوابيرهم؛ علي وخالد أعلنا الاكتمال، وسعود ما زال مطلوباً منه استكمال تحديث تقارير SD-006/007/008 READ-ONLY وإعلان QUEUE_COMPLETE. سالم وحده يراجع ويقبل ويدمج.


## نقطة متابعة إدارية إضافية — 2026-12-12 (بعد مراجعة PRs وCI)

**مصدر الحالة:** GitHub main `d1edfd446921fc94b4d33803af8e941351798714`، رؤوس PR الحالية، وسجلات Actions على exact HEAD.

### اكتمال الطوابير
- علي: `QUEUE_COMPLETE`.
- خالد: `QUEUE_COMPLETE` للمهام KH-014..KH-017.
- سعود: `QUEUE_COMPLETION_PENDING` حتى الآن؛ لم يصدر بعد إعلان `QUEUE_COMPLETE` بعد تصحيح metadata. سالم أكد نجاح exact-head CI الحالي للتدقيقات وطلب من سعود تحديث التقارير/أوصاف PR ثم إعلان الإغلاق.

### سعود — أدلة CI الحالية الدقيقة
- PR #182 / SD-006: HEAD `8654fc6f191d0097e671dfa7c699bfc273e72fe2`, run #49022265237 SUCCESS.
- PR #183 / SD-007: HEAD `38910f60ff33ebb1be23cbe065a3ab0fd2f41e14`, run #49022280537 SUCCESS.
- PR #184 / SD-008: HEAD `3970e826748ed0811c62f6ae672ef6662dec5e34`, run #49022297002 SUCCESS.
- لكل تشغيل: Android Lint + Unit/Robolectric + Debug APK + artifact upload SUCCESS؛ Signed Release SKIPPED في pull_request.
- تقارير/أوصاف PRs لا تزال تذكر SHA أقدم، ولذلك طُلب تصحيح append-only من سعود. لا تعديل من سالم على فروعه أو تقاريره.
- مقارنة base audit `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23` مع main الحالي أظهرت أن التغييرات الأربعة بينهما محصورة في `.github/workflows/android-ci.yml`; ملفات كود التدقيق المعنية لم تتغير، والنتائج ما زالت ذات صلة بـmain.

### مراجعة سالم المستقلة — Prompt 0–5
- PR #171 / AI-032: `CHANGES_REQUIRED`؛ diff يتضمن تغييراً خارج نطاق المهمة في `.github/workflows/android-ci.yml` ويثبت مرجع Gradle Action غير صالح `0b6dd653...`. طُلب من علي إزالة ملف workflow من PR، وترك إصلاح CI لPR سالم #190.
- PR #172 / KH-014: لا blocker وظيفي إضافي في diff عند المراجعة الحالية؛ stale-cache fallback وعزل الحساب والإلغاء وpagination موثقة. يلزم تصحيح metadata: current HEAD `f7045beda5ae5aade89cf6352be771b37b07b3f0`, run #49005247987 SUCCESS.
- PR #176 / KH-015: لا blocker وظيفي إضافي في diff عند المراجعة الحالية؛ المحرك discovery-only ويصنف قوة الدليل ولا يحذف. يلزم تصحيح metadata: current HEAD `e1b2bf17e061afb65e5923fb91f5776c4c619d42`, run #49005265424 SUCCESS.
- PR #177 / KH-016: `CHANGES_REQUIRED`؛ activeKeys fast path قد يعيد task ID منتهية قبل تنظيف المفتاح في finally. طُلب تحقق حالة المهمة وإزالة المفتاح القديم ذرياً واختبار deterministic للنافذة الزمنية. CI #49015119746 SUCCESS على النسخة السابقة فقط.
- PR #178 / KH-017: لا blocker إضافي في route catalog/wiring؛ التفويض لـMainActivity مثبت في Issue #77 comment 7657682842. CI #49017204226 SUCCESS وCodeQL كما هو مسجل.
- هذه مراجعات وتعليقات وليست ACCEPTED أو موافقة دمج. لا تعديل على فروع المالكين.

### PRs إدارية أخرى
- PR #197 (توثيق سالم): exact HEAD `eb08b7528564cbbe896f5859ea1527564fd346b1`; Android CI #49021947326 SUCCESS، CodeQL #49021941521 SUCCESS. Signed Release skipped في PR. Diff توثيقي append-only، 14 ملفاً، 438 إضافة، صفر حذف. ما زال Draft/Open.
- PR #190 (إصلاح CI): exact HEAD `e875db6bf36367a74e312ca06945b7b1c2c3410f`; Android CI #49003240269 SUCCESS، CodeQL حسب وصف PR SUCCESS. ما زال Draft/Open ولم يدمج.
- PR #187: CI #48982955708 FAILURE؛ لم يُقبل ولم يُدمج.
- PR #188: CI #48989498545 FAILURE قبل runner allocation؛ السبب غير مثبت، ولا يُسجل نجاحاً.
- PRs التنفيذية سعود #179/#180/#181 محفوظة تاريخياً وخارج تفويض READ-ONLY الحالي؛ لا دمج ولا تعديل.

### قرار الدمج الحالي
لا دمج حتى إعلان سعود `QUEUE_COMPLETE` بعد تحديث تقاريره وأوصاف PR، ثم إكمال مراجعة كل PR من الدفعة. بعد فتح البوابة: مراجعة diff/CI exact-head/data/security/compatibility لكل PR، ثم دمج واحد في كل مرة وانتظار Main CI بعد كل دمج. CI الأخضر وحده ليس قبولاً.

### حدود الاختبار
كل تشغيلات PR المذكورة هي CI آلي. جهاز Android فعلي وSAF/OpenList live وplayback وinstall/upgrade/backup/restore على جهاز تبقى `NOT_RUN` حتى Prompt 17.


## تحديث دور صالح — 2026-12-13

صالح مساعد إضافي يعمل عبر OpenCode Mobile. لا يملك مهمة إلا بتكليف مكتوب من سالم في Issue #77. الفرع `ai/saleh/<prompt>-<task>` والتقارير `docs/ai-reports/saleh/`. التكليف الحالي SAH-001 مراجعة READ-ONLY للدفعة المفتوحة فقط. لا يختار مهام أو يغيّر فروع المالكين أو يعتمد أو يدمج. لا تُنقل إليه مهام علي/خالد/سعود/Buffy النشطة؛ كل صاحب مهمة يعالج findings نطاقه بنفسه.


---

## تصحيح الحالة التشغيلية الحاكم — 2026-12-13

الحالة الأحدث معتمدة من GitHub `main` عند `b7b1e70d73ba2af383fd479cef593a0d83f70a2a`، وAndroid Main CI #49112947576 = SUCCESS على exact SHA. تفاصيل رؤوس PRs والـCI والملكية والتبعيات في [التسليم التشغيلي الموحد](STATUS_HANDOFF_2026-12-13_AR.md). لا تعتمد على أي ملخص أقدم عند التعارض.

**BATCH_MERGE_BLOCKED:** لا ACCEPTED جديد ولا MERGE قبل إغلاق findings ومراجعة diff كامل لكل PR. علي وخالد سلّما طوابيرهما المعلنة، وسعود أعلن QUEUE_COMPLETE للتدقيقات READ-ONLY، بينما Buffy لا يزال لديه إصلاحات مفتوحة (#199/#200/#201). صالح مكلف SAH-001 بمراجعة READ-ONLY شاملة؛ لا يحل محل المالكين ولا يعدّل فروعهم. Prompt 17 ما زال NOT STARTED، والاختبارات الحية/الجهازية NOT_RUN.
