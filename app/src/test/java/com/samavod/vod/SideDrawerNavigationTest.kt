package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SideDrawerNavigationTest {
    @Test
    fun everyDrawerDestinationAppearsExactlyOnceInANavigableGroup() {
        val sections = SideDrawerNavigation.groups(arabic = false).flatMap { it.sections }
        assertEquals(Sections.drawerItems.toSet(), sections.toSet())
        assertEquals(sections.size, sections.toSet().size)
        assertTrue(sections.all { it in Sections.values() })
    }

    @Test
    fun groupHeadingsAreLocalizedWithoutChangingDestinations() {
        val english = SideDrawerNavigation.groups(arabic = false)
        val arabic = SideDrawerNavigation.groups(arabic = true)

        assertEquals(english.map { it.sections }, arabic.map { it.sections })
        assertNotEquals(english.map { it.title }, arabic.map { it.title })
        assertEquals(6, english.size)
    }
}
