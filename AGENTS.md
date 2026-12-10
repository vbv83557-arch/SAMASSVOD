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


## سياسة CI المجمّع — 2026-12-10
- اجمع كل تعديلات المهمة والاختبارات والتقرير ومزامنة main قبل Push النهائي؛ تجنب Push لكل commit وسيط.
- شغّل CI مرة واحدة على exact final PR HEAD. لا تعِد تشغيل نجاح سابق على الرأس نفسه. عند فشل jobs دون تعديل كود، أعد تشغيل jobs الفاشلة فقط إن أمكن.
- أي commit جديد بعد CI يستلزم CI جديداً على الرأس الجديد.
- لا تعطل post-merge main CI أو required checks قبل التحقق من Branch Protection/Rulesets؛ حماية main تتقدم على تقليل عداد Actions.
- PR #152 دمج استدعاءات Gradle الثلاثة (Lint + Unit/Robolectric + Debug APK) في invocation واحد دون حذف أي تحقق؛ راجع تقرير سالم الخاص به.


## تصحيح نتيجة Main post-merge CI #1066 — [VERIFIED] — 2026-12-10

اكتمل CI #1066 / Run ID 48556700557 بنجاح على main SHA 51df6ce89f0b5a37c7bedd7af389e606ad6cad11. جميع الخطوات PASS: scope guard، Android Lint، Unit/Robolectric، Debug APK، Signed Release APK، ورفع Artifacts.
- Debug artifact #16410789224 — 3,877,472 bytes.
- Signed Release artifact #16410783295 — 2,673,193 bytes.
- هذا يثبت CI على main بعد الدمج فقط؛ لا يثبت اختبار هاتف أو OpenList/SAF live.


## تصحيح حالة KH-003 وKH-005 وبوابة Dashboard — [VERIFIED] — 2026-12-10

المرجع الحالي لـmain: `51df6ce89f0b5a37c7bedd7af389e606ad6cad11`. اكتمل Main CI #1066 بنجاح على هذا SHA، بما في ذلك Lint وUnit/Robolectric وDebug APK وSigned Release APK؛ أدلة artifacts مسجلة أعلاه.

### KH-003 / PR #136 — ما زال تحت المراجعة
- الفرع متزامن مع main: 20 ahead / 0 behind؛ HEAD الحالي وقت هذا التصحيح: `d7ba9441819bb9dc13d2b58f8b973a652fa92d85`.
- النطاق: `LogsScreen.kt` و`MainActivity.kt` (Logs wiring فقط) و`LogsScreenTest.kt` وتقرير KH-003.
- CI #1071 / run `48562352521` نجح على هذا الرأس: Android Lint وUnit/Robolectric وDebug APK PASS؛ Signed Release SKIPPED. Debug artifact #16411949283، 3,885,294 bytes.
- ما زال تسليم التقرير غير مكتمل: يجب أن يعكس قسم changed files ملف MainActivity، وأن يضاف ملحق exact-head CI/artifact إلى التقرير نفسه. لذلك لا يُعد PR مقبولاً أو مدموجاً، ولا يُنقل دليل CI إلى رأس لاحق.

### KH-005 / PR #146 — ما زال تحت المراجعة
- الفرع متزامن مع main: 9 ahead / 0 behind؛ HEAD الحالي وقت هذا التصحيح: `5aa4cd09183456584369b8e8145b0c4b5b9b06a0`.
- النطاق تقرير KH-005 فقط، دون تغييرات إنتاجية.
- CI #1070 / run `48560504192` نجح على هذا الرأس: Unit/Robolectric وDebug APK PASS؛ Signed Release SKIPPED. Artifact #16411378830، 3,875,277 bytes، SHA-256 `ff35117855d8b9ad8a4a112f1460c365e8ac2b4a4dbdfd4a7d5f1fb9c6b2bffc`.
- ما زال التقرير يحتاج ملحق exact-head CI/artifact وتصحيح عبارة CI pending، ثم CI جديد على الرأس الذي يحمل التقرير النهائي. لا قبول أو دمج حتى اكتمال ذلك والمراجعة المستقلة.

