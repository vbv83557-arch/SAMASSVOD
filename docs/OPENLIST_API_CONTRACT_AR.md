# SAMAVOD — عقد التكامل الفعلي مع OpenList API

- **مرجع الكود:** `main` عند commit `26b03c9b2180b562bacf830dcfcd2632d6c4f561` (2026-12-10).
- **المصادر الأساسية:** `Connection.kt`، `OpenListApi.kt`، `OpenListRepository.kt`، `AccountRepository.kt`، `SecureStore.kt`.
- **حدود الوثيقة:** تسجل ما يفعله كود التطبيق واختباراته، ولا تمثل مواصفة OpenList كاملة ولا تثبت توافق كل إصدارات الخادم أو نجاح اتصال حي.

## 1. طبقات الاتصال

1. `AccountRepository` يقرأ الحسابات من قاعدة البيانات ويحفظ بيانات الاعتماد في `SecureStore`.
2. `SecureStore` يستخدم Android Keystore ومفتاح AES/GCM لتشفير قيمة الرمز المخزنة في SharedPreferences.
3. `ConnectionConfig` يحمل `baseUrl` و`token`.
4. `Connection` ينفذ HTTP، وسياسة HTTPS، والتحويلات، والمهلات، والإلغاء.
5. `OpenListApi` يبني المسارات وحقول الطلب ويفحص غلاف JSON.
6. `OpenListRepository` يحول النتائج إلى `ApiResult` ويدير cache invalidation.

## 2. النقل والمصادقة

- الخادم البعيد يجب أن يستخدم HTTPS. HTTP مسموح فقط لـ`localhost` و`127.0.0.1` في بيئة التطوير.
- يرسل `Connection.request` ورفع الملفات قيمة `config.token` كما هي في ترويسة `Authorization` إذا لم تكن فارغة؛ لا تضيف طبقة Connection بادئة `Bearer` ولا تعيد تنسيق الرمز.
- API redirects تتبع يدوياً حتى 5 قفزات، ويُرفض أي redirect يختلف عن Origin الأصلي (scheme/host/port).
- تنزيل `raw_url` يتبع حتى 5 تحويلات HTTPS؛ يرسل Authorization فقط عندما تكون الوجهة على نفس Origin، ولا يرسل الرمز إلى Origin مختلف.
- رفع الملفات يرفض التحويلات ولا يعيد تشغيل stream.
- المهلات: API request ‏12s connect / 20s read؛ download ‏12s / 30s؛ upload ‏15s / 30s.
- API request يرسل `Accept: application/json`، وJSON body يستخدم `Content-Type: application/json`.
- upload يستخدم `PUT /api/fs/put` مع `File-Path` مشفراً بـURL encoding، و`Content-Type`، وfixed content length.

## 3. المسارات والحقول المثبتة في OpenListApi.kt

| الوظيفة | الطريقة | المسار | حقول الطلب التي ينشئها الكود |
|---|---|---|---|
| قائمة مجلد | POST | `/api/fs/list` | `path`, `password=""`, `page`, `per_page`, `refresh` |
| معلومات ملف | POST | `/api/fs/get` | `path`, `password=""` |
| إنشاء مجلد | POST | `/api/fs/mkdir` | `path` |
| إعادة تسمية | POST | `/api/fs/rename` | `path`, `name` |
| نسخ | POST | `/api/fs/copy` | `src_dir`, `dst_dir`, `names` |
| نقل | POST | `/api/fs/move` | `src_dir`, `dst_dir`, `names` |
| حذف | POST | `/api/fs/remove` | `dir`, `names` |
| بحث | POST | `/api/fs/search` | `parent`, `keywords`, `scope`, `page`, `per_page`, `password=""` |
| رفع | PUT | `/api/fs/put` | `File-Path` header، `Content-Type`، stream بطول محدد |
| تنزيل | GET للرابط المعاد | `raw_url` | يستخرج التطبيق `raw_url` من تفاصيل `/api/fs/get` ثم يمرره إلى Connection.download |

ملاحظات مهمة:

- `listAccountsAndStorages()` ليس endpoint منفصلاً؛ ينفذ listing للمسار `/` بصفحة 1 وحجم 200 و`refresh=true`، ثم يحول `data.content` إلى عناصر.
- إذا غاب `data` في هذه الدالة فإنها تعيد قائمة فارغة؛ لذلك لا يجوز تفسير القائمة الفارغة وحدها على أنها إثبات أن الخادم لا يحتوي عناصر، من دون التحقق من نتيجة الطلب.
- لا توجد في `OpenListApi.kt` الحالية method تستدعي `/api/fs/batch_rename` أو تنشئ `rename_objects`. لا تعتبر هذا المسار مدعوماً من التطبيق بناءً على وثائق قديمة فقط.
- لا يظهر في هذه الطبقة endpoint موثق لسعة الخادم أو quota؛ `indexedBytes` أو أحجام عناصر القائمة ليست server capacity.

## 4. الاستجابة وتصنيف الأخطاء

