# SAH-004 — تثبيت جلب Robolectric artifacts في Android CI

- **المالك:** صالح (SAH)
- **الفرع:** `ai/saleh/ci-robolectric-cache`
- **الأساس:** `main` = `bcfbe7d6`
- **الملف الوحيد المتغيّر:** `.github/workflows/android-ci.yml`
- **الحالة:** SUBMITTED — لا قبول ولا دمج؛ سالم وحده يقرر.

## المشكلة المثبتة

تكرر فشل مهام PR ثلاث مرات (على #199 رأس `88c6cb86`، وعلى #200 رأس `96474246`، وعلى #178 رأس `ee38468d`) بنمط واحد:
- 177 من 467 اختباراً فاشلاً في `testDebugUnitTest`.
- السبب في كل StackTrace: `java.lang.AssertionError at MavenArtifactFetcher.java:129` متبوعاً بـ`ExecutionException → IOException`.
- على نفس الـSHA، تشغيل push نجح، وأُعيد تشغيل المهام الفاشلة فقط فنجحت.

## الإصلاح

1. **Cache لمسار `~/.m2/repository`** قبل تشغيل الاختبارات: هذا هو المسار الذي يخزّن فيه Robolectric جرار `android-all` التي ينزّلها وقت التشغيل عبر `MavenArtifactFetcher`. المفتاح يعتمد على ملفات Gradle وwrapper وversion catalog، مع `restore-keys` على مستوى نظام التشغيل.
2. **إعادة محاولة واحدة** لـ`testDebugUnitTest` إذا فشل التشغيل الأول، مع تحذير صريح في السجل يوضح أن السبب المعروف هو flake الشبكة. لا تُخفى الأعطال الحقيقية: أي فشل حقيقي سيفشل مرة أخرى في المحاولة الثانية ويُبقي المهمة حمراء.
3. لم يُغيَّر أي فحص آخر: scope guard، Lint، assembleDebug، رفع الـartifact، وsigned release job تبقى كما هي. لا تعديل على خطوة الأمن أو الإصدار.

## الـAction المستخدم

`actions/cache` مثبّت على SHA غير قابل للتغيّر: `0057852bfaa89a56745cba8c7296529d2fc39830` (وسم v4)، تماشياً مع سياسة تثبيت الـActions في المستودع.

## ما لم يُختبر

- لا JDK ولا Gradle في بيئة التنفيذ على الهاتف ⇒ لا بناء محلي ولا أدّعي نجاحاً.
- التحقق الوحيد المسموح: Android CI على هذا الفرع ونتیجه على الرأس نفسه.
- جهاز فعلي، SAF حي، OpenList حي، playback، install/upgrade/restore: NOT_RUN حتى Prompt 17.
