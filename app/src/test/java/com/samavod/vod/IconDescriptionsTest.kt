package com.samavod.vod

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

/** Decorative glyph icons must not be announced; labels carry the meaning. */
@RunWith(RobolectricTestRunner::class)
class IconDescriptionsTest {
    private fun descriptions(root: View): List<String> {
        val result = mutableListOf<String>()
        root.contentDescription?.toString()?.let(result::add)
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) result += descriptions(root.getChildAt(index))
        }
        return result
    }

    @Test
    fun logsIconButtonsAnnounceLabelWithoutGlyph() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val root = LogsScreen(activity).view(
            entries = listOf("[API] GET /"),
            selectedFilter = "all",
            query = "",
            onQueryChanged = {},
            onQuerySubmitted = {},
            onFilterSelected = {},
            onCopy = {},
            onShare = {},
            onClear = {}
        )
        val announced = descriptions(root)
        assertTrue(announced.contains(Tr.text(activity, "copy")))
        assertTrue(announced.contains(Tr.text(activity, "clear")))
        assertTrue(announced.none { it.contains('▣') || it.contains('⌫') })
    }

    @Test
    fun drawerRowsAnnounceLabelWithoutSectionIcon() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val root = SideDrawer(
            context = activity,
            active = Sections.HOME,
            counts = { 0 },
            close = {},
            navigate = {}
        ).view()
        val announced = descriptions(root)
        assertTrue(announced.contains("SAMAVOD"))
        assertTrue(announced.any { it.startsWith(Tr.text(activity, Sections.HOME.key)) })
        val icons = Sections.entries.map { it.icon }.toSet()
        assertTrue(announced.none { description -> icons.any { description.contains(it) } })
    }
}
