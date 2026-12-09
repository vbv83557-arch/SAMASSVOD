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


---

## الحالة التشغيلية المعتمدة — 2026-12-09، بعد دمج AI-019

- **main:** `6dfe80a596744859dbf2abd08cd03e43a439f9fd`، وهو merge commit لـ AI-019 / PR #127. CI main [#48350627529](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48350627529) SUCCESS: Android Lint وUnit/Robolectric وDebug APK وSigned Release APK ورفع artifacts.
- **AI-019 / PR #127:** ACCEPTED ومُدمج؛ merge commit أعلاه. آخر branch HEAD قبل الدمج `5f3dbfca04080ec4096c624cd0c9d80a18d872bd`. لا توجد مهام AI-019 مفتوحة.
- **AI-027 / PR #91:** تكليف علي الجديد لإكمال/تثبيت شريحة Favorites & Recent database tests (test-only). Issue [#138](https://github.com/vbv83557-arch/SAMASSVOD/issues/138)، PR [#91](https://github.com/vbv83557-arch/SAMASSVOD/pull/91)، HEAD عند التكليف `42467d57fe753930f2befe20f7429b0947cb92c4)، CI [#48358664030](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48358664030) SUCCESS على exact HEAD.
- **AI-028 / PR #99:** تكليف علي الجديد لإكمال/تثبيت Dashboard + More navigation UI tests (test-only). Issue [#139](https://github.com/vbv83557-arch/SAMASSVOD/issues/139)، PR [#99](https://github.com/vbv83557-arch/SAMASSVOD/pull/99)، HEAD عند التكليف `60868200c635d63dbeaa20b67e285265f392effb)، CI [#48358673191](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48358673191) SUCCESS على exact HEAD.
- **KH-003 / PR #136:** Draft/Open وCHANGES_REQUIRED. HEAD `ca0ca859e341390a711b3a2c8011b43fe1ef7219`، CI [#48356381826](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48356381826) SUCCESS على exact HEAD (Lint، 350 Unit/Robolectric tests، Debug APK/artifact). لم يُقبل بعد: يلزم assertions فعلية لنتائج query/filter وsubmit callback، استعادة 14dp bottom spacing، وتحديث تقرير KH-003 وPR body المتقادمَين. سالم وحده يقرر القبول والدمج.
- **KH-004** لا يبدأ قبل قبول ودمج KH-003. بعده ترتيب خالد: KH-004 → KH-005 → KH-008 → KH-009 → KH-006 → KH-007 → KH-010 → KH-011 → KH-012.
- **PR #135** توثيق onboarding ما زال Draft/Open؛ compare مع main: 64 commits ahead / 44 behind، وملفاته توثيقية فقط. لا يُدمج كما هو؛ تتم تسوية محتواه الفريد مع هذا التحديث.
- **Prompt 17:** لم يبدأ. الهاتف الحقيقي وSAF provider الحي وOpenList live واختبار الترقية/الاستعادة على جهاز حقيقي تظل NOT_RUN/DEFERRED.

### توزيع الملكية الحالي

- **علي:** AI-027 ثم AI-028؛ لا يدمج ولا يعتمد عمله. الطابور القديم AI-020..AI-026 لا يبدأ تلقائياً الآن لأن نطاق Prompt 9–16 موزع على خالد في KH-005 وKH-008 وKH-009 وKH-006 وKH-007 وKH-010 وKH-011 وKH-012؛ يمنع التداخل حتى يصدر تكليف منفصل جديد.
- **سالم:** المراجعة المستقلة والقبول/الرفض والدمج، مراجعة KH-003، مراجعة PR #91 و#99، تحديث السجل والتنسيق، وحماية عدم تداخل النطاقات. لا يعدّل فروع أو ملفات تنفيذ علي/خالد.
- **خالد:** إغلاق KH-003 أولاً؛ ثم طابور KH-004..KH-012 بالترتيب أعلاه. لا يدمج ولا يقبل عمله بنفسه.