### بوابة KH-013 / AI-029
- لم يظهر فرع تنفيذ KH-013 `ai/khaled/prompt-1-dashboard-data` ولا فرع AI-029 `ai/ali/prompt-1-dashboard-ui` في فحص الفروع الحالي.
- بعد اكتمال تسليم KH-003 وKH-005 بالتقرير وCI النهائيين، يبدأ خالد KH-013 تلقائياً، وينشر على Issue #77 قائمة الملفات المسموح بها، عقد البيانات، خطة الاختبار وحدود الملكية قبل التنفيذ.
- علي يواصل التحليل read-only فقط؛ يبدأ AI-029 بعد توفر عقد KH-013 وحدود ملفات غير متداخلة. لا تعديل على MainActivity المشترك أو ملفات خالد قبل توثيق seam والملكية.
- سالم وحده يراجع ويقرر ACCEPTED/CHANGES_REQUIRED/REJECTED ويدمج. لا ادعاء باختبار جهاز أو OpenList/SAF حي؛ تلك الاختبارات تبقى NOT_RUN حتى بوابة Prompt 17.


## أحدث تصحيح تسليم KH-003 وKH-005 وفتح KH-013 — [VERIFIED] — 2026-12-10

هذا التصحيح أحدث من ملحق حالة التسليم السابق أعلاه، وي supersedes حالة انتظار تصحيح التقارير. تم التحقق من رؤوس PRs ونتائج GitHub Actions على exact HEAD:

### KH-003 / PR #136
- Final report-bearing HEAD: `97e64fd104aa956a3daa6ab5a9e1c8c451ff2be9`.
- CI #1078 / run `48568457532`: SUCCESS على exact HEAD؛ Unit/Robolectric + Android Lint + Debug APK PASS، Signed Release SKIPPED.
- Debug artifact #16417705511، 3,885,529 bytes، SHA-256 `0165d8b614f21b377bd2a57de93df2134ee16cbcda4db8c137e05049bd575d27`.
- نطاق diff: LogsScreen.kt، MainActivity.kt (Logs wiring فقط)، LogsScreenTest.kt، وتقرير KH-003. لا اختبار هاتف/SAF/OpenList حي.

### KH-005 / PR #146
- Final report-bearing HEAD: `fcd8a424aa7190188ad21d8f16f0081d78d43f70`.
- CI #1079 / run `48569831646`: SUCCESS على exact HEAD؛ Unit/Robolectric + Android Lint + Debug APK PASS، Signed Release SKIPPED.
- Debug artifact #16417292409، 3,873,516 bytes، SHA-256 `c39ad383620f61dc4d895a343255495466b60163d79d338cfc14391074f9d412`.
- النطاق تقرير تحليل فقط، دون تعديل كود إنتاجي أو اختبارات. لا اختبار هاتف/OpenList/تشغيل وسائط حي.

### القرار والمرحلة التالية
- اكتملت متطلبات تسليم التقرير وCI لكلا العملين؛ كلا PR لا يزال Draft/Open وتحت مراجعة سالم المستقلة، ولم يُقبل أو يُدمج بعد.
- كُلّف خالد ببدء KH-013 / Prompt 1 تلقائياً: branch `ai/khaled/prompt-1-dashboard-data`، report `docs/ai-reports/khaled/KH-013-prompt-1-dashboard-data.md`.
- قبل التنفيذ، ينشر خالد file allowlist وdata contract وtest plan وحدود الملكية في Issue #77، مع فحص PRs Dashboard السابقة #23/#26/#27/#99.
- علي يبقى read-only حتى مراجعة عقد خالد، ثم يبدأ AI-029 في branch `ai/ali/prompt-1-dashboard-ui` بملفات UI منفصلة دون ملكية data aggregation أو تداخل MainActivity.
- لا self-approval/merge؛ سالم وحده يقرر المراجعة والدمج.
