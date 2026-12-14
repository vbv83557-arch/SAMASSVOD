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


---

## Roadmap update — 2026-12-10 (after PR #142)

- Current main: 9f9d9814ebe724eaa01df1dfc320c6437568d034; PR #142 merged the Salem archive link into docs/README.md.
- Post-merge main CI #48507248753 is IN_PROGRESS. Pre-merge retry #48504076983 completed SUCCESS after a first attempt failed due to MavenArtifactFetcher dependency-download IOExceptions.
- Prompt 14 / AI-027: eight DB regression tests are in PR #91. Code review is positive and exact report-bearing CI #48506354204 is SUCCESS, but the report's final pending-CI statement must be corrected and revalidated before acceptance. Prompt 14 UI coverage remains separate under AI-028 / PR #99 and is CHANGES_REQUIRED.
- Prompt 7 / KH-004: account-local atomic deletion and active TEMP scan guard are implemented in PR #137; CI #48506122613 found one failing test fixture because account A's scan was left active. Fix the fixture without weakening the guard, update the report/PR body, and rerun exact-head CI. Prompt 7 remains PARTIAL.
- Prompt 0 / KH-003: PR #136 remains CHANGES_REQUIRED for filtering/submit assertions, 14dp spacing and report synchronization.
- PR #140 remains divergent from current main (28 ahead / 7 behind); do not merge until the entire docs diff is reconciled. Historical docs PRs remain preserved.
- Prompt 17 remains NOT STARTED; live Android, SAF-provider, OpenList, upgrade and release QA remain final-stage gates.


---

## Live status correction — 2026-12-10 (after exact-head CI completion)

- Main remains `9f9d9814ebe724eaa01df1dfc320c6437568d034`; post-PR-142 main CI #48507248753 is **SUCCESS**. Debug artifact #16385117534 (3,854,848 bytes; SHA-256 8b70cd0babb6489ce06b40b73b530d5127b78c6a9a9753ffe806ad6596e3e043); Signed Release artifact #16384047458 (2,671,911 bytes; SHA-256 f1606bea3c32d96764b50b6b9267950d6c78ac3cb07dab45a6212b6ebfdae61b).
- AI-027 / PR #91: report correction HEAD `1c574766e781a303dd864ce5bd367a1ff76a607a`; CI #48508201743 **SUCCESS** (Lint, Unit/Robolectric, Debug APK/artifact). Artifact #16384658309 (3,858,690 bytes; SHA-256 2ac8308b20cebeafe1677af16318b6a7ac6133d501c90d0003843d6fa2f62660). Branch remains 22 ahead / 2 behind main; merge-base 0c800f4. Ali must merge current main 9f9d981 normally, update report/PR metadata and run CI on the synchronized final HEAD. Status UNDER_PRIMARY_REVIEW.
- KH-004 / PR #137: report-bearing HEAD `7263acbde8250a822701f7b2d1d08fb602783762`; CI #48508293946 **SUCCESS** (Lint, Unit/Robolectric, Debug APK/artifact). Artifact #16384839781 (3,855,514 bytes; SHA-256 611bc1de6d52f2811e376d209452a187cff3b4d7861e907278711ea149d18ea2). Branch remains 11 ahead / 2 behind main; merge-base 0c800f4. Khaled must merge current main 9f9d981 normally, update report/PR metadata and run CI on the synchronized final report-bearing HEAD. Status UNDER_PRIMARY_REVIEW, not accepted.
- PR #143 docs refresh: CI #48508471555 **SUCCESS** on exact HEAD `00b138c3048ed48db268177fc3a830da408e70e9`; artifact #16383529569 (3,855,331 bytes; SHA-256 a37502f80eac4d2f203c3ba9e18825045bc81800077791506820ba8a1af4ebcd). This CI validates the prior docs snapshot; a further dated delta update is being added now.
- Branch divergence recheck against main 9f9d981: KH-003 #136 = 6 ahead / 9 behind; AI-028 #99 = 28 ahead / 2 behind; PR #140 = 28 ahead / 9 behind; historical PR #134 = 52 ahead / 57 behind; PR #135 = 64 ahead / 53 behind. Preserve all historical branches and unique content.
- Prompt 17 remains NOT STARTED; no live device/SAF/OpenList QA is claimed.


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

## Latest live-state correction — 2026-12-10 (supersedes earlier dated snapshots)

