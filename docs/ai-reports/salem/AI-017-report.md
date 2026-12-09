# AI-017 — File Manager presentation edge tests

- **الحالة:** SUBMITTED — بانتظار CI والمراجعة المستقلة، غير مدمج.
- **المالك:** سالم.
- **الفرع:** `ai/salem/ai-017-presentation-edge-tests-current-main-v2`
- **Base main:** `23380e158b9a79eb0f985449b402299584dfb9a0`.
- **المرجع السابق:** PR #120 مبني على `e55083a6ecc9b779c1acdd81cc367c14a1578be3`، وأعيد نقل التغيير نفسه إلى هذا الفرع بعد تقدم main بدمج توحيد مسار تقارير علي.
- **تنفيذ pagination/request lifecycle:** PR #117 مدمج في main بالـ commit `03db7928fd5c46f62a41a75b2f1a241201726e0c`.
- **CI على current main:** run [48257495350](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48257495350) — SUCCESS على commit الأساس الحالي. هذا لا يُعد نتيجة CI لهذا الفرع.
- **CI السابق لـ PR #120:** run [48017602156](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48017602156) انتهى قبل تنفيذ steps قابلة للتشخيص؛ لا يُحتسب نجاحاً ولا فشلاً في الكود.

## التغطية

1. المجلد الفارغ: صفر عناصر، لا صفحات إضافية، وليس كبيراً.
2. حدود المجلد الكبير لأحجام الصفحة 50 و100 و200.
3. بقاء loaded/total counts في الرسالة العربية والإنجليزية.
4. التمييز بين انتهاء الجلسة 401 ومنع الصلاحية 403 برسائل عربية مختلفة.

## نطاق التغيير

- اختبار Robolectric/JUnit فقط؛ لا تغييرات إنتاجية أو OpenList API أو schema أو بيانات المستخدم.
- نُقل ملف الاختبار إلى current main دون تعديل محتواه الوظيفي.
- PR #120 القديم يبقى سجلاً تاريخياً إلى أن يتحقق CI للبديل؛ لا تحذف الفرع القديم ولا تخلط تقاريره.

## حدود التحقق

- لم أشغّل Gradle محلياً في هذه الجلسة.
- CI لهذا الفرع لم يبدأ بعد؛ يلزم تشغيله على exact HEAD الجديد، والتحقق من Android Lint وUnit/Robolectric وDebug APK.
- OpenList حي، SAF، Emulator/Instrumentation والهاتف الحقيقي مؤجلة إلى Prompt 17.
- هذه الشريحة تغطي presentation edge cases فقط ولا تغلق Prompt 2 أو Prompt 17 بمفردها.

**التسليم:** SUBMITTED — المراجعة والاعتماد والدمج من صلاحية سالم فقط.
