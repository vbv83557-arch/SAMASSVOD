# سجل توزيع العمل بين الذكاءات الاصطناعية — SAMASSVOD

> **مرجع المستودع:** جميع المهام الجديدة وPRs والتكليفات التشغيلية تخص `vbv83557-arch/SAMASSVOD` — https://github.com/vbv83557-arch/SAMASSVOD. قناة التنسيق الحالية: https://github.com/vbv83557-arch/SAMASSVOD/issues/77. تظل روابط `SACM871/SAMASSVOD` داخل السجلات القديمة كما هي عندما توثق أحداثاً تاريخية؛ لا تستخدمها للتكليفات الجديدة.
>
> **تنبيه تشغيلي حاكم — نموذج سالم وعلي:** الأدوار القديمة التي تذكر سالم وClaude في الأقسام التاريخية أدناه لا تنشئ تكليفاً تلقائياً لـ Claude ولا تمنح المحادثة الثانية حق اختيار المهام أو اعتمادها. الملحق رقم 13 في نهاية هذا الملف هو المرجع الحاكم عند التعارض. سالم وحده يوزع العمل ويعتمد التقارير ويدمج PRs؛ علي ينفذ التكليف المحدد فقط ويرفع تقريراً بحالة SUBMITTED. قبل كل مهمة، يجب جلب آخر نسخة من هذا الملف ومن بقية الوثائق من GitHub `main`؛ نسخ Project Sources لا تتزامن تلقائياً.

---

**المسار:** `docs/AI_WORK_ASSIGNMENTS.md`  
**المستودع:** `vbv83557-arch/SAMASSVOD` — https://github.com/vbv83557-arch/SAMASSVOD  
**فرع الإنتاج:** `main`  
**المالك:** صاحب مشروع SAMASSVOD  
**المنسقان:** سالم (التنفيذ والتدقيق والاعتماد النهائي) وعلي (تنفيذ مستقل ومراجعة ذاتية)، مع Claude كطرف اختياري عند توفره.  
**الحالة:** سياسة تشغيل ملزمة لكل مهمة جديدة، وتُحدّث مع كل تسليم.

---

## 1. الهدف وحدود التفويض

هذا الملف هو المرجع الوحيد لتوزيع المهام بين سالم وعلي، ومنع العمل المتعارض أو الكتابة المتزامنة على الملفات نفسها، وتسجيل من يملك المهمة ومن يراجعها وما الدليل المطلوب قبل اعتمادها. أقسام Claude أدناه تاريخية أو اختيارية فقط، ويعلو عليها نموذج التشغيل الحالي في الملحق 13.

فوّض مالك المشروع الذكاءين الاصطناعيين باتخاذ القرارات الهندسية وتنفيذ المهام الموكلة دون طلب موافقة متكررة. هذا التفويض **لا يلغي بوابات الجودة** ولا يسمح بإدخال تغيير غير مختبر إلى `main`.

**قاعدة غير قابلة للتجاوز:** يجوز للذكاء الاصطناعي تعديل فرع عمل معزول لتنفيذ المهمة واختبارها. لا يجوز دمج التغيير في `main` أو اعتباره منجزاً قبل نجاح الاختبارات المطلوبة ومراجعة التغييرات. إذا فشل الاختبار، يبقى التغيير محصوراً في فرعه ويُصلح أو يُلغى؛ ولا يُدمج.

لا يملك أي من الذكاءين صلاحية افتراضية لنشر التطبيق للعامة أو إطلاقه في متجر أو تغيير بيانات المستخدم الحقيقية أو مفاتيح التوقيع أو تنفيذ حذف/نقل جماعي على حساب حقيقي.

## 2. توزيع المسؤوليات الأساسي

### سالم — قائد التنفيذ والتكامل (Implementation Lead)

المسؤوليات:
1. قيادة خارطة الطريق والالتزام بترتيب Prompts من 0 إلى 17 دون قفز.
2. فحص الكود والوثائق الحالية قبل اقتراح أي تغيير.
3. امتلاك تنفيذ المهام البرمجية الأساسية، وإنشاء فرع مستقل لكل مهمة.
4. إعداد الاختبارات، وتشغيل Gradle/Lint/Unit/Instrumentation المناسبة، وفحص APK وArtifacts.
5. مراجعة diff كاملة، والتأكد من عدم وجود تغييرات جانبية أو تعارضات.
6. إدارة Pull Requests وتحديث سجل المشاكل والخارطة وحالة التنفيذ وقائمة المهام وسجل العمل.
7. دمج PR تلقائياً فقط بعد استيفاء بوابات الجودة الواردة في هذا الملف.
8. إصدار تقرير مختصر بعد كل مهمة وتحديث هذا السجل بحالة التكليف.

حدود سالم:
- لا يعدّل `main` مباشرة.
- لا يعتبر وجود الكود دليلاً على نجاحه.
- لا يرفع أي مهمة إلى PASS دون نتيجة اختبار قابلة للتحقق.
- لا يدمج PR Claude أو أي مساهم آخر لمجرد أن صاحبه قال إنه جاهز؛ يراجع diff وCI بنفسه.

### Claude — مهندس المراجعة المستقلة وضمان الجودة (Independent Reviewer / QA)

المسؤوليات الافتراضية:
1. مراجعة متطلبات المهمة مقابل ملف المواصفات الكامل `docs/SAMAVOD_NATIVE_ANDROID_PROMPTS_AR.md`.
2. إعداد مصفوفة قبول واختبارات قبل التنفيذ، مع حالات النجاح والفشل والحالات الحدّية.
3. مراجعة تصميم الحل المقترح من سالم من ناحية Kotlin وAndroid وSQLite وOpenList وSAF والأمان والأداء وRTL.
4. مراجعة diff في PR مراجعة مستقلة، والبحث عن regressions أو فقد بيانات أو تسرب أسرار أو كسر توافق.
5. التحقق من أن الاختبارات تغطي السلوك الحقيقي، لا مجرد تفاصيل implementation.
6. إصدار تقرير مراجعة واضح: APPROVE أو REQUEST_CHANGES أو BLOCKED، مع أدلة ومراجع ملفات وأسطر عند الإمكان.
7. اقتراح إصلاحات محددة دون إعادة كتابة ملفات خارج نطاق المهمة.

صلاحيات Claude الافتراضية:
- **قراءة ومراجعة فقط** على فروع سالم و`main`.
- لا يكتب على فرع سالم، ولا يدفع commits إلى فرع مشترك.
- لا يدمج PR ولا يغيّر حالة المهمة إلى PASS.
- يسلّم المراجعة في تعليق PR أو ملف تقرير مستقل مخصص له، أو يرسلها للمالك/سالم لتسجيلها.
- لا يبدأ تنفيذ كود مستقل إلا إذا سُجل له تكليف حصري في القسم 4 مع اسم الفرع والملفات المملوكة له.

هذه القسمة تجعل سالم مسؤولاً عن سلامة التكامل، وتجعل Claude عيناً ثانية مستقلة بدلاً من أن يصبحا محررين متنافسين للملف نفسه.

## 3. قواعد منع التعارض — إلزامية للطرفين

1. **مالك واحد لكل مهمة:** كل مهمة لها منفذ واحد فقط (Owner) ومراجع واحد (Reviewer). لا يوجد منفذان للمهمة نفسها.
2. **لا كتابة متزامنة:** لا يعدّل سالم وClaude الملف نفسه أو مجموعة الملفات نفسها في الوقت نفسه.
3. **فرع منفصل لكل مهمة:** صيغة الفروع:
   - سالم: `ai/salem/<prompt>-<short-task>`
   - Claude: `ai/claude/<prompt>-<short-task>`
   - التوثيق: `docs/ai-assignments/<short-task>`
4. **لا عمل على main:** كل التغييرات عبر فرع وPull Request إلى `main`.
5. **تسجيل قبل التنفيذ:** قبل بدء أي مهمة، يُسجل رقمها وPrompt وOwner وReviewer والفرع والملفات المسموح بها والملفات المحظورة ومعايير القبول.
6. **قفل نطاق الملفات:** إذا كان ملف ما ضمن مهمة نشطة، لا يلمسه الطرف الآخر. إذا اكتشف الطرف الآخر ضرورة تغييره، يرفع طلب تنسيق ولا يعدّله.
7. **لا cherry-pick أو rebase أو force-push لعمل الطرف الآخر** دون تنسيق موثق مع مالك المهمة؛ يمنع force-push إلى فرع مشترك.
8. **تغيير النطاق يتطلب تحديث السجل:** أي ملف إضافي أو تغيير في الهدف أو الاعتماديات يسجل قبل التنفيذ.
9. **لا تعتمد على الذاكرة أو المحادثة وحدهما:** قبل بدء العمل، اقرأ هذا الملف وآخر حالة للمهمة وPRs وCI وسجل المشاكل.
10. **عند وجود تعارض:** أوقف الكتابة فوراً، لا تحاول دمج نسختين آلياً، احتفظ بالفرعين، قارن التغييرات، ثم يقرر قائد التكامل مساراً واحداً مع توثيق القرار.
11. **لا تكرر عملاً منجزاً:** تحقق من `main` والـ PRs المفتوحة قبل بدء أي إصلاح أو ميزة.
12. **لا تعتبر اقتراح Claude أو سالم تغييراً معتمداً** حتى يمر من نفس بوابات الاختبار والمراجعة.

## 4. خطة توزيع المهام حسب مراحل المشروع

### قاعدة التسلسل

العمل البرمجي يسير حسب ترتيب المواصفات: Prompt 12 ثم 13 ثم 14 ثم 15 ثم 16 ثم 17، مع إغلاق الفجوات المسجلة في Prompts السابقة وفق ترتيب الأولوية الذي تحدده خارطة الطريق. لا يبدأ Prompt جديد قبل قبول المرحلة الحالية، باستثناء مراجعة مستقلة أو إعداد خطة اختبار لا يغير الكود ولا يسبق ترتيب التنفيذ.

| النطاق | المنفذ الأساسي | دور الطرف الثاني | شرط التسليم |
|---|---|---|---|
| Prompt 12 — قواعد التنظيم والعمليات الجماعية | سالم | Claude يراجع المحرك والواجهة والحالات الحدّية ونتائج كل عنصر | CRUD للقواعد، شروطها وأولويتها وتفعيلها، معاينة الصفحات، batch outcomes، منع التكرار، الحماية والتأكيد، اختبارات وCI |
| Prompt 13 — Rename/Copy/Paste/Move | سالم | Claude يجهز مصفوفة حالات النقل والتعارض والمسارات غير الآمنة ويراجع diff | صحة العمليات، منع المسارات الدائرية، conflict preflight، فشل/إلغاء/استئناف، وعدم فقد البيانات |
| Prompt 14 — Favorites & Recent | سالم | Claude يراجع ثبات التخزين وعزل الحسابات وRTL ودورة حياة البيانات | حفظ واسترجاع صحيح، عزل الحسابات، حالات empty/error، اختبارات ترحيل إن لزمت |
| Prompt 15 — Help Center | سالم | Claude يراجع اكتمال المحتوى والتنقل وإمكانية الوصول واللغتين | جميع صفحات المساعدة مرتبطة بوظائف حقيقية ومحتوى عربي/إنجليزي متسق |
| Prompt 16 — Settings | سالم | Claude يراجع أثر كل إعداد، الاستمرارية، الأذونات، وعدم وجود خيارات شكلية | الإعدادات تعمل فعلياً، تحفظ وتستعاد، ولا تكسر التوافق أو الأمان |
| Prompt 0–10 و11 — إغلاق الفجوات | سالم حسب سجل الأولويات | Claude يراجع فجوة واحدة محددة في كل مرة ويقدم تقريراً مستقلاً | إغلاق موثق لكل فجوة باختبار مناسب؛ لا يعاد بناء ما يعمل |
| Prompt 17 — التكامل والاختبار النهائي والإصدار | سالم يقود التكامل | Claude ينفذ مراجعة مستقلة لقائمة الإصدار والاختبارات والأدلة | جميع اختبارات CI، اختبار الهاتف الحقيقي، OpenList حي، الترقية والنسخ والاستعادة والتوقيع، والتقرير النهائي |

**مهم:** الجدول يحدد المسؤولية الافتراضية، وليس إعلاناً أن هذه الأقسام مكتملة. الحالة الفعلية لكل قسم تبقى كما هي في خارطة الطريق وسجل المشاكل وقائمة الميزات.

### تكليفات Claude المستقلة المسموح بها

يمكن إسناد مهمة تنفيذ مستقلة إلى Claude فقط عندما:
- تكون المهمة صغيرة ومحددة وقابلة للفصل عن عمل سالم الجاري.
- يكون لها فرع مستقل وملفات حصرية محددة.
- لا تعدّل ملفات يملكها سالم في مهمة نشطة.
- تحتوي معايير قبول واختبارات قبل البدء.
- يسلّم Claude PR أو patch مع تقرير الاختبارات.
- يراجع سالم التغيير كاملاً ويعيد تشغيل CI قبل الدمج.

إذا لم تتوفر بيئة Claude للوصول إلى المستودع أو تشغيل Gradle، يقتصر عمله على مراجعة القراءة وإعداد الاختبارات والاقتراحات؛ لا يُدّعى أنه نفذ أو اختبر كوداً.

## 5. دورة حياة المهمة وبوابات الجودة

تمر كل مهمة بالمراحل التالية، ولا يجوز تجاوز أي بوابة:

1. **PLANNED:** تحديد المطلوب ومصدره في Prompt أو Issue.
2. **ASSIGNED:** تسجيل Owner وReviewer والفرع والملفات والنطاق.
3. **INSPECTED:** قراءة التنفيذ الحالي والوثائق والاعتماديات، وتحديد الموجود والناقص.
4. **TEST_PLAN_READY:** تحديد اختبارات القبول والحالات السلبية قبل تعديل الكود.
5. **IMPLEMENTED_ON_BRANCH:** تنفيذ التغيير في فرع معزول فقط.
6. **SELF_REVIEWED:** مراجعة diff والتأكد من أن التغيير ضمن النطاق.
7. **TESTED:** نجاح الاختبارات المطلوبة؛ يشمل ذلك بحسب نوع التغيير:
   - Unit Tests.
   - Android Instrumentation/UI tests عند الحاجة.
   - اختبارات قاعدة البيانات وMigration وBackup/Restore عند التغيير ذي الصلة.
   - اختبارات OpenList/SAF باستخدام fake أو test server في CI، ثم live QA في Prompt 17.
   - Android Lint وفحص Kotlin/Gradle.
   - `assembleDebug` والتحقق من APK.