- Current main: `9f9d9814ebe724eaa01df1dfc320c6437568d034`; post-PR-142 main CI #48507248753 SUCCESS (Lint, Unit/Robolectric, Debug APK and Signed Release APK).
- AI-027 / PR #91: synchronized HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`, 24 ahead / 0 behind. CI #48509430396 SUCCESS on exact HEAD; scope guard, Lint, Unit/Robolectric, Debug APK/artifact PASS; Signed Release skipped. Artifact #16385551643 (3,857,925 bytes). Code review positive/test-only, but report still says exact-head CI pending and does not record this run/artifact. Status UNDER_PRIMARY_REVIEW until report + PR body correction and new exact report-bearing HEAD CI.
- AI-028 / PR #99: synchronized HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`, 30 ahead / 0 behind. CI #48509437529 SUCCESS; scope guard, Lint, Unit/Robolectric, Debug APK/artifact PASS; Signed Release skipped. Artifact #16385234157 (3,869,147 bytes). Compact Dashboard/drawer scroll range and interaction, Footer visibility, and observable teardown failures are covered. Pause/resume is covered, but Activity recreation is not; add recreation coverage or evidence-based non-applicability. Report/PR metadata stale. Status CHANGES_REQUIRED.
- AI-019 report correction / PR #144: docs-only one-file update, HEAD `d2168872d46fc03348855951d3a8065e1a2047df`; CI #48511023694 was IN_PROGRESS at this snapshot. Wait for exact-head CI; if report updated with its result, rerun CI on the final report-bearing HEAD.
- KH-004 / PR #137: synchronized HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`, 14 ahead / 0 behind. CI #48510909204 SUCCESS; Lint, Unit/Robolectric, Debug artifact PASS; Signed Release skipped. Artifact #16386357729 (3,856,472 bytes). Code review positive: Running/Paused/Interrupted incl. TEMP guard, transaction recheck, run_id child cleanup, account isolation and bilingual UI. Report still cites earlier CI/HEAD and PR body says INDEXING-only; update both to exact current HEAD/run/artifact and run CI on final report-bearing HEAD. Status UNDER_PRIMARY_REVIEW.
- KH-003 / PR #136: CHANGES_REQUIRED, 6 ahead / 9 behind. Remaining: real query/filter result assertions, IME submit callback, restore 14dp bottom spacing, report/PR sync. KH-003 and KH-004 both touch MainActivity.kt; pause new KH-003 MainActivity edits until KH-004 is finalized. Then sync main normally and continue KH-003.
- PR #143 docs-only: 14 files, 27 commits, HEAD `a6c863d955a74bba9125daface31e8ba3d9d3f7d`, 27 ahead / 0 behind. CI #48510065392 SUCCESS on exact HEAD; artifact #16385761060 (3,851,660 bytes). This new addendum creates a new HEAD and requires fresh exact-head CI before merge.
- PR #140 remains 28 ahead / 9 behind; preserve PR #134/#135 and #71/#83/#113/#122 pending unique-content reconciliation. Do not merge stale snapshots or delete historical refs.
- Prompt 17 NOT STARTED. Physical Android device, live SAF provider, live OpenList, install/upgrade/restore and external-player QA remain NOT_RUN.
- No code PR is ACCEPTED or MERGED in this update. Salem retains independent review, acceptance and merge authority.


---

## Newest verified CI and autonomous-task correction — 2026-12-10

- PR #143 previous docs HEAD `ff3e5820c3ff284e4c4d62103b2076ada7c6d1fd`: CI #48512731229 SUCCESS (scope guard, Lint, Unit/Robolectric, Debug APK/artifact); artifact #16385927932, 3,855,031 bytes, ZIP SHA-256 `192637f3ae0bfd6f45fdb9e4d823b6ff049201de8bbaf8bc52bf8fd88eb2da3c`. This new addendum makes another docs HEAD and requires a fresh exact-head CI.
- AI-021 / PR #145 / Prompt 10: exact HEAD `f0ea45cca52bba9451fc0519709732a33f730356`; CI #48511982263 SUCCESS (scope guard, Lint, Unit/Robolectric, Debug APK/artifact); artifact #16387667052, 3,853,126 bytes, ZIP SHA-256 `335b501ba5d8203c61e03d4294fb1082f9efa2350975f1db572994051d490921`. Test-only diff, 3 ahead / 0 behind; code review positive. AI-021 report still says CI pending and must record the run/artifact, then exact report-bearing CI. It also needs to reconcile why PR #108 (historically labelled AI-016 / Prompt 9) is counted as satisfying queue item AI-020 / Prompt 9; preserve historical IDs and map criteria explicitly. Do not silently skip AI-020.
- AI-019 report correction / PR #144: exact HEAD `d2168872d46fc03348855951d3a8065e1a2047df`; CI #48511023694 SUCCESS, artifact #16387206167 (3,855,337 bytes; SHA-256 `018eaa0347547afb62879f63a49ae7b3975db2b5105c95672292a24b0adcb5b6`). PR body records success; report still records the prior run and requires an exact correction plus new CI.
- AI-027 / PR #91 remains UNDER_PRIMARY_REVIEW: HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`, CI #48509430396 SUCCESS, artifact #16385551643; report still has stale pending-CI ending.
- AI-028 / PR #99 remains CHANGES_REQUIRED: HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`, CI #48509437529 SUCCESS, artifact #16385234157; compact scrolling and teardown coverage pass review, but Activity recreation must be tested or excluded with evidence; report remains stale.
- KH-004 / PR #137 remains UNDER_PRIMARY_REVIEW: HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`, CI #48510909204 SUCCESS, artifact #16386357729; code review positive, but report/PR metadata need exact CI/HEAD correction and new CI.
- KH-003 / PR #136 remains CHANGES_REQUIRED; pause MainActivity edits until KH-004 is finalized due shared-file overlap. Then sync main and close query/filter, IME, 14dp and report findings.
- PR #140 remains 28 ahead / 9 behind; preserve historical #134/#135 and #71/#83/#113/#122.
- Prompt 17 NOT_STARTED; physical-device, SAF-provider, OpenList-live, install/upgrade and external-player QA remain NOT_RUN. No code PR accepted or merged in this update; Salem retains final authority.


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


---

## تصحيح مرجع Artifact لتشغيل توثيق سالم — 2026-12-10

[VERIFIED] CI #48516914490 SUCCESS على exact HEAD `0c362ac465ec403c1b14d0c7465a94ffbafe00df`: Android scope guard وLint وUnit/Robolectric وDebug APK ورفع artifact PASS؛ Signed Release SKIPPED لحدث pull_request.
- Artifact الصحيح: #16391466868، الاسم `samavod-debug-58e6188961d991ec43b59a6a1afd5cdead8c8739`، الحجم 3,854,777 bytes.
- أي رقم Artifact مختلف في ملحق سابق كان غير صحيح؛ هذا التصحيح هو المرجع المعتمد ويحافظ على السجل التاريخي.
- هذا الملحق يغير التقرير؛ يلزم CI جديد على exact report-bearing HEAD الناتج قبل الدمج.

## أحدث الحالة التشغيلية بعد دمج KH-004 — 2026-12-10

