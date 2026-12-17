package com.samavod.vod

/**
 * Versioned, bilingual Help Center content.
 *
 * Keep guidance aligned with implemented app behavior; do not document
 * unsupported server APIs or imply that metadata indexing downloads files.
 */
internal data class HelpGuide(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val purposeAr: String,
    val purposeEn: String,
    val whenAr: String,
    val whenEn: String,
    val stepsAr: List<String>,
    val stepsEn: List<String>,
    val exampleAr: String,
    val exampleEn: String,
    val warningAr: String = "",
    val warningEn: String = ""
) {
    fun searchableText(): String = listOf(
        titleAr, titleEn, purposeAr, purposeEn, whenAr, whenEn,
        stepsAr.joinToString(" "), stepsEn.joinToString(" "),
        exampleAr, exampleEn, warningAr, warningEn
    ).joinToString(" ")
}

internal object HelpCenterCatalog {
    // Content-update date shown to users (ISO yyyy-MM-dd). Merge rule for
    // parallel slices: only a slice that changes guide content bumps this
    // line, to its merge date; on conflict keep the latest date and never
    // revert it. Slices that do not change guide content leave it untouched.
    const val VERSION = "2026-12-16"

    val guides = listOf(
        HelpGuide(
            "intro", "مقدمة عن SAMAVOD", "About SAMAVOD",
            "إدارة فهارس وملفات مكتبات OpenList من واجهة Android واحدة.",
            "Manage OpenList library indexes and files from one Android interface.",
            "لفهم الفرق بين الفهرس المحلي والملفات الموجودة على الخادم.",
            "To understand the difference between the local index and server files.",
            listOf("أضف حساب OpenList من حسابات OpenList.", "اتصل بالخادم لعرض الملفات المتاحة.", "شغّل الفحص لحفظ بيانات وصفية محليًا."),
            listOf("Add an OpenList account from OpenList accounts.", "Connect to the server to browse available files.", "Run a scan to save metadata locally."),
            "الفهرس يحفظ أسماء ومسارات وبيانات الملفات، ولا ينزّل محتوياتها.",
            "The index stores file names, paths and metadata; it does not download file contents."
        ),
        HelpGuide(
            "account", "إضافة حساب OpenList", "Add an OpenList account",
            "حفظ عنوان الخادم ورمز الدخول لربط التطبيق بحسابك.",
            "Save a server address and access token to connect your account.",
            "عند إعداد خادم جديد أو إضافة حساب آخر.",
            "When setting up a server or adding another account.",
            listOf("افتح حسابات OpenList.", "أدخل رابط OpenList، واسم الحساب اختياري.", "أدخل رمز الدخول إن كان الخادم يتطلبه، ثم اضغط حفظ واتصال.", "تحقق من ظهور حالة الاتصال."),
            listOf("Open OpenList accounts.", "Enter the OpenList URL; the account name is optional.", "Enter the access token if the server requires one, then tap Save and connect.", "Check that the connection status is shown."),
            "استخدم رابط خادمك الفعلي، ورمزًا صالحًا إن كان مطلوبًا.",
            "Use your actual server URL and a valid token if one is required.",
            "لا تشارك رمز الدخول ولا تضعه في سجلات أو لقطات شاشة.",
            "Do not share the token or include it in logs or screenshots."
        ),
        HelpGuide(
            "connect", "الاتصال بالخادم", "Connect to the server",
            "التحقق من الاتصال وعرض حالة الحساب والمكتبة.",
            "Verify connectivity and view the account and library status.",
            "عند بدء الاستخدام أو بعد انتهاء الجلسة أو انقطاع الشبكة.",
            "When starting, after a session expires, or after a network interruption.",
            listOf("افتح حسابات OpenList وحدد الحساب.", "اضغط اتصال أو إعادة الاتصال.", "إذا فشل الاتصال، تحقق من عنوان الخادم والشبكة وصلاحية الرمز."),
            listOf("Open OpenList accounts and select the account.", "Tap Connect or Reconnect.", "If it fails, check the server URL, network and token validity."),
            "قد يعرض التطبيق آخر قائمة محفوظة عند انقطاع الاتصال.",
            "The app may show the last saved listing while offline.",
            "البيانات المحفوظة لا تعني أن الخادم متصل حاليًا.",
            "Saved data does not mean the server is currently connected."
        ),
        HelpGuide(
            "browse", "تصفح الملفات", "Browse files",
            "استعراض المجلدات والملفات والتنقل بين المسارات.",
            "Browse folders and files and navigate between paths.",
            "للوصول إلى ملف أو مجلد على الحساب المتصل.",
            "To locate a file or folder on the connected account.",
            listOf("افتح مدير الملفات.", "افتح المجلد المطلوب للانتقال داخله.", "استخدم البحث والفرز لتضييق القائمة، واضبط «عناصر الصفحة» من الإعدادات عند الحاجة."),
            listOf("Open File manager.", "Open a folder to navigate into it.", "Use search and sorting to narrow the listing; adjust Items per page in Settings if needed."),
            "يمكنك فتح مجلد Movies ثم البحث عن اسم فيلم.",
            "Open a Movies folder and search for a movie name."
        ),
        HelpGuide(
            "download", "تنزيل الملفات", "Download files",
            "اختيار ملف سحابي وحفظه عبر منتقي ملفات Android.",
            "Choose a cloud file and save it through the Android file picker.",
            "عند الحاجة إلى نسخة محلية من ملف.",
            "When you need a local copy of a file.",
            listOf("اتصل بالحساب وافتح المجلد الذي يحتوي الملف.", "اختر تنزيل للملف المطلوب.", "حدد موقع الحفظ في منتقي Android واتبع تقدم العملية."),
            listOf("Connect to the account and open the folder containing the file.", "Choose Download for the required file.", "Select a destination in the Android picker and follow operation progress."),
            "اختر مجلدًا محليًا تملك صلاحية الكتابة إليه.",
            "Choose a local folder where you have write access."
        ),
        HelpGuide(
            "operations", "إدارة العمليات", "Manage operations",
            "متابعة تقدم عمليات الملفات وحالاتها وإعادة المحاولة عند السماح بذلك.",
            "Track file-operation progress and status, and retry when supported.",
            "عند رفع أو تنزيل أو نسخ أو نقل ملفات.",
            "While uploading, downloading, copying or moving files.",
            listOf("افتح قسم العمليات.", "راجع الحالة والتقدم ورسالة الخطأ إن وجدت.", "أوقف المهمة الجارية مؤقتًا أو استأنفها أو ألغها من إجراءاتها عند الحاجة.", "أعد محاولة العملية الفاشلة إذا كان الإجراء متاحًا.", "لإلغاء عملية اضغط زر الإلغاء في بطاقتها، فيفتح حوار تأكيد؛ اختر «إلغاء العملية» للتنفيذ أو «الاحتفاظ بالعملية» للتراجع دون تغيير."),
            listOf("Open Operations.", "Review status, progress and any error message.", "Pause, resume or cancel a task from its actions when needed.", "Retry a failed operation when the action is available.", "To cancel an operation, tap Cancel on its card; a confirmation dialog opens — choose \"Cancel operation\" to proceed or \"Keep operation\" to back out unchanged."),
            "يعرض الملخص أعداد النشطة والمنتظرة والمكتملة والفاشلة، وتظهر المتوقفة مؤقتًا ضمن مرشح «النشطة».",
            "The summary counts active, waiting, completed and failed operations; paused operations appear under the Active filter.",
            "بعد تأكيد الإلغاء لن تكتمل العناصر المتبقية، وقد لا تكون إعادة المحاولة متاحة.",
            "After you confirm cancellation, remaining items will not finish, and retry may not be available."
        ),
        HelpGuide(
            "duplicates", "الملفات المكررة", "Duplicate files",
            "مراجعة العناصر المحتمل تكرارها قبل اتخاذ قرار بشأنها.",
            "Review potential duplicate items before deciding what to do.",
            "لتحديد النسخ المتشابهة ومراجعة المساحة المحتملة.",
            "To identify similar copies and review potential storage savings.",
            listOf("افتح المكررات.", "راجع الحساب والمسار والحجم ودرجة التطابق.", "حدد العناصر بعد التأكد من النسخة التي تريد الاحتفاظ بها."),
            listOf("Open Duplicates.", "Review account, path, size and match confidence.", "Select items only after confirming which copy must be kept."),
            "راجع كل مجموعة قبل تنفيذ أي إجراء.",
            "Review every group before taking action.",
            "لا يحذف الفحص الملفات تلقائيًا؛ وقد تمنع الحماية حذف آخر نسخة.",
            "Scanning does not automatically delete files; safeguards may prevent deleting the last copy."
        ),
        HelpGuide(
            "offline", "الفهرس دون اتصال", "Offline index",
            "البحث في البيانات الوصفية المحفوظة محليًا عند عدم توفر الشبكة.",
            "Search locally saved metadata when the network is unavailable.",
            "للعثور على أسماء ومسارات سبق فهرستها.",
            "To find names and paths that were indexed previously.",
            listOf("اتصل بالحساب وشغّل فحص المكتبة أولًا.", "افتح الفهرس دون اتصال.", "ابحث بالاسم أو المسار أو الحساب."),
            listOf("Connect to the account and scan the library first.", "Open Offline index.", "Search by name, path or account."),
            "يمكن عرض اسم الملف ومساره وحجمه من البيانات المحفوظة.",
            "A saved entry can show its name, path and size.",
            "الفهرس وصفي ولا يحتوي على محتوى الملف ولا يضمن حداثة بيانات الخادم.",
            "The index is metadata only; it contains no file contents and may be out of date."
        ),
        HelpGuide(
            "backup", "النسخ الاحتياطي", "Back up data",
            "إنشاء نسخة من بيانات التطبيق المدعومة قبل التغييرات المهمة.",
            "Create a backup of supported app data before important changes.",
            "قبل ترقية التطبيق أو نقل بياناته أو إجراء تغييرات كبيرة.",
            "Before an app upgrade, data transfer or major changes.",
            listOf("افتح الفحص والنسخ الاحتياطي.", "اختر إنشاء نسخة، أو إنشاء نسخة مشفرة بكلمة مرور للنسخ الحساسة.", "احفظ الملف في موقع آمن وتحقق من ظهوره في سجل النسخ الاحتياطية."),
            listOf("Open Scan & backup.", "Choose Create backup, or Create password-encrypted backup for sensitive copies.", "Save the file in a safe location and verify it in Backup History."),
            "أنشئ نسخة كاملة بزر إنشاء نسخة كأساس قبل استخدام نسخة تزايدية.",
            "Create a full backup with Create backup as the baseline before using Incremental backup.",
            "ملف JSON العادي غير مشفر، والنسخة لا تتضمن ملفات الفيديو أو كلمات مرور ورموز الحسابات؛ احتفظ بكلمة مرور النسخة المشفرة فلا يمكن استعادتها.",
            "Standard JSON backups are not encrypted, and backups exclude video files and account passwords and tokens; keep the encrypted backup password, it cannot be recovered."
        ),
        HelpGuide(
            "restore", "استعادة البيانات", "Restore data",
            "استعادة بيانات التطبيق من ملف نسخة احتياطية مدعوم.",
            "Restore supported app data from a backup file.",
            "عند نقل بيانات التطبيق أو استرجاع حالة سابقة.",
            "When moving app data or restoring a previous state.",
            listOf("افتح الفحص والنسخ الاحتياطي واختر استعادة.", "حدد ملف النسخة وأدخل كلمة المرور إن كانت مشفرة.", "راجع معاينة النسخة وسلامة الملف، ثم اختر استعادة الكل أو استعادة انتقائية.", "راجع البيانات بعد اكتمال العملية؛ تُحفظ نسخة أمان تلقائيًا قبل الاستعادة."),
            listOf("Open Scan & backup and choose Restore backup.", "Select the backup file and enter its password if it is encrypted.", "Review the backup preview and file integrity, then choose Restore all or Select data.", "Review the data after restoration completes; a safety backup is saved automatically first."),
            "استخدم ملف نسخة معروفًا وسليمًا، وراجع تاريخه وسلامته في المعاينة.",
            "Use a known, intact backup file and check its date and integrity in the preview.",
            "تستبدل الاستعادة مجموعات البيانات المحددة ببيانات النسخة، ولا تتضمن كلمات المرور أو رموز الدخول؛ تُحفظ بيانات الاعتماد الموجودة محليًا.",
            "Restore replaces the selected data groups with the backup data and excludes passwords and access tokens; existing local credentials are preserved."
        ),
        HelpGuide(
            "accounts", "إدارة الحسابات", "Manage accounts",
            "عرض الحسابات المحفوظة والتبديل بينها وتحديث بيانات الاتصال.",
            "View saved accounts, switch between them and update connection details.",
            "عند استخدام أكثر من خادم أو تحديث رمز الدخول.",
            "When using multiple servers or updating an access token.",
            listOf("افتح حسابات OpenList.", "راجع اسم الحساب وعنوانه وحالة الفهرس.", "اتصل بالحساب المطلوب، أو أعد إدخال بياناته في النموذج واضغط حفظ واتصال لتحديثها."),
            listOf("Open OpenList accounts.", "Review the account name, URL and index status.", "Connect to the required account, or re-enter its details in the form and tap Save and connect to update them."),
            "يمكنك الاحتفاظ بأكثر من حساب والتبديل بينها.",
            "You can keep multiple accounts and switch between them.",
            "لا تعرض رموز الدخول أو تشاركها.",
            "Do not reveal or share access tokens."
        ),
        HelpGuide(
            "rules", "قواعد التنظيم", "Automation rules",
            "إعداد قواعد محفوظة لتنظيم العناصر وفق الشروط المتاحة في التطبيق.",
            "Configure saved rules to organize items using conditions supported by the app.",
            "عند تكرار نمط تنظيم الملفات.",
            "When you repeatedly organize files using the same pattern.",
            listOf("افتح قواعد التنظيم.", "أنشئ قاعدة بالامتداد أو الاسم أو الحجم أو تاريخ التعديل وحدد الوجهة والنسخ أو النقل.", "استخدم المعاينة قبل تشغيل إجراء جماعي."),
            listOf("Open Automation rules.", "Create a rule by extension, name, size or modified date, and set the destination and copy or move.", "Use the preview before running a batch action."),
            "ابدأ بمعاينة العناصر المطابقة قبل التنفيذ.",
            "Start by previewing the matching items.",
            "النقل يزيل العناصر من مكانها الأصلي؛ تأكد من الوجهة في المعاينة قبل التشغيل.",
            "Move removes items from their original place; confirm the destination in the preview before running."
        ),
        HelpGuide(
            "connection-issues", "حل مشكلات الاتصال", "Troubleshoot connection",
            "خطوات أولية لتشخيص تعذر الاتصال أو انتهاء الجلسة ورسائل الخطأ الشائعة.",
            "Initial steps for diagnosing connection failures, expired sessions and common error messages.",
            "عند ظهور تعذر الوصول إلى خادم OpenList أو انتهاء الجلسة أو رسائل الصلاحية أو غير موجود أو موجود أصلًا.",
            "When OpenList-unreachable, session-expired, permission, not-found or already-exists messages appear.",
            listOf("تحقق من اتصال الهاتف بالإنترنت.", "راجع عنوان الخادم وإمكانية الوصول إليه؛ فانقطاع الاتصال أثناء الطلب أو فشل شهادة SSL/TLS يظهران أيضًا برسالة «تعذر الوصول إلى خادم OpenList»، فتحقق من العنوان (https) وحالة الخادم وصلاحية شهادته قبل تغيير الرمز.", "تحقق من صلاحية رمز الدخول وأعد الاتصال عند انتهاء الجلسة.", "إذا ظهرت رسالة فشل التحقق أو عدم امتلاك صلاحية تنفيذ الإجراء، فراجع صلاحيات الحساب على المسار أو الإجراء المطلوب؛ فقد يكون الرمز صالحًا والصلاحية ناقصة.", "إذا ظهرت رسالة أن العنصر غير موجود، فربما حُذف أو نُقل؛ حدّث القائمة ثم أعد المحاولة.", "إذا ظهرت رسالة أن عنصرًا بهذا الاسم موجود في الوجهة، فاختر اسمًا آخر أو احذف العنصر الموجود ثم أعد المحاولة.", "إذا استمرت المشكلة، راجع رسالة الخطأ وقسم «النشاط والتشخيص» دون مشاركة الرمز."),
            listOf("Check the phone's internet connection.", "Verify the server URL is reachable; a dropped connection or an SSL/TLS certificate failure also shows as \"OpenList is unreachable\", so check the address (https), the server status and its certificate validity before changing the token.", "Check the token validity and reconnect when the session has expired.", "If authentication failed or you do not have permission to perform the action, review the account's permission for that path or action; the token may be valid while permission is missing.", "If the item was not found, it may have been deleted or moved; refresh the listing and try again.", "If an item with this name already exists at the destination, choose another name or remove the existing item and try again.", "If the issue persists, review the error and the Activity & diagnostics section without sharing the token."),
            "قد تشير 401 إلى انتهاء الجلسة، و403 إلى نقص صلاحية، و404 إلى عنصر غير موجود، و409 إلى اسم موجود أصلًا في الوجهة.",
            "A 401 may indicate an expired session, 403 insufficient permission, 404 a missing item, and 409 a name that already exists at the destination.",
            "لا ترسل رمز الدخول أو بيانات حساسة عند طلب الدعم.",
            "Never send an access token or sensitive data when requesting support."
        ),

        HelpGuide(
            "dashboard", "لوحة التحكم", "Dashboard",
            "ملخص حالة الاتصال والحساب النشط والفهرس، ومؤشرات الملفات المفهرسة والعمليات النشطة ومجموعات التكرار.",
            "A summary of connection, active-account and index status, plus indexed-file, active-operation and duplicate-group indicators.",
            "عند فتح التطبيق لمعرفة حالة المكتبة بسرعة.",
            "When opening the app to check library status quickly.",
            listOf("راجع حالة الاتصال كما تظهر: «متصل» أو «جارٍ الاتصال» أو «غير متصل» أو «انتهت الجلسة» أو «تعذر الاتصال».", "تحقق من «الحساب النشط» أو «لا يوجد حساب نشط»، ومن حالة الفهرس مثل «الفهرس محدث» أو «الفهرس قديم» أو «فشلت آخر فهرسة».", "راجع مؤشرات الملفات المفهرسة والعمليات النشطة، واضغط «تحديث ↻» بعد تغيير الحساب أو إكمال فحص؛ الزر معطّل أثناء «جارٍ الاتصال»."),
            listOf("Review the connection status as shown: CONNECTED, CONNECTING, OFFLINE, SESSION EXPIRED or CONNECTION ERROR.", "Check Active account or No active account, and the index status such as Index up to date, Index is stale or Last indexing failed.", "Review the indexed-file and active-operation indicators, and tap Refresh ↻ after switching accounts or completing a scan; it is disabled while CONNECTING."),
            "حالة «غير متصل» أو «بعض بيانات اللوحة غير متاحة» تعني أن البيانات المعروضة قد تكون غير كاملة.",
            "OFFLINE or \"Some dashboard data is unavailable\" means the shown data may be incomplete.",
            "لا تعتبر آخر بيانات محفوظة دليلًا على اتصال الخادم الآن.",
            "Last saved data does not prove the server is currently connected."
        ),
        HelpGuide(
            "upload-manage", "الرفع وإدارة الملفات", "Upload and manage files",
            "رفع الملفات وإعادة تسميتها ونسخها ونقلها وحذفها من مدير الملفات.",
            "Upload, rename, copy, move and delete files from File manager.",
            "عند تنظيم ملفات الحساب المتصل.",
            "When organizing files on the connected account.",
            listOf("اتصل بالحساب وافتح المجلد الهدف.", "اختر الإجراء للملف أو العناصر المحددة.", "إذا وُجد الاسم نفسه في الوجهة فلن يُستبدل؛ تُتخطى العناصر المتعارضة، فأعد تسميتها ثم حاول مجددًا.", "تابع النتيجة في قسم العمليات."),
            listOf("Connect and open the target folder.", "Choose an action for the selected items.", "If the destination already has the same name it is not overwritten; conflicting items are skipped, so rename them and try again.", "Follow the result in Operations center."),
            "راجع الوجهة قبل النقل بين حسابين.",
            "Review the destination before cross-account transfers.",
            "الحذف قد لا يمكن التراجع عنه؛ تحقق من العناصر أولًا.",
            "Delete may be irreversible; verify items first."
        ),
        HelpGuide(
            "scan", "فحص المكتبة", "Scan the library",
            "بناء الفهرس المحلي أو تحديثه من بيانات ملفات الخادم الوصفية.",
            "Build or update the local index from server file metadata.",
            "بعد إضافة حساب أو تغيير ملفات المكتبة.",
            "After adding an account or changing library files.",
            listOf("اتصل بالحساب المطلوب.", "اختر وضع الفحص: كامل، أو تحديثي، أو ذكي، أو مؤقت للمجلد الحالي.", "انتظر اكتمال الفحص قبل الاعتماد على النتائج."),
            listOf("Connect to the required account.", "Choose a scan mode: full, update, smart, or temporary for the current folder.", "Wait for completion before relying on results."),
            "الكامل يعتمد الفهرس بعد اكتمال كل الصفحات، والتحديثي يعيد قراءة المكتبة كاملة لأن واجهة OpenList الحالية لا توفر التغييرات فقط، والذكي يتجاوز المجلدات الثابتة ببصمات البيانات الوصفية.",
            "Full adopts the index after all pages complete; update re-reads the whole library because the current OpenList API does not provide changes only; smart skips unchanged folders using metadata fingerprints.",
            "إلغاء الفحص أو فشله قد يترك الفهرس غير مكتمل.",
            "Canceling or failing a scan may leave the index incomplete."
        ),
        HelpGuide(
            "movies", "الأفلام والمسلسلات", "Movies and series",
            "تصفح مكتبة الفيديو المصنفة إلى أفلام ومسلسلات وحلقات.",
            "Browse the video library classified into movies, series and episodes.",
            "للعثور على فيلم أو حلقة من الملفات المفهرسة.",
            "To find a movie or episode among indexed files.",
            listOf("شغّل فحص المكتبة أولًا.", "افتح قسم الأفلام أو قسم المسلسلات وابحث بالاسم.", "افتح المسلسل لعرض مواسمه وحلقاته."),
            listOf("Scan the library first.", "Open the Movies section or the Series section and search by name.", "Open a series to view its seasons and episodes."),
            "تعتمد جودة التصنيف على أسماء الملفات والمجلدات.",
            "Classification quality depends on file and folder names.",
            "الملفات غير المفهرسة أو ذات الأسماء الغامضة قد لا تظهر مصنفة.",
            "Unindexed or ambiguously named files may not appear classified."
        ),
        HelpGuide(
            "analytics", "التحليلات", "Analytics",
            "مؤشرات حجم المكتبة وتوزيع الأنواع وأكبر الملفات ونشاط العمليات.",
            "Library size, type distribution, largest files and operation activity.",
            "لفهم استهلاك المساحة وتوزيع المحتوى.",
            "To understand storage use and content distribution.",
            listOf("افتح التحليلات بعد اكتمال فحص حديث.", "استخدم الفلاتر لتضييق النطاق.", "راجع وقت آخر تحديث قبل مقارنة الأرقام."),
            listOf("Open Analytics after a recent completed scan.", "Use filters to narrow the scope.", "Check the last update time before comparing figures."),
            "الأرقام تعكس آخر فهرس محفوظ.",
            "Figures reflect the last saved index.",
            "لا تُختلق اتجاهات تاريخية؛ تظهر فقط من بيانات مسجلة فعلًا.",
            "Historical trends are never invented; they come only from recorded data."
        ),
        HelpGuide(
            "compare", "مقارنة الحسابات", "Compare accounts",
            "مقارنة فهارس حسابين لاكتشاف الملفات الناقصة أو المختلفة.",
            "Compare two account indexes to find missing or differing files.",
            "قبل نسخ ملفات بين خادمين أو حسابين.",
            "Before copying files between two servers or accounts.",
            listOf("أكمل فحص الحسابين، وأدرج حسابين على الأقل بمفاتيح الاختيار.", "اختر حسابين مختلفين A وB ومسار الجذر في A ومسار الوجهة في B.", "اضغط «مقارنة الفهارس».", "راجع النتائج قبل اقتراح أو تنفيذ أي نسخ."),
            listOf("Complete scans for both accounts, and include at least two accounts with the checkboxes.", "Select two different accounts A and B, the root path in A and the destination path in B.", "Tap Compare indexes for the accounts included with the checkboxes.", "Review results before suggesting or running any copy."),
            "المقارنة تعتمد على آخر فهرس مكتمل لكل حساب.",
            "Comparison relies on each account's last completed index.",
            "فهرس قديم أو غير مكتمل قد يعطي فروقًا مضللة.",
            "A stale or incomplete index can produce misleading differences."
        ),
        HelpGuide(
            "favorites", "المفضلة وآخر الملفات", "Favorites and recent files",
            "الوصول السريع إلى العناصر المفضلة وآخر ما فُتح.",
            "Quick access to favorite items and recently opened entries.",
            "للعودة إلى ملفات أو مجلدات تستخدمها كثيرًا.",
            "To return to files or folders you use often.",
            listOf("أضف العنصر إلى المفضلة من خياراته.", "ابحث وفرز داخل المفضلة.", "أزل العناصر أو امسح سجل آخر الملفات عند الحاجة."),
            listOf("Add an item to favorites from its options.", "Search and sort within favorites.", "Remove items or clear recent history when needed."),
            "العنصر المحذوف من الخادم قد يبقى ظاهرًا حتى تحديث الفهرس.",
            "An item deleted on the server may remain listed until the index updates.",
            "المفضلة مرجع محلي ولا تنسخ محتوى الملف إلى الهاتف.",
            "A favorite is a local reference; it does not copy file contents to the phone."
        ),
        HelpGuide(
            "settings", "الإعدادات", "Settings",
            "اللغة والمظهر والتباين المرتفع وحجم النص والأيقونات وعناصر الصفحة وتقليل الحركات والإشعارات.",
            "Language, appearance, high contrast, text and icon size, items per page, reduce animations and notifications.",
            "لتخصيص مظهر التطبيق وسلوكه.",
            "To customize the app's appearance and behavior.",
            listOf("افتح الإعدادات من القائمة.", "اختر اللغة والمظهر، بما فيه خيار النظام.", "اضبط حجم النص وحجم الأيقونات وعناصر الصفحة.", "تحقق من أثر التغيير على الشاشات."),
            listOf("Open Settings from the menu.", "Choose language and appearance, including the System option.", "Adjust text size, icon size and items per page.", "Verify the change's effect on screens."),
            "خيار النظام يتبع مظهر Android الداكن أو الفاتح.",
            "The System option follows Android's dark or light appearance.",
            "تغيير اللغة قد يعيد ترتيب الاتجاه بين RTL وLTR.",
            "Changing language may switch layout direction between RTL and LTR."
        ),
        HelpGuide(
            "faq", "الأسئلة الشائعة", "Frequently asked questions",
            "إجابات مختصرة عن الفهرس والاتصال والنسخ الاحتياطي وحالات لوحة التحكم.",
            "Quick answers about indexing, connectivity, backups and dashboard states.",
            "عند الحاجة إلى توضيح سلوك شائع في التطبيق.",
            "When you need clarification about common app behavior.",
            listOf(
                "هل يعمل الفهرس دون اتصال؟ نعم، للبيانات الوصفية المحفوظة فقط، وقد لا تعكس حالة الخادم الحالية.",
                "هل ينزّل الفحص الملفات؟ لا، إنه يحفظ أسماءها ومساراتها وبياناتها الوصفية محليًا؛ التنزيل يحدث فقط عندما تختاره.",
                "هل تحتوي النسخة الاحتياطية على رموز الحسابات؟ لا، ولا على ملفات الفيديو؛ ستحتاج إدخال الرمز مجددًا بعد الاستعادة على جهاز آخر.",
                "لماذا يُرفض رابط http؟ الاتصالات البعيدة يجب أن تكون HTTPS، ويُسمح بـ HTTP فقط لـ localhost أو 127.0.0.1.",
                "أين يُحفظ رمز الدخول؟ مشفرًا على الجهاز بمفتاح Android KeyStore، ولا يُرسل إلا إلى مضيف خادمك ولا يدخل في النسخ الاحتياطية.",
                "ماذا يعني خطأ 401 أو 403؟ الأول غالبًا رمز لم يعد صالحًا فتحقق منه في الخادم، والثاني نقص صلاحية على الخادم.",
                "كيف أغيّر رمز حساب محفوظ؟ لا توجد شاشة تعديل مستقلة؛ أعد إدخال بيانات الحساب نفسها في نموذج حسابات OpenList بالرمز الجديد واضغط حفظ واتصال، فيُحدّث الحساب المحفوظ دون حذفه ودون حذف أي شيء من الخادم.",
                "هل تُحذف الملفات المكررة تلقائيًا؟ لا، يعرض التطبيق مجموعات مرشحة لتراجعها بنفسك، وقد تمنع الحماية حذف آخر نسخة.",
                "لماذا يُطلب إذن الإشعارات؟ لعرض تقدم العمليات الطويلة وحالتها؛ رفضه لا يمنع استخدام التطبيق.",
                "أغلقت التطبيق أثناء عملية، ماذا أفعل؟ راجع قسم العمليات لمعرفة حالة العملية، وأعد المحاولة إذا كان الإجراء متاحًا.",
                "هل توجد نسخ احتياطية مجدولة؟ نعم من إعدادات التطبيق وتبقى بعد إعادة تشغيل الجهاز، بينما النسخ السحابي التلقائي من Android معطّل لحماية بيانات الحسابات.",
                "لماذا يرفض Android تحديث التطبيق فوق النسخة القديمة؟ قد يختلف توقيع النسختين؛ صدّر نسخة احتياطية وتحقق منها قبل حذف القديمة.",
                "القائمة المعروضة قديمة أو ناقصة؟ أعد الاتصال بالحساب وحدّث العرض، وأعد فحص المكتبة إذا كان النقص في الفهرس.",
                "ما إصدار Android المطلوب؟ Android 8.0 (API 26) أو أحدث.",
                "ماذا تعني «انتهت الجلسة» أو «تعذر الاتصال» في لوحة التحكم؟ أعد الاتصال بالحساب، وتحقق من الشبكة وعنوان الخادم وصلاحية رمز الدخول."
            ),
            listOf(
                "Does the index work offline? Yes, for saved metadata only, and it may not reflect the server's current state.",
                "Does scanning download files? No, it stores their names, paths and metadata locally; downloading happens only when you choose it.",
                "Do backups contain account tokens? No, and no video files either; you will re-enter the token after restoring on another device.",
                "Why is an http URL rejected? Remote connections must use HTTPS; HTTP is allowed only for localhost or 127.0.0.1.",
                "Where is the access token stored? Encrypted on the device with an Android KeyStore key, sent only to your server host, and never included in backups.",
                "What do errors 401 and 403 mean? The first usually means the token is no longer valid, so check it on the server; the second means insufficient server permission.",
                "How do I change a saved account's token? There is no separate edit screen; re-enter the same account details in the OpenList accounts form with the new token and tap Save and connect to update the saved account without deleting it or anything on the server.",
                "Are duplicate files deleted automatically? No, the app shows candidate groups for your review, and safeguards may prevent deleting the last copy.",
                "Why is the notifications permission requested? To show long-operation progress and status; denying it does not block using the app.",
                "I closed the app during an operation, what now? Check Operations for the operation status and retry when the action is available.",
                "Are scheduled backups available? Yes, from app settings, and they persist after device restart, while Android automatic cloud backup is disabled to protect account data.",
                "Why does Android refuse to update over the old version? The two builds may have different signing certificates; export and verify a backup before removing the old one.",
                "Is the displayed listing stale or incomplete? Reconnect to the account and refresh, and rescan the library if the index is missing items.",
                "Which Android version is required? Android 8.0 (API 26) or newer.",
                "What do SESSION EXPIRED or CONNECTION ERROR on the dashboard mean? Reconnect the account and check the network, server URL and token validity."
            ),
            "الفهرس المحلي والملفات السحابية شيئان مختلفان.",
            "The local index and cloud files are different things.",
            "لا تشارك رمز الدخول ولا تضعه في لقطات شاشة أو سجلات عند طلب الدعم.",
            "Never share the access token or include it in screenshots or logs when requesting support."
        )
    )

