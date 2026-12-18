# SAMASSVOD — تعليمات الوكلاء البرمجيين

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


## تحديث صلاحية التشغيل — 2026-12-10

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


## أحدث مؤشر لتسليم التشغيل — 2026-12-14

Use `docs/STATUS_HANDOFF_2026-12-14_AR.md` as the current operational handoff; dated entries before it remain historical. Current main is `1838ab97a7ad5a0697141c353175529a6195f0e4`, with Android CI #49283797063 and Dynamic/CodeQL #49283795596 SUCCESS on that exact SHA. Ali and Khaled declared QUEUE_COMPLETE; Saud's SD-006..SD-008 scope was closed by Salem's owner-delegated takeover (not a personal statement from Saud). Current SD-006 implementation PR #201 is CHANGES_REQUIRED and is not merged. Prompt 17 remains NOT_STARTED; live/device checks remain NOT_RUN.

## استثناء المعالجة المفوض من المالك — 2026-12-14

The repository owner explicitly delegated Salem to repair PR #209 and PR #201 in the current conversation. This is a narrowly scoped exception to the default prohibition on editing another agent's task branch: Salem may update only the two named PR branches and directly required reports/metadata. No other teammate branch or task is authorized. Use normal merge commits only; no rebase/force-push or direct main edits. Full-diff review, exact-head CI, post-merge Main CI, and final acceptance gates remain mandatory.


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


## سياسة سالم لمراجعة الدفعات والدمج المتسلسل — 2026-12-14

The permanent operating procedure is documented in `docs/ai-reports/salem/SAH-014-batch-review-sequential-merge-policy-2026-12-14.md` and recorded in GitHub Issue #77. Apply it on every review cycle: inventory/classify the entire open PR batch; fully review each current candidate; obtain SACM871's independent approval on each exact latest PR HEAD; then merge one PR at a time and wait for Android Main CI plus Dynamic/CodeQL SUCCESS on the exact resulting `main` merge SHA before the next merge. Batch review and batch approval do not authorize concurrent/bulk merging. Salem retains per-PR ACCEPTED / CHANGES_REQUIRED / REJECTED and final merge authority. Preserve historical PRs/branches/reports and teammate ownership boundaries.


## أحدث نقطة تحقق تشغيلية موثقة — 2026-12-14 (SAH-016)

Production `main` is `ea6a10e893b4514c9ae724e8237986323fe31925`, the squash merge of PR #220 / SAH-015. Android Main CI #49349453147 and Dynamic/CodeQL #49349448527 both completed SUCCESS on that exact SHA. The complete current open-PR inventory and dispositions are recorded in `docs/ai-reports/salem/SAH-016-post-pr220-main-ci-batch-review-2026-12-14.md` and Issue #77. No open PR qualifies for merge at this checkpoint; preserve historical branches/reports and keep CHANGES_REQUIRED snapshots with their owners for reconciliation. Continue the batch-review / exact-head independent approval / sequential merge policy already documented above. Prompt 17 remains NOT_STARTED; live/device QA remains NOT_RUN; public-release readiness remains NOT_READY.

## أحدث نقطة تحقق تشغيلية — 2026-12-14 (SAH-017 / PR #222)

[VERIFIED] Production `main` is `f220a7c7d758316bda40481f6758da02d12b3597`, the squash merge of PR #222 / SAH-016. Post-merge Android Main CI #49358400580 and Dynamic/CodeQL #49358398600 both completed SUCCESS on that exact SHA. Use `docs/STATUS_HANDOFF_2026-12-14_AR.md` and `docs/ai-reports/salem/SAH-017-post-pr222-main-ci-batch-refresh-2026-12-14.md` as the newest operational checkpoint. No current open PR qualifies for merge. Prompt 17 remains NOT_STARTED; live/device QA remains NOT_RUN; public-release readiness remains NOT_READY. Preserve all historical branches and reports.
