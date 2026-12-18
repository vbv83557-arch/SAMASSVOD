package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15 gap 5 (navigation and state) JVM slice: the drawer destination
 * set and order are a state contract — a silently dropped, duplicated, or
 * reordered destination breaks navigation without any compile error.
 * Touch/Back behaviour itself stays device-only (NOT_RUN).
 */
class SectionsNavigationStateTest {

    @Test
    fun drawerDestinationsKeepTheirExactOrder() {
        assertEquals(
            listOf(
                Sections.HOME,
                Sections.FILE_MANAGER,
                Sections.SCAN,
                Sections.OPERATIONS,
                Sections.DUPLICATES,
                Sections.COMPARE,
                Sections.AUTOMATION,
                Sections.SERIES,
                Sections.MOVIES,
                Sections.ANALYTICS,
                Sections.FAVORITES,
                Sections.RECENT,
                Sections.SOURCES,
                Sections.LOGS,
                Sections.OFFLINE_INDEX,
                Sections.SETTINGS,
                Sections.HELP
            ),
            Sections.drawerItems
        )
        assertEquals(Sections.HOME, Sections.drawerItems.first())
        assertEquals(Sections.HELP, Sections.drawerItems.last())
    }

    @Test
    fun nonDrawerSectionsAreExactlyTheThreeReachedElsewhere() {
        val excluded = Sections.values().toSet() - Sections.drawerItems.toSet()
        assertEquals(
            setOf(Sections.SEARCH, Sections.CLEANUP, Sections.LIBRARY),
            excluded
        )
        assertEquals(
            Sections.values().size,
            Sections.drawerItems.size + excluded.size
        )
        assertEquals(
            Sections.drawerItems.size,
            Sections.drawerItems.toSet().size
        )
    }

    @Test
    fun sectionKeysAreUniqueStableAndIconsPresent() {
        val keys = Sections.values().map { it.key }
        assertEquals(keys.size, keys.toSet().size)
        assertTrue(keys.all { it.matches(Regex("[a-z]+(_[a-z]+)*")) })
        assertTrue(Sections.values().all { it.icon.isNotBlank() })
    }

    @Test
    fun drawerGroupHeadingsKeepOrderInBothLanguages() {
        assertEquals(
            listOf("Home", "Library", "Library tools", "Organize", "Index & backup", "System"),
            SideDrawerNavigation.groups(arabic = false).map { it.title }
        )
        assertEquals(
            listOf("الرئيسية", "المكتبة", "أدوات المكتبة", "التنظيم", "الفهرسة والنسخ الاحتياطي", "النظام"),
            SideDrawerNavigation.groups(arabic = true).map { it.title }
        )
        assertTrue(SideDrawerNavigation.groups(arabic = true).all { it.sections.isNotEmpty() })
        assertTrue(SideDrawerNavigation.groups(arabic = false).all { it.sections.isNotEmpty() })
    }
}
