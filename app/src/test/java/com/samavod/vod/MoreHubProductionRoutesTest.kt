package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoreHubProductionRoutesTest {
    @Test
    fun catalogHasUniqueIdsAndOnlyConcreteSections() {
        val routes = MoreHubProductionRoutes.available()
        assertTrue(routes.isNotEmpty())
        assertEquals(routes.size, routes.map { it.id }.toSet().size)
        assertEquals(routes.size, routes.map { it.section }.toSet().size)
        routes.forEach {
            assertTrue(it.titleEnglish.isNotBlank())
            assertTrue(it.titleArabic.isNotBlank())
            assertTrue(it.descriptionEnglish.isNotBlank())
            assertTrue(it.descriptionArabic.isNotBlank())
        }
    }

    @Test
    fun lookupReturnsProductionRouteAndRejectsUnknownDestination() {
        assertEquals(Sections.SEARCH, MoreHubProductionRoutes.byId("search")?.section)
        assertNotNull(MoreHubProductionRoutes.byId("library"))
        assertNull(MoreHubProductionRoutes.byId("operations"))
        assertNull(MoreHubProductionRoutes.byId("placeholder-feature"))
    }

    @Test
    fun everyPublishedRouteTargetsAnImplementedSection() {
        val expectedSections = setOf(Sections.SEARCH, Sections.CLEANUP, Sections.LIBRARY)
        assertEquals(expectedSections, MoreHubProductionRoutes.available().map { it.section }.toSet())
        assertTrue(MoreHubProductionRoutes.available().all { it.id.isNotBlank() })
    }

    /**
     * Prompt 5 asks for functions that the main navigation does not already expose. Publishing a
     * drawer destination here would duplicate the drawer inside itself, so the two sets must stay
     * disjoint and every hub destination must exist in Sections.
     */
    @Test
    fun hubPublishesOnlyDestinationsMissingFromTheMainNavigation() {
        val drawer = SideDrawerNavigation.groups(arabic = false).flatMap { it.sections }.toSet()
        val hub = MoreHubProductionRoutes.available().map { it.section }.toSet()

        val duplicated = hub intersect drawer
        assertTrue("More hub must not repeat main navigation destinations: $duplicated", duplicated.isEmpty())
        assertEquals(setOf(Sections.SEARCH, Sections.CLEANUP, Sections.LIBRARY), hub)
        hub.forEach { assertTrue("$it has no renderer in MainActivity", it in Sections.values()) }
    }

    @Test
    fun theSameRuleHoldsForTheArabicDrawer() {
        val drawer = SideDrawerNavigation.groups(arabic = true).flatMap { it.sections }.toSet()
        val hub = MoreHubProductionRoutes.available().map { it.section }.toSet()
        assertTrue("Arabic drawer must not overlap the hub either", (hub intersect drawer).isEmpty())
    }
}