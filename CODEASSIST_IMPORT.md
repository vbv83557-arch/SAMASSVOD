# استيراد SAMAVOD إلى CodeAssist على Android

## المتطلبات الحالية

إعدادات المشروع الفعلية في المستودع هي:
- JDK 21.
- Gradle 9.9.3.
- Android Gradle Plugin 9.4.1.
- Android SDK Platform 36 وBuild Tools 36.0.0.
- `minSdk 26` و`compileSdk 36` و`targetSdk 36`.

لا تستخدم تعليمات Gradle 8.9 أو Android API 35 القديمة؛ لم تعد تطابق إعدادات المشروع الحالية.

## خطوات الاستيراد

1. نزّل نسخة المصدر ZIP من GitHub أو استنسخ المستودع.
2. فك الضغط إلى مجلد مشروع.
3. افتح CodeAssist واختر **Open project** وحدد مجلد الجذر الذي يحتوي `settings.gradle.kts` و`build.gradle.kts` ومجلد `app/`.
4. اختر JDK 21 وGradle 9.9.3 إذا طلبت البيئة ذلك.
5. تأكد من تثبيت Android SDK Platform 36 وBuild Tools 36.0.0.
6. نفّذ مزامنة Gradle، ثم شغّل `:app:assembleDebug`.
7. لتشغيل الاختبارات والبناء معاً استخدم:
   ```bash
   gradle testDebugUnitTest assembleDebug --continue --stacktrace
   ```
8. ملف APK التجريبي المتوقع:
   ```
   app/build/outputs/apk/debug/app-debug.apk
   ```

## ملاحظات مهمة

- المستودع يحتوي ملف `gradle/wrapper/gradle-wrapper.properties` فقط؛ لا يحتوي scripts أو wrapper JAR. استخدم Gradle المجهز في IDE/Termux أو أنشئ wrapper رسمياً عند الحاجة، ولا تضف wrapper binary مصطنعاً.
- يستخدم المشروع Android Gradle Plugin 9.4.1 مع إعداد Kotlin المدمج في AGP؛ لا تضف Kotlin Android plugin مرة ثانية دون مراجعة توافق الإعداد.
- بناء Release الموقّع يعتمد على أسرار GitHub المحمية ويُنفذ في CI على `main` فقط. لا تضع keystore أو كلمات المرور في المشروع أو المحادثة.
- نجاح مزامنة/بناء CodeAssist لا يثبت اتصال OpenList؛ يلزم خادم متاح وحساب اختبار.
- إذا فشلت المزامنة، سجّل أول خطأ Gradle كاملاً مع اسم المهمة وإصدارات JDK/Gradle دون إرسال أي أسرار.
