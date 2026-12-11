# اختبار Webhook إلى CI — 2026-12-11

الحالة عند إنشاء هذا الالتزام: TEST_PUSH_SENT / AWAITING_VERIFICATION.

- الغرض: إرسال حدث GitHub `push` حقيقي من فرع مسموح به `ai/salem/**` للتحقق من مسار GitHub Webhook → Cloudflare Worker → `workflow_dispatch` في `SAMASSVOD_CI`.
- فرع الاختبار: `ai/salem/webhook-smoke-test-2026-12-11`.
- أساس الفرع: `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`.
- هذا التغيير توثيقي فقط؛ لا يغير كود Android أو إعدادات التوقيع أو قاعدة البيانات أو سير عمل الإصدار.
- معيار النجاح: ظهور تشغيل في `SAMASSVOD_CI` بحدث `workflow_dispatch`، ومدخل `source_ref` يساوي SHA الالتزام الناتج عن هذا الدفع تماماً، ثم تحقق CI من checkout لنفس SHA.
- لا يعتبر Health endpoint أو حدث `ping` دليلاً على نجاح اختبار Push.

سيتم تسجيل النتيجة الفعلية بعد فحص سجل التشغيل ومطابقة SHA؛ لا يُفترض النجاح مسبقاً.
