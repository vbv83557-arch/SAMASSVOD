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
        assertEquals(Sections.OPERATIONS, MoreHubProductionRoutes.byId("operations")?.section)
        assertNotNull(MoreHubProductionRoutes.byId("help"))
        assertNull(MoreHubProductionRoutes.byId("placeholder-feature"))
    }
}
