package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoreHubProductionRoutesTest {
    private val hub: Set<Sections> = MoreHubProductionRoutes.available().map { it.section }.toSet()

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
        assertNull("Cleanup renders the drawer's Duplicates screen, so it must not be a card", MoreHubProductionRoutes.byId("cleanup"))
        assertNull(MoreHubProductionRoutes.byId("placeholder-feature"))
    }

    @Test
    fun cardTextsDescribeTheirActualDestinationsInBothLanguages() {
        val search = MoreHubProductionRoutes.byId("search")!!
        assertEquals("Search your connected account by name", search.descriptionEnglish)
        assertEquals("ابحث بالاسم في حسابك المتصل", search.descriptionArabic)

        val library = MoreHubProductionRoutes.byId("library")!!
        assertEquals("مكتبتي", library.titleArabic)
        assertEquals(
            "Browse files from folders you scanned on this device",
            library.descriptionEnglish
        )
        assertEquals(
            "تصفح ملفات المجلدات التي فحصتها على هذا الجهاز",
            library.descriptionArabic
        )
    }

    @Test
    fun everyPublishedRouteTargetsAnImplementedSection() {
        assertEquals(setOf(Sections.SEARCH, Sections.LIBRARY), hub)
        assertTrue(MoreHubProductionRoutes.available().all { it.id.isNotBlank() })
    }

    /**
     * The regression Salem asked for: comparing enum names is not enough, because two different
     * `Sections` entries can render the same screen. This compares rendered screens, so publishing
     * `Sections.CLEANUP` (an alias of `Sections.DUPLICATES`, already in the drawer) fails here.
     */
    @Test
    fun hubPublishesOnlyScreensTheMainNavigationDoesNotReach() {
        listOf(false, true).forEach { arabic ->
            val drawerScreens = SideDrawerNavigation.groups(arabic)
                .flatMap { it.sections }
                .map { SectionScreens.screenOf(it) }
                .toSet()
            val hubScreens = hub.map { SectionScreens.screenOf(it) }.toSet()

            val aliased = hubScreens intersect drawerScreens
            assertTrue(
                "More hub must not republish a screen the drawer already opens (arabic=$arabic): $aliased",
                aliased.isEmpty()
            )
            assertEquals("hub must not publish two cards for one screen", hub.size, hubScreens.size)
        }
    }

    @Test
    fun cleanupIsDocumentedAsAnAliasOfTheDuplicatesScreen() {
        assertEquals(Screens.DUPLICATES, SectionScreens.screenOf(Sections.CLEANUP))
        assertEquals(Screens.DUPLICATES, SectionScreens.screenOf(Sections.DUPLICATES))
        val drawer = SideDrawerNavigation.groups(arabic = false).flatMap { it.sections }.toSet()
        assertTrue("Duplicates is the drawer entry for that screen", Sections.DUPLICATES in drawer)
        assertTrue("Cleanup is not a drawer entry, so only the screen check catches it", Sections.CLEANUP !in drawer)
    }

    @Test
    fun everySectionMapsToExactlyOneScreen() {
        Sections.values().forEach { section ->
            assertNotNull("$section has no screen mapping", SectionScreens.screenOf(section))
        }
        assertEquals(
            "distinct sections that share a screen are the alias case this contract must expose",
            1,
            Sections.values().groupBy { SectionScreens.screenOf(it) }.values.count { it.size > 1 }
        )
    }
}
