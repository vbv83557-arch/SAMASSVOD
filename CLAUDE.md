# SAMASSVOD — تعليمات المساهمة والمساعد البرمجي

## هوية المشروع
- تطبيق Android أصلي بلغة Kotlin وبواجهات Android Views؛ ليس Flutter أو React أو Compose.
- اقرأ `README.md` و`PROJECT_EXECUTION_STATUS.md` و`docs/PROJECT_ROADMAP_AR.md` قبل أي تغيير معماري.
- اقرأ `docs/MAINACTIVITY_EXTRACTION_ROADMAP_AR.md` قبل نقل أي مسؤولية من `MainActivity`.

## ثوابت لا تُغيّر دون سبب موثق واختبارات
- `applicationId` و`namespace`: `com.samavod.vod`.
- الإصدار الحالي: `3.3`، `versionCode = 8`.
- `minSdk = 26` و`compileSdk = 36` و`targetSdk = 36`.
- قاعدة SQLite الحالية schema version 17؛ أي تغيير يتطلب migration أمامية واختبارات ترحيل وتوافق.
- لا تغيّر عقد OpenList أو عناوين الخادم أو طريقة المصادقة أو سياسة إعادة التوجيه ضمن refactor غير متعلق بها.
- لا تضع كلمات مرور أو tokens أو keystore أو قيم أسرار في المصدر أو السجلات أو الاختبارات.
- لا تحذف بيانات المستخدم ولا تطلب إلغاء تثبيت التطبيق كحل افتراضي.

## البناء والتحقق
- CI يستخدم JDK 21 وGradle 9.9.3 وAndroid SDK Platform 36 وBuild Tools 36.0.0.
- فحص PR: `gradle testDebugUnitTest assembleDebug --continue --stacktrace`.
- بناء Release الموقّع يعمل فقط على push إلى main أو تشغيل يدوي على main؛ أسرار التوقيع لا تُستخدم في pull_request.
- لا تدّع نجاح البناء أو الاختبار اليدوي أو اتصال OpenList دون سجل/نتيجة فعلية.
- نجاح CI لا يساوي اختبار تثبيت أو اختبار جهاز أو اختبار خادم حي.

## أسلوب التغيير
- تغييرات صغيرة ومحددة، مع اختبارات characterization قبل تغيير السلوك القائم.
- حافظ على Android Views ونظام التنقل الحالي ما لم تتطلب الخطة تغييراً محدداً.
- لا تنفذ إعادة كتابة شاملة لـ MainActivity؛ اتبع مراحل الاستخراج المعتمدة.
- افصل المنطق النقي عن Activity وAndroid Context عندما يكون ذلك آمناً.
- لا تخلط استخراج الواجهة مع تغيير منطق العمليات أو قاعدة البيانات أو الشبكة.
- راجع diff كاملاً، شغّل الاختبارات، ثم افتح PR واضحاً يذكر النطاق والمخاطر والاختبارات.
- لا تدمج PR قبل نجاح CI ومراجعة التغييرات وعدم وجود تعارض أو خطر غير محلول.

## مصدر الحقيقة للخطة
- الحالة الحالية والخطوة التالية: `docs/PROJECT_ROADMAP_AR.md`.
- حالة الإصدارات والتحقق: `PROJECT_EXECUTION_STATUS.md`.
- تفاصيل استخراج MainActivity: `docs/MAINACTIVITY_EXTRACTION_ROADMAP_AR.md`.
- عند إكمال خطوة، حدّث الحالة والخطة في نفس PR مع رابط CI والدليل الفعلي.
