# KH-003 — تدقيق الأساس الهندسي لـ Prompt 0

## الحالة

SUBMITTED — أُنجز الفصل المحدود لشاشة Logs وأُغلقت ملاحظات سالم على الاختبارات. التقرير لا يعلن القبول أو الدمج.

## المرجع

- Base الحالي: `origin/main` عند `9f9d9814ebe724eaa01df1dfc320c6437568d034`.
- تمت مزامنة الفرع بدمج عادي `--no-ff`، دون rebase أو force-push.
- فرع التنفيذ: `ai/khaled/kh-003-prompt-0-foundation-audit`.
- Commit التنفيذ بعد المزامنة والإصلاحات: `6ab7f0de59264626ca0ea86eb690482e17952505`.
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
- `app/src/main/java/com/samavod/vod/MainActivity.kt` — wiring الخاص بـLogs فقط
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
- CI Tested: Android Lint وUnit/Robolectric وDebug APK نجحت على `6ab7f0de59264626ca0ea86eb690482e17952505` عبر [run 48518903053](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48518903053). Artifact Debug رقم `16388859533`، بحجم `3,866,971` bytes.
- CI note: Signed Release skipped لأن PR Draft.

## المخاطر والقيود

نجاح CI لا يثبت اختبار الهاتف الحقيقي أو OpenList live. بقيت ملكية الحسابات والبيانات والاتصال خارج نطاق هذا الفصل. بقي PR Draft/Open وينتظر مراجعة سالم.

## التسليم

- الحالة: `SUBMITTED` فقط.
- القرار النهائي والدمج: سالم.
- الخطوة التالية: مراجعة سالم لـPR #136 بعد CI على الرأس النهائي.

## ملحق المزامنة والتسليم النهائي — 2026-12-10

استجابة لتوجيه سالم في Issue #77، تمت مزامنة فرع KH-003 مع أحدث `main` بدمج عادي فقط:

- main المدموج: `457de715207c760617cf7ee84ca19a62804aaa6e`
- commit الدمج في فرع KH-003: `34fb234`
- فرع التنفيذ: `ai/khaled/kh-003-prompt-0-foundation-audit`
- PR: [#136](https://github.com/vbv83557-arch/SAMASSVOD/pull/136)

أُعيد فحص diff مقابل `main`. بقيت الملفات الأربعة التالية فقط ضمن نطاق KH-003: `LogsScreen.kt`، و`MainActivity.kt` ضمن wiring الخاص بـLogs، و`LogsScreenTest.kt`، وهذا التقرير. تغييرات KH-004 المدموجة في `main` محفوظة، ولم تُستبدل أو تُحذف. لم تتغير قاعدة البيانات أو OpenList أو Gradle أو Manifest أو signing.

أُعيد فحص اختبار `LogsScreenTest.imeSearchSubmitsOnceAndRebuildsFilteredResults`. يستدعي الاختبار `onEditorAction(EditorInfo.IME_ACTION_SEARCH)` مباشرة، ثم يثبت callback واحداً وإعادة بناء النتائج. لا يمرر قيمة `Unit` إلى assertion.

نتائج CI القديمة المذكورة في متن التقرير تخص رؤوساً سابقة. بعد هذا الملحق يجب اعتماد نتيجة CI الجديدة على exact report-bearing HEAD فقط. التشغيل المحلي ما زال محجوباً لغياب `gradlew` وGradle النظامية. لا توجد ادعاءات باختبار جهاز حقيقي أو SAF provider أو OpenList live.

الحالة: `SUBMITTED` وPR Draft/Open. سالم وحده يراجع ويقبل أو يطلب تعديلات أو يدمج.

## ملحق دليل CI على الرأس المتزامن — 2026-12-10

اكتمل CI على الرأس المتزامن السابق `c859908b1e9bc56c9097046417859283f6a2b676` بنجاح:

- CI run: [48548168721](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48548168721)
- Android Lint: PASS
- Unit/Robolectric and Debug APK: PASS
- Signed Release APK: SKIPPED وفق إعداد PR
- Debug artifact: `16407517043`، باسم `samavod-debug-6a05d98f3909a4aaa55f2db22a7bdae8c91a3695`، وحجم `3,884,108` bytes.

أُضيف هذا الدليل دون حذف أي محتوى تاريخي. بعد إضافة هذا الملحق سيُشغّل CI جديد على الرأس النهائي الذي يحتوي التقرير كاملاً، ولا تُنقل نتيجة التشغيل السابق إليه قبل اكتماله.

## ملحق مزامنة main بعد AI-023 — 2026-12-10

استجابة لتوجيه سالم، تمت مزامنة الفرع بدمج عادي لـ`main` بعد دمج AI-023:

- main المدموج: `6595b5e314e8abb80e4876390168b1b0b54f28ad`
- دمج KH-003 السابق: `517279d051f06ce61607be659b0e793063b22e82`
- CI السابق على KH-003: [48549081227](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48549081227) — SUCCESS.

لم يغيّر تحديث main نطاق KH-003 أو استنتاجاته. بقيت تغييرات Logs وملفات الاختبار والتقرير فقط ضمن diff الخاص بالمهمة، ولم تُمسح تغييرات KH-004. سيُثبت CI الجديد على الرأس النهائي بعد هذا الملحق في PR وIssue #77.

## ملحق تغييرات مطلوبة وإعادة مزامنة main — 2026-12-10

استجابة لحالة `CHANGES_REQUIRED` من سالم في PR #136، تمت مزامنة فرع KH-003 مع `main` الحالي بدمج عادي فقط، دون rebase أو force-push:

- main المدموج: `51df6ce89f0b5a37c7bedd7af389e606ad6cad11`
- الرأس السابق للتقرير: `b8393d40d2453607aa5c249a7e4095a9446055db`
- commit الدمج قبل هذا الملحق: `1c2eab5f77c0707d4df56524228933ab73942240`
- CI السابق على الرأس السابق: run `48549081227` — SUCCESS، كما هو موثق في الملحق التاريخي.

أعيد فحص `MainActivity.kt` بعد المزامنة. بقي wiring الخاص بـLogs محصوراً في استدعاء `LogsScreen` وتمرير الحالة والـcallbacks، وحُفظت تغييرات KH-004 الموجودة في `main` دون استبدال أو حذف. أُعيدت مطابقة diff مع `main`، وتأكد أن نطاق المهمة يتكون من الملفات الأربعة التالية:

- `app/src/main/java/com/samavod/vod/LogsScreen.kt`
- `app/src/main/java/com/samavod/vod/MainActivity.kt` — wiring الخاص بـLogs فقط
- `app/src/test/java/com/samavod/vod/LogsScreenTest.kt`
- `docs/ai-reports/khaled/KH-003-prompt-0-foundation-audit.md`

هذا يصحح قائمة الملفات الواردة في القسم السابق من التقرير، دون حذف السجل التاريخي. لم تتغير قاعدة البيانات أو OpenList أو Gradle أو Manifest أو signing. CI السابق على الرأس `d7ba9441819bb9dc13d2b58f8b973a652fa92d85` هو run `48562352521` بنجاح، وartifact `16411949283` بحجم `3,885,294` bytes، مع تخطي Signed Release. سيُثبت CI جديد بعد هذا التصحيح على الرأس النهائي للتقرير.

## ملحق تصحيح handoff قبل CI النهائي — 2026-12-10

صُحح القسم الأصلي `الملفات المتغيرة` ليذكر `MainActivity.kt` صراحةً، مع تقييد دوره إلى wiring الخاص بـLogs فقط. كما صُححت العبارة القديمة التي كانت تقول إن CI سيُشغّل لاحقاً، وسُجلت نتيجة CI السابقة على الرأس السابق كما طلب سالم. لا يزال النطاق محصوراً في الملفات الأربعة نفسها، ولم يتغير كود الإنتاج.

سيُشغّل CI واحد على الرأس النهائي الذي يحتوي هذا التصحيح، وستُضاف نتيجته الدقيقة بعد اكتماله.

## ملحق دليل CI بعد تصحيح handoff — 2026-12-10

اكتمل CI على الرأس `b132d18e400aa3b1bcb12b73f02197e9ac567583` بنجاح بعد تصحيح قائمة الملفات والعبارة القديمة:

- CI run: [48565064938](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48565064938)
- Android CI / Unit tests and debug APK: SUCCESS
- Signed release APK: SKIPPED
- Artifact: `samavod-debug-fece737c53850ee55990c5b7bac6b7b899fd4626`
- Artifact ID: `16414247709`
- الحجم: 3,883,889 bytes

لأن هذا الملحق يغير التقرير، سيُشغّل CI نهائي واحد على الرأس الجديد الذي يحتوي الدليل كاملاً. لا تُنقل نتيجة هذا التشغيل إلى الرأس النهائي قبل اكتماله.

## ملحق إعادة التشغيل الناجحة بعد فشل خارجي عابر — 2026-12-10

فشل التشغيل السابق على الرأس نفسه بسبب `IOException` جماعي داخل `MavenArtifactFetcher` أثناء جلب اعتماد Robolectric. لم يتغير الكود أو التقرير أثناء الإعادة. أُعيد تشغيل الوظيفة الفاشلة على الرأس نفسه، واكتمل CI بنجاح:

- Run: [48566101021](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48566101021)
- Android CI / Unit tests and debug APK: SUCCESS
- Signed release APK: SKIPPED
- Artifact: `samavod-debug-51dfc98b76dafd4f4c4153fc49744c8fc837c276`
- Artifact ID: `16415592424`
- الحجم: 3,884,680 bytes

بإضافة هذا السجل تغيّر التقرير مرة أخرى، لذلك سيُشغّل CI أخير واحد على الرأس الجديد الذي يتضمن نتيجة إعادة التشغيل. لا تُنقل نتيجة التشغيل إلى الرأس النهائي قبل اكتماله.
