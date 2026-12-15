# AI-014 — Prompt 2: دورة حياة طلبات مدير الملفات والترقيم الصفحي (AI-014 — Prompt 2: File Manager request lifecycle and pagination)

- **المالك:** سالم
- **الحالة:** IMPLEMENTED / CI PENDING — غير مدمج
- **الفرع:** `ai/salem/prompt-2-file-manager-current-main-reconciled`
- **Base main:** `6ce46b463aae4b25144a6d9f733acace781ea0e1`
- **PR الأصلي:** [#110](https://github.com/SACM871/SAMASSVOD/pull/110) — أُبقي مفتوحاً كمرجع للتعارض والملاحظات؛ لا تدمجه.
- **CI:** ينتظر تشغيل Android CI على الفرع المعاد دمجه مع main الحالي.

## سبب إعادة الترحيل

بعد دمج Prompt 16، أصبح PR #110 القديم متعارضاً مع main لأن نسخته من `MainActivity.onCreate()` لا تتضمن SettingsRepository والتفضيلات التي دُمجت حديثاً. كما كشفت المراجعة عن خطأ فعلي في structured local search: استخدام `matched.take(100)` بدلاً من `UiKit.pageSize`؛ عند حجم 50 كان يعرض 100 نتيجة أولاً ثم يتجاوز 50 نتيجة عند طلب الصفحة التالية.

## التغييرات على الفرع الجديد

- إعادة ترحيل منطق File Manager فوق main الحالي مع الحفاظ على إعدادات Prompt 16 وAnalytics وBackup/Scan.
- إضافة `RemoteRequestEpoch` لمنع استجابات الطلبات القديمة من الكتابة فوق الحالة الأحدث.
- إضافة `RequestCancellation` لوقف طلبات OpenList السابقة عند البحث/التنقل/تدمير Activity.
- إضافة `RemotePageLoadGate` لمنع تحميل صفحات متزامنة أو قبل اكتمال الصفحة الأولى.
- إضافة إزالة تكرار المسارات عند ضم الصفحات، مع الحفاظ على ترتيب ظهورها.
- إبقاء OpenList endpoints وحقول request body والمصادقة ودلالات الاستجابة دون تغيير.
- استخدام `UiKit.pageSize` للصفحة الأولى والصفحات اللاحقة في structured local search؛ لا توجد قيمة ثابتة 100 في هذا المسار.

## الاختبارات المضافة/الموسعة

- Epoch invalidation وحماية الاستجابات القديمة.
- بوابة تحميل الصفحات، بما فيها البحث الجديد أثناء طلب جارٍ.
- منع تكرار المسارات وحفظ ترتيب الصفحات.
- اختبار أحجام الصفحات 50 و100 و200 للتحقق من عدم فقد أو تكرار النتائج بين أول صفحتين.
- إلغاء HTTP search نشط والتحقق من توقف worker.
- أخطاء الخادم 429/500/503، والبحث العربي والأسماء الطويلة.

## حدود التحقق

- لم يتم اختبار OpenList حي أو SAF أو Emulator/Instrumentation أو هاتف حقيقي.
- لا توجد تغييرات على قاعدة البيانات أو schema أو package/applicationId أو التوقيع.
- لا يُعلن القبول قبل نجاح CI على الفرع الجديد ومراجعة diff النهائي.
