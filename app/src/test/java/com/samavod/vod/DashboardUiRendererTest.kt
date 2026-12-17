package com.samavod.vod

import android.view.View
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = SamavodApp::class)
class DashboardUiRendererTest {
    private fun fixture(
        connection: DashboardUiConnection = DashboardUiConnection.CONNECTED,
        dataState: DashboardUiDataState = DashboardUiDataState.Success
    ) = DashboardUiFixture(
        connection = connection,
        savedAccountCount = 1,
        accountIds = listOf(11L),
        activeAccountId = 11L,
        activeAccountName = "Primary",
        dataState = dataState,
        index = DashboardUiIndex.UP_TO_DATE,
        indexedFileCount = 8,
        indexedFolderCount = 2,
        indexedBytes = 2048L,
        duplicateGroupCount = 3,
        operations = DashboardUiOperations(runningCount = 1, waitingCount = 2, pausedCount = 3)
    )

    private fun findByTag(root: View, tag: Any): View? {
        if (root.tag == tag) return root
        if (root is android.view.ViewGroup) {
            for (index in 0 until root.childCount) {
                findByTag(root.getChildAt(index), tag)?.let { return it }
            }
        }
        return null
    }

    private fun findAllByTag(root: View, tag: Any): List<View> {
        val result = mutableListOf<View>()
        if (root.tag == tag) result += root
        if (root is android.view.ViewGroup) {
            for (index in 0 until root.childCount) {
                result += findAllByTag(root.getChildAt(index), tag)
            }
        }
        return result
    }

    private fun allText(root: View): List<String> {
        val result = mutableListOf<String>()
        if (root is TextView) result += root.text.toString()
        if (root is android.view.ViewGroup) {
            for (index in 0 until root.childCount) result += allText(root.getChildAt(index))
        }
        return result
    }

    private fun render(
        connection: DashboardUiConnection = DashboardUiConnection.CONNECTED,
        dataState: DashboardUiDataState = DashboardUiDataState.Success,
        rtl: Boolean = false,
        onNavigate: (DashboardUiDestination) -> Unit = {}
    ): android.widget.LinearLayout {
        val model = DashboardUiPresentation.present(fixture(connection, dataState), if (rtl) {
            DashboardUiLanguage.ARABIC
        } else DashboardUiLanguage.ENGLISH)
        return DashboardUiRenderer.render(
            RuntimeEnvironment.getApplication(), model, rtl, onNavigate
        )
    }

    @Test
    fun rendererShowsOnlyMetricsAndShortcutsAndRoutesMetricClicks() {
        val destinations = mutableListOf<DashboardUiDestination>()
        val root = render(onNavigate = { destinations += it })
        val labels = allText(root)

        assertTrue(labels.contains("OVERVIEW"))
        assertTrue(labels.contains("Indexed files"))
        assertTrue(labels.contains("Duplicate groups"))
        assertTrue(labels.contains("QUICK ACTIONS"))
        assertFalse(labels.contains("Dashboard"))
        assertFalse(labels.contains("CONNECTED"))
        assertFalse(labels.contains("Dashboard data loaded"))
        assertFalse(labels.contains("OPERATIONS CENTER"))
        assertNull(findByTag(root, "dashboard-refresh"))
        assertNull(findByTag(root, "dashboard-account-summary"))
        assertNull(findByTag(root, "dashboard-operations-summary"))

        val model = DashboardUiPresentation.present(fixture(), DashboardUiLanguage.ENGLISH)
        model.metrics.forEach { metric ->
            assertTrue(metric.id.name, findByTag(root, metric.id)!!.performClick())
        }
        assertEquals(model.metrics.map { it.destination }, destinations)
    }

    @Test
    fun rendererDispatchesShortcutAndOperationsNavigation() {
        val destinations = mutableListOf<DashboardUiDestination>()
        val root = render(onNavigate = { destinations += it })

        val model = DashboardUiPresentation.present(fixture(), DashboardUiLanguage.ENGLISH)
        val clicked = mutableSetOf<View>()
        model.shortcuts.forEach { shortcut ->
            val button = findAllByTag(root, shortcut.destination).first { it !in clicked }
            clicked += button
            assertTrue(shortcut.label, button.performClick())
        }
        assertEquals(model.shortcuts.map { it.destination }, destinations)
    }

    @Test
    fun rendererDoesNotDuplicateHostOwnedHeaderStatusOrOperationsCards() {
        val root = render()
        val labels = allText(root)
        assertFalse(labels.contains("Dashboard"))
        assertFalse(labels.contains("CONNECTED"))
        assertFalse(labels.contains("Primary"))
        assertFalse(labels.contains("OPERATIONS CENTER"))
        assertFalse(labels.contains("Running operations:"))
        assertNull(findByTag(root, "dashboard-refresh"))
        assertNull(findByTag(root, "dashboard-account-summary"))
        assertNull(findByTag(root, "dashboard-operations-summary"))
    }

    @Test
    fun rendererAppliesRtlDirectionAndLocalizedLabels() {
        val root = render(rtl = true)

        assertEquals(View.LAYOUT_DIRECTION_RTL, root.layoutDirection)
        val labels = allText(root)
        assertFalse(labels.contains("لوحة التحكم"))
        assertFalse(labels.contains("متصل"))
        assertFalse(labels.contains("تم تحميل بيانات اللوحة"))
        assertTrue(labels.contains("الملفات المفهرسة"))
        assertTrue(labels.contains("مجموعات المكررات"))
        assertTrue(labels.any { it.contains("المكررات") })
        assertFalse(labels.contains("التكرارات"))
    }


}
