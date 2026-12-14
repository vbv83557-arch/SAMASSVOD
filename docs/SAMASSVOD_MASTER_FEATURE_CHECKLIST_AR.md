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


## أحدث تسوية تشغيلية — 2026-12-11

- main `fb6b6756399bdef864a46080d22e61e81a2d6d9f`؛ Main CI #1184 / `48753877228` SUCCESS بما فيه Signed Release.
- AI-031 / PR #161 ACCEPTED / MERGED كاختبارات UI فقط؛ لا يغلق KH-016 أو Prompt 4.
- KH-013 / PR #155: report HEAD `2f54ee0bca25b93597c98c7bd979c02a832f0ced`; CI #1230 / `48758822111` IN_PROGRESS؛ مراجعة العقد والاختبارات الثلاثة الملفات مكتملة، لا قبول قبل exact-head CI.
- AI-029 / PR #156: HEAD `05b544a50afe939b2fc1e5894f9c3eba5656f59c`; CI #1186 SUCCESS على نسخة سابقة، لكن CHANGES_REQUIRED وفق Issue #77. لا wiring أو تعديل MainActivity.
- SA-002 / PR #162: report HEAD `db68423ac2ec7c8895850f53b2008f59bb3ba70d`; CI #1231 / `48758925554` IN_PROGRESS؛ 24 اختباراً مخصصاً، لا قبول قبل exact-head CI والمراجعة النهائية.
- Docs PR #160: HEAD سابق `76531bfe302e2b732b4eb8fe6cfbf6015f73d501` اجتاز CI #1229 / `48758457895`; تحديث السجلات الحالي ينشئ HEAD جديداً وCI جديداً مطلوباً.
- KH-014/KH-015/KH-016 لم تبدأ؛ Prompt 17 NOT_STARTED، والاختبارات الحية NOT_RUN/DEFERRED.

للحالة الحية والتكليفات الدقيقة استخدم Issue #77 وملفات STATUS_HANDOFF وPROJECT_EXECUTION_STATUS.

## تحديث قائمة الميزات الرئيسية — 2026-12-11 13:36 (+03:00)

- [x] KH-013 DashboardData contract — PR #155 merged.
- [ ] AI-029 Dashboard UI presentation — changes required; CI green لا يساوي قبولاً.
- [ ] Dashboard production integration — غير مكتمل.
- [x] SA-001 OpenList API/auth/session contract — merged سابقاً.
- [ ] KH-014 File Manager core — لم يبدأ.
- [ ] AI-030 File Manager interactions — لا يعتبر مكتملاً على مستوى Prompt 2 حتى التكامل/المراجعة المحددة.
- [ ] SA-002 duplicate cleanup safety — قيد المراجعة؛ 25 targeted tests، exact-head CI قيد التنفيذ.
- [ ] KH-015 duplicate discovery — لم يبدأ.
- [ ] KH-016 Operations lifecycle — لم يبدأ.
- [ ] Prompt 17 final QA — لم يبدأ.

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

## تحديث قائمة الميزات — 2026-12-11

