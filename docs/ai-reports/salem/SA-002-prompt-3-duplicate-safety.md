# SA-002 — Prompt 3: Duplicate cleanup safety

## الحالة
IN_PROGRESS — مراجعة مستقلة وتنفيذ gap-closure على فرع سالم. لا دمج ولا ادعاء اختبار حي.

## الأساس والملكية
- Owner: Salem
- Base main SHA: `517b0ed728014fe754e48c53efd85c2adda0bb53`
- Branch: `ai/salem/prompt-3-duplicate-safety`
- Allowlist:
  - `DuplicateCleanupPolicy.kt`
  - `DuplicateCleanupEngine.kt`
  - `CloudDuplicateCleanupPolicy.kt`
  - `FileOps.kt` (تحقق وجود عنصر SAF قبل الحذف)
  - `MainActivity.kt` (عرض المسارات، التأكيد، revalidation، تقرير النتيجة)
  - `DuplicateCleanupPolicyTest.kt`
  - `DuplicateCleanupEngineTest.kt`
  - `CloudDuplicateCleanupPolicyTest.kt`
  - هذا التقرير.
- KH-015 لا يحرر هذه الملفات؛ ملكيته discovery/orchestration/grouping/cancellation تبقى منفصلة.

## Findings على main قبل التعديل
1. local duplicate cards تعرض الاسم والحجم فقط، ولا تعرض URI/locator الكامل للعنصر.
2. local duplicate delete يستخدم `safeSelection` لمنع حذف آخر نسخة عند اختيار المجموعة كاملة، لكنه لا يقصر duplicate cleanup على العناصر التي ما زالت ضمن مجموعة hash مكررة وقت التنفيذ؛ stale selection قد تستمر بعد تغير المجموعة.
3. `DuplicateCleanupEngine.remove` لا يتحقق من وجود مستند SAF قبل محاولة الحذف، ويعيد عدداً فقط؛ لا يقدم تفصيلاً للعناصر المحذوفة/الفاشلة/المتجاوزة.
4. Cloud cleanup يعرض المسارات في بطاقة المجموعة، لكن تأكيد الحذف لا يسرد المسارات المحددة كاملة. يتم فحص العناصر والنسخة المحتفظ بها مرة واحدة قبل سلسلة الحذف، لا مباشرة قبل كل حذف.
5. Cloud folder groups مبنية على تطابق الاسم فقط وتوصف بأنها review-only، لكن السياسة تسمح بإدراجها في خطة الحذف؛ هذا يتجاوز مستوى الدليل المتاح.

## خطة المعالجة
- فصل duplicate-only local cleanup عن الحذف العام في Library، مع خطة نقية تقصر الحذف على عناصر ما زالت ضمن مجموعات duplicates وتحتفظ بنسخة واحدة موثقة.
- إعادة فحص عضوية المجموعة ووجود مستند SAF قبل كل حذف؛ الإخفاق أو عدم القدرة على التحقق يؤدي إلى skip/failure لا إلى حذف متساهل.
- إرجاع نتيجة مفصلة لنجاح/فشل/تجاوز/نسخ محفوظة، وإظهار المسارات الكاملة قبل التأكيد وبعد التنفيذ.
- منع الحذف من duplicate suggestions لمجموعات المجلدات ذات تطابق الاسم فقط.
- في Cloud cleanup، إعادة التحقق من العنصر المراد حذفه والنسخة المحتفظ بها مباشرة قبل كل حذف، والتحقق من snapshot، واستخدام delete-if-present لتفسير الفشل بعد تحقق جديد.
- إضافة اختبارات سياسة regression دون تغيير اكتشاف المكررات أو عقد OpenList.

## القيود
- لا تغيير في اكتشاف المكررات أو hash/grouping؛ هذه ملكية KH-015.
- لا تعديل لقاعدة البيانات أو schema أو OpenList routes/auth.
- لا SAF provider حي أو هاتف حقيقي في هذه المهمة؛ هذه الاختبارات مؤجلة إلى Prompt 17.
- CI exact-head مطلوب بعد اكتمال التعديلات.


