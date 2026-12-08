package com.samavod.vod

import android.content.pm.ApplicationInfo
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.PopupWindow
import android.widget.ScrollView
import android.widget.TextView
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
class DashboardMoreUiTest {
    private var controller: org.robolectric.android.controller.ActivityController<MainActivity>? = null
    private lateinit var activity: MainActivity

    @Before
    fun cleanBefore() {
        val app = RuntimeEnvironment.getApplication()
        app.deleteDatabase("samavod.db")
        app.getSharedPreferences("samavod_settings", 0).edit().clear().commit()
    }

    @After
    fun cleanAfter() {
        controller?.let {
            val current = it.get()
            try {
                field(current, "db", required = false)?.let { db ->
                    if (db is ScanDatabase) db.close()
                }
            } catch (_: Exception) {
            }
            try {
                it.pause().stop().destroy()
            } catch (_: Exception) {
            }
        }
        controller = null
        val app = RuntimeEnvironment.getApplication()
        app.deleteDatabase("samavod.db")
        app.getSharedPreferences("samavod_settings", 0).edit().clear().commit()
    }

    private fun launch(language: String = "en") {
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences("samavod_settings", 0).edit()
            .putString("language", language)
            .commit()
        // AI-010 independently verifies the merged manifest flag; enable the same capability in this
        // manifest-free UI fixture while keeping the simulated device resources English/LTR.
        if (language == "ar") {
            app.applicationInfo.flags = app.applicationInfo.flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        }
        controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        activity = controller!!.get()
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun field(target: Any, name: String, required: Boolean = true): Any? {
        var type: Class<*>? = target.javaClass
        while (type != null) {
            try {
                val result = type.getDeclaredField(name)
                result.isAccessible = true
                return result.get(target)
            } catch (_: NoSuchFieldException) {
                type = type.superclass
            }
        }
        if (required) throw AssertionError("Missing field: $name")
        return null
    }

    private fun setField(target: Any, name: String, value: Any?) {
        var type: Class<*>? = target.javaClass
        while (type != null) {
            try {
                val result = type.getDeclaredField(name)
                result.isAccessible = true
                result.set(target, value)
                return
            } catch (_: NoSuchFieldException) {
                type = type.superclass
            }
        }
        throw AssertionError("Missing field: $name")
    }

    private fun invoke(target: Any, name: String) {
        var type: Class<*>? = target.javaClass
        while (type != null) {
            try {
                val method = type.getDeclaredMethod(name)
                method.isAccessible = true
                method.invoke(target)
                shadowOf(Looper.getMainLooper()).idle()
                return
            } catch (_: NoSuchMethodException) {
                type = type.superclass
            }
        }
        throw AssertionError("Missing method: $name")
    }

    private fun views(root: View): List<View> {
        val result = mutableListOf(root)
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) result += views(root.getChildAt(index))
        }
        return result
    }

    private fun texts(root: View): List<String> =
        views(root).filterIsInstance<TextView>().map { it.text?.toString().orEmpty() }

    private fun textView(root: View, predicate: (String) -> Boolean): TextView =
        views(root).filterIsInstance<TextView>().firstOrNull { predicate(it.text?.toString().orEmpty()) }
            ?: throw AssertionError("Text view not found. Available: ${texts(root)}")

    private fun sectionName(): String = field(activity, "section").toString()

    private fun setSection(name: String) {
        val property = activity.javaClass.getDeclaredField("section").apply { isAccessible = true }
        val value = property.type.enumConstants.first { (it as Enum<*>).name == name }
        property.set(activity, value)
        invoke(activity, "renderSection")
    }

    private fun assertDirection(view: View, rtl: Boolean, diagnostic: String = "") {
        val expected = if (rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        assertEquals("Expected layoutDirection=$expected actual=${view.layoutDirection}; $diagnostic",
            expected, view.layoutDirection)
    }

    private fun openMore(): PopupWindow {
        val footer = field(activity, "footer") as ViewGroup
        assertEquals("Footer must expose four primary destinations and More", 5, footer.childCount)
        assertTrue("More footer item must be clickable", footer.getChildAt(4).performClick())
        val popup = field(activity, "popup") as? PopupWindow
        assertNotNull("More must open the real SideDrawer popup", popup)
        assertTrue("More drawer popup must be showing", popup!!.isShowing)
        return popup
    }

    @Test
    fun emptyDashboardShowsTruthfulNoAccountNoScanNoOperationsAndOfflineStates() {
        launch()
        val root = field(activity, "root") as View
        val content = texts(root).joinToString("\n")

        assertTrue(content.contains("Saved accounts: 0"))
        assertTrue(content.contains("No active account"))
        assertTrue(content.contains("Not scanned yet"))
        assertTrue(content.contains("No recent operations"))
        assertTrue(content.contains("No recently opened files."))
        assertTrue(content.contains("OFFLINE"))
        assertTrue(content.contains("Offline from OpenList"))
        assertTrue(content.contains("Indexed files"))
        assertTrue(content.contains("Indexed cloud folders"))
    }

    @Test
    fun dashboardRefreshDoesNotConnectWithoutAnAccountAndIsDisabledWhileConnecting() {
        launch()
        val root = field(activity, "root") as View
        val refresh = textView(root) { it.startsWith("Refresh") }
        assertTrue(refresh.isEnabled)
        refresh.performClick()
        assertEquals("OFFLINE", field(activity, "connectionState").toString())
        assertNull("No OpenList client should be created when there is no account", field(activity, "api"))

        setField(activity, "connectionState", enumValue("CONNECTING"))
        invoke(activity, "renderSection")
        val connectingRefresh = textView(field(activity, "root") as View) { it.startsWith("Refresh") }
        assertFalse("Refresh must not launch a second request while connecting", connectingRefresh.isEnabled)
        assertTrue(texts(field(activity, "root") as View).any { it.contains("Connecting to OpenList") })
        assertNull(field(activity, "api"))
    }

    @Test
    fun dashboardDistinguishesExpiredSessionFromGenericConnectionError() {
        launch()
        setField(activity, "connectionState", enumValue("ERROR"))
        setField(activity, "remoteError", "HTTP 401 Unauthorized")
        invoke(activity, "renderSection")
        assertTrue(texts(field(activity, "root") as View).any { it.contains("SESSION EXPIRED") })
        assertTrue(texts(field(activity, "root") as View).any { it.contains("session expired", ignoreCase = true) })

        setField(activity, "remoteError", "HTTP 500 Server error")
        invoke(activity, "renderSection")
        assertTrue(texts(field(activity, "root") as View).any { it.contains("CONNECTION ERROR") })
        assertTrue(texts(field(activity, "root") as View).any { it.contains("Could not connect to OpenList") })
    }

    @Test
    fun dashboardMetricCardsAndQuickActionsNavigateToTheirRealSections() {
        launch()
        val metricDestinations = listOf(
            "Saved accounts" to "SOURCES",
            "Indexed files" to "FILE_MANAGER",
            "Indexed cloud folders" to "FILE_MANAGER",
            "Indexed file size" to "ANALYTICS",
            "Duplicate groups" to "DUPLICATES",
            "Active operations" to "OPERATIONS"
        )
        metricDestinations.forEach { (label, destination) ->
            setSection("HOME")
            val labelView = textView(field(activity, "root") as View) { it == label }
            assertTrue("Metric card for $label must be clickable", (labelView.parent as View).performClick())
            assertEquals("Metric card $label must navigate to $destination", destination, sectionName())
        }

        val shortcuts = listOf(
            "Browse files" to "FILE_MANAGER",
            "Scan library" to "SCAN",
            "Compare accounts" to "COMPARE",
            "Duplicates" to "DUPLICATES",
            "Backup" to "SCAN",
            "Operations" to "OPERATIONS"
        )
        shortcuts.forEach { (label, destination) ->
            setSection("HOME")
            val button = textView(field(activity, "root") as View) { it.endsWith(label) }
            assertTrue("Shortcut $label must be clickable", button.performClick())
            assertEquals("Shortcut $label must navigate to $destination", destination, sectionName())
        }

        setSection("HOME")
        textView(field(activity, "root") as View) { it == "Open files" }.performClick()
        assertEquals("SOURCES", sectionName())
        setSection("HOME")
        textView(field(activity, "root") as View) { it == "Quick scan" }.performClick()
        assertEquals("SOURCES", sectionName())
    }

    @Test
    fun moreFooterOpensLocalizedDrawerWithEveryDestinationAndSupportsNavigationAndBack() {
        launch()
        val root = field(activity, "root") as View
        val body = field(activity, "body") as View
        val footer = field(activity, "footer") as View
        assertDirection(root, rtl = false)
        assertDirection(body, rtl = false)
        assertDirection(footer, rtl = false)

        var popup = openMore()
        var drawer = popup.contentView
        assertTrue(drawer is ScrollView)
        assertTrue(texts(drawer).contains("Your cloud library"))
        val groupTitles = listOf("Library", "Library tools", "Organize", "Index & backup", "System")
        groupTitles.forEach { title ->
            val toggle = textView(drawer) { it.contains(title) && it.startsWith("⌄") }
            toggle.performClick()
        }

        val drawerTexts = texts(drawer)
        Sections.drawerItems.forEach { section ->
            val expected = "${section.icon}  ${Tr.text(activity, section.key)}"
            assertEquals("Drawer must render destination exactly once: $expected", 1,
                drawerTexts.count { it == expected })
        }
        val settings = textView(drawer) { it.endsWith("Settings") }
        assertTrue(settings.parent.let { (it as View).performClick() })
        assertEquals("SETTINGS", sectionName())
        assertFalse("Selecting a destination must close the drawer", popup.isShowing)

        popup = openMore()
        drawer = popup.contentView
        assertTrue(texts(drawer).contains("Your cloud library"))
        invoke(activity, "handleBack")
        assertFalse("Back must dismiss the drawer before leaving the selected section", popup.isShowing)
        assertEquals("SETTINGS", sectionName())
    }

    @Test
    @Config(sdk = [35], application = SamavodApp::class, manifest = Config.NONE, packageName = "com.samavod.vod", qualifiers = "en")
    fun arabicDashboardFooterAndMoreDrawerUseRtlAndLocalizedNavigationLabels() {
        launch("ar")
        val root = field(activity, "root") as View
        val body = field(activity, "body") as View
        val footer = field(activity, "footer") as View
        fun diagnostics(drawer: View? = null): String {
            val nodes = mutableListOf("root" to root, "body" to body, "footer" to footer)
            if (drawer != null) nodes += "drawer" to drawer
            val directions = nodes.joinToString("; ") { (name, view) ->
                "$name(direction=${view.layoutDirection}, texts=${texts(view)})"
            }
            val config = activity.resources.configuration
            return "language=${LanguageManager.current(activity)} rtl=${LanguageManager.rtl(activity)} " +
                "configDirection=${config.layoutDirection} locale=${config.locales[0]} $directions"
        }

        val deviceResources = RuntimeEnvironment.getApplication().resources
        assertTrue("Device resources must remain English; locale=${deviceResources.configuration.locales[0]}",
            deviceResources.configuration.locales[0].language == "en")
        assertEquals("Device resource configuration must remain LTR",
            View.LAYOUT_DIRECTION_LTR, deviceResources.configuration.layoutDirection)
        assertEquals("Arabic app preference must be committed before Activity attachment; ${diagnostics()}", "ar", LanguageManager.current(activity))
        assertTrue("LanguageManager must resolve Arabic app preference as RTL while device resources stay LTR; ${diagnostics()}", LanguageManager.rtl(activity))
        assertEquals("Activity resources must expose RTL configuration; ${diagnostics()}",
            View.LAYOUT_DIRECTION_RTL, activity.resources.configuration.layoutDirection)
        assertDirection(root, rtl = true, diagnostic = diagnostics())
        assertDirection(body, rtl = true, diagnostic = diagnostics())
        assertDirection(footer, rtl = true, diagnostic = diagnostics())
        val rootTexts = texts(root)
        val footerTexts = texts(footer)
        assertTrue("Arabic Dashboard heading missing; rootTexts=$rootTexts; ${diagnostics()}", rootTexts.contains("لوحة تحكم مكتبتك الرقمية"))
        assertTrue("Arabic More footer label missing; footerTexts=$footerTexts; ${diagnostics()}", footerTexts.contains("المزيد"))

        val popup = openMore()
        shadowOf(Looper.getMainLooper()).idle()
        val drawer = popup.contentView
        val drawerTexts = texts(drawer)
        val snapshot = diagnostics(drawer)
        assertTrue("Arabic drawer subtitle missing; drawerTexts=$drawerTexts; $snapshot", drawerTexts.contains("إدارة مكتبتك السحابية"))
        assertTrue("Arabic Home group missing; drawerTexts=$drawerTexts; $snapshot", drawerTexts.any { it.endsWith("الرئيسية") })
        assertTrue("Arabic Library group missing; drawerTexts=$drawerTexts; $snapshot", drawerTexts.any { it.endsWith("المكتبة") })
        assertDirection(drawer, rtl = true, diagnostic = snapshot)
        invoke(activity, "handleBack")
        assertFalse("Arabic drawer must close on back; popupShowing=${popup.isShowing}; ${diagnostics(drawer)}", popup.isShowing)
    }

    @Test
    @Config(sdk = [35], application = SamavodApp::class, manifest = Config.NONE, qualifiers = "w320dp-h480dp")
    fun compactDashboardAndDrawerKeepFooterAndScrollableNavigationAvailable() {
        launch()
        assertTrue("Test must run with compact screen qualifiers",
            activity.resources.configuration.screenWidthDp <= 360)
        val body = field(activity, "body") as ViewGroup
        assertTrue("Dashboard content must remain hosted in a scroll container",
            (0 until body.childCount).any { body.getChildAt(it) is ScrollView })
        val popup = openMore()
        assertTrue("More drawer must remain scrollable on a compact screen", popup.contentView is ScrollView)
        assertEquals(5, (field(activity, "footer") as ViewGroup).childCount)
    }

    @Test
    fun dashboardShowsPartialSavedDataWithoutClaimingTheServerIsConnected() {
        launch()
        val db = field(activity, "db") as ScanDatabase
        db.put("local-evidence.mp4", "content://samavod/test/local-evidence.mp4", 4096L, "video/mp4", 1L, "")
        setField(activity, "connectionState", enumValue("ERROR"))
        setField(activity, "remoteError", "HTTP 401 Unauthorized")
        invoke(activity, "renderSection")

        val content = texts(field(activity, "root") as View)
        assertTrue(content.any { it.contains("SESSION EXPIRED") })
        assertTrue(content.any { it.contains("Partial data:") })
        assertTrue(content.contains("Indexed files"))
        assertFalse(content.contains("CONNECTED"))
    }

    @Test
    fun dashboardDisplaysRunningOperationAndItsSummaryOpensOperationsCenter() {
        launch()
        val db = field(activity, "db") as ScanDatabase
        val taskId = db.newTask("Download", "/remote/episode.mp4", "/device/episode.mp4", 10)
        db.updateTask(taskId, "Running", 4)
        val storedTask = db.tasks().single()
        assertEquals(10, storedTask.total)
        assertEquals(4, storedTask.completed)
        assertEquals("Running", storedTask.status)
        invoke(activity, "renderSection")

        val root = field(activity, "root") as View
        val content = texts(root)
        assertTrue(content.contains("DOWNLOAD PROGRESS"))
        assertTrue(content.contains("episode.mp4"))
        assertTrue(content.any { it.contains("4/10") })
        assertTrue(content.contains("Download"))

        val title = textView(root) { it == "Download" }
        var clickable: View = title
        while (!clickable.isClickable && clickable.parent is View) {
            clickable = clickable.parent as View
        }
        assertTrue("Running operation summary must be clickable", clickable.performClick())
        assertEquals("OPERATIONS", sectionName())
    }
    private fun enumValue(name: String): Any {
        val enumType = activity.javaClass.getDeclaredField("connectionState").type
        return enumType.enumConstants.first { (it as Enum<*>).name == name }
    }
}
