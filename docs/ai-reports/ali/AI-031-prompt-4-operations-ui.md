# AI-031 — Prompt 4: Operations UI (independent test slice)

**الحالة:** SUBMITTED — شريحة اختبارات UI مستقلة؛ ليست إغلاقاً كاملاً لـPrompt 4.  
**التاريخ:** 2026-12-11  
**الفرع:** `ai/ali/prompt-4-operations-ui`  
**Base SHA:** `517b0ed728014fe754e48c53efd85c2adda0bb53`  
**التقرير:** `docs/ai-reports/ali/AI-031-prompt-4-operations-ui.md`

## 1. التكليف والحدود

التكليف AI-031 / Prompt 4 موثق باسم علي في `docs/AI_WORK_ASSIGNMENTS.md`: Operations UI/details/progress والأفعال المدعومة retry/cancel/error، مع اعتماد تكامل lifecycle على KH-016.

طبقاً لقرار التنفيذ المتوازي في Issue #77، يمكن تنفيذ اختبارات UI مستقلة أثناء انتظار عقد KH-016. هذه الشريحة test-only، وتتحقق من العرض الحالي دون إنشاء backend أو افتراض عقد إنتاجي جديد.

## 2. ما فُحص قبل التنفيذ

- أحدث `main`: `517b0ed728014fe754e48c53efd85c2adda0bb53`.
- `AGENTS.md` و`AI_WORK_ASSIGNMENTS.md` و`AI_AGENT_START_HERE_AR.md` ومواصفات Prompts الأصلية.
- Issue #77، تكليف AI-031، وقاعدة العمل المتوازي/ملكية الملفات.
- `OperationsCenter.kt`: filters، details، progress، speed/ETA، error، وأزرار الحالة.
- `OperationQueue.kt`: واجهات pause/resume/cancel/retry وشرط retry safety/recovery resolver كما هي على main.
- `ScanDatabase.kt` و`OperationQueueTest.kt` لفهم fixtures وعمليات الاختبار الحالية.
- لا يوجد فرع أو PR KH-016 قابل للتحقق في فحص GitHub الحالي.
- فرع سالم `ai/salem/prompt-3-4-duplicate-operations` متباعد عن main (18 ahead / 445 behind) ويغيّر `OperationQueue.kt` و`OperationsCenter.kt` و`ScanDatabase.kt` و`OperationQueueTest.kt`. لذلك استُبعدت جميع هذه الملفات من التغيير.

## 3. ما أُنجز

أضيف ملف اختبار Robolectric مستقل `OperationsCenterUiTest.kt` بست حالات:

1. عرض تقدم Running بنسبة 50%، المصدر/الوجهة، الخطأ، وتفاصيل العملية.
2. التعامل مع total=0 دون قسمة على صفر أو اختراع تقدم.
3. فلتر Failed يخفي العناصر Running ويعرض empty state عند عدم وجود نتائج.
4. إظهار أزرار Paused وWaiting المسموح بها فقط.
5. إظهار Retry فقط عندما تكون retry safety محفوظة ويوجد recovery resolver.
6. التحقق من تسميات الحالة والأفعال العربية.

الاختبارات تفحص ظهور الأزرار/شروط الإتاحة فقط؛ لا تنفذ عمليات retry/cancel حية ولا تثبت سلوك lifecycle النهائي لـKH-016.

## 4. الملفات المتغيرة

- `app/src/test/java/com/samavod/vod/OperationsCenterUiTest.kt` — ملف جديد.
- `docs/ai-reports/ali/AI-031-prompt-4-operations-ui.md` — هذا التقرير.

لم تتغير ملفات الإنتاج أو قاعدة البيانات أو MainActivity أو أي ملف مملوك لسالم/خالد.

## 5. الاختبارات والنتائج