- `OpenListApi.call` يتوقع JSON object ويقرأ `code`؛ إذا غاب الحقل يستخدم 200 افتراضياً. القيم خارج 200..299 تصبح `OpenListApiException`.
- JSON غير الصالح يتحول إلى `IllegalStateException("OpenList returned an invalid response")`.
- HTTP status غير 2xx يعالَج أولاً داخل `Connection.request` كـ`IllegalStateException` يحتوي status وبادئة من response body (حتى 300 حرف)، قبل فحص غلاف OpenList.
- upload يفحص `code` في JSON عند HTTP success؛ HTTP failure من Connection.upload يبقى استثناء HTTP عامّاً.
- `AppErrorMapper` يصنف 401 كـSession Expired، و403 كـAuthentication/Permission failure، و429 و5xx كـServer Error، إضافة إلى timeout وnetwork/local-storage categories.
- `AccountConnectionFailureClassifier` أبسط من ذلك: 401 Authentication، و403 Permission، وما عدا ذلك Network؛ لذلك 429/5xx لا تبقى Server Error في هذا المصنف. لا تخلط بين المصنفين عند عرض الحالة.
- `DashboardConnectionPresentation` يميز Connected/Connecting/Offline/Session Expired/Error اعتماداً على `ConnectionState` ورسالة الخطأ.

## 5. Cache ونتائج Repository

- `OpenListRepository.list` يبني cache key من accountKey/path/page/limit. عند refresh يجلب من API ويكتب cache؛ وعند فشل الطلب العادي قد يعيد stale cache ويضع `fromStaleCache=true`.
- عمليات create/rename/copy/move/delete تبطل مفاتيح المسارات ذات الصلة.
- `ApiResult` يحتوي Success/Failure/Cancelled/Loading. دالة result الداخلية تحول `InterruptedException` إلى Cancelled والاستثناءات الأخرى إلى Failure.
- `list()` لديه معالجة إضافية تتحقق من `cancellation.isCancelled` في مسار الفشل. بقية wrappers مثل details/search وبعض mutations تعتمد على result العامة؛ إذا أدى disconnect إلى IOException بدلاً من InterruptedException فقد تظهر Failure بدلاً من Cancelled. يلزم regression test وتوحيد هذا السلوك قبل الاعتماد على Cancelled كضمان عام لكل methods.

## 6. الإلغاء والعمليات الطويلة — الحالة الحالية

- `RequestCancellation` يربط `HttpURLConnection` النشط، ويمكنه ربط InputStream الرفع؛ `cancel()` يعلّم الطلب ملغى ويفصل الاتصال ويغلق stream المرتبط.
- `Connection.request` و`Connection.download` و`Connection.upload` تقبل `RequestCancellation`.
- upload يربط source InputStream صراحةً مع token ويغلقه عند الإلغاء. download يعتمد على disconnect للاتصال وإيقاف قراءة stream.
- `OperationQueue.cancel()` يفعّل flag الإلغاء ويستدعي `OperationContext.signalCancellation()`؛ `OperationContext.onCancel` يربط ذلك بإجراء الإلغاء الخاص بالطلب.
- الاختبارات الحالية تغطي إلغاء download نشط، search نشط، mutation نشطة، upload نشط، والإلغاء قبل بدء download.
- هذه الاختبارات تستخدم HTTP server محلياً. لا تثبت اختباراً مع خادم OpenList حي أو اكتمال/تنظيف ملف جزئي على مزود SAF فعلي.

## 7. مخاطر وحدود معروفة لا تغيرها هذه الوثيقة

1. **تسجيل response body:** `Connection.request` يضع أول 300 حرف من HTTP error body في exception، و`OpenListApi.call` يسجل الاستثناء. `AppLog.redact` لا يضمن إزالة كل أسماء حقول JSON الحساسة (مثل `access_token` و`refresh_token`)؛ هذا finding سابق موثق في KH-001 ويحتاج إصلاحاً مستقلاً، ولا يُعد محلولاً هنا.
2. **مفتاح SecureStore:** `AccountRepository.save` يشتق اسم مفتاح vault من `String.hashCode()` للعنوان الطبيعي. تصادم hash بين URLين مختلفين قد يسبب تداخل token؛ هذا finding أمني سابق موثق في KH-001 ولم يعالَج ضمن SA-001.
3. **تصنيف فشل الحساب:** `AccountConnectionFailureClassifier` يصنف أي حالة غير 401/403 على أنها Network، بما فيها 429/5xx؛ لا تفترض أنه مطابق لـ`AppErrorMapper`.
4. **الاستجابة الفارغة:** `listAccountsAndStorages()` يعيد empty list عند غياب `data`، ما يدمج malformed/missing data مع empty listing.
5. **لا إثبات حي:** لا توجد نتيجة SA-001 هنا من خادم OpenList حي أو إصدار خادم محدد؛ أي توافق خارجي يظل غير متحقق حتى Prompt 17.

## 8. الاختبارات ذات الصلة في main

- `ConnectionTransportSecurityTest`
- `ConnectionRedirectTest`
- `ConnectionCancellationTest`
- `AppErrorMapperTest`
- `AccountConnectionFailureClassifierTest`
- `OpenListRepositoryDeleteRetryTest`
- `RemotePaginationTest`
- `RemoteListingPresentationTest`
- `ConnectionOriginTest`

نجاح اختبارات CI الآلية لا يثبت اختبار جهاز فعلي أو اتصالاً حياً بخادم OpenList.

## 9. قواعد تعديل العقد

- لا تضف route أو request/response field بناءً على التخمين.
- أي تغيير في method/path/body/headers/response parsing يتطلب تحديث هذه الوثيقة واختباراً مناسباً.
- لا تسجل Authorization أو token أو response body خاماً.
- لا تتبع API redirect إلى Origin مختلف.
- سجّل إصدار OpenList الذي اختُبر واقعياً فقط عند تنفيذ QA حي موثق.
