# SAMASSVOD — القائمة الرئيسية للميزات والمهام

**المستودع التشغيلي الحالي:** https://github.com/vbv83557-arch/SAMASSVOD  
**قناة التنسيق:** https://github.com/vbv83557-arch/SAMASSVOD/issues/77  
**المرجع الإلزامي:** SAMAVOD_NATIVE_ANDROID_PROMPTS_AR.md (Prompts 0–17)  
**آخر تحديث لمرجع المستودع:** 2026-12-09  
**الإصدار المستهدف في الخارطة الحالية:** 3.3 / versionCode 8  
**قاعدة العلامات:** [x] مكتمل بدليل مناسب؛ [ ] لم يكتمل بعد أو لم يثبت؛ البنود الجزئية تُقسم إلى مهام أصغر. لا يعني وجود كود وحده أن اختبار الميزة اكتمل.

> هذه قائمة متابعة تنفيذية شاملة مشتقة من المواصفات وتقرير التدقيق وسجل المشاكل وحالة الكود. هي ليست بديلاً عن ملف البرومبتات الأصلي. تبقى علامة [ ] حتى وجود دليل التنفيذ والاختبار المطلوب، ولا يتم احتساب PR مفتوح أو Draft كمهمة منجزة.

## A. الأساس الهندسي والبناء والأمان — Prompt 00

- [x] **01** تثبيت المشروع كتطبيق Android Native باستخدام Kotlin وAndroid Views.
- [x] **02** تثبيت هوية الحزمة والـ namespace على com.samavod.vod.
- [x] **03** إعداد Gradle وAndroid SDK وبناء Debug APK في CI.
- [x] **04** إعداد GitHub Actions للاختبارات وAndroid Lint وبناء APK.
- [x] **05** عزل أسرار توقيع Release عن عمليات Pull Request.
- [x] **06** إعداد مسار توقيع Release على main بالمفتاح الدائم المتوفر.
- [x] **07** حماية بيانات اعتماد OpenList عند HTTP redirects.
- [x] **08** تقييد cleartext traffic إلى loopback المحلي وفق السياسة المختبرة.
- [x] **09** اختبارات SQLite migrations الأساسية.
- [x] **10** اختبارات سلامة النسخ الاحتياطي والاستعادة وchecksum وrollback.
- [x] **11** تصنيف أخطاء التطبيق برسائل عربية وإنجليزية واختبارات.
- [x] **12** إضافة سياسة Reduce Motion التي تراعي إعداد Android.
- [ ] **13** استكمال فصل MainActivity إلى مكونات/طبقات أصغر دون تغيير السلوك.
- [ ] **14** استخراج تقرير Android Lint حديث ومعالجة التحذيرات حسب الأثر، لا بالتحديث الآلي العشوائي.
- [ ] **15** إضافة تغطية Instrumentation/UI للمسارات الحرجة.
- [ ] **16** اختبار دورة حياة التطبيق وprocess death والأداء وإمكانية الوصول على جهاز فعلي.

## B. لوحة التحكم Dashboard — Prompt 01

- [x] **17** عرض ملخص الحسابات وحالة الاتصال.
- [x] **18** عرض بيانات الملفات والعمليات والتنزيلات على لوحة التحكم.
- [x] **19** عرض حالات Offline وPartial في الملخص.
- [x] **20** تحديث بيانات اللوحة ومؤشرات آخر فحص.
- [x] **21** عرض ملخص الحسابات وآخر الملفات وتاريخ آخر فحص.
- [ ] **22** استكمال التحقق البصري والوظيفي لكل عناصر Dashboard على الهاتف.
- [ ] **23** اختبار التحديث والتحميل والخطأ والحالات الفارغة على واجهة Dashboard.

## C. مدير الملفات File Manager — Prompt 02

- [x] **24** تصفح مجلدات وملفات OpenList.
- [x] **25** البحث والفرز وعرض الصفحات.
- [x] **26** رفع الملفات وتنزيلها.
- [x] **27** إعادة تسمية الملفات والمجلدات.
- [x] **28** النسخ والنقل والحذف ضمن طبقة العمليات.
- [x] **29** تصنيف أخطاء OpenList 401 و403 و429 و5xx.
- [x] **30** إظهار حالة المجلدات الكبيرة والتنبيه عندها.
- [x] **31** احترام حجم الصفحة المضبوط 50/100/200 في pagination.
- [ ] **32** اختبار UI end-to-end للتصفح والبحث والفرز والصفحات على الهاتف.
- [ ] **33** اختبار OpenList حي للرفع والتنزيل والبحث والتصفح والحذف على بيانات اختبار.
- [ ] **34** التحقق من حالات انتهاء الجلسة والصلاحيات وضعف الشبكة بصرياً على الجهاز.

## D. البحث عن المكررات Duplicate Finder — Prompt 03

