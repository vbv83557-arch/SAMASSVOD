# KH-003 — تدقيق الأساس الهندسي لـ Prompt 0

## الحالة

SUBMITTED — نُفذ الفصل المحدود المعتمد واختباراته. لم أعدّل إعدادات البناء أو الاختبارات خارج النطاق المعتمد.

## المرجع الذي تمت مراجعته

- Baseline `main` قبل التنفيذ: `6dfe80a596744859dbf2abd08cd03e43a439f9fd`، وCI main رقم `48350627529` نجح.
- Final implementation HEAD: `3eab96adef8138e308411dda6b7012e51c7aec66`.
- الفرع: `ai/khaled/kh-003-prompt-0-foundation-audit`.
- Draft PR: [#136](https://github.com/vbv83557-arch/SAMASSVOD/pull/136).
- المشروع: Android Native باستخدام Kotlin وAndroid Views.
- الهوية: `com.samavod.vod`، `minSdk 26`، `compileSdk/targetSdk 36`، `versionName 3.3`، `versionCode 8`.

## الوضع الحالي

- التطبيق وحدة Gradle واحدة (`app`) ولا توجد وحدات مستقلة للـ data/domain/presentation.
- يوجد `MainActivity.kt` واحد بحجم 2,663 سطراً و321,100 حرفاً، ويحتوي 141 دالة `private fun`. يجمع التنقل، بناء الواجهات، قراءة قاعدة البيانات، الاتصال، العمليات، النسخ الاحتياطي، الفهرسة، والتحليلات.
- يوجد 75 ملف Kotlin إنتاجياً و72 ملف اختبار JVM/Robolectric.
- لا توجد ملفات Kotlin تحت `app/src/androidTest`؛ لذلك لا توجد تغطية Instrumentation مثبتة في المستودع الحالي.
- الاعتماديات المباشرة محدودة: `androidx.core:core-ktx:1.15.0`، وJUnit 4.13.2، وRobolectric 4.14.1 للاختبارات.
- إعداد CI يشتغل على JDK 21 وGradle 9.9.3 ويشغل `gradle lintDebug` و`gradle testDebugUnitTest` و`gradle assembleDebug`.
- ملف `gradle-wrapper.properties` موجود، لكن سكربت `gradlew` غير موجود في بيئة العمل. لا توجد Gradle نظامية في Sandbox.

## نتائج التدقيق

### P0-01 — تضخم MainActivity والفصل المعماري

الحالة: مفتوحة.

المشكلة مؤكدة من حجم الملف وعدد الدوال وتنوع المسؤوليات. توجد سياسات ومكونات مستقلة مثل `UiKit` و`OperationQueue` و`BackupManager` و`AnalyticsPageHost`، لكن Activity ما زالت نقطة تجميع كبيرة. لا أوصي بإعادة كتابة شاملة أو إنشاء طبقات شكلية.

### P0-02 — Android Lint

الحالة: غير مثبتة على المرجع الحالي.

حاولت تشغيل Lint محلياً، لكن التنفيذ كان `BLOCKED` لأن `./gradlew` غير موجود ولا توجد Gradle نظامية. لا يجوز نقل رقم التحذيرات التاريخي إلى هذا المرجع. تقرير Lint حديث يجب استخراجه على نفس HEAD في CI أو بيئة Gradle مكتملة، ثم توثيق عدد التحذيرات وفئاتها.

### P0-03 — UI/Instrumentation

الحالة: مفتوحة.

اختبارات JVM/Robolectric موجودة، لكنها لا تثبت التنقل والرسم ولوحة المفاتيح والوصولية ودورة حياة Activity على جهاز أو Emulator. لا توجد حالياً ملفات `androidTest` في الشجرة.

### P0-04 — التوافق والأداء والوصولية

الحالة: غير محسومة.

نجاح البناء أو اختبارات JVM لا يثبت الأداء مع فهرس كبير، أو سلوك إعادة إنشاء Activity، أو أحجام الخطوط والوصولية، أو عمل SAF/OpenList على جهاز حقيقي. يجب ربط كل سيناريو باختبار مناسب وتسجيله كـ `Tested` أو `Not Tested` أو `Deferred` أو `Blocked`.

## الفصل المعماري المحدود المقترح بعد موافقة سالم

أقترح استخراج شاشة **السجلات Logs فقط** من `MainActivity` إلى مكوّن View مستقل، لأن حدودها واضحة ولا تتداخل مع أعمال KH-004 إلى KH-012:

- نقل بناء واجهة `logs()` ومرشحاتها إلى `LogsScreen.kt`.
- إبقاء `AppLog` و`LogEntryFilter` ومصادر البيانات كما هي.
- تمرير callbacks محددة لمسح السجلات أو مشاركة النص، إن لزم.
- إبقاء التنقل وسلوك اللغة والثيم دون تغيير.
- عدم نقل عمليات الشبكة أو قاعدة البيانات أو النسخ الاحتياطي في نفس التغيير.

هذا فصل واحد منخفض المخاطر وقابل للعكس. لا أقترح تعديل `MainActivity.kt` أو إنشاء `LogsScreen.kt` قبل موافقة سالم على النطاق الدقيق.

## الملفات المقترح تعديلها بعد الموافقة فقط

- `app/src/main/java/com/samavod/vod/MainActivity.kt`
- `app/src/main/java/com/samavod/vod/LogsScreen.kt` — ملف جديد
- `app/src/test/java/com/samavod/vod/LogsScreenTest.kt` — اختبار مركز، إن كانت واجهة المكوّن قابلة للاختبار دون جهاز
- `app/src/test/java/com/samavod/vod/LogEntryFilterTest.kt` — تحديث محدود فقط إذا كشف الاستخراج حاجة فعلية

لا أقترح تعديل `build.gradle.kts` أو `app/build.gradle.kts` أو قاعدة البيانات أو OpenList أو إعدادات التوقيع ضمن هذا الفصل.

## التنفيذ المنجز ضمن النطاق المعتمد

- أُنشئ `LogsScreen.kt` لبناء عرض السجلات فقط، مع إبقاء `logFilter` و`logQuery` و`AppLog` والتنقل مملوكة لـ`MainActivity`.
- عُدلت `MainActivity.logs()` لتمرير المدخلات وcallbacks الخاصة بالبحث والفلاتر والنسخ والمشاركة والمسح.
- أُضيف `LogsScreenTest.kt` لاختبار العرض، الفلاتر، البحث، الحالة الفارغة، callbacks، وRTL/LTR.
- لم تُعدّل `LogEntryFilter.kt` أو إعدادات Gradle أو Manifest أو قاعدة البيانات أو OpenList أو التوقيع.

## الاختبارات المطلوبة

### قبل وبعد الفصل

- `gradle lintDebug` على CI أو بيئة Gradle مكتملة.
- `gradle testDebugUnitTest`.
- `gradle assembleDebug`.
- اختبار Robolectric لفتح شاشة السجلات، البحث، الفلاتر، الحالة الفارغة، العربية والإنجليزية، ومسح السجلات.
- اختبار انحدار يثبت بقاء التنقل إلى السجلات والعودة منها دون تغيير.

### متطلبات Prompt 0 التي تبقى خارج هذا الفصل

- استخراج تقرير Lint حديث ومعالجة التحذيرات ذات الأثر.
- تحديد مجموعة Instrumentation للمسارات الحرجة وإضافتها أو تسجيلها كمؤجلة بقرار سالم.
- تدقيق دورة الحياة، البيانات الكبيرة، أحجام الخطوط، الوصولية، وRTL/LTR ضمن الاختبارات المناسبة.
- QA الهاتف الحقيقي وSAF/OpenList الحي تبقى غير منفذة ما لم تُجرَ فعلياً، وتدخل ضمن بوابة QA النهائية في Prompt 17.

## الاختبارات المنفذة في هذه المهمة

- **Tested:** فحص Git والحالة، جرد ملفات المصدر والاختبارات، قراءة إعدادات Gradle وCI، وقراءة بنية `MainActivity`.
- **Blocked:** تشغيل Lint محلياً بسبب غياب `gradlew` وGradle النظامية.
- **Not Tested:** Android Instrumentation، Emulator/هاتف حقيقي، SAF provider حقيقي، وOpenList حي.
- **Deferred:** اختبار Instrumentation وEmulator والهاتف الحقيقي وSAF/OpenList الحي.
- **CI Tested:** Android Lint وUnit/Robolectric وDebug APK على exact HEAD `3eab96adef8138e308411dda6b7012e51c7aec66` عبر [run 48354352063](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48354352063) بعد إعادة التشغيل الناجحة. Artifact Debug النهائي رقم `16310841196`.
- **CI note:** Signed release skipped في PR كما هو متوقع؛ لم يُدّعَ اختبار Release في هذا PR.

## القرار المطلوب من سالم

مراجعة diff التنفيذ ونتائج CI المستقلة. PR #136 يبقى Draft وحالة المهمة `SUBMITTED`؛ لا أعتبرها `ACCEPTED` ولا أدمجها.
