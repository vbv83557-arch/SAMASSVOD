# تقرير AI-009 — Prompt 14: Favorites & Recent

**الحالة:** SUBMITTED  
**المنفذ:** علي  
**المراجع:** سالم (مراجعة مستقلة مطلوبة)  
**الفرع:** `ai/ali/prompt-14-favorites-recent`  
**Pull Request:** [#91 — Test: verify favorites and recent history behavior](https://github.com/SACM871/SAMASSVOD/pull/91)  
**Base main بعد المصالحة:** `37cc5d06b3c53fda67fa376aaf438b93b57763ed`  
**رأس الفرع بعد دمج main:** `4f8189cf23a95de04849606204b89ddc472ebea0`

## ما فُحص

- تمت مزامنة `main` وقراءة تعليمات الوكلاء والتكليفات والمواصفات وخارطة الطريق وسجل المشاكل وقائمة الميزات وحالة التنفيذ.
- تبين أن التنفيذ الأساسي للمفضلة وسجل الملفات موجود بالفعل في `main` عبر PR #75 المدمج؛ لذلك لم أكرر بناء الميزة أو أعدّل كود التطبيق.
- تمت مراجعة واجهة `favoritesScreen()` و`recentScreen()` وعمليات قاعدة البيانات ذات الصلة، بما فيها عزل الحسابات، إزالة العناصر، مسح السجل، وحالة المسارات البعيدة.
- اختبارات ترحيل SQLite الحالية تغطي ترقية v20→v21 وإبقاء صفوف `recent_files` القديمة مع إضافة label/kind.

## ما نُفذ

أضيف الملف:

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

## الاختبارات وCI

- CI بعد مصالحة main: [48003803022](https://github.com/SACM871/SAMASSVOD/actions/runs/48003803022) على exact HEAD `4f8189cf23a95de04849606204b89ddc472ebea0` — **SUCCESS**.
- Android Lint: PASS.
- `testDebugUnitTest`: **238 tests, 0 failures, 0 skipped**.
- `FavoritesRecentDatabaseTest`: **8/8 PASS**.
- `assembleDebug` ورفع artifact: PASS — artifact ID `16143240003` (3,721,571 bytes).
- Signed Release APK: SKIPPED وفق إعداد PR workflow.
- CI السابق [47834265182](https://github.com/SACM871/SAMASSVOD/actions/runs/47834265182) يبقى دليلاً تاريخياً على الرأس السابق فقط.
- Android Lint: نجح.
- `testDebugUnitTest`: نجح.
- `assembleDebug`: نجح.
- رفع Debug APK والتقارير: نجح.
- Release APK: skipped حسب سياسة PR.
- Artifact: `samavod-debug-b2460a78dd35a4aaccc4722fe7f34ee1dd48c879`، الحجم 3,700,031 bytes، ID `16067310585`.
- عدد الاختبارات الإجمالي غير ظاهر في ملخص سجل CI المتاح؛ لذلك لم أضع رقماً غير موثق.

## المراجعة الذاتية والحدود

- PR يضيف ملف اختبار واحداً فقط؛ لم يعدّل `main` أو schema أو ملفات سالم أو فروعه.
- تمت مصالحة الفرع بدمج main الحالي في فرع المهمة عبر merge commit عادي (دون force-push/rebase/cherry-pick). المقارنة بعد المصالحة: **4 commits ahead / 0 behind**، والـ diff ما زال ملف الاختبار والتقرير فقط.
- لم يتم تنفيذ Emulator/Instrumentation أو OpenList حي أو SAF أو اختبار جهاز فعلي؛ هذه الاختبارات مؤجلة وفق توجيه المالك إلى Prompt 17.
- لم أعتبر اختبارات قاعدة البيانات بديلاً عن التحقق الحي من وجود المسارات على الخادم.
- PR ما زال Draft/Open وغير مدمج، ومراجعة سالم المستقلة مطلوبة. لم أدمج PR ولم أغير main.

## المتبقي

- مراجعة سالم المستقلة وتحديد قرار القبول.
- اختبار UI/OpenList/SAF والجهاز الفعلي ضمن QA النهائي.
