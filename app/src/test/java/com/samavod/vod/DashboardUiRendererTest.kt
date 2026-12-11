package com.samavod.vod

import android.view.View
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = SamavodApp::class, manifest = Config.NONE, packageName = "com.samavod.vod")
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
        onNavigate: (DashboardUiDestination) -> Unit = {},
        onRefresh: (DashboardUiRefreshDecision) -> Unit = {}
    ): android.widget.LinearLayout {
        val model = DashboardUiPresentation.present(fixture(connection, dataState), if (rtl) {
            DashboardUiLanguage.ARABIC
        } else DashboardUiLanguage.ENGLISH)
        return DashboardUiRenderer.render(
            RuntimeEnvironment.getApplication(), model, rtl, onNavigate, onRefresh
        )
    }

    @Test
    fun rendererShowsDashboardContentAndRoutesStatusAndMetricCards() {
        val destinations = mutableListOf<DashboardUiDestination>()
        val root = render(onNavigate = { destinations += it })

        val labels = allText(root)
        assertTrue(labels.contains("Dashboard"))
        assertTrue(labels.contains("CONNECTED"))
        assertTrue(labels.contains("Dashboard data loaded"))
        assertTrue(labels.contains("Indexed files"))
        assertTrue(labels.contains("Running operations: 1"))
        assertNotNull(findByTag(root, DashboardUiRenderer.REFRESH_TAG))

        assertTrue(findByTag(root, DashboardUiRenderer.ACCOUNT_SUMMARY_TAG)!!.performClick())
        assertTrue(findByTag(root, DashboardUiMetricId.INDEXED_FILES)!!.performClick())
        assertEquals(
            listOf(DashboardUiDestination.SOURCES, DashboardUiDestination.FILE_MANAGER),
            destinations
        )
    }

    @Test
    fun rendererDispatchesShortcutAndOperationsNavigation() {
        val destinations = mutableListOf<DashboardUiDestination>()
        val root = render(onNavigate = { destinations += it })

        assertTrue(findByTag(root, DashboardUiDestination.COMPARE)!!.performClick())
        assertTrue(findByTag(root, DashboardUiRenderer.OPERATIONS_SUMMARY_TAG)!!.performClick())
        assertEquals(
            listOf(DashboardUiDestination.COMPARE, DashboardUiDestination.OPERATIONS),
            destinations
        )
    }

    @Test
    fun refreshButtonIsDisabledWhileConnectingAndDispatchesDecisionOtherwise() {
        val connectingRoot = render(connection = DashboardUiConnection.CONNECTING)
        assertFalse(findByTag(connectingRoot, DashboardUiRenderer.REFRESH_TAG)!!.isEnabled)

        var refreshDecision: DashboardUiRefreshDecision? = null
        val readyRoot = render(onRefresh = { refreshDecision = it })
        assertTrue(findByTag(readyRoot, DashboardUiRenderer.REFRESH_TAG)!!.performClick())
        assertEquals(DashboardUiRefreshDecision.ConnectAccount(11L), refreshDecision)
    }

    @Test
    fun rendererAppliesRtlDirectionAndLocalizedLabels() {
        val root = render(rtl = true)

        assertEquals(View.LAYOUT_DIRECTION_RTL, root.layoutDirection)
        val labels = allText(root)
        assertTrue(labels.contains("لوحة التحكم"))
        assertTrue(labels.contains("متصل"))
        assertTrue(labels.contains("تم تحميل بيانات اللوحة"))
        assertTrue(labels.contains("الملفات المفهرسة"))
    }

    @Test
    fun rendererDisplaysEachExplicitDataState() {
        val expected = mapOf(
            DashboardUiDataState.Loading to "Loading dashboard data",
            DashboardUiDataState.Success to "Dashboard data loaded",
            DashboardUiDataState.Empty to "No dashboard data",
            DashboardUiDataState.Error to "Dashboard data unavailable",
            DashboardUiDataState.PartialData to "Some dashboard data is unavailable"
        )
        expected.forEach { (state, label) ->
            assertTrue(label, allText(render(dataState = state)).contains(label))
        }
    }
}
