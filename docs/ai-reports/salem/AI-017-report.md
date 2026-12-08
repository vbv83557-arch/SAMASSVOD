# AI-017 — File Manager presentation edge tests

- **الحالة:** SUBMITTED — بانتظار CI والمراجعة، غير مدمج.
- **الفرع:** `ai/salem/ai-017-presentation-edge-tests-current-main`
- **Base main عند الإنشاء:** `e55083a6ecc9b779c1acdd81cc367c14a1578be3`
- **تنفيذ pagination/request lifecycle:** PR #117 مدمج في main بالـ commit `03db7928fd5c46f62a41a75b2f1a241201726e0c`.
- **الاختبارات الإضافية:** هذه الشريحة مستقلة وتغطي empty/large-directory presentation و401/403 localization.

## التغطية
1. المجلد الفارغ: صفر عناصر، لا صفحات إضافية، وليس كبيراً.
2. حدود المجلد الكبير لأحجام الصفحة 50 و100 و200.
3. بقاء loaded/total counts في الرسالة العربية والإنجليزية.
4. التمييز بين انتهاء الجلسة 401 ومنع الصلاحية 403 برسائل عربية مختلفة.

## حدود التحقق
- لا تغييرات إنتاجية أو تغييرات OpenList API.
- CI على هذا الفرع لم يكتمل بعد؛ لا أحتسب نتائج PR #112 القديمة بديلاً عن تشغيل هذا الفرع على current main.
- OpenList حي، SAF، Emulator/Instrumentation والهاتف الحقيقي مؤجلة إلى Prompt 17.
- بعد نجاح CI ودمج الاختبارات، يمكن إغلاق AI-017 والانتقال إلى AI-018 — Scan & Backup reliability coverage.