- [x] **35** اكتشاف المكررات المحلية والسحابية وفق المفاتيح المدعومة.
- [x] **36** تجميع النتائج وعرضها للمراجعة قبل الحذف.
- [x] **37** حماية آخر نسخة عند حذف المكررات المحلية.
- [x] **38** حماية نسخة واحدة على الأقل لكل مجموعة مكررات سحابية.
- [x] **39** اختيار الأقدم اعتماداً على parsing للتاريخ/الوقت لا المقارنة النصية.
- [ ] **40** اختبار الحذف الفعلي على خادم OpenList تجريبي والتحقق من بقاء النسخة المحمية.
- [ ] **41** اختبار الواجهة مع مجموعات كبيرة وحالات فشل جزئي/شبكة.

## E. مركز العمليات Operation Center — Prompt 04

- [x] **42** طابور عمليات مع حالات وتقدم.
- [x] **43** دعم الإلغاء وإعادة المحاولة للعمليات المدعومة.
- [x] **44** استعادة بعض العمليات المنقطعة من قاعدة البيانات.
- [x] **45** اختبارات دورة حياة الطابور وإعادة المحاولة.
- [x] **46** ربط العمليات الجديدة بنطاق حساب OpenList الصريح عند توفره.
- [x] **47** ربط واختبار إلغاء HTTP upload/download/mutation النشط عبر PR #70 و#72؛ CI يثبت اختبارات التنزيل والرفع وطلبات النقل. اختبار SAF/OpenList الحي يبقى ضمن QA الجهاز.
- [ ] **48** اختبار process death والاستئناف الفعلي على جهاز Android.
- [ ] **49** اختبار العمليات الطويلة والفشل الجزئي والإلغاء مع OpenList حي.
- [ ] **50** التحقق من عدم تكرار عمليات التنفيذ أو فقدان حالة العملية بعد إعادة التشغيل.

## F. القائمة الجانبية وقسم More — Prompt 05

- [x] **51** تنظيم SideDrawer ومجموعات الوجهات.
- [x] **52** اختبارات عدم تكرار الوجهات وثباتها بين العربية والإنجليزية.
- [ ] **53** التحقق من كل وجهات More على الجهاز، مع الرجوع وحالة الشاشة.
- [ ] **54** اختبار إمكانية الوصول وحجم الأهداف التفاعلية للقائمة الجانبية.

## G. الفحص والنسخ الاحتياطي Scan & Backup — Prompt 06