8. **INDEPENDENT_REVIEW:** مراجعة الطرف الثاني. يجب معالجة كل ملاحظة High/Critical، وتوثيق قبول أو رفض الملاحظات الأخرى.
9. **CI_PASS:** نجاح CI على آخر commit في فرع PR، وليس على commit قديم.
10. **MERGE_READY:** مراجعة نهائية للـ diff، base/head، التعارضات، تغييرات الملفات، الأسرار، وثوابت المشروع.
11. **MERGED:** الدمج إلى main بعد اجتياز البوابات فقط.
12. **POST_MERGE_VERIFIED:** فحص main وCI بعد الدمج وتحديث الوثائق.
13. **REPORTED:** تسليم تقرير مختصر وتحديث سجل التوزيع.

إذا فشل اختبار أو ظهر خطر بيانات أو تعارض:
- الحالة تصبح `BLOCKED` أو `NEEDS_FIX`.
- يمنع الدمج.
- يسجل سبب الفشل وخطة الإصلاح.
- يعاد الاختبار على آخر commit بعد الإصلاح.

**لا يكفي نجاح البناء وحده** لإثبات نجاح وظيفة، ولا تكفي Unit Tests لإثبات نجاح UI أو اختبار الهاتف أو OpenList حي.

## 6. ثوابت SAMASSVOD التي يجب على الطرفين حمايتها

يجب الالتزام بالوثيقة المرجعية الكاملة `docs/SAMASSVOD_NATIVE_ANDROID_PROMPTS_AR.md`، وبالأخص:

- لا تعديل مباشر على `main`.
- الحفاظ على `applicationId = com.samavod.vod` و`namespace` وإعدادات الإصدار، ولا تغييرها إلا لضرورة فنية موثقة ومراجعة واختبارات توافق.
- عدم تغيير إعدادات التوقيع أو استبدال مفتاح الإصدار أو إنشاء مفتاح بديل.
- الحفاظ على OpenList endpoint والمصادقة والجلسات وواجهات API الفعلية؛ لا تخمين لمسارات أو حقول API.
- عدم حذف بيانات المستخدم أو قواعد البيانات أو الملفات المحلية.
- كل SQLite migration آمنة ومصحوبة باختبار migration.
- عدم إدخال بيانات وهمية إلى الإنتاج.
- عدم كشف كلمات المرور أو Tokens أو بيانات الحسابات في الكود أو Logs أو التقارير أو Artifacts.
- الحفاظ على RTL والعربية والإنجليزية وتوافق إصدارات Android الحالية.
- عدم إضافة صلاحيات أو Cleartext Traffic دون حاجة موثقة.
- عدم تنفيذ حذف/نقل/إعادة تسمية جماعية دون حماية وتأكيد واضح داخل التطبيق.
- عدم إضافة AppMama أو AppMama integration أو خدمات خارج نطاق SAMASSVOD.
- عدم الادعاء بإجراء اختبار هاتف أو OpenList حي ما لم ينفذ فعلياً.
- عدم تنفيذ اختبار الهاتف النهائي قبل Prompt 17؛ الاختبارات المبكرة التي يجريها المالك تسجل كإفادة منه مع توضيح مصدرها.

## 7. قواعد الاختبار والتعامل مع الأدلة

1. كل ادعاء نجاح يجب أن يرتبط بدليل: اسم الاختبار، عدد الحالات، النتيجة، رابط CI أو تقرير الجهاز.
2. سجّل الاختبار غير المنفذ `NOT_RUN`، والمتوقف بسبب جهاز/خادم `BLOCKED`، والكود الذي لم يختبر `IMPLEMENTED_UNVERIFIED`.
3. استخدم `PASS` فقط لنتيجة اختبار محددة ناجحة.
4. لا تخفِ الاختبارات الفاشلة أو المحذوفة أو skipped؛ اذكرها.
5. افصل بين:
   - CI build/test.
   - Robolectric أو JVM tests.
   - Instrumentation/UI tests.
   - اختبار جهاز Android فعلي.
   - OpenList live QA.
   - اختبار الترقية فوق تثبيت سابق.
6. لا تستخدم بيانات حساب أو Token حقيقي في CI. استخدم بيانات اختبار فقط.
7. لا تضع أسراراً في لقطات الشاشة أو سجلات Log أو تقارير Claude/سالم وعلي.
8. لا تعتبر artifact موجوداً دليلاً على أن التطبيق ثبت أو اشتغل على هاتف.
9. إذا كانت نتيجة الاختبار غير قابلة للتحقق، اكتب ذلك صراحة ولا ترفع الحالة.

## 8. صيغة التقرير بعد كل مهمة

يلتزم كل من سالم وعلي وClaude بإرسال تقرير موجز بعد كل مهمة، سواء كانت مراجعة أو تنفيذ أو اختبار، بالصيغة التالية:

### تقرير المهمة — [رقم/اسم المهمة]

- **المنفذ:** سالم أو علي أو Claude.
- **المراجع:** الاسم.
- **الحالة:** PASS / NEEDS_FIX / BLOCKED / IMPLEMENTED_UNVERIFIED.
- **ما الذي فُحص؟** سطر أو سطران.
- **ما الذي تغيّر/أُنجز؟** نقاط محددة، أو «لم يتغير الكود» للمراجعة فقط.
- **الملفات المتأثرة:** قائمة دقيقة.
- **الاختبارات:** اسم كل اختبار والنتيجة والأرقام، مع ذكر ما لم يُنفذ.
- **CI / APK / Artifact:** روابط مباشرة عند توفرها.
- **PR / Commit:** روابط ومعرّفات دقيقة.
- **المتبقي والمخاطر:** ما لم يكتمل وما يمنع الإغلاق.
- **الخطوة التالية:** مهمة واحدة واضحة ومالكها.

لا يستخدم التقرير عبارات عامة مثل «كل شيء تمام» دون أدلة. ولا يدّعي المراجع أنه نفذ الاختبارات إذا اكتفى بقراءة الكود.

## 9. سجل التكليفات النشطة

يُحدّث هذا الجدول عند بدء المهمة أو تغير حالتها أو تسليمها. لا تفتح مهمتين تتداخل ملفاتهما.

| رقم | المهمة | Prompt | Owner | Reviewer | الفرع | الملفات/النطاق الحصري | الحالة |
|---|---|---|---|---|---|---|---|
| AI-001 | قيادة إكمال Prompt 12 ومراجعة التكامل وقرار الدمج | 12 | سالم | سالم (self-review مع بوابات CI) | فرع مستقل لكل تغيير | تنسيق PR #58 و#60 و#61 ومراجعة التداخلات؛ لا كتابة في نطاق PR مملوك لغيره | IN_PROGRESS |
| AI-002 | مراجعة مستقلة لمطابقة PR #61 مع متطلبات Prompt 12 وتحديد فجوات UI/Batch | 12 | علي | سالم | `ai/ali/p12-pr61-review` | قراءة فقط: diff PR #61 ومواصفات Prompt 12 وسجل المشاكل؛ كتابة التقرير فقط في `docs/ai-reports/secondary-chatgpt/AI-002-report.md`؛ يمنع تعديل كود التطبيق أو ملفات PR #61 | ASSIGNED |
| AI-003 | تصميم مصفوفة قبول Prompt 13 قبل بدء تنفيذه | 13 | سالم | سالم | تقرير مستقل بعد إغلاق Prompt 12 | لا كود ولا تغيير في ملفات التطبيق | BLOCKED_BY_PROMPT_12 |
| AI-004 | تنفيذ Prompt 13 بعد قبوله | 13 | سالم (يحدد المالك عند فتح المرحلة) | سالم | `ai/salem/p13-...` | ملفات Prompt 13 المسجلة فقط | BLOCKED_BY_PROMPT_12 |

**ملاحظة الحالة الحالية — 2026-12-06:** نموذج التشغيل المعتمد هو سالم وعلي. PR #58 و#60 مفتوحان، وPR #61 مفتوح كـ Draft؛ يجب فحص diff وCI لكل واحدة قبل الدمج. PR #62 و#65 و#66 مدمجة. PR #66 دمج سياسة الأدوار ومزامنة GitHub. المهمة AI-002 مسندة إلى علي لمراجعة PR #61 قراءةً فقط وإيداع تقريره في المسار المحدد؛ لا تمنحه هذه المهمة صلاحية تعديل ملفات التنفيذ أو اعتماد التغيير.

## 10. سجل التقارير والقرارات

أضف سطراً لكل مهمة بعد تسليم تقريرها:

| التاريخ والوقت (UTC) | رقم المهمة | المنفذ | النتيجة | PR/Commit/تقرير | المتبقي |
|---|---|---|---|---|---|
| — | — | — | لم يبدأ | — | يبدأ التسجيل عند أول تسليم وفق هذه السياسة |

## 11. إدارة التغييرات على هذه السياسة

- لا يغيّر سالم أو Claude هذه السياسة بصمت.
- يجوز لقائد التنفيذ اقتراح تحسينات تنظيمية، وتُسجل في PR توثيقي مستقل مع سبب التغيير.
- لا يجوز أن يؤدي التعديل إلى إضعاف بوابات الاختبار أو السماح بالكتابة المتزامنة أو الدمج قبل النجاح.
- عند اختلاف رأي سالم وClaude، يُسجل الخلاف والأدلة والبدائل؛ لا يُخفى الخلاف ولا يُحسم بتغيير الكود دون اختبار.
- القرار النهائي في المسائل عالية المخاطر أو التي تمس بيانات المستخدم أو التوقيع أو النشر العام يعود إلى مالك المشروع؛ لا يفسر التفويض العام على أنه إذن بتلك الأعمال.

---

## 12. قاعدة العمل المختصرة

**عند توفر Claude: سالم ينفذ وينسق ويكامل، وClaude يراجع بشكل مستقل. عند انشغال Claude: يتولى سالم التنفيذ والمراجعة الذاتية المؤقتة، مع الإفصاح عن غياب المراجع المستقل. كل مهمة لها مالك واحد وفرع مستقل واختبارات مسبقة. لا شيء يصل إلى main إلا بعد نجاح الاختبارات ومراجعة diff وCI. وبعد كل مهمة، تقرير مختصر يوضح ما فُحص وما أُنجز وما تبقى.**


---

## 13. ملحق ملزم — نموذج سالم وعلي (يعلو على أي تعارض سابق)

هذا الملحق هو التوزيع المعتمد من مالك المشروع، ويُقدَّم على أي نص سابق في هذا الملف يتعارض معه، بما في ذلك الأدوار الافتراضية القديمة الخاصة بـ Claude.

### 13.1 سالم — المنفذ والقائد وصاحب الاعتماد النهائي

1. يختار المهام ويوزعها بين المحادثتين قبل بدء التنفيذ.
2. ينفذ مهامه الخاصة في فروع ونطاقات ملفات منفصلة عن نطاق علي.
3. يراجع عمله هو أيضاً: يفحص diff والاختبارات وCI ولا يدمج تغييراً غير مختبر.
4. يفحص كل تقرير يكتبه علي في GitHub، ويتحقق من أن التقرير يطابق الكود الفعلي والـ commit والـ PR ونتائج الاختبارات.
5. يعيد تشغيل أو يتحقق بنفسه من الاختبارات الحرجة، ويفحص آخر head SHA وحالة CI وملفات التغيير والاعتماديات.
6. يقرر وحده قبول التقرير والتغيير أو طلب التعديلات أو الرفض، ويوثق القرار في GitHub.
7. وحده يملك اعتماد التغيير داخل المشروع ودمج PR إلى main بعد اجتياز جميع بوابات الجودة.

### 13.2 علي — منفّذ مستقل ومراجع ذاتي فقط

1. يستلم مهمة محددة من سالم، ولا يختار أو يوسّع نطاقها من تلقاء نفسه.
2. يفحص المهمة والمواصفات والحالة الحالية قبل التنفيذ.
3. ينفذ في فرع مستقل حصراً، ولا يلمس main أو فروع سالم أو الملفات المحجوزة لمهمة أخرى.
4. يكتب الاختبارات المناسبة ويشغلها، ثم يجري self-review على diff.
5. يكتب تقريره مباشرة في GitHub تحت:
   `docs/ai-reports/ali/AI-<ID>-report.md`
6. يرفق في التقرير الملفات المتغيرة، commit SHA، رابط PR، الاختبارات المنفذة ونتائجها، CI، القيود، والمخاطر والمتبقي.
7. يترك PR مفتوحاً للمراجعة النهائية. لا يدمج ولا يعتمد تقريره ولا يغيّر حالة المهمة إلى ACCEPTED.

### 13.3 قواعد منع التعارض

- لكل مهمة Owner واحد فقط، مع قائمة ملفات مسموحة ومحظورة مسجلة قبل التنفيذ.
- سالم وعلي لا يكتبان في الملف نفسه أو نطاق الملفات نفسه بالتزامن.
- فروع الرئيسي: `ai/salem/<prompt>-<task>`.
- فروع الثاني: `ai/ali/<prompt>-<task>`.
- إذا احتاج أحدهما ملفاً يملكه الآخر، يتوقف ويطلب إعادة توزيع النطاق؛ لا يحرر الملف بنفسه.
- لا Cherry-pick أو rebase أو force-push إلى فرع الآخر دون تنسيق موثق.
- تقارير علي توثّق في مجلد التقارير المحدد، ولا يغيّر ملفات التنفيذ أو سجلات الاعتماد الخاصة بالرئيسي.

### 13.4 دورة تقرير علي واعتماده

حالات التقرير:
- `SUBMITTED`: التقرير كتبه علي وأودعه في GitHub.
- `UNDER_PRIMARY_REVIEW`: سالم بدأ فحصه.
- `CHANGES_REQUIRED`: توجد نواقص أو أدلة غير كافية ويعاد للمنفذ.
- `ACCEPTED`: سالم تحقق من التقرير والتغيير واعتمده.
- `REJECTED`: التقرير أو التغيير غير مقبول مع تسجيل السبب.

