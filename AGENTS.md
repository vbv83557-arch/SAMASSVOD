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


## 2026-12-10 — Prompt 1–5 reassignment and Prompt 17 test boundary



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



## تسلسل التنفيذ الملزم — Prompts 1–5 (2026-12-10)

التنفيذ متسلسل بين البرومبتات: P1 (KH-013 + AI-029) ثم P2 (KH-014 + SA-001 + AI-030) ثم P3 (KH-015 + SA-002) ثم P4 (KH-016 + AI-031) ثم P5 (KH-017). لا يبدأ أي مالك Prompt لاحقاً قبل إغلاق Prompt السابق؛ يبدأ تلقائياً فور إغلاق البوابة دون طلب موافقة بينية. التحليل غير المعدل للكود مسموح أثناء انتظار dependency. المرجع Issue #77 comment #7585729052.