- [x] **55** مسح SAF المحلي وRemoteLibraryScanner.
- [x] **56** حفظ checkpoints للمسح.
- [x] **57** دعم أساسيات Full وIncremental Backup.
- [x] **58** اختبارات checksum وrollback وfault injection.
- [x] **59** تنفيذ تنظيف stale SAF index بعد نجاح المسح فقط، وعدم التنظيف عند الفشل/الإلغاء (PR #60 مدمج؛ CI PR/main ناجح). الاختبار المباشر لكل حالات فشل مزود SAF ما زال بند QA منفصلاً.
- [ ] **60** اختبار SAF فعلي على مزود ملفات Android وعلى شجرة كبيرة.
- [ ] **61** اختبار دورة Full ثم تغيير/إضافة/حذف ثم Incremental ثم Restore ومقارنة النتائج.
- [ ] **62** اختبار فشل النسخ أو الاستعادة في منتصف العملية والتحقق من rollback الحقيقي.

## H. الفهرس دون اتصال Offline Index — Prompt 07

- [x] **63** حفظ metadata للفهرس المحلي.
- [x] **64** البحث باللغة العربية بالاسم والمسار.
- [x] **65** عزل نتائج الفهرس حسب الحساب.
- [x] **66** حد نتائج العرض لمنع تحميل عدد غير محدود.
- [x] **67** اختبارات استبدال Full inventory وحفظ بيانات Incremental inventory.
- [ ] **68** اختبار stale-index وتبديل الحسابات بعد مسح جديد على الجهاز.
- [ ] **69** اختبار الأداء مع فهرس كبير وقياس زمن البحث والذاكرة على الهاتف.

## I. النسخ الاحتياطي والاستعادة — Prompt 08

- [x] **70** التحقق من JSON وchecksum ورفض النسخ التالفة.
- [x] **71** دعم أساس Full/Incremental backup.
- [x] **72** اختبارات rollback عند فشل الاستعادة.
- [ ] **73** اختبار استعادة كاملة على جهاز حقيقي مع التحقق من البيانات بعد إعادة فتح التطبيق.
- [ ] **74** اختبار سلسلة incremental كاملة والتأكد من ترتيب baseline والتغييرات والحذف.
- [ ] **75** التحقق من عدم تضمين OpenList tokens أو الأسرار في ملفات النسخ الاحتياطي.
- [ ] **76** اختبار الاستعادة مع فقد/تلف ملف أو جزء من سلسلة النسخ وتقديم رسالة مفهومة.

## J. الأفلام والمسلسلات Movies & Series — Prompt 09

- [x] **77** تصنيف ملفات الفيديو الأساسية.
- [x] **78** دعم أساس تصنيف الأفلام والمسلسلات والحلقات والترجمات والفجوات.
- [ ] **79** استكمال تغطية كل وظائف مكتبة الوسائط المطلوبة في Prompt 9.
- [ ] **80** اختبار العرض والفتح والتشغيل/التعامل مع ملفات فعلية على الهاتف.
- [ ] **81** اختبار أسماء عربية وإنجليزية ومجلدات مواسم وحلقات وترجمات متنوعة.

## K. التحليلات Analytics — Prompt 10

- [x] **82** بناء AnalyticsSnapshotBuilder وتجميع مؤشرات التحليلات.
- [x] **83** عرض أكبر الملفات والتوزيعات حسب الحجم والنوع.
- [x] **84** عرض نشاط العمليات ووقت آخر تحديث.
- [x] **85** إصلاح تكرار صفحة التحليلات بعد التحميل وApply وClear filters (PR #47 ونجاح اختبار المالك اليدوي المبلغ عنه).
- [ ] **86** اختبار كل الفلاتر ومخططات التحليلات على الهاتف بعد الإصلاح.
- [ ] **87** التحقق من أي اتجاهات تاريخية وفق البيانات المسجلة فعلاً وعدم اختلاق تاريخ غير موجود.

## L. مقارنة الحسابات Account Comparison — Prompt 11

- [x] **88** بطاقات ملخص مستقلة للحسابات مع قيم مجهولة N/A بدلاً من أصفار مضللة.
- [x] **89** فحص الاتصال والمصادقة عند الطلب دون كشف token.
- [x] **90** فلاتر اختيار الحسابين A/B دون حذف إعدادات الحساب.
- [x] **91** ربط ملكية العمليات بالحسابات الصريحة وترحيل SQLite 17→18.
- [x] **92** إبقاء ملكية العمليات القديمة مجهولة عند غياب metadata صريحة.
- [x] **93** Full scan للحساب المحدد دون تغيير الحساب النشط.
- [x] **94** منع مقارنة الفهارس إذا لم يكن آخر فهرس للحسابين Completed.
- [ ] **95** اختبار UI لمحددات الحسابات وFull scan ومقارنة الفهارس على الهاتف.
- [ ] **96** اختبار المقارنة والنسخ المقترح مع OpenList حي وحسابين تجريبيين.

## M. قواعد التنظيم والعمليات الجماعية Rules & Batch — Prompt 12

- [x] **97** بناء OrganizationRuleEngine مستقل للتحقق ومطابقة الشروط الأساسية.
- [x] **98** دعم شروط الامتداد والاسم والحجم والتاريخ والمسار والحساب في المحرك.
- [x] **99** دعم أولوية القاعدة وحالة التفعيل وحقول آخر تشغيل في قاعدة البيانات (PR #57).
- [x] **100** إكمال واجهة إنشاء وتعديل وحذف القواعد وربط كل الحقول بالمحرك (PR #61 Draft).
- [x] **101** إكمال تفعيل/تعطيل القاعدة وتغيير الأولوية وإظهار آخر تشغيل حقيقي.
- [x] **102** معاينة النتائج عبر جميع صفحات المجلدات مع حدود traversal آمنة.
- [x] **103** إظهار نتائج كل عنصر: مكتمل/فشل/لم تتم المحاولة، مع سبب الفشل.
- [x] **104** منع تكرار تنفيذ القاعدة عند وجود عملية سابقة نشطة.
- [x] **105** إكمال تحرير وحفظ Batch workflows.
- [x] **106** حفظ واستعادة نتائج العناصر عبر Backup/Restore واختبار ترحيل SQLite الجديد.
- [x] **107** اختبارات شاملة للقواعد والعمليات الجماعية والفشل والإلغاء والتعارضات.
- [x] **108** التأكد من عدم تنفيذ القواعد تلقائياً دون معاينة وتأكيد صريح من مستخدم التطبيق.

## N. إعادة التسمية والنسخ واللصق والنقل — Prompt 13

- [x] **109** أساس إعادة تسمية فردية وجماعية.
- [x] **110** أساس Clipboard للنسخ والقص واللصق.
- [x] **111** أساس النقل والنسخ بين حسابات OpenList.
- [x] **112** منع نقل المجلد إلى نفسه أو إلى أحد مجلداته الفرعية.
- [ ] **113** استكمال كل قواعد التعارض والاستبدال/التخطي/إعادة التسمية المطلوبة في المواصفات.
- [ ] **114** التحقق من parent paths للملفات المتداخلة في النقل الجماعي وقواعد التنظيم.
- [ ] **115** اختبار عمليات النقل والنسخ الفعلية على OpenList لحالات نفس الحساب وعبر حسابين.
- [ ] **116** اختبار الفشل الجزئي والإلغاء ونتيجة كل عنصر وعدم فقد الملفات.

## O. المفضلة والحديث Favorites & Recent — Prompt 14

- [x] **117** حفظ المفضلة محلياً مع منع تكرار المفتاح.
- [x] **118** عرض العناصر والمجلدات الحديثة وفتحها.
- [ ] **119** استكمال البحث والفرز داخل المفضلة.
- [ ] **120** استكمال إدارة المفضلة وحذف/إزالة العناصر وفق المواصفات.
- [ ] **121** استكمال إدارة ومسح سجل العناصر الحديثة وفق المواصفات.
- [ ] **122** اختبار عزل الحسابات وتغير المسارات والعناصر المحذوفة أو غير المتاحة.

## P. مركز التعليمات Help Center — Prompt 15

- [ ] **123** إكمال تغطية مواضيع المساعدة المطلوبة كاملة.
- [ ] **124** إكمال الأسئلة الشائعة والإجابات.
- [ ] **125** إكمال خطوات الاستخدام والأمثلة والتحذيرات.
- [ ] **126** دعم البحث والتنقل داخل مركز التعليمات.
- [ ] **127** مراجعة العربية والإنجليزية وRTL/LTR لكل المحتوى.
- [ ] **128** مراجعة PR #48 عند الوصول إلى Prompt 15 وعدم اعتباره مكتملاً لمجرد أنه مفتوح.

## Q. الإعدادات Settings — Prompt 16

- [x] **129** دعم العربية والإنجليزية.
- [x] **130** دعم المظهر الداكن والفاتح.
- [x] **131** إعداد التباين وأحجام النص والأيقونات.
- [x] **132** إعداد حجم صفحة مدير الملفات.
- [x] **133** إعداد تقليل الحركة.
- [ ] **134** إضافة/إكمال System Default theme.
- [ ] **135** استكمال إعدادات العرض والفرز والتاريخ.
- [ ] **136** استكمال إعدادات Cache والتخزين والتنزيلات.
- [ ] **137** استكمال إعدادات العمليات والإشعارات والعمل بالخلفية.
- [ ] **138** استكمال إعدادات الخصوصية والسلوك وفق Prompt 16.
- [ ] **139** اختبار حفظ الإعدادات واستعادتها وتأثيرها على الشاشات فعلياً.

## R. التكامل النهائي والاختبار والإصدار — Prompt 17

- [ ] **140** مراجعة كل معايير القبول في Prompts 0–16 وربطها بأدلة التنفيذ والاختبار.
- [ ] **141** تشغيل CI النهائي على main: Android Lint وUnit Tests وDebug APK.
- [ ] **142** نجاح بناء Signed Release APK من main بالمفتاح الدائم الصحيح.
- [ ] **143** اختبار العربية والإنجليزية وRTL/LTR على هاتف Android فعلي.
- [ ] **144** اختبار الوضع الداكن والفاتح وأحجام الشاشات والرجوع والقائمة الجانبية.
- [ ] **145** اختبار التصفح والبحث والpagination والرفع والتنزيل والنسخ والنقل والحذف مع OpenList حي.
- [ ] **146** اختبار Full scan وIncremental scan والنسخ الاحتياطي والاستعادة على بيانات اختبار.
- [ ] **147** اختبار إلغاء العمليات النشطة واستئناف العمليات بعد إغلاق التطبيق وإعادة فتحه.
- [ ] **148** اختبار ترقية فوق نسخة مثبتة والتحقق من توافق التوقيع والاحتفاظ ببيانات المستخدم.
- [ ] **149** التحقق من migrations وقاعدة البيانات وعدم فقد البيانات بعد الترقية.
- [ ] **150** توثيق طراز الجهاز وإصدار Android وإصدار APK والخادم المستخدم ونتائج كل سيناريو.
- [ ] **151** معالجة عيوب QA الحرجة والعالية وإعادة اختبارها.
- [ ] **152** حفظ Artifact النهائي ورابطه وحجمه وSHA-256.
- [ ] **153** إعداد تقرير المطابقة النهائي: المكتمل، الجزئي، غير المكتمل، والأدلة.
- [ ] **154** اعتماد جاهزية المشروع فقط بعد إغلاق كل معايير القبول الحرجة وعدم وجود مانع معروف.

---

## ملخص الحالة عند إنشاء القائمة — 2026-12-06

- عدد البنود في القائمة الأصلية: **154**؛ أضيفت 10 بنود متابعة مرقمة 155–164، فأصبح الإجمالي الحالي **164**.
- علامات الإنجاز الأولية: تعكس الأعمال الموثقة في الكود وPRs وتقارير CI، لا اكتمال البرومبتات كلها.
- بنود QA الواقعي على الهاتف وOpenList تبقى غير مكتملة حتى تنفيذها وتوثيقها في Prompt 17.
- Prompt 12: التنفيذ البرمجي مكتمل ومندمج عبر PR #72؛ CI PR وCI main ناجحان. QA الجهاز/OpenList الحي مؤجل إلى Prompt 17.
- هذه ملاحظة تاريخية وقت إنشاء القائمة: PR #58 وPR #60 كانا مفتوحين. الحالة الحالية: PR #60 مدمج، وPR #58 و#69 أُغلقا كنسخ superseded، وPR #70 و#72 مدمجان بعد نجاح CI، وPR #61 مغلق superseded.
- Prompt 11 مكتمل برمجياً وفق مراجعة المتطلبات، مع بقاء اختبار UI وOpenList الحي ضمن Prompt 17.
- مشكلة تكرار Analytics أبلغ المالك أن إصلاحها نجح على الهاتف؛ لا يعني ذلك اكتمال Prompt 10 بالكامل.

## طريقة التحديث

1. حدّث مربعات [ ] إلى [x] فقط بعد اكتمال المهمة والتحقق منها.
2. لا تمسح أو تعيد ترقيم البنود القديمة؛ أضف بنوداً جديدة بأرقام تالية عند ظهور متطلبات إضافية.
3. إذا أصبحت المهمة جزئية، أضف بنداً فرعياً جديداً يوضح المتبقي ولا تضع [x] على المهمة الكاملة.
4. أضف رابط PR/commit/CI أو سجل اختبار الجهاز إلى وصف المهمة عند اكتمالها.
5. في نهاية كل يوم حدّث هذه القائمة مع ملف SAMASSVOD_PERSONAL_WORK_LOG_AR.md.
6. لا تعتبر CI بديلاً عن QA الحقيقي، ولا تعتبر PR المفتوح إنجازاً مدمجاً.


## بنود متابعة أضيفت بعد دمج PR #60 — 2026-12-06

- [x] **155** إرجاع نتيجة مسح محلي مهيكلة تميز Completed/Cancelled/Failed وتعرض عدد السجلات القديمة التي أزيلت (PR #60؛ CI main [47682294833](https://github.com/SACM871/SAMASSVOD/actions/runs/47682294833) success).
- [ ] **156** إضافة اختبارات مباشرة تثبت الاحتفاظ بسجلات الفهرس عند إلغاء المسح أو فشل مزود SAF، واختبار null cursor على مزود SAF/جهاز.
- [ ] **157** اختبار حذف/نقل ملف فعلياً من شجرة SAF ثم إعادة الفحص على جهاز Android حقيقي (Prompt 17).



## متابعة إلغاء النقل بعد PR #70 — 2026-12-06

- [x] **158** ربط إلغاء OperationQueue بطلبات HTTP للرفع والتنزيل التفاعلية وعمليات الاستعادة، مع إغلاق الاتصال/مدخل الرفع (PR #70؛ CI PR success).
- [x] **159** إضافة اختبار regression لإلغاء upload HTTP نشط وmutation نشطة إلى جانب download؛ CI PR #72 نجح. اختبار upload/download عبر SAF وOpenList حي والتحقق من الملفات الجزئية يبقى ضمن Prompt 17.


## تحديث قائمة الإنجاز بعد دمج PR #72 — 2026-12-06

- [x] **161** دمج تكامل Prompt 12 ومعالجة F-01 إلى F-04 عبر PR #72، بعد نجاح CI PR [47688011855](https://github.com/SACM871/SAMASSVOD/actions/runs/47688011855).
- [x] **162** نجاح CI على main بعد PR #72، بما فيه Unit Tests وDebug APK وSigned Release APK (run [47688559498](https://github.com/SACM871/SAMASSVOD/actions/runs/47688559498) — success).
- [ ] **163** اختبار قواعد التنظيم والـ preview والـ conflicts والـ duplicate guard والـ cancel والنتائج الجزئية يدوياً على جهاز Android حقيقي (Prompt 17).
- [ ] **164** اختبار عمليات القواعد عبر OpenList حي وSAF فعلي، والتحقق من الملفات الجزئية وسلامة المصدر بعد الإلغاء (Prompt 17).


## تحديث قائمة التحقق — 2026-12-09

- [x] **165** دمج اختبارات AI-017 presentation edge عبر PR #125 على current main بعد نجاح Lint وUnit/Robolectric وDebug APK.
- [x] **166** نجاح CI على main بعد PR #125 (run 48263147169)، بما فيه Signed Release APK ورفع Debug/Release artifacts.
- [ ] **167** استكمال Prompt 2: بقية pagination/request lifecycle، stale responses/cancellation، UI empty/error/unauthorized/large states، وQA حي.
- [ ] **168** استكمال AI-018: partial scan UI، SAF streaming، atomic backup failure injection/promotion، ScheduledBackupService integration، remote scan resume end-to-end.
- [ ] **169** مراجعة وتسوية AI-009/PR #91 على current main واختبارات Favorites/Recent UI المطلوبة.
- [ ] **170** مراجعة وتسوية AI-011/PR #99 على current main مع نقل التقرير إلى docs/ai-reports/ali.
- [ ] **171** تنفيذ Prompt 17 على جهاز حقيقي وخادم اختبار: SAF، OpenList، ترقية/استعادة، RTL، Debug/Release install/update، وسلامة البيانات.



## متابعة قائمة التحقق — 2026-12-09 (مراجعة مستقلة)

- [x] **172** اختبار combined-state لنتيجة local scan تجمع cancelled + traversal error + unreadableCount، بالعربية والإنجليزية، مع إثبات أولوية ERROR.
- [x] **173** تعديل SAF traversal لمنع فتح Cursors متداخلة عند النزول إلى المجلدات الفرعية، مع streaming للملفات واختبار عمق/cancellation.
- [ ] **174** مراجعة جميع إدخالات SQLite في Full/Incremental restore والتحقق من فشل الإدخال دون إسقاط صفوف بصمت، مع احترام تعارضات IGNORE المتوقعة.
- [ ] **175** fault-injection test لمسار restore غير مغطى حالياً، والتحقق من rollback وعدم نجاح استعادة جزئية.
- [ ] **176** اختبار rollback لإعدادات التطبيق وincremental baseline عند فشل restore.
- [ ] **177** CI ناجح على exact final HEAD لـ AI-018 بعد إضافة الاختبارات والإصلاحات.
- [ ] **178** CI ناجح على exact final HEAD لـ AI-019 بعد إغلاق ملاحظات الاستعادة ومراجعتها.



## متابعة قبول AI-018 — 2026-12-09

- [x] **179** إضافة اختبار combined-state بالعربية والإنجليزية لنتيجة scan تجمع cancellation وtraversal error وunreadableCount (HEAD `5a3176f...`).
- [x] **180** تحويل SAF traversal إلى iterative ومنع تداخل Cursors، مع اختبار عمق 1,200 مستوى وcancellation.
- [x] **181** إثبات CI Lint/Unit-Robolectric/Debug APK على exact code HEAD `5a3176f...` (run [48278297997](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48278297997)).
- [x] **182** تحديث تقرير AI-018 بالـ SHA وCI/artifact ثم نجاح CI على exact report-bearing HEAD `b23b014...` (run [48298139712](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48298139712), artifact `16280083294`).
- [x] **183** قبول ودمج AI-018 عبر PR #124 في main commit `69452b7...` بعد مراجعة التقرير وCI النهائي؛ لا يعني ذلك إغلاق Prompt 6 أو QA Prompt 17.

## متابعة AI-019 بعد قبول AI-018 — 2026-12-09

- [x] **184** دمج AI-018 / PR #124 ومراجعة CI على exact report-bearing HEAD؛ main CI [48300036401](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48300036401) SUCCESS.
- [ ] **185** Full restore account metadata round-trip مع تحديث الاسم/tier للحساب الموجود وحفظ token/session المحلي دون استعادة أسرار.
- [ ] **186** Incremental restore يحافظ على automation rule IDs ويستبدل automation_rule_item_results دون stale/orphan rows، مع اختبار rollback.
- [ ] **187** Full/Incremental export/import يحفظ recent_files.label وrecent_files.kind مع defaults آمنة للنسخ القديمة.
- [ ] **188** تدقيق كل restore inserts، fail-fast عند فشل الإدخال مع فصل CONFLICT_IGNORE المتوقع، وإثبات عدم نجاح restore جزئي.
- [ ] **189** manifest يتضمن appVersion/compatibility metadata ويرفض الإصدارات غير المدعومة قبل لمس بيانات المستخدم.
- [ ] **190** encrypted backup round-trip وwrong-password/tampered-ciphertext tests بتشفير موثوق دون تخزين المفتاح داخل الملف.
- [ ] **191** fault injection بعد تطبيق settings يثبت rollback فعلياً لـ SharedPreferences وbaseline وDB.
- [ ] **192** CI ناجح على exact final AI-019 report-bearing HEAD بعد مزامنة main وإغلاق findings.
- [ ] **193** مراجعة سالم المستقلة وقبول/دمج AI-019؛ لا يبدأ AI-020 قبلها.


---

## Status addendum — 2026-12-10

- [ ] Prompt 0 / KH-003 Logs extraction review findings closed and accepted (PR #136 remains CHANGES_REQUIRED).
- [ ] Prompt 7 / KH-004 Offline Index deletion accepted (PR #137 contains active TEMP protection, but CI #48506122613 has one failing test fixture).
- [ ] Prompt 14 / AI-027 Favorites & Recent DB test slice accepted (code review positive and CI #48506354204 green; stale report status still needs correction and a new exact-head CI).
- [ ] Prompt 14 / AI-028 Favorites & Recent UI test slice accepted (PR #99 remains CHANGES_REQUIRED).
- [ ] Prompt 17 real-device/SAF/OpenList/install-upgrade QA executed (NOT STARTED).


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

[VERIFIED] CI #48516914490 SUCCESS على exact HEAD `0c362ac465ec403c1b14d0c7465a94ffbafe00df`: Android scope guard وLint وUnit/Robolectric وDebug APK ورفع artifact PASS؛ Signed Release SKIPPED لحدث pull_request.
- Artifact الصحيح: #16391466868، الاسم `samavod-debug-58e6188961d991ec43b59a6a1afd5cdead8c8739`، الحجم 3,854,777 bytes.
- أي رقم Artifact مختلف في ملحق سابق كان غير صحيح؛ هذا التصحيح هو المرجع المعتمد ويحافظ على السجل التاريخي.
- هذا الملحق يغير التقرير؛ يلزم CI جديد على exact report-bearing HEAD الناتج قبل الدمج.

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


## Prompts 1–5 — قائمة الإغلاق (2026-12-10)

- [ ] P1: KH-013 Dashboard data + AI-029 Dashboard UI.
- [ ] P2: KH-014 File Manager core + SA-001 OpenList integration + AI-030 interactions.
- [ ] P3: KH-015 Duplicate detection + SA-002 destructive-action safety.
- [ ] P4: KH-016 operations lifecycle + AI-031 Operations UI.
- [ ] P5: KH-017 More hub and implemented destinations.
- [ ] لكل مهمة: file allowlist، branch/PR/report منفصل، full diff review، exact-head CI، حماية البيانات والأمان والتوافق.
- [ ] Prompt 17: final QA only; physical-device/live SAF/OpenList/playback/install-upgrade/restore not run before this phase.

لا تعِد بناء الميزات المدمجة في #23/#27/#29/#33/#30/#36/#37/#38/#87. المرجع التفصيلي `docs/AI_WORK_ASSIGNMENTS.md`.


## تحديث تشغيل CI وتسريع Gradle — 2026-12-10

- PR #152: https://github.com/vbv83557-arch/SAMASSVOD/pull/152 — ACCEPTED/MERGED بعد مراجعة diff كاملة (ملف واحد فقط: .github/workflows/android-ci.yml).
- التغيير: جمع lintDebug وtestDebugUnitTest وassembleDebug في استدعاء Gradle واحد؛ لم يُحذف أي فحص أو اختبار أو بناء APK.
- PR exact validation: CI #1065 / Run ID 48555229540 SUCCESS؛ Debug artifact #16410986458، الحجم 3,877,929 bytes. Signed Release SKIPPED في PR لأن التغيير اختُبر قبل الدمج.
- Merge commit: 51df6ce89f0b5a37c7bedd7af389e606ad6cad11.
- Main post-merge CI #1066 / Run ID 48556700557: Signed Release APK ورفع Release artifact PASS؛ artifact #16410783295، الحجم 2,673,193 bytes. Unit/Robolectric + Debug APK كانت IN_PROGRESS عند آخر توثيق؛ لا يُسجل نجاح Main CI الكامل حتى اكتمالها.
- KH-003 / PR #136 وKH-005 / PR #146 ما زالا OPEN/Draft وعلى رؤوس قديمة؛ كلاهما متأخر 48 commit عن main بعد PR #152. طُلب من خالد normal merge sync (دون rebase/force-push)، تحديث التقرير append-only، ثم CI واحد على exact final HEAD. لا قبول/دمج قبل المراجعة المستقلة.
- تم تسجيل سياسة الاستمرار التلقائي في Issue #77 وتعليقات PR #136/#146: لا ACK جديد بين المهام، مع احترام ترتيب Prompts والاعتماديات وملكية الملفات؛ سالم وحده يراجع ويعتمد ويدمج.

### سياسة تقليل تشغيلات CI

1. اجمع تغييرات الكود والاختبارات والتقرير ومزامنة main قبل Push النهائي؛ لا Push لكل تعديل وسيط.
2. شغّل CI مرة واحدة على exact final PR HEAD بعد اكتمال كل التغييرات.
3. لا تعِد تشغيل CI على الرأس نفسه إذا كانت النتيجة ناجحة؛ عند فشل jobs دون تغيير الكود، أعد تشغيل jobs الفاشلة فقط إن أمكن.
4. أي commit جديد بعد CI يبطل دليل exact-head السابق ويتطلب CI جديداً.
5. يبقى PR CI الآلي إلزامياً لكل PR، ويبقى فحص main بعد الدمج قائماً مؤقتاً لحماية التكامل. لا يُعطل push-to-main أو أي required check قبل التحقق من Branch Protection/Rulesets؛ أداة GitHub المتاحة في جلسة سالم لا تعرض إعدادات الحماية، لذلك لم يُجرَ تغيير محفوف بالمخاطر في triggers.
6. CI #1065 هو تحقق PR، و#1066 هو تحقق ما بعد الدمج؛ هما حدثان مختلفان، وليس تكراراً لنفس رأس PR.


## تصحيح نتيجة Main post-merge CI #1066 — [VERIFIED] — 2026-12-10

اكتمل CI #1066 / Run ID 48556700557 بنجاح على main SHA 51df6ce89f0b5a37c7bedd7af389e606ad6cad11. جميع الخطوات PASS: scope guard، Android Lint، Unit/Robolectric، Debug APK، Signed Release APK، ورفع Artifacts.
- Debug artifact #16410789224 — 3,877,472 bytes.
- Signed Release artifact #16410783295 — 2,673,193 bytes.
- هذا يثبت CI على main بعد الدمج فقط؛ لا يثبت اختبار هاتف أو OpenList/SAF live.


## تصحيح حالة KH-003 وKH-005 وبوابة Dashboard — [VERIFIED] — 2026-12-10

المرجع الحالي لـmain: `51df6ce89f0b5a37c7bedd7af389e606ad6cad11`. اكتمل Main CI #1066 بنجاح على هذا SHA، بما في ذلك Lint وUnit/Robolectric وDebug APK وSigned Release APK؛ أدلة artifacts مسجلة أعلاه.

### KH-003 / PR #136 — ما زال تحت المراجعة
- الفرع متزامن مع main: 20 ahead / 0 behind؛ HEAD الحالي وقت هذا التصحيح: `d7ba9441819bb9dc13d2b58f8b973a652fa92d85`.
- النطاق: `LogsScreen.kt` و`MainActivity.kt` (Logs wiring فقط) و`LogsScreenTest.kt` وتقرير KH-003.
- CI #1071 / run `48562352521` نجح على هذا الرأس: Android Lint وUnit/Robolectric وDebug APK PASS؛ Signed Release SKIPPED. Debug artifact #16411949283، 3,885,294 bytes.
- ما زال تسليم التقرير غير مكتمل: يجب أن يعكس قسم changed files ملف MainActivity، وأن يضاف ملحق exact-head CI/artifact إلى التقرير نفسه. لذلك لا يُعد PR مقبولاً أو مدموجاً، ولا يُنقل دليل CI إلى رأس لاحق.

### KH-005 / PR #146 — ما زال تحت المراجعة
- الفرع متزامن مع main: 9 ahead / 0 behind؛ HEAD الحالي وقت هذا التصحيح: `5aa4cd09183456584369b8e8145b0c4b5b9b06a0`.
- النطاق تقرير KH-005 فقط، دون تغييرات إنتاجية.
- CI #1070 / run `48560504192` نجح على هذا الرأس: Unit/Robolectric وDebug APK PASS؛ Signed Release SKIPPED. Artifact #16411378830، 3,875,277 bytes، SHA-256 `ff35117855d8b9ad8a4a112f1460c365e8ac2b4a4dbdfd4a7d5f1fb9c6b2bffc`.
- ما زال التقرير يحتاج ملحق exact-head CI/artifact وتصحيح عبارة CI pending، ثم CI جديد على الرأس الذي يحمل التقرير النهائي. لا قبول أو دمج حتى اكتمال ذلك والمراجعة المستقلة.

### بوابة KH-013 / AI-029
- لم يظهر فرع تنفيذ KH-013 `ai/khaled/prompt-1-dashboard-data` ولا فرع AI-029 `ai/ali/prompt-1-dashboard-ui` في فحص الفروع الحالي.
- بعد اكتمال تسليم KH-003 وKH-005 بالتقرير وCI النهائيين، يبدأ خالد KH-013 تلقائياً، وينشر على Issue #77 قائمة الملفات المسموح بها، عقد البيانات، خطة الاختبار وحدود الملكية قبل التنفيذ.
- علي يواصل التحليل read-only فقط؛ يبدأ AI-029 بعد توفر عقد KH-013 وحدود ملفات غير متداخلة. لا تعديل على MainActivity المشترك أو ملفات خالد قبل توثيق seam والملكية.
- سالم وحده يراجع ويقرر ACCEPTED/CHANGES_REQUIRED/REJECTED ويدمج. لا ادعاء باختبار جهاز أو OpenList/SAF حي؛ تلك الاختبارات تبقى NOT_RUN حتى بوابة Prompt 17.


## أحدث تصحيح تسليم KH-003 وKH-005 وفتح KH-013 — [VERIFIED] — 2026-12-10

هذا التصحيح أحدث من ملحق حالة التسليم السابق أعلاه، وي supersedes حالة انتظار تصحيح التقارير. تم التحقق من رؤوس PRs ونتائج GitHub Actions على exact HEAD:

### KH-003 / PR #136
- Final report-bearing HEAD: `97e64fd104aa956a3daa6ab5a9e1c8c451ff2be9`.
- CI #1078 / run `48568457532`: SUCCESS على exact HEAD؛ Unit/Robolectric + Android Lint + Debug APK PASS، Signed Release SKIPPED.
- Debug artifact #16417705511، 3,885,529 bytes، SHA-256 `0165d8b614f21b377bd2a57de93df2134ee16cbcda4db8c137e05049bd575d27`.
- نطاق diff: LogsScreen.kt، MainActivity.kt (Logs wiring فقط)، LogsScreenTest.kt، وتقرير KH-003. لا اختبار هاتف/SAF/OpenList حي.

### KH-005 / PR #146
- Final report-bearing HEAD: `fcd8a424aa7190188ad21d8f16f0081d78d43f70`.
- CI #1079 / run `48569831646`: SUCCESS على exact HEAD؛ Unit/Robolectric + Android Lint + Debug APK PASS، Signed Release SKIPPED.
- Debug artifact #16417292409، 3,873,516 bytes، SHA-256 `c39ad383620f61dc4d895a343255495466b60163d79d338cfc14391074f9d412`.
- النطاق تقرير تحليل فقط، دون تعديل كود إنتاجي أو اختبارات. لا اختبار هاتف/OpenList/تشغيل وسائط حي.

### القرار والمرحلة التالية
- اكتملت متطلبات تسليم التقرير وCI لكلا العملين؛ كلا PR لا يزال Draft/Open وتحت مراجعة سالم المستقلة، ولم يُقبل أو يُدمج بعد.
- كُلّف خالد ببدء KH-013 / Prompt 1 تلقائياً: branch `ai/khaled/prompt-1-dashboard-data`، report `docs/ai-reports/khaled/KH-013-prompt-1-dashboard-data.md`.
- قبل التنفيذ، ينشر خالد file allowlist وdata contract وtest plan وحدود الملكية في Issue #77، مع فحص PRs Dashboard السابقة #23/#26/#27/#99.
- علي يبقى read-only حتى مراجعة عقد خالد، ثم يبدأ AI-029 في branch `ai/ali/prompt-1-dashboard-ui` بملفات UI منفصلة دون ملكية data aggregation أو تداخل MainActivity.
- لا self-approval/merge؛ سالم وحده يقرر المراجعة والدمج.
