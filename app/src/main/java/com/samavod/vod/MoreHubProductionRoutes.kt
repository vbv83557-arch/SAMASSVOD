package com.samavod.vod

/**
 * Production-owned route contract for the More hub.
 *
 * Prompt 5 defines this hub as the home for real functions that are NOT already in the main
 * drawer navigation, so a card here is always a destination the drawer does not offer. Every
 * section listed below has a real renderer in MainActivity. The host stays responsible for
 * invoking the selected section; this catalog never creates a placeholder.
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
    /**
     * Only destinations that SideDrawerNavigation does not publish. These three have real
     * renderers in MainActivity, so the hub adds reachability instead of repeating the drawer.
     */
    fun available(): List<MoreHubProductionRoute> = listOf(
        route("search", Sections.SEARCH, MoreHubProductionCategory.FILE_TOOLS, "Search", "البحث", "Search the connected library by name", "ابحث في المكتبة المتصلة بالاسم"),
        route("cleanup", Sections.CLEANUP, MoreHubProductionCategory.FILE_TOOLS, "Cleanup", "التنظيف", "Review duplicate candidates and clean up safely", "راجع الملفات المكررة ونظّفها بأمان"),
        route("library", Sections.LIBRARY, MoreHubProductionCategory.ORGANIZATION, "Library", "المكتبة", "Browse every indexed video and file", "تصفح كل الفيديوهات والملفات المفهرسة")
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
