package com.samavod.vod

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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

        routes.forEach { route ->
            val card = findByTag(hub, MoreHubProductionRenderer.CARD_TAG_PREFIX + route.id)
            assertNotNull("Missing card for ${route.id}", card)
            card!!.performClick()
        }
        assertEquals(routes.map { it.section }, opened)
        assertEquals(routes.size, taggedViews(hub, MoreHubProductionRenderer.CARD_TAG_PREFIX).size)
    }

    @Test
    fun onlyCategoriesWithRoutesGetAHeading() {
        val context = activity()
        val routes = listOf(MoreHubProductionRoutes.byId("operations")!!)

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
        val routes = listOf(MoreHubProductionRoutes.byId("settings")!!)

        val ltr = MoreHubProductionRenderer.render(context, routes, false) {}
        val rtl = MoreHubProductionRenderer.render(context, routes, true) {}

        assertEquals(View.LAYOUT_DIRECTION_LTR, ltr.layoutDirection)
        assertEquals(View.LAYOUT_DIRECTION_RTL, rtl.layoutDirection)
        val ltrCard = findByTag(ltr, MoreHubProductionRenderer.CARD_TAG_PREFIX + "settings")!!
        val rtlCard = findByTag(rtl, MoreHubProductionRenderer.CARD_TAG_PREFIX + "settings")!!
        assertTrue(ltrCard.contentDescription.contains("Settings"))
        assertTrue(rtlCard.contentDescription.contains("الإعدادات"))
    }
}
