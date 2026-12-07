# AI-006 — تقرير تأسيس Android Instrumentation Smoke Test

- **رقم المهمة:** AI-006
- **التكليف:** P0 / المرحلة الأولى — تأسيس اختبار Android Instrumentation
- **المنفذ:** علي
- **المراجع:** سالم
- **الحالة:** `SUBMITTED`
- **حالة التحقق:** `IMPLEMENTED_UNVERIFIED` — انتظار CI على رأس PR النهائي
- **الفرع:** `ai/ali/p0-instrumentation-smoke`
- **Base main:** `66889b2deef652128bfe326e567bee42e2ffbc18`
- **PR:** سيُضاف رابطه بعد فتح طلب السحب

## 1. ما فُحص قبل التنفيذ؟

- تم جلب آخر `main` مباشرة من GitHub؛ SHA المرجعي هو `66889b2deef652128bfe326e567bee42e2ffbc18`.
- تم التأكد أن PR #80 الخاص بـ Prompt 16 أصبح OPEN وغير Draft وغير مدمج، وأن CI على رأسه `8c3d08aa76ac2f0a14310d9a1c9d014f7ebedac7` نجح في Android Lint وUnit Tests وبناء Debug APK ورفع التقارير.
- تمت مراجعة تعليمات `AGENTS.md` و`docs/AI_AGENT_START_HERE_AR.md` و`docs/AI_WORK_ASSIGNMENTS.md` ومواصفات المشروع وسجل المشاكل.
- تمت مراجعة `app/build.gradle.kts` وManifest و`.github/workflows/android-ci.yml` وتهيئة MainActivity.
- تبين أن التطبيق يطلق `MainActivity` عبر LAUNCHER، وأن واجهة Dashboard تعرض `SAMAVOD` مع عنوان `Dashboard` أو `لوحة التحكم`. لا يوجد حساب افتراضي أو بيانات مطلوبة لعرض الإطار الأساسي؛ عند عدم وجود حساب محفوظ لا ينفذ MainActivity اتصال OpenList.
- لم يكن هناك `app/src/androidTest` أو AndroidJUnitRunner أو مهمة Emulator في CI.

## 2. ما نُفذ؟

1. ضبط `testInstrumentationRunner` إلى `androidx.test.runner.AndroidJUnitRunner`.
2. إضافة AndroidX Test Core وRunner وExt JUnit وEspresso كاعتماديات `androidTestImplementation` فقط؛ لم تتغير اعتماديات الإنتاج أو Unit Tests.
3. إنشاء `DashboardSmokeTest` باستخدام AndroidJUnit4 وActivityScenario وEspresso. يطلق الاختبار MainActivity على Emulator ويتحقق من ظهور اسم التطبيق وعنوان Dashboard، ويقبل العنوان العربي أو الإنجليزي.
4. الاختبار لا ينشئ حساب OpenList ولا يطلب اتصالاً بالشبكة أو بيانات مستخدم.
5. إضافة Job مستقلة في GitHub Actions باسم Android instrumentation smoke test، تشغل Android Emulator (API 35 / Google APIs / x86_64) ثم `gradle connectedDebugAndroidTest`.
6. إضافة رفع تقارير Instrumentation دائماً، حتى عند فشل الاختبار. بقيت Jobs الحالية لـ Lint وUnit Tests وDebug APK وSigned Release دون تغيير في مهامها.

## 3. الملفات المتأثرة

- `app/build.gradle.kts` — AndroidJUnitRunner واعتماديات الاختبار.
- `app/src/androidTest/java/com/samavod/vod/DashboardSmokeTest.kt` — اختبار Smoke فعلي على Android.
- `.github/workflows/android-ci.yml` — Job Emulator وتقارير Instrumentation.
- `docs/ai-reports/ali/AI-006-report.md` — هذا التقرير.

## 4. الاختبارات والتحقق

- **Android Instrumentation:** تمت إضافة اختبار واحد؛ لم تثبت نتيجته بعد، وينتظر تشغيل CI على رأس PR.
- **Android Lint / Unit Tests / Debug APK:** ستعمل ضمن Job البناء الحالية في CI.
- **Gradle محلياً:** لم يتم تشغيله في هذه الجلسة؛ بيئة التنفيذ المتاحة لا توفر Android SDK/Emulator للمشروع.
- **جهاز حقيقي وOpenList حي:** لم يتم اختبارهما، وهما خارج نطاق التكليف.
- **التقارير:** مسارات Artifact المضافة هي `app/build/outputs/androidTest-results/connected/` و`app/build/reports/androidTests/connected/`.

## 5. المراجعة الذاتية والحدود

- الاختبار هو Android Instrumentation حقيقي، وليس Robolectric أو Unit Test.
- الاختبار يثبت فقط أن التطبيق يقلع وأن رأس Dashboard الأساسي ظاهر على Emulator؛ لا يغطي التنقل بين الصفحات أو حالة الاتصال أو العمليات.
- تجنب الاختبار الاعتماد على حساب/خادم خارجي؛ على Emulator نظيف لا توجد بيانات حساب محفوظة.
- لم يتم تعديل MainActivity أو Manifest أو قاعدة البيانات أو سلوك التطبيق.
- لم يتم تغيير `main` أو PR #80 أو دمج أي تغيير.

## 6. CI وPR

- **Commit:** سيُثبت بعد اكتمال commits التنفيذ والتقرير.
- **PR:** سيُثبت بعد فتح طلب السحب.
- **CI:** قيد الانتظار عند إعداد هذا التقرير؛ لا أسجل نتيجة نجاح قبل ظهورها على آخر head.
- **الحالة:** `SUBMITTED`، والقرار النهائي لسالم بعد فحص diff والاختبارات وCI.

## 7. الخطوة التالية

مراجعة سالم للـ diff ونتيجة Emulator CI. إذا ظهر فشل، أصلحه ضمن هذا النطاق على الفرع نفسه وأعيد التحقق على آخر head.
