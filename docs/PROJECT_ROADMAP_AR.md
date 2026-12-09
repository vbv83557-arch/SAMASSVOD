# خارطة طريق SAMAVOD التنفيذية

**آخر تحديث لمرجع المستودع:** 2026-12-09  
**المستودع التشغيلي:** [vbv83557-arch/SAMASSVOD](https://github.com/vbv83557-arch/SAMASSVOD)  
**قناة التنسيق:** [Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77)  
**الفرع الأساسي:** `main`  
**آخر commit على main عند التحديث:** `7912ac24c87f084a723353a4fd11c0f4c5e85a50`؛ CI [48287767152](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48287767152) — SUCCESS.  
**النسخة المستهدفة المسجلة في هذه الخارطة:** 3.3 — versionCode 8.

> روابط `SACM871/SAMASSVOD` وبيانات commits/CI القديمة في بقية الخارطة تحفظ كسجل تاريخي للأحداث التي وقعت قبل توحيد المستودع التشغيلي. لا تستخدم تلك الروابط في تكليف أو إجراء جديد.

> مواصفات المالك الكاملة للأقسام 0–17 موجودة في [برومبتات SAMAVOD الاحترافية — Native Android](SAMAVOD_NATIVE_ANDROID_PROMPTS_AR.md). هذه الخارطة تصف ترتيب العمل الهندسي الآني وفق حالة الكود. اقرأ الوثيقتين وسجل الحالة قبل أي عمل. لا تبدأ أي قسم تالٍ دون إنهاء الحالي وتوثيق نتيجته ومراجعة الجودة؛ التفويض الحالي يسمح بالاستمرار والدمج الآمن دون طلب موافقة منفصلة.

## 1. الهدف العام

تطوير SAMAVOD كتطبيق Android أصلي لإدارة ملفات ومكتبات OpenList من الهاتف، مع واجهة مستقرة، عمليات آمنة قابلة للاستعادة، فهرسة محلية موثوقة، ونسخ احتياطي قابل للتحقق. التطوير تدريجي؛ الأولوية لصحة البيانات والأمان وعدم كسر التوافق قبل إضافة ميزات جديدة.

## 2. خط الأساس والثوابت

- Kotlin + Android Views؛ لا انتقال إلى Flutter أو React أو Compose.
- `applicationId` و`namespace`: `com.samavod.vod`.
- `versionName = 3.3` و`versionCode = 8`.
- `minSdk = 26`، `compileSdk = 36`، `targetSdk = 36`.
- SQLite schema version على main: 19؛ PR #52 أضاف ترحيلاً من 17 إلى 18 لملكية العمليات، وPR #57 أضاف ترحيلاً من 18 إلى 19 لحقول قواعد التنظيم.
- OpenList API والاتصال والمصادقة وسياسة HTTPS/redirect لها اختبارات حماية؛ لا تغيّرها ضمن refactor غير مرتبط.
- أسرار التوقيع لا تُستخدم في PR builds؛ Release signing يعمل على main فقط.
- لا تغيّر package/version/schema/signing أو endpoint إلا في مهمة منفصلة مع سبب واضح واختبارات وترحيل/خطة رجوع.
- لا تعتبر CI دليلاً على اختبار جهاز فعلي أو خادم OpenList حي.

## 3. المنجز حتى الآن

- [x] تأسيس CI لبناء Android واختبارات الوحدة.
- [x] حماية تمرير بيانات اعتماد OpenList عند redirects، وتقييد cleartext إلى loopback المحلي.
- [x] اختبارات ترحيل SQLite والنسخ الاحتياطي والاستعادة وسلامة checksum.
- [x] تحسين موثوقية طابور العمليات وإعادة المحاولة الآمنة للعمليات المدعومة.
- [x] توثيق الأساس المعماري وخطة استخراج MainActivity وقائمة QA عربية.
- [x] إعداد توقيع Release دائم وعزل أسراره عن عمليات Pull Request.
- [x] إعادة تصميم لوحة التحكم وإضافة واجهات الفهرسة والتحليلات والعمليات والإعدادات.
- [x] إضافة `AnalyticsSnapshotBuilder` واختباراته وفصل تجميع العدادات عن Activity — PR #14.
- [x] توثيق README وخارطة الطريق وتعليمات المشروع وإزالة ملفات IDE/CI القديمة غير المطلوبة — PR #15.
- [x] نجاح CI الخاص بـ PR #15 بعد الدمج: [run 47564030390](https://github.com/SACM871/SAMASSVOD/actions/runs/47564030390) — success.
- [x] دمج مواصفات Native Android 0–17 عبر PR #16.
- [x] نجاح CI بعد PR #16: [run 47565655275](https://github.com/SACM871/SAMASSVOD/actions/runs/47565655275) — Unit Tests وDebug APK وSigned Release APK وArtifacts.
- [x] إكمال تدقيق البرومبت 0 وتقرير [PROMPT_0_ENGINEERING_AUDIT_AR.md](PROMPT_0_ENGINEERING_AUDIT_AR.md) عبر PR #17؛ CI [47566114544](https://github.com/SACM871/SAMASSVOD/actions/runs/47566114544) — success.
- [x] إضافة 4 اختبارات Incremental Backup/Restore عبر PR #18؛ CI [47566293600](https://github.com/SACM871/SAMASSVOD/actions/runs/47566293600) — success.
- [x] نجاح CI بعد دمج PR #18 على `main`: [run 47566491558](https://github.com/SACM871/SAMASSVOD/actions/runs/47566491558) — Debug وRelease الموقّع وArtifacts.
- [x] إضافة Fault Injection للتحقق من rollback المحلي والسحابي عند فشل Incremental Restore — PR #20؛ CI [47571365290](https://github.com/SACM871/SAMASSVOD/actions/runs/47571365290) — success.
- [x] إصلاحات Dashboard: تاريخ آخر فحص وملخص الحسابات وآخر الملفات وتسميات الفيديوهات — PR #23؛ CI [47574785950](https://github.com/SACM871/SAMASSVOD/actions/runs/47574785950) — success.
- [x] إغلاق فجوات Prompt 0: سياسة Reduce Motion تراعي إعداد Android، ومصنف أخطاء برسائل عربية/إنجليزية واختبارات تغطي الفئات — PR #24؛ CI [47576087267](https://github.com/SACM871/SAMASSVOD/actions/runs/47576087267) — success.
- [x] نجاح CI بعد دمج PR #24 على main: [run 47576449040](https://github.com/SACM871/SAMASSVOD/actions/runs/47576449040) — Unit Tests وDebug APK وSigned Release APK ورفع Artifacts.
- [x] PR #27 — Dashboard download progress وRemoteEntrySorter الأساسي؛ CI PR [47624756413](https://github.com/SACM871/SAMASSVOD/actions/runs/47624756413) success، وCI main [47625001967](https://github.com/SACM871/SAMASSVOD/actions/runs/47625001967) success.
- [x] PR #29 — File Manager sorting tests، DuplicateManager/VodScanner tests، Analytics largest files؛ CI PR [47625404137](https://github.com/SACM871/SAMASSVOD/actions/runs/47625404137) success، وCI main [47625584822](https://github.com/SACM871/SAMASSVOD/actions/runs/47625584822) success.
- [x] PR #30 — OperationQueue completion/retry/cancel tests؛ CI PR [47625719600](https://github.com/SACM871/SAMASSVOD/actions/runs/47625719600) success، وCI main [47626083609](https://github.com/SACM871/SAMASSVOD/actions/runs/47626083609) success.
- [x] PR #31 — Analytics filters, size/type breakdowns, recent activity chart and last-updated timestamp؛ CI PR [47626152821](https://github.com/SACM871/SAMASSVOD/actions/runs/47626152821) success؛ CI main [47626332839](https://github.com/SACM871/SAMASSVOD/actions/runs/47626332839) success؛ Unit Tests وDebug APK وSigned Release APK وArtifacts.
- [x] PR #32 — مزامنة توثيق Prompts 1–10 ومراجعاتها.
- [x] PR #33 — File Manager: تصنيف أخطاء OpenList 401/403/429/5xx وحالات الجلسة/الصلاحيات وتنبيه Large Directory؛ CI [47627157697](https://github.com/SACM871/SAMASSVOD/actions/runs/47627157697) success.
- [x] PR #34 — Offline Index: بحث عربي وعزل الحسابات وحد 500 نتيجة؛ CI [47627507278](https://github.com/SACM871/SAMASSVOD/actions/runs/47627507278) success.
- [x] PR #35 — اختبارات full inventory replacement وincremental preservation وعزل الحسابات؛ CI [47627867854](https://github.com/SACM871/SAMASSVOD/actions/runs/47627867854) success.
- [x] PR #36 — SideDrawer groups واختبار تغطية الوجهات وثباتها بين اللغتين؛ CI [47628104211](https://github.com/SACM871/SAMASSVOD/actions/runs/47628104211) success.
- [x] PR #37 — حماية أحدث نسخة من الحذف الجماعي للمكررات؛ CI [47628420235](https://github.com/SACM871/SAMASSVOD/actions/runs/47628420235) success.
- [x] PR #38 — استعادة العمليات المنقطعة وإعادة المحاولة الآمنة؛ CI PR [47628727928](https://github.com/SACM871/SAMASSVOD/actions/runs/47628727928) success؛ CI main [47629354318](https://github.com/SACM871/SAMASSVOD/actions/runs/47629354318) success (Unit Tests + Debug APK + Signed Release APK).

## 4. مسار المواصفات 0–17

ترقيم الأقسام، الأهداف، معايير القبول، وعناوين PR المقترحة محفوظة في [وثيقة البرومبتات الكاملة](SAMAVOD_NATIVE_ANDROID_PROMPTS_AR.md). هذه المواصفات لا تعني أن كل وظيفة غير منفذة؛ افحص الكود والاختبارات لكل بند، وحدّث حالته إلى مكتمل/جزئي/غير موجود/غير متحقق بدليل.

**نتيجة البرومبت 0:** بدأ كتدقيق توثيقي على commit `bacc6e88f4c608f8613b6b4696173290064ef7bf`، ثم أُغلقت فجوات Reduce Motion وتصنيف الأخطاء في PR #24. راجع [تقرير التدقيق](PROMPT_0_ENGINEERING_AUDIT_AR.md) و[ملحق إغلاق الفجوات](PROMPT_0_GAP_CLOSURE_AR.md). اختبار الهاتف الفعلي وOpenList الحي والترقية الفعلية ما زالت غير منفذة ومؤجلة إلى QA البرومبت 17.

## 5. الأولويات بعد تدقيق البرومبت 0

1. [x] اختبارات Incremental Backup/Restore — PR #18.
2. [x] Fault Injection وrollback — PR #20.
3. [x] فجوات Prompt 0 (Reduce Motion وتصنيف الأخطاء) — PR #24.
4. [x] إصلاحات Dashboard — PR #23.
5. [ ] إغلاق Prompt 1 باختبارات UI/Instrumentation والتحقق على جهاز Android؛ الوظائف الأساسية وبيانات Dashboard محدثة.
6. [x] معالجة فجوتي Prompt 2 البرمجيتين (Unauthorized وLarge Directory) واختبارهما عبر PR #33؛ تبقى UI/Instrumentation وOpenList live QA.

### المرحلة C — شاشات القراءة منخفضة المخاطر

1. [ ] جرد الاعتماديات الفعلية لشاشات Help Center وFavorites وRecent وOffline Index داخل MainActivity.
2. [ ] إضافة characterization tests للمنطق القابل للاختبار قبل النقل؛ لا تغيّر النصوص أو النتائج أو حدود الاستعلام.
3. [ ] استخراج بيانات ومحتوى Help Center إلى مكوّن مستقل لا يعتمد مباشرة على حقول Activity.
4. [ ] استخراج Favorites وRecent وOffline Index كعارضات/متحكمات مستقلة بواجهات host صغيرة وcallbacks صريحة.
5. [ ] الحفاظ على التنقل والرجوع وحالة التحميل والرسائل واتجاه RTL/LTR.
6. [ ] تشغيل اختبارات الوحدة وبناء Debug ومراجعة diff، ثم اختبار يدوي للشاشات على Android.

**ترتيب التنفيذ داخل المرحلة:** Help Center أولاً، ثم Favorites/Recent، ثم Offline Index. لا تجمع الثلاثة في PR واحد كبير. يجب مواءمة هذه الخطوات مع ترقيم برومبتات المالك، وتوثيق سبب أي اختلاف قبل التنفيذ.

### المرحلة D — مدير الملفات

1. [ ] تعريف `FileBrowserState` للمسار والفرز والبحث والاختيار وحالة stale listing.
2. [ ] فصل pagination والبحث وتجهيز عناصر القائمة إلى controller/repository مستقل.
3. [ ] اختبار تعدد الصفحات، إلغاء البحث، منع النتائج القديمة من استبدال النتائج الحديثة، وتبديل الحساب/المجلد.
4. [ ] إبقاء upload/download/copy/move/delete في طبقة العمليات الحالية أثناء هذا الاستخراج.
5. [ ] عدم تغيير HTTP headers أو authentication أو redirects أو retry semantics.

### المرحلة E — العمليات والمسح والنسخ الاحتياطي

تُنفّذ كل منطقة في PR مستقل وبعد تجهيز اختبارات الاستعادة:

- [ ] عمليات الرفع والتنزيل والنسخ والنقل بعد قتل التطبيق وإعادة تشغيله.
- [ ] استمرار scan checkpoints ووقف/استئناف المسح وحماية النتائج القديمة.
- [ ] Full/Incremental backup: baseline، tombstones، checksum، manifest، rollback وبيانات الحساب.
- [ ] اختبارات fault-injection للفشل الجزئي وفشل rollback.
- [ ] لا تنقل هذه المسؤوليات بالتزامن مع إعادة تصميم UI.



## 5A. حالة Prompts 1–10 بعد التنفيذ — 2026-12-06

| Prompt | الحالة | ما أُنجز | ما بقي |
|---|---|---|---|
| 1 Dashboard | جزئي | بيانات وحالات الاتصال والتحديث والبيانات الجزئية والتنزيلات — PR #23/#26/#27 | UI/Instrumentation، RTL وأحجام الشاشات والجهاز |
| 2 File Manager | منطق أساسي واختبارات وحدة | الفرز والبحث والصفحات، 401/403 ورسائل الجلسة/الصلاحيات، Large Directory — PR #27/#29/#33 | UI/Instrumentation وOpenList live |
| 3 Duplicate Finder | منطق واختبارات وحدة | hash قوي/weak candidate، المجلدات مراجعة، حماية أحدث نسخة في الحذف الجماعي — PR #29/#37 | UI واختبار حذف فعلي على خادم اختبار |
| 4 Operations Center | منطق واختبارات وحدة/Robolectric | completion/retry/cancel، تعافي قاعدة البيانات بعد إعادة التشغيل وإعادة المحاولة — PR #30/#38 | process death فعلي وعمليات نقل على OpenList حي |
| 5 More | تنقل واختبارات وحدة | SideDrawer groups، كل وجهة مرة واحدة وثبات الوجهات بالعربية/الإنجليزية — PR #36 | UI/accessibility والجهاز |
| 6 Scan & Backup | أساس وظيفي واختبارات سلامة SQLite | Full/Incremental، rollback، full inventory replacement، incremental preservation، account isolation — PR #18/#20/#35 | SAF/OpenList live ودورة كاملة على الجهاز |
| 7 Offline Index | metadata search واختبارات متخصصة | بحث عربي/مسار/اسم، account scoping وحد 500، عزل inventory — PR #34/#35 | stale-index وlarge-index performance على الجهاز |
| 8 Backup & Restore | أساس سلامة البيانات مختبر | checksum، tamper rejection، rollback، Full/Incremental baseline — PR #18/#20 | استعادة وترقية النسخة المثبتة على جهاز |
| 9 Movies & Series | منطق تصنيف واختبارات وحدة | أفلام/مسلسلات/ترجمات وفجوات/تكرار الحلقات — PR #29 | تشغيل ملفات فعلية ومراجعة UI |
| 10 Analytics | فلاتر وتوزيعات ورسوم واختبارات | largest files — PR #29؛ filters/distributions/activity/last-updated — PR #31 | UI/device validation؛ التاريخ من السجل الحقيقي فقط |

**قاعدة الحالة:** نجاح Unit Tests وDebug APK يثبت ما نفذه CI فقط؛ لا يثبت تجربة هاتف أو OpenList حي. QA الواقعي يبقى في Prompt 17 كما طلب المالك.

## 6. مسار الجودة والإصدار — بالتوازي

1. [ ] استكمال QA على جهاز Android: العربية والإنجليزية، RTL/LTR، الوضع الداكن والفاتح، أحجام الشاشات، الرجوع والقائمة الجانبية.
2. [ ] اختبار الاتصال التلقائي بخادم OpenList فعلي، التصفح، البحث، pagination، الرفع والتنزيل والنسخ والنقل والحذف على بيانات اختبار.
3. [ ] التحقق من Full Backup ثم تعديل/إضافة/حذف ثم Incremental Backup ثم استعادة السلسلة ومقارنة الفهرس.
4. [ ] قبل ترقية النسخة المثبتة: تصدير بيانات المستخدم والتحقق منها؛ لا تحذف التطبيق القديم إذا كان توقيعه مختلفاً قبل التأكد من النسخة الاحتياطية.
5. [ ] إعادة إدخال OpenList token بعد الاستعادة عند الحاجة؛ الرمز لا يدخل في ملف النسخ الاحتياطي.
6. [ ] إصدار APK Release فقط بعد نجاح CI على main والتحقق من شهادة التوقيع والـ artifact.

## 7. بوابات قبول كل Pull Request

- نطاق صغير وهدف واحد واضح.
- اختبارات characterization/regression تغطي السلوك المتأثر.
- اكتشاف مهام Gradle الفعلية أولاً، ثم تشغيل `testDebugUnitTest assembleDebug --continue --stacktrace` إذا كانت متاحة.
- مراجعة كاملة للـ diff وعدم وجود أسرار أو تغيير غير مقصود في الهوية/القاعدة/الشبكة.
- تحديث سجل الحالة والخطة عند تغير المرحلة.
- لا دمج عند فشل CI أو وجود تعارض أو مخاطرة غير محلولة.
- التفويض الحالي يسمح بدمج PRs دون طلب موافقة منفصلة بعد مراجعة diff كاملة ونجاح CI وعدم وجود تعارض أو مخاطرة عالية غير محلولة؛ لا تعديل مباشر على `main`.
- اذكر صراحة ما لم يُختبر على جهاز فعلي أو مع خادم حي.

## 8. قواعد الاستمرار

1. ابدأ كل جلسة بقراءة وثيقة البرومبتات، وهذه الخارطة، و`PROJECT_EXECUTION_STATUS.md` وآخر PR/CI.
2. تابع القسم التالي وفق مواصفات 0–17 والأولويات الموثقة؛ لا تقفز إلى ميزات جانبية.
3. لا تطلب من المستخدم إعادة معلومات موثقة في المستودع.
4. لا تدّع تنفيذ شيء لم تؤكده نتيجة أداة أو سجل اختبار.
5. بعد كل مرحلة: حدّث مربعات الإنجاز وأرقام PR/commit/CI، ثم وثّق النتيجة وتابع تلقائياً ضمن التفويض الحالي متى اجتازت بوابات الجودة.
6. عند اكتشاف تعارض بين مستند قديم وهذه الخارطة، اعتمد حالة الكود الموثقة والمستندات الحالية؛ احتفظ بالمستند القديم كتاريخ إذا كان مفيداً.

## 9. المراجع

- [برومبتات المالك الكاملة Native Android (0–17)](SAMAVOD_NATIVE_ANDROID_PROMPTS_AR.md)
- [حالة التنفيذ والتحقق](../PROJECT_EXECUTION_STATUS.md)
- [خطة استخراج MainActivity التفصيلية](MAINACTIVITY_EXTRACTION_ROADMAP_AR.md)
- [قائمة QA على جهاز Android](ANDROID_DEVICE_QA_CHECKLIST_AR.md)
- [دليل توقيع Android Release](ANDROID_RELEASE_SIGNING.md)
- [ملاحظات التنفيذ السابقة](implementation-plan.md)


**مرجع المواصفات:** ملف المالك الأصلي المرفوع «برومبتات SAMAVOD – بناء واختبار APK chatgpt.md» هو المرجع التفصيلي الكامل بكل الأقسام الفرعية. تمت استعادة النص الكامل المعدّل إلى `docs/SAMAVOD_NATIVE_ANDROID_PROMPTS_AR.md` عبر PR #42؛ يحافظ على تفاصيل الأصل ويضيف فقط تعديلات التفويض المعتمدة وضبط اختبار الجهاز في Prompt 17. النسخة الحالية 2,107 أسطر و40,222 حرفاً.

## تحديث الحالة المعتمد — 2026-12-06 (بعد PR #42)

- آخر commit على `main`: `478118531b49736d48ce1e8db9b2a565b6848c2e` — دمج PR #42.
- PR #39 حدّث توثيق Prompts 1–10 بعد إغلاق الأعمال البرمجية الموثقة في PRs #33–#38، وصحح قاعدة الاستمرار التلقائي لتتوافق مع تفويض المالك.
- CI بعد الدمج على `main`: [run 47630466319](https://github.com/SACM871/SAMASSVOD/actions/runs/47630466319) — نجاح اختبارات الوحدة وبناء Debug APK وSigned Release APK ورفع Artifacts.
- الإنجازات المضافة: معالجة أخطاء OpenList 401/403/429/5xx وحالة المجلد الكبير (PR #33)، البحث العربي وعزل الحسابات وحد النتائج (PR #34)، اختبارات استبدال/حفظ فهرس Offline Index وعزل الحسابات (PR #35)، اختبارات SideDrawer وثبات الوجهات بين اللغتين (PR #36)، حماية أحدث نسخة في تنظيف المكررات (PR #37)، واستعادة العمليات المنقطعة وإعادة المحاولة الآمنة (PR #38).
- اختبار الهاتف الحقيقي واتصال OpenList حيّاً ما زالا غير مثبتين.
- **مطابقة المواصفات:** تمت استعادة النص الكامل المعدّل لبرومبتات 0–17 في `docs/SAMAVOD_NATIVE_ANDROID_PROMPTS_AR.md` عبر PR #42 (2,107 أسطر و40,222 حرفاً). النسخة تحفظ تفاصيل المصدر الأصلي وتضم تعديلات التفويض المعتمدة وموضع اختبار الهاتف في Prompt 17.
- CI الخاص بـ PR #42 [47635806171](https://github.com/SACM871/SAMASSVOD/actions/runs/47635806171) — success؛ Unit Tests وDebug APK. CI على `main` بعد الدمج [47635986601](https://github.com/SACM871/SAMASSVOD/actions/runs/47635986601) — success؛ Unit Tests وDebug APK وSigned Release APK وArtifacts.
- Artifacts بعد PR #72 على main: [Debug APK ZIP](https://github.com/SACM871/SAMASSVOD/actions/runs/47688559498/artifacts/16004481375) (3,662,675 bytes، SHA-256 `a8b6e58a8b5971ab4603d10de34157adccd1ae57f8b601ca85386cf9cdd227c4`) و[Signed Release APK ZIP](https://github.com/SACM871/SAMASSVOD/actions/runs/47688559498/artifacts/16004016824) (2,590,040 bytes، SHA-256 `1b074643a697a51b3ba3994354589df2d13cc09ae8ec31e429ee4d9ae52f7fec`).
- PR #42 توثيقي فقط؛ لا يغيّر حالة تنفيذ الميزات البرمجية. اختبار الهاتف الحقيقي واتصال OpenList حيّاً ما زالا غير مثبتين.


## تحديث جديد — اختبار المالك وخلل تكرار Analytics (2026-12-06)

- **اختبار الهاتف الذي أجراه المالك:** نجح تثبيت/تحديث التطبيق فوق نسخة موجودة مسبقاً، وأكد سلامة التوقيع وعدم ملاحظته مشكلات ضمن الاختبار المحلي الذي أجراه. لم يذكر طراز الجهاز أو Android/API أو APK؛ لا نضيف قيماً غير معروفة.
- الاختبار كان دون اتصال OpenList حي؛ يبقى OpenList live QA خارج النطاق المنجز، وكذلك اختبارات Prompt 17 الأخرى.
- **خلل مثبت بالصور ومراجعة المصدر:** `analyticsScreen()` يعرض شاشة تحميل عبر `scroll(loading)`، ثم `renderAnalyticsContent()` كان يضيف صفحة نتائج أخرى إلى `body` دون إزالة شاشة التحميل. كذلك كان `APPLY` و«مسح الفلاتر» يستدعيان نفس renderer الذي يضيف صفحة جديدة في كل مرة. السبب هو تراكم ScrollViews في `body`، وليس تكرار البيانات في الفهرس.
- الإصلاح الجاري في [PR #47](https://github.com/SACM871/SAMASSVOD/pull/47): استبدال محتوى Analytics الحالي قبل رسم الصفحة، وتغطية السلوك باختبار Robolectric لإعادة الرسم المتكرر. يلزم انتظار CI والمراجعة قبل اعتماد الإصلاح نهائياً.
- بعد الدمج، يجب إعادة اختبار Analytics على الهاتف باستخدام APK الجديد، وبالأخص APPLY وClear filters، مع تسجيل نتيجة مستقلة. لا تعتبر الصور السابقة دليلاً على نجاح الإصلاح بعده.


## تحديث Prompt 11 — 2026-12-06

- **P11-05 — جاهزية الفهرس قبل المقارنة:** تم الإصلاح والدمج في PR #55 بالـ commit `f9e3ed842dd823e6feaa68173a44507f2066cba9`. يمنع مسار المقارنة البدء ما لم تكن حالة آخر فهرس غير مؤقت للحسابين `Completed`. اختبارات السياسة تغطي الحالة المكتملة وmissing/failed/running/paused/interrupted. CI PR [47662288227](https://github.com/SACM871/SAMASSVOD/actions/runs/47662288227) — success؛ CI main بعد الدمج [47663326773](https://github.com/SACM871/SAMASSVOD/actions/runs/47663326773) كان قيد التنفيذ عند التوثيق.

- **P11-01 — ملخص الحسابات:** أساس المقارنة مدمج في PR #49؛ يعرض الملفات والمجلدات والحجم وآخر فحص وحالة الفهرس مع إبقاء القيم المجهولة N/A. PR #52 يضيف تحديث فهرس الحساب المختار عبر Full scan دون تغيير الحساب النشط، ويميز فشل المصادقة 401 عن منع الصلاحية 403 وأخطاء الشبكة.
- **P11-03 — فلاتر الحسابات:** أُنجزت برمجياً في PR #51؛ استبعاد الحساب لا يحذف ملفه أو إعداداته، ويزيله من محددات A/B. اختبارات السياسة وCI PR نجحت. اختبار UI الفعلي مؤجل إلى Prompt 17.
- **P11-02 — عدد العمليات لكل حساب:** PR #52 يضيف operation_accounts وaccount_scope_known وترحيل SQLite 17→18. العمليات الجديدة تُربط بالحساب/الحسابات الصريحة، وتبقى السجلات القديمة بلا metadata مجهولة. لا تُنسب بالاعتماد على نص العرض.
- **فشل CI والإصلاح:** CI الأول PR #52 [47656559801](https://github.com/SACM871/SAMASSVOD/actions/runs/47656559801) فشل في 3 من 134 اختباراً؛ صُحح fixture ترحيل schema 13 في commit 89a92cd. التشغيلان [47657319097](https://github.com/SACM871/SAMASSVOD/actions/runs/47657319097) و[47658050626](https://github.com/SACM871/SAMASSVOD/actions/runs/47658050626) كشفا استمرار فشل اختبارَي استخراج account scope؛ عولجت في parser مستقل عن JSONObject في PR #52، وأثبت CI PR وmain نجاحه.
- **الحالة:** مراجعة المتطلبات البرمجية لـ Prompt 11 اكتملت، وPR #52 و#55 مدمجان؛ CI main بعد PR #55 [47663326773](https://github.com/SACM871/SAMASSVOD/actions/runs/47663326773) — success. Prompt 11 يبقى جزئياً من ناحية التحقق النهائي فقط: UI على الهاتف وOpenList live QA مؤجلان إلى Prompt 17.


## تحديث تنفيذ Prompt 11 بعد دمج PR #52 — 2026-12-06

- PR #52 مدمج في `main` بالـ commit `2cc4d14defee57f23e5e068fe75565276dc139ae`.
- CI على `main` بعد الدمج [47659963048](https://github.com/SACM871/SAMASSVOD/actions/runs/47659963048) — success.
- أضيفت ملكية العمليات لكل حساب عبر `operation_accounts` و`account_scope_known` وترحيل SQLite 17→18، مع إبقاء العمليات القديمة غير المنسوبة مجهولة عند غياب بيانات صريحة.
- تمت معالجة فشل parser السابق باستخراج قيم JSON النصية الصريحة وفك escape sequences دون الاعتماد على Android JSONObject.
- Full scan للحساب المختار يحدث فهرسه دون تغيير الحساب النشط؛ بيانات آخر scan المفهرس مستقلة لكل حساب ولا تستبدلها TEMP scans.
- تمت مراجعة بنود Prompt 11 البرمجية مقابل المواصفات: بطاقات الحسابات وunknown semantics، فحص الاتصال/المصادقة عند الطلب، اختيار الحسابات، ملكية العمليات، Full scan للحساب المحدد، عزل المخزون، ومنع المقارنة بفهرس غير مكتمل.
- راجعت جميع استدعاءات `operationQueue.enqueue` الظاهرة في `MainActivity.kt`؛ جميعها تمرر `accountUrls` صراحةً، بما فيها عمليات النقل بين حسابين والنسخ المقترح من المقارنة. لم يظهر مسار enqueue بلا نطاق حساب في هذه المراجعة.
- تمت مراجعة المتطلبات البرمجية لـ Prompt 11 مقابل المواصفات وإغلاق العيوب التي ظهرت؛ يمكن متابعة Prompt 12. تبقى اختبارات UI على الهاتف وOpenList live QA ضمن Prompt 17 حسب ترتيب الخطة.


## بدء Prompt 12 — 2026-12-06

- PR #57 مدمج بالـ commit 761ebe5763324f50771bb133f78a80e6d36519e9. أضيف محرك مستقل للتحقق ومطابقة الامتداد والاسم والحجم والتاريخ والمسار والحساب، وترتيب الأولوية، وحفظ حالة التفعيل ونتيجة آخر تشغيل.
- ترحيل SQLite 18→19 مع الحفاظ على القواعد القديمة وإضافة اختبارات ترحيل 13/16/17/18 إلى 19، وحفظ/استعادة حقول القواعد المتقدمة عبر backup.
- CI PR #57 [47664949339](https://github.com/SACM871/SAMASSVOD/actions/runs/47664949339) — success في Android Lint والاختبارات وبناء Debug APK؛ Signed Release skipped وفق سياسة PR.
- CI main بعد الدمج [47665294956](https://github.com/SACM871/SAMASSVOD/actions/runs/47665294956) كان queued عند هذا التحديث.
- المتبقي: ربط المحرك بواجهة CRUD للقاعدة، إتاحة edit/enable/disable/priority وlast-run، توسيع معاينة النتائج لتشمل كل صفحات المجلد، ثم إكمال تسجيل نتائج كل عنصر وحماية منع التكرار في المعالجة الجماعية. لا توجد عمليات قواعد تلقائية؛ التنفيذ يبقى بعد المعاينة والتأكيد.
## تحديث تدقيق التوثيق التقني — 2026-12-06

أضيفت دفعة وثائق تقنية في الفرع docs/technical-documentation-audit-dec06، ولم تدمج في main بعد:
- Architecture Overview: خريطة المكونات وتدفق البيانات وحدود MainActivity.
- Database Schema & Migrations: الجداول ومفاتيحها وتسلسل SQLite 1→19.
- OpenList API Contract: المسارات وطرق المصادقة والتحويلات والمهلات.
- Security & Privacy: ضوابط الحماية والمخاطر التي تحتاج قراراً.
- Test Strategy & Coverage: مستويات الاختبار وحدود CI ومصفوفة التغطية.
- Development & Troubleshooting: إعداد البناء وأوامر CI واستكشاف الأخطاء.
- docs/README.md: فهرس موحد، وCHANGELOG.md لسجل التغييرات.

الأعمال التي يجب ألا تختلط بإضافة الوثائق:
1. معالجة ملاحظات Android Auto Backup وتحديد سياسة واضحة.
2. مراجعة القيم التاريخية المحتملة في sources.token.
3. متابعة إلغاء الرفع والتنزيل في PR #58، وتنظيف الفهرس المحلي في PR #60 بعد مراجعة ونجاح CI.
4. إكمال اختبار الهاتف وOpenList الحي وفق Prompt 17.


## تحديث حالة المستودع بعد دمج PR #66 — 2026-12-06

- PR #66 مدمج في `main` بالـ commit [d5e5769ae7fd80e810d29936e615a7a099efcf8e](https://github.com/SACM871/SAMASSVOD/commit/d5e5769ae7fd80e810d29936e615a7a099efcf8e). التغيير توثيقي فقط: توحيد نموذج ChatGPT الرئيسي والثاني، تحديد سلطة الاعتماد والدمج للرئيسي، وفرض جلب أحدث ملفات المرجع من GitHub قبل كل مهمة.
- CI الخاص بـ PR #66 [47678008658](https://github.com/SACM871/SAMASSVOD/actions/runs/47678008658) — success: Android Lint وUnit Tests وDebug APK. Signed Release APK skipped وفق سياسة PR.
- CI main بعد PR #66 [47678485131](https://github.com/SACM871/SAMASSVOD/actions/runs/47678485131) — success: Lint وUnit Tests وDebug APK وSigned Release APK.
- لم يتغير آخر commit برمجي بسبب PR #66؛ لا يزال PR #57 هو آخر تغيير برمجي موثق في هذه اللقطة.
- حالة PRs ذات الصلة: #58 مفتوح (إلغاء upload/download)، #60 مفتوح (stale SAF index وفشل المسح)، و#61 مفتوح كـ Draft (ربط قواعد التنظيم بالعمليات الجماعية). لا تُحسب هذه الأعمال منجزة قبل مراجعة diff وCI والدمج.
- Prompt 12 لم يكتمل: محرك القواعد الأساسي مدمج في PR #57، بينما إدارة CRUD والحقول المتقدمة ومعاينة كل صفحات المجلد ونتائج batch ومنع التكرار ما زالت بحاجة إلى إغلاق وإثبات.
- مزامنة ملفات Project Sources في ChatGPT ليست تلقائية؛ GitHub `main` هو المرجع، وعلى كل محادثة جلب الملفات المطلوبة مباشرة قبل المهمة.



## تحديث خارطة الطريق بعد PR #60 — 2026-12-06

- **main head:** `5ac84e77be64f5ea1dbf701a7fb4e031cda6eb5a` (دمج PR #60).
- **PR #60 — مدمج:** أصلح stale SAF index داخل الشجرة المختارة فقط، ونفّذ التنظيف بعد scan مكتمل دون إلغاء أو خطأ، واعتبر null cursor فشل مسح، وأعاد LocalScanResult لتمييز النجاح/الإلغاء/الفشل. CI PR [47665980809](https://github.com/SACM871/SAMASSVOD/actions/runs/47665980809) وCI main [47682294833](https://github.com/SACM871/SAMASSVOD/actions/runs/47682294833) — success.
- **PR #58 / #69 / #70 — إلغاء النقل:** #58 اجتاز CI لكنه غير قابل للدمج بسبب تباعد الفرع. #69 محاولة مزامنة وسيطة تداخلت مع دمج #60. #70 هو الفرع الحالي المبني على main بعد #60 ويحافظ على تغييرات SAF؛ CI [47682648309](https://github.com/SACM871/SAMASSVOD/actions/runs/47682648309) كان in progress عند التحديث. لا تغلق #58/#69 قبل دمج #70.
- **ملاحظة تاريخية قبل PR #72:** فشل Backup/Restore في PR #61؛ أُصلح في PR #72 بعد قبول تقرير AI-002 ونجاح CI.
- **الخطوة التالية الحالية:** Prompt 12 مكتمل برمجياً وCI main ناجح؛ الانتقال إلى Prompt 13 وفق الترتيب الأصلي.
- اختبارات جهاز SAF الحقيقية وOpenList الحي لا تزال ضمن Prompt 17، ولا يستبدلها نجاح CI.


## تحديث خارطة الطريق بعد دمج PR #70 — 2026-12-06

- **main head:** `6285eb034e4d3b6eaa0a50d099bd70e3011afe8d` (PR #70).
- PR #70 مدمج؛ ربط OperationContext cancellation بطلبات HTTP في upload/download والاستعادة، مع إغلاق الاتصال النشط وإغلاق input stream للرفع وفحص الإلغاء أثناء stream copy.
- CI PR #70 [47682648309](https://github.com/SACM871/SAMASSVOD/actions/runs/47682648309) — success في Lint وUnit Tests وDebug APK؛ Signed Release skipped على PR. CI main بعد الدمج [47683384047](https://github.com/SACM871/SAMASSVOD/actions/runs/47683384047) كان in progress.
- أُغلق PR #58 و#69 كنسخ superseded؛ لا تبقى فروع مكررة مفتوحة لهذه المهمة.
- حد الإثبات: اختبار HTTP المحلي يغطي تنزيل نشط والإلغاء قبل الطلب، وليس رفعاً نشطاً أو SAF/OpenList حي. يبقى اختبار الرفع النشط واختبار الجهاز ضمن Prompt 17.
- حالة تاريخية تم تجاوزها بعد دمج PR #72 وإغلاق PR #61.


## حالة Prompt 12 بعد قبول AI-002 — 2026-12-06

- AI-002 تقرير مستقل قُبل ودُمج في PR #68. الملاحظات الأربع أصبحت نطاق إصلاح PR #72.
- PR #72 مبني على main بعد PR #60 و#70 ويضم: استعادة نتائج القواعد، atomic per-rule preview gate، إلغاء المعاينة مع إيقاف HTTP الجاري، عرض كل المسارات والتعارضات، preflight policy مختبر، وربط إلغاء OperationQueue بطلبات النقل same-server/cross-server.
- أحدث CI head `b541823973e13a66d2203add395f4c97a56749a6` — run [47688011855](https://github.com/SACM871/SAMASSVOD/actions/runs/47688011855) قيد التنفيذ. المحاولة السابقة أكملت Lint وDebug compilation و165 اختباراً مع فشل اختبار واحد في mutation-cancellation test؛ تم عزل الاختبار عن Android Log وإعادة تشغيل CI.
- لا تعتمد Prompt 12 ولا تنتقل إلى Prompt 13 حتى نجاح CI ومراجعة ودمج PR #72 وإغلاق PR #61 القديم.


## نتيجة Prompt 12 — 2026-12-06

- PR #72 مدمج في main بالـ commit `2e6d7a9b6c32a5b89d7a0800206fce2c97336222`.
- CI PR [47688011855](https://github.com/SACM871/SAMASSVOD/actions/runs/47688011855) — success: Android Lint وUnit Tests وDebug APK. Signed Release skipped على PR وفق workflow.
- PR #61 الأصلي أُغلق باعتباره superseded؛ AI-002 report قُبل ودُمج في PR #68.
- تم إغلاق F-01 إلى F-04: استعادة نتائج القواعد، atomic execution gate، cancellation token للمعاينة، عرض كامل المسارات والتعارضات. أضيفت اختبارات preflight، عدم وجود نتائج، partial transfer، cancellation، Backup/Restore.
- رُبط إلغاء OperationQueue بطلبات OpenList same-server/cross-server، بما فيها upload/download/copy/move/delete/list/details/create-folder؛ يتم فحص الإلغاء قبل حذف المصدر في move.
- SQLite schema version 20، migration 19→20، وحفظ/استعادة automation_rule_item_results.
- CI main بعد الدمج [47688559498](https://github.com/SACM871/SAMASSVOD/actions/runs/47688559498) — success، بما فيه Signed Release APK؛ يمكن الانتقال إلى Prompt 13.
- QA جهاز حقيقي وOpenList حي وSAF provider يبقى مؤجلاً إلى Prompt 17، ولا يعده CI منجزاً.

## نطاق المنتج المستقبلي — موثق ومؤجل التنفيذ (2026-12-07)

- أُضيفت وثيقة [FUTURE_PRODUCT_FEATURES_SPEC_AR.md](FUTURE_PRODUCT_FEATURES_SPEC_AR.md) لتثبيت متطلبات المالك للمرحلة التطويرية التالية.
- النطاق يشمل المكتبة الموحدة ومكتبات المصادر مع الاكتشاف التلقائي والمراجعة اليدوية، TMDB والتخزين المحلي الدائم والعمل دون إنترنت والنسخ/الاستعادة، مركز إدارة OpenList ولوحة الإحصاءات، Developer Mode والسجلات ومركز الاختبارات.
- هذه المتطلبات موثقة فقط ولم يبدأ تنفيذها الكامل. لا توسّع مهام إغلاق Prompts 0–16 بها؛ تعاد جدولتها بعد إغلاق النطاق الحالي وQA، وفق الوثيقة.
- أي إحصاءات أو سعات يجب أن تستند إلى بيانات فعلية؛ OpenList يبقى مصدر الحقيقة للملفات والمسارات، ونسخة TMDB تحفظ البيانات الوصفية والصور ولا تحفظ ملفات الفيديو.

## تحديث خارطة الطريق — 2026-12-07 بعد PR #89

الحالة المرجعية: `main` عند `060c693d93664804377dd6a2edd4e89d243efb95`، وCI [47871918046](https://github.com/SACM871/SAMASSVOD/actions/runs/47871918046) ناجح.

- PRs المدمجة الأخيرة #84/#85/#87/#88/#89/#90/#96 موثقة في سجل التنفيذ؛ الدمج الجزئي لا يغلق Prompt تلقائياً.
- الأعمال المفتوحة التي تحتاج متابعة: #80 Settings، #86 File Manager، #91 Favorites/Recent، #92 Help Center، #93 Analytics، #94 Movies/Series، إضافة إلى #83 docs-conflict.
- ترتيب الدمج: تحقق من head/CI/review/mergeability، ادمج PR واحداً فقط، ثم انتظر نجاح CI على main قبل التالي. لا تدمج أي PR فاشل أو متعارض أو غير مراجع.
- AI-006 instrumentation/emulator وOpenList live/SAF/device QA تبقى DEFERRED / NOT_RUN إلى Prompt 17؛ لا تشغلها مبكراً.
- بعد إنهاء تكليفات علي الحالية AI-009/010/011، يبدأ طابور AI-017 إلى AI-026 بالتتابع وفق [خطة المهام العشر](ALI_AUTONOMOUS_TASK_QUEUE_AR.md)، دون انتظار موافقة سالم لبدء المهمة التالية بعد اكتمال المهمة الحالية وبوابات CI الذاتية.
- Prompt 17 لا يبدأ قبل إغلاق Prompts 0–16 وتوثيق الأدلة.


## تحديث خارطة الطريق — 2026-12-09 (بعد PR #125)

- main الحالي `6860614ff9e7e2fda201aa5d4310609c935e4375` وCI [48263147169](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48263147169) ناجح في Lint وUnit/Robolectric وDebug APK وSigned Release APK.
- AI-017: شريحة اختبارات presentation edge مدمجة عبر PR #125؛ Prompt 2 لا يزال PARTIAL لأن هذا لا يغطي جميع متطلبات pagination/request lifecycle ولا QA الحي.
- AI-018: PR #124 يحتاج تعديلات؛ CI الحالي سجل فشل اختبارين من 309 في AtomicBackupFileWriterTest. لا انتقال إلى AI-019 قبل استكمال مراجعة هذه المهمة أو مواصلة مهمة مستقلة لا تتداخل ملفاتها وفق الطابور.
- AI-009/#91 وAI-011/#99 ما زالا PRs مفتوحة على base قديم؛ لا تعتمد نتائج CI السابقة على رؤوس قديمة. يلزم reconciliation وCI على exact current-main HEAD.
- PR #122 و#113 و#71 و#83 توثيق متقادم؛ لا تدمج أي لقطة لا تعكس current main وحالة #124/#125.
- الخطوة التالية: استكمال مراجعة AI-018، ثم تسوية AI-009/AI-011 والتوثيق، ثم بقية المهام حسب ALI_AUTONOMOUS_TASK_QUEUE_AR.md.
- Prompt 17 يبقى محجوباً حتى إغلاق Prompts 0–16؛ كل اختبارات SAF/OpenList الحية والجهاز الحقيقي تبقى DEFERRED / NOT_RUN.


## تحديث متابعة — 2026-12-09، 09:05 UTC

- main = 6860614ff9e7e2fda201aa5d4310609c935e4375، CI main run 48263147169 SUCCESS.
- AI-018 / PR #124 HEAD 013744ac3a52dc4e021a04034f13963e9266d823 مبني على current main. التقدم: backup output injection seam، اختبار partial write، failed promotion test، وSAF cursor streaming/cancellation.
- CI 48266500079 cancelled خلال lint ولم يصل إلى Unit tests؛ لا يستوفي بوابة القبول.
- المتبقي لـ AI-018: partial result UI ar/en واختبارات result mapping، اختبار ScheduledBackupService DB ordering، تحديث التقرير، ثم CI أخضر على exact final HEAD.
- PR #91 و#99 لم تتم تسويتهما بعد، وهما من متطلبات إغلاق الأعمال السابقة قبل الانتقال في طابور AI-017–AI-026.
- PR #126 وثائقي فقط وCI الحالي له نجح على HEAD السابق قبل هذا الملحق؛ يجب إعادة CI بعد تحديثه.



---

## تحديث خارطة الطريق — 2026-12-09 (بعد مراجعة AI-018/AI-019)

- main لا يزال عند `6860614ff9e7e2fda201aa5d4310609c935e4375`؛ CI [48263147169](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48263147169) SUCCESS بما فيه Signed Release APK.
- AI-018 / #124: CHANGES_REQUIRED. CI [48269240991](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48269240991) ناجح على HEAD `4a5c71b...`، لكن combined-state test ما زال غائباً، وSAF traversal ما زال يستدعي walk للابن أثناء فتح Cursor الأب. يلزم إصلاح واختبار depth/cancellation قبل القبول.
- AI-019 / #127: CHANGES_REQUIRED. CI [48275336202](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48275336202) ناجح على HEAD `01bff4c...`؛ لكن عمليات insertWithOnConflict في مجموعات الاستعادة غير مفحوصة بالكامل، كما أن rollback settings/baseline غير مثبت باختبار.
- #91/#99 ما زالا على base قديم، ويجب reconciliation بعد استقرار AI-018/019، مع المحافظة على اختبارات DB وUI والتقارير.
- PRs التوثيق #122/#113/#83/#71 لا تغلق قبل مقارنة ودمج محتواها الفريد في لقطة current-main واحدة.
- لا يبدأ Prompt 17 قبل إغلاق Prompts 0–16. اختبارات الجهاز وSAF/OpenList الحية تبقى DEFERRED / NOT_RUN حتى تنفيذها فعلياً.



## متابعة AI-018 — 2026-12-09 (بعد إصلاح cursor lifecycle)

- AI-018 / PR #124 HEAD `5a3176f891d877d41b329ded2714f867024cbff9`; CI [48278297997](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48278297997) SUCCESS على exact HEAD، Artifact `16269384443`.
- راجع سالم traversal iterative واختبار عمق 1,200/cancellation والحالة المركبة بالعربية والإنجليزية، واختبارات atomic write/promotion وScheduledBackupService؛ الكود اجتاز مراجعة هذه الملاحظات.
- المتبقي: تحديث تقرير AI-018 بالـ SHA وCI/artifact ثم CI جديد على exact report-bearing HEAD. لا يُغلق AI-018 ولا Prompt 6 بالكامل قبل ذلك؛ QA الجهاز وSAF provider/OpenList الحي مؤجل إلى Prompt 17.
- AI-019/#127 يبقى CHANGES_REQUIRED/PAUSED حتى إغلاق AI-018؛ ما زالت مسارات restore insert وrollback settings/baseline تحتاج معالجة.



## تحديث خارطة الطريق — 2026-12-09 (بعد PR #128)

- main الحالي `7912ac24c87f084a723353a4fd11c0f4c5e85a50`; PR #126/#128 مدمجان بعد نجاح CI على exact PR HEAD.
- AI-018 / Prompt 6: كود scan/backup reliability اجتاز مراجعة سالم وCI على HEAD `5a3176f...`; لا يزال التقرير النهائي وCI على report-bearing HEAD شرطاً قبل ACCEPTED. QA SAF الحقيقي وOpenList والهاتف مؤجل إلى Prompt 17.
- AI-019 / Prompt 8: PAUSED / CHANGES_REQUIRED بسبب account metadata, incremental rule IDs/results, recent_files metadata, insert failures, appVersion/compatibility, encryption/password, وrollback after settings. لا يعتبر Prompt 8 مكتملًا.
- #91/#99 ينتظران مزامنة current main بعد إغلاق AI-018؛ لا force-push/rebase/cherry-pick.
- #122/#113/#83/#71 تبقى مفتوحة حتى تسوية كل المحتوى التاريخي؛ نسختا خطة Prompt 17 من #113/#83 محفوظتان في main.

## Roadmap update after AI-018 merge — 2026-12-09

- Current main: `69452b7cb7910d7f64a606de5212f37616b71c10`; main CI [48300036401](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48300036401) SUCCESS, including signed Release APK.
- **Prompt 6:** AI-018 implementation merged via PR #124. Scan result presentation, iterative SAF traversal, atomic backup writing/promotion, and scheduled backup ordering are covered by tests. Prompt 6 remains PARTIAL because remote scanner/service end-to-end resume and real-device SAF/OpenList QA are not proven.
- **Prompt 8:** PARTIAL / ACTIVE. AI-019 PR #127 is reactivated. Remaining integrity work: account metadata/token preservation, automation rule IDs and item-result replacement, recent_files metadata, restore insert failure handling, manifest compatibility, encrypted backup/password validation, and rollback after settings apply.
- Ali must sync PR #127 with current main by merge (not rebase/force-push) and submit exact-head CI. Salem independently reviews before acceptance.
- Prompts 0–16 remain under review; Prompt 17 has NOT STARTED until all code/spec gaps are closed. Device, SAF-provider, OpenList-live, install/update, and data-preservation QA remain final-stage gates.


## لقطة تاريخية لخارطة الطريق بعد مراجعة AI-019 — 2026-12-09

- AI-018 / Prompt 6 مقبول ومدمج؛ Prompt 6 يبقى PARTIAL إلى حين إثبات remote scanner/service resume وQA الهاتف/SAF/OpenList في Prompt 17.
- AI-019 / Prompt 8: PR #127 وصل إلى exact report-bearing HEAD 7b4392130d92eabaa3a28fa312f5526093b4516a وCI #48309836708 SUCCESS، لكن قرار سالم الحالي CHANGES_REQUIRED.
- الملاحظات المفتوحة: استكمال نسخ/استعادة تفضيلات SettingsRepository (theme/language/high contrast/grid/sort/visibility/notifications)، وإثبات rollback كامل لمفاتيح SharedPreferences التي لم تكن موجودة قبل الاستعادة.
- علي يصلح على نفس الفرع/PR ويحدث التقرير وCI. لا AI-020 قبل قبول ودمج AI-019.
- خالد سلّم تدقيقي KH-001 الأمن وKH-002 اللغة/RTL كتقارير READ-ONLY دون تعديل التطبيق؛ وقد قُبلا ودُمجا في PR #132 و#133. لا يبدأ مهاماً جديدة حتى تكليف سالم.
- Prompt 17 لم يبدأ، وتظل اختبارات الهاتف الحقيقي وSAF provider وOpenList live والترقية/الاستعادة على جهاز مؤجلة.


## سجل تاريخي — تدقيقات خالد KH-001/KH-002 — نتائج مراجعة سالم — 2026-12-09

- KH-001 وKH-002 اكتملتا كتقارير فقط، وقبلهما سالم بعد مراجعة الكود والأدلة. PR #132 و#133 مدمجان؛ CI exact heads #48318165864 و#48319113122 SUCCESS.
- لا تغلق هذه التقارير findings؛ تم تحديد backlog أمني وLocalization/Accessibility في سجل المشاكل. لا ينفذ علي أي بند جديد قبل إغلاق AI-019 ذي الأولوية.
- خالد ينتظر تكليفاً جديداً ولا يبدأ مهاماً إضافية ذاتياً.
- main الحالي eaf514d98a35ae51e69c3882c90e7285f99805da؛ CI #48320914450 كان IN_PROGRESS عند آخر تحقق.


## لقطة حالة تاريخية قبل نقل مهام سعود — 2026-12-09

- Current main: eaf514d98a35ae51e69c3882c90e7285f99805da؛ CI #48320914450 SUCCESS.
- AI-019 / Prompt 8 / PR #127 ما زال ACTIVE / CHANGES_REQUIRED بملكية علي؛ المطلوب فقط استكمال SettingsRepository snapshot/restore واختبار rollback الدقيق وفق Issue #77 comment 7553416178. لا يبدأ AI-020.
- KH-001 وKH-002 اكتملتا كتقارير تدقيق فقط، وقبلهما سالم ودُمجتا في #132/#133؛ findings تبقى OPEN، وخالد ينتظر تكليفاً جديداً.
- PR #134 تحديث توثيقي من سالم، ولا يتضمن تغييرات تطبيق؛ يظل Draft حتى CI على exact final HEAD ومراجعة diff.
\n\n## لقطة تاريخية — ضم سعود وتوسيع دور خالد قبل نقل المهام (2026-12-09)\n\n- خالد: طابور KH-003..KH-007 على Prompts 0 و7 و9 و12 و13؛ يبدأ بتحليل الأساس الهندسي Prompt 0، ثم Offline Index، Movies/Series، Rules & Batch، Transfer integrity.\n- سعود: طابور SD-001..SD-005 على Prompts 10 و11 و14 و15 و16؛ يبدأ بتحليل Analytics ثم Account Comparison ثم Favorites/Recent ثم Help Center ثم Settings.\n- هذه تكليفات مخططة ومتسلسلة وليست تصريحاً بتجاوز ترتيب Prompts. التنفيذ البرمجي لأي مرحلة لاحقة ينتظر إغلاق الاعتماديات السابقة.\n- AI-019/Prompt 8 ما زال علي-owned وCHANGES_REQUIRED في PR #127؛ لا يبدأ AI-020 ولا Prompt 9+ implementation قبل إغلاق البوابة المناسبة.\n- راجع `docs/AI_TEAM_ROLES_AND_TASKS_AR.md` وIssue #77 للملفات والاختبارات ومعايير التسليم.\n

## تصحيح حالة AI-019 بعد تسليم علي — 2026-12-09

- علي دمج main `eaf514d98a35ae51e69c3882c90e7285f99805da` في فرع AI-019 بعملية merge عادية، وأصبح الفرع 0 commits behind.
- كود الإصلاحات المقدم: `da88643d838bd012293d77c75aba5576666973ed`.
- التغييرات المبلغ عنها: استكمال whitelist غير السرية من SettingsRepository في backup/restore، التطبيع عبر SettingsPolicy، إزالة مفاتيح whitelist غير الموجودة في snapshot لضمان rollback دقيق، واختبارات round-trip وfault injection بعد تطبيق settings تشمل DB/baseline/SharedPreferences.
- CI #48327961797 على exact HEAD أعلاه كان IN_PROGRESS عند تحديث هذه اللقطة؛ Unit/Robolectric وDebug APK لم تكن قد بدأت. لا تسجل PASS قبل إعادة الفحص.
- الحالة SUBMITTED / UNDER_PRIMARY_REVIEW مبدئياً، وليست ACCEPTED. سالم يعيد مراجعة diff والاختبارات بعد اكتمال CI. لا merge ولا AI-020 حتى قرار القبول النهائي.
- لا يغيّر ذلك طابور سعود وخالد: التحليل وخطط الاختبار مسموحة، والتنفيذ البرمجي يظل تابعاً لترتيب Prompts وتثبيت ملكية الملفات.


## تصحيح حالة تسليم AI-019 — 2026-12-09

- آخر HEAD من علي `da88643d838bd012293d77c75aba5576666973ed`; CI #48327961797 انتهى CANCELLED عند Android Lint، ولم تبدأ Unit/Robolectric أو Debug APK. طلب سالم إعادة CI على exact final HEAD.
- لا اعتماد أو دمج لـ AI-019 ولا بدء AI-020 قبل CI ناجح ومراجعة diff مستقلة.
- PR #135 يوثق فريق سعود وخالد؛ تغييرات docs/reports فقط، وCI على HEAD الحالي قيد التنفيذ.


## تحديث بوابة Prompt 8 بعد مراجعة سالم الثالثة — 2026-12-09

- AI-019 / PR #127 لا يزال ACTIVE / CHANGES_REQUIRED ومالك التنفيذ علي.
- إصلاحات إعدادات التطبيق وrollback لمفاتيح SharedPreferences موجودة في HEAD `71e5d89a89855693a80d2e2f0c9354fbe3f42bcd`؛ CI #48328641316 SUCCESS وartifact #16296878991.
- ظهر finding إضافي: rollback لا يزيل الحسابات الجديدة التي أضافها Full/Incremental restore قبل حدوث الفشل. يلزم rollback دقيق لمجموعة الحسابات مع الحفاظ على بيانات الاعتماد والجلسات المحلية.
- التصحيح في Issue #77 comment 7555470430. لا يبدأ AI-020 ولا ينتقل التنفيذ إلى المرحلة التالية قبل قبول ودمج AI-019.
- Prompt 17 لم يبدأ؛ اختبارات الجهاز الحقيقي وSAF/OpenList الحي ما زالت NOT_RUN.


## تحديث توزيع التنفيذ — 2026-12-09

- تم إيقاف سعود مؤقتاً عن العمل، وحُفظت جميع آثاره التاريخية. لا يُسند إليه عمل جديد حتى إعادة تفعيل صريحة.
- نقل سالم SD-001..SD-005 إلى خالد تحت KH-008..KH-012؛ أصبح لدى خالد عشر مهام KH-003..KH-012. التسلسل حسب Prompts لا حسب أرقام KH، كما هو موضح في `docs/AI_TEAM_ROLES_AND_TASKS_AR.md`.
- KH-008 / Prompt 10 يبدأ من تحليل سعود المحفوظ في Issue #77 comment 7555637859، ويغطي reconciliation ومصفوفة الفلاتر/الرسوم وحالات البيانات؛ worker/generation guard مدمج في PR #93 ولا يعاد تنفيذه.
- KH-009 Prompt 11، KH-010 Prompt 14، KH-011 Prompt 15، KH-012 Prompt 16. KH-012 لا يغير الكود قبل دمج AI-019 وموافقة سالم على نطاق الملفات.
- AI-019/#127 ما زال CHANGES_REQUIRED / UNDER_PRIMARY_REVIEW؛ CI #48331712846 SUCCESS على أحدث HEAD المعروف `a40ba8e799bbb2e031db9ec0ae06b9c716bef47f`، لكن finding account metadata rollback يحتاج مراجعة سالم مستقلة قبل القبول. AI-020 محجوب.
- Prompt 17 لم يبدأ؛ جميع QA الهاتف/SAF/OpenList الحي والتوقيع/التثبيت/الترقية النهائي DEFERRED / NOT_RUN.


## تحديث حاكم بعد نقل مهام سعود إلى خالد — 2026-12-09

- main المرجعي الحالي: `eaf514d98a35ae51e69c3882c90e7285f99805da`؛ main CI #48320914450 SUCCESS.
- سعود PAUSED مؤقتاً؛ لا commits/PRs أو مهام جديدة حتى إعادة تفعيل صريحة. آثاره السابقة محفوظة.
- خالد يملك KH-003..KH-012 (عشر مهام) بالتسلسل: KH-003 P0 → KH-004 P7 → KH-005 P9 → KH-008 P10 → KH-009 P11 → KH-006 P12 → KH-007 P13 → KH-010 P14 → KH-011 P15 → KH-012 P16. المهمة النشطة الوحيدة الآن KH-003: تحليل Prompt 0 وخطة الملفات/الاختبارات، دون refactor أو تعديل كود قبل موافقة سالم.
- علي يملك AI-019 / PR #127 فقط؛ HEAD `a40ba8e799bbb2e031db9ec0ae06b9c716bef47f`; CI #48331712846 SUCCESS، لكن finding rollback للحسابات الجديدة بعد فشل Full/Incremental restore ما زال مفتوحاً. الحالة CHANGES_REQUIRED / UNDER_PRIMARY_REVIEW؛ لا AI-020 ولا دمج.
- PR #135 توثيق الفريق فقط، HEAD `c63de7d9c5cfb716974ed610743953181dae6ae7`, 15 ملف توثيق/تقارير، 47 ahead / 0 behind main؛ exact-head CI #48336466035 IN_PROGRESS (Android Lint). يبقى Draft/Open حتى نجاح CI ومراجعة سالم.
- PR #134 أقدم ومتداخل ومحفوظ؛ لا دمج أو حذف. PR #91 و#99 اختبارات فريدة قديمة تحتاج مزامنة main وCI جديد ومراجعة مستقلة؛ لا تُحذف. PRs التوثيق التاريخية #71/#83/#113/#122 تحفظ حتى مقارنة المحتوى الفريد.
- Prompt 17 لم يبدأ؛ Android instrumentation/emulator، جهاز حقيقي، SAF provider حي، OpenList live، المشغل الفعلي، الترقية/الاستعادة على جهاز مثبت وRelease signing/install QA: DEFERRED / NOT_RUN.
- مسؤولية سالم الحالية: قيادة المراجعة والقبول، إغلاق AI-019 gate، مراجعة/إنهاء PR #135، تدقيق PRs الفريدة القديمة وتحديث التوثيق/سجل المشاكل. لا يكتب سالم في فرع علي أو خالد.
