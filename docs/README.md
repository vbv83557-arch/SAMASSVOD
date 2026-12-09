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
| متابعة التقدم التفصيلي وسجل الأيام | [PR #62 — القائمة الرئيسية وسجل العمل الشخصي](https://github.com/SACM871/SAMASSVOD/pull/62)؛ الملفان موجودان في طلب سحب مفتوح، وليسا ضمن main بعد |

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