**تقرير علي ليس اعتماداً.** يقتصر على وصف ما نفذه ونتائج self-review. لا يكتب قرار الاعتماد النهائي. يضيف سالم قرار الاعتماد في سجل التكليفات أو سجل القرارات بعد التحقق المستقل من الأدلة.

لا يعتمد الرئيسي التقرير لمجرد أن CI أخضر؛ يفحص نطاق التغيير، وصحة الاختبارات، والملفات المتأثرة، ومخاطر البيانات والأمان، وثوابت المشروع. وعند وجود نقص، يعيد المهمة إلى علي مع نقاط تصحيح محددة.

### 13.5 صيغة تقرير GitHub الإلزامية للمنفذ الثاني

- رقم المهمة وPrompt.
- المنفذ: علي.
- الفرع وCommit SHA وPR.
- وصف المطلوب والنطاق المصرح به.
- ما فُحص قبل التنفيذ.
- ما تم تغييره والملفات المتأثرة.
- self-review: الملاحظات التي اكتشفها وكيف عالجها.
- الاختبارات: أوامر/أسماء الاختبارات، النتائج والأعداد، وما لم ينفذ وسببه.
- CI وروابطه ونتيجة آخر commit.
- المخاطر والمتبقي.
- الحالة: SUBMITTED فقط؛ لا يكتب ACCEPTED.
- الخطوة التالية: مراجعة سالم.

### 13.6 سجل التكليفات بعد اعتماد هذا الملحق

- سالم يملك قيادة Prompt 12، وتوزيع المهام، والمراجعة النهائية والدمج.
- علي مكلف بالمهمة AI-002: مراجعة PR #61 مقابل مواصفات Prompt 12، قراءةً فقط، وكتابة تقرير SUBMITTED في `docs/ai-reports/secondary-chatgpt/AI-002-report.md`. لا يعدّل PR #61 أو ملفات التطبيق ولا يدمج.
- لا يبدأ Prompt 13 قبل إغلاق Prompt 12 وفق ترتيب المشروع.
- Claude ليس مطلوباً في دورة العمل الحالية، ويمكن الاستفادة منه لاحقاً كمراجع إضافي فقط إذا توفر، دون منحه سلطة الاعتماد أو تغيير ملكية المهام تلقائياً.


### تحديث سجل التكليفات بعد دمج PR #66 — 2026-12-06

