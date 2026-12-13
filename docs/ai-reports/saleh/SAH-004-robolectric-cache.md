# SAH-004 — تثبيت جلب Robolectric artifacts في Android CI

- **المالك:** صالح (SAH)
- **الفرع:** `ai/saleh/ci-robolectric-cache`
- **الأساس:** `main` = `bcfbe7d6`
- **الملف الوحيد المتغيّر:** `.github/workflows/android-ci.yml`
- **الحالة:** SUBMITTED — لا قبول ولا دمج؛ سالم وحده يقرر.

## المشكلة المثبتة

تكرر فشل مهام PR ثلاث مرات (على #199 رأس `88c6cb86`، وعلى #200 رأس `96474246`، وعلى #178 رأس `ee38468d`) بنمط واحد:
- 177 من 467 اختباراً فاشلاً في `testDebugUnitTest`.
- السبب في كل StackTrace: `java.lang.AssertionError at MavenArtifactFetcher.java:129` متبوعاً بـ`ExecutionException → IOException`.
- على نفس الـSHA، تشغيل push نجح، وأُعيد تشغيل المهام الفاشلة فقط فنجحت.

## الإصلاح

1. **Cache لمسار `~/.m2/repository`** قبل تشغيل الاختبارات: هذا هو المسار الذي يخزّن فيه Robolectric جرار `android-all` التي ينزّلها وقت التشغيل عبر `MavenArtifactFetcher`. المفتاح يعتمد على ملفات Gradle وwrapper وversion catalog، مع `restore-keys` على مستوى نظام التشغيل.
2. **إعادة محاولة واحدة** لـ`testDebugUnitTest` إذا فشل التشغيل الأول، مع تحذير صريح في السجل يوضح أن السبب المعروف هو flake الشبكة. لا تُخفى الأعطال الحقيقية: أي فشل حقيقي سيفشل مرة أخرى في المحاولة الثانية ويُبقي المهمة حمراء.
3. لم يُغيَّر أي فحص آخر: scope guard، Lint، assembleDebug، رفع الـartifact، وsigned release job تبقى كما هي. لا تعديل على خطوة الأمن أو الإصدار.

## الـAction المستخدم

`actions/cache` مثبّت على SHA غير قابل للتغيّر: `0057852bfaa89a56745cba8c7296529d2fc39830` (وسم v4)، تماشياً مع سياسة تثبيت الـActions في المستودع.

## ما لم يُختبر

- لا JDK ولا Gradle في بيئة التنفيذ على الهاتف ⇒ لا بناء محلي ولا أدّعي نجاحاً.
- التحقق الوحيد المسموح: Android CI على هذا الفرع ونتیجه على الرأس نفسه.
- جهاز فعلي، SAF حي، OpenList حي، playback، install/upgrade/restore: NOT_RUN حتى Prompt 17.

---

## ملحق 1 — إغلاق finding سالم (CHANGES_REQUIRED: shell fallback يخفي الفشل)

- **التعليق المرجعي:** 7679413197 و7679433959 (`CHANGES_REQUIRED`) — «fallback في shell قد يخفي فشل Lint/assembleDebug».
- **التشخيص:** كان الأمر `gradle lintDebug testDebugUnitTest assembleDebug --continue --stacktrace || { gradle testDebugUnitTest ... }`. إذا فشل `lintDebug` أو `assembleDebug` فقط، يرجع الأمر الأول غير صفري، فتُنفَّذ إعادة محاولة **الاختبارات وحدها**؛ ولو نجحت لصارت الخطوة خضراء مع إخفاء فشل Lint/assembleDebug. الملاحظة صحيحة وظاهرة.
- **الإصلاح:** فُصلت المراحل إلى ثلاث خطوات مستقلة:
  1. `Run Android Lint` → `gradle lintDebug --stacktrace` (بلا retry).
  2. `Build debug APK` → `gradle assembleDebug --stacktrace` (بلا retry).
  3. `Run unit tests (Robolectric mirror)` → `gradle testDebugUnitTest` مع إعادة محاولة واحدة لمسار الاختبارات فقط.
- **الأثر على السلوك:** فشل Lint أو assembleDebug يُفشل خطوته مباشرة ولا يمكن أن يُبتلع بإعادة محاولة. فشل الاختبارات الحقيقي يبقى أحمر بعد المحاولة الثانية. أُزيل `--continue` من الاستدعاء المشترك لأن الدمج كان هو ما يسمح بالالتقاط الخاطئ؛ كل مرحلة تُبلّغ عن نتيجتها بنفسها.
- **لم يتغيّر:** cache المثبّت على SHA، وscope guard، ورفع الـartifacts، وsigned release job.
- **الحالة:** SUBMITTED — لا قبول ولا دمج مني؛ القرار لسالم.
- **NOT_RUN:** لا JDK/Gradle محلياً؛ التحقق عبر CI على exact final HEAD فقط. جهاز/SAF/OpenList حي/playback/install: NOT_RUN حتى Prompt 17.


---

## ملحق 2 — تضييق إعادة المحاولة إلى عطل MavenArtifactFetcher المحدد (2026-12-14)

- **Finding المرجعي:** تعليق سالم #7680996727 على PR #203.
- **المشكلة:** retry غير المشروط قد يخفي flaky assertion أو race إذا نجح التشغيل الثاني.
- **التغيير:** أصبح retry مشروطاً باجتماع العلامتين في سجل المحاولة الأولى:
  - `MavenArtifactFetcher.java:129`
  - `java.io.IOException`
- عند غياب أي من العلامتين، تنتهي خطوة Unit/Robolectric برمز فشل المحاولة الأولى دون إعادة تشغيل. عند تطابق التوقيع المعروف فقط، يسمح بمحاولة ثانية واحدة، ويظل فشلها fatal.
- بقي Android Lint و`assembleDebug` مستقلين وفشلهما fatal. لم يتغير cache أو scope guard أو artifact upload أو signed-release job.
- **Commit الإصلاح:** `58f1817783201aa53feba2f259565a84474b45a9`.
- **Exact workflow HEAD بعد التصحيح:** `58f1817783201aa53feba2f259565a84474b45a9`.
- **CI:** لم أتحقق بعد من اكتمال Android PR/Push وCodeQL على هذا الرأس؛ لا يُسجل PASS قبل ظهور النتائج.
- **مزامنة main:** الفرع ما زال يحتاج normal merge من main `668ec83928a0dcf7e522b9e0d98eae6942281d70` قبل بوابة الدمج النهائية؛ لم أجر rebase أو force-push.
- **الحالة:** SUBMITTED — بانتظار مراجعة exact diff وCI على الرأس المتزامن.