### main والدمج
- main الحالي: af8588652b978bac1f13c7e2c2750d7350774871.
- KH-004 / PR #137: ACCEPTED وMERGED في af8588652b978bac1f13c7e2c2750d7350774871 بعد مراجعة سالم المستقلة. أضاف حذفاً ذرياً لفهرس الحساب وسجلات الفحص مع منع الحذف أثناء Running/Paused/Interrupted، بما في ذلك TEMP.
- Main CI #48521640724 SUCCESS على exact merge SHA؛ Android Lint وUnit/Robolectric وDebug APK وSigned Release APK PASS. Debug artifact #16391998792 (3,854,429 bytes)، Release artifact #16392361648 (2,673,198 bytes).

### المهام النشطة
- KH-003 / PR #136: HEAD 8fa5d7a9dce77957d76e415ed5091c603faac568؛ CI #48519779227 SUCCESS، artifact #16390799479. المراجعة البرمجية الأولية إيجابية: query/filter results وIME submit once و14dp spacing وRTL/LTR. الفرع ما زال قديماً بالنسبة إلى main الجديد؛ خالد مطالب بدمج main af858865 بدمج عادي، والحفاظ على تغييرات KH-004 في MainActivity، ثم تحديث التقرير وتشغيل CI على الرأس النهائي. الحالة UNDER_PRIMARY_REVIEW.
- KH-005 / PR #146: تحليل Prompt 9 فقط، HEAD 7d3df41289bae18187e1689db1e31ee9264d8c1c؛ CI #48521623851 SUCCESS، artifact #16393421050 (3,851,483 bytes). التقرير يحدد فجوات thumbnail rendering وبحث/فرز حلقات المسلسل ودلالة modified مقابل addedAt واختبارات التشغيل. يجب تحديث التحليل بعد main الجديد. لا كود ولا ملكية MainActivity مفوضة.
- AI-021 / PR #145: HEAD 12b5974355953f145c73a0add34d52114cc2b1b2؛ CI #48521120535 SUCCESS، artifact #16392965933 (3,854,475 bytes). مراجعة اختبارات Analytics/lifecycle إيجابية مبدئياً؛ يلزم مزامنة الفرع مع main الجديد ثم CI نهائي.
- AI-027 / PR #91: HEAD c1498de00f904e724986fc0d683385e6f3575a67؛ CI #48521133747 SUCCESS، artifact #16391701983 (3,855,526 bytes). مراجعة اختبارات Favorites/Recent DB إيجابية مبدئياً؛ يلزم مزامنة main ثم CI نهائي.
- AI-028 / PR #99: HEAD b234d71668f8548fe644a30780648f66f94beacd؛ CI #48521142286 SUCCESS، artifact #16393210586 (3,870,957 bytes). الاختبارات تشمل compact scrolling/footer وpause/resume وActivity recreation؛ المراجعة إيجابية مبدئياً؛ يلزم مزامنة main ثم CI نهائي.
- AI-019 report correction / PR #144: تقرير ما بعد دمج AI-019/PR #127، HEAD d2168872d46fc03348855951d3a8065e1a2047df، CI #48511023694 SUCCESS، artifact #16387206167. PR توثيقي فقط، Draft/Open، محفوظ للمراجعة.

### بوابات وتعارضات
- لا قبول نهائي لـKH-003 أو AI-021/027/028 حتى مزامنة current main وCI على exact final HEAD ومراجعة سالم.
- KH-003 وKH-005 لا يملكان حالياً حق تعديل MainActivity بالتوازي؛ لا يبدأ تنفيذ KH-005 حتى تثبيت ملكية الملفات بقرار سالم.
- Prompt 9 ما زال مفتوحاً: Grid موجود، لكن thumbnails المتاحة لا تُعرض؛ تفاصيل المسلسل لا توفر بحثاً/فرزاً داخلياً؛ addedAt غير موجود في نموذج البيانات؛ اختبار التشغيل الحي مؤجل.
- Prompt 17 NOT STARTED. هاتف فعلي وSAF provider وOpenList live وتشغيل وسائط حقيقية والترقية/الاستعادة على جهاز NOT_RUN/DEFERRED.
- PR #140/#134/#135/#122/#113/#83/#71 محفوظة ولا تُحذف؛ تتم تسوية المحتوى الفريد لاحقاً.

## تصحيح الحالة بعد مزامنة فروع علي وفتح AI-022 — 2026-12-10

### الحالة المؤكدة
- main = af8588652b978bac1f13c7e2c2750d7350774871؛ main CI #48521640724 SUCCESS (Lint، Unit/Robolectric، Debug APK، Signed Release APK).
- KH-004/#137 ACCEPTED وMERGED عند af8588652b978bac1f13c7e2c2750d7350774871.
- AI-021/#145: synchronized HEAD 8d85b7028cdc90597afbd93a8a4b27b1538a6473، 11 ahead / 0 behind، CI #48523996658 SUCCESS، artifact #16394217189 (3,859,191 bytes).
- AI-027/#91: synchronized HEAD d55e854335b93755e9eb776e632c7956e55e42f6، 29 ahead / 0 behind، CI #48524007600 SUCCESS، artifact #16393917874 (3,857,636 bytes).
- AI-028/#99: synchronized HEAD f406360a513e39b92581ed8a7b77e29ca9fae5a9، 37 ahead / 0 behind، CI #48524017418 SUCCESS، artifact #16394042226 (3,873,586 bytes).
- AI-022/#147: HEAD 44bd7f8cc6337e01a5eea4446bc0862b26a20cd3، 4 ahead / 0 behind، CI #48524030568 SUCCESS، artifact #16394212570 (3,855,888 bytes). Test-only/report-only.
- تقارير علي الثلاثة AI-021/027/028 تحتاج ملحقاً يربط merge commit الحالي ونتيجة CI/artifact، ثم CI على exact report-bearing HEAD النهائي؛ لا تغييرات production مطلوبة حالياً. AI-022 يحتاج تحديث تقريره بنتيجة CI ثم CI على report-bearing HEAD.
- KH-003/#136 ما زال على HEAD 8fa5d7a9... المبني على main السابق؛ CI #48519779227 SUCCESS على الرأس القديم. يجب دمج main الحالي بدمج عادي وحفظ تغييري KH-004 وKH-003 في MainActivity، ثم تحديث التقرير وCI.
- KH-005/#146 تحليل Prompt 9 فقط، CI #48521623851 SUCCESS على HEAD 7d3df412... المبني على main السابق. يلزم تحديث التحليل على main بعد KH-004؛ لا كود ولا ملكية ملفات ممنوحة.
- PR #144 تقرير AI-019 بعد الدمج: CI #48511023694 SUCCESS على HEAD d2168872...، artifact #16387206167؛ يبقى Draft/Open للمراجعة.
- PR #143 توثيق سالم: HEAD f8d88ea6ffc715782c625f60f7df852e04f6edce، CI #48524156934 SUCCESS، artifact #16394272524 (3,858,991 bytes). هذا CI يخص الرأس السابق قبل ملحق AI-022 التالي؛ يلزم CI جديد على الرأس الناتج.
 
