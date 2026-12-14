package com.samavod.vod

import android.content.pm.ApplicationInfo
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.PopupWindow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = SamavodApp::class, manifest = Config.NONE, packageName = "com.samavod.vod")
class MoreHubProductionIntegrationTest {
    private var controller: org.robolectric.android.controller.ActivityController<MainActivity>? = null
    private lateinit var activity: MainActivity
    private var originalApplicationFlags = 0

    @Before
    fun launch() {
        val app = RuntimeEnvironment.getApplication()
        originalApplicationFlags = app.applicationInfo.flags
        app.deleteDatabase("samavod.db")
        app.getSharedPreferences("samavod_settings", 0).edit().clear()
            .putString("language", "en").commit()
        controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        activity = controller!!.get()
        shadowOf(Looper.getMainLooper()).idle()
    }

    @After
    fun close() {
        controller?.let {
            try {
                val field = activity.javaClass.getDeclaredField("db").apply { isAccessible = true }
                (field.get(activity) as? ScanDatabase)?.close()
            } finally {
                it.pause().stop().destroy()
            }
        }
        controller = null
        RuntimeEnvironment.getApplication().deleteDatabase("samavod.db")
        RuntimeEnvironment.getApplication().getSharedPreferences("samavod_settings", 0)
            .edit().clear().commit()
        RuntimeEnvironment.getApplication().applicationInfo.flags = originalApplicationFlags
    }

    private fun field(name: String): Any? =
        activity.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(activity)

    private fun findByTag(root: View, tag: String): View? {
        if (root.tag == tag) return root
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) {
                findByTag(root.getChildAt(index), tag)?.let { return it }
            }
        }
        return null
    }

    private fun openMore(): PopupWindow {
        val footer = field("footer") as ViewGroup
        assertEquals(5, footer.childCount)
        assertTrue(footer.getChildAt(4).performClick())
        shadowOf(Looper.getMainLooper()).idle()
        val popup = field("popup") as? PopupWindow
        assertNotNull(popup)
        assertTrue(popup!!.isShowing)
        return popup
    }

    @Test
    fun productionCardsAreMountedInTheRealDrawerAndNavigateToTheirSections() {
        val popup = openMore()
        val drawer = popup.contentView
        assertTrue(drawer is android.widget.ScrollView)

        val search = findByTag(drawer, MoreHubProductionRenderer.CARD_TAG_PREFIX + "search")
        val library = findByTag(drawer, MoreHubProductionRenderer.CARD_TAG_PREFIX + "library")
        assertNotNull("Search production card must be mounted in the real drawer", search)
        assertNotNull("Library production card must be mounted in the real drawer", library)
        assertNull("Cleanup is an alias of the existing Duplicates destination", 
            findByTag(drawer, MoreHubProductionRenderer.CARD_TAG_PREFIX + "cleanup"))

        assertTrue(search!!.performClick())
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("SEARCH", field("section").toString())
        assertFalse("Selecting Search must dismiss the drawer", popup.isShowing)

        val secondPopup = openMore()
        val secondLibrary = findByTag(secondPopup.contentView, MoreHubProductionRenderer.CARD_TAG_PREFIX + "library")
        assertNotNull(secondLibrary)
        assertTrue(secondLibrary!!.performClick())
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("LIBRARY", field("section").toString())
        assertFalse("Selecting Library must dismiss the drawer", secondPopup.isShowing)
    }

    @Test
    fun productionCardsRespectArabicRtlInTheRealDrawer() {
        val app = RuntimeEnvironment.getApplication()
        app.applicationInfo.flags = app.applicationInfo.flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        app.getSharedPreferences("samavod_settings", 0).edit().putString("language", "ar").commit()
        (field("db") as ScanDatabase).close()
        controller!!.pause().stop().destroy()
        controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        activity = controller!!.get()
        shadowOf(Looper.getMainLooper()).idle()

        val popup = openMore()
        val drawer = popup.contentView
        val search = findByTag(drawer, MoreHubProductionRenderer.CARD_TAG_PREFIX + "search")
        assertNotNull(search)
        assertEquals(View.LAYOUT_DIRECTION_RTL, drawer.layoutDirection)
        assertEquals(View.LAYOUT_DIRECTION_RTL, search!!.layoutDirection)
        assertTrue(search.contentDescription.contains("البحث"))
        assertTrue(search.performClick())
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("SEARCH", field("section").toString())
        assertFalse(popup.isShowing)
    }
}
