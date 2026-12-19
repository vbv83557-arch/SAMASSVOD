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
@Config(sdk = [35], application = SamavodApp::class)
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
        var teardownFailure: Throwable? = null
        fun recordFailure(error: Throwable) {
            val previous = teardownFailure
            if (previous == null) {
                teardownFailure = error
            } else {
                previous.addSuppressed(error)
            }
        }

        controller?.let { currentController ->
            try {
                val current = currentController.get()
                field(current, "db", required = false)?.let { db ->
                    if (db is ScanDatabase) db.close()
                }
            } catch (error: Throwable) {
                recordFailure(error)
            }
            try {
                currentController.pause().stop().destroy()
            } catch (error: Throwable) {
                recordFailure(error)
            }
        }
        controller = null

        try {
            val app = RuntimeEnvironment.getApplication()
            app.deleteDatabase("samavod.db")
            app.getSharedPreferences("samavod_settings", 0).edit().clear().commit()
        } catch (error: Throwable) {
            recordFailure(error)
        }

        teardownFailure?.let {
            throw AssertionError("Activity/database teardown failed; see cause and suppressed exceptions", it)
        }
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
        // Item 13: extracted MainActivity sections live as extension functions
        // in MainActivity<Section>.kt files; resolve them reflectively too.
        for (sectionFile in listOf("MainActivityShellHomeKt")) {
            try {
                val method = Class.forName("com.samavod.vod.$sectionFile")
                    .getDeclaredMethod(name, MainActivity::class.java)
                method.isAccessible = true
                method.invoke(null, target)
                shadowOf(Looper.getMainLooper()).idle()
                return
            } catch (_: NoSuchMethodException) {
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
        val closeButton = textView(drawer) { it == "×" }
        assertEquals("Drawer close button must be at least 48dp wide",
            UiKit.dp(activity, 48), closeButton.layoutParams.width)
        assertEquals("Drawer close button must be at least 48dp tall",
            UiKit.dp(activity, 48), closeButton.layoutParams.height)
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
    @Config(sdk = [35], application = SamavodApp::class, qualifiers = "en")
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

    private fun layoutWindowToDisplayBounds() {
        val decor = activity.window.decorView
        val width = activity.resources.displayMetrics.widthPixels
        val height = activity.resources.displayMetrics.heightPixels
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, width, height)
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    @Config(sdk = [35], application = SamavodApp::class, qualifiers = "w320dp-h480dp")
    fun compactDashboardAndDrawerKeepFooterAndScrollableNavigationAvailable() {
        launch()
        assertTrue("Test must run with compact screen qualifiers",
            activity.resources.configuration.screenWidthDp <= 360)
        layoutWindowToDisplayBounds()

        val body = field(activity, "body") as ViewGroup
        val bodyScroll = (0 until body.childCount)
            .mapNotNull { body.getChildAt(it) as? ScrollView }
            .singleOrNull()
        assertNotNull("Dashboard body must contain exactly one ScrollView; children=${body.childCount}", bodyScroll)
        val dashboardScroll = bodyScroll!!
        val dashboardContent = dashboardScroll.getChildAt(0)
        assertTrue("Dashboard ScrollView must be laid out; height=${dashboardScroll.height}",
            dashboardScroll.height > 0)
        assertTrue(
            "Dashboard content must exceed the compact viewport; contentHeight=${dashboardContent.height}, viewport=${dashboardScroll.height}",
            dashboardContent.height > dashboardScroll.height
        )
        assertTrue("Dashboard must expose a downward scroll range", dashboardScroll.canScrollVertically(1))
        dashboardScroll.scrollTo(0, dashboardContent.height)
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Dashboard scroll gesture must move the content; scrollY=${dashboardScroll.scrollY}",
            dashboardScroll.scrollY > 0)
        assertTrue("Dashboard must be able to scroll back toward its start",
            dashboardScroll.canScrollVertically(-1))
        dashboardScroll.scrollTo(0, 0)
        shadowOf(Looper.getMainLooper()).idle()

        val footer = field(activity, "footer") as ViewGroup
        assertEquals("Footer must expose four primary destinations and More", 5, footer.childCount)
        val footerBounds = android.graphics.Rect()
        assertTrue("Footer must remain visible after dashboard scrolling", footer.getGlobalVisibleRect(footerBounds))
        assertTrue("Footer must occupy visible viewport pixels; bounds=\$footerBounds", footerBounds.height() > 0)
        assertTrue("Footer must remain inside the compact display; bounds=\$footerBounds", footerBounds.bottom <= activity.resources.displayMetrics.heightPixels)

        val popup = openMore()
        val drawer = popup.contentView as? ScrollView
        assertNotNull("More must open a ScrollView drawer", drawer)
        val drawerScroll = drawer!!
        val groupTitles = listOf("Library", "Library tools", "Organize", "Index & backup", "System")
        groupTitles.forEach { title ->
            val toggle = textView(drawerScroll) { it.contains(title) && it.startsWith("⌄") }
            assertTrue("Drawer group \$title must expand", toggle.performClick())
        }
        shadowOf(Looper.getMainLooper()).idle()

        val displayWidth = activity.resources.displayMetrics.widthPixels
        val displayHeight = activity.resources.displayMetrics.heightPixels
        val drawerWidth = (displayWidth * 0.84f).toInt()
        drawerScroll.measure(
            View.MeasureSpec.makeMeasureSpec(drawerWidth, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(displayHeight, View.MeasureSpec.EXACTLY)
        )
        drawerScroll.layout(0, 0, drawerWidth, displayHeight)
        val drawerContent = drawerScroll.getChildAt(0)
        assertTrue("Drawer must be laid out on a compact screen; height=${drawerScroll.height}",
            drawerScroll.height > 0)
        assertTrue(
            "Expanded drawer content must exceed the compact viewport; contentHeight=${drawerContent.height}, viewport=${drawerScroll.height}",
            drawerContent.height > drawerScroll.height
        )
        assertTrue("Expanded drawer must expose a downward scroll range", drawerScroll.canScrollVertically(1))
        drawerScroll.scrollTo(0, drawerContent.height)
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Drawer scroll gesture must move content; scrollY=${drawerScroll.scrollY}",
            drawerScroll.scrollY > 0)
        assertTrue("Drawer must be able to scroll back toward its start",
            drawerScroll.canScrollVertically(-1))
        assertTrue("Expanded drawer must still contain the Settings destination",
            texts(drawerScroll).any { it.endsWith("Settings") })

        val footerWhileDrawerOpen = android.graphics.Rect()
        assertTrue("More footer must remain visible while drawer is open",
            footer.getGlobalVisibleRect(footerWhileDrawerOpen))
        assertTrue("More footer must remain inside the compact viewport; bounds=\$footerWhileDrawerOpen",
            footerWhileDrawerOpen.bottom <= displayHeight)
        invoke(activity, "handleBack")
        assertFalse("Back must close the compact-screen drawer", popup.isShowing)
    }

    @Test
    fun dashboardAndMoreRemainConsistentAcrossActivityPauseAndResume() {
        launch()
        val db = field(activity, "db") as ScanDatabase
        db.put("lifecycle-evidence.mp4", "content://samavod/test/lifecycle-evidence.mp4", 2048L, "video/mp4", 1L, "")
        assertEquals("Lifecycle fixture must start with one local item", 1, db.count())

        setField(activity, "connectionState", enumValue("ERROR"))
        setField(activity, "remoteError", "HTTP 500 Server error")
        invoke(activity, "renderSection")
        val operationsShortcut = textView(field(activity, "root") as View) { it.endsWith("Operations") }
        assertTrue("Dashboard Operations shortcut must be clickable", operationsShortcut.performClick())
        assertEquals("OPERATIONS", sectionName())

        val beforePause = activity
        controller!!.pause().resume()
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals("Pause/resume must retain the same Activity instance", beforePause, controller!!.get())
        assertEquals("Pause/resume must preserve the selected section", "OPERATIONS", sectionName())
        assertNotNull("Activity root must remain available after resume", field(activity, "root"))
        assertTrue("Activity root must remain visible after resume", (field(activity, "root") as View).isShown)
        assertEquals("Connection state must not be fabricated during pause/resume",
            "ERROR", field(activity, "connectionState").toString())
        assertEquals("Connection error detail must survive pause/resume",
            "HTTP 500 Server error", field(activity, "remoteError"))
        assertEquals("Pause/resume must not duplicate local database rows", 1, db.count())

        setSection("HOME")
        val dashboardTexts = texts(field(activity, "root") as View)
        assertTrue("Dashboard must still present the connection error after resume",
            dashboardTexts.any { it.contains("CONNECTION ERROR") })
        assertFalse("Dashboard must not claim a connection after resume",
            dashboardTexts.contains("CONNECTED"))

        val popup = openMore()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("More drawer must still render after resume",
            texts(popup.contentView).contains("Your cloud library"))
        invoke(activity, "handleBack")
        assertFalse("Back must close the drawer after resume", popup.isShowing)
        assertEquals("Drawer open/close must not duplicate local database rows", 1, db.count())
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
    @Test
    fun dashboardRestoresSelectedSectionAndLocalIndexAfterActivityRecreation() {
        launch("ar")
        val previousActivity = activity
        val previousDb = field(activity, "db") as ScanDatabase
        previousDb.put(
            "recreation-evidence.mp4",
            "content://samavod/test/recreation-evidence.mp4",
            3072L,
            "video/mp4",
            1L,
            ""
        )
        setSection("OPERATIONS")

        controller = controller!!.recreate()
        activity = controller!!.get()
        shadowOf(Looper.getMainLooper()).idle()
        previousDb.close()

        assertFalse("Activity recreation must create a new Activity instance", previousActivity === activity)
        assertEquals("Selected section must be restored from saved instance state", "OPERATIONS", sectionName())
        assertEquals("Arabic app preference must survive Activity recreation", "ar", LanguageManager.current(activity))
        assertDirection(field(activity, "root") as View, rtl = true)
        assertNull("A dismissed More popup must not be retained by the recreated Activity", field(activity, "popup"))

        val restoredDb = field(activity, "db") as ScanDatabase
        assertEquals("Local index row must survive Activity recreation", 1, restoredDb.count())
        assertEquals(
            "The persisted local item must retain its identity",
            "recreation-evidence.mp4",
            restoredDb.items().single().name
        )

        setSection("HOME")
        val dashboardContent = texts(field(activity, "root") as View)
        assertTrue("Recreated Dashboard must remain localized in Arabic",
            dashboardContent.contains("لوحة تحكم مكتبتك الرقمية"))
        val popup = openMore()
        invoke(activity, "handleBack")
        assertFalse("Fresh More popup must close normally after recreation", popup.isShowing)
    }

    private fun enumValue(name: String): Any {
        val enumType = activity.javaClass.getDeclaredField("connectionState").type
        return enumType.enumConstants.first { (it as Enum<*>).name == name }
    }
}
