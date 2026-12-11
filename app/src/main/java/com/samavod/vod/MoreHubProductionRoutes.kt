package com.samavod.vod

/**
 * Production-owned route contract for the More hub.
 *
 * The catalog deliberately contains only sections that have a real renderer in
 * MainActivity. It does not create navigation or placeholder destinations; the
 * host remains responsible for invoking the selected section.
 */
internal data class MoreHubProductionRoute(
    val id: String,
    val section: Sections,
    val category: MoreHubProductionCategory,
    val titleEnglish: String,
    val titleArabic: String,
    val descriptionEnglish: String,
    val descriptionArabic: String
)

internal enum class MoreHubProductionCategory {
    FILE_TOOLS, SCAN_TOOLS, ORGANIZATION, BACKUP, ANALYTICS, ACCOUNTS, HELP, SETTINGS
}

internal object MoreHubProductionRoutes {
    fun available(): List<MoreHubProductionRoute> = listOf(
        route("file-manager", Sections.FILE_MANAGER, MoreHubProductionCategory.FILE_TOOLS, "File manager", "مدير الملفات", "Browse and manage remote files", "تصفح الملفات البعيدة وإدارتها"),
        route("operations", Sections.OPERATIONS, MoreHubProductionCategory.FILE_TOOLS, "Operations", "العمليات", "Track active and completed operations", "تابع العمليات الجارية والمكتملة"),
        route("duplicates", Sections.DUPLICATES, MoreHubProductionCategory.FILE_TOOLS, "Duplicate finder", "اكتشاف التكرار", "Review duplicate candidates safely", "راجع الملفات المتشابهة بأمان"),
        route("scan", Sections.SCAN, MoreHubProductionCategory.SCAN_TOOLS, "Scan", "الفحص", "Scan supported local or remote sources", "افحص المصادر المحلية أو البعيدة المدعومة"),
        route("offline-index", Sections.OFFLINE_INDEX, MoreHubProductionCategory.SCAN_TOOLS, "Offline index", "الفهرس دون اتصال", "Search indexed metadata offline", "ابحث في البيانات المفهرسة دون اتصال"),
        route("movies", Sections.MOVIES, MoreHubProductionCategory.ORGANIZATION, "Movies", "الأفلام", "Browse detected movie files", "تصفح ملفات الأفلام المكتشفة"),
        route("series", Sections.SERIES, MoreHubProductionCategory.ORGANIZATION, "Series", "المسلسلات", "Browse detected series files", "تصفح ملفات المسلسلات المكتشفة"),
        route("analytics", Sections.ANALYTICS, MoreHubProductionCategory.ANALYTICS, "Analytics", "التحليلات", "Review available library metrics", "راجع مؤشرات المكتبة المتاحة"),
        route("accounts", Sections.SOURCES, MoreHubProductionCategory.ACCOUNTS, "Accounts", "الحسابات", "Connect and manage accounts", "اتصل بالحسابات وأدرها"),
        route("favorites", Sections.FAVORITES, MoreHubProductionCategory.FILE_TOOLS, "Favorites", "المفضلة", "Open saved favorites", "افتح العناصر المحفوظة كمفضلة"),
        route("recent", Sections.RECENT, MoreHubProductionCategory.FILE_TOOLS, "Recent", "الأخيرة", "Open recently used files", "افتح الملفات المستخدمة مؤخراً"),
        route("logs", Sections.LOGS, MoreHubProductionCategory.SETTINGS, "Logs", "السجلات", "Review application logs", "راجع سجلات التطبيق"),
        route("help", Sections.HELP, MoreHubProductionCategory.HELP, "Help", "المساعدة", "Open the help center", "افتح مركز المساعدة"),
        route("settings", Sections.SETTINGS, MoreHubProductionCategory.SETTINGS, "Settings", "الإعدادات", "Configure supported preferences", "اضبط التفضيلات المدعومة")
    )

    fun byId(id: String): MoreHubProductionRoute? = available().firstOrNull { it.id == id }

    private fun route(
        id: String,
        section: Sections,
        category: MoreHubProductionCategory,
        titleEnglish: String,
        titleArabic: String,
        descriptionEnglish: String,
        descriptionArabic: String
    ) = MoreHubProductionRoute(id, section, category, titleEnglish, titleArabic, descriptionEnglish, descriptionArabic)
}