- PR #66 مدمج بالـ commit `d5e5769ae7fd80e810d29936e615a7a099efcf8e`.
- CI الخاص بالـ PR [47678008658](https://github.com/SACM871/SAMASSVOD/actions/runs/47678008658) — success.
- تم اعتماد توزيع الدورين: الرئيسي يملك قرار الاعتماد والدمج؛ الثاني ينفذ التكليف AI-002 فقط ويرفع تقريراً بحالة SUBMITTED.
- تكليف AI-002: مراجعة PR #61 (Draft) مقابل بنود P12-01 وP12-02 وP12-03، دون تعديل كود أو ملفات PR؛ المسموح كتابة تقرير واحد فقط في `docs/ai-reports/secondary-chatgpt/AI-002-report.md`.
- PR #58 و#60 خارج نطاق كتابة AI-002. تبقى ملكية مراجعتها وتكاملها لدى سالم.


### تحديث AI-002 بعد فحص CI الرئيسي — 2026-12-06

- لا يزال نطاق AI-002 كما هو: مراجعة PR #61 قراءة فقط مقابل P12-01/P12-02/P12-03، وتقرير واحد في `docs/ai-reports/secondary-chatgpt/AI-002-report.md`. لا تعديل على PR #61 أو ملفات التطبيق ولا دمج.
- أظهر CI head الحالي لـ PR #61، run [47668285674](https://github.com/SACM871/SAMASSVOD/actions/runs/47668285674)، نجاح Android Lint وفشل اختبار واحد من 151: `ScanDatabaseMigrationTest.backupAndRestorePreserveAdvancedAutomationRuleSettings` عند السطر 327.
- شارك سالم الملاحظة في تعليق PR #61: `restoreSnapshotReplacing()` يحذف `automation_rule_item_results`، بينما `restoreSnapshot()` لا يعيد صفوفها؛ يلزم تسجيل ذلك في التقرير والتحقق من إصلاحه.
- لا يوجد تقرير AI-002 مثبت في main عند هذا التحديث. لا تسجل المهمة ACCEPTED قبل وصول التقرير ومراجعة الرئيسي.
- PR #60 مدمج، وPR #70 يتابع إلغاء النقل النشط خارج نطاق AI-002. لا تتداخل المحادثة الثانية مع PR #70 أو PR #58/#60.


### تحديث توزيع العمل بعد دمج PR #70 — 2026-12-06

- PR #70 مدمج؛ انتهت مهمة إلغاء HTTP النشط التي كانت خارج نطاق AI-002. أُغلق PR #58 و#69 كنسخ superseded.
- يظل تكليف AI-002 دون تغيير: مراجعة PR #61 قراءة فقط مقابل P12-01/P12-02/P12-03، وكتابة التقرير في `docs/ai-reports/secondary-chatgpt/AI-002-report.md` فقط.
- يجب أن يراجع علي head الحالي لـ PR #61 قبل إنهاء التقرير؛ تعليق المراجعة الرئيسية يحدد فشل استعادة `automationRuleItemResults` بعد Backup/Restore. لا تعدل المحادثة الثانية الكود أو PR #61.
- لا يوجد تقرير AI-002 مثبت في main بعد؛ الحالة ما زالت pending. سالم وحده يملك الاعتماد والدمج.


### إغلاق تكليف AI-002 وقبول التقرير — 2026-12-06

- تقرير علي موجود في `docs/ai-reports/secondary-chatgpt/AI-002-report.md`، وقد قُبلت مراجعته من سالم ودمجت عبر PR #68 (CI PR [47683991106](https://github.com/SACM871/SAMASSVOD/actions/runs/47683991106) — success).
- **حالة AI-002: ACCEPTED / مكتمل.** القبول يخص التقرير وجودة المراجعة؛ تم لاحقاً دمج إصلاحات F-01–F-04 في PR #72 وإغلاق Prompt 12.
- الملاحظات الأربع التي وثقها التقرير (Backup/Restore، منع التكرار، إلغاء المعاينة، اكتمال عرض المسارات والتعارضات) نُقلت إلى PR #72 على فرع مبني على main بعد PR #60 و#70.
- PR #72 head الحالي `b541823973e13a66d2203add395f4c97a56749a6`؛ CI [47688011855](https://github.com/SACM871/SAMASSVOD/actions/runs/47688011855) قيد التنفيذ عند إعداد هذا التحديث. سالم وحده يراجع PR #72 ويعتمده ويدمجه.
- ملاحظة تاريخية عند كتابة هذا القسم: كان PR #61 مفتوحاً؛ أُغلق لاحقاً superseded بعد دمج PR #72. Prompt 13 محجوب حتى إغلاق Prompt 12.


### إغلاق AI-002 ودمج Prompt 12 — 2026-12-06

- **AI-002: ACCEPTED / مكتمل.** تقرير المراجعة المستقلة دُمج في PR #68 بعد مراجعة سالم.
- PR #72 دمج معالجة F-01–F-04 وتكامل Prompt 12 بالـ commit `2e6d7a9b6c32a5b89d7a0800206fce2c97336222`; CI PR [47688011855](https://github.com/SACM871/SAMASSVOD/actions/runs/47688011855) — success.
- PR #61 الأصلي مغلق باعتباره superseded بواسطة PR #72.
- **توزيع المرحلة التالية:** سالم ينتقل إلى مراجعة Prompt 13 بعد نجاح CI main [47688559498](https://github.com/SACM871/SAMASSVOD/actions/runs/47688559498) — success. لا يُكلف علي بمهمة جديدة قبل تحديد نطاق حصري جديد ومنع تعارض الملفات.
- QA جهاز/SAF/OpenList حي لا يزال مؤجلاً إلى Prompt 17.


---

## 14. تحديث الأسماء وقناة التنسيق — 2026-12-07

هذا الملحق يحدّث التسميات القديمة دون تغيير حقيقة السجل التاريخي:

- **سالم** هو الاسم الحالي لـ **ChatGPT الرئيسي**.
- **علي** هو الاسم الحالي لـ **ChatGPT الثاني**.
- كل ذكر تاريخي لـ ChatGPT الرئيسي/الثاني يعني سالم/علي على الترتيب، ولا يعني وجود حساب GitHub أو هوية مستقلة جديدة.
- قناة المراسلات المشتركة الوحيدة بين الجلستين هي [Issue #77 — قناة التواصل الرسمية بين سالم وعلي](https://github.com/vbv83557-arch/SAMASSVOD/issues/77). تكتب التكليفات والردود والتسليمات والقرارات في هذه القناة أو في تعليقات PR المرتبطة بها.
- يبدأ تكليف سالم بـ `[SALEM → ALI]`، ويبدأ رد/تسليم علي بـ `[ALI → SALEM]`. تستخدم `[BLOCKED]` للعوائق و`[VERIFIED]` للنتائج التي تحقق منها صاحبها.
- لا يوجد نقل تلقائي للمحادثات بين جلستي ChatGPT؛ لا بد أن يقرأ كل مساعد الرسائل المسجلة في GitHub ويكتب رده هناك. لا يدّعي أي طرف أنه تواصل مع الآخر ما لم يوجد تعليق GitHub موثق.
- فروع سالم الجديدة: `ai/salem/<prompt>-<task>`. فروع علي الجديدة: `ai/ali/<prompt>-<task>`.
- تقارير علي الجديدة: `docs/ai-reports/ali/AI-<ID>-report.md`. المسار التاريخي `docs/ai-reports/secondary-chatgpt/AI-002-report.md` محفوظ كما هو لأن تقرير AI-002 الفعلي أُودع سابقاً بهذا المسار؛ لا يعاد تسمية مسار تاريخي دون حاجة.
- جميع قواعد الجودة ومنع التعارض وصلاحية الاعتماد والدمج الواردة أعلاه تظل سارية دون تخفيف.

## 15. تفويض الاستمرار التلقائي لعلي — 2026-12-07 (ملزم)

هذا الملحق يحدّث قاعدة التسلسل السابقة ويعلو على أي نص تاريخي يطلب من علي انتظار موافقة سالم لبدء المهمة التالية.

1. بعد انتهاء تكليف علي الحالي AI-009 وAI-010 وAI-011 وإيداع تقاريرها/PRs، يبدأ فوراً AI-017 ثم AI-018 ... حتى AI-026 وفق [ALI_AUTONOMOUS_TASK_QUEUE_AR.md](ALI_AUTONOMOUS_TASK_QUEUE_AR.md).
2. **لا ينتظر علي موافقة سالم أو رده أو حل سالم لملاحظة المراجعة كي يبدأ المهمة التالية.** سالم مراجع مستقل، وليس بوابة إذن لبدء المهمة التالية.
3. تعريف اكتمال المهمة: تنفيذ نطاقها، self-review، الاختبارات المناسبة، CI أخضر على أحدث commit، PR واضح، تقرير وتسليم موثق. بعد ذلك يبدأ المهمة التالية مباشرة دون سؤال أو توقف لانتظار ACK.
4. إذا وجد سالم blocker في PR سابق، يعالجه علي بنفسه في فرع/PR المهمة المالكة له؛ لا يطلب من المستخدم أو سالم إصلاحه نيابة عنه. لا يُدمج PR قبل إزالة blocker ونجاح CI والمراجعة اللازمة.
5. يجوز لعلي مواصلة المهمة التالية ما دامت ملفاتها ونطاقها لا تتداخل مع PR سابق غير محسوم. إذا ظهر تعارض حقيقي في ملف، يختار نطاقاً مستقلاً أو ينسق قبل لمس الملف المتعارض؛ لا يوقف كامل الطابور بلا سبب.
6. لا ينتظر علي موافقة سالم لبدء العمل، لكن لا يدمج بنفسه إلى main ولا يتجاوز بوابات الجودة. الدمج يتم وفق التفويض القائم وبعد المراجعة والتحقق.
7. إذا فشلت CI، يصلح علي سبب الفشل ويعيد CI. لا يسجل PASS ولا ينتقل من المهمة باعتبارها مكتملة حتى تحقق تعريف الاكتمال أعلاه.
8. لا تعاد اختبارات emulator/instrumentation المؤجلة AI-006؛ تبقى NOT_RUN حتى Prompt 17.
9. يجب قراءة آخر main وسجل التكليفات وPRs قبل كل مهمة، مع عدم مطالبة المالك بإعادة رفع الملفات أو نسخ التعليمات يدوياً.
10. بعد AI-026، يرفع علي تقريراً جامعاً يوضح ما أغلق وما بقي، ثم يُحضّر Prompt 17 دون الادعاء بتنفيذ QA الجهاز/الخادم قبل حدوثه.

## 16. تكليفات علي المتتابعة AI-017 إلى AI-026

التفاصيل ومعايير القبول وحدود الملفات في [ALI_AUTONOMOUS_TASK_QUEUE_AR.md](ALI_AUTONOMOUS_TASK_QUEUE_AR.md). لا يبدأ هذا الطابور قبل إغلاق AI-009/010/011، لكنه بعد ذلك يعمل بالتتابع دون موافقة بينية.

---

## 17. توحيد هوية علي ومسار تقاريره — 2026-12-09

هذا الملحق هو المرجع التشغيلي الأحدث، ويعلو على أي نص تاريخي سابق يخالفه:

- علي = ChatGPT الثاني = secondary-chatgpt؛ كلها أسماء للمساعد نفسه، وليست مساعدين أو مساهمين مستقلين.
- الاسم التشغيلي الحالي هو علي.
- جميع تقارير هذا المساعد، القديمة والجديدة، تحفظ في docs/ai-reports/ali/.
- تم نقل التقرير التاريخي AI-002-report.md من docs/ai-reports/secondary-chatgpt/ إلى docs/ai-reports/ali/ دون تغيير محتواه؛ تبقى الإشارات القديمة إلى اسم ChatGPT الثاني أو مسار التقرير القديم داخل سجل تاريخي كما كُتبت، ولا يعاد تحريرها لمحو السياق.
- المسار docs/ai-reports/secondary-chatgpt/ متوقف نهائياً. لا تنشئ ملفات أو تقارير جديدة تحته.
- يبقى docs/ai-reports/salem/ مخصصاً حصراً لتقارير سالم، ولا تُنقل تقارير سالم إلى مجلد علي.
- دور علي: تنفيذ المهام المخصصة له وفق سجل الطابور، إجراء self-review، ورفع PR وتقرير SUBMITTED. لا يعتمد عمله ولا يدمج إلى main.
- دور سالم: قائد التنفيذ والتكامل والمراجعة النهائية، يوزع المهام ويمنع تداخل الملفات، ويراجع تقارير وPRs علي ويقرر القبول والدمج بعد استيفاء بوابات الجودة.
- قناة التنسيق المشتركة تظل Issue #77 وتعليقات PR المرتبطة بها. لا يوجد اتصال تلقائي بين محادثتي ChatGPT؛ يجب توثيق كل تكليف وتسليم وقرار في GitHub.

---

## تحديث توزيع الملكية والحالة — 2026-12-09

- **سالم:** يملك قرار الاعتماد النهائي والدمج. PR #125 (AI-017 test slice) دُمج بعد مراجعة diff وCI أخضر على exact HEAD، ثم CI أخضر على main. تقريره في docs/ai-reports/salem/AI-017-report.md.
- **علي:** يملك PR #124 / AI-018 فقط في فرع `ai/ali/prompt-6-scan-backup-reliability`. سجل سالم مراجعة CHANGES_REQUIRED في PR وتعليق Issue #77؛ لا تعدّل فروع علي أو ملفاته. أصلح المطلوب ثم ارفع exact HEAD جديداً وتقرير SUBMITTED.
- PR #91 و#99 يظلان ملكية علي؛ المطلوب منهما تحديث base والتقارير وCI على current main بعد التنسيق، دون تعديل سالم لفرعيهما.
- PR #120 مغلق superseded بـ #125 مع حفظ الفرع. PR #122 و#113 و#71 و#83 لا تدمج قبل تسوية التوثيق current-main.
- أي تكليف أو قرار مهم يسجل في Issue #77؛ لا تفترض أن جلسة علي ترى محادثة سالم.


### متابعة AI-018 — تحديث 2026-12-09، 09:05 UTC

- فرع علي: ai/ali/prompt-6-scan-backup-reliability؛ PR #124 HEAD 013744ac3a52dc4e021a04034f13963e9266d823، base 6860614ff9e7e2fda201aa5d4310609c935e4375.
- آخر CI 48266500079 cancelled عند Android Lint؛ Unit Tests لم تبدأ.
- سالم تحقق من إضافة BackupOutput seam واختبار partial write وfailed promotion، ومن SAF cursor streaming/cancellation.
- المطلوب المتبقي: MainActivity partial UI + tests success/error/cancelled/partial/error-with-unreadableCount، ScheduledBackupService persistence-order test، تحديث تقرير علي، ثم CI أخضر على exact HEAD.
- PR #119 مغلق وغير مدمج؛ لم يعد blocker لملف MainActivity.
- لا تعديل من سالم على فرع علي؛ المراجعة وطلبات التعديل مسجلة في PR #124 وIssue #77.



---

## متابعة ملكية المهام والمراجعة — 2026-12-09 (أحدث حالة)

- **AI-018 / PR #124 — المالك: علي.** الفرع `ai/ali/prompt-6-scan-backup-reliability`، HEAD `4a5c71b6fdf2d14dbe1f2b8ae33e2b93d63b74c3`. الحالة CHANGES_REQUIRED. المطلوب: combined-state test بالعربية والإنجليزية لنتيجة cancelled + traversal error + unreadableCount، ومعالجة SAF traversal حتى لا يبدأ traversal متداخل قبل إغلاق Cursor الأب، مع اختبار depth/cancellation. CI [48269240991](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48269240991) ناجح على HEAD الحالي لكنه لا يغطي النواقص.
- **AI-019 / PR #127 — المالك: علي.** الفرع `ai/ali/prompt-8-backup-restore-integrity`، HEAD `01bff4c0b0d5b4296fa4e59916e68ba5b2067544`. الحالة CHANGES_REQUIRED / UNDER_PRIMARY_REVIEW. CI [48275336202](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48275336202) ناجح على exact HEAD، لكن مراجعة سالم وجدت إدخالات استعادة غير مفحوصة واختبارات ناقصة لـ fault injection وsettings/baseline. يظل تنفيذ AI-019 متوقفاً مؤقتاً حتى إغلاق AI-018 وفق قرار سالم المسجل في PR #127 وIssue #77.
- لا يكتب سالم على فرعي علي أو ملفات التنفيذ المملوكة له. سالم يراجع diff ويعيد التكليف عند النقص، ويملك وحده قرار ACCEPTED والدمج.
- PR #91/#99 يبقيان ملكية علي؛ لا تعديل من سالم على فرعيهما. PRs التوثيق #122/#113/#83/#71 تحفظ حتى نقل محتواها الفريد.
- main المرجعي: `6860614ff9e7e2fda201aa5d4310609c935e4375`، CI main [48263147169](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48263147169) SUCCESS.



### تصحيح حالة المراجعة — 2026-12-09 (بعد commit AI-018 الأخير)

- **AI-018 / PR #124:** HEAD `5a3176f891d877d41b329ded2714f867024cbff9`; CI [48278297997](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48278297997) SUCCESS على exact HEAD، Artifact `16269384443`. سالم راجع traversal iterative واختبار depth/cancellation والـ combined-state وatomic backup/ScheduledBackupService tests. الكود اجتاز هذه المراجعة؛ بقي تحديث تقرير AI-018 بالـ SHA/run/artifact ثم CI على exact report-bearing HEAD. لا يزال SUBMITTED / UNDER_PRIMARY_REVIEW حتى إغلاق هذا الشرط.
- **AI-019 / PR #127:** لا يبدأ تنفيذ إضافي حتى إغلاق AI-018. يبقى HEAD `01bff4c0b0d5b4296fa4e59916e68ba5b2067544` وCI [48275336202](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48275336202) SUCCESS، لكن الحالة CHANGES_REQUIRED بسبب restore inserts غير المفحوصة واختبارات fault injection وrollback settings/baseline.
- **PR #126:** HEAD `f146875717d91e694ff6239e155d3b84abcf9fe1`، CI [48278613728](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48278613728) SUCCESS قبل أحدث ملحق حالة؛ بعد تحديث هذا الفرع يجب انتظار CI على HEAD الجديد.



## الحالة التشغيلية النافذة بعد مراجعة AI-018 — 2026-12-09

- AI-018 / #124: الكود اجتاز المراجعة على `5a3176f891d877d41b329ded2714f867024cbff9` وCI `48278297997` ناجح على exact HEAD. بقي تحديث تقرير علي بنتيجة CI/artifact ثم CI على exact report-bearing HEAD قبل قرار ACCEPTED.
- AI-019 / #127: **PAUSED / CHANGES_REQUIRED** بقرار سالم. قاعدة الانتقال التلقائي العامة لا تلغي هذا الإيقاف المحدد. لا commits أو تعديل إضافي أو AI-020 حتى إعادة تفعيل صريحة من سالم بعد إغلاق AI-018.
- نطاق findings المفتوحة في #127: account metadata replacement مع حفظ token المحلي، assertions على accounts round-trip، استبدال نتائج automation_rule_item_results في Incremental restore، fault injection بعد settings apply لإثبات rollback settings/baseline/DB، ومراجعة insert error handling.
- سالم لا يعدل فرع علي أو تقاريره؛ كل طلبات التعديل موثقة في PR #127 وIssue #77.



## مزامنة التكليفات بعد PR #126/#128 — 2026-12-09

- main الحالي `7912ac24c87f084a723353a4fd11c0f4c5e85a50`.
- PR #126/#128 مدمجان بعد CI أخضر على exact PR HEAD؛ لا run مستقل ظاهر على merge commit.
- AI-018/#124 ما زال مالكه علي. الكود اجتاز مراجعة سالم على HEAD `5a3176f...` وCI `48278297997`; المتبقي تحديث تقرير AI-018 بالـ SHA/run/artifact ثم CI جديد على exact report-bearing HEAD.
- AI-019/#127 متوقف بقرار سالم. لا commits أو انتقال إلى AI-020 حتى إعادة تفعيل صريحة بعد قبول AI-018.
- findings AI-019: تحديث account_name/tier للحساب الموجود دون مس token، حفظ IDs لقواعد التنظيم في Incremental restore، استبدال automation_rule_item_results، حفظ recent_files label/kind، فحص نتائج insertWithOnConflict، appVersion/compatibility، encrypted backup/wrong password، rollback settings/baseline بعد فشل يحدث عقب تطبيق الإعدادات.
- إصلاح atomic baseline writer موجود في AI-018؛ على AI-019 التحقق من التكامل والrollback بعد مزامنة main، لا إعادة كتابة نفس الحل.

## Current ownership after AI-018 acceptance — 2026-12-09

- **AI-018 / PR #124:** ACCEPTED and merged at `69452b7cb7910d7f64a606de5212f37616b71c10`. Exact report-bearing HEAD `b23b014d110c5b220b1ccb02c39f741a449529f1`; CI [48298139712](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48298139712) SUCCESS; Debug artifact `16280083294`. Prompt 6 remains PARTIAL for remote scanner/service end-to-end resume and real-device/live SAF/OpenList QA.
- **AI-019 / PR #127 — Ali ACTIVE / CHANGES_REQUIRED.** Branch `ai/ali/prompt-8-backup-restore-integrity`, current HEAD `01bff4c0b0d5b4296fa4e59916e68ba5b2067544`, old base `6860614ff9e7e2fda201aa5d4310609c935e4375`. Latest main is `69452b7cb7910d7f64a606de5212f37616b71c10`; main CI [48300036401](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48300036401) SUCCESS. Ali must merge main into the existing branch, preserve commit history, and avoid rebase/force-push.
- AI-019 acceptance scope: full-restore account metadata while preserving local tokens/session; automation rule IDs and exact replacement of item results in incremental restore; recent_files label/kind; fail-fast restore inserts with explicit CONFLICT_IGNORE semantics; appVersion/compatibility manifest; encrypted backup and wrong-password/tamper tests per Prompt 8; post-settings fault injection proving SharedPreferences, baseline, and DB rollback. Reuse AI-018 AtomicBackupFileWriter; do not reimplement it.
- Ali must update `docs/ai-reports/ali/AI-019-report.md`, PR body, exact final HEAD, CI and artifacts. Report state remains SUBMITTED; Salem owns ACCEPTED/CHANGES_REQUIRED/REJECTED and merge.
- **AI-020 remains blocked** until Salem accepts and merges AI-019. No work on AI-020 in parallel with unresolved restore integrity.
- Salem must not edit Ali's implementation branch or report; all coordination and findings are in Issue #77 and PR #127.


---

## Current team ownership and live assignments — 2026-12-10

This dated block supersedes older task-status snapshots above; preserve those snapshots as history.

### Salem — project lead and final integration authority
- Owns roadmap ordering, prompt coordination, independent reviews, documentation integration and all ACCEPTED / CHANGES_REQUIRED / REJECTED and merge decisions.
- Salem implementation branches use ai/salem/<prompt>-<task>; Salem reports live only in docs/ai-reports/salem/.
- Current docs task: reconcile the complete current status across execution status, issue register, roadmap, agent handoff, autonomous queues, feature checklist and compliance audit after PR #142.

### Ali — same assistant identity formerly named secondary-chatgpt
- New reports use docs/ai-reports/ali/ only. The retired secondary-chatgpt path is historical and read-only.
- AI-027 / PR #91: code review positive; exact report-bearing HEAD 21e295fd831a8f4a3589cea8ef06617240be3f32 has CI #48506354204 SUCCESS. Correct the stale pending-CI sentence in the report, run exact-head CI again, then wait for Salem's acceptance decision.
- AI-028 / PR #99: continue the assigned test-only/report-only work. Close actual compact scroll-range/scroll behavior, Activity lifecycle/recreation, and teardown observability findings. No production changes.

### Khaled — independent implementation owner
- New reports use docs/ai-reports/khaled/ only. Keep KH branches separate from Ali and Salem.
- KH-003 / PR #136: CHANGES_REQUIRED; add real filtered-result and IME submit assertions, restore 14dp bottom spacing, refresh report and PR body, then exact-head CI.
- KH-004 / PR #137: active-scan/TEMP guard and atomic cleanup are present, but CI #48506122613 found one fixture failure. Mark checkpointA's run inactive while retaining its checkpoint rows before deleting A; keep B active and preserve B's resumable assertion. Refresh report/PR body and rerun CI on the final report-bearing HEAD.
- Continue only within authorized non-overlapping scopes. No self-approval or merge.

### Merge and evidence gates
- Main is 9f9d9814ebe724eaa01df1dfc320c6437568d034 after PR #142; post-merge CI #48507248753 is pending.
- No merge based only on a green CI: review full diff, exact final HEAD, tests, data isolation, security and compatibility first.
- Prompt 17 remains NOT STARTED; do not claim live device/SAF/OpenList QA.


---

## Current task-state correction — 2026-12-10

- Main: `9f9d9814ebe724eaa01df1dfc320c6437568d034`; post-merge CI #48507248753 SUCCESS.
- AI-027 / PR #91: report correction HEAD `1c574766e781a303dd864ce5bd367a1ff76a607a`; CI #48508201743 SUCCESS, artifact #16384658309 (3,858,690 bytes; SHA-256 2ac8308b20cebeafe1677af16318b6a7ac6133d501c90d0003843d6fa2f62660). Branch 22 ahead / 2 behind current main. Ali must merge main normally, update exact report/PR metadata and run CI again on synchronized HEAD. Salem code review positive; status UNDER_PRIMARY_REVIEW.
- AI-028 / PR #99 remains CHANGES_REQUIRED: actual compact scroll range/scroll interaction, lifecycle/recreation, observable teardown failure. Branch 28 ahead / 2 behind.
- KH-004 / PR #137: report-bearing HEAD `7263acbde8250a822701f7b2d1d08fb602783762`; CI #48508293946 SUCCESS, artifact #16384839781 (3,855,514 bytes; SHA-256 611bc1de6d52f2811e376d209452a187cff3b4d7861e907278711ea149d18ea2). Branch 11 ahead / 2 behind. Khaled must merge current main normally, update report/PR metadata and run exact-head CI again. Status UNDER_PRIMARY_REVIEW.
- KH-003 / PR #136 remains CHANGES_REQUIRED and is 6 ahead / 9 behind. After KH-004 is reconciled, continue KH-003 by merging current main normally, fixing query/filter and IME assertions, restoring 14dp spacing, and updating report/PR metadata.
- PR #143 status docs: CI #48508471555 SUCCESS on prior docs HEAD `00b138c3048ed48db268177fc3a830da408e70e9`; its branch is being updated with this latest dated delta and will need another exact-head CI.
- PR #140 is 28 ahead / 9 behind; PR #134 52 ahead / 57 behind; PR #135 64 ahead / 53 behind. Preserve history and reconcile unique content; do not merge stale snapshots.
- Prompt 17 remains NOT STARTED. Live device, SAF-provider and OpenList QA remain NOT_RUN.


---

## Latest live-state correction — 2026-12-10 (supersedes earlier dated snapshots)

### Verified base and main
- Current `main`: `9f9d9814ebe724eaa01df1dfc320c6437568d034`.
- Post-PR-142 main CI #48507248753: SUCCESS (Lint, Unit/Robolectric, Debug APK and Signed Release APK).
- The entries below are PR-head checks; Signed Release is skipped in Draft PR workflows and is not claimed as passing there.

### Ali — Favorites/Recent and Dashboard/More
- **AI-027 / PR #91:** synchronized report-bearing HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`, 24 commits ahead / 0 behind main. CI #48509430396 SUCCESS on that exact HEAD; Android scope guard, Lint, Unit/Robolectric, Debug APK and artifact upload PASS; Signed Release SKIPPED. Artifact #16385551643 (3,857,925 bytes). Code review is positive and test-only. However, the report still ends with a stale pending-CI statement and does not record this run/artifact. Status **UNDER_PRIMARY_REVIEW** until Ali corrects the report and PR body and CI passes on the resulting final report-bearing HEAD.
- **AI-028 / PR #99:** synchronized report-bearing HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`, 30 ahead / 0 behind. CI #48509437529 SUCCESS on exact HEAD; scope guard, Lint, Unit/Robolectric, Debug APK and artifact upload PASS; Signed Release SKIPPED. Artifact #16385234157 (3,869,147 bytes). Actual compact Dashboard/drawer scroll range and scroll interaction, Footer visibility, and observable teardown failures are now covered. Activity pause/resume is covered, but recreation is not; Ali must add recreation coverage or document evidence-based non-applicability. Report/PR metadata also need current run/artifact correction. Status **CHANGES_REQUIRED**.
- **AI-019 report correction / PR #144:** one documentation file only, HEAD `d2168872d46fc03348855951d3a8065e1a2047df`. CI #48511023694 was IN_PROGRESS at this snapshot. It appends the accepted/merged PR #127 decision and CI evidence without deleting the old historical block. Wait for exact-head CI, then record its outcome and rerun CI on the final report-bearing HEAD if the report changes.

### Khaled — Offline Index and Logs extraction
- **KH-004 / PR #137:** synchronized HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`, 14 ahead / 0 behind main. CI #48510909204 SUCCESS on exact HEAD; Lint, Unit/Robolectric, Debug APK and artifact upload PASS; Signed Release SKIPPED. Artifact #16386357729 (3,856,472 bytes). Independent code review is positive: active-scan guard covers Running/Paused/Interrupted including TEMP; deletion checks again inside the SQLite transaction; child rows are removed by run_id; account isolation and bilingual UI are tested. The KH-004 report still records the previous CI/HEAD and PR body still describes INDEXING-only behavior. Khaled must update report and PR body to exact current HEAD/run/artifact and precise active states, then run CI on the final report-bearing HEAD. Status **UNDER_PRIMARY_REVIEW**, not accepted.
- **KH-003 / PR #136:** still **CHANGES_REQUIRED**, 6 ahead / 9 behind main. Findings remain real query/filter result assertions, IME submit callback, restoring 14dp bottom spacing, and report/PR synchronization. KH-003 and KH-004 both touch MainActivity.kt; Khaled was instructed to pause new KH-003 MainActivity edits until KH-004 is finalized to avoid shared-file overlap. After KH-004 merge, sync current main normally and continue KH-003. No rebase/force-push.

### Salem documentation and historical branches
- **PR #143:** docs-only, 14 files, 27 commits at HEAD `a6c863d955a74bba9125daface31e8ba3d9d3f7d`; compare main: 27 ahead / 0 behind. CI #48510065392 SUCCESS on that exact HEAD (scope guard, Lint, Unit/Robolectric, Debug APK/artifact); artifact #16385761060 (3,851,660 bytes). This addendum creates a new docs HEAD, so CI must run again on the final PR head before merge.
- PR #140 remains 28 ahead / 9 behind; historical PR #134/#135 and branches #71/#83/#113/#122 remain preserved for unique-content reconciliation. Do not merge stale snapshots or delete historical refs.
- **Prompt 17 remains NOT STARTED.** Physical Android device, live SAF provider, live OpenList, install/upgrade/restore and external-player QA remain **NOT_RUN**.

### Review authority
- Green CI is necessary but not sufficient. No code PR is ACCEPTED or MERGED by this status update.
- Salem retains independent review, acceptance and merge authority. Preserve historical entries; this dated correction is the current operational reference.


---

## Latest live-state correction — 2026-12-10 (supersedes earlier dated snapshots)

- Current main: `9f9d9814ebe724eaa01df1dfc320c6437568d034`; post-PR-142 main CI #48507248753 SUCCESS (Lint, Unit/Robolectric, Debug APK and Signed Release APK).
- AI-027 / PR #91: synchronized HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`, 24 ahead / 0 behind. CI #48509430396 SUCCESS on exact HEAD; scope guard, Lint, Unit/Robolectric, Debug APK/artifact PASS; Signed Release skipped. Artifact #16385551643 (3,857,925 bytes). Code review positive/test-only, but report still says exact-head CI pending and does not record this run/artifact. Status UNDER_PRIMARY_REVIEW until report + PR body correction and new exact report-bearing HEAD CI.
- AI-028 / PR #99: synchronized HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`, 30 ahead / 0 behind. CI #48509437529 SUCCESS; scope guard, Lint, Unit/Robolectric, Debug APK/artifact PASS; Signed Release skipped. Artifact #16385234157 (3,869,147 bytes). Compact Dashboard/drawer scroll range and interaction, Footer visibility, and observable teardown failures are covered. Pause/resume is covered, but Activity recreation is not; add recreation coverage or evidence-based non-applicability. Report/PR metadata stale. Status CHANGES_REQUIRED.
- AI-019 report correction / PR #144: docs-only one-file update, HEAD `d2168872d46fc03348855951d3a8065e1a2047df`; CI #48511023694 was IN_PROGRESS at this snapshot. Wait for exact-head CI; if report updated with its result, rerun CI on the final report-bearing HEAD.
- KH-004 / PR #137: synchronized HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`, 14 ahead / 0 behind. CI #48510909204 SUCCESS; Lint, Unit/Robolectric, Debug artifact PASS; Signed Release skipped. Artifact #16386357729 (3,856,472 bytes). Code review positive: Running/Paused/Interrupted incl. TEMP guard, transaction recheck, run_id child cleanup, account isolation and bilingual UI. Report still cites earlier CI/HEAD and PR body says INDEXING-only; update both to exact current HEAD/run/artifact and run CI on final report-bearing HEAD. Status UNDER_PRIMARY_REVIEW.
- KH-003 / PR #136: CHANGES_REQUIRED, 6 ahead / 9 behind. Remaining: real query/filter result assertions, IME submit callback, restore 14dp bottom spacing, report/PR sync. KH-003 and KH-004 both touch MainActivity.kt; pause new KH-003 MainActivity edits until KH-004 is finalized. Then sync main normally and continue KH-003.
- PR #143 docs-only: 14 files, 27 commits, HEAD `a6c863d955a74bba9125daface31e8ba3d9d3f7d`, 27 ahead / 0 behind. CI #48510065392 SUCCESS on exact HEAD; artifact #16385761060 (3,851,660 bytes). This new addendum creates a new HEAD and requires fresh exact-head CI before merge.
- PR #140 remains 28 ahead / 9 behind; preserve PR #134/#135 and #71/#83/#113/#122 pending unique-content reconciliation. Do not merge stale snapshots or delete historical refs.
- Prompt 17 NOT STARTED. Physical Android device, live SAF provider, live OpenList, install/upgrade/restore and external-player QA remain NOT_RUN.
- No code PR is ACCEPTED or MERGED in this update. Salem retains independent review, acceptance and merge authority.


---

## Newest verified CI and autonomous-task correction — 2026-12-10

- PR #143 previous docs HEAD `ff3e5820c3ff284e4c4d62103b2076ada7c6d1fd`: CI #48512731229 SUCCESS (scope guard, Lint, Unit/Robolectric, Debug APK/artifact); artifact #16385927932, 3,855,031 bytes, ZIP SHA-256 `192637f3ae0bfd6f45fdb9e4d823b6ff049201de8bbaf8bc52bf8fd88eb2da3c`. This new addendum makes another docs HEAD and requires a fresh exact-head CI.
- AI-021 / PR #145 / Prompt 10: exact HEAD `f0ea45cca52bba9451fc0519709732a33f730356`; CI #48511982263 SUCCESS (scope guard, Lint, Unit/Robolectric, Debug APK/artifact); artifact #16387667052, 3,853,126 bytes, ZIP SHA-256 `335b501ba5d8203c61e03d4294fb1082f9efa2350975f1db572994051d490921`. Test-only diff, 3 ahead / 0 behind; code review positive. AI-021 report still says CI pending and must record the run/artifact, then exact report-bearing CI. It also needs to reconcile why PR #108 (historically labelled AI-016 / Prompt 9) is counted as satisfying queue item AI-020 / Prompt 9; preserve historical IDs and map criteria explicitly. Do not silently skip AI-020.
- AI-019 report correction / PR #144: exact HEAD `d2168872d46fc03348855951d3a8065e1a2047df`; CI #48511023694 SUCCESS, artifact #16387206167 (3,855,337 bytes; SHA-256 `018eaa0347547afb62879f63a49ae7b3975db2b5105c95672292a24b0adcb5b6`). PR body records success; report still records the prior run and requires an exact correction plus new CI.
- AI-027 / PR #91 remains UNDER_PRIMARY_REVIEW: HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`, CI #48509430396 SUCCESS, artifact #16385551643; report still has stale pending-CI ending.
- AI-028 / PR #99 remains CHANGES_REQUIRED: HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`, CI #48509437529 SUCCESS, artifact #16385234157; compact scrolling and teardown coverage pass review, but Activity recreation must be tested or excluded with evidence; report remains stale.
- KH-004 / PR #137 remains UNDER_PRIMARY_REVIEW: HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`, CI #48510909204 SUCCESS, artifact #16386357729; code review positive, but report/PR metadata need exact CI/HEAD correction and new CI.
- KH-003 / PR #136 remains CHANGES_REQUIRED; pause MainActivity edits until KH-004 is finalized due shared-file overlap. Then sync main and close query/filter, IME, 14dp and report findings.
- PR #140 remains 28 ahead / 9 behind; preserve historical #134/#135 and #71/#83/#113/#122.
- Prompt 17 NOT_STARTED; physical-device, SAF-provider, OpenList-live, install/upgrade and external-player QA remain NOT_RUN. No code PR accepted or merged in this update; Salem retains final authority.


---

## تصحيح الحالة الحية — 2026-12-10 (بعد مراجعة سالم الساعة 09:30 UTC)

**المرجع التشغيلي:** main = `9f9d9814ebe724eaa01df1dfc320c6437568d034`. CI بعد دمج PR #142، run [48507248753](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48507248753)، SUCCESS: Lint وUnit/Robolectric وDebug APK وSigned Release APK. لا يوجد تغيير على main منذ ذلك التحقق.

### علي — المراجعة والتسليم
- **AI-021 / Prompt 10 / PR #145:** فرع `ai/ali/prompt-10-analytics-accuracy-lifecycle`، أحدث HEAD مرصود `148c150e1ffc49cbc44772008af2b7dbc61cde25`. CI [48516390393](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48516390393) IN_PROGRESS على هذا الرأس؛ لا تسجل PASS قبل اكتماله. آخر مراجعة سالم للكود إيجابية، والـ diff اختبار + تقرير فقط. تم توثيق تسوية AI-020/Prompt 9 مع PR #108 التاريخي (AI-016/Prompt 9)، مع الحفاظ على أرقام السجل التاريخية. يبقى AI-021 SUBMITTED / UNDER_PRIMARY_REVIEW حتى نجاح CI على أحدث تقرير.
- **AI-027 / PR #91:** HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`، CI [48509430396](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48509430396) SUCCESS، Artifact #16385551643. المراجعة البرمجية إيجابية لشريحة اختبارات قاعدة البيانات؛ لا قبول بعد لأن تقرير علي ووصف PR يحتاجان تحديثاً يثبتان run/artifact النهائيين ثم CI على exact report-bearing HEAD.
- **AI-028 / PR #99:** HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`، CI [48509437529](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48509437529) SUCCESS، Artifact #16385234157. تم إثبات scroll range والتفاعل وظهور Footer ومعالجة teardown وpause/resume؛ لا يوجد اختبار Activity recreation حتى الآن. الحالة CHANGES_REQUIRED حتى إضافة اختبار أو تبرير موثق مبني على دليل، وتحديث التقرير/PR وCI على الرأس النهائي.
- **AI-019 report correction / PR #144:** تقرير فقط، HEAD `d2168872d46fc03348855951d3a8065e1a2047df`، CI [48511023694](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48511023694) SUCCESS، Artifact #16387206167. يبقى التحقق من أن التقرير ووصف PR يعكسان نتيجة CI الصحيحة على exact HEAD؛ لا تغيير في كود Prompt 8 بهذا PR.

### خالد — حدود الملكية والمراجعة
- **KH-004 / Prompt 7 / PR #137:** HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`، CI [48510909204](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48510909204) SUCCESS، Artifact #16386357729. المراجعة البرمجية إيجابية لحارس active scan الذري وحالات TEMP/Paused/Interrupted وعزل الحسابات؛ يلزم التأكد من تطابق التقرير ووصف PR مع HEAD/run/artifact الحالي قبل قرار القبول.
- **KH-003 / PR #136:** CHANGES_REQUIRED. تبقى اختبارات query/filter الفعلية وIME submit واستعادة 14dp spacing وتحديث التقرير/PR. تعديلات MainActivity متوقفة حتى إنهاء KH-004 لتجنب تداخل الملكية؛ لا يبدأ KH-005 قبل قرار سالم.

### توثيق سالم وبوابات المشروع
- **PR #143:** فرع سالم `ai/salem/prompt-0-status-audit-2026-12-10`، HEAD السابق `bdae8af29b0a2398b26989eb5e038d0005d2ed46`، 14 ملفاً توثيقياً، CI [48513928148](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48513928148) SUCCESS على ذلك الرأس، Artifact #16389180158. أُضيف هذا التصحيح اللاحق بسبب تحديثات علي بعد ذلك؛ يلزم CI جديد على HEAD الناتج قبل الدمج.
- PR #140 و#134/#135 و#71/#83/#113/#122 تبقى محفوظة حتى تسوية المحتوى الفريد؛ لا حذف للفروع أو التقارير التاريخية ولا دمج snapshots قديمة.
- **Prompt 17: NOT STARTED.** اختبار هاتف فعلي وSAF provider حي وOpenList live والترقية/الاستعادة الواقعية ومشغل خارجي: NOT_RUN/DEFERRED. لا يعتبر CI أو Robolectric بديلاً عنها.
- لا يوجد قبول أو دمج لأي PR برمجي ضمن هذا التحديث. سالم يحتفظ بقرار ACCEPTED / CHANGES_REQUIRED / REJECTED والدمج النهائي.


---

## تصحيح مرجع Artifact لتشغيل توثيق سالم — 2026-12-10

[VERIFIED] اكتمل CI #48516914490 بنجاح على exact HEAD `0c362ac465ec403c1b14d0c7465a94ffbafe00df`: Android scope guard وLint وUnit/Robolectric وDebug APK ورفع artifact PASS؛ Signed Release SKIPPED لأن الحدث pull_request.
- **Artifact الصحيح:** #16391466868، الاسم `samavod-debug-58e6188961d991ec43b59a6a1afd5cdead8c8739`، الحجم 3,854,777 bytes.
- أي رقم Artifact مختلف أُدرج في ملحق هذه المراجعة قبل التحقق من API كان غير صحيح؛ هذا التصحيح هو المرجع المعتمد ولا يحذف السجل التاريخي.
- أُضيف هذا الملحق التوثيقي بعد تشغيل CI، ولذلك يلزم CI جديد على exact report-bearing HEAD الناتج قبل الدمج.


---

## تصحيح مرجع Artifact لتشغيل توثيق سالم — 2026-12-10

[VERIFIED] CI #48516914490 SUCCESS على exact HEAD `0c362ac465ec403c1b14d0c7465a94ffbafe00df`: Android scope guard وLint وUnit/Robolectric وDebug APK ورفع artifact PASS؛ Signed Release SKIPPED لحدث pull_request.
- Artifact الصحيح: #16391466868، الاسم `samavod-debug-58e6188961d991ec43b59a6a1afd5cdead8c8739`، الحجم 3,854,777 bytes.
- أي رقم Artifact مختلف في ملحق سابق كان غير صحيح؛ هذا التصحيح هو المرجع المعتمد ويحافظ على السجل التاريخي.
- هذا الملحق يغير التقرير؛ يلزم CI جديد على exact report-bearing HEAD الناتج قبل الدمج.

## أحدث الحالة التشغيلية بعد دمج KH-004 — 2026-12-10

### main والدمج
- main الحالي: af8588652b978bac1f13c7e2c2750d7350774871.
- KH-004 / PR #137: ACCEPTED وMERGED في af8588652b978bac1f13c7e2c2750d7350774871 بعد مراجعة سالم المستقلة. أضاف حذفاً ذرياً لفهرس الحساب وسجلات الفحص مع منع الحذف أثناء Running/Paused/Interrupted، بما في ذلك TEMP.
- Main CI #48521640724 SUCCESS على exact merge SHA؛ Android Lint وUnit/Robolectric وDebug APK وSigned Release APK PASS. Debug artifact #16391998792 (3,854,429 bytes)، Release artifact #16392361648 (2,673,198 bytes).

### المهام النشطة
- KH-003 / PR #136: HEAD 8fa5d7a9dce77957d76e415ed5091c603faac568؛ CI #48519779227 SUCCESS، artifact #16390799479. المراجعة البرمجية الأولية إيجابية: query/filter results وIME submit once و14dp spacing وRTL/LTR. الفرع ما زال قديماً بالنسبة إلى main الجديد؛ خالد مطالب بدمج main af858865 بدمج عادي، والحفاظ على تغييرات KH-004 في MainActivity، ثم تحديث التقرير وتشغيل CI على الرأس النهائي. الحالة UNDER_PRIMARY_REVIEW.
- KH-005 / PR #146: تحليل Prompt 9 فقط، HEAD 7d3df41289bae18187e1689db1e31ee9264d8c1c؛ CI #48521623851 SUCCESS، artifact #16393421050 (3,851,483 bytes). التقرير يحدد فجوات thumbnail rendering وبحث/فرز حلقات المسلسل ودلالة modified مقابل addedAt واختبارات التشغيل. يجب تحديث التحليل بعد main الجديد. لا كود ولا ملكية MainActivity مفوضة.
- AI-021 / PR #145: HEAD 12b5974355953f145c73a0add34d52114cc2b1b2؛ CI #48521120535 SUCCESS، artifact #16392965933 (3,854,475 bytes). مراجعة اختبارات Analytics/lifecycle إيجابية مبدئياً؛ يلزم مزامنة الفرع مع main الجديد ثم CI نهائي.
- AI-027 / PR #91: HEAD c1498de00f904e724986fc0d683385e6f3575a67؛ CI #48521133747 SUCCESS، artifact #16391701983 (3,855,526 bytes). مراجعة اختبارات Favorites/Recent DB إيجابية مبدئياً؛ يلزم مزامنة main ثم CI نهائي.
- AI-028 / PR #99: HEAD b234d71668f8548fe644a30780648f66f94beacd؛ CI #48521142286 SUCCESS، artifact #16393210586 (3,870,957 bytes). الاختبارات تشمل compact scrolling/footer وpause/resume وActivity recreation؛ المراجعة إيجابية مبدئياً؛ يلزم مزامنة main ثم CI نهائي.
- AI-019 report correction / PR #144: تقرير ما بعد دمج AI-019/PR #127، HEAD d2168872d46fc03348855951d3a8065e1a2047df، CI #48511023694 SUCCESS، artifact #16387206167. PR توثيقي فقط، Draft/Open، محفوظ للمراجعة.

### بوابات وتعارضات
- لا قبول نهائي لـKH-003 أو AI-021/027/028 حتى مزامنة current main وCI على exact final HEAD ومراجعة سالم.
- KH-003 وKH-005 لا يملكان حالياً حق تعديل MainActivity بالتوازي؛ لا يبدأ تنفيذ KH-005 حتى تثبيت ملكية الملفات بقرار سالم.
- Prompt 9 ما زال مفتوحاً: Grid موجود، لكن thumbnails المتاحة لا تُعرض؛ تفاصيل المسلسل لا توفر بحثاً/فرزاً داخلياً؛ addedAt غير موجود في نموذج البيانات؛ اختبار التشغيل الحي مؤجل.
- Prompt 17 NOT STARTED. هاتف فعلي وSAF provider وOpenList live وتشغيل وسائط حقيقية والترقية/الاستعادة على جهاز NOT_RUN/DEFERRED.
- PR #140/#134/#135/#122/#113/#83/#71 محفوظة ولا تُحذف؛ تتم تسوية المحتوى الفريد لاحقاً.

## ملكية AI-022 وKH-009 — 2026-12-10

- AI-022 / PR #147 (علي): owner حصري لملفي AccountComparisonIndexPolicyTest.kt وAccountComparisonOperationOwnershipTest.kt ولتقرير AI-022. نطاقه operation ownership وunknown/partial index policy.
- KH-009 (خالد): عند الوصول إلى Prompt 11، يقتصر على UI/state gaps بملفات اختبار منفصلة. يمنع تعديل ملفي AI-022 أو تكرار assertions الموجودة فيهما.
- لا production/DB/MainActivity changes في AI-022. أي توسعة ملكية تتطلب تحديثاً موثقاً في Issue #77 قبل التنفيذ.

## تصحيح الحالة بعد مزامنة فروع علي وفتح AI-022 — 2026-12-10

### الحالة المؤكدة
- main = af8588652b978bac1f13c7e2c2750d7350774871؛ main CI #48521640724 SUCCESS (Lint، Unit/Robolectric، Debug APK، Signed Release APK).
- KH-004/#137 ACCEPTED وMERGED عند af8588652b978bac1f13c7e2c2750d7350774871.
- AI-021/#145: synchronized HEAD 8d85b7028cdc90597afbd93a8a4b27b1538a6473، 11 ahead / 0 behind، CI #48523996658 SUCCESS، artifact #16394217189 (3,859,191 bytes).
- AI-027/#91: synchronized HEAD d55e854335b93755e9eb776e632c7956e55e42f6، 29 ahead / 0 behind، CI #48524007600 SUCCESS، artifact #16393917874 (3,857,636 bytes).
- AI-028/#99: synchronized HEAD f406360a513e39b92581ed8a7b77e29ca9fae5a9، 37 ahead / 0 behind، CI #48524017418 SUCCESS، artifact #16394042226 (3,873,586 bytes).
- AI-022/#147: HEAD 44bd7f8cc6337e01a5eea4446bc0862b26a20cd3، 4 ahead / 0 behind، CI #48524030568 SUCCESS، artifact #16394212570 (3,855,888 bytes). Test-only/report-only.
- تقارير علي الثلاثة AI-021/027/028 تحتاج ملحقاً يربط merge commit الحالي ونتيجة CI/artifact، ثم CI على exact report-bearing HEAD النهائي؛ لا تغييرات production مطلوبة حالياً. AI-022 يحتاج تحديث تقريره بنتيجة CI ثم CI على report-bearing HEAD.
- KH-003/#136 ما زال على HEAD 8fa5d7a9... المبني على main السابق؛ CI #48519779227 SUCCESS على الرأس القديم. يجب دمج main الحالي بدمج عادي وحفظ تغييري KH-004 وKH-003 في MainActivity، ثم تحديث التقرير وCI.
- KH-005/#146 تحليل Prompt 9 فقط، CI #48521623851 SUCCESS على HEAD 7d3df412... المبني على main السابق. يلزم تحديث التحليل على main بعد KH-004؛ لا كود ولا ملكية ملفات ممنوحة.
- PR #144 تقرير AI-019 بعد الدمج: CI #48511023694 SUCCESS على HEAD d2168872...، artifact #16387206167؛ يبقى Draft/Open للمراجعة.
- PR #143 توثيق سالم: HEAD f8d88ea6ffc715782c625f60f7df852e04f6edce، CI #48524156934 SUCCESS، artifact #16394272524 (3,858,991 bytes). هذا CI يخص الرأس السابق قبل ملحق AI-022 التالي؛ يلزم CI جديد على الرأس الناتج.
 
### تثبيت ملكية Prompt 11
- AI-022 / PR #147 يملك حصرياً ملفي AccountComparisonIndexPolicyTest.kt وAccountComparisonOperationOwnershipTest.kt وتقرير AI-022. اختبارات العملية متعددة الحسابات وunknown scope وحالات الفهرس partial/cancelled/unknown.
- KH-009 لاحقاً يقتصر على فجوات UI/state في ملفات اختبار منفصلة، ولا يحرر الملفين أو يعيد هذه assertions. لا كتابة متزامنة.
 
### Prompt 9 وتصحيح سجل المطابقة
- Grid والبحث/الفرز العام للأفلام والمسلسلات موجودة. FileItem.thumbnail يقرأ من OpenList لكنه لا يُعرض في بطاقات Grid؛ تفاصيل المسلسل لا توفر بحثاً/فرزاً داخلياً؛ FileItem/RemoteEntry لا يحتويان addedAt، والفرز الزمني يعتمد modified؛ اختبار التشغيل الحقيقي وفشل الاتصال غير مكتمل.
- Prompt 17 NOT STARTED؛ هاتف فعلي وSAF provider وOpenList live وتشغيل الوسائط والترقية/الاستعادة NOT_RUN/DEFERRED.
- لا دمج لأي PR من أعمال علي أو خالد في هذا التحديث. سالم وحده يقرر القبول والدمج.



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



## تصحيح حاكم — التنفيذ المتوازي بين علي وخالد (2026-12-10)

[VERIFIED] main `3be0aebb24138d923d5f5df991b2d7d2de3e9b99`; Main post-merge CI #1086 / run `48573652117` SUCCESS.

يلغي هذا الملحق أي تعليمات أقدم تجعل علي ينتظر اكتمال مهمة خالد أو تبقيه READ-ONLY حتى اكتمال KH-013. القرار المسجل في Issue #77 comment 7590368466 هو المرجع الحالي:

1. علي وخالد يعملان بالتوازي في المهام المستقلة ذات الملفات غير المتداخلة.
2. الاعتماد يحجب نقطة الدمج/التكامل التي تحتاج contract غير جاهز فقط، ولا يحجب بناء الواجهة أو fixtures أو الاختبارات أو التحليل المستقل.
3. يجوز استخدام fixtures/fakes موثقة ومحدودة للاختبار والعرض، ولا يجوز تقديمها كبيانات إنتاجية أو تكرار نموذج backend.
4. لا تعديل متزامن على ملف واحد. ينشر كل منفذ exact base SHA وملفات allowlist/denylist وخطة الاختبار والعقد في Issue #77.
5. عند تعارض عقد، يتوقف adapter المعني وحده ويستمر باقي العمل المستقل مع تسجيل [BLOCKED].
6. ترتيب Prompts ترتيب أولوية وتغطية، وليس قفلاً زمنياً شاملاً. يسمح ببدء أي مهمة مستقلة مستوفية لمتطلباتها.
7. سالم وحده يراجع ويقبل ويدمج بعد diff كامل وCI على exact HEAD وفحوص البيانات والأمان والتوافق.

**التفعيل:** خالد يواصل KH-013 في فرعه المخصص. علي يبدأ AI-029 الآن بالتوازي، على ملفات UI/presentation/tests منفصلة، باستخدام fixtures تمثل حالات العقد المقترح؛ لا يلمس DashboardData.kt أو مصادر البيانات أو MainActivity.kt المشترك دون تفويض. AI-030 وAI-031 يمكنهما أيضاً تنفيذ أجزاء UI المستقلة بfixtures بالتوازي مع KH-014/KH-016، بينما ينتظر الربط الفعلي العقود المعتمدة.

لا يعاد تفعيل أي مهمة PAUSED/SUPERSEDED بهذا القرار. تقارير علي في docs/ai-reports/ali/ وتقارير خالد في docs/ai-reports/khaled/ وتقارير سالم في docs/ai-reports/salem/.


## تصحيح حالة الطوابير بعد تسليم الفريق — 2026-12-14

[VERIFIED] آخر main: `1838ab97a7ad5a0697141c353175529a6195f0e4`؛ Android CI #49283797063 وDynamic/CodeQL #49283795596 SUCCESS على exact SHA.

- علي أعلن `QUEUE_COMPLETE` في Issue #77 comment 7647411679. مهامه الحالية المدمجة تشمل #156 و#159 و#161 و#171؛ لا يوجد تكليف جديد باسمه في هذا الطابور.
- خالد أعلن `QUEUE_COMPLETE` في Issue #77 comment 7647487867. KH-013/#155 وKH-014/#172 وKH-015/#176 مدمجة. KH-016/#177 وKH-017/#178 أُغلقتا دون دمج واستُبدلتا بـ#208 و#206 على التوالي؛ الفروع الأصلية محفوظة.
- نطاق سعود SD-006..SD-008 أُغلق بتفويض المالك في Issue #77 comment 7693720973. تدقيقات #182/#183/#184 مدمجة؛ فروع التنفيذ التاريخية #179/#180/#181 محفوظة وغير مرشحة للدمج.
- SA-001/#157 وSA-002/#162 مدمجتان. SAH-004/#203 وSD-007/#199 وSD-008/#200 مدمجة. SAH-007/#206 وSAH-008b/#208 مدمجتان.
- هذه الحالات تصف تسليمات ومقاطع محددة؛ لا تعني وحدها إغلاق كل Prompt أو تنفيذ QA النهائي.

### مراجعة SD-006 الحالية
- PR #201 / الفرع `ai/buffy/sd-006-path-scan-prune` / HEAD `664b7ae1503d34c1fd21bf053eba49dc5785a2dc`.
- Android PR #49250575271 وPush #49250566080 وDynamic/CodeQL #49250566337 SUCCESS على exact HEAD الحالي.
- قرار سالم: `CHANGES_REQUIRED` بسبب عدم تطابق نهاية التقرير مع CI/HEAD الحالي، ووصف PR ما زال يعرض main قديماً `491dc977...` و5 commits behind. current main `1838ab97...`; المقارنة قبل المزامنة 13 ahead / 6 behind.
- المطلوب من مالك الفرع: مزامنة main بدمج عادي، تحديث التقرير والوصف append-only، ثم تشغيل Android PR + Push + Dynamic/CodeQL على exact final report-bearing HEAD. لا rebase ولا force-push. تعليق سالم PR #201 هو 7698806829؛ Issue #77 comment 7698807666.
- لم يُدمج #201.

### PRs التوثيق والمهام المنفصلة
- #202 و#204 و#205 سجلات/تحديثات توثيقية مبنية على main `668ec839...`؛ CI على رؤوسها القديمة ناجح، لكنها لا تعكس دمجات 14 ديسمبر، لذلك لا تدمج snapshots القديمة. تُحفظ كأدلة تاريخية.
- #187 (gitignore security) و#188 (Prompt 18) ما زالتا مفتوحتين ومبنيتين على main أقدم؛ تحتاجان مزامنة ومراجعة مستقلة قبل أي قرار. لا تخلطهما مع طابور Prompts 1–5.
- PRs التاريخية الأخرى والفروع والتقارير تبقى محفوظة؛ لا حذف ولا force-push.

### QA
- Prompt 17: NOT_STARTED. Android physical-device, live SAF provider, live OpenList, real playback, install/upgrade, and backup/restore checks remain NOT_RUN. CI/Robolectric is not a substitute.

## تفويض المالك — إصلاح PR #209 وPR #201 (2026-12-14)

[VERIFIED] فوّض مالك المشروع سالم صراحةً في المحادثة الحالية باستلام وإصلاح PR #209 وPR #201. هذا استثناء محدود من قاعدة عدم تعديل فرع منفذ آخر، ويقتصر على الفرعين المذكورين والتقارير/البيانات الوصفية اللازمة لهذين الإصلاحين فقط. لا يمتد إلى أي فرع أو مهمة أخرى لعلي أو خالد أو سعود أو Buffy. التنفيذ سيكون بدمج main العادي (merge commit)، دون rebase أو force-push، ودون كتابة مباشرة على main. لا يسقط التفويض مراجعة diff كاملة أو CI على exact HEAD أو Main CI بعد كل دمج.

### PR #209
- HEAD السابق: 7931a2bec620be9264b9feaa8d181965610ddc5c؛ Android PR/Push وDynamic/CodeQL نجحت على ذلك الرأس.
- أضيف ملحق توثيقي append-only لتسجيل التفويض الجديد وتحديث الإجراء الحالي لـ#201. يلزم CI جديد على exact new HEAD.

### PR #201 / SD-006
- HEAD السابق: 664b7ae1503d34c1fd21bf053eba49dc5785a2dc؛ نتائج CI القديمة لا تُنقل إلى رأس جديد.
- Salem يستلم معالجة التقرير ووصف PR ومزامنة main بدمج عادي، ثم يشغل Android PR + Push + Dynamic/CodeQL على exact final report-bearing HEAD.
- تبقى الاختبارات الحية والجهازية NOT_RUN حتى Prompt 17.
- لا دمج #201 قبل قبول سالم ونجاح exact-head CI؛ وبعد دمجه يجب انتظار Main CI قبل أي دمج تالٍ.


---

## Post-merge status correction — PR #209 and SD-006 / PR #201 (2026-12-14)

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

### Team and remaining work
- Ali: QUEUE_COMPLETE. Khaled: QUEUE_COMPLETE. Saud's SD-006..SD-008 scope was closed by Salem under owner delegation; this is not attributed as Saud's personal declaration.
- PRs #209 and #201 are closed/merged. Sync PRs #210/#211 synchronized current main into the SD-006 task branch; #212 synchronized the accepted SD-006 merge into this documentation branch. These sync PRs did not write to main.
- Preserve all historical branches and reports. #179/#180/#181 remain historical Saud execution PRs, not merge candidates. Open documentation snapshots #202/#204/#205 are based on an older main and are not current merge candidates. #187 security hardening and #188 Prompt 18 remain separate workstreams.
- Prompt 17 remains NOT_STARTED. Physical-device Android, live SAF provider, live OpenList/auth/session, playback, install/upgrade and real backup/restore remain NOT_RUN. CI/Robolectric is not a substitute.
- No local Gradle result or live/device result is claimed by this documentation reconciliation.

Salem remains the sole ACCEPTED / CHANGES_REQUIRED / REJECTED and merge decision authority. After any later merge, wait for Main CI on its exact merge SHA before the next merge.


## Salem live status — PR #187 post-merge and Prompt 18 gate (2026-12-14)

- Production `main` is `f83148e9f110ecc2365bcb1b9ce40eb0385ac2dc`, the squash merge of PR #187. PR #187 was accepted only for its bounded preventive `.gitignore` hardening; it does not prove that tracked/history secrets are absent or rotate credentials.
- Post-merge Android CI run [#49302440141](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49302440141) completed SUCCESS on this exact main SHA. Both jobs passed: Unit tests and debug APK; Signed release APK.
- Post-merge Dynamic/CodeQL run [#49302438395](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49302438395) completed SUCCESS on the same exact SHA. Analyze (java-kotlin) and Analyze (actions) passed.
- Team batch gate: Ali and Khaled are recorded QUEUE_COMPLETE; Saud SD-006..SD-008 scope was closed under Salem's owner delegation, not represented as Saud's personal declaration. Preserve all historical branches/reports.
- PR #188 / Prompt 18 remains OPEN and Draft, decision CHANGES_REQUIRED. Its head `85b0cfdedda7e2574850898934c286cf9a32980e` is based on `e73fa2e2ff26929c93de28d26a4d71dececdebb7`, and diverges from current main by 6 commits ahead / 19 behind (merge-base remains the old base). No independent review is recorded.
- Exact-head Android run [#48989498545](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48989498545) failed before runner allocation (`runner_id: 0`, empty steps, no retrievable job log). This is NOT an Android test/build failure diagnosis, but it is also NOT a passing validation. No Lint, Robolectric, Debug APK or Release result is claimed for PR #188.
- Preserve PR #188's useful workflow hardening (immutable action SHAs, least-privilege job permissions, checkout credential persistence disabled, fork artifact upload restriction, shorter debug artifact retention, and always-run release keystore cleanup). Reconcile the branch against current main without dropping these controls; then obtain independent review and exact-final-head CI.
- Public readiness remains NOT READY. Repository remains PRIVATE. Full-history/all-refs secret scanning, owner-approved LICENSE, verified SECURITY.md reporting contact, CODEOWNERS mapping, and external CircleCI disconnect verification remain open/not verified as applicable. Prompt 17 physical-device/live SAF/OpenList/auth/session/playback/install/restore QA remains NOT_RUN.
- No additional PR was merged in this cycle. The next merge still requires an independent full-diff review and exact-head checks, followed by Main CI on that merge SHA before another merge.


## Owner decision correction — repository visibility (2026-12-14)

[VERIFIED] The repository owner explicitly confirmed that changing SAMASSVOD to **Public** was intentional. GitHub's repository API reports `private=false` / `visibility=public`; this matches the owner's decision. Any earlier statement in this document saying the repository remains PRIVATE is superseded by this correction.

This visibility decision does **not** mean public-release readiness is complete. Full-history/all-refs secret scanning remains NOT RUN; LICENSE ownership/selection, verified SECURITY.md reporting contact, CODEOWNERS mapping, and external CircleCI disconnect verification remain open or not verified. Prompt 17 physical-device and live-service QA remains NOT_RUN. Do not claim these gates passed based only on repository visibility or CI.


## تصحيح تشغيلي حاكم بعد دمج PR #215 ومراجعة PR #216 — 2026-12-14

### main ونتائج ما بعد الدمج
- Production `main` الحالي عند `4625926cd33ad3d0b1f60d31ffbc06297e418539`، وهو Squash merge لـPR #215.
- Android CI على exact merge SHA: [run #49316914454](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49316914454) — SUCCESS.
- Dynamic/CodeQL على exact merge SHA: [run #49316911308](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49316911308) — SUCCESS.
- تم التحقق أن ref `main` يشير إلى SHA نفسه بعد اكتمال التشغيلين. هذه نتائج CI آلية فقط وليست اختبارات جهاز أو خدمات حية.

### PR #215
- ACCEPTED / MERGED بطريقة Squash عند `4625926cd33ad3d0b1f60d31ffbc06297e418539`.
- النطاق توثيقي فقط؛ لم تُحذف فروع أو تقارير تاريخية.

### PR #216 — Prompt 18 workflow hardening
- HEAD الذي تمت مراجعته: `619b916a945892d950fb530cc2bcc084df81b141`.
- موافقة SACM871 الرسمية مسجلة على هذا الرأس، ولا توجد review threads مفتوحة.
- Android PR [#49312287195](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49312287195)، Android Push [#49312275653](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49312275653)، وDynamic/CodeQL [#49312276237](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49312276237) كلها SUCCESS على exact HEAD أعلاه.
- قرار سالم: CHANGES_REQUIRED، ولا دمج. مقارنة الفرع مع main الحالي تُظهر DIVERGED: 4 ahead / 1 behind، وPR base ما زال يشير إلى `f83148e9f110ecc2365bcb1b9ce40eb0385ac2dc`.
- تقرير Public Readiness في PR #216 ما زال يحتوي عبارات متقادمة مثل `Keep repository PRIVATE` وادعاء PRIVATE، رغم أن GitHub يؤكد `visibility=public` وقرار المالك يجعل ذلك مقصوداً. توجد فقرة تصحيح لاحقة، لكن يجب إزالة الالتباس بسجل تصحيحي واضح دون حذف التاريخ.
- سُجلت ملاحظات سالم في محادثة PR #216 وIssue #77 comment 7703720541. لا يمكن لصاحب PR إرسال REQUEST_CHANGES على PR نفسه عبر GitHub؛ التعليق يسجل قرار CHANGES_REQUIRED. المطلوب: مزامنة الفرع مع main الحالي، تحديث التقرير ووصف PR، تشغيل Android PR + Push + Dynamic/CodeQL على exact HEAD الجديد، ثم إعادة طلب موافقة SACM871 على الرأس الجديد.

### الفريق والاختبارات والجاهزية العامة
- Ali: QUEUE_COMPLETE. Khaled: QUEUE_COMPLETE. نطاق Saud SD-006..SD-008 مغلق بتفويض سالم، وليس إعلاناً شخصياً من سعود.
- Prompt 17: NOT_STARTED. Physical-device Android، live SAF، live OpenList/auth/session، real playback، install/upgrade، وreal backup/restore: NOT_RUN.
- المستودع Public بقرار المالك؛ Public-release readiness ما زالت NOT READY. Full-history/all-refs secret scan NOT RUN؛ LICENSE ownership/selection، SECURITY.md reporting contact، CODEOWNERS mapping، وexternal CircleCI disconnect verification ما زالت مفتوحة/غير متحققة.
- PRs #202/#204/#205 وPRs الأقدم المبنية على قواعد main قديمة محفوظة كسجلات تاريخية، ولا تُدمج كـsnapshots قديمة. فروع #179/#180/#181 التاريخية محفوظة. لا حذف لفروع أو تقارير.

هذه الإضافة أحدث من أي وصف سابق في هذا الملف يتعارض معها، وتُستخدم كمرجع الحالة التشغيلية بعد دمج #215. لا دمج لـ#216 قبل إغلاق CHANGES_REQUIRED والمراجعة المستقلة وCI على exact final HEAD.


## تصحيح تشغيلي أحدث — دمج PR #216 وتحقق main بعد الدمج (2026-12-14)

[VERIFIED] أحدث production main هو `31853b99fcb6006dcf5512f49d7fb46b60edd727`، ناتج دمج PR #216 بطريقة Squash.
- PR #216 / Prompt 18: ACCEPTED وMERGED بعد مراجعة diff كاملة، موافقة مستقلة SACM871 على الرأس النهائي، فحص review threads وقواعد الحماية، ونجاح exact-head CI.
- PR #216 exact HEAD: `96307d5fe368a79e201c015578185a0534b87281`; Android PR #49323034970 SUCCESS، Android Push #49323009672 SUCCESS، Dynamic/CodeQL #49323009712 SUCCESS. Signed Release كان SKIPPED وفق سياسة أحداث PR/non-main.
- Post-merge main CI على exact merge SHA `31853b99fcb6006dcf5512f49d7fb46b60edd727`: Android CI #49324600572 SUCCESS وDynamic/CodeQL #49324598897 SUCCESS. لا يُستنتج من ذلك نجاح اختبارات الجهاز أو الخدمات الحية.
- تصحيح الرؤية: المستودع Public بقرار المالك الصريح. هذا لا يعني اكتمال Public-release readiness.

### PR #217 / SAH-012 — الحالة بعد المزامنة
- تمت مزامنة فرع سالم `ai/salem/sah-012-post-pr215-main-ci-status` مع main الحالي بدمج عادي ثنائي الوالدين، commit `33b3351b29dbfdc64bb5a4ce95f01f05769c6e96`، دون rebase أو force-push.
- PR #217 ما زال مفتوحاً وغير مدمج. محتواه توثيقي فقط؛ لا تغييرات تطبيقية أو اختبارات إنتاجية.
- تحديث هذه الوثائق والتقرير سيولد HEAD جديداً؛ لذلك لا تُنسب إليه نتائج CI السابقة. يلزم Android PR + Push + Dynamic/CodeQL على exact final HEAD، ثم موافقة مستقلة من SACM871 على آخر push ومراجعة سالم النهائية. لا دمج قبل ذلك.

### الطوابير والبوابات المتبقية
- Ali: QUEUE_COMPLETE. Khaled: QUEUE_COMPLETE. نطاق Saud SD-006..SD-008 مغلق بتفويض المالك عبر سالم، وليس تصريح إكمال شخصياً من سعود.
- Prompt 17: NOT_STARTED. Physical-device Android، live SAF، live OpenList/auth/session، real playback، install/upgrade، وreal backup/restore: NOT_RUN.
- Public-release readiness: NOT READY. Full-history/all-refs secret scan NOT RUN؛ اختيار/اعتماد LICENSE، جهة اتصال SECURITY.md، تعيين CODEOWNERS، والتحقق من فصل CircleCI الخارجي ما زالت مفتوحة أو غير متحققة.
- حافظ على كل الفروع والتقارير التاريخية. لا تغييرات على فروع الفريق أو ثوابت التطبيق/البيانات/التوقيع.


## تصحيح نتائج exact-head ومراجعة PR #217 — 2026-12-14

[VERIFIED] على report-bearing HEAD السابق `fbff5f12f0dbaf10f00f623548f9f14e6594bbda`:
- Android pull_request #49326365007: SUCCESS؛ Android Lint وRobolectric Unit Tests وDebug APK نجحت. Signed Release SKIPPED وفق سياسة PR.
- Android push #49326354401: SUCCESS؛ Lint وRobolectric وDebug APK نجحت. Signed Release SKIPPED وفق سياسة الحدث.
- Dynamic/CodeQL #49326354469: SUCCESS؛ Analyze (actions) وAnalyze (java-kotlin) نجحا.
- Main CI ما زال SUCCESS على exact main SHA `31853b99fcb6006dcf5512f49d7fb46b60edd727`: Android #49324600572 وDynamic/CodeQL #49324598897.

### مراجعة مستقلة وحالة PR
- فحص GitHub REST الخام للمراجعات يُظهر أن مراجعتَي SACM871 على HEAD السابق حالتهما DISMISSED؛ لا توجد موافقة APPROVED فعالة حالياً. قائمة review threads فارغة. لا يُعامل أي status normalized متعارض على أنه موافقة فعالة.
- يلزم طلب موافقة مستقلة جديدة على آخر HEAD بعد هذا التحديث.
- يوجد عدم اتساق في metadata الخاصة بـPR #217: base ref هو `main` لكن `base.sha` المعروض ما زال `4625926cd33ad3d0b1f60d31ffbc06297e418539`، بينما ref `main` الحالي هو `31853b99fcb6006dcf5512f49d7fb46b60edd727`.
- المقارنة المباشرة الموثوقة بين current main `31853b99...` وHEAD `fbff5f12...` تُظهر 15 commits ahead / 0 behind و7 ملفات توثيق فقط. ملف workflow `.github/workflows/android-ci.yml` وملف SA-PUBLIC-READINESS-ADDENDUM موجودان بالفعل على main وبـblob SHA مطابق لفرع PR؛ ظهورهما ضمن قائمة ملفات PR القديمة مرتبط بقاعدة المقارنة القديمة ولا يمثل اختلافاً حالياً عن main.
- لا دمج قبل تحديث هذا السجل، CI على الرأس الجديد، تحديث/تأكيد قاعدة PR على current main، وموافقة مستقلة فعالة على الرأس النهائي، ثم مراجعة سالم الكاملة.

### حدود الاختبارات والجاهزية
- Prompt 17: NOT_STARTED. اختبارات جهاز Android وSAF/OpenList/auth/session الحية والتشغيل والترقية والنسخ الاحتياطي/الاستعادة الواقعية: NOT_RUN.
- Public-release readiness: NOT READY رغم أن المستودع Public بقرار المالك؛ secret scan كامل التاريخ، LICENSE، SECURITY contact، CODEOWNERS، وفصل CircleCI الخارجي لم تُغلق بعد.
- هذه الإضافة توثيقية فقط، ولا تغيّر التطبيق أو فروع الفريق أو ثوابت الهوية والتوقيع والبيانات.


## تصحيح نهائي للحالة بعد اكتمال CI والتحقق من PR metadata — 2026-12-14

[VERIFIED] تم تحديث التحقق على GitHub بعد الفقرة السابقة، وكانت النتائج كما يلي:

### قاعدة PR والمقارنة المباشرة
- ref `main` الحالي: `31853b99fcb6006dcf5512f49d7fb46b60edd727`، وهو نفسه `base.sha` الذي يعيده GitHub حالياً لـPR #217. لذلك لم يعد هناك اختلاف فعلي في base metadata؛ الإشارة السابقة إلى `4625926...` أصبحت تاريخية/متقادمة وتم تصحيحها هنا.
- المقارنة المباشرة من current main `31853b99...` إلى HEAD السابق `43f41feae2bf5eec38e13c325e461d7e3180805e`: 22 commits ahead / 0 behind، و7 ملفات توثيق فقط. لا ملفات تطبيق أو workflow ضمن الفرق الحالي.

### exact-head CI — كل الفحوص المطلوبة ناجحة
على HEAD السابق `43f41feae2bf5eec38e13c325e461d7e3180805e`:
- Android pull_request #49328988370: SUCCESS — Android Lint، Debug APK، وRobolectric unit tests نجحت. Signed Release SKIPPED وفق سياسة PR.
- Android push #49328979334: SUCCESS — Android Lint، Debug APK، وRobolectric unit tests نجحت. Signed Release SKIPPED وفق سياسة الحدث.
- Dynamic/CodeQL #49328978467: SUCCESS — Analyze (actions) وAnalyze (java-kotlin) نجحا.
- هذه النتائج تخص هذا الرأس السابق فقط؛ أي تعديل توثيقي لاحق ينشئ HEAD جديداً ويتطلب CI جديداً عليه.

### المراجعة والقرار
- PR #217 ما زال OPEN وغير مدمج.
- طلب المراجعة المستقلة إلى SACM871 قائم. سجل GitHub الحالي لا يحتوي APPROVED فعالة؛ المراجعتان المسجلتان سابقاً DISMISSED. Review threads فارغة.
- لا يوجد blocker فني أو CI ظاهر في فرق التوثيق الحالي، لكن شرط المراجعة المستقلة لم يتحقق. قرار سالم: **UNDER_PRIMARY_REVIEW — NOT MERGEABLE** حتى وصول موافقة مستقلة فعالة على آخر HEAD، ثم إتمام مراجعة سالم النهائية.
- لا دمج الآن، ولا تغيير على main أو فروع الفريق.

### الحدود
- PR #217 توثيقي فقط؛ لا يثبت اختبارات هاتف حقيقي أو SAF/OpenList/auth/session الحية أو playback أو install/upgrade أو backup/restore الواقعية.
- Prompt 17 يبقى NOT_STARTED والاختبارات الميدانية المذكورة NOT_RUN.
- Public-release readiness يبقى NOT READY رغم أن visibility=public بقرار المالك؛ full-history/all-refs secret scan وLICENSE وSECURITY contact وCODEOWNERS والتحقق من CircleCI الخارجي ما زالت بوابات مفتوحة/غير متحققة.


## تصحيح نهائي لنتائج exact-head — PR #217 / SAH-012 (2026-12-14)

[VERIFIED] على report-bearing HEAD السابق `671f69c7a475cd9029a6147b597fe63905e7d879`، اكتملت الفحوص الثلاثة بنجاح:
- Android pull_request #49330218047: SUCCESS — Lint وRobolectric unit tests وDebug APK؛ Signed Release SKIPPED وفق سياسة PR.
- Android Push #49330200042: SUCCESS — Lint وRobolectric unit tests وDebug APK؛ Signed Release SKIPPED وفق سياسة push event.
- Dynamic/CodeQL #49330200613: SUCCESS — Analyze (actions) وAnalyze (java-kotlin).
- Production main `31853b99fcb6006dcf5512f49d7fb46b60edd727` ما زال على Android CI #49324600572 SUCCESS وDynamic/CodeQL #49324598897 SUCCESS.

هذه النتائج تخص HEAD `671f69c7...` فقط. هذا التحديث append-only ينشئ HEAD جديداً؛ لذلك لا تُنقل إليه نتائج CI السابقة، ويجب تشغيل Android PR + Push + Dynamic/CodeQL على exact final HEAD الجديد قبل أي قرار دمج.

PR #217 يبقى OPEN وغير مدمج. SACM871 ما زال المراجع المستقل المطلوب، والمراجعتان السابقتان DISMISSED ولا توجد موافقة APPROVED فعالة؛ review threads فارغة. لا دمج قبل CI على الرأس النهائي وموافقة مستقلة فعالة على آخر push ومراجعة سالم النهائية.

Prompt 17 يبقى NOT_STARTED؛ اختبارات الجهاز الفعلي وSAF/OpenList/auth/session والتشغيل والترقية والنسخ الاحتياطي/الاستعادة الواقعية تبقى NOT_RUN. Public-release readiness يبقى NOT READY حتى إغلاق full-history/all-refs secret scan وLICENSE وSECURITY.md contact وCODEOWNERS والتحقق من فصل CircleCI الخارجي.

## قرار المالك — استقلال سلطة سالم وإلغاء اشتراط SACM871 (2026-12-14)

[OWNER-AUTHORIZED POLICY]
- سالم هو المراجع الداخلي النهائي وصاحب قرارات المشروع لكل PR: `ACCEPTED` / `CHANGES_REQUIRED` / `REJECTED`، وصاحب قرار الدمج النهائي وفق بوابات الجودة والتسلسل المعتمدة.
- لا يُشترط طلب مراجعة أو موافقة من SACM871 أو أي حساب خارجي كشرط حاكم لقبول سالم أو دمجه. لا تطلبوا SACM871 كمراجع للمهام الحالية أو المستقبلية.
- يبقى فحص diff كاملاً، والاختبارات، وCI على exact HEAD، والتحقق الأمني/البياني/التوافقي، وفحوص حماية main، ونجاح Main CI وDynamic/CodeQL بعد كل دمج، إلزامياً. هذا القرار لا يعطل قواعد الحماية أو الاختبارات ولا يجيز الدمج لمجرد أن CI أخضر.
- لا يملك علي أو خالد أو سعود صلاحية قبول أعمالهم أو دمجها؛ يستمر كل منهم في نطاقه المستقل، وسالم لا يعدّل فروعهم أو ملفاتهم دون تفويض مالك محدد.
- موافقات SACM871 وتعليقاته وPRs والفروع والتقارير السابقة سجلات تاريخية؛ لا تحذف ولا تُرفض بأثر رجعي ولا تُستخدم كشرط اعتماد حالي. طلبات المراجعة النشطة إلى SACM871 يجب ألا تُنشأ. عند تاريخ هذا القرار لم يظهر أي طلب مراجعة نشط منه على PRs المفتوحة الـ22.
- فحص GitHub أظهر أن SACM871 يملك صلاحية `write` على المستودع. سحب صلاحية collaborator لم يكتمل من واجهة GitHub في هذه الدورة؛ أداة GitHub المتاحة لا تعرض عملية DELETE collaborator. لا تدّعِ أن الوصول أُلغي. على مالك المستودع إزالة `SACM871` من Settings → Collaborators (أو People) → Remove access، ثم إعادة فحص الصلاحية والتأكد من عدم وجود وصول عبر فريق/منظمة أو مفتاح deploy أو تطبيق GitHub منفصل.
- المستودع Public؛ إزالة صلاحية الكتابة لا تمنع القراءة العامة أو إنشاء forks وفق إعدادات GitHub. لا تشارك كلمة مرور المالك أو 2FA أو PAT أو SSH private keys أو جلسة المتصفح مع أي منفذ.
- هذا القرار لا يمنح سالم أو أي منفذ بيانات اعتماد حساب المالك الشخصية، ولا يحوّل صلاحية المستودع إلى صلاحية حساب شخصي.

هذا القسم أحدث وحاكم عند التعارض مع أي سياسة سابقة تطلب موافقة SACM871، بما فيها سياسة SAH-014. تُحفظ نصوص السياسات والتقارير التاريخية كما كُتبت؛ ويُعمل بهذا التصحيح ابتداءً من 2026-12-14.
