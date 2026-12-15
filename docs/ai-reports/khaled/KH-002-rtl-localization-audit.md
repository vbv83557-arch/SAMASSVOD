# KH-002 — تدقيق العربية والإنجليزية وRTL

## الحالة

`SUBMITTED`

هذه المهمة تدقيق فقط. لم يُعدّل كود التطبيق أو الاختبارات أو ملفات الموارد.

## النسخة التي تمت مراجعتها

- Commit SHA: `a239aa3371ba0298b01244200ac54d28776bd190`
- الفرع: `ai/khaled/kh-002-rtl-localization-audit`
- نطاق المراجعة: واجهة `MainActivity` والشاشات التي تستدعيها، `SideDrawer`، `HelpCenterDialog`، `LanguageManager`، `Tr`، `UiKit`، `SettingsRepository`، موارد النصوص، واختبارات JVM/Robolectric ذات الصلة.
- Pull Request KH-001 المرتبط بالسياق: [PR #132](https://github.com/vbv83557-arch/SAMASSVOD/pull/132)، ما زال Draft ومفتوحاً ولم يُعتمد أو يُدمج وقت هذه المراجعة.

## الملخص التنفيذي

يقرأ التطبيق اللغة من `SettingsRepository`، ويعيد إنشاء `Activity` عند التبديل، ويطبق اتجاه RTL/LTR على جذر التطبيق والصفحات والقائمة الجانبية. توجد اختبارات صريحة لـ `LanguageManager` و`SideDrawer` و`Favorites/Recent` و`HelpCenterDialog`.

وجد التدقيق عيباً مؤكداً في شاشة سجل النشاط: بعض النصوص تبقى إنجليزية عند اختيار العربية. ووجد عيباً مؤكداً في نماذج إعادة التسمية الجماعية: عدة تلميحات للحقول لا تتغير إلى العربية. كما توجد فجوات وصول مؤكدة لعناصر أيقونية بلا `contentDescription`، ومخاطر اتجاه غير مثبتة في حقول الإدخال العامة لأن `UiKit.styleInput` لا يفرض `textDirection` صراحةً.

## النتائج المؤكدة

### [Medium] شاشة سجل النشاط تعرض نصوصاً إنجليزية في الواجهة العربية

- التصنيف: عيب مؤكد.
- الدليل: `app/src/main/java/com/samavod/vod/MainActivity.kt:2568`.
- الأدلة التفصيلية:
  - العنوان الفرعي يبني النص دائماً بصيغة `${entries.size} entries`.
  - Toast النسخ يستخدم دائماً النص `Copied`.
  - شرائح الفلترة تعرض `API` و`Error` و`Warning` و`Operation` و`Connection` كما هي، بينما تُعرّب فقط شريحة `all` إلى `الكل`.
- الأثر: عند اختيار العربية، تبقى أجزاء مرئية من الشاشة بالإنجليزية، ويصبح ترتيب الفلترة غير متسق مع بقية الواجهة.
- إعادة الإنتاج المحددة: حفظ اللغة `ar`، فتح قسم النشاط والتشخيص، الضغط على نسخ أو فحص شريط الفلترة.
- الإصلاح المقترح: إضافة مفاتيح عربية/إنجليزية لهذه النصوص أو دالة ترجمة مشتركة، وتغطية العنوان وToast وجميع الشرائح باختبار Robolectric في اللغتين.

### [Medium] تلميحات نماذج إعادة التسمية الجماعية غير مترجمة

- التصنيف: عيب مؤكد.
- الدليل: `app/src/main/java/com/samavod/vod/MainActivity.kt:784`.
- الأدلة التفصيلية: حقول النمط تستخدم التلميحات `Prefix` و`Suffix` و`Find`، ويستخدم حقل الاستبدال `Replace with`، كما يظهر `Starting number (1)` في أحد المسارات، من دون اختيار اللغة الحالية.
- الأثر: مستخدم العربية يرى نموذجاً مختلطاً، وقد لا يفهم وظيفة الحقل قبل إدخال قيمة.
- إعادة الإنتاج المحددة: اختيار العربية، فتح أداة إعادة التسمية الجماعية، فتح أي وضع من أوضاع prefix/suffix/find/replace.
- الإصلاح المقترح: ربط جميع التلميحات برسائل عربية/إنجليزية عبر `Tr` أو طبقة ترجمة موحدة. يجب إبقاء قيم الملفات والمسارات التي يدخلها المستخدم كما هي.

### [Medium] عناصر أيقونية مهمة بلا وصف وصول

- التصنيف: فجوة مؤكدة في إمكانية الوصول.
- الأدلة:
  - زر القائمة العلوية هو `TextView` نصه `≡` بلا `contentDescription` في `app/src/main/java/com/samavod/vod/MainActivity.kt:73`.
  - مؤشر حالة الاتصال هو `TextView` يعرض `●` أو `○` بلا وصف وصول مستقل في السطر نفسه.
  - زر إغلاق `SideDrawer` يعرض `×` بلا `contentDescription` في `app/src/main/java/com/samavod/vod/SideDrawer.kt:36-38`.
- الأثر: قارئ الشاشة قد يقرأ رمزاً غير دال أو لا يقدم وظيفة العنصر بوضوح. مؤشر الاتصال قابل للنقر وينقل إلى الحسابات، لكن وظيفته ليست معلنة للوصول المساعد.
- الإصلاح المقترح: إضافة أوصاف عربية/إنجليزية وظيفية مثل «فتح قائمة التنقل»، «حالة الاتصال: متصل/غير متصل»، و«إغلاق قائمة التنقل». يجب اختبارها مع TalkBack أو اختبار وصول مناسب.

### [Low] وصف الإصدار في قاموس الترجمة قديم

- التصنيف: عيب مؤكد في النص المعروض.
- الدليل: `app/src/main/java/com/samavod/vod/Tr.kt:7-8` يعرّف `about` بصيغة `Samavod • الإصدار 3.0` و`Samavod • Version 3.0`، بينما تعرض صفحة الإعدادات رقم الحزمة الفعلي من `PackageInfo` في `app/src/main/java/com/samavod/vod/MainActivity.kt:2652-2658`.
- الأثر: قد يرى المستخدم «الإصدار 3.0» في جزء من الواجهة رغم أن إعداد المشروع المراجع يحدد `versionName = 3.3`.
- الإصلاح المقترح: عدم تثبيت رقم الإصدار داخل الترجمة؛ استخدم قيمة `PackageInfo` نفسها في النص العربي والإنجليزي، أو حدّث المفتاح إذا كان الاستخدام مختلفاً.

## المخاطر والافتراضات غير المثبتة

### [Medium Risk] اتجاه حقول الإدخال العامة يعتمد على اتجاه الحاوية

- التصنيف: خطر يحتاج تحققاً، وليس عيباً مؤكداً من القراءة وحدها.
- الأدلة:
  - `app/src/main/java/com/samavod/vod/UiKit.kt:20-21` يضبط نمط `EditText` والحشو فقط، ولا يضبط `layoutDirection` أو `textDirection` أو محاذاة الإدخال.
  - حقول البحث والنماذج في `MainActivity.kt:351`, `784`, `1260`, `1837`, `1959`, `2227`, `2379`, `2451`, و`2568` تستدعي `UiKit.styleInput` من دون إعداد اتجاه خاص.
  - `HelpCenterDialog.kt:72-83` يطبق إعداداً صريحاً للاتجاه والمحاذاة لحقل البحث، ما يدل على أن الاعتماد على الوراثة وحده قد لا يكون ثابتاً في كل سياق.
- سبب عدم تصنيفه كعيب مؤكد: جذر الصفحة يطبق RTL/LTR في `MainActivity.kt:73,106`، وقد يحل Android الاتجاه تلقائياً في بعض الحالات.
- التحقق المقترح: اختبار Robolectric لكل حقل بحث/نموذج في `ar` و`en` مع `qualifiers = "en"` و`qualifiers = "ar"`، ثم اختبار بصري/وصول على جهاز حقيقي.

### [Low Risk] النصوص موزعة بين `Tr` ونصوص مضمّنة وموارد Android

- التصنيف: خطر صيانة وتغطية.
- الأدلة: `app/src/main/res/values/strings.xml:1` و`app/src/main/res/values-en/strings.xml:1` يحتويان عملياً على `app_name` فقط، بينما معظم النصوص في `Tr.kt` و`MainActivity.kt` و`HelpCenterDialog.kt` و`SideDrawer.kt`.
- الأثر المحتمل: يصعب اكتشاف النصوص الإنجليزية المتبقية آلياً، وقد تظهر ترجمة ناقصة عند إضافة شاشة أو حالة جديدة.
- الإجراء المقترح: لا يلزم نقل شامل ضمن هذا التدقيق. يفضل توحيد النصوص الجديدة في مصدر ترجمة واحد، وإضافة فحص أو اختبار يمنع النصوص المرئية غير المترجمة في المسارات العربية.

### [Low Risk] اتجاه الرموز الزخرفية لا يخضع دائماً لقواعد اتجاه واضحة

- التصنيف: خطر يحتاج تحققاً.
- الدليل: `SideDrawer.kt:37` يعرض `▶  SAMAVOD`، و`SideDrawer.kt:56` يعرض `⌄` في عنوان المجموعة لكلا اللغتين. بعض الرموز زخرفية وليست أسهماً وظيفية، لذلك لا يثبت هذا وحده خطأً بصرياً.
- الإجراء المقترح: تحديد الرموز الوظيفية في اختبار UI، والتأكد من أن سهم الرجوع أو التقدم يعكس المعنى في العربية. Help Center يطبق حالياً `→` للعربية و`←` للإنجليزية في `HelpCenterDialog.kt:212-218`.

## ما تم التحقق منه إيجابياً

- `LanguageManager.current` و`rtl` يقرآن اللغة المحفوظة من `SettingsRepository` في `LanguageManager.kt:7-16`.
- `LanguageManager.localized` يحدد `Locale` و`layoutDirection` معاً في `LanguageManager.kt:10-14`.
- `MainActivity.attachBaseContext` يطبق السياق المحلي قبل إنشاء الواجهة في `MainActivity.kt:51`.
- تبديل اللغة في صفحة الإعدادات يحفظ `ar` أو `en` ثم يعيد إنشاء النشاط في `MainActivity.kt:2573-2576`.
- جذر التطبيق والـbody والـfooter والصفحات القابلة للتمرير تضبط اتجاهها في `MainActivity.kt:73,81,106`.
- `SideDrawer` يضبط اتجاه `ScrollView` والمحتوى ويستخدم `SideDrawerNavigation.groups(LanguageManager.rtl(...))` في `SideDrawer.kt:18-61`.
- `HelpCenterDialog` يطبق اتجاه الحاويات، النافذة، حقل البحث، ومحاذاة الإدخال صراحةً، ويملك أوصاف وصول للزر الخلفي/الإغلاق في `HelpCenterDialog.kt:44-59,116-129,168-202`.
- إعدادات اللغة وحجم النص والمظهر تبقى محفوظة عبر `SharedPreferences`، وتوجد تغطية لدورة إعادة الإنشاء في `SettingsActivityLifecycleTest.kt:30-56`.

## مصفوفة تغطية الشاشات والحالات واللغات

الحالة `مفحوصة آلياً` تعني أن اختباراً موجوداً في المستودع وفُحص مصدره، لا أنني شغّلته بنجاح في هذه البيئة.

| الشاشة/المسار | العربية | الإنجليزية | RTL/LTR | الحالات التي جرى فحصها من الكود | الاختبارات الموجودة | الفجوة أو الملاحظة |
|---|---|---|---|---|---|---|
| Dashboard / Home | نصوص شرطية موجودة | نصوص شرطية موجودة | الجذر يحدد الاتجاه | اتصال، اتصال جارٍ، غير متصل، بيانات جزئية، العمليات | لا يوجد اختبار UI شامل للوحة | يلزم اختبار العرض والتنقل والأحجام؛ الجهاز غير مختبر |
| File Manager / Search | تلميحات عربية في المسار الرئيسي | تلميحات إنجليزية | `scroll` وcontent direction | تحميل، بحث، فرز، صفحة، خطأ، بيانات قديمة | اختبارات منطقية للفرز/pagination، لا UI شامل | اتجاه حقول البحث العامة خطر غير مثبت |
| Library / local scan | `Tr` ونصوص شرطية | `Tr` ونصوص شرطية | الصفحة تضبط الاتجاه | تحميل، تقدم، إيقاف مؤقت، إلغاء، فارغ | اختبارات منطقية؛ لا UI شامل | لم يثبت RTL للأزرار على جهاز |
| Favorites / Recent | توجد عبارات عربية واختبار hints | توجد عبارات إنجليزية واختبار hints | الجذر مختبر | بحث، فارغ، إزالة، مسار غير متاح، تأكيد | `FavoritesRecentUiTest` يغطي الحالات وRTL/LTR | لا اختبار كامل لتكبير الخط وإمكانية الوصول |
| Operations | نصوص شرطية في `OperationsCenter` | نصوص شرطية | اتجاه الحاويات موجود | Waiting/Running/Paused/Failed/Cancelled وRetry | اختبارات lifecycle منطقية | لا اختبار UI/إشعارات/اتجاه على جهاز |
| Duplicates / Cleanup | نصوص موزعة | نصوص موزعة | الصفحة العامة | نتائج فارغة، تحديد، حذف وتأكيد | اختبارات policy | لا اختبار UI للحوارات والحذف |
| Compare accounts | نصوص شرطية بحسب `ar` | نصوص شرطية | الصفحة العامة | تحميل، حسابات غير جاهزة، فشل الاتصال | اختبارات builder/policy | لا اختبار UI للحالات واللغتين |
| Automation / Rules | نصوص شرطية جزئياً | نصوص شرطية جزئياً | الصفحة العامة | نماذج وقواعد وpreview | اختبارات المحرك | حقول النماذج المختلطة تحتاج جرداً أوسع |
| Movies / Series | عناوين/حالات منطقية | عناوين/حالات منطقية | الصفحة العامة | فارغ، بحث، فرز، تصنيف | اختبارات scanner/presentation | لا اختبار UI للبطاقات والوسائط |
| Analytics | نصوص شرطية في الفلاتر والحالات | نصوص شرطية | الصفحة العامة | تحميل، فارغ، فلاتر، بيانات جزئية | اختبارات builder وRobolectric موضعية | لا اختبار UI شامل للرسوم/التكبير |
| Offline Index | تلميح عربي واضح | تلميح إنجليزي واضح | الصفحة العامة | فارغ، نتائج، بحث عربي | اختبارات البحث والعزل | لا اختبار اتجاه الإدخال العام |
| Scan / Backup | `Tr` ونصوص شرطية | `Tr` ونصوص شرطية | الصفحة العامة | اختيار مجلد، تقدم، فشل، استعادة | اختبارات DB/backup | SAF والجهاز غير مختبرين |
| Sources / Accounts | نصوص شرطية؛ URL والمسارات لاتينية بطبيعتها | نصوص شرطية | الصفحة العامة | فارغ، حفظ، اتصال، خطأ، حساب محفوظ | اختبارات الحساب/الأمان، لا UI شامل | لا اختبار محاذاة URL/token والأسماء المختلطة |
| Activity / Logs | **غير مكتمل: `entries`, `Copied`, فلاتر إنجليزية** | موجود | الصفحة العامة | فارغ، بحث، فلاتر، نسخ، تصدير، مسح | `LogEntryFilter` فقط؛ لا اختبار UI للشاشة | نتيجة مؤكدة Medium أعلاه |
| Settings | معظم النصوص شرطية | معظم النصوص شرطية | إعادة الإنشاء مختبرة جزئياً | اللغة، المظهر، حجم النص/الأيقونة، cache، الحسابات | `SettingsActivityLifecycleTest` وpolicy/repository | لا اختبار UI شامل لجميع الأقسام |
| Help Center dialog | محتوى وأزرار وحقل بحث عربية | محتوى وأزرار وحقل بحث إنجليزية | **مختبر Robolectric** | فهرس، بحث فارغ، موضوع، related، رجوع، نافذة صغيرة | `HelpCenterDialogTest` وnavigation/catalog | الجهاز وTalkBack غير مختبرين |
| Side Drawer | المجموعات والعناصر مترجمة | المجموعات والعناصر مترجمة | **مختبر Robolectric** | فتح، اتجاه، عدادات، تحديد | `SideDrawerLayoutDirectionTest` وnavigation | زر الإغلاق بلا وصف وصول |

## الاختبارات

### ما تم اختباره (Tested)

- فحص ساكن لمسارات اللغة والاتجاه والموارد والاختبارات، مع ربط النتائج بالأسطر أعلاه.
- فحص مصدر الاختبارات التالية: `LanguageManagerTest`, `SideDrawerLayoutDirectionTest`, `FavoritesRecentUiTest`, `HelpCenterDialogTest`, `SettingsActivityLifecycleTest`.
- لم أشغّل اختبار هاتف أو خادم OpenList حي.

### محظور (Blocked)

حاولت تشغيل:

```text
./gradlew testDebugUnitTest --tests 'com.samavod.vod.LanguageManagerTest' --tests 'com.samavod.vod.SideDrawerLayoutDirectionTest' --tests 'com.samavod.vod.FavoritesRecentUiTest' --tests 'com.samavod.vod.HelpCenterDialogTest' --tests 'com.samavod.vod.SettingsActivityLifecycleTest'
```

توقف الأمر قبل بدء الاختبارات بالخطأ `./gradlew: No such file or directory`، ولم يوجد Gradle نظامي في البيئة. لذلك لا أسجل نجاحاً أو فشلاً لاختبارات JVM/Robolectric.

### لم يُختبر (Not Tested)

- Android Instrumentation/UI على جهاز أو محاكي.
- TalkBack أو قارئ شاشة فعلي.
- التحقق البصري للشاشات الصغيرة، landscape، font scale، high contrast، والثيم الفاتح/الداكن في اللغتين.
- تبديل اللغة أثناء وجود حوار أو شاشة فرعية مفتوحة دون إعادة فتح التطبيق.
- حقول الإدخال العامة بعد إدخال نص عربي/لاتيني مختلط.
- اتصال OpenList حي أو مسارات الملفات الحقيقية.

### مؤجّل (Deferred)

- اختبار RTL/LTR على هاتف Android حقيقي، وفحص الأسهم واللمس والوصول، مؤجل إلى QA الميداني في Prompt 17 حسب حالة المشروع.
- لا أعتبر غياب اختبار UI وحده عيباً مؤكداً؛ الملاحظات المؤكدة أعلاه مرتبطة بنصوص أو أوصاف وصول ظاهرة في الكود.

## المخاطر والفجوات المفتوحة

1. يجب تحديد قائمة رسمية لجميع النصوص المرئية قبل إضافة شاشات جديدة، لأن النصوص موزعة بين `Tr` والنصوص المضمّنة وموارد Android.
2. يجب إضافة اختبار عربي/إنجليزي لسجل النشاط وإعادة التسمية الجماعية قبل اعتبار تغطية KH-002 مكتملة.
3. يجب إضافة اختبار وصول لعناصر القائمة، حالة الاتصال، إغلاق القائمة الجانبية، وأزرار الرموز.
4. يجب التحقق من حقول URL والمسار واسم الملف في حالات النص المختلط؛ لا يكفي اختبار اتجاه الجذر.
5. لا يوجد في هذا التقرير ادعاء بنجاح اختبار جهاز أو اختبار OpenList حي.

## الملفات والأسطر التي فُحصت

- `app/src/main/java/com/samavod/vod/MainActivity.kt`
- `app/src/main/java/com/samavod/vod/LanguageManager.kt`
- `app/src/main/java/com/samavod/vod/Tr.kt`
- `app/src/main/java/com/samavod/vod/UiKit.kt`
- `app/src/main/java/com/samavod/vod/SideDrawer.kt`
- `app/src/main/java/com/samavod/vod/SideDrawerNavigation.kt`
- `app/src/main/java/com/samavod/vod/HelpCenterDialog.kt`
- `app/src/main/java/com/samavod/vod/SettingsRepository.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values-en/strings.xml`
- `app/src/test/java/com/samavod/vod/LanguageManagerTest.kt`
- `app/src/test/java/com/samavod/vod/SideDrawerLayoutDirectionTest.kt`
- `app/src/test/java/com/samavod/vod/FavoritesRecentUiTest.kt`
- `app/src/test/java/com/samavod/vod/HelpCenterDialogTest.kt`
- `app/src/test/java/com/samavod/vod/SettingsActivityLifecycleTest.kt`

## التسليم

- Related issue: [Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77)
- Branch: `ai/khaled/kh-002-rtl-localization-audit`
- Report path: `docs/ai-reports/khaled/KH-002-rtl-localization-audit.md`
- Draft PR: سيتم فتحه بعد self-review وcommit للتقرير فقط.
- Decision owner: Salem
- الحالة: `SUBMITTED` بعد رفع التقرير وPR؛ لا تعني قبول المهمة.
