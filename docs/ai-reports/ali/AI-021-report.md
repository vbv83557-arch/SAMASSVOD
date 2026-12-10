# AI-021 — تقرير Prompt 10: دقة التحليلات ودورة الحياة

**المنفذ:** علي  
**الحالة:** SUBMITTED — اختبارات تحليلية مستقلة أضيفت على فرع منفصل؛ CI على الرأس النهائي قيد التحقق.  
**المهمة:** AI-021 / Prompt 10 — Analytics accuracy and lifecycle  
**الفرع:** `ai/ali/prompt-10-analytics-accuracy-lifecycle`  
**Base:** `main` عند `9f9d9814ebe724eaa01df1dfc320c6437568d034`  
**PR:** [#145](https://github.com/vbv83557-arch/SAMASSVOD/pull/145) — Draft / Open / غير مدمج  
**آخر commit برمجي:** `c7006b2c3ec5ce2f7bdd04ead681feacbde967db`

## 1. المهمة وPrompt

- **رقم المهمة:** AI-021
- **Prompt:** 10 — Analytics accuracy and lifecycle.
- **الهدف:** زيادة التغطية الآلية لدقة snapshot والفلاتر والفترة، حالات empty/partial، رفض النتائج القديمة، وملاءمة التنفيذ على worker thread، دون اختراع بيانات تاريخية أو أرقام غير موجودة.

## 2. ما فُحص قبل التنفيذ

- قرأت أحدث `main` وملفات `AGENTS.md` و`docs/AI_AGENT_START_HERE_AR.md` و`docs/AI_WORK_ASSIGNMENTS.md` و`docs/ALI_AUTONOMOUS_TASK_QUEUE_AR.md` ومواصفات Prompt 10 وسجل المشاكل ذي الصلة.
- تحققت أن AI-020 / Prompt 9 سبق تنفيذه عبر PR سالم #108، المدمج عند `f524a944821b1469cc843935ab296e1e9f54cf0b`، مع CI #48003700668 SUCCESS على رأسه البرمجي؛ لم أكرر هذا العمل.
- راجعت PR #93 الخاص بتحويل تجميع التحليلات إلى الخلفية، وهو مدمج. راجعت `AnalyticsRequestGate` و`AnalyticsSnapshotBuilder` و`AnalyticsDashboardBuilder` واختباراتها ومواضع استدعائها في `MainActivity.kt`.
- فحصت الفروع النشطة ومقارنة الملفات. PRs خالد #136 و#137 يغيران `MainActivity.kt`، لذلك لم أعدّل هذا الملف أو `ScanDatabase.kt` أو أي ملف تنفيذ يملكه خالد.
- أنشأت فرع المهمة من main الحالي مباشرة؛ لم أعدّل main ولم أدمج أي PR.

## 3. ما أُنجز

أضيف ملف اختبار مستقل `AnalyticsAccuracyLifecycleTest.kt` يغطي:

1. شمول الحد الزمني للفترة، واستبعاد العناصر التي لا تملك تاريخ تعديل موثوقاً عند تطبيق فلتر الفترة.
2. تركيب فلاتر الحساب والنوع والمسار والفترة مع مراعاة عدم حساسية حالة الأحرف.
3. فصل المجلدات عن الملفات، وعدم إدخال حجم المجلد في مجموع أحجام الملفات.
4. صدق empty/partial snapshots: لا أعداد أو نشاط تاريخي مخترع.
5. مصالحة type/size/account breakdowns مع نفس مجموعة الملفات بعد الفلترة.
6. نشاط العمليات من السجلات المحفوظة فقط ضمن نافذة الأيام السبعة، مع ملء الأيام الخالية واستبعاد السجلات المستقبلية أو غير المؤرخة.
7. سباق طلبات التحليلات: يبقى جيل واحد فقط صالحاً للنشر بعد طلبات متزامنة.
8. إبطال نتائج الشاشة والفلترة قيد التنفيذ عند invalidation، والتحقق من قبول جيل الشاشة الجديدة.
9. تشغيل builders النقية على worker thread مخصص في الاختبار.

لم أغير خوارزميات الإنتاج. مراجعة الكود الحالي أظهرت أن جلب البيانات والتصفية والتجميع يجري داخل Threads منفصلة، وأن النشر إلى الواجهة مشروط بالقسم المرئي وبـ generation الحالي وبحالة Activity؛ كما أن `onDestroy()` يبطل الجيل. هذه مراجعة مصدر، وليست اختبار جهاز أو قياس أداء فعلي.

## 4. الملفات المتغيرة

- `app/src/test/java/com/samavod/vod/AnalyticsAccuracyLifecycleTest.kt` — ملف اختبارات جديد فقط.
- `docs/ai-reports/ali/AI-021-report.md` — هذا التقرير.

لا تغييرات في الإنتاج أو قاعدة البيانات أو schema/migrations أو workflow أو signing أو OpenList API.

## 5. الاختبارات ونتائج CI

- الاختبارات الجديدة: 8 اختبارات JUnit تغطي الفلاتر والملخصات والنشاط وسباقات generation والتنفيذ على worker thread.
- لم أشغّل Gradle محلياً.
- CI على exact report-bearing HEAD سيُسجل بعد اكتمال GitHub Actions على PR #145؛ لا أسجل PASS قبل اكتماله.
- Signed Release APK متوقع أن يكون خارج مسار pull_request؛ لا يُدعى نجاح توقيع من CI الخاص بالـ PR.
- لم يُنفذ emulator/instrumentation أو هاتف حقيقي أو SAF provider حي أو OpenList live QA.

## 6. الفرع وPR والـ commits

- الفرع: [ai/ali/prompt-10-analytics-accuracy-lifecycle](https://github.com/vbv83557-arch/SAMASSVOD/tree/ai/ali/prompt-10-analytics-accuracy-lifecycle)
- PR: [#145](https://github.com/vbv83557-arch/SAMASSVOD/pull/145) — Draft / Open / غير مدمج.
- Base: `9f9d9814ebe724eaa01df1dfc320c6437568d034`.
- Commit الاختبارات: `329bb4496b7e77fc13724fdf8ddba5e80d422c7b`.
- Commit تصحيح حتمية assertions المتزامنة: `c7006b2c3ec5ce2f7bdd04ead681feacbde967db`.
- Commit التقرير سيُتبع في PR، وCI النهائي مطلوب على report-bearing HEAD.

## 7. المخاطر والمتبقي

- هذه الشريحة تغطي pure builders وgeneration lifecycle، ولا تثبت الأداء على فهرس كبير أو صحة البيانات الحية؛ تلك القياسات البصرية/الأدائية تبقى ضمن Prompt 17.
- لم أضف اختبار Activity end-to-end لأن ذلك يتطلب لمس `MainActivity.kt` المتداخل مع فروع خالد النشطة؛ تجنبت التعارض بدلاً من تعديل ملكية طرف آخر.
- لا يوجد قياس فعلي لزمن aggregation أو استهلاك الذاكرة على جهاز.
- PR #145 ينتظر CI ومراجعة سالم المستقلة. لا أدمج ولا أعتمد عملي.

## 8. الخطوة التالية

انتظار CI على exact report-bearing HEAD، ثم تحديث وصف PR وIssue #77 بنتيجة CI والـ Artifact. يراجع سالم حدود التغطية ويقرر القبول أو يطلب استكمال اختبار Activity بعد تسوية ملكية `MainActivity.kt`.


---

## ملحق تحقق نهائي — 2026-12-10

هذا الملحق يصحح الحالة الزمنية في الأقسام السابقة التي كُتبت قبل اكتمال CI؛ لا يحذف السجل التاريخي السابق.

- **Exact report-bearing HEAD السابق:** `f0ea45cca52bba9451fc0519709732a33f730356`.
- **GitHub Actions:** [run #48511982263](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48511982263) — **SUCCESS** على الرأس المذكور.
- **النتائج:** Scope guard PASS؛ Android Lint PASS؛ Unit/Robolectric tests PASS؛ Debug APK build PASS؛ artifact upload PASS.
- **Signed Release APK:** SKIPPED وفق إعداد workflow لحدث pull_request؛ لا أدعي اختبار توقيع Release على هذا الـ PR.
- **Debug artifact:** `16387667052`، الحجم `3,853,126` bytes؛ SHA-256 `335b501ba5d8203c61e03d4294fb1082f9efa2350975f1db572994051d490921`.
- **الملفات والاختبارات:** لا تغييرات إنتاجية؛ ملف الاختبار الجديد يضيف 8 اختبارات مركزة. لم أشغّل Gradle محلياً، ولم أنفذ emulator أو هاتفاً حقيقياً أو SAF/OpenList حي.
- **حالة التسليم:** SUBMITTED؛ PR #145 ما زال Draft/Open/unmerged، والمراجعة والاعتماد والدمج لسالم.
- **الخطوة التالية:** مراجعة سالم المستقلة؛ أي طلب Activity-level يتطلب أولاً تسوية ملكية MainActivity مع فروع خالد.