## التنفيذ الحالي — 2026-12-11

[VERIFIED] تم تنفيذ التغييرات التالية على الفرع المخصص:

### Local duplicate cleanup
- أضيفت `LocalDuplicateCleanupPlan` لتقسيم المحدد إلى deletable / retained / stale؛ أي URI لم يعد ضمن مجموعة Hash مكررة حالية لا يدخل خطة الحذف.
- أضيف `DuplicateCleanupEngine.removeDuplicates` منفصل عن الحذف العام في Library.
- قبل كل حذف، يعاد بناء مجموعات المكررات ويُتحقق من وجود مستند SAF عبر `FileOps.exists`. عند تعذر التحقق أو تغير المجموعة يتم التجاوز؛ لا يستمر الحذف اعتماداً على selection قديمة.
- النتيجة مفصلة إلى deleted / failed / skipped / retained، وتظهر المسارات/URIs الكاملة في شاشة النتائج.
- بطاقات المكررات المحلية تعرض URI الكامل، وحوار التأكيد يسرد العناصر المحددة والنسخ المحتفظ بها والعناصر stale.

### Cloud duplicate cleanup
- مجموعات المجلدات المبنية على تطابق الاسم فقط أصبحت review-only: لا تدخل في `olderKeys` أو deletable plan، ومربعات تحديدها معطلة.
- أضيف `matchesSnapshot` للتحقق من path/type/size/modified/hash قبل الحذف.
- حوار التأكيد يعرض المسارات الكاملة للحذف والاحتفاظ.
- أثناء تنفيذ العملية يعاد التحقق من النسخة المحتفظ بها والعنصر المراد حذفه مباشرة قبل كل حذف.
- يستخدم التنفيذ `deleteIfPresent`، وتُرفق المسارات برسائل الفشل؛ تقدم العملية يبقى محفوظاً في Operations Queue عند فشل عنصر لاحق.

### الملفات المتغيرة
- `DuplicateCleanupPolicy.kt`
- `DuplicateCleanupEngine.kt`
- `CloudDuplicateCleanupPolicy.kt`
- `FileOps.kt`
- `MainActivity.kt`
- `DuplicateCleanupPolicyTest.kt`
- `CloudDuplicateCleanupPolicyTest.kt`
- هذا التقرير.

### اختبارات regression المضافة/المحدثة
- Local policy: stale selection خارج المجموعات، نسخة واحدة متبقية، تحديد كامل، تحديد جزئي، مجموعات متعددة.
- Cloud policy: منع حذف folder name-only، عدم auto-select للمجلدات، الاحتفاظ بنسخة لكل مجموعة، timestamp parsing، ورفض snapshot متغير (path/type/size/modified/hash).
- العدد السابق: 7 اختبارات local policy و6 اختبارات cloud policy. أضيف الآن 5 اختبارات لمحرك التنظيف المحلي واختبار cloud timestamps إضافي.
- Local Gradle/Lint: NOT_RUN لعدم توفر checkout محلي وGradle wrapper في بيئة التنفيذ.
- CI exact-head: PENDING؛ لم يُنشأ PR بعد في لحظة هذا التحديث.
- SAF provider حي / هاتف فعلي / OpenList live: NOT_RUN، مؤجل إلى Prompt 17.

### مراجعة ذاتية أولية وملاحظات
- لم تتغير قاعدة البيانات أو schema أو OpenList routes/auth أو اكتشاف المكررات.
- الحذف العام من Library بقي على المسار القديم؛ التغيير الأكثر صرامة محصور في زر Duplicate cleanup المحلي.
- يجب مراجعة MainActivity diff بعناية بسبب حجم الملف، والتحقق من أن عدم القدرة على query لمستند SAF يؤدي إلى skip لا حذف.
- لا أعتبر المهمة ACCEPTED قبل CI exact final HEAD ومراجعة diff كاملة واختبارات CI.

