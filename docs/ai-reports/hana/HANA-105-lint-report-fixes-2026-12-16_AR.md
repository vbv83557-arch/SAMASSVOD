# HANA-105 — تقرير Lint حديث وإصلاحات صغيرة خارج MainActivity (بند 14)

**التكليف:** ماهر، القناة 77، تعليق 7783444919 (الدفعة 11، المهمة 105).
**الفرع:** `ai/hana/lint-report-fixes` فوق `main` ‏`dada2c1b45f79f10bdbb1ba0f8d3953813e6e821`.
**الحالة:** SUBMITTED لمراجعة ماهر؛ لا دمج ولا اعتماد من هنا، ولا مساس بـ`MainActivity` ولا workflows.

## أدلة التقرير الحديث

- تقرير Lint الفعلي من CI: تشغيل Android CI ‏`49886056983` على `main` ‏`4adc73d7c6c1e45f385487e1768e99781c3b19db`، artifact ‏`17040822573` ‏(`samavod-debug-4adc73d7…`)، ملف `reports/lint-results-debug.txt` و`.xml` داخله.
- النتيجة: **0 errors, 115 warnings**. خطوة `Run Android Lint` ناجحة في ذلك التشغيل.
- الفرق بين `4adc73d7` وأساس هذا الفرع `dada2c1b` هو دمج #308 فقط (`FgsQuotaCounter.kt` واختباره)، فلا تغيير متوقع في أعداد Lint بينهما؛ الحكم النهائي لعدد ما بعد الإصلاح هو CI على رأس هذا الفرع الدقيق.
- مقارنة تاريخية: خط أساس AI-013 كان 90 تحذيرًا ثم 82 بعد إصلاحيه؛ النمو إلى 115 مصدره أساسًا `UseKtx` ‏(48 ← 75) مع نمو الكود، لا أخطاء جديدة.

| Lint issue | العدد | التصرف في هذه المهمة |
|---|---:|---|
| UseKtx | 75 | مؤجل: 43 `SharedPreferences.edit` و20 `SQLiteDatabase.transaction` تحتاج مراجعة حدود معاملات ودلالات commit/apply، و7 `String.toUri` و4 `Int.toDrawable` و1 `ViewGroup.isNotEmpty` ميكانيكية لاحقة |
| RtlHardcoded | 10 | 6 في MainActivity (تقرير لماهر أدناه)، و4 في `HelpCenterDialog.kt:82` مقصودة (أدناه) |
| UnusedResources | 8 | **أُصلحت**: حذفت 7 ألوان غير مستعملة و`cairo_font` |
| SetTextI18n | 7 | كلها في MainActivity — تقرير لماهر |
| ObsoleteSdkInt | 6 | **أُصلحت 4** خارج MainActivity؛ بقي 2 (أدناه) |
| ApplySharedPref | 3 | مقصودة: `commit()` في `RemoteScanService.kt:48/67/75` لبقاء جلسة FGS عند قتل العملية |
| OldTargetApi | 1 | `app/build.gradle.kts:22` ‏targetSdk 36؛ قرار ترقية لماهر |
| UnusedAttribute | 1 | `enableOnBackInvokedCallback` ‏(API 33+) في المانيفست؛ إبقاؤه يخدم API 33+ |
| AppBundleLocaleChanges | 1 | `LanguageManager.kt:12`؛ مرتبط بسياسة حزم اللغة، قرار لماهر |
| GradleDependency | 1 | `core-ktx` ‏1.19.1 و1.20.0 متاح؛ ترقية منفصلة بقرار ماهر |
| DiscouragedApi | 1 | MainActivity:76 — تقرير لماهر |
| ViewConstructor | 1 | `DirectionLockedLinearLayout` خاصة وتُبنى برمجيًا باتجاه مطلوب؛ لا حاجة لمنشئ أدوات |

أكبر الملفات: MainActivity ‏25، `SettingsRepository.kt` ‏25، `ScanDatabase.kt` ‏20، `RemoteScanService.kt` ‏10.

## الإصلاحات المنفذة (خارج MainActivity فقط)

1. **ObsoleteSdkInt ×4** ‏(minSdk=26 فحراس `SDK_INT>=26` فروع ميتة):
   - `OperationNotifications.kt`: إنشاء قناة الإشعارات مباشرة.
   - `RemoteScanService.kt`: `ensureChannel()` مباشرة، و`start()` دائمًا `startForegroundService`، و`control()` بشرط الإجراء فقط (RECOVER/RESUME عبر FGS، وPAUSE/CANCEL عادي كما كان)، وحذف import ‏`Build` غير المستعمل.
2. **UnusedResources ×8**: حذف الألوان السبعة غير المستعملة من `colors.xml` ‏(بقي `brand` المستعمل في `themes.xml`) وحذف `values/cairo.xml` ‏(`cairo_font`). تُحقق قبل الحذف: لا مرجع في `app/src` لأي منها، والانعكاس الوحيد في الكود هو `getIdentifier("alertTitle","id","android")` في MainActivity ولا يمس موارد التطبيق.
3. اختبار حارس جديد `LintCleanupGuardTest` يقرأ الملفات المشحونة ويمنع عودة حراس SDK 26 الميتة أو الألوان المحذوفة، ويؤكد بقاء قنوات الإشعارات و`startForegroundService` ولون `brand`.

المتوقع بعد الإصلاح: 115 − 12 = **103 تحذيرات**، بانتظار تأكيد CI على الرأس الدقيق؛ Kotlin/Lint محليًا NOT_RUN (لا JDK محليًا).

## ما يمس MainActivity — تقرير لماهر دون تنفيذ

25 تحذيرًا في MainActivity وحده: UseKtx ‏10، SetTextI18n ‏7 ‏(أسطر 94 و1223 و1225 و1845×3 و2547)، RtlHardcoded ‏6 ‏(73×4 و110×2: `Gravity.RIGHT/LEFT` مشروطة باللغة)، DiscouragedApi ‏1 ‏(76: انعكاس `alertTitle`)، ObsoleteSdkInt ‏1 ‏(2813: حارس `SDK_INT>=33` زائد). أي إصلاح لها يبقى لماهر أو بتكليف صريح يمس الملف.

## ملاحظات مقصودة لا تُصلح

- `HelpCenterDialog.kt:82` ‏RtlHardcoded ×4: الجاذبية الفيزيكية RIGHT/LEFT مشروطة بالعربية مقصودة وموثقة في الكود (EditText قد يحتفظ باتجاه LTR موروث تحت Robolectric/AlertDialog)، واختبار `HelpCenterDialogTest` يؤكدها؛ تحويلها إلى START/END قد يكسر محاذاة العربية.
- `mipmap-anydpi-v26` ‏ObsoleteSdkInt: نقل الأيقونة التكيفية إلى `mipmap-anydpi` ممكن لأن minSdk=26، لكنه تغيير مسار مورد لم يُنفذ هنا إبقاءً للنطاق صغيرًا؛ مرشح لمهمة لاحقة.
