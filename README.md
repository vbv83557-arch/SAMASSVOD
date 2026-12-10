# SAMAVOD

**سامافود — مدير مكتبة وملفات OpenList لأجهزة Android**

SAMAVOD تطبيق Android أصلي يساعدك على إدارة ملفاتك ومكتبتك الموجودة على خادم OpenList من الهاتف. يجمع تصفح الملفات والحسابات والبحث والعمليات الخلفية والفهرسة والنسخ الاحتياطي في واجهة عربية/إنجليزية.

> التطبيق يتعامل مع ملفات الخادم عبر OpenList؛ الفهرس المحلي يحفظ بيانات وصفية لتسهيل البحث والإحصاءات، ولا يعني أن محتوى ملفات الخادم أصبح مخزناً محلياً على الهاتف.

## المزايا

- **الحسابات والاتصال:** حفظ عدة حسابات OpenList وإعادة الاتصال بالحساب والمجلد السابقين.
- **مدير الملفات:** تصفح المجلدات والصفحات، البحث والفرز، التحديد المتعدد، إنشاء المجلدات، وإجراءات النسخ والنقل وإعادة التسمية والحذف والرفع والتنزيل.
- **عمليات منظمة:** مركز للعمليات يعرض الحالة والتقدم والسجل، مع طابور للمهام واستعادة مدعومة للأنواع التي لها بيانات استئناف آمنة.
- **الفهرسة والمسح:** فهرس محلي للبيانات الوصفية، ومراقبة عمليات المسح وسجلها وملخصاتها.
- **المكررات:** تجميع مرشحات التكرار للمراجعة مع توضيح أساس المطابقة؛ لا يحذف التطبيق المكررات تلقائياً.
- **النسخ الاحتياطي:** نسخ كامل وتزايدي مع التحقق من سلامة البيانات ودعم الاستعادة والرجوع عند فشلها.
- **المفضلة والحديث:** حفظ الحسابات والمجلدات والملفات المفضلة وسجل العناصر الحديثة.
- **التحليلات:** إحصاءات الملفات والمجلدات والأحجام وأنواع الوسائط.
- **التخصيص:** العربية والإنجليزية، واتجاه RTL/LTR، والمظهر الداكن/الفاتح وإعدادات العرض.

## التقنية والإصدار

| البند | القيمة |
|---|---|
| المنصة | Android أصلي |
| اللغة والواجهة | Kotlin + Android Views |
| Package / Application ID | `com.samavod.vod` |
| الإصدار الحالي | 3.3 (versionCode 8) |
| Minimum SDK | 26 |
| Compile / Target SDK | 36 / 36 |
| قاعدة البيانات | SQLite |

## مواصفات التطوير وخارطة الطريق

- **برومبتات SAMAVOD الاحترافية Native Android (0–17):** [المواصفات الكاملة وتعليمات التنفيذ والاختبارات](docs/SAMAVOD_NATIVE_ANDROID_PROMPTS_AR.md)
- **الخطة التنفيذية الحالية:** [docs/PROJECT_ROADMAP_AR.md](docs/PROJECT_ROADMAP_AR.md)
- **سجل حالة التنفيذ والتحقق:** [PROJECT_EXECUTION_STATUS.md](PROJECT_EXECUTION_STATUS.md)
- **خطة استخراج MainActivity:** [docs/MAINACTIVITY_EXTRACTION_ROADMAP_AR.md](docs/MAINACTIVITY_EXTRACTION_ROADMAP_AR.md)
- **قائمة فحص الجهاز بالعربية:** [docs/ANDROID_DEVICE_QA_CHECKLIST_AR.md](docs/ANDROID_DEVICE_QA_CHECKLIST_AR.md)
- **تقرير تدقيق البرومبت 0:** [docs/PROMPT_0_ENGINEERING_AUDIT_AR.md](docs/PROMPT_0_ENGINEERING_AUDIT_AR.md)
- **التوقيع وإصدار APK:** [docs/ANDROID_RELEASE_SIGNING.md](docs/ANDROID_RELEASE_SIGNING.md)

اكتمل البرومبت 0؛ راجع تقرير التدقيق قبل متابعة الأقسام. التفويض الحالي يسمح بالتنفيذ والدمج الآمن بعد نجاح بوابات الجودة دون طلب موافقة منفصلة. نجاح CI لا يُعد بديلاً عن اختبار التطبيق على جهاز فعلي أو الاتصال بخادم OpenList حي.

## الحصول على نسخة APK

تُبنى نسخ Debug والاختبارات تلقائياً عبر GitHub Actions، ويُبنى APK Release الموقّع عند تحديث فرع `main` أو تشغيل workflow يدوياً على `main`.

