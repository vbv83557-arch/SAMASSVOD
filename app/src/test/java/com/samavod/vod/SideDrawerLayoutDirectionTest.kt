package com.samavod.vod

import android.content.pm.ApplicationInfo
import android.view.View
import android.widget.ScrollView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en")
class SideDrawerLayoutDirectionTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test
    fun arabicAppPreferenceForcesDrawerRtlWhenResourcesRemainLtr() {
        context.applicationInfo.flags = context.applicationInfo.flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        LanguageManager.set(context, "ar")

        assertTrue(LanguageManager.rtl(context))
        assertEquals(View.LAYOUT_DIRECTION_LTR, context.resources.configuration.layoutDirection)

        val scroll = createDrawer()
        val content = scroll.getChildAt(0)

        assertEquals("appLanguage=${LanguageManager.current(context)} rtl=${LanguageManager.rtl(context)} resources=${context.resources.configuration.layoutDirection} actualScroll=${scroll.layoutDirection}", View.LAYOUT_DIRECTION_RTL, scroll.layoutDirection)
        assertEquals(View.LAYOUT_DIRECTION_RTL, content.layoutDirection)
    }

    @Test
    fun englishAppPreferenceKeepsDrawerLtr() {
        LanguageManager.set(context, "en")

        assertEquals(View.LAYOUT_DIRECTION_LTR, context.resources.configuration.layoutDirection)

        val scroll = createDrawer()
        val content = scroll.getChildAt(0)

        assertEquals(View.LAYOUT_DIRECTION_LTR, scroll.layoutDirection)
        assertEquals(View.LAYOUT_DIRECTION_LTR, content.layoutDirection)
    }

    private fun createDrawer(): ScrollView =
        SideDrawer(
            context = context,
            active = Sections.HOME,
            counts = { 0 },
            close = {},
            navigate = {}
        ).view() as ScrollView
}
