# تقرير المطابقة الشامل لمواصفات SAMASSVOD الأصلية

**تاريخ التدقيق:** 2026-12-06 (تحديث بعد PR #72)  
**المستودع التشغيلي الحالي:** [vbv83557-arch/SAMASSVOD](https://github.com/vbv83557-arch/SAMASSVOD)

> روابط المالك السابق في نتائج CI وPRs أدناه هي أدلة تاريخية لأحداث وقعت قبل انتقال التشغيل، ولا تستخدم للمهمات الجديدة.  
**الفرع:** `main`  
**مرجع الكود بعد آخر تكامل:** `2e6d7a9b6c32a5b89d7a0800206fce2c97336222` — دمج PR #72؛ راجع ملحق تحديث Prompt 12 في نهاية التقرير.  
**مرجع المواصفات:** ملف المالك الأصلي «برومبتات SAMAVOD – بناء واختبار APK chatgpt.md» ونسخته الكاملة المعتمدة في `docs/SAMAVOD_NATIVE_ANDROID_PROMPTS_AR.md`.

## 1. الخلاصة التنفيذية

**الحكم النهائي: المشروع غير مكتمل بعد مقارنة التنفيذ الفعلي بجميع متطلبات البرومبتات 0–17.** توجد وظائف أساسية كثيرة منفذة فعلياً، وبعضها مغطى باختبارات وحدة ناجحة، لكن لا يوجد دليل كافٍ لإغلاق أي من الأقسام من البداية إلى النهاية وفق معاييرها الكاملة، ولا سيما اختبارات الواجهة والجهاز وخادم OpenList الحي. لذلك لا يصح إعلان اكتمال المشروع أو جاهزيته النهائية للتسليم.

التدقيق لم يعتمد على أسماء الشاشات أو وصف الوثائق فقط؛ تمت مراجعة ملفات المصدر والبناء وقاعدة البيانات والشبكة والتخزين الآمن والطابور والنسخ الاحتياطي والفهرسة والواجهات والاختبارات، ثم مقارنة الوظائف الموجودة مع متطلبات كل Prompt.

### أدلة حجم ونطاق المراجعة

- ملف المواصفات الأصلي المرفوع: **2,080 سطراً، 37,102 حرفاً** (61,306 bytes).
- النسخة الكاملة المعتمدة في المستودع: **2,107 أسطر، 40,222 حرفاً**؛ تحفظ التفاصيل وتضم تعديلات التفويض ومكان اختبار الهاتف في Prompt 17.
- ملفات Kotlin الإنتاجية على main بعد PR #44: **51 ملفاً**.
- ملفات اختبارات الوحدة: **30 ملفاً**.
- ملفات Android Instrumentation Tests تحت `app/src/androidTest`: **0**.
- `MainActivity.kt`: **1,233 سطراً و231,783 حرفاً**؛ ما زالت تجمع عدداً كبيراً من الشاشات وحالات الواجهة والاتصال والعمليات، ولم يكتمل فصل الشاشات إلى طبقات مستقلة.

## 2. نتيجة المطابقة حسب البرومبت الأصلي

| القسم | الحالة | ما ثبت وجوده فعلياً | ما يمنع اعتباره مكتملاً |
|---|---|---|---|
| Prompt 0 — الأساس الهندسي | جزئي | Native Kotlin/Gradle، Manifest، OpenList client، SecureStore، SQLite migrations، CI، MotionPolicy، AppErrorMapper | فصل معماري محدود؛ MainActivity كبيرة؛ المكونات المشتركة ليست جميعها مستقلة؛ 88 تحذير Lint؛ لا UI/device QA |
| Prompt 1 — Dashboard | جزئي | بيانات الحساب والاتصال والملفات والعمليات والتنزيلات وحالات offline/partial وتحديثات اللوحة | لا UI/Instrumentation coverage شاملة ولا تحقق بصري على الجهاز |
| Prompt 2 — File Manager | جزئي | OpenList browsing، البحث والفرز والصفحات والرفع والتنزيل وإعادة التسمية والنسخ والنقل والحذف؛ تصنيف 401/403/429/5xx وحالة Large Directory | لا UI end-to-end/Instrumentation tests شاملة أو OpenList live QA (توجد اختبارات presentation/Robolectric محدودة)؛ عيب page-size عولج في PR #44 ويحتاج تحققاً واقعياً |
| Prompt 3 — Duplicate Finder | جزئي | تكرارات محلية وسحابية، Hash أو name+size، مراجعة المجموعات، حماية النسخ | PR #44 أغلق تجاوز حماية الحذف المحلي والسحابي؛ لا اختبار حذف فعلي على خادم اختبار |
| Prompt 4 — Operations Center | جزئي | OperationQueue، التقدم، الإلغاء، إعادة المحاولة، واستعادة بعض المهام من قاعدة البيانات | لم يثبت process-death فعلي أو دورة عمليات حية على OpenList أو دقة جميع الحالات على جهاز |
| Prompt 5 — More | جزئي | SideDrawer ووجهات فعلية، واختبارات عدم تكرار الأقسام وثباتها بين اللغتين | UI/accessibility/device tests غير منفذة |
| Prompt 6 — Scan & Backup | جزئي | مسح SAF، RemoteLibraryScanner، checkpoints، Full/Incremental backup، checksum وrollback tests | لا اختبار SAF فعلي أو خادم حي أو دورة نسخ كاملة على جهاز |
| Prompt 7 — Offline Index | جزئي | فهرس metadata، بحث عربي، account scoping، حد عرض 500، ومعاملات inventory مختبرة | stale-index وأداء الفهرس الكبير على جهاز غير متحققين |
| Prompt 8 — Backup & Restore | جزئي | التحقق من JSON/checksum، رفض النسخ التالفة، Full/Incremental، واختبارات rollback | لا استعادة كاملة على جهاز ولا تحقق ترقية فوق نسخة مثبتة |
| Prompt 9 — Movies & Series | جزئي | تصنيف ملفات الفيديو والأفلام والمسلسلات والحلقات والترجمات والفجوات | عرض وفتح الوسائط على جهاز بملفات فعلية غير مختبرين؛ لا توجد تغطية كاملة لكل وظائف المكتبة المطلوبة |
| Prompt 10 — Analytics | جزئي | AnalyticsSnapshotBuilder، الفلاتر والتوزيعات وأكبر الملفات ونشاط العمليات الحقيقي | UI/device validation غير منفذ؛ الاتجاهات التاريخية مقيدة بما هو مسجل فعلاً |
| Prompt 11 — Account Comparison | جزئي | بطاقات ملخص الحسابات، القيم المجهولة N/A، فحص الاتصال/المصادقة عند الطلب، فلاتر A/B، ملكية العمليات، Full scan مستقل، مقارنة الفهارس ونسخ العناصر الناقصة بعد المعاينة | مؤشرات الاتصال والمصادقة لا تُفحص تلقائياً بل عند الطلب؛ اختبار UI وOpenList الحي على الهاتف لم ينفذا بعد |
| Prompt 12 — Rules & Batch | مكتمل برمجياً وCI؛ QA حي مؤجل إلى Prompt 17 | OrganizationRuleEngine، إدارة القواعد والأولوية، معاينة كاملة، preflight، منع التكرار، نتائج العناصر وBackup/Restore؛ schema 20 | يلزم اختبار dialogs وRTL وOpenList/SAF على جهاز حقيقي ضمن Prompt 17 |
| Prompt 13 — Rename/Copy/Paste/Move | جزئي | إعادة تسمية فردية وجماعية، Clipboard، نقل ونسخ بين الحسابات، فحص التعارضات ومعاينة العمليات | PR #44 أضاف منع النقل إلى نفس المجلد أو داخل المجلد المحدد/أحد أبنائه؛ لا اختبارات حيّة لكل أنواع النقل والنسخ |
| Prompt 14 — Favorites & Recent | جزئي | حفظ المفضلة محلياً مع منع تكرار المفتاح، ومجلدات وملفات حديثة مع فتحها | البحث والفرز داخل المفضلة وإدارة/مسح سجل الحديث وفق كامل المواصفات غير مكتملة |
| Prompt 15 — Help Center | جزئي | موضوعات إرشادية وبحث وعرض خطوات وأمثلة وتحذيرات | التغطية لا تشمل كل الموضوعات والأسئلة الشائعة وخطوات الاستخدام المطلوبة |
| Prompt 16 — Settings | جزئي | العربية/الإنجليزية، داكن/فاتح، تباين، أحجام نص وأيقونات، حجم الصفحة، تقليل الحركة، إشعارات العمليات | لا System Default theme؛ وتوجد إعدادات عرض/فرز/تاريخ/أحجام/Cache/تنزيلات/خلفية/خصوصية مطلوبة لم تكتمل |
| Prompt 17 — Final Integration & Release | غير مكتمل | CI يبني Debug، وسبق وجود مسار Signed Release ناجح على main؛ أضيف Lint إلى CI | لا QA على هاتف، لا OpenList live QA، لا اختبار ترقية وتوقيع على تثبيت فعلي، ولا تقرير نهائي يثبت جميع معايير الإغلاق |

**النتيجة:** الأقسام 0–16 تحتوي إنجازات فعلية متفاوتة، لكن تصنيفها العام جزئي. Prompt 17 غير مكتمل، ولذلك لا يمكن إعلان اكتمال المشروع.

## 3. العيوب الفعلية التي عالجها PR #44

تم فتح [PR #44](https://github.com/SACM871/SAMASSVOD/pull/44) ومراجعته ودمجه بعد نجاح CI.

1. **الحذف المحلي للمكررات:** كان مسار التأكيد في الواجهة يحذف العناصر مباشرة عبر FileOps ويتجاوز سياسة الاحتفاظ بنسخة واحدة. أصبح يمر عبر DuplicateCleanupPolicy وDuplicateCleanupEngine.
2. **الحذف السحابي للمكررات:** كان يمكن تحديد كل عناصر مجموعة وحذفها دون حماية آخر نسخة. أضيف CloudDuplicateCleanupPolicy للاحتفاظ بنسخة في كل مجموعة، والتحقق من النسخ المحتفظ بها والمراد حذفها من OpenList قبل بدء الحذف.
3. **اختيار النسخ الأقدم:** كان يعتمد على مقارنة نص تاريخ التعديل؛ أصبح الاختيار يعتمد على parsing للتاريخ/الطابع الزمني، مع اختبار يثبت عدم الاعتماد على الترتيب النصي.
4. **Pagination:** كان طلب الصفحة التالية يستخدم حجم 100 ثابتاً رغم أن الإعداد يسمح بـ 50/100/200. أصبح يستخدم UiKit.pageSize مع RemotePagination واختبارات.
5. **النقل والنسخ:** كان منع وضع المجلد داخل نفسه/أحد أبنائه محصوراً بمسار Clipboard. أصبح التحقق في preflightAccountTransfer لجميع مسارات النقل والنسخ، مع اختبارات.
6. **نطاق المشروع والخصوصية:** أزيل تسليم تقارير الانهيار ولقطات الشاشة عند الاهتزاز إلى AppMama، وأزيل package visibility والـ intent filter المرتبطان به. أضيف فحص CI يمنع إعادة إدخال هذا التكامل إلى app/src/main.
7. **Android Lint:** أضيف lintDebug إلى CI، وأُصلحت أخطاء Lint التي ظهرت أثناء المراجعة، ومنها WrongConstant وMissingTranslation وGestureBackNavigation. لا يعني نجاح Lint أن التحذيرات كلها عولجت.

لم تتغير هوية الحزمة أو إصدار التطبيق أو مخطط SQLite أو OpenList endpoint أو إعدادات التوقيع في PR #44.

## 4. نتائج الاختبارات والفحص الآلي

### CI الخاص بـ PR #44

- [GitHub Actions run 47641482693](https://github.com/SACM871/SAMASSVOD/actions/runs/47641482693): **success**.
- Android Lint: **success، صفر Errors و88 Warnings**.
- Unit Tests: **113 tests، 0 failures، 0 skipped**.
- Debug APK: build success.
- Artifact ZIP: [15984277544](https://api.github.com/repos/SACM871/SAMASSVOD/actions/artifacts/15984277544/zip).
- حجم ZIP: **3,593,827 bytes**.
- حجم APK داخله: **3,445,466 bytes**.
- SHA-256 للـ Artifact ZIP: `f49032c44165891b1d2574adb969f6910ec13aa97b6c37646843352391e5a4ad`.
- Signed Release job في PR: skipped وفق سياسة workflow؛ لا يصح وصف PR run بأنه بنى Release APK.

### توزيع تحذيرات Lint

| الفئة | العدد |
|---|---:|
| UseKtx | 45 |
| RtlHardcoded | 14 |
| UnusedResources | 8 |
| SetTextI18n | 8 |
| ObsoleteSdkInt | 6 |
| GradleDependency | 2 |
| OldTargetApi | 1 |
| UnusedAttribute | 1 |
| AppBundleLocaleChanges | 1 |
| NewerVersionAvailable | 1 |
| DiscouragedApi | 1 |
| **المجموع** | **88** |

هذه التحذيرات لا تمنع البناء، لكنها ليست «مغلقة». تستحق مراجعة مرتبة، خصوصاً RtlHardcoded وAppBundleLocaleChanges وUnusedResources. لم يتم رفع compileSdk/targetSdk أو تحديث المكتبات تلقائياً لمجرد أن Lint اقترح نسخاً أحدث؛ أي تحديث يتطلب مراجعة توافق واختبارات مستقلة.

## 5. حدود الإثبات

لم يتم تنفيذ أو إثبات البنود التالية:

- تثبيت التطبيق أو تحديثه على هاتف Android فعلي.
- اختبار RTL/LTR والعربية/الإنجليزية والأحجام الصغيرة وإمكانية الوصول على جهاز.
- اتصال حي بخادم OpenList تجريبي أو حقيقي.
- عمليات رفع/تنزيل/نسخ/نقل/حذف فعلية على بيانات اختبار في خادم حي.
- اختبار انقطاع الشبكة وانتهاء الجلسة في بيئة حية.
- اختبار قتل العملية واستعادة العمليات على جهاز فعلي.
- دورة Full Backup ثم تغييرات ثم Incremental Backup ثم Restore على جهاز.
- التحقق من توافق شهادة توقيع APK مع النسخة المثبتة لدى المالك، أو نجاح الترقية مع الاحتفاظ بالبيانات.

اختبار الهاتف الحقيقي ما زال مؤجلاً إلى المرحلة 12 من Prompt 17 مباشرة قبل التقرير النهائي، وفق طلب المالك. لا تُحوّل أي بند من هذه القائمة إلى مكتمل بناءً على CI.

## 6. ثوابت المشروع التي بقيت محفوظة

- `applicationId = com.samavod.vod`.
- `namespace = com.samavod.vod`.
- `versionName = 3.3` و`versionCode = 8`.
- `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`.
- SQLite schema version = 17.
- HTTPS للاتصالات البعيدة، وHTTP مسموح فقط لـ localhost و127.0.0.1 وفق السياسة الحالية.
- إعدادات ومفتاح التوقيع لم يتغيرا في PR #44.
- لا يوجد نشر عام أو توزيع للمستخدمين ضمن هذه المهمة.

## 7. أولويات الإكمال بعد هذا التدقيق

1. **تم** التحقق الآلي على main بعد دمج PR #44: run [47641945758](https://github.com/SACM871/SAMASSVOD/actions/runs/47641945758) success، بما في ذلك Lint و113 Unit Tests وDebug APK وSigned Release APK وArtifacts.
2. معالجة تحذيرات Lint ذات الأثر الوظيفي/الأمني أولاً، مع عدم تغيير SDK أو المكتبات دون اختبارات توافق.
3. سد فجوات Prompts 11–16 بحسب المتطلبات الأصلية، بدءاً بتوثيق واختبار Account Comparison وAutomation Rules/Batch Workflows وFavorites/Settings.
4. استكمال فصل الشاشات منخفضة المخاطر من MainActivity؛ لا إعادة كتابة شاملة.
5. إضافة UI/Instrumentation tests لمسارات التنقل والملفات والإعدادات والمفضلة.
6. إبقاء QA الواقعي وخادم OpenList الحي وترقية النسخة مؤجلة إلى Prompt 17، وتنفيذها فقط على بيانات اختبار مع نسخة احتياطية موثقة.

**قرار الإغلاق:** لا يُغلق المشروع ولا Prompt 17 الآن. حالة التنفيذ الصحيحة هي: «الوظائف الأساسية موجودة، توجد فجوات مطابقة مؤكدة عولج جزء منها في PR #44، وبقية الأقسام جزئية، والاختبارات الواقعية النهائية لم تُنفذ بعد».


## 8. التحقق النهائي على main بعد الدمج

- PR #44 مدمج بالـ commit `428a87eea3f4b45fbbd87738fb5a9dc332bf0518`.
- CI على main [47641945758](https://github.com/SACM871/SAMASSVOD/actions/runs/47641945758) — **success**: Android Lint، 113 Unit Tests، Debug APK، Signed Release APK، وArtifacts.
- Debug artifact ZIP: [15984567111](https://api.github.com/repos/SACM871/SAMASSVOD/actions/artifacts/15984567111/zip) (3,593,859 bytes).
- Signed Release artifact ZIP: [15984825402](https://api.github.com/repos/SACM871/SAMASSVOD/actions/artifacts/15984825402/zip) (2,551,106 bytes).
- لا يثبت هذا التشغيل QA على جهاز أو خادم OpenList حي أو توافق الترقية على تثبيت سابق.


## 9. نشر التقرير وتحديث السجل

- أضيف التقرير إلى المستودع ودمج عبر PR #45، commit توثيقي `64c5a66ad78bbfdc7370dd1697336afea9f9433b`.
- CI الخاص بـ PR #45 [47642531045](https://github.com/SACM871/SAMASSVOD/actions/runs/47642531045) — success. لا يتضمن PR #45 تغييرات كود.


- CI على main بعد PR #45 [47642861755](https://github.com/SACM871/SAMASSVOD/actions/runs/47642861755) — success: Android Lint و113 Unit Tests وDebug APK وSigned Release APK. Artifacts: Debug [15984374830](https://api.github.com/repos/SACM871/SAMASSVOD/actions/artifacts/15984374830/zip)، Release [15985185776](https://api.github.com/repos/SACM871/SAMASSVOD/actions/artifacts/15985185776/zip).


## ملحق لاحق للتدقيق — اختبار المالك وخلل Analytics (2026-12-06)

### اختبار الهاتف الذي أبلغ عنه المالك

أفاد المالك بأنه اختبر التطبيق على هاتف فعلي فوق نسخة مثبتة مسبقاً، وأن التثبيت/التحديث والتوقيع كانا سليمين ولم يجد مشاكل في ذلك الاختبار. الاختبار كان محلياً دون اتصال OpenList حي. لا تتوفر في الإفادة بيانات طراز الجهاز أو إصدار Android أو رقم APK، لذلك لا تُنسب إليه قيم غير مذكورة. هذه نتيجة اختبار مالك موثقة بالإفادة، وليست دليلاً على إتمام جميع بنود Prompt 17.

### خلل Analytics الذي ظهر في الصور

تم التحقق من صحة البلاغ بمقارنة الصور مع `MainActivity.kt`:

1. `analyticsScreen()` يضيف صفحة التحميل إلى `body` بواسطة `scroll(loading)`.
2. عند اكتمال القراءة، `renderAnalyticsContent()` ينشئ صفحة النتائج ثم يستدعي `scroll(p)` دون إزالة صفحة التحميل السابقة.
3. زر `APPLY` وزر «مسح الفلاتر» يعيدان استدعاء `renderAnalyticsContent(snapshot)`، وكان كل استدعاء يضيف ScrollView آخر إلى `body` بدلاً من استبدال الصفحة السابقة.

هذا يفسر تكرار عناوين «التحليلات» والبطاقات، وهو خلل واجهة حقيقي لا مجرد تكرار في البيانات. الإصلاح واختبار الانحدار موجودان في [PR #47](https://github.com/SACM871/SAMASSVOD/pull/47): إزالة المحتوى السابق قبل رسم نتيجة Analytics أو شاشة فشل التحميل، مع اختبار Robolectric لإعادة الرسم ثلاث مرات والتحقق من وجود صفحة واحدة. حالة الإصلاح تظل بانتظار CI والمراجعة والدمج.

### ما بقي للتحقق

- إعادة تجربة Analytics على الهاتف بعد تثبيت APK مبني من الإصلاح، بما يشمل تعديل الفلاتر بـ APPLY ومسحها، والتأكد من عدم تكرار أي قسم أو بطاقة.
- اختبار اتصال OpenList حي وعمليات الملفات السحابية ما زال غير منفذ.
- لا يُغلق Prompt 10 أو Prompt 17 بالكامل اعتماداً على هذا الإصلاح وحده؛ تبقى بقية معايير المطابقة والاختبارات الواقعية كما هي.


## ملحق تحديث المطابقة — Prompt 11 وسجل المشاكل (2026-12-06)

هذا الملحق يحدّث حالة التنفيذ بعد مرجع التدقيق التاريخي أعلاه؛ ولا يغيّر نتائج التدقيق الأصلية بأثر رجعي.

- **PR #49 — Account Comparison foundation:** دمج بطاقات ملخص الحساب وAccountComparisonSnapshotBuilder، مع إبقاء القيم المجهولة غير متاحة بدلاً من صفر، وفحص الاتصال والمصادقة عند الطلب. أضاف PR #52 تحديث بيانات الحساب عبر Full scan للحساب المحدد. CI PR [47652207981](https://github.com/SACM871/SAMASSVOD/actions/runs/47652207981) وCI main [47652857069](https://github.com/SACM871/SAMASSVOD/actions/runs/47652857069) نجحا.
- **PR #50 — Issue Register:** أضيف [سجل المشاكل الموحد Prompts 0–17](ISSUE_REGISTER_PROMPTS_0_TO_17_AR.md)، ويرتب الفجوات حسب البرومبت مع حالة ودليل وسجل إصلاحات. CI PR [47653079578](https://github.com/SACM871/SAMASSVOD/actions/runs/47653079578) وCI main [47653403338](https://github.com/SACM871/SAMASSVOD/actions/runs/47653403338) نجحا، بما في ذلك Signed Release APK على main.
- **PR #51 — Account filters:** أضيف إدراج/استبعاد الحساب من المقارنة دون حذف الحساب أو تعديل بياناته، وأزيل الحساب المستبعد من محددات A/B. CI PR [47653800994](https://github.com/SACM871/SAMASSVOD/actions/runs/47653800994) نجح في Lint والاختبارات وDebug APK.
- **PR #52 — Operation ownership:** مدمج؛ أضاف ربط operation_accounts وترحيل SQLite 17→18، ويحدّث إنشاء العمليات الجديدة وإعادة المحاولة لحفظ الحسابات المرتبطة. تتم إعادة نسبة السجلات القديمة فقط عندما توجد account metadata صريحة في resume_payload؛ السجلات التي لا تملك دليلاً تبقى مجهولة، وبالتالي لا يُعرض عدد إجمالي مضلل. CI PR وmain بعد الدمج نجحا.
- **PR #55 — Index readiness:** مدمج بالـ commit `f9e3ed842dd823e6feaa68173a44507f2066cba9`؛ يمنع المقارنة ما لم تكن حالة آخر فهرس غير مؤقت لكلا الحسابين `Completed`. CI PR [47662288227](https://github.com/SACM871/SAMASSVOD/actions/runs/47662288227) — success.
- **مراجعة call sites:** راجعت استدعاءات `operationQueue.enqueue` في MainActivity؛ كل مسار يمرر `accountUrls` صراحةً، بما فيها النقل متعدد الحسابات ونسخ العناصر الناقصة.
- **حالة Prompt 11:** لا يزال جزئياً؛ بقي اختبار UI الفعلي لمحددات A/B والبطاقات وفتح الحساب وFull scan، ثم OpenList live QA، ضمن Prompt 17. فحوص CI لا تثبت هذه السيناريوهات الحية.
- **سجل المشاكل:** أصبح docs/ISSUE_REGISTER_PROMPTS_0_TO_17_AR.md مرجع متابعة المشاكل. يجب تحديث الحالة والدليل وسجل الإصلاحات بعد كل محاولة إصلاح، سواء نجحت أو فشلت أو بقيت جزئية.

**حدود الإثبات:** CI يثبت Android Lint والاختبارات الآلية والبناء فقط؛ لا يثبت تشغيل التطبيق على هاتف فعلي أو الاتصال بخادم OpenList حي. إفادة المالك السابقة عن نجاح التثبيت فوق نسخة سابقة وإصلاح Analytics تسجل كاختبار يدوي أجراه المالك، ولا تُنسب إلى CI أو إلى اختبار نفذه المساعد.

### متابعة CI لتغييرات PR #52 — 2026-12-06

- تشغيل CI الأول [47656559801](https://github.com/SACM871/SAMASSVOD/actions/runs/47656559801): Android Lint نجح، وتجميع Kotlin نجح، وبناء Debug APK اكتمل؛ لكن testDebugUnitTest فشل في 3 من 134 اختباراً.
- الاختبارات الفاشلة: استخراج حساب واحد واستخراج طرفي تحويل بين حسابين من resume_payload، واختبار ترقية fixture من schema 13 كان يفتقد جدول operation_queue الموجود في المخطط الفعلي.
- الإصلاحات المرسلة: optString لقراءة metadata النصية، وإضافة جدول operation_queue إلى fixture الاختبار. commits: 6320c1887c59b000ed345c48c05d2bcbb94159a4 و89a92cdf82294c7a82d13741d3226570c0ed2495.
- التشغيل التالي [47657319097](https://github.com/SACM871/SAMASSVOD/actions/runs/47657319097) أكد نجاح Lint والتجميع وبناء Debug APK، لكنه فشل في اختبارين من 134 لاستخراج الحساب من resume_payload. أرسل إصلاحاً إضافياً باستخدام JSONObject.opt(key)?.toString() في commit ce8356db27add802929d7723a865a5fa712b4dcd؛ CI [47657953914](https://github.com/SACM871/SAMASSVOD/actions/runs/47657953914) قيد التنفيذ. PR #52 غير مدمج ولا تُغلق مشاكل P11-01/P11-02 قبل نجاحه.


### تصحيح حالة Prompt 11 بعد PR #52 وPR #55 — 2026-12-06

- هذا التحديث يصحح حالة الملحق السابق: PR #52 لم يعد جارياً؛ تم دمجه، وأصبح CI main [47659963048](https://github.com/SACM871/SAMASSVOD/actions/runs/47659963048) ناجحاً.
- PR #55 مدمج بالـ commit `f9e3ed842dd823e6feaa68173a44507f2066cba9`; CI الخاص به [47662288227](https://github.com/SACM871/SAMASSVOD/actions/runs/47662288227) نجح في Android Lint والاختبارات وبناء Debug APK.
- CI main بعد PR #55 [47663326773](https://github.com/SACM871/SAMASSVOD/actions/runs/47663326773) كان قيد التنفيذ عند كتابة هذا التصحيح.
- فحص المصدر أكد أن `lastIndexedScan` يعيد الحقول بالترتيب: mode, started, item_count, status, error؛ لذا قراءة status من الحقل الرابع صحيحة.
- فحص استدعاءات `operationQueue.enqueue` في MainActivity أظهر تمرير `accountUrls` صراحةً في جميع المسارات التي تمت مراجعتها، بما فيها النقل بين الحسابات والنسخ من المقارنة.
- لا يتغير الحكم النهائي: Prompt 11 جزئي حتى اختبار الهاتف وOpenList الحي ضمن Prompt 17.


## تحديث مطابقة Prompt 12 بعد PR #57 — 2026-12-06

- PR #57 مدمج بالـ commit 761ebe5763324f50771bb133f78a80e6d36519e9؛ أضاف محرك قواعد مستقل وSQLite schema 19.
- محرك القواعد يدعم شروط الامتداد والاسم والحجم والتاريخ والمسار والحساب، مع التحقق من صحة المسارات والمديات وترتيب الأولوية. لا ينفذ المحرك عمليات تلقائية.
- اختبارات PR [47664949339](https://github.com/SACM871/SAMASSVOD/actions/runs/47664949339) نجحت في Lint والاختبارات وبناء Debug APK؛ Signed Release skipped على PR. CI main بعد الدمج [47665294956](https://github.com/SACM871/SAMASSVOD/actions/runs/47665294956) كان queued عند إعداد هذا التحديث.
- حدود الإنجاز: هذه نواة بيانات ومحرك، وليست إغلاقاً لـ Prompt 12. ما زال ربط الواجهة بالحقول الجديدة، وإدارة القواعد وأولويتها، والمعاينة الكاملة عبر الصفحات، وتسجيل نتيجة كل عنصر ومنع التكرار مطلوباً.
## ملحق تدقيق التوثيق التقني — 2026-12-06

أضيفت في فرع docs/technical-documentation-audit-dec06 وثائق مرجعية للبنية المعمارية، ومخطط قاعدة البيانات والترحيلات، وعقد OpenList API، والأمن والخصوصية، واستراتيجية الاختبارات، ودليل التطوير، وفهرس الوثائق وسجل التغييرات.

هذه الإضافة تحسن قابلية الصيانة والتتبع ولا تعني أن معايير القبول الوظيفية قد اكتملت. يجب أن تبقى حالات كل Prompt كما هي حتى تتوفر أدلة الاختبار المطلوبة.

ملاحظات أمنية/تحقق تستلزم عملاً لاحقاً:
- AndroidManifest لا يحدد صراحة android:allowBackup أو dataExtractionRules أو fullBackupContent؛ يلزم قرار واختبار لسياسة نسخ النظام.
- عمود sources.token موجود في schema 19، بينما مسار AccountRepository الحالي يحفظ الرمز عبر SecureStore ويكتب قيمة فارغة في ذلك العمود؛ يلزم التحقق من بيانات القواعد القديمة.
- لا يوجد app/src/androidTest في لقطة main المرجعية؛ اختبار UI والجهاز الفعلي يبقى مطلوباً.
- لا يعتبر نجاح CI دليلاً على OpenList live QA أو اختبار SAF على جهاز حقيقي.



## تحديث التدقيق بعد PR #60 ومراجعة Prompt 12 — 2026-12-06

### الفهرس المحلي ونتيجة SAF scan
- PR #60 مدمج في main بالـ commit `5ac84e77be64f5ea1dbf701a7fb4e031cda6eb5a`.
- تم تنفيذ scoped stale-row pruning بعد scan مكتمل فقط، ومنع التنظيف عند الإلغاء/الاستثناء، واعتبار null cursor خطأ، وإظهار نتيجة مسح مهيكلة في الواجهة.
- CI PR [47665980809](https://github.com/SACM871/SAMASSVOD/actions/runs/47665980809) وCI main [47682294833](https://github.com/SACM871/SAMASSVOD/actions/runs/47682294833) — success.
- حدود الإثبات: اختبارات Robolectric/SQLite ناجحة، لكنها لا تثبت بعد سلوك كل مزود SAF على جهاز فعلي. يبقى اختبار جهاز SAF ضمن Prompt 17.

### إلغاء النقل النشط
- PR #58 اجتاز CI لكنه غير قابل للدمج؛ PR #70 هو النسخة المعاد تأسيسها على main بعد PR #60. CI [47682648309](https://github.com/SACM871/SAMASSVOD/actions/runs/47682648309) كان قيد التنفيذ. لا يتغير حكم المطابقة حتى نجاح CI والمراجعة والدمج، ثم اختبار جهاز/OpenList حي.

### Prompt 12 — نتيجة مراجعة CI الأولية
- PR #57 يغطي أساس المحرك والحقول الأساسية، ولا يغلق Prompt 12.
- PR #61 ما زال Draft. CI [47668285674](https://github.com/SACM871/SAMASSVOD/actions/runs/47668285674) فشل في اختبار واحد من 151 متعلق باستعادة `automationRuleItemResults` بعد restore. Lint نجح.
- لا يتم اعتماد Prompt 12 ولا الانتقال إلى Prompt 13 قبل إصلاح الفشل، استكمال مراجعة AI-002، ومطابقة بقية معايير المعاينة والتنفيذ وتسجيل نتائج العناصر ومنع التكرار.


## تحديث تدقيق إلغاء النقل بعد PR #70 — 2026-12-06

- PR #70 مدمج بالـ commit `6285eb034e4d3b6eaa0a50d099bd70e3011afe8d` بعد نجاح CI [47682648309](https://github.com/SACM871/SAMASSVOD/actions/runs/47682648309) في Lint وUnit Tests وDebug APK.
- تم ربط `OperationContext.onCancel` بطلبات upload/download التفاعلية ومسارات الاستعادة، وتمرير `RequestCancellation` إلى Connection لإغلاق الاتصال النشط ومدخل الرفع وفحص الإلغاء أثناء نسخ stream.
- PR #58 و#69 أُغلقا كنسخ superseded.
- **حدود الإثبات:** الاختبار المضاف يثبت إلغاء تنزيل HTTP نشط والإلغاء قبل بدء الطلب، لكنه لا يثبت بعد إلغاء رفع نشط أو سلوك SAF/OpenList حي أو معالجة الملف الجزئي. هذه الاختبارات تبقى مفتوحة في Prompt 17.
- CI main بعد الدمج [47683384047](https://github.com/SACM871/SAMASSVOD/actions/runs/47683384047) كان قيد التنفيذ عند هذا التحديث.


## تحديث تدقيق Prompt 12 بعد AI-002 وPR #72 — 2026-12-06

- تقرير AI-002 المستقل قُبل ودُمج عبر PR #68.
- PR #72 يضم إصلاحات F-01–F-04 ويضيف اختبارات للنسخ الاحتياطي والاستعادة، ومنع التكرار، وإلغاء المعاينة، وعرض المسارات والتعارضات، وسياسة preflight، والنتائج الجزئية وفشل الشبكة، وإلغاء HTTP upload/mutation.
- CI على head سابق أكمل Lint وDebug compilation و165 اختباراً مع فشل اختبار واحد خاص بوصول mutation test إلى خادم محلي؛ تم عزل الاختبار عن Android AppLog وإعادة تشغيل CI على head `b541823973e13a66d2203add395f4c97a56749a6`، run [47688011855](https://github.com/SACM871/SAMASSVOD/actions/runs/47688011855) قيد التنفيذ.
- الحكم الحالي: Prompt 12 قيد الإغلاق، وليس مكتمل الاعتماد بعد. يلزم نجاح CI ومراجعة ودمج PR #72. اختبار الجهاز وOpenList الحي يظل مؤجلاً إلى Prompt 17.


## حكم تدقيق Prompt 12 بعد دمج PR #72 — 2026-12-06

- **الحالة البرمجية:** مدمج في main عبر PR #72، commit `2e6d7a9b6c32a5b89d7a0800206fce2c97336222`.
- **CI PR:** [47688011855](https://github.com/SACM871/SAMASSVOD/actions/runs/47688011855) — success في Android Lint وUnit Tests وDebug APK.
- **AI-002:** التقرير المستقل قُبل ودُمج عبر PR #68؛ PR #61 القديم أُغلق superseded.
- **التغطية الجديدة:** استعادة نتائج القواعد، منع التكرار، إلغاء المعاينة، full preview paths/conflicts، preflight policy، عدم وجود نتائج، partial transfer، network failure، cancellation active HTTP upload/mutation، migration 19→20.
- **قاعدة البيانات:** schema version 20 وجدول `automation_rule_item_results` مع دعم backup/restore.
- **CI main:** run [47688559498](https://github.com/SACM871/SAMASSVOD/actions/runs/47688559498) — success في Unit Tests وDebug APK وSigned Release APK.
- **حدود QA:** لا توجد UI instrumentation أو QA جهاز/SAF/OpenList حي لهذه الوظائف بعد. هذه تظل بنود Prompt 17 ولا تُحسب منجزة بسبب CI.


## تحديث تدقيق الالتزام — 2026-12-09

- **Prompt 2 / AI-017:** مدمج جزء اختبارات العرض للحالات الفارغة/الكبيرة و401/403 في PR #125. لا يعد ذلك إغلاقاً كاملاً للبرومبت؛ تبقى بقية حالات pagination وrequest lifecycle وQA الحي.
- **Prompt 6 / AI-018 — لقطة تاريخية:** عند كتابة هذا السطر كان CI على HEAD سابق قد سجل 309 tests / 2 failures، وكانت ملاحظات partial UI وSAF traversal مفتوحة. تم تجاوز هذه الحالة بإصلاحات لاحقة على HEAD `5a3176f891d877d41b329ded2714f867024cbff9` وCI `48278297997`؛ راجع قسم تحديث AI-018 أدناه للحالة الحالية. لا تستخدم هذه اللقطة التاريخية لتوصيف HEAD الحالي.
- **CI main:** run 48263147169 على `6860614ff9e7e2fda201aa5d4310609c935e4375` — success في Android Lint وUnit/Robolectric وDebug APK وSigned Release APK.
- **حدود التحقق:** لم يتم اختبار SAF حقيقي أو OpenList live أو هاتف فعلي؛ جميعها DEFERRED إلى Prompt 17.


## تحديث تدقيق AI-018 بعد HEAD الجديد — 2026-12-09، 09:05 UTC

- PR #124 HEAD 013744ac3a52dc4e021a04034f13963e9266d823 على main 6860614ff9e7e2fda201aa5d4310609c935e4375.
- تحقق سالم من BackupOutput test seam واختبارات partial write وfailed promotion، ومن cursor streaming/cancellation في LocalScanSource.
- CI 48266500079 cancelled أثناء Android Lint؛ لم تبدأ Unit/Robolectric، وبالتالي لا يوجد تحقق نهائي صالح.
- لا تزال partial-result UI في MainActivity واختبارات الحالات الأربع واختبار ScheduledBackupService persistence order متبقية. PR #119 مغلق، فلا يمنع هذا الربط.
- **لقطة 09:05 UTC تاريخية:** حالة AI-018 في هذا القسم سابقة لإصلاح traversal والاختبار المركب؛ راجع تحديث 10:18 UTC وما بعده أدناه.



## تحديث تدقيق Prompt 6 / AI-018 — 2026-12-09

- PR #124 HEAD `5a3176f891d877d41b329ded2714f867024cbff9`; CI [48278297997](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48278297997) SUCCESS في Lint وUnit/Robolectric وDebug APK/artifact.
- مراجعة سالم للكود تحققت من iterative SAF traversal وعدم تداخل Cursors، اختبار عمق 1,200/cancellation، partial-result presenter بالعربية والإنجليزية، combined-state error/cancelled/unreadableCount، atomic write failure/promotion، وترتيب ScheduledBackupService.
- حالة AI-018: الكود اجتاز مراجعة هذه الملاحظات؛ ينتظر تحديث تقرير علي ثم CI جديد على exact report-bearing HEAD قبل ACCEPTED.
- Prompt 6 لا يُعد مكتملاً بالكامل: QA مزود SAF الفعلي، OpenList الحي، الهاتف الحقيقي، والتحقق الميداني من مسارات التخزين تبقى DEFERRED / NOT_RUN إلى Prompt 17.



## تصحيح ترتيب اللقطات — 2026-12-09، آخر مراجعة

- السطر التاريخي الذي يذكر 309 tests / 2 failures لا يصف HEAD الحالي؛ الفشل كان على commit أقدم وعولج.
- الحالة الحالية للـ code review في AI-018: تمت مراجعة الكود والاختبارات على `5a3176f891d877d41b329ded2714f867024cbff9`، وCI `48278297997` نجح على exact HEAD. ما زال قبول المهمة مشروطاً بتحديث تقرير علي بنتيجة CI/artifact ثم CI جديد على report-bearing HEAD النهائي.
- لا يزال Prompt 6 PARTIAL حتى QA الهاتف وSAF provider الفعلي وOpenList live ضمن Prompt 17.



## تدقيق Prompt 8 بعد مراجعة كود الاستعادة — 2026-12-09

بمقارنة `BackupManager.kt` و`ScanDatabase.kt` مع Prompt 8 (بنود أنواع النسخ/manifest/الأمان/الاستعادة/الاختبارات):

- **معلومات الحساب:** export يحفظ name/url/tier فقط؛ protected/active غير موجودين في manifest. يلزم توثيق قرار صريح وحفظ ما يلزم من metadata غير السرية، مع عدم تصدير token/session.
- **معرفات القواعد:** Incremental collection replacement لا يحفظ IDs الأصلية لقواعد automation رغم أن item results تحمل ruleId.
- **Recent files:** export/import لا يحفظ label/kind في جدول recent_files.
- **فشل الإدخال:** عدة insertWithOnConflict نتائجها غير مفحوصة؛ قد لا يتحول rowId=-1 إلى exception، وبالتالي خطر restore ناقص دون rollback.
- **Manifest:** version/schemaVersion موجودان، لكن appVersion ومعلومات compatibility غير موجودة.
- **التشفير:** لم يظهر مسار encrypted backup أو password validation رغم وجود بند اختبار الملف المشفر وكلمة المرور الخاطئة في Prompt 8.
- **Rollback:** يلزم fault injection بعد تطبيق settings، لا trigger يفشل قبلها فقط.
- **حالة التنفيذ:** هذه findings موثقة في AI-019/#127، الذي يبقى PAUSED / CHANGES_REQUIRED. لا تعتبر Prompt 8 مكتملاً.

## Audit status after AI-018 merge — 2026-12-09

- AI-018 / PR #124 is ACCEPTED and merged at `69452b7cb7910d7f64a606de5212f37616b71c10`. Exact report-bearing HEAD `b23b014d110c5b220b1ccb02c39f741a449529f1`; CI [48298139712](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48298139712) SUCCESS (Lint, Unit/Robolectric, Debug APK/artifact).
- Main CI after the merge, [48300036401](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48300036401), SUCCESS including signed Release APK.
- Prompt 6 remains PARTIAL for remote scanner/service end-to-end resume and real-device/live SAF/OpenList QA.
- Prompt 8 remains PARTIAL. AI-019 / PR #127 is ACTIVE / CHANGES_REQUIRED; its findings and reactivation are recorded in Issue #77. Required coverage includes account metadata/token safety, automation rule IDs/results, recent_files metadata, fail-fast inserts, manifest compatibility, encrypted backup/wrong-password/tamper, and rollback after settings apply.
- Reuse AI-018 AtomicBackupFileWriter. Do not treat a green CI run as acceptance of Prompt 8 or as evidence of live device/server QA.


---

## Compliance audit addendum — 2026-12-10

### Prompt 0 / KH-003
- PR #136 remains CHANGES_REQUIRED. Filtering must be asserted against actual rendered entries, IME submit must be observed, 14dp card spacing must be restored, and report/PR metadata must match the final HEAD and CI.

### Prompt 7 / KH-004
- PR #137 contains account-scoped transactional cleanup and a DB-level active-scan guard that includes TEMP, Paused and Interrupted states. UI deletion is blocked during active scans and provides Arabic/English feedback.
- CI #48506122613 failed one database test because the test fixture left account A's scan active before deletion. This is a fixture issue to correct without weakening production protection. Prompt 7 remains PARTIAL until exact-head CI and independent review pass.

### Prompt 14 / AI-027 / AI-028
- AI-027 / PR #91: eight DB tests and deterministic timestamp update reviewed positively; exact report-bearing HEAD 21e295fd831a8f4a3589cea8ef06617240be3f32 passed CI #48506354204. The report still contains a stale pending-CI sentence; a correction and new exact-head CI are required before acceptance.
- AI-028 / PR #99: remains CHANGES_REQUIRED for actual scroll range/interaction and lifecycle/recreation/teardown observability.

### Prompt 17
- NOT STARTED. CI/Robolectric does not establish physical-device, real SAF-provider, live OpenList, upgrade/install or external-player behavior. These remain NOT_RUN until actually executed.


---

## Latest evidence update — 2026-12-10

- Main HEAD `9f9d9814ebe724eaa01df1dfc320c6437568d034`; post-merge CI #48507248753 SUCCESS, including Lint, Unit/Robolectric, Debug APK and Signed Release APK.
- AI-027 / PR #91: report correction HEAD `1c574766e781a303dd864ce5bd367a1ff76a607a`; CI #48508201743 SUCCESS; artifact #16384658309 (3,858,690 bytes; SHA-256 2ac8308b20cebeafe1677af16318b6a7ac6133d501c90d0003843d6fa2f62660). Branch remains 22 ahead / 2 behind; current-main merge and another exact-head CI remain required before Salem's acceptance.
- KH-004 / PR #137: report-bearing HEAD `7263acbde8250a822701f7b2d1d08fb602783762`; CI #48508293946 SUCCESS; artifact #16384839781 (3,855,514 bytes; SHA-256 611bc1de6d52f2811e376d209452a187cff3b4d7861e907278711ea149d18ea2). Branch remains 11 ahead / 2 behind; merge current main and rerun CI before acceptance.
- AI-028 / PR #99 and KH-003 / PR #136 remain CHANGES_REQUIRED. Prompt 17 remains NOT STARTED.
- No real-device, live SAF-provider, or live OpenList QA is claimed.


---

## Latest live-state correction — 2026-12-10 (supersedes earlier dated snapshots)

### Verified base and main
- Current `main`: `9f9d9814ebe724eaa01df1dfc320c6437568d034`.
- Post-PR-142 main CI #48507248753: SUCCESS (Lint, Unit/Robolectric, Debug APK and Signed Release APK).
- The entries below are PR-head checks; Signed Release is skipped in Draft PR workflows and is not claimed as passing there.

### Ali — Favorites/Recent and Dashboard/More
- **AI-027 / PR #91:** synchronized report-bearing HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`, 24 commits ahead / 0 behind main. CI #48509430396 SUCCESS on that exact HEAD; Android scope guard, Lint, Unit/Robolectric, Debug APK and artifact upload PASS; Signed Release SKIPPED. Artifact #16385551643 (3,857,925 bytes). Code review is positive and test-only. However, the report still ends with a stale pending-CI statement and does not record this run/artifact. Status **UNDER_PRIMARY_REVIEW** until Ali corrects the report and PR body and CI passes on the resulting final report-bearing HEAD.
- **AI-028 / PR #99:** synchronized report-bearing HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`, 30 ahead / 0 behind. CI #48509437529 SUCCESS on exact HEAD; scope guard, Lint, Unit/Robolectric, Debug APK and artifact upload PASS; Signed Release SKIPPED. Artifact #16385234157 (3,869,147 bytes). Actual compact Dashboard/drawer scroll range and scroll interaction, Footer visibility, and observable teardown failures are now covered. Activity pause/resume is covered, but recreation is not; Ali must add recreation coverage or document evidence-based non-applicability. Report/PR metadata also need current run/artifact correction. Status **CHANGES_REQUIRED**.
- **AI-019 report correction / PR #144:** one documentation file only, HEAD `d2168872d46fc03348855951d3a8065e1a2047df`. CI #48511023694 was IN_PROGRESS at this snapshot. It appends the accepted/merged PR #127 decision and CI evidence without deleting the old historical block. Wait for exact-head CI, then record its outcome and rerun CI on the final report-bearing HEAD if the report changes.

### Khaled — Offline Index and Logs extraction
- **KH-004 / PR #137:** synchronized HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`, 14 ahead / 0 behind main. CI #48510909204 SUCCESS on exact HEAD; Lint, Unit/Robolectric, Debug APK and artifact upload PASS; Signed Release SKIPPED. Artifact #16386357729 (3,856,472 bytes). Independent code review is positive: active-scan guard covers Running/Paused/Interrupted including TEMP; deletion checks again inside the SQLite transaction; child rows are removed by run_id; account isolation and bilingual UI are tested. The KH-004 report still records the previous CI/HEAD and PR body still describes INDEXING-only behavior. Khaled must update report and PR body to exact current HEAD/run/artifact and precise active states, then run CI on the final report-bearing HEAD. Status **UNDER_PRIMARY_REVIEW**, not accepted.
- **KH-003 / PR #136:** still **CHANGES_REQUIRED**, 6 ahead / 9 behind main. Findings remain real query/filter result assertions, IME submit callback, restoring 14dp bottom spacing, and report/PR synchronization. KH-003 and KH-004 both touch MainActivity.kt; Khaled was instructed to pause new KH-003 MainActivity edits until KH-004 is finalized to avoid shared-file overlap. After KH-004 merge, sync current main normally and continue KH-003. No rebase/force-push.

### Salem documentation and historical branches
- **PR #143:** docs-only, 14 files, 27 commits at HEAD `a6c863d955a74bba9125daface31e8ba3d9d3f7d`; compare main: 27 ahead / 0 behind. CI #48510065392 SUCCESS on that exact HEAD (scope guard, Lint, Unit/Robolectric, Debug APK/artifact); artifact #16385761060 (3,851,660 bytes). This addendum creates a new docs HEAD, so CI must run again on the final PR head before merge.
- PR #140 remains 28 ahead / 9 behind; historical PR #134/#135 and branches #71/#83/#113/#122 remain preserved for unique-content reconciliation. Do not merge stale snapshots or delete historical refs.
- **Prompt 17 remains NOT STARTED.** Physical Android device, live SAF provider, live OpenList, install/upgrade/restore and external-player QA remain **NOT_RUN**.

### Review authority
- Green CI is necessary but not sufficient. No code PR is ACCEPTED or MERGED by this status update.
- Salem retains independent review, acceptance and merge authority. Preserve historical entries; this dated correction is the current operational reference.


---

## Live correction — 2026-12-10 (current operational state)

- main `9f9d9814ebe724eaa01df1dfc320c6437568d034`; post-merge CI #48507248753 SUCCESS.
- AI-027/#91: HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`; CI #48509430396 SUCCESS; artifact #16385551643. 24 ahead / 0 behind. Code review positive; report/PR metadata still stale, so UNDER_PRIMARY_REVIEW until report correction and exact final-head CI.
- AI-028/#99: HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`; CI #48509437529 SUCCESS; artifact #16385234157. 30 ahead / 0 behind. Compact scroll and teardown findings addressed; pause/resume exists but recreation still needs test or evidence-based non-applicability. CHANGES_REQUIRED.
- KH-004/#137: HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`; CI #48510909204 SUCCESS; artifact #16386357729. 14 ahead / 0 behind. Code review positive; report and PR body still need exact HEAD/run/artifact correction and final report-bearing CI. UNDER_PRIMARY_REVIEW.
- KH-003/#136: CHANGES_REQUIRED, 6 ahead / 9 behind; fix query/filter result assertions, IME submit callback, 14dp spacing and report/PR sync. Pause MainActivity edits while KH-004 is finalized because both tasks touch that file.
- PR #144: AI-019 post-merge report correction, docs-only; HEAD `d2168872d46fc03348855951d3a8065e1a2047df`; CI #48511023694 was IN_PROGRESS at this snapshot.
- PR #143: docs-only HEAD `a6c863d955a74bba9125daface31e8ba3d9d3f7d`; CI #48510065392 SUCCESS, artifact #16385761060. Current correction appended here creates a new head and requires another CI before merge.
- PR #140 remains 28 ahead / 9 behind. Preserve historical PR #134/#135 and #71/#83/#113/#122; do not merge stale snapshots or delete refs.
- Prompt 17 NOT STARTED; real-device, SAF-provider, OpenList-live and install/upgrade QA remain NOT_RUN. No code PR is accepted or merged by this update; Salem retains final authority.


---

## Newest live correction — 2026-12-10

- PR #143 previous docs HEAD `ff3e5820c3ff284e4c4d62103b2076ada7c6d1fd`: CI #48512731229 SUCCESS; artifact #16385927932 (3,855,031 bytes; SHA-256 `192637f3ae0bfd6f45fdb9e4d823b6ff049201de8bbaf8bc52bf8fd88eb2da3c`). This correction creates a new docs HEAD requiring fresh CI.
- AI-021 / PR #145 / Prompt 10: HEAD `f0ea45cca52bba9451fc0519709732a33f730356`; CI #48511982263 SUCCESS; artifact #16387667052 (3,853,126 bytes; SHA-256 `335b501ba5d8203c61e03d4294fb1082f9efa2350975f1db572994051d490921`). Code review positive, test-only, 3 ahead / 0 behind. Report/PR metadata still need exact CI correction and final report-bearing CI. AI-021 report must explain mapping: queue item AI-020 / Prompt 9 is attributed to PR #108 in the report, but PR #108 historically says AI-016 / Prompt 9. Map queue acceptance criteria explicitly; preserve historical IDs; do not silently skip AI-020.
- AI-019 report correction / PR #144: HEAD `d2168872d46fc03348855951d3a8065e1a2047df`; CI #48511023694 SUCCESS; artifact #16387206167 (3,855,337 bytes; SHA-256 `018eaa0347547afb62879f63a49ae7b3975db2b5105c95672292a24b0adcb5b6`). Report still needs this run recorded and another CI.
- AI-027/#91: HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`; CI #48509430396 SUCCESS; artifact #16385551643. Report still stale; UNDER_PRIMARY_REVIEW.
- AI-028/#99: HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`; CI #48509437529 SUCCESS; artifact #16385234157. Compact scroll and teardown findings addressed; recreation still requires test or evidence-based non-applicability; report stale; CHANGES_REQUIRED.
- KH-004/#137: HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`; CI #48510909204 SUCCESS; artifact #16386357729. Code review positive; report/PR body stale; UNDER_PRIMARY_REVIEW.
- KH-003/#136 remains CHANGES_REQUIRED; pause MainActivity edits until KH-004 is finalized due shared-file overlap, then sync current main and fix query/filter, IME and 14dp findings.
- PR #140 28 ahead / 9 behind; preserve historical PR #134/#135 and #71/#83/#113/#122. Prompt 17 NOT_STARTED; live device/SAF/OpenList/install/upgrade QA NOT_RUN. No code PR accepted/merged; Salem retains final authority.


---

## تصحيح الحالة الحية — 2026-12-10 (بعد مراجعة سالم الساعة 09:30 UTC)

**المرجع التشغيلي:** main = `9f9d9814ebe724eaa01df1dfc320c6437568d034`. CI بعد دمج PR #142، run [48507248753](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48507248753)، SUCCESS: Lint وUnit/Robolectric وDebug APK وSigned Release APK. لا يوجد تغيير على main منذ ذلك التحقق.

### علي — المراجعة والتسليم
- **AI-021 / Prompt 10 / PR #145:** فرع `ai/ali/prompt-10-analytics-accuracy-lifecycle`، أحدث HEAD مرصود `148c150e1ffc49cbc44772008af2b7dbc61cde25`. CI [48516390393](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48516390393) IN_PROGRESS على هذا الرأس؛ لا تسجل PASS قبل اكتماله. آخر مراجعة سالم للكود إيجابية، والـ diff اختبار + تقرير فقط. تم توثيق تسوية AI-020/Prompt 9 مع PR #108 التاريخي (AI-016/Prompt 9)، مع الحفاظ على أرقام السجل التاريخية. يبقى AI-021 SUBMITTED / UNDER_PRIMARY_REVIEW حتى نجاح CI على أحدث تقرير.
- **AI-027 / PR #91:** HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`، CI [48509430396](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48509430396) SUCCESS، Artifact #16385551643. المراجعة البرمجية إيجابية لشريحة اختبارات قاعدة البيانات؛ لا قبول بعد لأن تقرير علي ووصف PR يحتاجان تحديثاً يثبتان run/artifact النهائيين ثم CI على exact report-bearing HEAD.
- **AI-028 / PR #99:** HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`، CI [48509437529](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48509437529) SUCCESS، Artifact #16385234157. تم إثبات scroll range والتفاعل وظهور Footer ومعالجة teardown وpause/resume؛ لا يوجد اختبار Activity recreation حتى الآن. الحالة CHANGES_REQUIRED حتى إضافة اختبار أو تبرير موثق مبني على دليل، وتحديث التقرير/PR وCI على الرأس النهائي.
- **AI-019 report correction / PR #144:** تقرير فقط، HEAD `d2168872d46fc03348855951d3a8065e1a2047df`، CI [48511023694](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48511023694) SUCCESS، Artifact #16387206167. يبقى التحقق من أن التقرير ووصف PR يعكسان نتيجة CI الصحيحة على exact HEAD؛ لا تغيير في كود Prompt 8 بهذا PR.

### خالد — حدود الملكية والمراجعة
- **KH-004 / Prompt 7 / PR #137:** HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`، CI [48510909204](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48510909204) SUCCESS، Artifact #16386357729. المراجعة البرمجية إيجابية لحارس active scan الذري وحالات TEMP/Paused/Interrupted وعزل الحسابات؛ يلزم التأكد من تطابق التقرير ووصف PR مع HEAD/run/artifact الحالي قبل قرار القبول.
- **KH-003 / PR #136:** CHANGES_REQUIRED. تبقى اختبارات query/filter الفعلية وIME submit واستعادة 14dp spacing وتحديث التقرير/PR. تعديلات MainActivity متوقفة حتى إنهاء KH-004 لتجنب تداخل الملكية؛ لا يبدأ KH-005 قبل قرار سالم.

### توثيق سالم وبوابات المشروع
- **PR #143:** فرع سالم `ai/salem/prompt-0-status-audit-2026-12-10`، HEAD السابق `bdae8af29b0a2398b26989eb5e038d0005d2ed46`، 14 ملفاً توثيقياً، CI [48513928148](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48513928148) SUCCESS على ذلك الرأس، Artifact #16389180158. أُضيف هذا التصحيح اللاحق بسبب تحديثات علي بعد ذلك؛ يلزم CI جديد على HEAD الناتج قبل الدمج.
- PR #140 و#134/#135 و#71/#83/#113/#122 تبقى محفوظة حتى تسوية المحتوى الفريد؛ لا حذف للفروع أو التقارير التاريخية ولا دمج snapshots قديمة.
- **Prompt 17: NOT STARTED.** اختبار هاتف فعلي وSAF provider حي وOpenList live والترقية/الاستعادة الواقعية ومشغل خارجي: NOT_RUN/DEFERRED. لا يعتبر CI أو Robolectric بديلاً عنها.
- لا يوجد قبول أو دمج لأي PR برمجي ضمن هذا التحديث. سالم يحتفظ بقرار ACCEPTED / CHANGES_REQUIRED / REJECTED والدمج النهائي.


---

## تصحيح مرجع Artifact لتشغيل توثيق سالم — 2026-12-10

[VERIFIED] اكتمل CI #48516914490 بنجاح على exact HEAD `0c362ac465ec403c1b14d0c7465a94ffbafe00df`: Android scope guard وLint وUnit/Robolectric وDebug APK ورفع artifact PASS؛ Signed Release SKIPPED لأن الحدث pull_request.
- **Artifact الصحيح:** #16391466868، الاسم `samavod-debug-58e6188961d991ec43b59a6a1afd5cdead8c8739`، الحجم 3,854,777 bytes.
- أي رقم Artifact مختلف أُدرج في ملحق هذه المراجعة قبل التحقق من API كان غير صحيح؛ هذا التصحيح هو المرجع المعتمد ولا يحذف السجل التاريخي.
- أُضيف هذا الملحق التوثيقي بعد تشغيل CI، ولذلك يلزم CI جديد على exact report-bearing HEAD الناتج قبل الدمج.

## تحديث الحالة بعد دمج KH-004 — 2026-12-10

- main = af8588652b978bac1f13c7e2c2750d7350774871؛ main CI #48521640724 SUCCESS مع Lint وUnit/Robolectric وDebug APK وSigned Release APK.
- KH-004 / PR #137: ACCEPTED/MERGED، merge SHA af8588652b978bac1f13c7e2c2750d7350774871. Debug artifact #16391998792، Release artifact #16392361648.
- KH-003 / PR #136: HEAD 8fa5d7a9dce77957d76e415ed5091c603faac568؛ CI #48519779227 SUCCESS؛ artifact #16390799479. المراجعة البرمجية إيجابية مبدئياً، لكن الفرع يحتاج دمج main الحالي ثم CI جديد وتحديث تقرير KH-003.
- KH-005 / PR #146: تحليل فقط، HEAD 7d3df41289bae18187e1689db1e31ee9264d8c1c؛ CI #48521623851 SUCCESS؛ artifact #16393421050. لا كود ولا تفويض لتعديل MainActivity.
- AI-021/#145: HEAD 12b5974355953f145c73a0add34d52114cc2b1b2؛ CI #48521120535 SUCCESS؛ artifact #16392965933.
- AI-027/#91: HEAD c1498de00f904e724986fc0d683385e6f3575a67؛ CI #48521133747 SUCCESS؛ artifact #16391701983.
- AI-028/#99: HEAD b234d71668f8548fe644a30780648f66f94beacd؛ CI #48521142286 SUCCESS؛ artifact #16393210586.
- فروع علي الثلاثة مبنية على main السابق وتحتاج مزامنة current main بدمج عادي ثم CI نهائي. لا قبول أو دمج قبل مراجعة سالم.
- Prompt 9 ما زال مفتوحاً: Grid والبحث/الفرز العام موجودة؛ thumbnail rendering وبحث/فرز تفاصيل المسلسل واختبارات التشغيل/الفشل ما زالت فجوات. لا يوجد addedAt في FileItem/RemoteEntry؛ التاريخ المعروض هو modified.
- Prompt 17 NOT STARTED؛ جهاز فعلي وSAF/OpenList live وتشغيل وسائط وترقية/استعادة APK NOT_RUN/DEFERRED.


## تدقيق امتثال قرار 2026-12-10

تم فصل Prompts 0–16 (تنفيذ + automated CI gates) عن Prompt 17 (final QA/verification only). لا يسمح باختبار هاتف فعلي أو SAF/OpenList live أو playback أو install/upgrade/restore على جهاز قبل Prompt 17. لا يسمح بميزة جديدة أو redesign في Prompt 17؛ كل finding يرجع لمالك Prompt الأصلي في PR إصلاح مستقل. توزيع P1–P5 والملكية والفروع والتقارير في `docs/AI_WORK_ASSIGNMENTS.md` وIssue #77. لا يُعد CI الأخضر وحده قبولاً؛ سالم يراجع diff كاملاً وexact-head CI والأمان وحفظ البيانات قبل الدمج.


## تصحيح الحالة التشغيلية — 2026-12-11 بعد دمج AI-030

[VERIFIED] main أصبح عند `517b0ed728014fe754e48c53efd85c2adda0bb53` بدمج PR #159. CI post-merge run `48742113144` كان IN_PROGRESS عند إعداد هذا التحديث؛ لا تسجل نجاح main بعد الدمج حتى يكتمل على هذا SHA.

### AI-030 / PR #159 — ACCEPTED / MERGED ضمن نطاق معزول
- Exact report-bearing HEAD قبل الدمج: `0f3d7f003843ffbae82eac81a5d5dc98762937a3`.
- CI #1134 / run `48737199045`: SUCCESS على exact HEAD؛ scope guard وAndroid Lint و9 JVM + 9 Robolectric وDebug APK وartifact upload PASS.
- Artifact #16496534312، 3,907,123 bytes، SHA-256 `c85f329461fa05fb156c7b145073b117175714828a62a26bec82db759f23aa2e`.
- Merge SHA: `517b0ed728014fe754e48c53efd85c2adda0bb53`. الملفات الخمسة كانت محصورة في FileManagerUiPresentation/Renderer واختباراتهما وتقرير علي. لم يتغير MainActivity أو API/Repository/DB أو ملفات خالد.
- القبول محدود بطبقة UI/presentation مستقلة؛ لا production wiring أو live OpenList/SAF/device QA. تكامل Prompt 2 ما زال ينتظر KH-014 ونقطة ربط مصرحاً بها.

### P1 — لا يزال مفتوحاً
- KH-013 / PR #155: exact report-bearing HEAD `61e852b44762c8288a5ac3916c6924f6852892df`; CI run `48737280798` SUCCESS، artifact #16496954912 (3,898,313 bytes). إصلاح negative/null/zero موثق ومراجع. لكن الفرع لا يزال متفرعاً من merge-base `26b03c9b2180b562bacf830dcfcd2632d6c4f561` وليس main الحالي؛ يلزم normal merge لـmain `517b0ed728014fe754e48c53efd85c2adda0bb53` ثم تحديث PR/report وCI جديد على exact final HEAD.
- AI-029 / PR #156: exact report-bearing HEAD `7e026d97e3fc03ebd66144b37e2551fb8d9ff421`; CI run `48737503625` SUCCESS، artifact #16496863931 (3,906,318 bytes). إصلاح stale active-account والاختبار موجودان، وBackup route موثق. الفرع أيضاً مبني على merge-base `26b03c9...`؛ يلزم normal merge لـmain `517b0ed728014fe754e48c53efd85c2adda0bb53` ثم PR/report refresh وCI جديد على exact final HEAD.
- لا merge لأي من #155/#156 قبل المزامنة والمراجعة النهائية.

### P2
- SA-001 مقبول ومدمج في main عند `202a7228...`.
- AI-030 مدمج كمكوّن مستقل فقط.
- KH-014 (File Manager core: browsing/path/breadcrumb/pagination/stale-request/cancellation) لم يكن له فرع نشط عند آخر فحص؛ لم يبدأ بعد. لا يبدأ تكامل production أو Prompt 3 قبل إغلاق بوابة P1 وترتيب الملكية.

### QA والقيود
- Prompt 17: NOT STARTED. الهاتف الفعلي وSAF provider الحي وOpenList الحي وتنزيل/تشغيل الوسائط والترقية/الاستعادة: NOT_RUN/DEFERRED.
- Signed Release في PR workflows: SKIPPED بصورة متوقعة، وليس PASS.
- لا تغيير في applicationId/namespace/version/signing/DB schema أو بيانات المستخدم ضمن PR #159.


## تصحيح الحالة التشغيلية — 2026-12-11 بعد دمج AI-031

[VERIFIED] أصبح main عند `fb6b6756399bdef864a46080d22e61e81a2d6d9f` بعد دمج PR #161. اكتمل Main CI #1184 / run `48753877228` بنجاح على SHA نفسه: Scope Guard وAndroid Lint وUnit/Robolectric وDebug APK/artifact وSigned Release APK كلها PASS.
- Debug artifact #16504109048: 3,910,855 bytes، SHA-256 `e403604b55e42d66c7dc65330cb4a7bd23e94bfd2a0793908686b185744b1a92`.
- Release artifact #16503743630: 2,686,777 bytes، SHA-256 `615bcbb12a4d2964aa0826cd143b50bef367f873b372f63b841bc3bc05f00cba`.

### AI-031 / PR #161 — ACCEPTED / MERGED بنطاق اختبار مستقل
- Exact report-bearing HEAD قبل الدمج: `9dbddc2d9c882549fffcd4dff77e946ad6432e10`.
- CI #1158 / run `48750083081`: SUCCESS على exact HEAD؛ Scope Guard وLint وUnit/Robolectric وDebug APK ورفع artifact PASS. Signed Release SKIPPED لحدث pull_request.
- Merge SHA: `fb6b6756399bdef864a46080d22e61e81a2d6d9f`.
- القبول محدود بملف اختبارات Robolectric وتقرير علي؛ لا يعد اكتمال Prompt 4 ولا اعتماد lifecycle النهائي. KH-016 ما زال dependency للتكامل الإنتاجي. لا هاتف فعلي أو OpenList/SAF حي.

### حالات التسليم النشطة
- **KH-013 / PR #155:** تمت مزامنة main بدمج عادي إلى الفرع عبر PR sync #163؛ merge commit `6a5e2a3ef1d7be8622b0c4ffab67e1613fca2d1f`. المقارنة بعد المزامنة 29 ahead / 0 behind، والـdiff محصور في DashboardData.kt واختباراته وتقرير خالد. CI #1189 / run `48754951093` أُلغي أثناء تزامن الفرع؛ يلزم CI جديد على exact report-bearing HEAD بعد تحديث التقرير. الحالة SUBMITTED / UNDER_PRIMARY_REVIEW؛ لا قبول أو دمج بعد.
- **AI-029 / PR #156:** تمت مزامنة main بدمج عادي عبر merge commit `66e4038c0d3e2b3adb1e9c5eb820ce736d1922cf`؛ المقارنة 30 ahead / 0 behind، والـdiff خمسة ملفات علي المصرح بها. CI #1186 / run `48754577116` كان IN_PROGRESS عند آخر تحقق على report-bearing HEAD `05b544a50afe939b2fc1e5894f9c3eba5656f59c`. [CHANGES_REQUIRED] Renderer يعيد رسم Dashboard header/status/account وOperations Center الموجودة في MainActivity.home؛ طلب سالم حذف هذه العناصر والإبقاء على metrics/shortcuts فقط. لا adapter أو Activity wiring.
- **SA-002 / PR #162:** تمت مزامنة main بدمج عادي عبر merge commit `1d75b5d73aa06b83fe3e0368dd6bead57deb1d6f`؛ المقارنة 32 ahead / 0 behind، والـdiff تسعة ملفات allowlist فقط. CI #1190 / run `48755104638` كان IN_PROGRESS على exact synchronized HEAD. CI #1180 نجح على predecessor pre-sync HEAD `d70373e915c7dd7d606316aa5db63912a972775d` بعد إصلاح visibility؛ لا يُنقل هذا النجاح إلى رأس المزامنة.

### قيود المشروع
- لا يُعد Prompt 1 مكتملاً قبل قبول KH-013 وAI-029 وإغلاق فجوة production adapter/wiring ضمن allowlist معتمدة.
- Prompt 2 لا يزال يحتاج KH-014 core browsing/pagination/cancellation ثم seam تكامل.
- Prompt 3 / SA-002 تحت المراجعة؛ لا دمج قبل CI exact final HEAD ومراجعة الكود والاختبارات ومخاطر الحذف.
- Prompt 17 لم يبدأ؛ الهاتف الفعلي وSAF/OpenList الحي وplayback/install/upgrade/restore NOT_RUN/DEFERRED.
- Signed Release SKIPPED في PR workflows لا يعني PASS؛ main run #1184 وحده شمل Signed Release PASS.

## تحديث التشغيل بعد دمج AI-031 — 2026-12-11

[VERIFIED] أحدث main هو `fb6b6756399bdef864a46080d22e61e81a2d6d9f` بعد دمج AI-031 / PR #161. اكتمل Main post-merge workflow run `48753877228` بنجاح على هذا SHA.

### AI-031 / PR #161
- مدمج في main عند `fb6b6756399bdef864a46080d22e61e81a2d6d9f`.
- النطاق: ملف Robolectric test مستقل وتقرير علي فقط؛ لا تغييرات إنتاجية ولا تعديل لعمليات retry/cancel نفسها.
- Prompt 4 لم يكتمل؛ تكامل lifecycle لا يزال ينتظر KH-016.

### P1 — Prompt 1
- KH-013 / PR #155: [VERIFIED] تمت مزامنة الفرع مع main الحالي بدمج عادي؛ compare 31 ahead / 0 behind، والـdiff محصور في `DashboardData.kt` و`DashboardDataTest.kt` وتقرير خالد. HEAD الحالي `8cfcbfe9343fa8e7e2dc84187d261d83bc964c71`. CI run `48756054085` IN_PROGRESS على exact HEAD. لا قبول حتى اكتمال CI ومراجعة سالم.
- AI-029 / PR #156: [VERIFIED] تمت مزامنة الفرع مع main بدمج عادي عبر `66e4038c0d3e2b3adb1e9c5eb820ce736d1922cf`; compare 30 ahead / 0 behind والـdiff محصور في الملفات الخمسة المصرح بها. CI run `48754577116` SUCCESS على exact HEAD `05b544a50afe939b2fc1e5894f9c3eba5656f59c`; Debug artifact `16507150148`، 3,936,513 bytes. علي طُلب منه تسجيل هذا الدليل في تقريره ثم تشغيل CI جديد على report-bearing HEAD. القبول الحالي للشريحة المعزولة فقط؛ لا production adapter أو Activity wiring، ولا إغلاق كامل لـPrompt 1.
- لا merge لأي PR من P1 قبل تحديث التقرير وPR metadata إلى exact report-bearing HEAD، CI النهائي، ومراجعة سالم.

### SA-002 / PR #162
- [VERIFIED] تمت مزامنة الفرع مع main الحالي بدمج عادي؛ sync commit `1d75b5d73aa06b83fe3e0368dd6bead57deb1d6f`، compare 32 ahead / 0 behind.
- تم تصحيح newline غير المقصود في بطاقة Largest Files؛ لا يبقى هذا التعديل الجانبي في diff.
- CI run `48755104638` SUCCESS على code/sync HEAD `1d75b5d73aa06b83fe3e0368dd6bead57deb1d6f`; artifact `16508105220`، 3,928,835 bytes.
- report-bearing HEAD الحالي `0f0fe8b0a02bef09f07b028805a689c3320ce300`; CI run `48756114660` IN_PROGRESS. لا قبول أو دمج حتى اكتماله ومراجعة diff النهائية.

### Prompt 2 وQA
- SA-001 / PR #157 وAI-030 / PR #159 مدمجان ضمن النطاق المحدود المسجل سابقاً.
- KH-014 (File Manager core browsing/path/breadcrumb/pagination/stale-request/cancellation) لم يبدأ بعد؛ لا production wiring حتى تحديد seam وallowlist.
- KH-016 lifecycle لم يبدأ بعد؛ AI-031 لا يغلقه.
- Prompt 17: NOT_STARTED. الهاتف الفعلي وSAF/OpenList الحي وتنزيل/تشغيل الوسائط وinstall/upgrade/restore: NOT_RUN/DEFERRED.
- Signed Release في PR workflows: SKIPPED وليس PASS.
- سجل التنسيق الرسمي: [GitHub Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77).

## تصحيح مراجعة AI-029 بعد التحقق من Home الحالي — 2026-12-11

[VERIFIED] تمت إعادة قراءة `MainActivity.home()` في current main `fb6b6756399bdef864a46080d22e61e81a2d6d9f`:
- `activeOps` هو عدد العمليات ذات الحالات Running + Waiting + Paused، وليس Running وحدها.
- `duplicateCount` مصدره `db.remoteDuplicateCountAll() + db.localDuplicateCount()`، ويظهر كـDuplicate groups metric في Home.

[CHANGES_REQUIRED] أُعيد توجيه علي في PR #156 وIssue #77 لتصحيح الشريحة قبل القبول:
1. Active Operations metric يساوي مجموع Running + Waiting + Paused فقط عندما تكون القيم الثلاث كلها معروفة وغير سالبة؛ وإلا Unavailable. تبقى العدادات المستقلة منفصلة.
2. إعادة Duplicate groups metric عبر `duplicateGroupCount: Int?` كمدخل UI/fixture فقط؛ لا يضاف إلى عقد KH-013 / DashboardData ولا ينفذ استعلاماً جديداً هنا.
3. Renderer يرسم metrics وshortcuts فقط؛ إزالة header/title+refresh وstatus/account summary وOperations Center summary card لأنها عناصر host-owned موجودة بالفعل في Home.
4. لا تعديل MainActivity ولا adapter أو production wiring. الاختبارات والتقرير وPR وCI يجب تحديثها بعد التصحيح.

CI run `48754577116` SUCCESS على HEAD السابق `05b544a50afe939b2fc1e5894f9c3eba5656f59c`، لكنه لا يغطي التصحيحات المطلوبة أعلاه. AI-029 ما زال CHANGES_REQUIRED، ولا يقفل Prompt 1.

## آخر تحديث لحالة PRs بعد اكتمال مراجعة الوثائق — 2026-12-11

- KH-013 / PR #155: report-bearing HEAD الحالي `5656728dbb6153105c473f46922e0e40a2e723d7`. CI على هذا الرأس كان CANCELLED ثم طلب سالم rerun؛ آخر حالة GitHub: PENDING. CI السابق `48756054085` PASS على predecessor `8cfcbfe...` فقط ولا يغطي التقرير الحالي. المزامنة مع main مكتملة، diff ثلاثة ملفات فقط. لا قبول قبل نجاح exact-head rerun.
- AI-029 / PR #156: HEAD `05b544a50afe939b2fc1e5894f9c3eba5656f59c`، CI `48754577116` PASS على هذا الرأس، لكنه لا يغطي ملاحظات سالم الأحدث. الحالة CHANGES_REQUIRED: Active Operations = Running+Waiting+Paused عندما تكون القيم الثلاث صالحة، وDuplicate groups يبقى metric UI host-owned (لا يدخل KH-013)، وRenderer يقتصر على metrics/shortcuts بإزالة header/status/account/Operations cards. لا merge.
- SA-002 / PR #162: report-bearing HEAD `140e562d0fb29d53bf9c10152337c596c906ed62`; CI `48757628609` IN_PROGRESS. 23 اختباراً مخصصاً (7 local policy + 6 local engine + 10 cloud policy). تم إزالة preflight الذي كان قد يوقف Cloud batch عند أول فشل، وأضيف executor واختبارا استمرار/إلغاء.
- Documentation PR #160: exact report-bearing HEAD `d05c049add3deece3f9226c8e440fc54986861fa`; CI `48756872388` SUCCESS، Debug artifact `16507317705` (3,910,457 bytes)، Signed Release SKIPPED في pull_request. PR diff 12 ملفاً وثائقياً، 0 behind current main.
- لا يغير هذا التحديث قرار القبول أو الملكية؛ لا self-approval ولا دمج لأي PR تطبيقي قبل مراجعة سالم النهائية.


## Latest verified handoff — 2026-12-11 (supersedes earlier status snapshots)

- main `fb6b6756399bdef864a46080d22e61e81a2d6d9f`; post-AI-031 main CI #1184 / `48753877228` SUCCESS including Signed Release.
- AI-031 / PR #161 ACCEPTED / MERGED as test-only; merge SHA is current main. Prompt 4/KH-016 remains open.
- KH-013 / PR #155: current report-bearing HEAD `2f54ee0bca25b93597c98c7bd979c02a832f0ced`; CI #1230 / `48758822111` IN_PROGRESS. Prior #1217 SUCCESS is on predecessor `5656728...` only. Code review complete for the three-file data contract; acceptance awaits exact-head CI. No production adapter or MainActivity wiring.
- AI-029 / PR #156: HEAD `05b544a50afe939b2fc1e5894f9c3eba5656f59c`; CI #1186 SUCCESS on this old revision. CHANGES_REQUIRED: Renderer metrics+shortcuts only; Active Operations = Running+Waiting+Paused if all valid, else Unavailable; Duplicate groups is UI fixture input only, not KH-013; remove duplicate header/status/account/Operations cards. No MainActivity or production adapter.
- SA-002 / PR #162: current report-bearing HEAD `db68423ac2ec7c8895850f53b2008f59bb3ba70d`; CI #1231 / `48758925554` IN_PROGRESS. Current test inventory is 24 (7 local policy + 7 local engine + 10 cloud policy). Cloud auto-select restricted to hash-confirmed groups; weak name+size matches require manual selection and explicit warning; retained URIs recalculated from existing copies; batch executor continues after per-item failures and propagates cancellation.
- Docs PR #160: prior report-bearing HEAD `76531bfe302e2b732b4eb8fe6cfbf6015f73d501` CI #1229 / `48758457895` SUCCESS; current documentation update will create a new exact-head CI gate.
- KH-014 File Manager core, KH-015 duplicate discovery, KH-016 lifecycle remain not started; SA-001/PR #157 and AI-030/PR #159 merged in their bounded scopes. Prompt 17 NOT_STARTED; live device/SAF/OpenList/playback/install/upgrade/restore NOT_RUN/DEFERRED.

Official coordination and detailed exact-head decisions: GitHub Issue #77. Do not transfer CI success from predecessor commits to newer report-bearing heads.

## أحدث تدقيق امتثال — 2026-12-11 13:36 (+03:00)

- KH-013: contract slice مدمجة ومحدودة بثلاثة ملفات؛ لا تدّعِ اكتمال Prompt 1.
- AI-029: لا امتثال كامل حتى إزالة البطاقات host-owned وتصحيح Active Operations وإعادة Duplicate groups metric UI-only.
- SA-002: code review كشف cancellation mapping edge وتم تصحيحه؛ يلزم CI exact-head ثم report-bearing CI.
- KH-014: لم يبدأ؛ يظل ملف MainActivity محجوزاً لفرع SA-002 حتى الدمج.
- Prompt 17: جميع الاختبارات الواقعية غير منفذة بعد.

## [VERIFIED] أحدث حالة تشغيلية — 2026-12-11 13:36 (+03:00)

- Current `main`: `6e070508a82e29e970ce4ff3181ba72a1c2f9656`.
- Main CI `48760239304`: SUCCESS على SHA نفسه.
- KH-013 / PR #155: MERGED؛ القبول يخص DashboardData contract فقط، ولا يعني اكتمال ربط Dashboard بالإنتاج.
- AI-029 / PR #156: HEAD `d1a37de5c2d701d83f7d203c8d00924182873c23`؛ CI `48760490890` SUCCESS، لكن CHANGES_REQUIRED. ما زال Renderer يرسم header/status/account/Operations cards، Active Operations يستخدم runningCount وحده، وDuplicate groups metric مفقود. راجع أحدث تعليق سالم في PR.
- SA-002 / PR #162: branch `ai/salem/prompt-3-duplicate-safety`، متزامن 50 ahead / 0 behind، diff تسعة ملفات مسموحة. أضيف تصحيح إلغاء Cloud verification واختبار regression؛ 25 اختباراً مخصصاً (7 local policy + 7 local engine + 11 cloud policy). Code HEAD `3ff6d9f33f92de118d2fb43785351f99ed230d1a`؛ CI `48765810159` IN_PROGRESS. التقرير يحتاج ملحقاً بنتيجة هذا التشغيل ثم exact-head CI جديد.
- Docs / PR #160: HEAD الحالي قبل هذا التحديث `c5eee04a11c0dc108290d7f1fd42df68f22dbfed`؛ CI `48760573295` SUCCESS، compare 73 ahead / 0 behind. هذا الملحق ينشئ HEAD جديداً ويستلزم CI جديداً.
- KH-014 / Prompt 2: لم يبدأ. لا تنشئ فرعاً أو تعدل MainActivity قبل إغلاق SA-002 لأنه يملك MainActivity حالياً. بعد دمج SA-002، يبدأ خالد KH-014 وفق allowlist مستقلة. AI-030 ينتظر KH-014.
- KH-015 وKH-016 وKH-017 لم تبدأ؛ Prompt 17 NOT_STARTED.
- Physical device, live SAF/OpenList, playback, install/upgrade/restore: NOT_RUN / DEFERRED إلى Prompt 17.

لا تُحسب نتيجة CI القديمة على SHA سابق نجاحاً للرأس الحالي. لا merge قبل diff كامل وCI exact-head ومراجعة سالم. Issue #77 هو سجل التنسيق الرسمي.

## تدقيق الامتثال الأحدث — 2026-12-11

- KH-013 contract slice مدمجة؛ لا ادعاء بإكمال Dashboard production.
- AI-029 بانتظار CI على report-bearing HEAD؛ لا merge.
- SA-002 اجتاز CI على code HEAD، لكن التقرير الأخير يحتاج CI exact-head ومراجعة مستقلة.
- KH-014 audit accepted: refresh stale fallback، no-progress pagination، host integration tests فجوات مثبتة؛ implementation blocked مؤقتاً بسبب MainActivity ownership.
- Prompt 17 NOT_STARTED؛ جميع الاختبارات الحية NOT_RUN.

## Latest verified operational handoff — 2026-12-11 (after KH-014 audit)

- Current `main`: `6e070508a82e29e970ce4ff3181ba72a1c2f9656`; Main CI `48760239304` SUCCESS on exact SHA.
- KH-013 / PR #155: MERGED. Acceptance is limited to the DashboardData contract; production Dashboard adapter/Activity integration remains incomplete.
- AI-029 / PR #156: current report-bearing HEAD `ab7c7121a4f341ed7653c16300dbd28fdddf4f61`; exact-head CI `48768724423` IN_PROGRESS. The missing enum and assertNull import have been corrected. Earlier failures `48766172367` (DUPLICATE_GROUPS enum) and `48767730049` (assertNull import) remain historical failures on predecessor heads. Targeted tests: 13 Presentation JVM + 4 Renderer Robolectric = 17. No merge before exact-head CI and Salem review.
- SA-002 / PR #162: code HEAD `b0752e5b2ff14ee3f798ed3a189562d1472faa49`; CI `48768247193` SUCCESS (Scope Guard, Lint, Unit/Robolectric, Debug APK/artifact PASS; Signed Release skipped in PR). Artifact #16515670278, 3,944,123 bytes. Added a post-verification checkpoint immediately before cloud deletion and regression coverage. Targeted tests: 26 (7 local policy + 7 local engine + 12 cloud policy). Current report-bearing HEAD `5a4fa53ea848c7f5f89ea8c42f6b2972d3e5e2d3`; exact-head CI `48769091001` IN_PROGRESS.
- KH-014 / Prompt 2: Khaled's read-only audit is ACCEPTED. Verified gaps: (1) refresh clears current listing and refresh failure bypasses stale cache; (2) repeated/empty pages can keep Load more alive without progress; (3) no MainActivity host-integration tests prove breadcrumb/open/parent/refresh/search/load-more/account-switch wiring. Implementation remains NOT_STARTED until SA-002 merges because MainActivity is currently owned by Salem. Proposed allowlist/denylist and tests are recorded in Issue #77.
- SA-001 / PR #157 and AI-030 / PR #159: merged within their bounded scopes; this does not close all Prompt 2 integration requirements. AI-031 / PR #161 is a test-only slice; it does not close KH-016 / Prompt 4.
- KH-015, KH-016, KH-017 remain NOT_STARTED. Prompt 17 remains NOT_STARTED.
- Live SAF/OpenList, physical Android device, playback, install/upgrade/restore remain NOT_RUN / DEFERRED to Prompt 17.
- Docs PR #160 before this refresh: HEAD `c16d0071d226e7e5f6e16fc0a377ef1919bd1cca`, 86 ahead / 0 behind, 15 documentation/report files; CI `48766536615` SUCCESS (Debug artifact #16513608426, 3,922,373 bytes). This new dated refresh creates a new HEAD and requires its own exact-head CI.

No merge is authorized by a green CI alone. Salem retains independent review, acceptance and merge authority; preserve all historical reports, branches and PRs.

## الحالة الحاكمة الأحدث — 2026-12-11 (بعد دمج AI-029 ومزامنة SA-002)

هذه اللقطة هي المرجع التشغيلي الأحدث، وتعلو على أي snapshots أقدم داخل هذا الملف. راجع Issue #77 وGitHub قبل كل تغيير.

- **main:** `719722c945a7e838eb55bc7cff4f19c31be400a5`; Main CI `48769750152` SUCCESS على exact merge SHA، Debug وSigned Release artifacts موجودان.
- **KH-013 / PR #155:** MERGED؛ قبول عقد DashboardData فقط، لا production adapter.
- **AI-029 / PR #156:** ACCEPTED / MERGED عند `719722c945a7e838eb55bc7cff4f19c31be400a5`. القبول خمسة ملفات presentation/renderer/tests/report فقط؛ لا MainActivity wiring، ولا إغلاق Prompt 1 الإنتاجي.
- **SA-002 / PR #162:** UNDER_PRIMARY_REVIEW؛ branch `ai/salem/prompt-3-duplicate-safety`; synchronized code HEAD `1c3707ce4771bc16b6c84f2ec3321413c84acea8`, 56 ahead / 0 behind main. CI `48770915717` SUCCESS؛ Scope Guard/Lint/Unit-Robolectric/Debug artifact PASS، Signed Release SKIPPED. Artifact #16516761962 (3,964,931 bytes). Targeted tests 26 (7 local policy + 7 local engine + 12 cloud policy). أحدث report-bearing HEAD `a1473cd3f95d16318cc5d5993d77c5b3d8f421c8`; exact-head CI `48772610178` IN_PROGRESS. لا قبول/دمج قبل نجاحه والمراجعة النهائية.
- **KH-014 / Prompt 2:** تدقيق خالد read-only مقبول؛ التنفيذ NOT_STARTED ومحجوب فقط عن MainActivity حتى دمج SA-002. الفجوات المؤكدة: refresh stale-cache fallback، pagination no-progress، host/controller integration tests؛ التكليف الكامل ومعايير Prompt 2 في Issue #77.
- **SA-001 / PR #157، AI-030 / PR #159، AI-031 / PR #161:** MERGED ضمن النطاقات المحدودة المسجلة؛ لا يعني ذلك إكمال Prompt 2 أو Prompt 4.
- **KH-015 / KH-016 / KH-017:** NOT_STARTED. **Prompt 17:** NOT_STARTED.
- **QA الواقعي:** هاتف فعلي، SAF/OpenList live، playback، install/upgrade/restore = NOT_RUN / DEFERRED إلى Prompt 17.
- **Docs PR #160:** فرع `ai/salem/status-reconcile-2026-12-11`, base main `719722c945a7e838eb55bc7cff4f19c31be400a5`. HEAD قبل هذا التحديث `d76e9787ebd3802958e3606dfb7af4cdb21ed544`; CI `48771469419` SUCCESS؛ Debug artifact #16516898769 (3,940,445 bytes). تحديث هذه اللقطة ينشئ HEAD جديداً ويستلزم exact-head CI جديداً.
- PRs الوثائق القديمة #158/#153/#140/#135/#134 محفوظة تاريخياً، ليست مهاماً نشطة ولا تُدمج دون reconciliation مستقل.

لا دمج لمجرد CI أخضر. سالم وحده يراجع diff كاملاً، exact-head CI، سلامة البيانات والأمان والتوافق، ويقرر القبول والدمج. لا تحذف فروعاً أو تقارير تاريخية.

## AI-032 / Prompt 5 — تكليف واجهة More المستقلة — 2026-12-11

[SALEM → ALI] Assigned: `ai/ali/prompt-5-more-hub-ui`, base main `719722c945a7e838eb55bc7cff4f19c31be400a5`. Allowlist: MoreHubUiPresentation/Renderer + JVM/Robolectric tests + `docs/ai-reports/ali/AI-032-prompt-5-more-hub-ui.md` فقط. Denylist: MainActivity/Sections/SideDrawer/SideDrawerNavigation وأي production navigation/API/DB/operations logic. الشريحة مستقلة host-consumable ولا تغلق KH-017؛ KH-017 يبقى لمالك التكامل خالد. الحالة ASSIGNED، التنفيذ لم يُتحقق منه بعد. شروط القبول والاختبارات والتنسيق في Issue #77 comment 7619058062.

## لقطة تاريخية قبل دمج SA-002 — 2026-12-11 (تحديث 14:39 +03)

هذه لقطة تاريخية تم تجاوزها باللقطة الحية النهائية في نهاية هذا الملف. المرجع الحي هو GitHub وIssue #77.

- **main:** `719722c945a7e838eb55bc7cff4f19c31be400a5`; CI بعد الدمج `48769750152` SUCCESS على SHA نفسه، مع Debug وSigned Release artifacts.
- **KH-013 / PR #155:** MERGED؛ القبول يخص DashboardData contract فقط، ولا يثبت production adapter.
- **AI-029 / PR #156:** ACCEPTED / MERGED عند `719722c945a7e838eb55bc7cff4f19c31be400a5`؛ خمسة ملفات presentation/renderer/tests/report. Prompt 1 production integration ما زال OPEN.
- **SA-002 / PR #162:** Draft / UNDER_PRIMARY_REVIEW؛ الفرع `ai/salem/prompt-3-duplicate-safety`، report-bearing HEAD `09ebbca377d2cb4feff427b2903217308d92694f`، 61 ahead / 0 behind، وتسعة ملفات allowlist بالضبط. CI `48775481430` على exact HEAD كان IN_PROGRESS عند آخر فحص؛ CI السابق `48774644084` على predecessor `999b9d9efeb33d99f3197ac404d59988e03551be` SUCCESS (Scope Guard/Lint/Unit-Robolectric/Debug artifact PASS، Release SKIPPED). 26 targeted tests: 7 local policy + 7 local engine + 12 cloud policy/executor. لا قبول أو دمج قبل exact-head CI النهائي ومراجعة المخاطر.
- **KH-014 / Prompt 2:** read-only audit ACCEPTED؛ التنفيذ NOT_STARTED حتى دمج SA-002. الفجوات المعتمدة: refresh stale-cache fallback، pagination no-progress termination، وhost/controller integration coverage. كل حالات Prompt 2 الكاملة في Issue #77 comment 7618752640.
- **AI-032 / Prompt 5 UI slice:** ASSIGNED لعلي على فرع جديد `ai/ali/prompt-5-more-hub-ui`؛ حتى 14:39 لم يظهر الفرع بعد. النطاق خمسة ملفات presentation/renderer/tests/report فقط؛ لا MainActivity أو SideDrawer أو navigation wiring. KH-017 يبقى ملك خالد للتكامل؛ AI-032 لا يغلق Prompt 5.
- **SA-001 / PR #157، AI-030 / PR #159، AI-031 / PR #161:** MERGED ضمن النطاقات المحدودة فقط. AI-031 اختبار UI مستقل ولا يغلق KH-016/Prompt 4.
- **KH-015 / KH-016 / KH-017:** NOT_STARTED. **Prompt 17:** NOT_STARTED.
- **الاختبارات الحية:** جهاز فعلي، SAF/OpenList live، playback، install/upgrade/restore = NOT_RUN / DEFERRED إلى Prompt 17.
- **Docs PR #160:** هذا الفرع هو reconciliation للتوثيق فقط؛ بعد هذا التحديث يجب CI على exact report-bearing HEAD قبل الدمج. لا ملفات source/tests/DB/Gradle/Manifest/signing ضمن النطاق.
- **تقارير علي:** تبقى في `docs/ai-reports/ali/` ويملك علي محتواها؛ لا يضاف قرار سالم داخل تقرير علي. قرارات سالم تحفظ في `docs/ai-reports/salem/` وIssue #77.

لا merge لمجرد CI أخضر. سالم وحده يراجع diff وCI exact-head ومخاطر البيانات والأمان ويصدر قرار القبول والدمج. تحفظ الفروع والتقارير التاريخية.

## Current verified operational state — 2026-12-11

- SA-002 / Prompt 3 accepted and merged in PR #162 at 254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23; exact report-bearing CI 48779135484 and post-merge main CI 48780177959 passed.
- 30 targeted tests passed: 9 local policy, 9 local engine, 12 cloud policy/executor.
- Prompt 3 live SAF/OpenList and physical-device validation remains NOT_RUN until Prompt 17.
- KH-014 / Prompt 2 audit accepted; implementation authorized to Khaled, not yet started.
- AI-032 is a bounded presentation slice only; PR #171 remains CHANGES_REQUIRED for accessibility grouping, explicit empty-category test and narrow-screen/scroll test.
- KH-015 waits for KH-014 acceptance; KH-016 and KH-017 remain pending. Prompt 17 NOT_STARTED.



## تصحيح تشغيلي موحد — 2026-12-11 (بعد دمج SA-002 وتحديث main)

[VERIFIED] أحدث main في هذه اللقطة `719722c945a7e838eb55bc7cff4f19c31be400a5`، وMain CI #1184 / run `48769750152` SUCCESS على هذا SHA. SA-002 / PR #162 مدمج عند `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`، وMain CI بعد الدمج #48780177959 SUCCESS على exact merge SHA، ثم دُمج AI-029 / PR #156 ضمن نطاقه المحدود.

- KH-013 وAI-029 مدمجان بعقد البيانات وشريحة presentation فقط؛ ربط Dashboard بالإنتاج ما زال مفتوحاً.
- SA-001 وAI-030 وAI-031 مدمجة ضمن نطاقات محدودة؛ لا يعني ذلك اكتمال Prompts 2 أو 4.
- SA-002 cleanup safety مدمج؛ KH-015 duplicate discovery/orchestration/grouping ما زال مفتوحاً.
- KH-014 مفوض لخالد عبر Issue #77 comment 7620214799، لكن يجب مزامنة أحدث main `719722c...` بدمج عادي في فرعه قبل أي commit؛ لا rebase أو force-push، وانشر exact base/allowlist/denylist وخطة الاختبار على Issue #77.
- AI-032 / PR #171 يبقى Draft / CHANGES_REQUIRED على HEAD `713104ddf8e174ba64a694626efd6cc478f3dab2`. CI #48776743842 SUCCESS على exact HEAD؛ 18 اختباراً (8 Presentation JVM + 10 Renderer Robolectric)، Debug artifact #16519437825، Signed Release SKIPPED. القبول محجوب بإصلاح accessibility grouping، واختبار empty-category omission، واختبار 320x480dp للتمرير وعدم clipping، وتحديث تقرير علي ثم exact report-bearing CI جديد.
- KH-016 وKH-017 مفتوحتان. Prompt 17 NOT_STARTED؛ physical device وlive SAF/OpenList وplayback وinstall/upgrade/restore تبقى NOT_RUN/DEFERRED.

هذا الملحق مؤرخ وإلحاقي؛ لا يحذف أو يعيد كتابة السجل التاريخي.

## تصحيح مرجع main — 2026-12-11 (أحدث من الملحق السابق مباشرة)

[VERIFIED] فحص Git ref المباشر `refs/heads/main` يثبت أن SHA الحالي هو `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`. هذا هو merge commit الخاص بـ SA-002 / PR #162، وMain CI #48780177959 SUCCESS على exact SHA مع Scope Guard وLint وUnit/Robolectric وDebug APK وSigned Release APK PASS. أما `719722c945a7e838eb55bc7cff4f19c31be400a5` فهو baseline السابق قبل دمج SA-002، وCI #48769750152 يخص ذلك الرأس السابق فقط.

[VERIFIED] تكليف KH-014 في Issue #77 comment 7620214799 يحدد base `254bf64...` وهو current main الصحيح؛ لا يلزم sync إضافي قبل بدء خالد إذا لم يتحرك main. إذا تقدم main قبل أول commit، يجب دمج أحدث main بدمج عادي وتشغيل CI على exact HEAD. هذا التصحيح يحل محل أي سطر في الملحق السابق وصف 719722c بأنه current main، مع إبقاء ذلك السجل التاريخي محفوظاً.

## أحدث تصحيح لحالة AI-032 — 2026-12-11 (بعد مزامنة Ali مع main)

[VERIFIED] PR #171 / AI-032 أصبح على report-bearing HEAD `cbf12be481a159b1a737864f901b63399239ac7f`، بعد دمج main `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23` بدمج عادي عند `d9f3781b9266ce5a889faf3ba7ec2f056fb25688`. Compare الحالي 21 ahead / 0 behind، والـdiff ما زال خمسة ملفات فقط.

- علي أصلح accessibility grouping للبطاقة، وأضاف اختبار empty-category مستقل واختبار 320×480dp للتمرير والوصول إلى الفئة الأخيرة.
- بقيت نقطة مراجعة واحدة: اختبار Robolectric مستقل لبطاقة UNAVAILABLE يثبت أن البطاقة نفسها عقدة وصول واحدة قابلة للاكتشاف مع contentDescription كامل (title/description/unavailable status/reason)، وأن title/description/status descendants مخفية عن شجرة الوصول، مع بقاء البطاقة disabled/non-clickable وعدم تنفيذ callback.
- Exact-head CI #1323 / run `48782354560` على `cbf12be481a159b1a737864f901b63399239ac7f` SUCCESS؛ Scope Guard وAndroid Lint وUnit/Robolectric وDebug APK وartifact upload PASS. Debug artifact `16520163836` (3,981,847 bytes)؛ Signed Release SKIPPED في PR workflow.
- تقرير علي يعكس الآن 21 اختباراً ومزامنة main العادية؛ يظل AI-032 CHANGES_REQUIRED فقط حتى اختبار UNAVAILABLE accessibility المطلوب ثم تحديث التقرير وCI على الرأس الجديد.
- PR #171 يبقى Draft / CHANGES_REQUIRED؛ لا merge ولا self-approval. KH-017 يبقى ملك خالد.

هذا التصحيح يحل محل ملحق AI-032 السابق الذي ذكر ثلاث نقاط مفتوحة، ولا يحذف سجل المراجعات أو CI السابق.

## AI-032 latest review status — 2026-12-11

- Report-bearing HEAD: `cbf12be481a159b1a737864f901b63399239ac7f`; exact CI `48782354560` SUCCESS.
- 21 tests: 9 Presentation JVM + 12 Renderer Robolectric. Debug artifact `16520163836`; Signed Release SKIPPED.
- Empty-category omission and 320×480dp scrolling tests are present; actionable-card accessibility grouping is verified.
- One remaining review item: a separate unavailable-card single-node TalkBack test proving full contentDescription/reason, hidden descendants, disabled/non-clickable state and no callback. PR #171 remains Draft / CHANGES_REQUIRED.


## [2026-12-11] قرار المالك — التوازي الكامل واستبدال طابور سعود

[VERIFIED] سجل مالك المشروع في Issue #77 comment 7621591125 سياسة تنفيذ متوازية لعلي وخالد وسعود. يبدأ كل منفذ مهامه المستقلة دون انتظار الآخرين أو ACK/قبول سالم، ويمكنه فتح فروع متعددة إذا لم تتداخل الملفات. عند dependency حقيقية يتوقف adapter/الربط المعتمد عليها فقط، وتستمر الأجزاء المستقلة باستخدام fixtures/fakes اختبارية موثقة. لا تعديل متزامن على الملف نفسه.

### علي
- يكمل AI-032 / PR #171 مع تحديث التقرير وCI على exact HEAD الحالي، ثم يكمل AI-029 وAI-030 وAI-031 فقط إذا بقي أي منها غير مكتمل، بعد فحص الفروع/PRs لمنع تكرار العمل المدمج.
- يسمح بإنجاز UI/presentation/tests المستقلة بfixtures دون انتظار عقود خالد؛ لا يلمس ملفات backend أو KH-014..KH-017 أو الملفات المشتركة خارج allowlist.
- لا يبدأ Prompt 17 قبل اكتمال بوابته.

### خالد
- يكمل KH-014 وKH-015 وKH-016 وKH-017 بالتوازي على فروع مستقلة عندما تكون الملفات غير متداخلة.
- KH-014 يحتفظ حصراً بملفاته المصرح بها في Issue #77 comment 7620214799.
- لا يكتب بالتزامن على MainActivity/Sections/SideDrawer أو OperationQueue أو ScanEngine؛ يعزل كل نطاق في ملفات/طبقات مملوكة أو يسجل [BLOCKED] للجزء المتداخل فقط.
- يحافظ على SA-002 ولا يعيد تنفيذ منطق الحذف الآمن المدمج.

### سعود — القائمة الجديدة الملزمة (3 مهام فقط)
القائمة السابقة SD-006..SD-010 ذات الخمس مهام superseded. القائمة الحالية:
1. SD-006 / Prompt 6: Scan Engine correctness & failure semantics. التقرير: docs/ai-reports/saud/SD-006-prompt-6-scan-correctness.md.
2. SD-007 / Prompt 6: Backup execution, atomicity & scheduling. التقرير: docs/ai-reports/saud/SD-007-prompt-6-backup-execution.md.
3. SD-008 / Prompt 8: Backup/Restore integrity, privacy & compatibility (يجمع نطاقات الخصوصية والذرية والتراجع والتوافق السابقة). التقرير: docs/ai-reports/saud/SD-008-prompt-8-backup-restore-integrity.md.
- الثلاث مهام تدقيق READ-ONLY؛ لا تعديل تطبيق/اختبارات في هذه المرحلة. كل تقرير على فرع وPR مستقل، ويمكنه بدء المهمة التالية دون انتظار مراجعة السابقة. SD-009 وSD-010 لم تعودا مهمتين مستقلتين؛ محتواهما ضمن SD-008.
- تقارير سعود حصراً docs/ai-reports/saud/، وفروعه ai/saud/<prompt>-<task>.

### دفعة الدمج
سالم يؤجل بدء الدمج النهائي إلى أن يعلن علي وخالد وسعود اكتمال كل مهامهم المسندة وتسليم PRs والتقارير وCI. أثناء التنفيذ يجوز لسالم متابعة الفروع، مراجعة diff وإرسال ملاحظات مبكرة وتحديث الوثائق، دون بدء الدمج. بعد اكتمال الدفعة يراجع كل PR كاملاً ويدمج واحداً في كل مرة بدمج عادي، مع Main CI SUCCESS على كل merge SHA قبل التالي. لا self-approval أو merge من المنفذين.

### بوابات الجودة والثوابت
كل PR مستقل وله self-review واختبارات مناسبة وCI على exact HEAD وتقرير محدث. لا merge قبل مراجعة الكود والبيانات والأمان والتوافق. لا حذف لفروع/تقارير تاريخية، ولا force-push/rebase. تحافظ جميع المهام على applicationId/namespace/signing/version وDB/migrations وبيانات المستخدم وOpenList/auth/session واللغتين وRTL. Prompt 17 وحده يملك اختبارات الجهاز/SAF/OpenList الحية/playback/install-upgrade/restore الواقعية؛ تبقى NOT_RUN قبل تنفيذها فعلياً.


## [2026-12-11] قرار المالك — التوازي الكامل واستبدال طابور سعود

[VERIFIED] Issue #77 comment 7621591125 هو المرجع الحاكم: علي وخالد وسعود يعملون بالتوازي ولا ينتظر أي منفذ الآخر أو ACK/قبول سالم لبدء مهمة مستقلة. يمكن فتح فروع متعددة لكل مالك إذا لم تتداخل الملفات؛ عند dependency يتوقف الربط المعتمد عليها فقط وتستمر الأجزاء المستقلة باستخدام fixtures/fakes اختبارية موثقة. لا تعديل متزامن على الملف نفسه.

- علي: إكمال AI-032 / PR #171 مع تقرير وCI على exact HEAD، ثم إكمال AI-029/AI-030/AI-031 إن بقيت غير مكتملة بعد التحقق من PRs والفروع. يسمح بإنجاز UI/presentation/tests المستقلة بfixtures دون انتظار عقود خالد، مع منع تعديل backend أو KH-014..KH-017 والملفات المشتركة خارج allowlist. Prompt 17 يبقى محجوباً حتى اكتمال Prompts 0–16.
- خالد: إكمال KH-014..KH-017 بالتوازي على فروع مستقلة متى لم تتداخل الملفات. KH-014 وفق Issue #77 comment 7620214799. لا كتابة متزامنة على MainActivity/Sections/SideDrawer أو OperationQueue أو ScanEngine؛ يعزل النطاق أو يسجل BLOCKED للجزء المتداخل. لا يعيد منطق الحذف الآمن المدمج في SA-002.
- سعود: supersede قائمة SD-006..SD-010 السابقة بثلاث مهام فقط: SD-006 Prompt 6 scan correctness (docs/ai-reports/saud/SD-006-prompt-6-scan-correctness.md)؛ SD-007 Prompt 6 backup execution/atomicity/scheduling (docs/ai-reports/saud/SD-007-prompt-6-backup-execution.md)؛ SD-008 Prompt 8 backup/restore integrity/privacy/compatibility (يجمع النطاقات السابقة؛ docs/ai-reports/saud/SD-008-prompt-8-backup-restore-integrity.md). الثلاث READ-ONLY audits، لكل واحدة فرع وPR مستقل، ويبدأ التالية دون انتظار مراجعة السابقة. SD-009/SD-010 ليستا مهمتين مستقلتين الآن.

**دفعة الدمج:** سالم يؤجل بدء الدمج النهائي حتى يعلن علي وخالد وسعود اكتمال جميع مهامهم وتسليم PRs والتقارير وCI. أثناء التنفيذ يمكنه المراقبة والمراجعة المبكرة وإرسال ملاحظات وتحديث الوثائق دون دمج. بعد اكتمال الدفعة يراجع كل diff وCI exact HEAD ومخاطر البيانات والأمان والتوافق، ثم يدمج PR واحداً في كل مرة بدمج عادي وينتظر Main CI SUCCESS على كل merge SHA قبل التالي. لا self-approval أو merge من المنفذين.

تظل ثوابت التطبيق والبيانات وOpenList/auth/session واللغتين وRTL محفوظة؛ لا حذف للتاريخ أو force-push/rebase. اختبارات الجهاز وSAF/OpenList الحية وplayback/install-upgrade/restore الواقعية تبقى NOT_RUN حتى Prompt 17 والتنفيذ الفعلي.


## تصحيح الحالة الحية — 2026-12-11 (لقطة ما بعد دفعة CI)

[VERIFIED] Current main: `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`; Main CI run `48780177959` SUCCESS على exact SHA، بما يشمل Lint وUnit/Robolectric وDebug APK وSigned Release APK.

لوحة التقدم التفصيلية، مصفوفة Prompts 0–16، أعداد المالكين، روابط PRs، والتعارضات موثقة في [`docs/ai-reports/salem/SA-PROGRESS-DASHBOARD-2026-12-11.md`](../docs/ai-reports/salem/SA-PROGRESS-DASHBOARD-2026-12-11.md).

ملخص الدفعة: 14 مهمة مسندة (KH-013..017، AI-029..032، SA-001..002، SD-006..008)، منها 6 مدمجة و8 مسلّمة في PRs مفتوحة. PRs المفتوحة: #171، #172، #176، #177، #178، #179، #180، #181. لكل واحدة تشغيل CI بديل ناجح على exact HEAD المسجل في لوحة التقدم؛ لا يعني ذلك قبولها.

- علي: 4 مهام؛ 3 مدمجة (#156/#159/#161)، وAI-032/#171 مسلّمة.
- خالد: 5 مهام؛ KH-013/#155 مدمجة، وKH-014..KH-017 (#172/#176/#177/#178) مسلّمة.
- سعود: 3 مهام؛ SD-006..SD-008 (#180/#181/#179) مسلّمة. **[BLOCKED — scope reconciliation]** آخر قرار موثق يصف هذه المهام READ-ONLY audits، بينما PRs الحالية تعدّل كود الإنتاج؛ يلزم تفويض أحدث وصريح أو تعديل نطاق التسليم قبل القبول.
- سالم: SA-001/#157 وSA-002/#162 مدمجتان؛ SA-003/#175 تقرير بنية تحتية منفصل وما زال مفتوحاً.

[VERIFIED] لا يظهر تداخل مباشر في ملفات diff الحالية بين AI-032 وKH-017؛ KH-017 حجب نقطة host/navigation فقط، لا catalog المستقل. تستمر مهام علي وخالد غير المتداخلة بالتوازي. لا تعديل على فروعهم أو تقاريرهم من سالم.

الطوابير التاريخية المستبدلة: KH-006..KH-012 وAI-024..AI-026 وSD-009..SD-010 (12 IDs)؛ لا تُعاد ولا تُحذف فروعها وتقاريرها. Prompt 17 NOT STARTED؛ اختبارات الجهاز وSAF/OpenList live وplayback وinstall/upgrade/restore الواقعية تبقى NOT_RUN.

**قرار الدمج:** لا دمج حتى إعلان اكتمال طوابير علي وخالد وسعود وتسليم جميع التقارير والـPRs وCI؛ بعد ذلك مراجعة diff كامل ودمج PR واحد في كل مرة مع Main CI SUCCESS بعد كل دمج.


### Finding — Saud task scope mismatch (2026-12-11)
التكليف الحاكم الحالي SD-006..SD-008 يصف READ-ONLY audits، بينما diffs في PR #179/#180/#181 تعدّل BackupManager/RemoteLibraryScanner/AtomicBackupFileWriter/ScheduledBackupService واختبارات إنتاجية. CI الأخضر لا يعالج مشكلة التفويض. الحالة: [BLOCKED] scope reconciliation؛ لا قبول ولا دمج حتى يظهر تكليف صريح أحدث أو يعاد تقديم النتائج ضمن نطاق التدقيق فقط.

### Finding — report-bearing exact-head synchronization
CI البديل نجح على exact PR heads الثمانية المفتوحة، لكن بعض تقارير AI-032 وKH-014..KH-017 وSD-006..SD-008 ما زالت تعرض نتائج أقدم من أحدث HEAD/run. على كل مالك تحديث تقريره ووصف PR على فرعه، ثم تشغيل CI على الرأس النهائي الناتج. لا يحدّث سالم تقارير المالكين نيابة عنهم.


## أحدث متابعة إدارية — 2026-12-11 / 20:32 UTC

المرجع التفصيلي المحدّث: [تقرير المتابعة الإدارية](docs/ai-reports/salem/SA-ADMIN-FOLLOWUP-2026-12-11.md)؛ والتسليم الحالي في `docs/STATUS_HANDOFF_2026-12-11_AR.md`.

[VERIFIED] main `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23` وMain CI #48780177959 SUCCESS على exact SHA. CI توثيق سالم PR #160 (#48868990829) وSA-003 PR #175 (#48869119319) SUCCESS على source HEADs المسجلة؛ artifacts موثقة في التقرير.

دفعة التنفيذ: 14 مهمة (6 مدمجة، 8 PRs مفتوحة: #171/#172/#176/#177/#178/#179/#180/#181). كل الثمانية لها relay CI SUCCESS على exact PR HEAD الحالي؛ هذا لا يعني قبولاً.

- علي: AI-032/#171 PR body صحيح؛ تقريره يحتاج مزامنة exact HEAD/run/artifact.
- خالد: #172/#176/#177 PR body/report قديم؛ #178 body صحيح وتقريره قديم. KH-017 host wiring يحتاج `MainActivity.kt` المملوك حالياً ضمن KH-014/#172، وليس AI-032؛ لا يوجد تداخل مباشر مع ملفات علي.
- سعود: التكليف الحاكم SD-006..SD-008 READ-ONLY audits، بينما #179/#180/#181 تعدّل كود التطبيق والاختبارات؛ الحالة BLOCKED — scope mismatch، ولا قبول أو دمج قبل تسوية النطاق.
- لا يوجد إعلان اكتمال شامل لطوابير الفريق؛ المراجعة النهائية والدمج لم يبدآ. Prompt 17 NOT_STARTED والاختبارات الواقعية NOT_RUN.

لا يغيّر هذا التحديث ملكية فروع الفريق، ولا يجيز لسالم تعديل تقاريرهم أو كودهم. صاحب كل مهمة يحدث تقريره ووصف PR ويعيد CI على report-bearing HEAD الجديد.