### تثبيت ملكية Prompt 11
- AI-022 / PR #147 يملك حصرياً ملفي AccountComparisonIndexPolicyTest.kt وAccountComparisonOperationOwnershipTest.kt وتقرير AI-022. اختبارات العملية متعددة الحسابات وunknown scope وحالات الفهرس partial/cancelled/unknown.
- KH-009 لاحقاً يقتصر على فجوات UI/state في ملفات اختبار منفصلة، ولا يحرر الملفين أو يعيد هذه assertions. لا كتابة متزامنة.
 
### Prompt 9 وتصحيح سجل المطابقة
- Grid والبحث/الفرز العام للأفلام والمسلسلات موجودة. FileItem.thumbnail يقرأ من OpenList لكنه لا يُعرض في بطاقات Grid؛ تفاصيل المسلسل لا توفر بحثاً/فرزاً داخلياً؛ FileItem/RemoteEntry لا يحتويان addedAt، والفرز الزمني يعتمد modified؛ اختبار التشغيل الحقيقي وفشل الاتصال غير مكتمل.
- Prompt 17 NOT STARTED؛ هاتف فعلي وSAF provider وOpenList live وتشغيل الوسائط والترقية/الاستعادة NOT_RUN/DEFERRED.
- لا دمج لأي PR من أعمال علي أو خالد في هذا التحديث. سالم وحده يقرر القبول والدمج.


## خارطة التنفيذ المعتمدة — Prompts 1–5 (2026-12-10)

P1: KH-013 Dashboard data + AI-029 Dashboard UI. P2: KH-014 File Manager core + SA-001 OpenList contract + AI-030 File Manager UI. P3: KH-015 Duplicate detection + SA-002 cleanup safety. P4: KH-016 Operations lifecycle + AI-031 Operations UI. P5: KH-017 More hub. لا يبدأ أي Prompt لاحق قبل إغلاق السابق. المهام gap-closure فقط مع الحفاظ على التنفيذ المدمج؛ راجع `docs/AI_WORK_ASSIGNMENTS.md` للتفاصيل والفروع والتقارير.

الأعمال النشطة السابقة KH-003/#136 وKH-005/#146 وAI-023/#149 تستمر حتى التسليم والمراجعة. لا تبدأ الطوابير القديمة غير المبدوءة KH-006..012 وAI-024..026. Prompt 17 مرحلة QA/verification فقط؛ لا feature coding. CI الآلي يبقى مطلوباً لكل PR، والاختبارات الحية والجهاز مؤجلة إلى 17.


## تصحيح حالة AI-023 بعد الدمج — 2026-12-10

- PR #149 / AI-023 قُبل كتقرير تسوية فقط بعد مراجعة سالم ودمج بدمج عادي عند `6595b5e314e8abb80e4876390168b1b0b54f28ad`.
- Exact-head CI #48546343962 SUCCESS على `273f3c5bae6b56d8c859df06e09fa1a581ab9789`؛ Debug artifact #16405244872 (3,878,952 bytes). Signed Release SKIPPED في PR workflow.
- لا تغييرات تطبيقية في #149. تبقى فجوتا KH-010 فقط ضمن ملكية خالد: UI Add Favorite للملف/المجلد، وRecent row metadata assertions للـlabel/kind/account/path/opened timestamp.
- AI-023 لم يعد مهمة نشطة؛ لا يبدأ AI-029 قبل إغلاق KH-003/#136 وKH-005/#146 ومراجعة توثيقات سالم PR #151، ثم بوابة Prompt 1.
- آخر main بعد الدمج: `6595b5e314e8abb80e4876390168b1b0b54f28ad`؛ يجب إعادة التحقق من CI على هذا SHA قبل تسجيل main post-merge PASS.


## نتيجة Main CI بعد دمج AI-023 — 2026-12-10

[VERIFIED] Main SHA `6595b5e314e8abb80e4876390168b1b0b54f28ad` اجتاز CI #48548706061 بنجاح: Android scope guard، Lint، Unit/Robolectric، Debug APK، وSigned Release APK كلها PASS. Debug artifact #16407102470 (3,875,845 bytes)؛ Release artifact #16406142302 (2,673,193 bytes). هذه نتيجة main exact SHA وليست اختبار هاتف فعلي أو OpenList/SAF live؛ تبقى تلك الاختبارات NOT_RUN حتى Prompt 17.



## تصحيح حاكم — التنفيذ المتوازي بين علي وخالد (2026-12-10)

[VERIFIED] main `3be0aebb24138d923d5f5df991b2d7d2de3e9b99`; Main post-merge CI #1086 / run `48573652117` SUCCESS.

يلغي هذا الملحق أي تعليمات أقدم تجعل علي ينتظر اكتمال مهمة خالد أو تبقيه READ-ONLY حتى اكتمال KH-013. القرار المسجل في Issue #77 comment 7590368466 هو المرجع الحالي:

1. علي وخالد يعملان بالتوازي في المهام المستقلة ذات الملفات غير المتداخلة.
2. الاعتماد يحجب نقطة الدمج/التكامل التي تحتاج contract غير جاهز فقط، ولا يحجب بناء الواجهة أو fixtures أو الاختبارات أو التحليل المستقل.
3. يجوز استخدام fixtures/fakes موثقة ومحدودة للاختبار والعرض، ولا يجوز تقديمها كبيانات إنتاجية أو تكرار نموذج backend.
4. لا تعديل متزامن على ملف واحد. ينشر كل منفذ exact base SHA وملفات allowlist/denylist وخطة الاختبار والعقد في Issue #77.
5. عند تعارض عقد، يتوقف adapter المعني وحده ويستمر باقي العمل المستقل مع تسجيل [BLOCKED].
6. ترتيب Prompts ترتيب أولوية وتغطية، وليس قفلاً زمنياً شاملاً. يسمح ببدء أي مهمة مستقلة مستوفية لمتطلباتها.
7. سالم وحده يراجع ويقبل ويدمج بعد diff كامل وCI على exact HEAD وفحوص البيانات والأمان والتوافق.

**التفعيل:** خالد يواصل KH-013 في فرعه المخصص. علي يبدأ AI-029 الآن بالتوازي، على ملفات UI/presentation/tests منفصلة، باستخدام fixtures تمثل حالات العقد المقترح؛ لا يلمس DashboardData.kt أو مصادر البيانات أو MainActivity.kt المشترك دون تفويض. AI-030 وAI-031 يمكنهما أيضاً تنفيذ أجزاء UI المستقلة بfixtures بالتوازي مع KH-014/KH-016، بينما ينتظر الربط الفعلي العقود المعتمدة.

لا يعاد تفعيل أي مهمة PAUSED/SUPERSEDED بهذا القرار. تقارير علي في docs/ai-reports/ali/ وتقارير خالد في docs/ai-reports/khaled/ وتقارير سالم في docs/ai-reports/salem/.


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

## لقطة خارطة الطريق — 2026-12-11 13:36 (+03:00)

- Prompt 1: عقد البيانات KH-013 مدمج؛ واجهة AI-029 لا تزال CHANGES_REQUIRED؛ لا يعتبر Prompt 1 مكتملاً قبل اعتماد الواجهة وتكاملها الفعلي.
- Prompt 2: SA-001 مدمج؛ KH-014 لم يبدأ، وAI-030 لا يُغلق حتى استكمال تكامله بعد KH-014.
- Prompt 3: SA-002 قيد مراجعة سالم؛ KH-015 لم يبدأ.
- Prompt 4: AI-031 test-only slice مدمج؛ KH-016 lifecycle لم يبدأ.
- Prompt 17: NOT_STARTED حتى اكتمال Prompts 0–16.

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

## أحدث خارطة طريق — 2026-12-11

- Prompt 1: KH-013 contract مدمج؛ AI-029 ينتظر exact-head CI ثم مراجعة سالم؛ production integration لم يكتمل.
- Prompt 2: SA-001 وAI-030 مدمجان ضمن النطاق المحدود؛ KH-014 audit accepted، implementation ينتظر دمج SA-002؛ تكامل Prompt 2 لم يكتمل.
- Prompt 3: SA-002 code CI ناجح، report-bearing CI قيد التنفيذ؛ KH-015 لم يبدأ.
- Prompt 4: AI-031 test-only merged؛ KH-016 lifecycle لم يبدأ.
- Prompt 5: KH-017 لم يبدأ.
- Prompt 17: NOT_STARTED.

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

## تكليف AI-032 — Prompt 5 More Hub UI presentation — 2026-12-11

[SALEM → ALI] تم تكليف علي بمهمة UI مستقلة بالتوازي مع SA-002/KH-014، دون تعديل الملفات المشتركة:
- Branch: `ai/ali/prompt-5-more-hub-ui`؛ base main `719722c945a7e838eb55bc7cff4f19c31be400a5`.
- Allowlist: `MoreHubUiPresentation.kt`, `MoreHubUiRenderer.kt`, `MoreHubUiPresentationTest.kt`, `MoreHubUiRendererTest.kt`, `docs/ai-reports/ali/AI-032-prompt-5-more-hub-ui.md` فقط.
- Denylist: `MainActivity.kt`, `Sections.kt`, `SideDrawer.kt`, `SideDrawerNavigation.kt`، وأي production navigation/API/DB/operations logic.
- المخرَج شريحة presentation/renderer host-consumable فقط؛ KH-017 ما زال ملك خالد للتكامل/الوظيفة، ولا يعد AI-032 إكمال Prompt 5.
- يجب أن تعرض الشريحة فقط الميزات المتاحة التي يمررها host، مع وصف وحالة availability وcallbacks للميزات المدعومة فقط؛ RTL/LTR، accessibility، long text، empty states، واختبارات JVM/Robolectric.
- الحالة: ASSIGNED / IMPLEMENTATION NOT YET VERIFIED. علي يفحص Prompt 5 وSideDrawer الحالي قبل الكود، ويرفع Draft PR وتقرير SUBMITTED؛ سالم وحده يراجع ويقبل ويدمج.

القرار الرسمي ونطاق الملفات مسجلان في Issue #77 comment 7619058062.

## الحالة الحاكمة بعد دمج AI-029 — 2026-12-11 (تحديث 14:39 +03)

هذه اللقطة هي الأحدث في هذا الملف وتعلو على الحالات الأقدم. المرجع الحي هو GitHub وIssue #77.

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

## Roadmap checkpoint — 2026-12-11

