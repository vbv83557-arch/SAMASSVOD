package com.samavod.vod

internal data class SideDrawerGroup(
    val title: String,
    val sections: List<Sections>
)

internal object SideDrawerNavigation {
    fun groups(arabic: Boolean): List<SideDrawerGroup> = listOf(
        SideDrawerGroup(if (arabic) "الرئيسية" else "Home", listOf(Sections.HOME)),
        SideDrawerGroup(if (arabic) "المكتبة" else "Library", listOf(Sections.FILE_MANAGER, Sections.SOURCES, Sections.FAVORITES, Sections.RECENT)),
        SideDrawerGroup(if (arabic) "أدوات المكتبة" else "Library tools", listOf(Sections.OPERATIONS, Sections.DUPLICATES, Sections.COMPARE, Sections.AUTOMATION, Sections.SERIES)),
        SideDrawerGroup(if (arabic) "التنظيم" else "Organize", listOf(Sections.MOVIES, Sections.ANALYTICS)),
        SideDrawerGroup(if (arabic) "الفهرسة والنسخ الاحتياطي" else "Index & backup", listOf(Sections.SCAN, Sections.OFFLINE_INDEX)),
        SideDrawerGroup(if (arabic) "النظام" else "System", listOf(Sections.LOGS, Sections.SETTINGS, Sections.HELP))
    )
}