## مراجعة سالم التكميلية — 2026-12-11

[VERIFIED] أُغلقت فجوات إضافية أثناء المراجعة المستقلة:

### Local safety
- خطة التنظيف تعرض كل النسخ غير المحددة التي ستبقى، وليس نسخة واحدة فقط.
- أصبح DuplicateCleanupEngine قابلاً للاختبار بحقن مصادر المجموعات والعناصر ودوال التحقق والحذف، مع بقاء constructor الإنتاجي موصولاً بـ ScanDatabase وFileOps.
- إعادة التحقق من مجموعة Hash ووجود SAF تتم قبل كل حذف. أي URI لا يعود ضمن مجموعة مكررات قابلة للتحقق يُسجل skipped.
- زر التحديد التلقائي لا يختار ملفات بوصفها أقدم إذا كانت أوقات التعديل مجهولة أو متساوية؛ يتطلب تواريخ موجبة قابلة للمقارنة ووجود عنصر أقدم فعلياً.
- أضيف DuplicateCleanupEngineTest.kt بخمسة اختبارات تغطي stale selection، حماية نسخة، تعذر التحقق من SAF، استمرار المعالجة بعد فشل عنصر، ورفض auto-select عند غياب دليل زمني.

### Cloud safety
- زر تحديد النسخ الأقدم لا يختار تلقائياً أي عنصر إذا كان تاريخ عنصر واحد على الأقل غير قابل للتحليل أو كانت كل التواريخ متساوية.
- فشل حذف عنصر سحابي لا يوقف محاولة بقية العناصر الآمنة؛ تجمع أسماء الحسابات والمسارات وأسباب الفشل في رسالة الخطأ النهائية، مع تحديث progress لكل عنصر.
- أضيف اختبار يثبت عدم auto-select للتواريخ المجهولة أو المتساوية.

### قائمة التحقق المحدثة
- Local policy: 7 اختبارات.
- Local engine: 5 اختبارات.
- Cloud policy: 7 اختبارات.
- إجمالي الاختبارات المخصصة لهذه الشريحة: 19 اختباراً.
- لم يُشغّل Gradle محلياً؛ التحقق التنفيذي المطلوب هو CI على exact final report-bearing HEAD.
- لا يوجد اختبار SAF provider حي أو هاتف فعلي أو OpenList حي؛ هذه غير منفذة ومؤجلة إلى Prompt 17.
- الحالة لا تزال IN_PROGRESS / UNDER_PRIMARY_REVIEW؛ لا قبول ولا دمج قبل CI ومراجعة diff النهائية.


### تحسين أداء revalidation — 2026-12-11
- بعد مراجعة self-review، خُفّضت كلفة تحقق SAF: تُفحص عضوية/وجود عناصر مجموعات التكرار مرة واحدة عند بدء التنفيذ، ثم يعاد التحقق من العنصر والنسخة المحتفظ بها فقط قبل كل حذف، بدلاً من إعادة الاستعلام عن جميع المجموعات بعد كل عنصر.
- إذا اختفت النسخة المختارة للاحتفاظ، يحاول المحرك ترقية نسخة أخرى ما زالت موجودة وإزالتها من قائمة الحذف؛ وإذا لم يجد نسخة بديلة، يتجاوز الحذف.
- لا يتغير المبدأ الأمني: لا حذف دون عنصر مرشح موجود ونسخة أخرى تم التحقق من وجودها مباشرة قبل الحذف.
- آخر commit كود قبل هذا الملحق: `ba81be1f7b36ae81cbae001c969ac803410d9a70`.
- تم عكس تعديل غير متعلق في نص Dashboard ظهر عرضاً أثناء تعديل الأسطر؛ compare الحالي محصور في الملفات الثمانية المعلنة ولا يتضمن ذلك التعديل.
- CI النهائي على report-bearing HEAD الناتج من هذا الملحق: PENDING. لا توجد نتيجة محلية أو live SAF.
