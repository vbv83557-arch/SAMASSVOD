# تقرير AI-012 — استخراج منطق ترشيح سجل التطبيق

**Owner:** سالم  
**Reviewer:** علي (مراجعة قراءة فقط إن توفرت)  
**Prompt:** 0 — Architecture / MainActivity decomposition  
**الحالة:** CI SUCCESS — awaiting independent review  
**Branch:** `ai/salem/prompt-0-mainactivity-decomposition`

## النطاق
- فُحصت خطة `docs/MAINACTIVITY_EXTRACTION_ROADMAP_AR.md` و`MainActivity.kt` على `main`.
- اختير منطق ترشيح سجل التطبيق كأول استخراج صغير مستقل؛ لا يغيّر محتوى السجل أو طريقة عرضه أو إجراءات النسخ/التصدير/المسح.
- نُقل شرط الترشيح الحالي حرفياً إلى دالة نقية `LogEntryFilter.filter`، مع إبقاء حالة البحث والتصنيف في Activity.

## الملفات
- `app/src/main/java/com/samavod/vod/MainActivity.kt`
- `app/src/main/java/com/samavod/vod/LogEntryFilter.kt`
- `app/src/test/java/com/samavod/vod/LogEntryFilterTest.kt`
- `docs/ai-reports/salem/AI-012-report.md`

## اختبارات التوصيف
أضيفت 5 اختبارات تغطي:
1. الفئة all مع استعلام فارغ وترتيب النتائج الأصلي.
2. المطابقة غير الحساسة لحالة الأحرف للفئة والاستعلام.
3. اشتراط تطابق الفئة والاستعلام معاً.
4. تطبيق الاستعلام حتى عند اختيار all.
5. عدم وجود نتائج عند اختيار فئة غير مطابقة.

**نتيجة CI:** GitHub Actions run `47808941175` اكتمل `success` على commit `3b75c01cc1da98afd07265451a000cdc2a654a4c`. نجحت خطوات Android Lint وUnit Tests وDebug APK ورفع التقارير/Artifact. هذا يثبت نجاح فحوصات CI فقط؛ لا يثبت اختبار Instrumentation أو هاتف حقيقي.

## حدود التغيير
- لا تغيير في OpenList أو المصادقة أو SQLite أو signing أو applicationId.
- لا تغيير في callbacks أو حالة الشاشة أو عمليات السجل.
- لم يُنفذ Android Instrumentation أو Emulator أو اختبار هاتف؛ كلها مؤجلة حسب قرار المالك.
- هذا استخراج أولي محدود، وليس ادعاءً بإكمال تفكيك MainActivity أو المرحلة C من خارطة الطريق.

## الأدلة
- MainActivity قبل التغيير: blob `9d03758d1cca344d7a38f26127353317ccb5436d`.
- Commit تحديث MainActivity: `84fcc9f9502922d0a34dc6adfc4c3597f4993a38`.
- Commit helper: `3e1fd39dfedaea5ef75c5c2bdafdfe54be032488`.
- Commit tests: `6a5791678cfe5cd66e8eedd80cc83d01ffda4bd7`.
- CI run: https://github.com/SACM871/SAMASSVOD/actions/runs/47808941175 (success). Debug APK artifact uploaded; release APK skipped.

## الخطوة التالية
تم فحص diff ونتيجة CI بنجاح؛ الخطوة التالية مراجعة علي المستقلة. لا دمج دون موافقة المالك.
