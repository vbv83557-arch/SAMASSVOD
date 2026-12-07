# SAMAVOD — تحديث الحالة وتسليم العمل
**تاريخ التحديث:** 2026-12-07  
**المستودع:** [SACM871/SAMASSVOD](https://github.com/SACM871/SAMASSVOD)  
**الغرض:** سجل موحد للحالة والقرارات وحدود التحقق.

## الحالة التنفيذية
- **Prompt 13:** مدمج عبر PR [#74](https://github.com/SACM871/SAMASSVOD/pull/74)، commit `f4b0e5cd6afb39cb38f582f61f29e0bf5dd422d8`.
- **Prompt 14 — Favorites & Recent:** مدمج عبر PR [#75](https://github.com/SACM871/SAMASSVOD/pull/75)، squash merge commit `ab7044f361164aef437270c292ba406ef13ce81e`. اجتاز head `a251d33d6b88002b4bc1047e8f1d8238e65e741f` فحوص Android Lint واختبارات الوحدة وبناء Debug APK في CI run [47775394756](https://github.com/SACM871/SAMASSVOD/actions/runs/47775394756). تم رفع artifact باسم `samavod-debug-8b2f540c44b243c1896162faf4cf32d3e62c9010`.
- **Prompt 15 — Help Center:** مدمج عبر PR [#48](https://github.com/SACM871/SAMASSVOD/pull/48)، squash merge commit `ad03b64731e81ff7573973ee3cb691dc0cba611c`. اجتاز head `a196d416fffbfc8658ace198c041c33c99a6ff6b` فحوص Android Lint واختبارات الوحدة وبناء Debug APK في CI run [47775345079](https://github.com/SACM871/SAMASSVOD/actions/runs/47775345079). تم رفع artifact باسم `samavod-debug-29757967a6caeb41a554c3223aa8b3576e94b0c8`.
- **CI على main بعد الدمجين:** run [47776112998](https://github.com/SACM871/SAMASSVOD/actions/runs/47776112998) على commit `ab7044f361164aef437270c292ba406ef13ce81e)، وكان قيد التنفيذ عند آخر تحقق. يجب تسجيل نتيجته بعد اكتماله.
- **هذا التوثيق:** PR [#76](https://github.com/SACM871/SAMASSVOD/pull/76) مفتوح ويحتاج اعتماداً بعد تحديث هذا الملف ومزامنة الفرع مع main.

## نطاق Prompt 14
- ترحيل SQLite من schema 20 إلى 21 مع الحفاظ على السجلات القديمة.
- تسجيل الملفات الأخيرة بعد نجاح الوصول أو التنزيل، مع عزل السجل حسب حساب OpenList وإزالة التكرار.
- بحث وفرز المفضلة والملفات الأخيرة، وإزالة عنصر أو مسح السجل دون حذف الملفات أو المفضلة.
- اختبارات للترحيل وعزل الحسابات والإزالة.

## نطاق Prompt 15
- مركز تعليمات ثنائي اللغة يتضمن 14 موضوعاً.
- تغطية المحتوى والبحث بالعربية والإنجليزية باختبارات الوحدة.
- إصلاح فواصل الأسطر لتظهر بصورة صحيحة.

## حدود التحقق
نجاح CI يثبت نتائج Lint والاختبارات والبناء داخل بيئة GitHub Actions فقط. لا يوجد حتى الآن دليل على اختبار ميداني ناجح على هاتف Android فعلي أو اتصال حي بخادم OpenList. كما أن Signed Release APK job كان متخطياً في تشغيلات PR؛ ملفات Debug APK المرفوعة ليست إصدار Release موقّعاً.

## الخطوات التالية
1. انتظار اكتمال CI على main وتسجيل النتيجة والـ artifact.
2. تحديث/مزامنة PR #76 مع main بعد الدمجين، ثم تشغيل CI ومراجعته ودمجه.
3. الانتقال إلى **Prompt 16 — الإعدادات** وفق المواصفات والملفات المرجعية في المستودع.
4. تنفيذ **Prompt 17 — الاختبارات النهائية**، بما فيها اختبار الجهاز الفعلي وخادم OpenList، وتوثيق النتائج قبل إصدار Release.

## سجل التحديث
- 2026-12-07: توثيق دمج Prompt 14 وPrompt 15 ونتائج CI على رأسي الفرعين. تبقى نتيجة CI على main واختبارات الجهاز والخادم الحي قيد التحقق.