- Prompt 1: complete in the previously accepted scope.
- Prompt 2: SA-001 and AI-030 are merged; KH-014 implementation is now authorized after SA-002 removed the MainActivity ownership conflict. Prompt 2 remains open until KH-014 is accepted.
- Prompt 3: SA-002 is ACCEPTED / MERGED; KH-015 remains blocked until Prompt 2 closes.
- Prompt 4: AI-031 is merged; KH-016 remains pending.
- Prompt 5: AI-032 is a bounded presentation/renderer slice only and remains CHANGES_REQUIRED; KH-017 production integration remains pending.
- Prompt 17: not started; physical device, live SAF/OpenList, playback and install/upgrade/restore validation remain outstanding.



## تحديث خارطة الطريق — 2026-12-11

[VERIFIED] main `719722c945a7e838eb55bc7cff4f19c31be400a5` وCI #48769750152 SUCCESS؛ SA-002 merged at `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23` وpost-merge CI #48780177959 SUCCESS.

- P1: KH-013 وAI-029 مدمجان ضمن contract/presentation فقط؛ ربط Dashboard بالإنتاج مفتوح.
- P2: SA-001 وAI-030 مدمجان ضمن نطاق محدود؛ KH-014 مفوض لخالد بعد normal sync إلى 719722c.
- P3: SA-002 safety مدمج؛ KH-015 discovery/orchestration مفتوح.
- P4: AI-031 test-only مدمج؛ KH-016 lifecycle مفتوح.
- P5: AI-032 UI presentation Draft/CHANGES_REQUIRED؛ KH-017 integration مفتوح.
- Prompt 17 QA-only وما زال NOT_STARTED؛ لا تُسجل اختبارات الجهاز والخدمات الحية قبل تنفيذها فعلياً.


## تصحيح مرجع main — 2026-12-11 (أحدث من الملحق السابق مباشرة)

[VERIFIED] فحص Git ref المباشر `refs/heads/main` يثبت أن SHA الحالي هو `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`. هذا هو merge commit الخاص بـ SA-002 / PR #162، وMain CI #48780177959 SUCCESS على exact SHA مع Scope Guard وLint وUnit/Robolectric وDebug APK وSigned Release APK PASS. أما `719722c945a7e838eb55bc7cff4f19c31be400a5` فهو baseline السابق قبل دمج SA-002، وCI #48769750152 يخص ذلك الرأس السابق فقط.

[VERIFIED] تكليف KH-014 في Issue #77 comment 7620214799 يحدد base `254bf64...` وهو current main الصحيح؛ لا يلزم sync إضافي قبل بدء خالد إذا لم يتحرك main. إذا تقدم main قبل أول commit، يجب دمج أحدث main بدمج عادي وتشغيل CI على exact HEAD. هذا التصحيح يحل محل أي سطر في الملحق السابق وصف 719722c بأنه current main، مع إبقاء ذلك السجل التاريخي محفوظاً.

## أحدث تصحيح لحالة AI-032 — 2026-12-11 (بعد مزامنة Ali مع main)

[VERIFIED] PR #171 / AI-032 أصبح على report-bearing HEAD `cbf12be481a159b1a737864f901b63399239ac7f`، بعد دمج main `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23` بدمج عادي عند `d9f3781b9266ce5a889faf3ba7ec2f056fb25688`. Compare الحالي 21 ahead / 0 behind، والـdiff ما زال خمسة ملفات فقط.

- علي أصلح accessibility grouping للبطاقة، وأضاف اختبار empty-category مستقل واختبار 320×480dp للتمرير والوصول إلى الفئة الأخيرة.
- بقيت نقطة مراجعة واحدة: اختبار Robolectric مستقل لبطاقة UNAVAILABLE يثبت أن البطاقة نفسها عقدة وصول واحدة قابلة للاكتشاف مع contentDescription كامل (title/description/unavailable status/reason)، وأن title/description/status descendants مخفية عن شجرة الوصول، مع بقاء البطاقة disabled/non-clickable وعدم تنفيذ callback.
- Exact-head CI #1323 / run `48782354560` على `cbf12be...` IN_PROGRESS؛ لا PASS قبل اكتماله، وأي commit لاحق يتطلب CI جديداً على exact report-bearing HEAD.
- تقرير علي `docs/ai-reports/ali/AI-032-prompt-5-more-hub-ui.md` ما زال يحتاج تحديثاً يعكس HEAD الحالي وعدد الاختبارات والنتيجة النهائية؛ لا يعتمد نص التقرير القديم أو CI predecessor.
- PR #171 يبقى Draft / CHANGES_REQUIRED؛ لا merge ولا self-approval. KH-017 يبقى ملك خالد.

هذا التصحيح يحل محل ملحق AI-032 السابق الذي ذكر ثلاث نقاط مفتوحة، ولا يحذف سجل المراجعات أو CI السابق.

## تصحيح حوكمة الفريق — إعادة تفعيل سعود، 2026-12-11

[VERIFIED] أعيد تفعيل سعود بتكليف سالم المسجل في GitHub Issue #77 comment 7621400268. نطاقه الجديد SD-006..SD-010 تدقيق READ-ONLY لPrompts 6 و8 فقط، بفروع مستقلة ai/saud/<prompt>-<task> وتقارير docs/ai-reports/saud/. لا يبدأ تعديل التطبيق أو الاختبارات قبل مراجعة سالم للتقارير وإصدار تكليف تنفيذ محدد.

- SD-006: Prompt 6 scan engine correctness/failure semantics.
- SD-007: Prompt 6 backup execution/atomicity/scheduling.
- SD-008: Prompt 8 backup contents/credentials/privacy.
- SD-009: Prompt 8 restore atomicity/rollback/data preservation.
- SD-010: Prompt 8 format/encryption/compatibility.

SD-001..SD-005 القديمة ليست عائدة؛ نُقلت ملكيتها إلى خالد تحت KH-008..KH-012. لا يعيد سعود تنفيذ Prompt 10/11/14/15/16 ولا يلمس نطاقات خالد KH-014 وما بعدها أو AI-032 أو PR #160. لكل مهمة تقرير وPR منفصل، والحالة SUBMITTED/UNDER_PRIMARY_REVIEW فقط؛ القبول والدمج لسالم حصراً. التنسيق الرسمي في Issue #77.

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

