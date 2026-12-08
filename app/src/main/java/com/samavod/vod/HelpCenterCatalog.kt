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
    const val VERSION = "2026-12-06"

    val guides = listOf(
        HelpGuide(
            "intro", "مقدمة عن SAMAVOD", "About SAMAVOD",
            "إدارة فهارس وملفات مكتبات OpenList من واجهة Android واحدة.",
            "Manage OpenList library indexes and files from one Android interface.",
            "لفهم الفرق بين الفهرس المحلي والملفات الموجودة على الخادم.",
            "To understand the difference between the local index and server files.",
            listOf("أضف حساب OpenList من الحسابات والمصادر.", "اتصل بالخادم لعرض الملفات المتاحة.", "شغّل الفحص لحفظ بيانات وصفية محلياً."),
            listOf("Add an OpenList account from Accounts & Sources.", "Connect to the server to browse available files.", "Run a scan to save metadata locally."),
            "الفهرس يحفظ أسماء ومسارات وبيانات الملفات، ولا ينزّل محتوياتها.",
            "The index stores file names, paths and metadata; it does not download file contents."
        ),
        HelpGuide(
            "account", "إضافة حساب OpenList", "Add an OpenList account",
            "حفظ عنوان الخادم ورمز الدخول لربط التطبيق بحسابك.",
            "Save a server address and access token to connect your account.",
            "عند إعداد خادم جديد أو إضافة حساب آخر.",
            "When setting up a server or adding another account.",
            listOf("افتح الحسابات والمصادر.", "أدخل اسماً واضحاً للحساب وعنوان OpenList.", "أدخل رمز الدخول ثم اضغط اتصال.", "تحقق من ظهور حالة الاتصال."),
            listOf("Open Accounts & Sources.", "Enter a recognizable account name and OpenList URL.", "Enter the access token and connect.", "Check that the connection status is shown."),
            "استخدم عنوان خادمك الفعلي ورمزاً صالحاً.",
            "Use your actual server URL and a valid token.",
            "لا تشارك رمز الدخول ولا تضعه في سجلات أو لقطات شاشة.",
            "Do not share the token or include it in logs or screenshots."
        ),
        HelpGuide(
            "connect", "الاتصال بالخادم", "Connect to the server",
            "التحقق من الاتصال وعرض حالة الحساب والمكتبة.",
            "Verify connectivity and view the account and library status.",
            "عند بدء الاستخدام أو بعد انتهاء الجلسة أو انقطاع الشبكة.",
            "When starting, after a session expires, or after a network interruption.",
            listOf("افتح الحسابات والمصادر وحدد الحساب.", "اضغط اتصال أو إعادة الاتصال.", "إذا فشل الاتصال، تحقق من عنوان الخادم والشبكة وصلاحية الرمز."),
            listOf("Open Accounts & Sources and select the account.", "Tap Connect or Reconnect.", "If it fails, check the server URL, network and token validity."),
            "قد يعرض التطبيق آخر قائمة محفوظة عند انقطاع الاتصال.",
            "The app may show the last saved listing while offline.",
            "البيانات المحفوظة لا تعني أن الخادم متصل حالياً.",
            "Saved data does not mean the server is currently connected."
        ),
        HelpGuide(
            "browse", "تصفح الملفات", "Browse files",
            "استعراض المجلدات والملفات والتنقل بين المسارات.",
            "Browse folders and files and navigate between paths.",
            "للوصول إلى ملف أو مجلد على الحساب المتصل.",
            "To locate a file or folder on the connected account.",
            listOf("افتح مدير الملفات.", "افتح المجلد المطلوب للانتقال داخله.", "استخدم البحث والفرز وحجم الصفحة لتضييق القائمة."),
            listOf("Open File Manager.", "Open a folder to navigate into it.", "Use search, sorting and page size to narrow the listing."),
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
            "اختر مجلداً محلياً تملك صلاحية الكتابة إليه.",
            "Choose a local folder where you have write access."
        ),
        HelpGuide(
            "operations", "إدارة العمليات", "Manage operations",
            "متابعة تقدم عمليات الملفات وحالاتها وإعادة المحاولة عند السماح بذلك.",
            "Track file-operation progress and status, and retry when supported.",
            "عند رفع أو تنزيل أو نسخ أو نقل ملفات.",
            "While uploading, downloading, copying or moving files.",
            listOf("افتح قسم العمليات.", "راجع الحالة والتقدم ورسالة الخطأ إن وجدت.", "أعد محاولة المهمة الفاشلة إذا كان الإجراء متاحاً."),
            listOf("Open Operations.", "Review status, progress and any error message.", "Retry a failed task when the action is available."),
            "تظهر العمليات المنتظرة والجارية والمتوقفة في ملخص العمليات.",
            "Waiting, running and paused tasks appear in the operations summary."
        ),
        HelpGuide(
            "duplicates", "الملفات المكررة", "Duplicate files",
            "مراجعة العناصر المرشحة للتكرار قبل اتخاذ قرار بشأنها.",
            "Review potential duplicate items before deciding what to do.",
            "لتحديد النسخ المتشابهة ومراجعة المساحة المحتملة.",
            "To identify similar copies and review potential storage savings.",
            listOf("افتح المكررات.", "راجع الحساب والمسار والحجم ودرجة التطابق.", "حدد العناصر بعد التأكد من النسخة التي تريد الاحتفاظ بها."),
            listOf("Open Duplicates.", "Review account, path, size and match confidence.", "Select items only after confirming which copy must be kept."),
            "راجع كل مجموعة قبل تنفيذ أي إجراء.",
            "Review every group before taking action.",
            "لا يحذف الفحص الملفات تلقائياً؛ وقد تمنع الحماية حذف آخر نسخة.",
            "Scanning does not automatically delete files; safeguards may prevent deleting the last copy."
        ),
        HelpGuide(
            "offline", "الفهرس دون اتصال", "Offline index",
            "البحث في البيانات الوصفية المحفوظة محلياً عند عدم توفر الشبكة.",
            "Search locally saved metadata when the network is unavailable.",
            "للعثور على أسماء ومسارات سبق فهرستها.",
            "To find names and paths that were indexed previously.",
            listOf("اتصل بالحساب وشغّل فحص المكتبة أولاً.", "افتح الفهرس دون اتصال.", "ابحث بالاسم أو المسار أو الحساب."),
            listOf("Connect to the account and scan the library first.", "Open Offline Index.", "Search by name, path or account."),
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
            listOf("افتح الفحص والنسخ الاحتياطي.", "اختر إنشاء نسخة كاملة.", "احفظ الملف في موقع آمن وتحقق من ظهور سجل النسخة."),
            listOf("Open Scan & Backup.", "Choose Create Full Backup.", "Save the file in a safe location and verify the backup record."),
            "أنشئ نسخة كاملة كأساس قبل استخدام النسخ التزايدي.",
            "Create a full backup baseline before using incremental backups.",
            "النسخة لا تتضمن ملفات الفيديو أو كلمات مرور ورموز الحسابات.",
            "The backup does not include video files or account passwords and tokens."
        ),
        HelpGuide(
            "restore", "استعادة البيانات", "Restore data",
            "استعادة بيانات التطبيق من ملف نسخة احتياطية مدعوم.",
            "Restore supported app data from a backup file.",
            "عند نقل بيانات التطبيق أو استرجاع حالة سابقة.",
            "When moving app data or restoring a previous state.",
            listOf("أنشئ نسخة أمان من الحالة الحالية.", "افتح الفحص والنسخ الاحتياطي واختر استعادة.", "حدد ملف النسخة وانتظر التحقق قبل متابعة الاستعادة.", "راجع البيانات بعد اكتمال العملية."),
            listOf("Create a safety backup of the current state.", "Open Scan & Backup and choose Restore.", "Select the backup file and let validation finish before proceeding.", "Review the data after restoration completes."),
            "استخدم ملف نسخة معروفاً وسليماً.",
            "Use a known, intact backup file.",
            "قد تستبدل الاستعادة مجموعات البيانات المحددة؛ لا تتابع دون نسخة أمان.",
            "Restore may replace selected data groups; do not proceed without a safety backup."
        ),
        HelpGuide(
            "accounts", "إدارة الحسابات", "Manage accounts",
            "عرض الحسابات المحفوظة والتبديل بينها وتحديث بيانات الاتصال.",
            "View saved accounts, switch between them and update connection details.",
            "عند استخدام أكثر من خادم أو تحديث رمز الدخول.",
            "When using multiple servers or updating an access token.",
            listOf("افتح الحسابات والمصادر.", "راجع اسم الحساب وعنوانه وحالة الفهرس.", "اتصل بالحساب المطلوب أو حدّث بياناته من خيارات الحساب."),
            listOf("Open Accounts & Sources.", "Review the account name, URL and index status.", "Connect to the required account or update its details in the account options."),
            "يمكنك الاحتفاظ بأكثر من حساب والتبديل بينها.",
            "You can keep multiple accounts and switch between them.",
            "لا تعرض رموز الدخول أو تشاركها.",
            "Do not reveal or share access tokens."
        ),
        HelpGuide(
            "rules", "قواعد التنظيم", "Organization rules",
            "إعداد قواعد محفوظة لتنظيم العناصر وفق الشروط المتاحة في التطبيق.",
            "Configure saved rules to organize items using conditions supported by the app.",
            "عند تكرار نمط تنظيم الملفات.",
            "When you repeatedly organize files using the same pattern.",
            listOf("افتح قواعد التنظيم.", "راجع الشروط والوجهة المحددة لكل قاعدة.", "استخدم المعاينة قبل تشغيل إجراء جماعي."),
            listOf("Open Organization Rules.", "Review each rule's conditions and destination.", "Use the preview before running a batch action."),
            "ابدأ بمعاينة العناصر المطابقة قبل التنفيذ.",
            "Start by previewing the matching items.",
            "لا تفترض أن كل شروط التاريخ والحجم متاحة؛ استخدم الخيارات الظاهرة فقط.",
            "Do not assume date and size conditions are available; use only the options shown."
        ),
        HelpGuide(
            "connection-issues", "حل مشاكل الاتصال", "Troubleshoot connection",
            "خطوات أولية لتشخيص تعذر الاتصال أو انتهاء الجلسة.",
            "Initial steps for diagnosing connection failures or expired sessions.",
            "عند ظهور تعذر الاتصال أو Unauthorized أو انتهاء الجلسة.",
            "When connection errors, Unauthorized or session-expired messages appear.",
            listOf("تحقق من اتصال الهاتف بالإنترنت.", "راجع عنوان الخادم وإمكانية الوصول إليه.", "تحقق من صلاحية رمز الدخول وأعد الاتصال.", "إذا استمرت المشكلة، راجع رسالة الخطأ وسجل التطبيق دون مشاركة الرمز."),
            listOf("Check the phone's internet connection.", "Verify the server URL is reachable.", "Check the token validity and reconnect.", "If the issue persists, review the error and app log without sharing the token."),
            "قد تشير 401 إلى مشكلة مصادقة، و403 إلى نقص صلاحية.",
            "A 401 may indicate an authentication issue; 403 may indicate insufficient permission.",
            "لا ترسل رمز الدخول أو بيانات حساسة عند طلب الدعم.",
            "Never send an access token or sensitive data when requesting support."
        ),
        HelpGuide(
            "faq", "الأسئلة الشائعة", "Frequently asked questions",
            "إجابات مختصرة عن الفهرس والاتصال والنسخ الاحتياطي.",
            "Quick answers about indexing, connectivity and backups.",
            "عند الحاجة إلى توضيح سلوك شائع في التطبيق.",
            "When you need clarification about common app behavior.",
            listOf("هل يعمل الفهرس دون اتصال؟ نعم، للبيانات الوصفية المحفوظة فقط.", "هل ينزّل الفحص الملفات؟ لا، إنه يفهرس بياناتها.", "هل تحتوي النسخة الاحتياطية على رموز الحسابات؟ لا."),
            listOf("Does the index work offline? Yes, for saved metadata only.", "Does scanning download files? No, it indexes their metadata.", "Do backups contain account tokens? No."),
            "الفهرس المحلي والملفات السحابية شيئان مختلفان.",
            "The local index and cloud files are different things."
        )
    )

    fun search(query: String): List<HelpGuide> {
        val term = query.trim()
        if (term.isEmpty()) return guides
        return guides.filter { guide ->
            guide.searchableText().contains(term, ignoreCase = true)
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
        "faq" to listOf("offline", "backup", "connection-issues")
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
        "faq" to "❓"
    )

    fun related(guide: HelpGuide): List<HelpGuide> {
        val byId = guides.associateBy { it.id }
        return relatedTopicIds[guide.id].orEmpty().mapNotNull(byId::get)
    }

    fun icon(guide: HelpGuide): String = topicIcons[guide.id] ?: "📘"

}