- [x] KH-013 DashboardData contract (PR #155).
- [ ] AI-029 Dashboard UI exact-head CI/review.
- [ ] Dashboard production integration.
- [x] SA-001 OpenList API/auth contract.
- [x] AI-030 bounded File Manager UI slice; full Prompt 2 integration remains open.
- [ ] KH-014 File Manager core (audit accepted, implementation not started).
- [ ] SA-002 duplicate cleanup (code CI pass; report CI pending).
- [ ] KH-015 duplicate discovery.
- [x] AI-031 bounded Operations UI tests; not KH-016 lifecycle.
- [ ] KH-016 Operations lifecycle.
- [ ] KH-017 More hub.
- [ ] Prompt 17 final QA.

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

## Verified completion checkpoint — 2026-12-11

- [x] SA-002 duplicate-cleanup safety merged; 30 targeted tests and post-merge CI passed.
- [ ] KH-014 file-manager refresh/cache/pagination/host integration — authorized, not yet implemented.
- [ ] KH-015 duplicate discovery/orchestration — blocked until KH-014 acceptance.
- [ ] AI-032 More Hub UI slice — changes required; does not replace KH-017 integration.
- [ ] KH-016 / KH-017 and Prompt 17 device/live-service QA remain pending.



## تصحيح حالة Prompts 1–5 — 2026-12-11

[VERIFIED] main `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`، CI #48780177959 SUCCESS.

- Prompt 1: KH-013 DashboardData contract وAI-029 presentation merged؛ الإنتاج wiring ما زال OPEN.
- Prompt 2: SA-001 contract وAI-030 UI slice merged؛ KH-014 File Manager core ACTIVE/authorized، وليس مكتملًا.
- Prompt 3: SA-002 duplicate cleanup safety merged؛ KH-015 discovery/orchestration OPEN.
- Prompt 4: AI-031 test slice merged؛ KH-016 lifecycle OPEN.
- Prompt 5: AI-032 presentation PR #171 Draft/CHANGES_REQUIRED؛ KH-017 production integration OPEN.
- Prompt 17 QA-only NOT_STARTED؛ physical/live checks NOT_RUN.


## أحدث تصحيح لحالة AI-032 — 2026-12-11 (بعد مزامنة Ali مع main)

[VERIFIED] PR #171 / AI-032 أصبح على report-bearing HEAD `cbf12be481a159b1a737864f901b63399239ac7f`، بعد دمج main `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23` بدمج عادي عند `d9f3781b9266ce5a889faf3ba7ec2f056fb25688`. Compare الحالي 21 ahead / 0 behind، والـdiff ما زال خمسة ملفات فقط.

- علي أصلح accessibility grouping للبطاقة، وأضاف اختبار empty-category مستقل واختبار 320×480dp للتمرير والوصول إلى الفئة الأخيرة.
- بقيت نقطة مراجعة واحدة: اختبار Robolectric مستقل لبطاقة UNAVAILABLE يثبت أن البطاقة نفسها عقدة وصول واحدة قابلة للاكتشاف مع contentDescription كامل (title/description/unavailable status/reason)، وأن title/description/status descendants مخفية عن شجرة الوصول، مع بقاء البطاقة disabled/non-clickable وعدم تنفيذ callback.
- Exact-head CI #1323 / run `48782354560` على `cbf12be...` IN_PROGRESS؛ لا PASS قبل اكتماله، وأي commit لاحق يتطلب CI جديداً على exact report-bearing HEAD.
- تقرير علي `docs/ai-reports/ali/AI-032-prompt-5-more-hub-ui.md` ما زال يحتاج تحديثاً يعكس HEAD الحالي وعدد الاختبارات والنتيجة النهائية؛ لا يعتمد نص التقرير القديم أو CI predecessor.
- PR #171 يبقى Draft / CHANGES_REQUIRED؛ لا merge ولا self-approval. KH-017 يبقى ملك خالد.

هذا التصحيح يحل محل ملحق AI-032 السابق الذي ذكر ثلاث نقاط مفتوحة، ولا يحذف سجل المراجعات أو CI السابق.


## [2026-12-11] قرار التنفيذ المتوازي

علي وخالد وسعود يعملون بالتوازي دون انتظار بعضهم أو ACK سالم للمهام المستقلة. سعود لديه ثلاث مهام تدقيق فقط SD-006/SD-007/SD-008؛ القائمة الخماسية السابقة superseded. سالم يؤجل دفعة الدمج النهائية حتى اكتمال جميع مهام الفريق وتسليم PRs والتقارير وCI. المرجع: Issue #77 comment 7621591125 وdocs/ai-reports/salem/SA-PARALLEL-002-team-parallel-execution.md.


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


## أحدث متابعة إدارية — 2026-12-11 / 20:32 UTC

المرجع التفصيلي المحدّث: [تقرير المتابعة الإدارية](docs/ai-reports/salem/SA-ADMIN-FOLLOWUP-2026-12-11.md)؛ والتسليم الحالي في `docs/STATUS_HANDOFF_2026-12-11_AR.md`.

[VERIFIED] main `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23` وMain CI #48780177959 SUCCESS على exact SHA. CI توثيق سالم PR #160 (#48868990829) وSA-003 PR #175 (#48869119319) SUCCESS على source HEADs المسجلة؛ artifacts موثقة في التقرير.

دفعة التنفيذ: 14 مهمة (6 مدمجة، 8 PRs مفتوحة: #171/#172/#176/#177/#178/#179/#180/#181). كل الثمانية لها relay CI SUCCESS على exact PR HEAD الحالي؛ هذا لا يعني قبولاً.

- علي: AI-032/#171 PR body صحيح؛ تقريره يحتاج مزامنة exact HEAD/run/artifact.
- خالد: #172/#176/#177 PR body/report قديم؛ #178 body صحيح وتقريره قديم. KH-017 host wiring يحتاج `MainActivity.kt` المملوك حالياً ضمن KH-014/#172، وليس AI-032؛ لا يوجد تداخل مباشر مع ملفات علي.
- سعود: التكليف الحاكم SD-006..SD-008 READ-ONLY audits، بينما #179/#180/#181 تعدّل كود التطبيق والاختبارات؛ الحالة BLOCKED — scope mismatch، ولا قبول أو دمج قبل تسوية النطاق.
- لا يوجد إعلان اكتمال شامل لطوابير الفريق؛ المراجعة النهائية والدمج لم يبدآ. Prompt 17 NOT_STARTED والاختبارات الواقعية NOT_RUN.

لا يغيّر هذا التحديث ملكية فروع الفريق، ولا يجيز لسالم تعديل تقاريرهم أو كودهم. صاحب كل مهمة يحدث تقريره ووصف PR ويعيد CI على report-bearing HEAD الجديد.