- أضيفت 6 اختبارات Robolectric إلى مجموعة Unit Tests.
- **التشغيل المحلي:** NOT_RUN؛ بيئة التنفيذ الحالية لا تحتوي checkout محلياً أو Gradle wrapper قابل للتشغيل.
- **CI:** سيُسجل بعد اكتماله على exact report-bearing HEAD؛ لا توجد نتيجة CI نهائية عند إنشاء هذا التقرير.
- **هاتف فعلي / OpenList حي:** NOT_RUN، ومؤجل إلى Prompt 17 حسب السياسة.

## 6. الفرع وPR وCommit

- الفرع: `ai/ali/prompt-4-operations-ui`
- PR: https://github.com/vbv83557-arch/SAMASSVOD/pull/161 (Draft/Open).
- أحدث commit للتنفيذ/الاختبارات قبل هذا التحديث: `cd2a41073a22e2f39b2c9214b1212085b76e073b`.
- تحديث هذا التقرير ينشئ commit جديداً؛ exact report-bearing HEAD ونتيجة CI النهائية سيُثبتان في PR #161 وIssue #77 بعد اكتمال CI على ذلك الرأس.

## 7. المخاطر والمتبقي

- **[BLOCKED — KH-016 contract]** لا يمكن ربط UI بعقد retry/cancel/recovery النهائي قبل تسليم KH-016 ومراجعته.
- **[BLOCKED — ownership]** لا يجوز تعديل `OperationsCenter.kt` أو `OperationQueue.kt` أو `ScanDatabase.kt` بالتوازي مع نطاق سالم المتداخل؛ أي تغيير إنتاجي يتطلب allowlist جديدة صريحة.
- هذه الشريحة تغطي اختبارات العرض المتاح على main، ولا تدعي اكتمال UI integration أو Prompt 4 على مستوى المشروع.
- لا يوجد إثبات لاختبار retry/cancel فعلي في هذه الشريحة.

## 8. الخطوة التالية

تسليم PR الاختبارات لسالم للمراجعة المستقلة. بعد استقرار KH-016 وتحديد ملكية الملفات المشتركة، يُستكمل فقط adapter/action wiring الذي يدعمه العقد المعتمد، مع اختبارات lifecycle وCI على exact final HEAD.


## 9. تصحيح أدلة CI على رأس التنفيذ — 2026-12-11

[VERIFIED] بعد مراجعة PR #161 وملف الاختبارات والحدود المعلنة، اكتمل CI على exact implementation HEAD التالي:

- **Implementation HEAD:** `a51d45f00a2b50b732eb36c1d322133d98ef0916`.
- **GitHub Actions:** [Run #1150 / 48746882981](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48746882981) — SUCCESS.
- **الوظائف:** Android scope guard، Android Lint، Unit/Robolectric، Debug APK، ورفع artifact — كلها SUCCESS.
- **Debug artifact:** [#16502097423](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48746882981/artifacts/16502097423)، الاسم `samavod-debug-79d1d1c903aa53067c907fe818e2f4dad70771f6`، الحجم 3,912,917 bytes.
- **Signed Release APK:** SKIPPED في حدث pull_request؛ لا أسجل ذلك نجاحاً.
- **الملفات المتغيرة في PR:** ملف اختبار Robolectric واحد وهذا التقرير فقط؛ 2 files، 259 additions، 0 deletions.
- **التشغيل المحلي:** NOT_RUN؛ لم يتوفر checkout/Gradle محلي في بيئة التنفيذ.
- **الهاتف الفعلي وOpenList/SAF الحي:** NOT_RUN، مؤجل إلى Prompt 17.

هذا الملحق يغير التقرير ويولد commit توثيقياً جديداً؛ لذلك يجب أن يكتمل CI مرة أخرى على report-bearing HEAD الجديد قبل التسليم النهائي. لا يغير هذا التحديث نطاق الكود أو ملكية الملفات. تبقى المهمة SUBMITTED وبانتظار مراجعة سالم المستقلة.


## 10. توسيع اختبارات الأفعال المدعومة — 2026-12-11

أُضيف اختباران تفاعليان إلى `OperationsCenterUiTest.kt` بعد مراجعة أن اختبارات الظهور وحدها لا تثبت أن ضغط المستخدم ينفذ الإجراء المدعوم:

7. `cancelButtonCancelsTheRunningQueueTask`: يبدأ عملاً اختبارياً قابلاً للإلغاء، يضغط زر Cancel من واجهة OperationsCenter، ثم ينتظر الحالة المحفوظة `Cancelled`.
8. `retryButtonRunsOnlyThePersistentlySafeRecoveryAction`: ينشئ عملية Failed مع علامة retry safety محفوظة، يضغط Retry من الواجهة، ويتحقق من انتقال الأصل إلى `Retried` ونجاح عملية الاستعادة الجديدة.

- إجمالي الاختبارات الآن: **8 Robolectric tests**.
- هذه اختبارات queue/UI محلية باستخدام عمل اختبار اصطناعي فقط؛ لا تنفذ طلب OpenList ولا تمثل إثباتاً لدورة lifecycle النهائية بعد KH-016.
- Commit الاختبارات: `127e77cb2e34a5d6f88ffae32e642dcaa142ae04`.
- CI #1150 السابق يثبت HEAD السابق ذي الاختبارات الست فقط، ولا يُنسب إلى هذين الاختبارين.
- CI على الرأس الجديد، بما فيه هذا التقرير بعد تحديثه، مطلوب؛ حالته PENDING حتى اكتمال GitHub Actions.


## 11. نتيجة CI النهائية على نسخة الاختبارات الثمانية — 2026-12-11

[VERIFIED] اكتمل CI على exact HEAD `a29163893a8f5f5c31a324a454f2e6938ee8e676` بنجاح:

- Android CI run **#1156 / 48748961418**: SUCCESS.
- Android scope guard: PASS.
- Android Lint + Unit/Robolectric tests + Debug APK: PASS.
- Debug artifact **#16502589374**، الاسم `samavod-debug-8851f3677a9c1aa81622d485aa80c94484c4cfb9`، الحجم **3,909,452 bytes**.
- Signed Release APK: SKIPPED في حدث pull_request، وليس نجاحاً.
- الاختبار المحلي: NOT_RUN.
- هاتف فعلي وSAF/OpenList live: NOT_RUN، مؤجل إلى Prompt 17.

هذا يثبت CI للنسخة ذات 8 اختبارات على الرأس المذكور. تحديث التقرير الحالي توثيقي فقط؛ سيُشغّل CI جديد على الرأس الناتج لتأكيد التقرير المحدث. الحالة SUBMITTED / بانتظار مراجعة سالم، ولا يعني نجاح CI قبول المهمة أو إغلاق Prompt 4.


## قرار سالم — AI-031 / PR #161 — 2026-12-11

[VERIFIED] **ACCEPTED / MERGED** ضمن نطاق اختبارات Robolectric المستقلة فقط.

- راجع سالم diff الكامل والاختبارات الثمانية وتوافقها مع OperationsCenter/OperationQueue.
- Exact report-bearing HEAD: `9dbddc2d9c882549fffcd4dff77e946ad6432e10`.
- CI #1158 / run `48750083081`: SUCCESS على exact HEAD؛ Scope Guard وLint وUnit/Robolectric وDebug APK/artifact PASS. Signed Release SKIPPED في PR workflow.
- Merge SHA: `fb6b6756399bdef864a46080d22e61e81a2d6d9f`.
- Main CI #1184 / run `48753877228`: SUCCESS على merge SHA، بما في ذلك Signed Release APK.

القبول محدود باختبارات UI المستقلة؛ لا يعني إكمال Prompt 4 أو إغلاق KH-016. لا هاتف فعلي أو OpenList/SAF حي تم اختباره.
