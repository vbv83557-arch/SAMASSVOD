# SAMAVOD — عقد التكامل مع OpenList API

- **مرجع اللقطة:** main عند commit ‏5f68b4172fc4c6b16c10c7b845cfa75b19ebe0a6.
- **ملفات التنفيذ:** Connection.kt وOpenListApi.kt وOpenListRepository.kt.
- **تنبيه:** هذه الوثيقة تسجل ما يستدعيه التطبيق فعلياً. ليست مواصفة كاملة لكل OpenList ولا ضماناً بأن كل إصدارات الخادم تتصرف بالطريقة نفسها.

## 1. طبقات الاتصال

1. ConnectionConfig يحمل baseUrl وtoken.
2. Connection يطبق النقل وقيود URL والتحويلات والمهلات.
3. OpenListApi ينشئ الطلبات ويفحص غلاف JSON ورمز code.
4. OpenListRepository يقدم ApiResult ويحدث CacheManager بعد عمليات التعديل.
5. MainActivity وRemoteLibraryScanner ومكونات أخرى تستخدم هذه الطبقات.

## 2. قواعد النقل والمصادقة

- يجب أن يكون عنوان الخادم البعيد HTTPS.
- HTTP مسموح فقط لـ localhost و127.0.0.1 لأغراض التطوير المحلي.
- AndroidManifest يضع usesCleartextTraffic=false ويشير إلى networkSecurityConfig.
- رمز المصادقة يرسل في ترويسة Authorization عندما يكون غير فارغ.
- لا ترسل رمز الحساب إلى نطاق مختلف عن خادم OpenList.
- طلبات API تتبع التحويلات يدوياً، بحد أقصى خمسة، وترفض التحويل إلى Origin مختلف.
- تنزيل الملف يتبع التحويلات يدوياً بحد أقصى خمسة، ويشترط HTTPS للوجهة؛ يرسل Authorization فقط عندما تكون الوجهة على نفس Origin.
- الرفع يرفض التحويلات؛ لأن stream لا يمكن إعادة تشغيله بأمان وفق التنفيذ الحالي.
- مهلات الاتصال والقراءة في طلب API هي 12 ثانية و20 ثانية؛ والتنزيل 12/30 ثانية؛ والرفع 15/30 ثانية.

## 3. المسارات المستخدمة

| الوظيفة | الطريقة | المسار | ملاحظات التنفيذ |
|---|---|---|---|
| عرض مجلد | POST | /api/fs/list | path، page، per_page، refresh |
| معلومات ملف | POST | /api/fs/get | path |
| إنشاء مجلد | POST | /api/fs/mkdir | path |
| إعادة تسمية | POST | /api/fs/rename | path، name |
| إعادة تسمية جماعية | POST | /api/fs/batch_rename | src_dir، rename_objects |
| نسخ | POST | /api/fs/copy | src_dir، dst_dir، names |
| نقل | POST | /api/fs/move | src_dir، dst_dir، names |
| حذف | POST | /api/fs/remove | dir، names |
| بحث | POST | /api/fs/search | parent، keywords، scope، page، per_page |
| رفع ملف | PUT | /api/fs/put | File-Path وContent-Type، stream بطول محدد |
| تنزيل ملف | GET للرابط الخام | raw_url من /api/fs/get | ينقل Connection.download البيانات إلى OutputStream |

جميع المسارات أعلاه مأخوذة من OpenListApi.kt في اللقطة المرجعية. لا تضف مساراً غير ظاهر في المصدر دون توثيق مصدره واختباره.

## 4. شكل الاستجابة ومعالجة الأخطاء

- تتوقع طبقة OpenListApi استجابة JSON في أغلب استدعاءات API.
- يتم قراءة code من غلاف الاستجابة، والقيمة الافتراضية عند غيابه هي 200 في التنفيذ الحالي.
- القيم خارج 200..299 تعامل كخطأ OpenListApiException.
- الاستجابة غير الصالحة كـ JSON تتحول إلى خطأ واضح.
- OpenListRepository يحول InterruptedException إلى ApiResult.Cancelled، والاستثناءات الأخرى إلى ApiResult.Failure.
- لا تعتمد على نص رسالة الخادم وحده لتحديد حالة نجاح العملية؛ تحقق من رمز الاستجابة والبيانات المطلوبة.
- التصنيف التفصيلي لأخطاء HTTP وOpenList يجب أن يبقى متوافقاً مع AppErrorMapper والاختبارات.

## 5. التخزين المؤقت

OpenListRepository يبطل مفاتيح التخزين المؤقت ذات الصلة بعد إنشاء المجلد وإعادة التسمية والنسخ والنقل والحذف. يجب أن تبقى مفاتيح CacheManager معزولة حسب accountKey والمسار؛ لا تستخدم cache مشتركاً بين حسابين دون نطاق حساب صريح.

## 6. الإلغاء والعمليات الطويلة

- RequestCancellation يربط اتصال HttpURLConnection النشط بطلب API، ويمكنه فصل الاتصال عند الإلغاء.
- OperationContext يقدم checkpoint وonCancel.
- في main عند إعداد هذه الوثيقة، Connection.download وConnection.upload لا يستقبلان RequestCancellation في توقيعهما، بينما طلبات API العادية تدعم ذلك.
- PR #58 المفتوح يستهدف توصيل الإلغاء إلى الرفع والتنزيل النشطين؛ لا تعتبره جزءاً من main قبل دمجه، وبعد الدمج حدّث هذا القسم بناءً على الكود النهائي واختبارات CI.
- يجب أن يغلق الإلغاء stream والاتصال الفعليين، لا أن يغيّر حالة المهمة فقط.

## 7. Pagination والفحص

- listDirectory الافتراضي page=1 وperPage=100.
- استدعاء قائمة الحسابات/المخازن يستخدم page=1 وperPage=200.
- RemotePagination وRemoteLibraryScanner يتعاملان مع التصفح والفحص على صفحات.
- لا تفترض أن total أو content أو modified أو hash موجود دائماً؛ تعامل مع البيانات الاختيارية وفق سياسات parser الحالية.
- يجب اختبار المجلدات الكبيرة، الصفحات المتغيرة، تكرار العناصر، انقطاع الاتصال، وإعادة الفحص.

## 8. قواعد تعديل العقد

- أي تعديل في method أو path أو request fields أو response parsing يحدّث هذه الوثيقة.
- أضف اختباراً إلى طبقة Connection/OpenListApi/Repository حسب موضع التغيير.
- لا تسجل Authorization أو token أو raw URL يحوي بيانات اعتماد.
- لا تتبع تحويل API إلى Origin مختلف.
- لا تفترض دعم endpoint بناءً على وثائق خادم خارجية دون التحقق من توافقه مع النسخة المستهدفة.
- سجل إصدار OpenList الذي تم اختباره في QA الواقعي عند توفره.

## 9. مراجع الاختبارات

- ConnectionOriginTest
- ConnectionRedirectTest
- ConnectionTransportSecurityTest
- OpenListRepositoryDeleteRetryTest
- RemotePaginationTest
- RemoteListingPresentationTest
- RemoteScanInventoryTest

الاختبارات السابقة تثبت السلوك الذي تغطيه في بيئة الاختبار، ولا تثبت وحدها الاتصال بخادم OpenList حي.
