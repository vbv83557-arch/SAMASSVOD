# SAMAVOD — دليل التطوير والبناء واستكشاف الأخطاء

## تصحيح حالي — 2026-12-15
- **`gradlew` غير موجود في المستودع**: البناء يتطلب Gradle 9.9.3 مثبتًا (كما في CI) مع JDK 21 وAndroid SDK 36/build-tools 36.0.0. إضافة wrapper مثبت النسخة مهمة مرحلة 3.
- بيئة محلية مثبتة ومجرّبة 2026-12-15: `lintDebug assembleDebug testDebugUnitTest` ناجحة على الدمج المجرّب (584 اختبارًا).
---


- **مرجع اللقطة:** main عند commit ‏5f68b4172fc4c6b16c10c7b845cfa75b19ebe0a6.
- **الهدف:** مساعدة مطور جديد على إعداد المشروع وتشغيل الفحوصات دون تخمين.
- **ملاحظة:** أوامر CI أدناه من workflow الفعلي؛ قد تختلف أوامر Android Studio بحسب بيئة المطور.

## 1. المتطلبات

- Android Studio متوافق مع Android Gradle Plugin المستخدم بالمشروع.
- JDK 21 لتطابق بيئة CI.
- Android SDK Platform 36.
- Android Build Tools 36.0.0.
- Gradle 9.9.3 في CI.
- جهاز Android بإصدار 8.0/API 26 أو أحدث للاختبار الفعلي.
- خادم OpenList اختباري، وليس حساب إنتاج أو بيانات مهمة.

إعدادات التطبيق في app/build.gradle.kts:
- applicationId: com.samavod.vod
- minSdk: 26
- compileSdk/targetSdk: 36
- versionName: 3.3
- versionCode: 8
- Java source/target compatibility: 17.

## 2. إعداد بيئة Android SDK

1. ثبّت Android Studio وJDK.
2. ثبّت Android SDK Platform 36 وBuild Tools 36.0.0.
3. اضبط ANDROID_HOME أو ANDROID_SDK_ROOT وفق بيئتك.
4. أنشئ local.properties محلياً إذا احتاج Gradle إلى sdk.dir.
5. لا ترفع local.properties أو ملفات SDK المحلية إلى Git.

## 3. أوامر الفحص والبناء

الأوامر المطابقة لخط CI:

- Android Lint: gradle lintDebug --stacktrace
- اختبارات الوحدة وبناء Debug: gradle testDebugUnitTest assembleDebug --continue --stacktrace
- بناء Release: gradle assembleRelease --stacktrace

المخرجات المعتادة:
- Debug APK: app/build/outputs/apk/debug/
- Release APK: app/build/outputs/apk/release/
- تقارير الاختبارات: app/build/reports/tests/
- تقارير Lint: app/build/reports/lint-results-debug.*

إذا لم يتوفر أمر gradle في PATH، افتح المشروع عبر Android Studio أو ثبت Gradle 9.9.3. لا تفترض وجود Gradle Wrapper ما لم يكن ملفه موجوداً في شجرة المستودع.

## 4. بناء Release والتوقيع

يعتمد app/build.gradle.kts على متغيرات البيئة:
- ANDROID_KEYSTORE_PATH
- ANDROID_KEYSTORE_PASSWORD
- ANDROID_KEY_ALIAS
- ANDROID_KEY_PASSWORD

في GitHub Actions، تستخدم خطوة تجهيز المفتاح ANDROID_KEYSTORE_BASE64 مع أسرار المستودع، ثم تفك ترميزه إلى ملف مؤقت. لا تضع keystore أو كلمات مروره في المستودع أو Issues أو محادثات عامة.

لا يمكن إصدار تحديث متوافق للمستخدمين إذا تغيرت شهادة التوقيع دون خطة انتقال معتمدة. راجع ANDROID_RELEASE_SIGNING.md قبل أي تغيير.

## 5. تشخيص المشكلات الشائعة

### فشل العثور على Android SDK
- تحقق من ANDROID_HOME/ANDROID_SDK_ROOT.
- تحقق من تثبيت Platform 36 وBuild Tools 36.0.0.
- تحقق من sdk.dir في local.properties.

### فشل تنزيل مكونات Gradle أو Robolectric
- تحقق من الاتصال بمستودعات Maven وGradle.
- راجع أول خطأ في سجل CI، لا آخر stack trace فقط.
- لا ترفع إصدارات dependencies لمعالجة عطل شبكة مؤقت.

### فشل Lint
- افتح تقرير lint-results-debug.
- صنف التحذير حسب الأثر: أمان، صحة، توافق، RTL، أداء أو تنسيق.
- لا تخفِ تحذيراً عاماً دون تفسير أو استثناء محدد.

### فشل اختبار SQLite Migration
- راجع إصدار قاعدة البيانات المصدر والهدف.
- افحص ترتيب onUpgrade وجداول/أعمدة الترحيل.
- شغّل اختباراً من إصدار أقدم مناسب، وتحقق من بقاء البيانات.
- لا تمسح قاعدة البيانات كحل لمشكلة ترحيل.

### فشل اتصال OpenList
- تحقق من HTTPS واسم المضيف والمنفذ.
- تحقق من صلاحية رمز المصادقة من دون نسخه إلى السجل.
- راجع تصنيف 401/403/429/5xx.
- تحقق من أن التحويل لا ينقل Authorization إلى Origin آخر.
- اختبر بخادم تجريبي وبيانات غير مهمة.

### تعذر استعادة عملية
- تحقق من وجود الحساب نفسه ورمز صالح.
- تحقق من صلاحيات SAF المحفوظة على URI.
- تحقق من resume_payload ونطاق الحساب.
- لا تعاود عملية غير آمنة بعد تقدم جزئي قبل التحقق من وجهتها الحالية.

## 6. Git وطلبات السحب

- أنشئ فرعاً لكل مهمة مستقلة.
- لا تعدّل main مباشرة.
- لا تعمل على ملف مشترك بالتوازي دون تنسيق.
- اقرأ مواصفات البرومبت وخارطة الطريق وسجل المشكلات قبل التعديل.
- اذكر الملفات المتغيرة، الاختبارات المنفذة، والاختبارات غير المنفذة في وصف PR.
- انتظر CI واكتب النتيجة الفعلية؛ لا تكتب Passed قبل اكتمال الـ run.
- لا تدمج PR لمجرد أنه مفتوح أو لأن تغييره توثيقي.

## 7. إعدادات CI

Workflow: .github/workflows/android-ci.yml.
- يعمل عند push إلى main، وعند pull_request إلى main، وعند workflow_dispatch.
- صلاحياته المعلنة contents: read.
- يستخدم concurrency group ويلغي تشغيل أقدم على المرجع نفسه.
- يرفع artifacts لمدة 30 يوماً.
- job التوقيع يعمل على main push أو workflow_dispatch إلى main، ويتطلب أسرار توقيع كاملة.

## 8. قواعد بيانات الاختبار والخصوصية

- استخدم حساب OpenList تجريبياً ومجلد اختبار مؤقتاً.
- لا تستخدم ملفات شخصية أو بيانات حساب إنتاج.
- لا ترفق ملفات backup حقيقية في PR.
- نقح Authorization وtoken وpassword وcookies من السجلات.
- احذف بيانات الاختبار بعد توثيق النتيجة.
