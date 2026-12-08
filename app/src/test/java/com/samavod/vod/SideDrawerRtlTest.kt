package com.samavod.vod

import android.app.Activity
import android.content.pm.ApplicationInfo
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(org.robolectric.RobolectricTestRunner::class)
@Config(
    sdk = [35],
    application = SamavodApp::class,
    manifest = Config.NONE,
    packageName = "com.samavod.vod"
)
class SideDrawerRtlTest {
    private var controller: org.robolectric.android.controller.ActivityController<Activity>? = null

    @After
    fun cleanup() {
        controller?.let {
            try {
                it.pause().stop().destroy()
            } catch (_: Exception) {
            }
        }
        controller = null
        RuntimeEnvironment.getApplication()
            .getSharedPreferences("samavod_settings", 0)
            .edit()
            .clear()
            .commit()
    }

    private fun launch(language: String): Activity {
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences("samavod_settings", 0)
            .edit()
            .putString("language", language)
            .commit()
        if (language == "ar") {
            // Manifest capability is asserted separately by AI-010; isolate this view test.
            app.applicationInfo.flags = app.applicationInfo.flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        }
        controller = Robolectric.buildActivity(Activity::class.java).setup()
        val activity = controller!!.get()
        shadowOf(android.os.Looper.getMainLooper()).idle()
        return activity
    }

    private fun descendants(root: View): List<View> {
        val result = mutableListOf(root)
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) result += descendants(root.getChildAt(index))
        }
        return result
    }

    private fun assertDrawerDirection(activity: Activity, language: String, expected: Int) {
        val drawer = SideDrawer(
            context = activity,
            active = Sections.HOME,
            counts = { 0 },
            close = {},
            navigate = {}
        ).view()
        shadowOf(android.os.Looper.getMainLooper()).idle()

        assertEquals("ScrollView direction for $language", expected, drawer.layoutDirection)
        val content = (drawer as ViewGroup).getChildAt(0) as LinearLayout
        assertEquals("Drawer content direction for $language", expected, content.layoutDirection)

        val linearLayouts = descendants(drawer).filterIsInstance<LinearLayout>()
        assertTrue("Expected nested drawer layout containers", linearLayouts.size >= 5)
        linearLayouts.forEachIndexed { index, view ->
            assertEquals("Nested drawer LinearLayout[$index] direction for $language",
                expected, view.layoutDirection)
        }

        val labels = descendants(drawer).filterIsInstance<TextView>().map { it.text.toString() }
        if (language == "ar") {
            assertTrue(labels.contains("إدارة مكتبتك السحابية"))
            assertTrue(labels.any { it.endsWith("الرئيسية") })
            assertTrue(labels.any { it.endsWith("المكتبة") })
        } else {
            assertTrue(labels.contains("Your cloud library"))
            assertTrue(labels.any { it.endsWith("Home") })
            assertTrue(labels.any { it.endsWith("Library") })
        }
    }

    @Test
    fun arabicSideDrawerAndAllHorizontalContainersAreRtl() {
        val activity = launch("ar")
        assertTrue("Arabic locale must resolve to RTL", LanguageManager.rtl(activity))
        assertDrawerDirection(activity, "ar", View.LAYOUT_DIRECTION_RTL)
    }

    @Test
    fun englishSideDrawerAndAllHorizontalContainersRemainLtr() {
        val activity = launch("en")
        assertTrue("English locale must resolve to LTR", !LanguageManager.rtl(activity))
        assertDrawerDirection(activity, "en", View.LAYOUT_DIRECTION_LTR)
    }
}
