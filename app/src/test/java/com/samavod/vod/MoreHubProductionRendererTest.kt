package com.samavod.vod

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MoreHubProductionRendererTest {
    private fun activity() = Robolectric.buildActivity(Activity::class.java).setup().get()

    private fun findByTag(root: View, tag: String): View? {
        if (root.tag == tag) return root
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) {
                findByTag(root.getChildAt(index), tag)?.let { return it }
            }
        }
        return null
    }

    private fun taggedViews(root: View, prefix: String): List<View> {
        val found = mutableListOf<View>()
        val tag = root.tag
        if (tag is String && tag.startsWith(prefix)) found.add(root)
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) found.addAll(taggedViews(root.getChildAt(index), prefix))
        }
        return found
    }

    @Test
    fun everyPublishedRouteRendersOneCardThatOpensItsOwnSection() {
        val context = activity()
        val routes = MoreHubProductionRoutes.available()
        val opened = mutableListOf<Sections>()

        val hub = MoreHubProductionRenderer.render(context, routes, false) { opened.add(it) }
        assertNull("Returned hub content must not retain the shared ScrollView parent", hub.parent)

        routes.forEach { route ->
            val card = findByTag(hub, MoreHubProductionRenderer.CARD_TAG_PREFIX + route.id)
                ?: throw AssertionError("Missing card for ${route.id}")
            assertTrue("Production card must expose the shared availability state",
                card.contentDescription.contains("Available"))
            val status = findByTag(hub, "more-hub-feature-status-" + route.id) as? TextView
            assertEquals("Available", status?.text?.toString())
            card.performClick()
        }
        assertEquals(routes.map { it.section }, opened)
        assertEquals(routes.size, taggedViews(hub, MoreHubProductionRenderer.CARD_TAG_PREFIX).size)
    }

    @Test
    fun onlyCategoriesWithRoutesGetAHeading() {
        val context = activity()
        val routes = listOf(MoreHubProductionRoutes.byId("search")!!)

        val hub = MoreHubProductionRenderer.render(context, routes, false) {}

        val headings = taggedViews(hub, MoreHubProductionRenderer.CATEGORY_TAG_PREFIX)
        assertEquals(1, headings.size)
        assertEquals(
            MoreHubProductionRenderer.CATEGORY_TAG_PREFIX + MoreHubProductionCategory.FILE_TOOLS.name,
            headings.single().tag
        )
    }

    @Test
    fun languageAndDirectionReachTheHubAndItsCards() {
        val context = activity()
        val routes = listOf(MoreHubProductionRoutes.byId("library")!!)

        val ltr = MoreHubProductionRenderer.render(context, routes, false) {}
        val rtl = MoreHubProductionRenderer.render(context, routes, true) {}

        assertEquals(View.LAYOUT_DIRECTION_LTR, ltr.layoutDirection)
        assertEquals(View.LAYOUT_DIRECTION_RTL, rtl.layoutDirection)
        val ltrCard = findByTag(ltr, MoreHubProductionRenderer.CARD_TAG_PREFIX + "library")!!
        val rtlCard = findByTag(rtl, MoreHubProductionRenderer.CARD_TAG_PREFIX + "library")!!
        assertTrue(ltrCard.contentDescription.contains("Library"))
        assertTrue(rtlCard.contentDescription.contains("مكتبتي"))
    }
    @Test
    fun headingUsesUserFacingEnglishWithoutDeveloperJargon() {
        val hub = MoreHubProductionRenderer.render(activity(), MoreHubProductionRoutes.available(), false) {}
        val texts = mutableListOf<String>()
        fun collect(view: View) {
            if (view is TextView) texts.add(view.text?.toString().orEmpty())
            if (view is ViewGroup) for (index in 0 until view.childCount) collect(view.getChildAt(index))
        }
        collect(hub)
        assertTrue(texts.contains("More tools"))
        assertTrue(texts.contains("More ways to browse and search your library"))
        assertTrue(texts.none { it.contains("Production") || it.contains("hub") })
    }

    @Test
    fun arabicHeadingMatchesTheEnglishMoreToolsHeading() {
        val hub = MoreHubProductionRenderer.render(
            activity(), MoreHubProductionRoutes.available(), true
        ) {}
        val heading = hub.getChildAt(0) as TextView
        assertEquals("أدوات إضافية", heading.text.toString())
    }

    @Test
    fun emptyProductionRoutesUseTheSharedRendererEmptyState() {
        val hub = MoreHubProductionRenderer.render(activity(), emptyList(), true) {}
        val empty = findByTag(hub, "more-hub-empty") as? TextView
        assertNotNull(empty)
        assertEquals("لا توجد وظائف إضافية متاحة حاليًا", empty?.text?.toString())
    }

}
