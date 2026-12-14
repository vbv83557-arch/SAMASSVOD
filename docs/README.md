# SAMAVOD — فهرس التوثيق

هذا الملف هو نقطة الدخول إلى وثائق المشروع. عند وجود اختلاف، يكون الكود الحالي والاختبارات وملف المواصفات المعتمد مراجع الحقيقة، ثم تُحدّث الوثائق لتطابقها.

## ابدأ من هنا

| إذا كنت تريد... | اقرأ |
|---|---|
| فهم المنتج ومتطلبات التطوير | [README الرئيسي](../README.md) |
| معرفة الحالة التنفيذية الحالية | [PROJECT_EXECUTION_STATUS](../PROJECT_EXECUTION_STATUS.md) |
| معرفة جميع الميزات المطلوبة | [المواصفات الأصلية Prompts 0–17](SAMAVOD_NATIVE_ANDROID_PROMPTS_AR.md) |
| معرفة ما تبقى من أعمال ومشكلات | [سجل المشكلات الموحد](ISSUE_REGISTER_PROMPTS_0_TO_17_AR.md) |
| متابعة الخطة وترتيب العمل | [خارطة الطريق](PROJECT_ROADMAP_AR.md) |
| مراجعة المطابقة للمواصفات | [تدقيق المطابقة الشامل](FULL_PROMPT_COMPLIANCE_AUDIT_AR.md) |
| أرشيف خطة المهام التاريخية 2026-12-07 | [الخطة التاريخية من PR #83](ARCHIVE_PROMPT_0_16_TASK_PLAN_2026-12-07_AR.md) |
| خطة إغلاق Prompts 0–16 قبل Prompt 17 | [خطة الإغلاق](PRE_PROMPT_17_REMAINING_WORK_PLAN_AR.md) |
| متابعة التقدم التفصيلي وسجل الأيام | [سجل التنفيذ](../PROJECT_EXECUTION_STATUS.md) و[سجل العمل الشخصي](SAMASSVOD_PERSONAL_WORK_LOG_AR.md) و[تقرير التسليم](STATUS_HANDOFF_2026-12-09_AR.md) |

## التوثيق التقني

- [نظرة عامة على البنية المعمارية](ARCHITECTURE_OVERVIEW_AR.md)
- [مخطط قاعدة البيانات والترحيلات](DATABASE_SCHEMA_AND_MIGRATIONS_AR.md)
- [عقد تكامل OpenList API](OPENLIST_API_CONTRACT_AR.md)
- [الأمن والخصوصية ونموذج التهديد](SECURITY_AND_PRIVACY_AR.md)
- [استراتيجية الاختبار والتغطية](TEST_STRATEGY_AND_COVERAGE_AR.md)
- [دليل التطوير والبناء واستكشاف الأخطاء](DEVELOPMENT_AND_TROUBLESHOOTING_AR.md)

## الاختبار والإصدار

- [قائمة اختبار الجهاز الحقيقي](ANDROID_DEVICE_QA_CHECKLIST_AR.md)
- [دليل توقيع Android Release](ANDROID_RELEASE_SIGNING.md)
- [صيغة النسخ الاحتياطي التزايدي](INCREMENTAL_BACKUP_FORMAT.md)
- [سجل التغييرات](../CHANGELOG.md)

## مراجعات التنفيذ والتصميم

- [أرشيف تقارير سالم ومراجعاته](ai-reports/salem/README.md)

- [تدقيق الأساس الهندسي](NATIVE_ANDROID_FOUNDATION_AUDIT_AR.md)
- [خطة تفكيك MainActivity](MAINACTIVITY_EXTRACTION_ROADMAP_AR.md)
- [مراجعة Prompt 0](PROMPT_0_ENGINEERING_AUDIT_AR.md)
- [إغلاق فجوات Prompt 0](PROMPT_0_GAP_CLOSURE_AR.md)
- [مراجعة Dashboard](PROMPT_1_DASHBOARD_REVIEW_AR.md)
- [مراجعة File Manager](PROMPT_2_FILE_MANAGER_REVIEW_AR.md)
- [مراجعة Prompts 3–10](PROMPTS_3_TO_10_REVIEW_AR.md)
- [خطة التنفيذ التاريخية](implementation-plan.md)
- [ملاحظات التنفيذ التاريخية](IMPLEMENTATION_NOTES_AR.md)
- [مرجع التصميم](design-reference/)

## المواصفات وسجل QA

- [قائمة اختبار الجهاز](ANDROID_DEVICE_QA_CHECKLIST_AR.md) هي سجل التحقق اليدوي.
- [استراتيجية الاختبار](TEST_STRATEGY_AND_COVERAGE_AR.md) تحدد مستويات الاختبار وحدود كل مستوى.
- [سجل المشكلات](ISSUE_REGISTER_PROMPTS_0_TO_17_AR.md) يسجل العيوب والفجوات.
- [تدقيق المطابقة](FULL_PROMPT_COMPLIANCE_AUDIT_AR.md) يقارن التنفيذ بالمواصفات.

## قواعد تحديث التوثيق

1. حدّث الوثيقة في نفس PR الذي يغير السلوك أو البنية.
2. اذكر commit أو PR المرجعي وتاريخ اللقطة عندما تكون الحالة قابلة للتغير.
3. افصل بين ما هو موجود في main وما هو موجود في PR مفتوح.
4. لا تعتبر اختبار CI اختبار هاتف أو خادم حي.
5. لا تضع أسراراً أو بيانات شخصية حقيقية في الوثائق.
6. لا تنسخ وصفاً تاريخياً دون تاريخ؛ علّم الملاحظات القديمة بوضوح.
7. لا تحذف تاريخاً سابقاً؛ أضف تحديثاً مؤرخاً عند تغير الحالة.

**سياسة توزيع العمل الحالية:** [AI_WORK_ASSIGNMENTS.md](AI_WORK_ASSIGNMENTS.md) و[أدوار الفريق](AI_TEAM_ROLES_AND_TASKS_AR.md).

## متطلبات الميزات التطويرية المستقبلية

- [مواصفات الميزات التطويرية المستقبلية](FUTURE_PRODUCT_FEATURES_SPEC_AR.md): مكتبة المصادر، TMDB، التخزين والنسخ المحلي Offline، مركز OpenList، Developer Mode وTest Center. هذه متطلبات موثقة ومؤجلة التنفيذ إلى ما بعد إغلاق نطاق العمل الحالي.

## تحديثات تشغيلية — 2026-12-07

- [حالة التنفيذ الحالية Prompts 0–17](../PROJECT_EXECUTION_STATUS.md)
- [طابور مهام علي المتتابع AI-017 إلى AI-026](ALI_AUTONOMOUS_TASK_QUEUE_AR.md)
- [سياسة توزيع العمل والاستمرار التلقائي](AI_WORK_ASSIGNMENTS.md)


## أحدث مرجع تشغيلي — 2026-12-09

- [تقرير التسليم والحالة الحالية](STATUS_HANDOFF_2026-12-09_AR.md)
- [سجل التنفيذ Prompts 0–17](../PROJECT_EXECUTION_STATUS.md)
- [خارطة الطريق](PROJECT_ROADMAP_AR.md)
- [سجل المشاكل](ISSUE_REGISTER_PROMPTS_0_TO_17_AR.md)
- [قائمة QA الجهاز الحقيقي](ANDROID_DEVICE_QA_CHECKLIST_AR.md)



## متابعة AI-018 — 2026-12-09

- PR #124 HEAD `5a3176f891d877d41b329ded2714f867024cbff9`; CI [48278297997](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48278297997) SUCCESS.
- اجتاز الكود مراجعة سالم على traversal iterative وcombined-state وatomic backup/ScheduledBackupService tests؛ ينتظر تحديث التقرير وCI النهائي على exact report-bearing HEAD.
- راجع سجل التنفيذ وسجل المشاكل لتفاصيل AI-019 المتوقف وملاحظات الاستعادة.


## Latest operational handoff — 2026-12-10

- [تقرير التسليم والحالة الحالية — 2026-12-10](STATUS_HANDOFF_2026-12-10_AR.md)
- [سجل التنفيذ Prompts 0–17](../PROJECT_EXECUTION_STATUS.md)
- [خارطة الطريق](PROJECT_ROADMAP_AR.md)
- [سجل المشاكل](ISSUE_REGISTER_PROMPTS_0_TO_17_AR.md)
- [سياسة توزيع العمل والملكية الحالية](AI_WORK_ASSIGNMENTS.md)


## CI evidence for the 2026-12-10 status handoff

- Main post-PR-142 CI #48507248753: SUCCESS.
- Current status documentation PR #143: CI #48508471555 SUCCESS on its earlier HEAD 00b138c3048ed48db268177fc3a830da408e70e9; the branch is being updated with a newer evidence delta and needs a new exact-head CI.
- See [latest status handoff](STATUS_HANDOFF_2026-12-10_AR.md) and [live issue register](ISSUE_REGISTER_PROMPTS_0_TO_17_AR.md).


- [أدوار الفريق وتوزيع المهام الحالي](AI_TEAM_ROLES_AND_TASKS_AR.md)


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

## أحدث مرجع تشغيلي — 2026-12-10 بعد دمج KH-004

- تقرير التسليم: STATUS_HANDOFF_2026-12-10_AR.md
- سجل التنفيذ: ../PROJECT_EXECUTION_STATUS.md
- خارطة الطريق: PROJECT_ROADMAP_AR.md
- سجل المشاكل: ISSUE_REGISTER_PROMPTS_0_TO_17_AR.md
- توزيع المهام: AI_WORK_ASSIGNMENTS.md
- خطة ما قبل Prompt 17: PRE_PROMPT_17_REMAINING_WORK_PLAN_AR.md
- آخر main: af8588652b978bac1f13c7e2c2750d7350774871؛ Main CI #48521640724 SUCCESS (Debug + Signed Release). KH-004 مدمج.

## الحالة التشغيلية المحدثة — 2026-12-10

- main af8588652b978bac1f13c7e2c2750d7350774871؛ CI #48521640724 SUCCESS.
- KH-004 مدمج. KH-003 وKH-005 ينتظران تسوية مزامنة/تقرير خالد.
- AI-021/027/028 متزامنة مع main وCI ناجح؛ AI-022/#147 مفتوح تحت المراجعة. راجع تقرير التسليم وسجل التنفيذ لتفاصيل HEADs وartifacts وملكية الملفات.
- Prompt 17 NOT STARTED؛ QA الهاتف وSAF/OpenList live مؤجل.


## تحديث الفهرس — 2026-12-10

- `AI_WORK_ASSIGNMENTS.md`: مرجع الملكية والتوزيع الجديد KH-013..017 / AI-029..031 / SA-001..002 وترتيب P1–P5.
- `TEST_STRATEGY_AND_COVERAGE_AR.md`: سياسة automated CI في كل PR وفصل QA الحي إلى Prompt 17.
- `STATUS_HANDOFF_2026-12-10_AR.md`: حالة الأعمال النشطة والفرع التوثيقي النظيف.


## تصحيح حالة AI-023 بعد الدمج — 2026-12-10

- PR #149 / AI-023 قُبل كتقرير تسوية فقط بعد مراجعة سالم ودمج بدمج عادي عند `6595b5e314e8abb80e4876390168b1b0b54f28ad`.
- Exact-head CI #48546343962 SUCCESS على `273f3c5bae6b56d8c859df06e09fa1a581ab9789`؛ Debug artifact #16405244872 (3,878,952 bytes). Signed Release SKIPPED في PR workflow.
- لا تغييرات تطبيقية في #149. تبقى فجوتا KH-010 فقط ضمن ملكية خالد: UI Add Favorite للملف/المجلد، وRecent row metadata assertions للـlabel/kind/account/path/opened timestamp.
- AI-023 لم يعد مهمة نشطة؛ لا يبدأ AI-029 قبل إغلاق KH-003/#136 وKH-005/#146 ومراجعة توثيقات سالم PR #151، ثم بوابة Prompt 1.
- آخر main بعد الدمج: `6595b5e314e8abb80e4876390168b1b0b54f28ad`؛ يجب إعادة التحقق من CI على هذا SHA قبل تسجيل main post-merge PASS.


## نتيجة Main CI بعد دمج AI-023 — 2026-12-10

[VERIFIED] Main SHA `6595b5e314e8abb80e4876390168b1b0b54f28ad` اجتاز CI #48548706061 بنجاح: Android scope guard، Lint، Unit/Robolectric، Debug APK، وSigned Release APK كلها PASS. Debug artifact #16407102470 (3,875,845 bytes)؛ Release artifact #16406142302 (2,673,193 bytes). هذه نتيجة main exact SHA وليست اختبار هاتف فعلي أو OpenList/SAF live؛ تبقى تلك الاختبارات NOT_RUN حتى Prompt 17.


## أحدث تسليم تشغيلي — 2026-12-11

- [تقرير التسليم التشغيلي 2026-12-11](STATUS_HANDOFF_2026-12-11_AR.md)
- [تقرير سالم: مراجعة ودمج AI-030](ai-reports/salem/SA-MERGE-003-ai030-file-manager-ui.md)
- [PR #162 — تقرير سالم: SA-002 سلامة تنظيف المكررات (قيد المراجعة)](https://github.com/vbv83557-arch/SAMASSVOD/pull/162)
- [تقرير علي: AI-031 — اختبارات واجهة مركز العمليات](ai-reports/ali/AI-031-prompt-4-operations-ui.md)
- [سجل التنفيذ](../PROJECT_EXECUTION_STATUS.md) · [توزيع المهام](AI_WORK_ASSIGNMENTS.md) · [خارطة الطريق](PROJECT_ROADMAP_AR.md) · [سجل المشكلات](ISSUE_REGISTER_PROMPTS_0_TO_17_AR.md)


## أحدث حالة موثقة — 2026-12-11
- main: `fb6b6756399bdef864a46080d22e61e81a2d6d9f`، CI #1184 SUCCESS.
- AI-031 / PR #161: ACCEPTED / MERGED؛ تقرير علي: [AI-031](ai-reports/ali/AI-031-prompt-4-operations-ui.md).
- تقرير سالم لقرار الدمج: [SA-MERGE-003](ai-reports/salem/SA-MERGE-003-ai030-file-manager-ui.md).
- آخر تسليم: [STATUS_HANDOFF_2026-12-11_AR.md](STATUS_HANDOFF_2026-12-11_AR.md).
- السجلات الأساسية: [التنفيذ](../PROJECT_EXECUTION_STATUS.md) · [التكليفات](AI_WORK_ASSIGNMENTS.md) · [خارطة الطريق](PROJECT_ROADMAP_AR.md) · [سجل المشكلات](ISSUE_REGISTER_PROMPTS_0_TO_17_AR.md) · [تدقيق الامتثال](FULL_PROMPT_COMPLIANCE_AUDIT_AR.md).


## Latest operational handoff
- [STATUS_HANDOFF_2026-12-11_AR.md](STATUS_HANDOFF_2026-12-11_AR.md)
- [AI-031 acceptance and merge report](ai-reports/ali/AI-031-prompt-4-operations-ui.md)
- [SA-MERGE-003 review record](ai-reports/salem/SA-MERGE-003-ai030-file-manager-ui.md)


## أحدث تسوية تشغيلية — 2026-12-11

- main `fb6b6756399bdef864a46080d22e61e81a2d6d9f`؛ Main CI #1184 / `48753877228` SUCCESS بما فيه Signed Release.
- AI-031 / PR #161 ACCEPTED / MERGED كاختبارات UI فقط؛ لا يغلق KH-016 أو Prompt 4.
- KH-013 / PR #155: report HEAD `2f54ee0bca25b93597c98c7bd979c02a832f0ced`; CI #1230 / `48758822111` IN_PROGRESS؛ مراجعة العقد والاختبارات الثلاثة الملفات مكتملة، لا قبول قبل exact-head CI.
- AI-029 / PR #156: HEAD `05b544a50afe939b2fc1e5894f9c3eba5656f59c`; CI #1186 SUCCESS على نسخة سابقة، لكن CHANGES_REQUIRED وفق Issue #77. لا wiring أو تعديل MainActivity.
- SA-002 / PR #162: report HEAD `db68423ac2ec7c8895850f53b2008f59bb3ba70d`; CI #1231 / `48758925554` IN_PROGRESS؛ 24 اختباراً مخصصاً، لا قبول قبل exact-head CI والمراجعة النهائية.
- Docs PR #160: HEAD سابق `76531bfe302e2b732b4eb8fe6cfbf6015f73d501` اجتاز CI #1229 / `48758457895`; تحديث السجلات الحالي ينشئ HEAD جديداً وCI جديداً مطلوباً.
- KH-014/KH-015/KH-016 لم تبدأ؛ Prompt 17 NOT_STARTED، والاختبارات الحية NOT_RUN/DEFERRED.

للحالة الحية والتكليفات الدقيقة استخدم Issue #77 وملفات STATUS_HANDOFF وPROJECT_EXECUTION_STATUS.

## أحدث روابط التنفيذ — 2026-12-11 13:36 (+03:00)

- [PR #155 — KH-013 DashboardData (مدمج)](https://github.com/vbv83557-arch/SAMASSVOD/pull/155)
- [PR #156 — AI-029 Dashboard UI (CHANGES_REQUIRED)](https://github.com/vbv83557-arch/SAMASSVOD/pull/156)
- [PR #162 — SA-002 Duplicate cleanup safety (قيد مراجعة سالم)](https://github.com/vbv83557-arch/SAMASSVOD/pull/162)
- [PR #160 — توثيق حالة المشروع](https://github.com/vbv83557-arch/SAMASSVOD/pull/160)
- [Issue #77 — التنسيق والتكليفات الرسمية](https://github.com/vbv83557-arch/SAMASSVOD/issues/77)

## روابط الحالة التشغيلية الحالية — 2026-12-11

- [PR #155 — KH-013 DashboardData (MERGED)](https://github.com/vbv83557-arch/SAMASSVOD/pull/155)
- [PR #156 — AI-029 Dashboard UI (CI pending/review)](https://github.com/vbv83557-arch/SAMASSVOD/pull/156)
- [PR #162 — SA-002 Duplicate cleanup safety (report CI pending)](https://github.com/vbv83557-arch/SAMASSVOD/pull/162)
- [PR #160 — توثيق الحالة وخارطة الطريق](https://github.com/vbv83557-arch/SAMASSVOD/pull/160)
- [Issue #77 — التكليفات والتسليمات الرسمية](https://github.com/vbv83557-arch/SAMASSVOD/issues/77)
- [تقرير سالم: مراجعة واعتماد AI-029 Dashboard UI](ai-reports/salem/SA-REVIEW-004-ai029-dashboard-ui.md)

## الحالة والروابط المعتمدة — 2026-12-11

- [Issue #77 — التكليفات والقرارات](https://github.com/vbv83557-arch/SAMASSVOD/issues/77)
- [PR #156 — AI-029، MERGED](https://github.com/vbv83557-arch/SAMASSVOD/pull/156)
- [PR #162 — SA-002، قيد المراجعة](https://github.com/vbv83557-arch/SAMASSVOD/pull/162)
- [PR #160 — تسوية التوثيق](https://github.com/vbv83557-arch/SAMASSVOD/pull/160)

## الحالة الحاكمة الأحدث — 2026-12-11 (بعد دمج AI-029 ومزامنة SA-002)

هذه اللقطة هي المرجع التشغيلي الأحدث، وتعلو على أي snapshots أقدم داخل هذا الملف. راجع Issue #77 وGitHub قبل كل تغيير.

- **main:** `719722c945a7e838eb55bc7cff4f19c31be400a5`; Main CI `48769750152` SUCCESS على exact merge SHA، Debug وSigned Release artifacts موجودان.
- **KH-013 / PR #155:** MERGED؛ قبول عقد DashboardData فقط، لا production adapter.
- **AI-029 / PR #156:** ACCEPTED / MERGED عند `719722c945a7e838eb55bc7cff4f19c31be400a5`. القبول خمسة ملفات presentation/renderer/tests/report فقط؛ لا MainActivity wiring، ولا إغلاق Prompt 1 الإنتاجي.
- **SA-002 / PR #162:** UNDER_PRIMARY_REVIEW؛ synchronized code HEAD `1c3707ce4771bc16b6c84f2ec3321413c84acea8`; 56 ahead / 0 behind main. CI `48770915717` SUCCESS؛ Scope Guard/Lint/Unit-Robolectric/Debug artifact PASS، Signed Release SKIPPED. Artifact #16516761962 (3,964,931 bytes). Targeted tests 26. report-bearing HEAD `a1473cd3f95d16318cc5d5993d77c5b3d8f421c8`; exact-head CI `48772610178` IN_PROGRESS.
- **KH-014 / Prompt 2:** تدقيق خالد read-only مقبول؛ التنفيذ NOT_STARTED ومحجوب عن MainActivity حتى دمج SA-002. الفجوات: refresh stale-cache fallback، pagination no-progress، host/controller integration tests؛ نطاق Prompt 2 الكامل مسجل في Issue #77.
- **SA-001 / PR #157، AI-030 / PR #159، AI-031 / PR #161:** MERGED ضمن النطاقات المحدودة؛ لا يعني ذلك إكمال Prompt 2 أو Prompt 4.
- **KH-015 / KH-016 / KH-017:** NOT_STARTED. **Prompt 17:** NOT_STARTED.
- **QA الواقعي:** هاتف فعلي، SAF/OpenList live، playback، install/upgrade/restore = NOT_RUN / DEFERRED إلى Prompt 17.
- **Docs PR #160:** HEAD قبل هذه الإضافات `dbeb8184369208319df27e40a827e4530df7339a`; CI على predecessor `d76e9787ebd3802958e3606dfb7af4cdb21ed544` run `48771469419` SUCCESS، Debug artifact #16516898769 (3,940,445 bytes). هذه الإضافات تتطلب exact-head CI جديداً.
- PRs الوثائق القديمة #158/#153/#140/#135/#134 محفوظة تاريخياً وليست مهاماً نشطة.

لا دمج لمجرد CI أخضر. سالم وحده يراجع diff كاملاً، exact-head CI، سلامة البيانات والأمان والتوافق، ويقرر القبول والدمج. لا تحذف فروعاً أو تقارير تاريخية.

## AI-032 / Prompt 5 More Hub UI — تكليف جديد — 2026-12-11

- Ali assigned an isolated host-consumable presentation/renderer slice on `ai/ali/prompt-5-more-hub-ui` (base main `719722c945a7e838eb55bc7cff4f19c31be400a5`).
- Five-file allowlist only: MoreHubUiPresentation.kt, MoreHubUiRenderer.kt, two focused tests, and `docs/ai-reports/ali/AI-032-prompt-5-more-hub-ui.md`.
- MainActivity, Sections, SideDrawer, SideDrawerNavigation and production navigation/API/DB/operations are denied. KH-017 remains Khaled's integration/feature ownership; AI-032 does not complete Prompt 5.
- Status: ASSIGNED; implementation not yet verified. Official scope: Issue #77 comment 7619058062.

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
- **تقارير علي:** تبقى في `docs/ai-reports/ali/` ويملك علي محتواها؛ قرارات سالم تحفظ في `docs/ai-reports/salem/` وIssue #77.

لا merge لمجرد CI أخضر. سالم وحده يراجع diff وCI exact-head ومخاطر البيانات والأمان ويصدر قرار القبول والدمج. تحفظ الفروع والتقارير التاريخية.

## Latest verified handoff — 2026-12-11

- [Current operational handoff](STATUS_HANDOFF_2026-12-11_AR.md)
- [SA-002 duplicate-cleanup safety report](ai-reports/salem/SA-002-prompt-3-duplicate-safety.md) — ACCEPTED / MERGED in PR #162.
- Official task coordination: GitHub Issue #77.



## أحدث تصحيح للفهرس التشغيلي — 2026-12-11

- current main: `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`; Main CI #48780177959 SUCCESS على exact SHA.
- تقرير التسليم الحالي: [STATUS_HANDOFF_2026-12-11_AR.md](STATUS_HANDOFF_2026-12-11_AR.md)، ويحتوي تصحيح SA-002 merge وKH-014 authorization وحالة AI-032.
- قناة القرارات والتكليفات: [GitHub Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77).


## أحدث تصحيح لحالة AI-032 — 2026-12-11 (بعد مزامنة Ali مع main)

[VERIFIED] PR #171 / AI-032 أصبح على report-bearing HEAD `cbf12be481a159b1a737864f901b63399239ac7f`، بعد دمج main `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23` بدمج عادي عند `d9f3781b9266ce5a889faf3ba7ec2f056fb25688`. Compare الحالي 21 ahead / 0 behind، والـdiff ما زال خمسة ملفات فقط.

- علي أصلح accessibility grouping للبطاقة، وأضاف اختبار empty-category مستقل واختبار 320×480dp للتمرير والوصول إلى الفئة الأخيرة.
- بقيت نقطة مراجعة واحدة: اختبار Robolectric مستقل لبطاقة UNAVAILABLE يثبت أن البطاقة نفسها عقدة وصول واحدة قابلة للاكتشاف مع contentDescription كامل (title/description/unavailable status/reason)، وأن title/description/status descendants مخفية عن شجرة الوصول، مع بقاء البطاقة disabled/non-clickable وعدم تنفيذ callback.
- Exact-head CI #1323 / run `48782354560` على `cbf12be...` IN_PROGRESS؛ لا PASS قبل اكتماله، وأي commit لاحق يتطلب CI جديداً على exact report-bearing HEAD.
- تقرير علي `docs/ai-reports/ali/AI-032-prompt-5-more-hub-ui.md` ما زال يحتاج تحديثاً يعكس HEAD الحالي وعدد الاختبارات والنتيجة النهائية؛ لا يعتمد نص التقرير القديم أو CI predecessor.
- PR #171 يبقى Draft / CHANGES_REQUIRED؛ لا merge ولا self-approval. KH-017 يبقى ملك خالد.

هذا التصحيح يحل محل ملحق AI-032 السابق الذي ذكر ثلاث نقاط مفتوحة، ولا يحذف سجل المراجعات أو CI السابق.

## تقارير المساعدين — سعود

- فهرس تقارير سعود وتكليفاته الجديدة SD-006..SD-010: [ai-reports/saud/README.md](ai-reports/saud/README.md).
- قرار إعادة التفعيل وتوزيع المهام: [SA-REACTIVATE-001](ai-reports/salem/SA-REACTIVATE-001-saud-sd006-sd010.md).
- قناة التنسيق والقرارات: [GitHub Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77).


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

[VERIFIED] Issue #77 comment 7621591125 يجيز لعلي وخالد وسعود تنفيذ المهام المستقلة بالتوازي دون انتظار بعضهم أو ACK/قبول سالم. يمكن فتح فروع متعددة لكل مالك إذا لم تتداخل الملفات؛ عند dependency يتوقف الربط فقط وتستمر الأجزاء المستقلة بfixtures/fakes اختبارية موثقة. لا كتابة متزامنة على الملف نفسه.

- علي: يكمل AI-032 / PR #171 مع تحديث التقرير وCI على exact HEAD، ثم AI-029/030/031 إن بقيت غير مكتملة بعد فحص PRs والفروع؛ UI/presentation/tests المستقلة مسموحة بfixtures، دون backend أو ملفات خالد. Prompt 17 محجوب حتى اكتمال Prompts 0–16.
- خالد: يكمل KH-014..KH-017 بالتوازي بفروع مستقلة؛ KH-014 وفق Issue #77 comment 7620214799. يمنع تداخل MainActivity/Sections/SideDrawer وOperationQueue وScanEngine؛ يعزل الجزء المتداخل أو يسجله BLOCKED. لا يكرر منطق SA-002.
- سعود: ثلاث مهام READ-ONLY فقط: SD-006 Prompt 6 scan correctness؛ SD-007 Prompt 6 backup execution/atomicity/scheduling؛ SD-008 Prompt 8 backup/restore integrity/privacy/compatibility. تقاريرها بالترتيب في docs/ai-reports/saud/SD-006-prompt-6-scan-correctness.md وSD-007-prompt-6-backup-execution.md وSD-008-prompt-8-backup-restore-integrity.md. قائمة SD-006..SD-010 السابقة superseded؛ SD-009/SD-010 جُمعتا ضمن SD-008. لكل مهمة فرع وPR مستقل، ولا انتظار لمراجعة السابقة لبدء التالية.
- سالم يؤجل بدء دفعة الدمج حتى يعلن الثلاثة اكتمال جميع مهامهم وتسليم PRs والتقارير وCI. يحق له المتابعة والمراجعة المبكرة وإرسال الملاحظات دون دمج. بعد اكتمال الدفعة يراجع ويدمج PR واحداً في كل مرة بدمج عادي وMain CI SUCCESS على كل merge SHA.

لا self-approval/merge من المنفذين. حافظ على ثوابت التطبيق والبيانات وOpenList/auth/session واللغتين وRTL، ولا تحذف التاريخ أو تستخدم force-push/rebase. اختبارات الجهاز وSAF/OpenList الحية والوسائط والترقية/الاستعادة تبقى NOT_RUN حتى Prompt 17 والتنفيذ الفعلي.


---

## تحديث الفهرس التشغيلي — 2026-12-11

- [تقرير سالم: ترحيل CI وحالة دفعة الفريق (SA-CI-003)](ai-reports/salem/SA-CI-003-live-ci-migration-and-team-status-2026-12-11.md)
- [لوحة تقدم الفريق والتحقق (2026-12-11)](ai-reports/salem/SA-PROGRESS-DASHBOARD-2026-12-11.md)
- [تقرير التسليم التشغيلي 2026-12-11](STATUS_HANDOFF_2026-12-11_AR.md)
- CI اليومي: `SAMASSVOD_CI` لـLint وUnit/Robolectric وDebug APK. Signed Release يبقى في CI الخاص.
- لا دمج قبل اكتمال طوابير علي وخالد وسعود وتسليم جميع PRs والتقارير ونتائج CI؛ سالم وحده يراجع ويعتمد ويدمج.


## أحدث لوحة الحالة
- [لوحة تقدم الفريق Prompts 0–16 — 2026-12-11](../docs/ai-reports/salem/SA-PROGRESS-DASHBOARD-2026-12-11.md)
- [تسليم الحالة التشغيلي — 2026-12-11](STATUS_HANDOFF_2026-12-11_AR.md)


## أحدث تقرير إداري
- [تقرير المتابعة الإدارية 2026-12-11](ai-reports/salem/SA-ADMIN-FOLLOWUP-2026-12-11.md)
- [تقرير التسليم التشغيلي 2026-12-11](STATUS_HANDOFF_2026-12-11_AR.md)
