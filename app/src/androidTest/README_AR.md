# هيكل تغطية Instrumentation/UI — بند 15 (HANA-106)

**الحالة: `NOT_RUN`** — أُنشئ هذا الهيكل في الدفعة 11، المهمة 106، دون جهاز أو محاكي متاح. لم تُشغَّل أي اختبارات Instrumentation فعليًا، ولا يُدّعى نجاحها. التشغيل الحي جزء من QA الجهاز في Prompt 17.

## ما أُضيف

- `testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"` في `app/build.gradle.kts`.
- تبعيات `androidTestImplementation` فقط (لا تدخل APK الإنتاج): `androidx.test.ext:junit:1.2.1`، `androidx.test:core:1.6.1`، `androidx.test:runner:1.6.2`. لا Espresso بعد؛ تُضاف عند أول اختبار تفاعل واجهة يحتاجها.
- `MainActivityLaunchInstrumentationTest`: إقلاع MainActivity إلى RESUMED مع decor view ظاهرة، والبقاء بعد `recreate()`. لا يعتمد على حساب أو شبكة أو لغة واجهة.
- `AppManifestInstrumentationTest`: حزمة التثبيت وكلاس `SamavodApp`، والمكونات المصدّرة (MainActivity مصدّرة، RemoteScanService غير مصدّرة، ScheduledBackupService مصدّرة بإذن BIND_JOB_SERVICE)، والأذونات الستة بالضبط.
- حارس بنيوي في اختبارات الوحدة (`InstrumentationCoverageStructureTest`) يتحقق في CI من بقاء الـrunner والتبعيات وملفات androidTest وحالة NOT_RUN هذه، دون ادعاء تشغيل حي.

## التشغيل لاحقًا (عند توفر جهاز/محاكي)

```text
./gradlew connectedDebugAndroidTest
```

أو اختبار واحد: `./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.samavod.vod.MainActivityLaunchInstrumentationTest`

قبل التشغيل: تثبيت نظيف دون حساب مسجل (اختبار الإقلاع يفترض حالة أول تشغيل)، ومراجعة أذونات الإشعارات على API 33+ يدويًا إن ظهر طلب إذن.

## خريطة التغطية: ما هو مغطى أصلًا وما يحتاج جهازًا

| المسار الحرج | تغطية حالية (Robolectric/Unit) | يحتاج جهازًا (NOT_RUN) |
|---|---|---|
| إقلاع Dashboard وحالاته | DashboardMoreUiTest وغيره | إقلاع فعلي + recreate (أُضيف هنا) |
| تنقل الدرج والأقسام | SideDrawerNavigationTest، MoreHubProductionIntegrationTest | لمس فعلي وBack على الجهاز |
| مدير الملفات | FileManagerUiRendererTest واختبارات العرض | SAF picker حي، رفع/تنزيل فعلي |
| الإعدادات واللغة RTL | SettingsActivityLifecycleTest، LanguageManagerTest | تبديل لغة على جهاز واتجاه فعلي |
| المفضلة والأخيرة | FavoritesRecentUiTest | — |
| مركز المساعدة | HelpCenterDialogTest | حوار فعلي على شاشات صغيرة |
| مسح FGS وإشعاره | RemoteScanServiceLifecycleTest واختبارات الحصة | إشعار FGS فعلي وقتل عملية |
| النسخ المجدول | ScheduledBackupServiceTest واختبارات القيود | JobScheduler فعلي وإعادة إقلاع |
| المانيفست والأذونات | اختبارات ثابتة متعددة | الحزمة المثبتة فعليًا (أُضيف هنا) |

## حالات مقترحة لاحقة بالترتيب

1. تنقل الدرج باللمس بين الأقسام الرئيسية والعودة بـBack.
2. تبديل اللغة عربي/إنجليزي والتحقق من الاتجاه على الجهاز.
3. طلب إذن الإشعارات API 33+ وقبول/رفض.
4. إشعار FGS أثناء مسح تجريبي وإلغاؤه من الإشعار.
5. SAF: اختيار مجلد تنزيل فعلي وحفظ إذن URI بعد إعادة الإقلاع.

كل حالة تبقى `NOT_RUN` حتى تُنفذ على جهاز أو محاكي وتُوثق نتيجتها بالأدلة.