[VERIFIED] Issue #77 comment 7621591125 هو المرجع الحاكم: علي وخالد وسعود ينفذون بالتوازي، ولا ينتظر أي منفذ الآخر أو ACK/قبول سالم لبدء مهمة مستقلة. يمكن فتح فروع متعددة لكل مالك إذا لم تتداخل الملفات. عند dependency يتوقف الربط المعتمد عليها فقط، وتستمر الأجزاء المستقلة باستخدام fixtures/fakes اختبارية موثقة. لا تعديل متزامن على الملف نفسه.

- **علي:** يكمل AI-032 / PR #171 مع تحديث التقرير وCI على exact HEAD، ثم يكمل AI-029/AI-030/AI-031 فقط إن بقيت غير مكتملة بعد فحص PRs والفروع. يسمح بإنجاز UI/presentation/tests المستقلة بfixtures دون انتظار عقود خالد؛ لا يلمس backend أو KH-014..KH-017 أو الملفات المشتركة خارج allowlist. Prompt 17 يظل محجوباً حتى اكتمال Prompts 0–16.
- **خالد:** يكمل KH-014..KH-017 بالتوازي على فروع مستقلة متى لم تتداخل الملفات. KH-014 يلتزم بتكليف Issue #77 comment 7620214799. لا كتابة متزامنة على MainActivity/Sections/SideDrawer أو OperationQueue أو ScanEngine؛ اعزل الملفات أو سجل BLOCKED للجزء المتداخل. لا تعِد منطق الحذف الآمن المدمج في SA-002.
- **سعود — ثلاث مهام فقط:** القائمة السابقة SD-006..SD-010 superseded. SD-006 Prompt 6 scan correctness (docs/ai-reports/saud/SD-006-prompt-6-scan-correctness.md)؛ SD-007 Prompt 6 backup execution/atomicity/scheduling (docs/ai-reports/saud/SD-007-prompt-6-backup-execution.md)؛ SD-008 Prompt 8 backup/restore integrity/privacy/compatibility (يجمع الخصوصية والذرية والتراجع والتوافق؛ docs/ai-reports/saud/SD-008-prompt-8-backup-restore-integrity.md). كلها تدقيق READ-ONLY، لكل مهمة فرع وPR مستقل، ويبدأ التالية دون انتظار مراجعة السابقة. SD-009/SD-010 لم تعودا مهام منفصلة.
- تقارير سعود حصراً docs/ai-reports/saud/؛ فروعه ai/saud/<prompt>-<task>. تقارير علي في docs/ai-reports/ali/، خالد في docs/ai-reports/khaled/، سالم في docs/ai-reports/salem/.

**دفعة الدمج:** سالم يؤجل بدء الدمج النهائي حتى يعلن علي وخالد وسعود اكتمال كل مهامهم وتسليم PRs والتقارير وCI. أثناء التنفيذ يمكنه المراقبة والمراجعة المبكرة وإرسال الملاحظات وتحديث الوثائق دون دمج. بعد اكتمال الدفعة يراجع كل diff وCI exact HEAD ومخاطر البيانات والأمان والتوافق، ثم يدمج PR واحداً في كل مرة بدمج عادي وينتظر Main CI SUCCESS على كل merge SHA قبل التالي. لا self-approval أو merge من المنفذين.

تظل الثوابت: applicationId/namespace/signing/version وDB/migrations وبيانات المستخدم وOpenList/auth/session واللغتان وRTL؛ لا حذف للتاريخ أو force-push/rebase. اختبارات الجهاز وSAF/OpenList الحية وplayback/install-upgrade/restore الواقعية تبقى NOT_RUN حتى Prompt 17 والتنفيذ الفعلي.


---

## تحديث خارطة الطريق — 2026-12-11

### مسار التنفيذ الحالي
- يستمر الفريق في العمل المتوازي ضمن الملكيات الموثقة، دون اعتبار PR المفتوح أو CI الأخضر إغلاقاً نهائياً للـ Prompt.
- علي: AI-032 / Prompt 5 / PR #171، واجهة More Hub، مراجعة سالم معلقة.
- خالد: KH-014 / Prompt 2 / #172؛ KH-015 / Prompt 3 / #176؛ KH-016 / Prompt 4 / #177؛ KH-017 / Prompt 5 / #178. الأخير route catalog فقط وhost/UI wiring محجوب حتى حل ملكية ملفات التنقل.
- سعود: SD-006 / Prompt 6 / #180؛ SD-007 / Prompt 6 / #181؛ SD-008 / Prompt 8 / #179. exact-head CI SUCCESS للثلاثة؛ يلزم توضيح تعارض تغييرات الكود مع توجيه READ-ONLY audits قبل القبول.
- المرجع التفصيلي لكل HEAD وCI/artifact: [SA-CI-003](ai-reports/salem/SA-CI-003-live-ci-migration-and-team-status-2026-12-11.md).

### بوابة الجودة والدمج
لا دمج قبل إعلان اكتمال طوابير علي وخالد وسعود وتسليم جميع PRs والتقارير ونتائج CI. بعد اكتمال الدفعة، تتم مراجعة diff والاختبارات وCI على exact HEAD وسلامة البيانات والأمان والتوافق، ثم دمج PR واحد في كل مرة مع Main CI بعد كل دمج.

### مسار CI
`SAMASSVOD_CI` هو CI اليومي لـLint وUnit/Robolectric وDebug APK. Signed Release يبقى في CI الخاص. الـpoller على main كل 10 دقائق؛ PR #3 لخمسة دقائق غير مدمج. لا يُعطل مسار التوقيع.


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


