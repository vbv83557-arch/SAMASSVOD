package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HelpCenterNavigationTest {
    private val topicIds = HelpCenterCatalog.guides.map { it.id }.toSet()

    @Test
    fun everyRequiredTopicHasLocalizedContentAndAnIcon() {
        HelpCenterCatalog.guides.forEach { guide ->
            assertFalse(guide.titleAr.isBlank())
            assertFalse(guide.titleEn.isBlank())
            assertFalse(guide.purposeAr.isBlank())
            assertFalse(guide.purposeEn.isBlank())
            assertTrue(guide.stepsAr.isNotEmpty())
            assertTrue(guide.stepsEn.isNotEmpty())
            assertFalse(HelpCenterCatalog.icon(guide).isBlank())
        }
    }

    @Test
    fun everyRelatedTopicLinkTargetsAnExistingDifferentTopic() {
        HelpCenterCatalog.guides.forEach { guide ->
            HelpCenterCatalog.related(guide).forEach { related ->
                assertTrue("Unknown related topic: ${related.id}", related.id in topicIds)
                assertFalse("A topic must not link to itself: ${guide.id}", guide.id == related.id)
            }
        }
    }

    @Test
    fun everyTopicCanBeOpenedAndBackReturnsToThePreviousTopicThenIndex() {
        val navigation = HelpCenterNavigation(topicIds)

        HelpCenterCatalog.guides.forEach { guide ->
            navigation.reset()
            assertTrue("Could not open ${guide.id}", navigation.open(guide.id))
            assertEquals(guide.id, navigation.currentTopicId)
            assertTrue(navigation.back())
            assertFalse(navigation.isShowingTopic)
            assertFalse(navigation.back())
        }
    }

    @Test
    fun relatedTopicNavigationKeepsThePreviousTopicOnTheBackStack() {
        val navigation = HelpCenterNavigation(topicIds)
        val first = HelpCenterCatalog.guides.first()
        val related = HelpCenterCatalog.related(first).first()

        assertTrue(navigation.open(first.id))
        assertTrue(navigation.open(related.id))
        assertEquals(related.id, navigation.currentTopicId)

        assertTrue(navigation.back())
        assertEquals(first.id, navigation.currentTopicId)
        assertTrue(navigation.back())
        assertEquals(null, navigation.currentTopicId)
    }

    @Test
    fun unknownInternalLinkIsRejectedWithoutChangingCurrentTopic() {
        val navigation = HelpCenterNavigation(topicIds)
        val first = HelpCenterCatalog.guides.first()

        assertTrue(navigation.open(first.id))
        assertFalse(navigation.open("missing-topic"))
        assertEquals(first.id, navigation.currentTopicId)
    }

    @Test
    fun dialogBoundsFitCompactPhoneScreens() {
        val bounds = HelpCenterDialogLayout.bounds(
            screenWidthPx = 320,
            screenHeightPx = 568,
            density = 1f
        )

        assertTrue(bounds.widthPx <= 320)
        assertTrue(bounds.heightPx <= 568)
        assertTrue(bounds.widthPx > 0)
        assertTrue(bounds.heightPx > 0)
    }

    @Test
    fun dialogBoundsRemainWithinLargeScreenAndRespectMaximumWidth() {
        val density = 3f
        val bounds = HelpCenterDialogLayout.bounds(
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            density = density
        )

        assertTrue(bounds.widthPx <= 1080)
        assertTrue(bounds.heightPx <= 2400)
        assertTrue(bounds.widthPx <= (720f * density).toInt())
        assertTrue(bounds.heightPx <= (900f * density).toInt())
    }

    @Test
    fun catalogProvidesRelatedTopicsForTheWholeGuideSet() {
        assertNotNull(HelpCenterCatalog.guides.firstOrNull { it.id == "faq" })
        assertTrue(HelpCenterCatalog.guides.all { HelpCenterCatalog.related(it).isNotEmpty() })
    }
}
