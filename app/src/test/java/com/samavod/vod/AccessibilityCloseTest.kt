package com.samavod.vod

import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Guard: clickable surfaces expose a label and their selected/expanded state. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = SamavodApp::class, manifest = Config.NONE, packageName = "com.samavod.vod")
class AccessibilityCloseTest {
    private fun all(root: View): List<View> =
        listOf(root) + if (root is ViewGroup) {
            (0 until root.childCount).flatMap { all(root.getChildAt(it)) }
        } else emptyList()

    private fun byTag(root: View, tag: Any) = all(root).first { it.tag == tag }

    @Test
    fun fileManagerExposesSelectionSortAndLoadingDescriptions() {
        val context = RuntimeEnvironment.getApplication()
        val file = RemoteEntry("movie.mp4", "/Movies/movie.mp4", false, 2048L, "2026-12-01")
        fun render(status: FileManagerUiStatus, selected: Set<String>) = FileManagerUiRenderer.render(
            context,
            FileManagerUiPresentation.present(
                FileManagerUiFixture(
                    status = status, entries = listOf(file), totalCount = 1,
                    writable = true, selectedPaths = selected, clipboardCount = 0,
                    hasMore = false, supportedActions = emptySet()
                ),
                arabic = false
            ),
            rtl = false, onSearchChanged = {}, onSortChanged = { _, _ -> },
            onToggleSelection = { _, _ -> }, onSelectionAction = {},
            onItemAction = { _, _ -> }, onEntryClick = {}
        )

        val root = render(FileManagerUiStatus.CONTENT, setOf(file.path))
        val checkbox = byTag(root, FileManagerUiRenderer.selectionTag(file.path)) as CheckBox
        assertEquals("Select \"movie.mp4\"", checkbox.contentDescription)
        assertEquals(UiKit.dp(context, 48), checkbox.minWidth)
        assertEquals(UiKit.dp(context, 48), checkbox.minHeight)
        assertEquals("movie.mp4, file",
            byTag(root, FileManagerUiRenderer.itemTag(file.path)).contentDescription)

        val selectedSort = all(root).first {
            it.tag.toString().startsWith("file-manager-sort:") && it.isSelected
        }
        assertTrue(selectedSort.contentDescription.toString().endsWith(", selected"))
        assertEquals(UiKit.dp(context, 48), selectedSort.layoutParams.height)
        val direction = byTag(root, FileManagerUiRenderer.SORT_DIRECTION_TAG)
        assertEquals(UiKit.dp(context, 48), direction.layoutParams.width)
        assertEquals(UiKit.dp(context, 48), direction.layoutParams.height)

        val loading = render(FileManagerUiStatus.LOADING, emptySet())
        assertEquals("Loading",
            byTag(loading, FileManagerUiRenderer.PROGRESS_TAG).contentDescription)
    }

    @Test
    fun dashboardTilesAndDrawerRowsAreLabelledWithState() {
        val context = RuntimeEnvironment.getApplication()
        val model = DashboardUiPresentation.present(
            DashboardUiFixture(
                connection = DashboardUiConnection.CONNECTED, savedAccountCount = 1,
                accountIds = listOf(11L), activeAccountId = 11L, activeAccountName = "Primary",
                dataState = DashboardUiDataState.Success, index = DashboardUiIndex.UP_TO_DATE,
                indexedFileCount = 8, indexedFolderCount = 2, indexedBytes = 2048L,
                duplicateGroupCount = 3,
                operations = DashboardUiOperations(runningCount = 1, waitingCount = 2, pausedCount = 3)
            ),
            DashboardUiLanguage.ENGLISH
        )
        val dashboard = DashboardUiRenderer.render(context, model, rtl = false) {}
        model.metrics.forEach { metric ->
            val tile = byTag(dashboard, metric.id)
            assertTrue(tile.isFocusable)
            assertTrue(tile.contentDescription.toString().startsWith(metric.label + ": "))
        }

        LanguageManager.set(context, "en")
        val drawer = SideDrawer(context, Sections.HOME, { 0 }, {}, {}).view()
        val rows = all(drawer).filter { it.isClickable && it.contentDescription != null }
        assertTrue(rows.isNotEmpty())
        assertTrue(rows.all { it.isFocusable })
        assertTrue(rows.any {
            it.isSelected && it.contentDescription.toString().endsWith(", current section")
        })
        assertTrue(rows.any {
            it.contentDescription.toString().endsWith(", expanded") ||
                it.contentDescription.toString().endsWith(", collapsed")
        })
    }
}