    // Guides are static versioned content, so their searchable text and the
    // id index are built once when the catalog is first touched instead of
    // being rebuilt for every search keystroke and every related() call.
    private val searchableTexts: List<String> = guides.map { normalizeForSearch(it.searchableText()) }
    private val guidesById: Map<String, HelpGuide> = guides.associateBy { it.id }

    fun search(query: String): List<HelpGuide> {
        // Match every word in any order, so "احتياطي نسخ" and
        // "backup restore" find the same guides as the exact phrases.
        val terms = normalizeForSearch(query).split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (terms.isEmpty()) return guides
        return guides.filterIndexed { index, _ ->
            terms.all { term -> searchableTexts[index].contains(term) }
        }
    }

    /**
     * Folds the Arabic spelling variants users actually type (hamza forms,
     * ة/ه, ى/ي, diacritics and tatweel) so search does not depend on them.
     */
    internal fun normalizeForSearch(value: String): String = buildString(value.length) {
        value.lowercase().forEach { char ->
            when (char) {
                in '\u064B'..'\u0652', '\u0670', '\u0640' -> Unit
                'إ', 'أ', 'آ' -> append('ا')
                'ى', 'ئ' -> append('ي')
                'ة' -> append('ه')
                'ؤ' -> append('و')
                else -> append(char)
            }
        }
    }

