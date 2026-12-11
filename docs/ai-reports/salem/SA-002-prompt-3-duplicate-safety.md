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
