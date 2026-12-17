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
     * Only destinations the main navigation does not already reach, judged by rendered screen
     * ([SectionScreens]), not by enum name. `Sections.CLEANUP` is deliberately absent: it renders
     * [Screens.DUPLICATES], which SideDrawerNavigation already opens, so a "Cleanup" card here
     * would only rename a drawer destination.
     */
    fun available(): List<MoreHubProductionRoute> = listOf(
        route("search", Sections.SEARCH, MoreHubProductionCategory.FILE_TOOLS, "Search", "البحث", "Search your connected account by name", "ابحث بالاسم في حسابك المتصل"),
        route("library", Sections.LIBRARY, MoreHubProductionCategory.ORGANIZATION, "Library", "مكتبتي", "Browse files from folders you scanned on this device", "تصفح ملفات المجلدات التي فحصتها على هذا الجهاز")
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
