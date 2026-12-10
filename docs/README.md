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

**مؤجل بناءً على قرار مالك المشروع:** وثيقة توزيع المهام بين أنظمة الذكاء الاصطناعي ستُنشأ في مرحلة لاحقة، وليست ضمن هذا التحديث.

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