    fun title(guide: HelpGuide, arabic: Boolean) = if (arabic) guide.titleAr else guide.titleEn
    fun purpose(guide: HelpGuide, arabic: Boolean) = if (arabic) guide.purposeAr else guide.purposeEn
    fun whenToUse(guide: HelpGuide, arabic: Boolean) = if (arabic) guide.whenAr else guide.whenEn
    fun steps(guide: HelpGuide, arabic: Boolean) = if (arabic) guide.stepsAr else guide.stepsEn
    fun example(guide: HelpGuide, arabic: Boolean) = if (arabic) guide.exampleAr else guide.exampleEn
    fun warning(guide: HelpGuide, arabic: Boolean) = if (arabic) guide.warningAr else guide.warningEn
    private val relatedTopicIds = mapOf(
        "intro" to listOf("account", "browse", "offline"),
        "account" to listOf("connect", "accounts", "connection-issues"),
        "connect" to listOf("browse", "connection-issues"),
        "browse" to listOf("download", "duplicates"),
        "download" to listOf("operations", "backup"),
        "operations" to listOf("backup", "restore"),
        "duplicates" to listOf("offline", "rules"),
        "offline" to listOf("backup", "restore"),
        "backup" to listOf("restore", "accounts"),
        "restore" to listOf("backup", "accounts"),
        "accounts" to listOf("account", "connect"),
        "rules" to listOf("browse", "operations"),
        "connection-issues" to listOf("connect", "account"),
        "faq" to listOf("offline", "backup", "connection-issues"),
        "dashboard" to listOf("connect", "operations", "analytics"),
        "upload-manage" to listOf("browse", "operations", "rules"),
        "scan" to listOf("offline", "movies", "compare"),
        "movies" to listOf("scan", "browse", "favorites"),
        "analytics" to listOf("dashboard", "duplicates", "scan"),
        "compare" to listOf("accounts", "scan", "upload-manage"),
        "favorites" to listOf("browse", "movies", "settings"),
        "settings" to listOf("intro", "dashboard", "favorites")
    )

    private val topicIcons = mapOf(
        "intro" to "ℹ️",
        "account" to "👤",
        "connect" to "🔌",
        "browse" to "📁",
        "download" to "⬇️",
        "operations" to "⚙️",
        "duplicates" to "🧩",
        "offline" to "📚",
        "backup" to "🛡️",
        "restore" to "↩️",
        "accounts" to "👥",
        "rules" to "📋",
        "connection-issues" to "🌐",
        "faq" to "❓",
        "dashboard" to "🏠",
        "upload-manage" to "🗂️",
        "scan" to "🔎",
        "movies" to "🎬",
        "analytics" to "📊",
        "compare" to "⚖️",
        "favorites" to "⭐",
        "settings" to "🎛️"
    )

    fun related(guide: HelpGuide): List<HelpGuide> =
        relatedTopicIds[guide.id].orEmpty().mapNotNull(guidesById::get)

    fun icon(guide: HelpGuide): String = topicIcons[guide.id] ?: "📘"

}