- [سجل عمليات البناء والتنزيل من GitHub Actions](https://github.com/vbv83557-arch/SAMASSVOD/actions)
- افتح أحدث تشغيل ناجح لفرع `main`، ثم قسم **Artifacts** لتنزيل `samavod-release-...`.

**تنبيه ترقية مهم:** النسخة القديمة المثبتة لدى المستخدم قد تكون موقّعة بشهادة مختلفة عن شهادة الإصدار الحالية؛ عند اختلاف التوقيع لن يقبل Android التحديث فوقها. لا تحذف النسخة القديمة قبل تصدير بيانات التطبيق والتحقق من النسخة الاحتياطية. رمز وصول OpenList لا يُضمّن في النسخة الاحتياطية لأسباب أمنية، وقد يلزم إدخاله مجدداً بعد الانتقال.

## البناء والاختبارات

يتطلب البناء JDK 21 وGradle 9.9.3 وAndroid SDK Platform 36 وBuild Tools 36.0.0.

```bash
gradle testDebugUnitTest assembleDebug --continue --stacktrace
```

ملف APK التجريبي الناتج:

```
app/build/outputs/apk/debug/app-debug.apk
```

تتم عملية Release الموقّع في CI باستخدام أسرار GitHub المحمية؛ لا تضع ملف keystore أو كلمات مروره في المستودع أو طلبات السحب.

## الأمان والبيانات

- لا تشارك رموز الوصول أو كلمات المرور أو أسرار التوقيع في Issues أو Pull Requests.
- اتصالات OpenList البعيدة يجب أن تستخدم HTTPS؛ السماح بالاتصال غير المشفر محدود بحالات loopback المحلية الموثقة.
- النسخ الاحتياطية لا تحتوي على رمز وصول OpenList.
- راجع التغييرات واختبرها قبل تشغيل عمليات حذف أو نقل جماعية على خادم حقيقي.

## المساهمة

اقرأ [مواصفات البرومبتات](docs/SAMAVOD_NATIVE_ANDROID_PROMPTS_AR.md) و[الخطة التنفيذية الحالية](docs/PROJECT_ROADMAP_AR.md) و[سجل حالة التنفيذ](PROJECT_EXECUTION_STATUS.md) قبل تعديل الكود. يجب أن يوضح كل Pull Request سبب التغيير، نطاقه، الاختبارات المنفذة، وأي تحقق يدوي لم يتم بعد.
## التوثيق التقني

أصبح فهرس جميع الوثائق في [docs/README.md](docs/README.md). ابدأ منه للوصول إلى:
- البنية المعمارية ومسؤوليات المكونات.
- مخطط SQLite والترحيلات.
- عقد OpenList API وسياسات النقل.
- الأمن والخصوصية ونموذج التهديد.
- استراتيجية الاختبار والتغطية.
- دليل التطوير والبناء واستكشاف الأخطاء.
- قائمة QA وتوقيع Release وسجل التغييرات.

يجب تحديث الوثيقة المتأثرة في نفس Pull Request الذي يغير الكود أو السلوك.

## الميزات التطويرية المستقبلية

- [مواصفات الميزات التطويرية المستقبلية](docs/FUTURE_PRODUCT_FEATURES_SPEC_AR.md): متطلبات المرحلة التالية للمكتبة الموحدة ومصادر المحتوى وتكامل TMDB والنسخ المحلي ومركز OpenList وDeveloper Mode وTest Center. هذه ميزات مخططة وليست جميعها منفذة في الإصدار الحالي.

## تحديث سير التنفيذ — 2026-12-07

حالة Prompts 0–17 التفصيلية وقائمة PRs المفتوحة موثقة في [سجل التنفيذ](PROJECT_EXECUTION_STATUS.md) و[خارطة الطريق](docs/PROJECT_ROADMAP_AR.md). لا يعني دمج جزء برمجي اكتمال Prompt بكامل شروطه؛ QA الجهاز الحقيقي وOpenList/SAF الحي مؤجل إلى Prompt 17. بعد انتهاء تكليفات علي الحالية يبدأ تلقائياً طابور [AI-017 إلى AI-026](docs/ALI_AUTONOMOUS_TASK_QUEUE_AR.md) دون انتظار موافقة سالم لبدء كل مهمة تالية، مع بقاء CI والمراجعة وبوابات الدمج إلزامية.


## أحدث حالة تنفيذ — 2026-12-09

آخر main: `6860614ff9e7e2fda201aa5d4310609c935e4375`. CI بعد الدمج [48263147169](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48263147169) ناجح في Lint وUnit/Robolectric وDebug وSigned Release APK. راجع [تقرير التسليم الحالي](docs/STATUS_HANDOFF_2026-12-09_AR.md) و[سجل التنفيذ](PROJECT_EXECUTION_STATUS.md). AI-017 test slice مدمج؛ AI-018 ما زال يحتاج تعديلات ولا يعد Prompt 6 مغلقاً. QA الجهاز وSAF/OpenList الحي مؤجل إلى Prompt 17.


## لقطة الحالة — 2026-12-09، 09:05 UTC

AI-018 / PR #124 على HEAD 013744ac3a52dc4e021a04034f13963e9266d823 مبني على main 6860614ff9e7e2fda201aa5d4310609c935e4375. أُضيفت اختبارات الكتابة الجزئية وفشل promotion وتحسين SAF streaming، لكن CI 48266500079 أُلغي أثناء lint ولم يبدأ Unit tests. ما زالت partial UI واختبارات ScheduledBackupService مطلوبة. راجع تقرير التسليم لتفاصيل الحالة.



## متابعة AI-018 — 2026-12-09

تمت مراجعة إصلاحات AI-018 في PR #124 على HEAD `5a3176f891d877d41b329ded2714f867024cbff9`. CI [48278297997](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48278297997) نجح في Android Lint وUnit/Robolectric وDebug APK ورفع artifact. بقي تحديث تقرير علي ثم CI جديد على exact report-bearing HEAD قبل القبول. هذا لا يغلق Prompt 6 بالكامل؛ QA الهاتف وSAF/OpenList الحي مؤجل إلى Prompt 17.


## أحدث حالة للمشروع — 2026-12-10

- المستودع التشغيلي: vbv83557-arch/SAMASSVOD.
- آخر main: af8588652b978bac1f13c7e2c2750d7350774871.
- تم دمج KH-004 / PR #137 بعد المراجعة المستقلة؛ main CI #48521640724 نجح في Android Lint وUnit/Robolectric وDebug APK وSigned Release APK.
- تقرير الحالة التفصيلي: [STATUS_HANDOFF_2026-12-10_AR.md](docs/STATUS_HANDOFF_2026-12-10_AR.md).
- سجل التنفيذ وخارطة الطريق وسجل المشاكل محدثة ضمن PR التوثيق #143 الجاري مراجعته.
- Prompt 17 لم يبدأ؛ اختبار الهاتف الحقيقي وSAF provider وOpenList live وتشغيل الوسائط الفعلية ما زالت NOT_RUN/DEFERRED.
- لا تعتبر PRs المفتوحة أو نجاح CI على فرع قديم قبولاً أو دليلاً على دمج؛ راجع تقرير التسليم وسجل التنفيذ للحالة الدقيقة.

## متابعة علي بعد مزامنة main — 2026-12-10

تمت مزامنة AI-021/#145 وAI-027/#91 وAI-028/#99 مع main af8588652b978bac1f13c7e2c2750d7350774871، ونجح CI على كل رأس متزامن. فتح AI-022/#147 شريحة اختبارية مستقلة لملكية العمليات وحالات الفهرس المجهولة؛ ملفاتها محجوزة لعلي، ويقتصر KH-009 لاحقاً على UI/state بملفات منفصلة. جميع PRs تبقى تحت مراجعة سالم ولا يعني CI قبولاً.

## تصحيح حالة PR #143 — 2026-12-10

تم دمج PR #143 عند main SHA 3613e524bb9fc75a39d989f581ad8a15e7880df0. اكتمل main CI #48526302431 بنجاح، بما فيه Signed Release APK. راجع STATUS_HANDOFF_2026-12-10_AR.md وسجل التنفيذ للحالة الأحدث؛ لا تعني نتائج CI قبول PRs علي أو خالد المفتوحة.

---

## Project status — 2026-12-10
- Current main: `43cd331e2ebbc9623bee20d01f958f6a92824cc1`; post-merge CI #48536320448 SUCCESS (Lint, Unit/Robolectric, Debug + Signed Release APK).
- Four test-only PRs accepted and merged: #145 Analytics, #91 Favorites/Recent DB, #99 Dashboard/More UI, #147 Account Comparison.
- Prompt 17 remains NOT STARTED; real-device, SAF-provider, live OpenList and playback QA are not claimed.

---

## Latest integration note — 2026-12-10
- AI-019 report correction PR #144 merged at `457de715207c760617cf7ee84ca19a62804aaa6e`; its exact-head CI #48536555306 passed.
- Main CI after PR #144 is #48538432883 and remains IN_PROGRESS until verified.
- AI-023 reconciliation PR #149 retry CI #48536576626 passed, but Salem requested report scope corrections; it is not accepted or merged.

---

## Latest main verification — 2026-12-10
- Current main: `457de715207c760617cf7ee84ca19a62804aaa6e`.
- Main CI #48538432883 SUCCESS on exact SHA: Android Lint, Unit/Robolectric, Debug APK and Signed Release APK all PASS.
- Debug artifact #16401643294; Release artifact #16401652690.
- AI-023 PR #149 remains CHANGES_REQUIRED; KH-003/#136 and KH-005/#146 must sync to this main before final review.
