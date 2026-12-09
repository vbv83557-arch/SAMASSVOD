# تقرير AI-009 — Prompt 14: Favorites & Recent

**الحالة:** SUBMITTED — بانتظار مراجعة سالم المستقلة  
**المنفذ:** علي  
**الفرع:** `ai/ali/prompt-14-favorites-recent`  
**Pull Request:** [#91 — Test: verify favorites and recent history behavior](https://github.com/vbv83557-arch/SAMASSVOD/pull/91)  
**Base main الحالي:** `6dfe80a596744859dbf2abd08cd03e43a439f9fd`  
**رأس الكود الذي اجتاز CI:** `63711161f4f6355843c2a5fb51676bd602b9885c`  
**Commit تحديث هذا التقرير:** سيظهر في سجل Git بعد إنشائه؛ رأس PR النهائي موثق في وصف PR وتعليق التنسيق.

## ما فُحص قبل التنفيذ

- راجعت حالة PR #91 وتعليقات المراجعة السابقة وملفات الاختبار والتقرير ونطاق الملكية.
- تحققت من دمج AI-019 / PR #127 في main عند `6dfe80a596744859dbf2abd08cd03e43a439f9fd`، ومن نجاح CI الرئيسي بعد الدمج.
- راجعت مقارنة الفرع مع main الحالي بعد المصالحة: 9 commits ahead / 0 behind.
- راجعت قائمة الملفات المتغيرة؛ النطاق محصور في ملف اختبار قاعدة البيانات وهذا التقرير.

## ما أُنجز

أضيف ملف الاختبار:

- `app/src/test/java/com/samavod/vod/FavoritesRecentDatabaseTest.kt`

ويحتوي 8 اختبارات Robolectric تغطي:
1. تحديث المفضلة المكررة دون إنشاء صف إضافي.
2. إزالة المفضلة ضمن الحساب المحدد فقط.
3. عزل نفس المسار بين حسابين في المفضلة وآخر الملفات.
4. تحديث وقت الاستخدام واسم/نوع الملف دون تكرار.
5. إزالة تكرار سجل المجلدات مع عزل الحساب.
6. مسح السجل دون حذف المفضلة أو بيانات الملفات المحلية.
7. إبقاء المسار البعيد القديم حتى يزيله المستخدم صراحة، دون تخمين مسار بديل.
8. استمرار المفضلة والسجل بعد إغلاق قاعدة البيانات وإعادة فتحها.

لم أكرر تنفيذ ميزة الإنتاج؛ كانت وظائف Favorites/Recent الأساسية موجودة مسبقاً في main. هذا PR يظل شريحة اختبارات قاعدة بيانات فقط، ولا يدّعي إكمال اختبارات قبول الواجهة.

## المزامنة مع main

- تمت مزامنة فرع المهمة بدمج main إلى الفرع عبر merge commit عادي، دون rebase أو force-push أو cherry-pick.
- Merge commit: `63711161f4f6355843c2a5fb51676bd602b9885c`.
- Main عند المصالحة: `6dfe80a596744859dbf2abd08cd03e43a439f9fd`.
- المقارنة الحالية: 9 commits ahead / 0 behind.
- الملفات المتغيرة حصراً:
  - `app/src/test/java/com/samavod/vod/FavoritesRecentDatabaseTest.kt`
  - `docs/ai-reports/ali/AI-009-report.md`
- لا توجد تغييرات إنتاج أو schema أو migration أو OpenList API ضمن diff.

## الاختبارات وCI على رأس الكود الحالي

- Workflow run: [48351925364](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48351925364).
- Exact code HEAD: `63711161f4f6355843c2a5fb51676bd602b9885c`.
- النتيجة: **SUCCESS**.
- Android Lint: **PASS**.
- Unit tests / Robolectric mirror وبناء Debug APK: **PASS**.
- رفع Debug APK وتقارير الاختبار: **PASS**.
- Artifact ID: `16309965287`.
- Artifact name: `samavod-debug-23e4267f51fd3c2e7a0f1ea7847c7064892f2b02`.
- الحجم: 3,856,340 bytes.
- SHA-256: `8c9d242875ab7db4bf255013ecfb894d1da6403f9bd4143f530ea032785cd289`.
- Signed Release APK: **SKIPPED** في PR workflow؛ لم أعتبره اختبار إصدار ناجحاً.

## المراجعة الذاتية والحدود

- بقي PR محصوراً في اختبارات قاعدة البيانات والتقرير؛ لم أعدل ملفات سالم أو فروعه أو main.
- لم يتم تنفيذ Emulator/Instrumentation أو OpenList حي أو SAF أو اختبار جهاز فعلي.
- لا أدّعي اكتمال اختبار UI؛ حالات البحث والفرز وempty state وRTL وتفاعلات فتح/حذف العناصر تبقى خارج هذا النطاق وتُتابع في مسار الواجهة المخصص.
- PR #91 يبقى Draft/Open وغير مدمج، ويحتاج مراجعة سالم المستقلة وقراره.

## المخاطر والمتبقي

- الاختبارات الحالية تتحقق من طبقة SQLite فقط ولا تثبت صلاحية المسارات على خادم OpenList أو سلوك SAF/الجهاز.
- Signed Release APK غير مشمول في تشغيل PR.
- يلزم أن يراجع سالم exact report-bearing HEAD ونتيجة CI التي ستعمل بعد تحديث هذا التقرير.

## الخطوة التالية

إبقاء PR Draft/Open حتى مراجعة سالم المستقلة، ثم معالجة ملاحظاته إن وجدت دون توسيع النطاق إلى إنتاج أو UI مملوك لجهة أخرى.