### ترتيب التنفيذ الحالي
تستمر مهام علي وخالد وسعود المستقلة بالتوازي. العائق في KH-017 يقتصر على نقطة host/navigation. لا يوجد تداخل ملفات مباشر بين AI-032 وKH-017 في diff الحالي. SD-006..008 تتطلب تسوية التفويض قبل قبول تغييرات الكود.


## أحدث متابعة إدارية — 2026-12-11 / 20:32 UTC

المرجع التفصيلي المحدّث: [تقرير المتابعة الإدارية](docs/ai-reports/salem/SA-ADMIN-FOLLOWUP-2026-12-11.md)؛ والتسليم الحالي في `docs/STATUS_HANDOFF_2026-12-11_AR.md`.

[VERIFIED] main `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23` وMain CI #48780177959 SUCCESS على exact SHA. CI توثيق سالم PR #160 (#48868990829) وSA-003 PR #175 (#48869119319) SUCCESS على source HEADs المسجلة؛ artifacts موثقة في التقرير.

دفعة التنفيذ: 14 مهمة (6 مدمجة، 8 PRs مفتوحة: #171/#172/#176/#177/#178/#179/#180/#181). كل الثمانية لها relay CI SUCCESS على exact PR HEAD الحالي؛ هذا لا يعني قبولاً.

- علي: AI-032/#171 PR body صحيح؛ تقريره يحتاج مزامنة exact HEAD/run/artifact.
- خالد: #172/#176/#177 PR body/report قديم؛ #178 body صحيح وتقريره قديم. KH-017 host wiring يحتاج `MainActivity.kt` المملوك حالياً ضمن KH-014/#172، وليس AI-032؛ لا يوجد تداخل مباشر مع ملفات علي.
- سعود: التكليف الحاكم SD-006..SD-008 READ-ONLY audits، بينما #179/#180/#181 تعدّل كود التطبيق والاختبارات؛ الحالة BLOCKED — scope mismatch، ولا قبول أو دمج قبل تسوية النطاق.
- لا يوجد إعلان اكتمال شامل لطوابير الفريق؛ المراجعة النهائية والدمج لم يبدآ. Prompt 17 NOT_STARTED والاختبارات الواقعية NOT_RUN.

لا يغيّر هذا التحديث ملكية فروع الفريق، ولا يجيز لسالم تعديل تقاريرهم أو كودهم. صاحب كل مهمة يحدث تقريره ووصف PR ويعيد CI على report-bearing HEAD الجديد.


## قرار المالك الحاكم — استقلال المنفذين الثلاثة وتصحيح نطاق سعود (2026-12-11)

[OWNER-CONFIRMED] علي وخالد وسعود ثلاثة منفذين مستقلين ومتوازيين، وليس سعود تابعاً أو منفذاً مشروطاً بإنهاء الآخرين. لكل واحد منهم:
- طابور مهام مستقل موثق باسمه، ويواصل جميع المهام المصرح بها تلقائياً دون انتظار ACK أو قبول/مراجعة سالم لمهمة مستقلة سابقة.
- فروع وPRs وتقارير مستقلة، وملكية واضحة للملفات؛ لا يكتب منفذان في الملف نفسه بالتزامن.
- مسؤولية التنفيذ وself-review والاختبارات والتقرير وCI على exact final HEAD، وإعلان QUEUE_COMPLETE عند إنهاء كل ما كُلّف به.
- حرية مواصلة كل جزء مستقل غير متعارض حتى إذا كان جزء تكاملي بعينه [BLOCKED] بسبب dependency أو ملكية ملف.

**تصحيح قرار سعود:** استقلال سعود كمنفذ مستقل حقيقة حاكمة، ويُلغى أي فهم إداري سابق يصوره كمنفذ أدنى أو يجعله ينتظر علياً أو خالداً. لكن الاستقلال لا يوسّع نطاق مهمة بعينها تلقائياً: التكليف الحالي SD-006/SD-007/SD-008 كما هو مسجل في Issue #77 comment 7621591125 هو READ-ONLY audit؛ لذلك تبقى هذه المهام الثلاث تدقيقاً وتوثيقاً فقط، ولا تمنح بذاتها إذناً لتعديل production code أو tests. يستطيع سعود إكمالها بالتوازي وباستقلال، كما يستطيع تنفيذ أي مهام تنفيذية أخرى مستقلة يكلفه بها المالك صراحةً أو يضيفها إلى طابوره. لا يُطلب منه إيقاف طابوره أو انتظار الآخرين بسبب هذا الحد الخاص بنطاق SD-006..008.

**تفسير PRs سعود الحالية:** نجاح CI لا يغير حدود التفويض. PRs #179/#180/#181 التي تحتوي تغييرات تنفيذية لا تصبح مصرحاً بها لمجرد أن سعود منفذ مستقل أو أن CI أخضر. لا يُطلب منه إتلاف عمله أو إعادة تنفيذه؛ تحفظ الفروع والـPRs والتقارير التاريخية كما هي، ويُفصل في قبول تغييرات التنفيذ بعد تفويض صريح يحددها. يواصل سعود الآن أعمال التدقيق المستقلة المصرح بها وأي مهام أخرى مستقلة سبق تكليفه بها، دون انتظار مراجعة أو دمج عمل غير مرتبط.

**قواعد الإدارة:** لا يغيّر سالم فروع المنفذين أو تقاريرهم ولا ينفذ مهامهم نيابة عنهم. لا توقف dependency إلا الجزء الذي يعتمد عليها. لا دمج قبل إعلان علي وخالد وسعود اكتمال طوابيرهم وتسليم PRs والتقارير ونتائج CI؛ وبعدها يراجع سالم كل PR مستقلاً ويملك وحده قرارات ACCEPTED / CHANGES_REQUIRED / REJECTED والدمج النهائي.

هذا الملحق يصحح أي صياغة سابقة توحي بأن علي وخالد وحدهما منفذان مستقلان، أو أن استقلال سعود يرفع تلقائياً قيد READ-ONLY عن مهام التدقيق الحالية.