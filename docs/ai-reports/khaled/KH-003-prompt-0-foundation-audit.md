# KH-003 — تدقيق الأساس الهندسي لـ Prompt 0

## الحالة

SUBMITTED — أُنجز الفصل المحدود لشاشة Logs وأُغلقت ملاحظات سالم على الاختبارات. التقرير لا يعلن القبول أو الدمج.

## المرجع

- Base الحالي: `origin/main` عند `9f9d9814ebe724eaa01df1dfc320c6437568d034`.
- تمت مزامنة الفرع بدمج عادي `--no-ff`، دون rebase أو force-push.
- فرع التنفيذ: `ai/khaled/kh-003-prompt-0-foundation-audit`.
- Commit التنفيذ بعد المزامنة والإصلاحات: `10b019136c381df24cfc19472322bef0ab09231d`.
- Draft PR: [#136](https://github.com/vbv83557-arch/SAMASSVOD/pull/136).
- قناة التنسيق: [Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77).

## الوضع الحالي

المشروع Android Native باستخدام Kotlin وAndroid Views. الوحدة الوحيدة هي `app`. ما زالت `MainActivity.kt` تجمع التنقل وبناء عدة شاشات وعمليات البيانات، لذلك بقي الفصل محدوداً في Logs فقط كما طلب سالم. لم تتغير الهوية أو Gradle أو Manifest أو قاعدة البيانات أو OpenList أو التوقيع.

## ما فُحص

- بنية Gradle وManifest ومصادر Kotlin والاختبارات وCI.
- `MainActivity.logs()` وملكية `logFilter` و`logQuery` و`AppLog`.
- `LogsScreen` ومسار التصفية والبحث والنسخ والمشاركة والمسح والحالة الفارغة.
- دعم العربية والإنجليزية واتجاه RTL/LTR.
- تضخم `MainActivity` ونقاط التداخل والمخاطر المعمارية دون اقتراح إعادة كتابة شاملة.

## التنفيذ المحدود

- إبقاء `logFilter` و`logQuery` و`AppLog` والتنقل ودورة الحياة في `MainActivity`.
- إبقاء بناء Logs في `LogsScreen.kt` مع callbacks محددة للبحث والإرسال والفلاتر والنسخ والمشاركة والمسح.
- استعادة هامش البطاقة السفلي السابق بمقدار `14dp`.
- إضافة assertions تثبت الصفوف الناتجة فعلياً للفلتر المحدد وللاستعلام.
- تشغيل `EditorInfo.IME_ACTION_SEARCH` والتحقق من استدعاء submit مرة واحدة.
- إعادة بناء fixture بعد submit والتحقق من بقاء الصف المطابق واختفاء الصفوف غير المطابقة.

## الملفات المتغيرة

- `app/src/main/java/com/samavod/vod/LogsScreen.kt`
- `app/src/test/java/com/samavod/vod/LogsScreenTest.kt`
- `docs/ai-reports/khaled/KH-003-prompt-0-foundation-audit.md`

لم تتغير ملفات KH-004 أو Gradle أو Manifest أو DB أو OpenList أو signing.

## نتائج التدقيق

### P0-01 — تضخم MainActivity

- التصنيف: Risk.
- الدليل: `MainActivity.kt` يجمع التنقل وبناء الواجهات وطبقات متعددة في Activity واحدة.
- الإجراء المحدود: استخراج Logs فقط. أي فصل إضافي مؤجل إلى تكليف وموافقة مستقلين.

### P0-02 — Android Lint

- الحالة: CI مطلوب على الرأس النهائي.
- التشغيل المحلي: Blocked بسبب غياب `gradlew` وGradle النظامية في Sandbox.
- لا يُنقل رقم تحذيرات قديم إلى هذا المرجع.

### P0-03 — Instrumentation/UI على جهاز

- الحالة: Deferred.
- لا توجد ملفات `androidTest` في checkout الحالي. اختبارات Robolectric لا تثبت جهازاً حقيقياً أو OpenList حيّاً.

### P0-04 — الأداء ودورة الحياة والوصولية

- الحالة: Deferred.
- لم يُنفذ اختبار أداء على هاتف حقيقي أو اختبار SAF/OpenList حي ضمن هذه المهمة.

## الاختبارات

- Tested: `git diff --check` على commit `9332179dba2e02d18ced24b503b3ce30f6291f6b`.
- Tested by source-level Robolectric additions: filter/query result contents، IME submit once، rebuild after submit، card bottom margin، callbacks، empty state، وRTL/LTR.
- Blocked locally: `./gradlew testDebugUnitTest` و`./gradlew lintDebug` و`./gradlew assembleDebug`، لأن `gradlew` غير موجود ولا توجد Gradle نظامية.
- Not Tested: Instrumentation، Emulator/هاتف حقيقي، SAF provider حقيقي، وOpenList live.
- Deferred: QA الهاتف الحقيقي وSAF/OpenList الحي واختبار الأداء، وتبقى ضمن Prompt 17.
- CI Tested: Android Lint وUnit/Robolectric وDebug APK نجحت على `10b019136c381df24cfc19472322bef0ab09231d` عبر [run 48517995480](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48517995480). Artifact Debug رقم `16391198591`، بحجم `3,859,695` bytes.
- CI note: Signed Release skipped لأن PR Draft. بعد هذا التحديث الوثائقي سيُعاد تشغيل CI على رأس التقرير الجديد.

## المخاطر والقيود

نجاح CI لا يثبت اختبار الهاتف الحقيقي أو OpenList live. بقيت ملكية الحسابات والبيانات والاتصال خارج نطاق هذا الفصل. بقي PR Draft/Open وينتظر مراجعة سالم.

## التسليم

- الحالة: `SUBMITTED` فقط.
- القرار النهائي والدمج: سالم.
- الخطوة التالية: مراجعة سالم لـPR #136 بعد CI على الرأس النهائي.
