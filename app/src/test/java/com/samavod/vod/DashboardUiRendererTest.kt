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
    private fun fixture(connection: DashboardUiConnection = DashboardUiConnection.CONNECTED) =
        DashboardUiFixture(
            connection = connection,
            savedAccountCount = 1,
            accountIds = listOf(11L),
            activeAccountId = 11L,
            activeAccountName = "Primary",
            index = DashboardUiIndex.UP_TO_DATE,
            indexedFileCount = 8,
            indexedFolderCount = 2,
            indexedBytes = 2048L,
            duplicateGroupCount = 1,
            operations = DashboardUiOperations.Active(1)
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

    @Test
    fun rendererShowsDashboardContentAndRoutesStatusAndMetricCards() {
        val context = RuntimeEnvironment.getApplication()
        val model = DashboardUiPresentation.present(fixture(), DashboardUiLanguage.ENGLISH)
        val destinations = mutableListOf<DashboardUiDestination>()
        val root = DashboardUiRenderer.render(
            context, model, rtl = false,
            onNavigate = { destinations += it },
            onRefresh = {}
        )

        val labels = allText(root)
        assertTrue(labels.contains("Dashboard"))
        assertTrue(labels.contains("CONNECTED"))
        assertTrue(labels.contains("Indexed files"))
        assertTrue(labels.contains("Active operations: 1"))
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
        val context = RuntimeEnvironment.getApplication()
        val model = DashboardUiPresentation.present(fixture(), DashboardUiLanguage.ENGLISH)
        val destinations = mutableListOf<DashboardUiDestination>()
        val root = DashboardUiRenderer.render(
            context, model, rtl = false,
            onNavigate = { destinations += it },
            onRefresh = {}
        )

        assertTrue(findByTag(root, DashboardUiDestination.COMPARE)!!.performClick())
        assertTrue(findByTag(root, DashboardUiRenderer.OPERATIONS_SUMMARY_TAG)!!.performClick())
        assertEquals(
            listOf(DashboardUiDestination.COMPARE, DashboardUiDestination.OPERATIONS),
            destinations
        )
    }

    @Test
    fun refreshButtonIsDisabledWhileConnectingAndDispatchesDecisionOtherwise() {
        val context = RuntimeEnvironment.getApplication()
        val connectingModel = DashboardUiPresentation.present(
            fixture(DashboardUiConnection.CONNECTING), DashboardUiLanguage.ENGLISH
        )
        val connectingRoot = DashboardUiRenderer.render(
            context, connectingModel, rtl = false, onNavigate = {}, onRefresh = {}
        )
        assertFalse(findByTag(connectingRoot, DashboardUiRenderer.REFRESH_TAG)!!.isEnabled)

        var refreshDecision: DashboardUiRefreshDecision? = null
        val readyModel = DashboardUiPresentation.present(fixture(), DashboardUiLanguage.ENGLISH)
        val readyRoot = DashboardUiRenderer.render(
            context, readyModel, rtl = false, onNavigate = {},
            onRefresh = { refreshDecision = it }
        )
        assertTrue(findByTag(readyRoot, DashboardUiRenderer.REFRESH_TAG)!!.performClick())
        assertEquals(DashboardUiRefreshDecision.ConnectAccount(11L), refreshDecision)
    }

    @Test
    fun rendererAppliesRtlDirectionAndLocalizedLabels() {
        val context = RuntimeEnvironment.getApplication()
        val model = DashboardUiPresentation.present(fixture(), DashboardUiLanguage.ARABIC)
        val root = DashboardUiRenderer.render(
            context, model, rtl = true, onNavigate = {}, onRefresh = {}
        )

        assertEquals(View.LAYOUT_DIRECTION_RTL, root.layoutDirection)
        val labels = allText(root)
        assertTrue(labels.contains("لوحة التحكم"))
        assertTrue(labels.contains("متصل"))
        assertTrue(labels.contains("الملفات المفهرسة"))
    }
}
