package com.samavod.vod

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en")
class SideDrawerDirectionTest {
    private val context: Context = RuntimeEnvironment.getApplication()

    @After
    fun tearDown() {
        context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun arabicAppPreferenceSetsPopupScrollAndContentRtlWhenDeviceResourcesAreLtr() {
        LanguageManager.set(context, "ar")
        assertEquals(View.LAYOUT_DIRECTION_LTR, context.resources.configuration.layoutDirection)

        val scroll = drawerView()
        assertEquals(View.LAYOUT_DIRECTION_RTL, scroll.layoutDirection)
        val content = scroll.getChildAt(0) as LinearLayout
        assertEquals(View.LAYOUT_DIRECTION_RTL, content.layoutDirection)
    }

    @Test
    fun englishAppPreferenceKeepsPopupScrollAndContentLtr() {
        LanguageManager.set(context, "en")
        assertEquals(View.LAYOUT_DIRECTION_LTR, context.resources.configuration.layoutDirection)

        val scroll = drawerView()
        assertEquals(View.LAYOUT_DIRECTION_LTR, scroll.layoutDirection)
        val content = scroll.getChildAt(0) as LinearLayout
        assertEquals(View.LAYOUT_DIRECTION_LTR, content.layoutDirection)
    }

    private fun drawerView(): ScrollView =
        SideDrawer(context, Sections.HOME, { 0 }, {}, {}).view() as ScrollView
}
