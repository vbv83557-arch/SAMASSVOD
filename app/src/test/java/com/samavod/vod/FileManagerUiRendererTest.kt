package com.samavod.vod

import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.view.inputmethod.EditorInfo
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
@Config(sdk = [35], application = SamavodApp::class)
class FileManagerUiRendererTest {
    private val file = RemoteEntry("movie.mp4", "/Movies/movie.mp4", false, 2048L, "2026-12-01")
    private val folder = RemoteEntry("Movies", "/Movies", true, 0L, "")

    private fun model(
        entries: List<RemoteEntry> = listOf(file),
        status: FileManagerUiStatus = FileManagerUiStatus.CONTENT,
        selectedPaths: Set<String> = emptySet(),
        supportedActions: Set<FileManagerAction> = emptySet(),
        writable: Boolean = true,
        clipboardCount: Int = 0,
        hasMore: Boolean = false
    ) = FileManagerUiPresentation.present(
        FileManagerUiFixture(
            status = status,
            entries = entries,
            totalCount = entries.size,
            writable = writable,
            selectedPaths = selectedPaths,
            clipboardCount = clipboardCount,
            hasMore = hasMore,
            supportedActions = supportedActions
        ),
        arabic = false
    )

    private fun findByTag(root: View, tag: Any): View? {
        if (root.tag == tag) return root
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) {
                findByTag(root.getChildAt(index), tag)?.let { return it }
            }
        }
        return null
    }

    private fun allText(root: View): List<String> {
        val result = mutableListOf<String>()
        if (root is TextView) result += root.text.toString()
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) result += allText(root.getChildAt(index))
        }
        return result
    }

    @Test
    fun rendererShowsSearchSortSummaryAndFileRows() {
        val root = FileManagerUiRenderer.render(
            RuntimeEnvironment.getApplication(),
            model(entries = listOf(folder, file)),
            rtl = false,
            onSearchChanged = {},
            onSortChanged = { _, _ -> },
            onToggleSelection = { _, _ -> },
            onSelectionAction = {},
            onItemAction = { _, _ -> },
            onEntryClick = {}
        )

        assertEquals(View.LAYOUT_DIRECTION_LTR, root.layoutDirection)
        val labels = allText(root)
        assertTrue(labels.contains("File manager"))
        assertTrue(labels.contains("Name"))
        assertTrue(labels.contains("movie.mp4"))
        assertTrue(labels.contains("Movies"))
        assertTrue(labels.contains("Items: 2"))
        assertNotNull(findByTag(root, FileManagerUiRenderer.SEARCH_TAG))
        assertNotNull(findByTag(root, FileManagerUiRenderer.itemTag(file.path)))
    }

    @Test
    fun searchAndSortControlsDispatchTheirCallbacks() {
        var query: String? = null
        var sort: FileManagerSort? = null
        var descending: Boolean? = null
        val root = FileManagerUiRenderer.render(
            RuntimeEnvironment.getApplication(),
            model(),
            rtl = false,
            onSearchChanged = { query = it },
            onSortChanged = { selected, direction -> sort = selected; descending = direction },
            onToggleSelection = { _, _ -> },
            onSelectionAction = {},
            onItemAction = { _, _ -> },
            onEntryClick = {}
        )

        val search = findByTag(root, FileManagerUiRenderer.SEARCH_TAG) as EditText
        assertEquals(EditorInfo.IME_ACTION_SEARCH, search.imeOptions)
        assertEquals(search.hint.toString(), search.contentDescription.toString())
        search.setText("type:video")
        assertEquals("type:video", query)

        assertTrue(findByTag(root, FileManagerUiRenderer.sortTag(FileManagerSort.SIZE))!!.performClick())
        assertEquals(FileManagerSort.SIZE, sort)
        assertEquals(false, descending)

        assertTrue(findByTag(root, FileManagerUiRenderer.SORT_DIRECTION_TAG)!!.performClick())
        assertEquals(FileManagerSort.NAME, sort)
        assertEquals(true, descending)
    }

    @Test
    fun selectionCheckboxAndToolbarDispatchOnlyPresentedActions() {
        val actions = setOf(
            FileManagerAction.COPY, FileManagerAction.DETAILS,
            FileManagerAction.DELETE, FileManagerAction.CLEAR_SELECTION
        )
        var toggledPath: String? = null
        var toggledChecked: Boolean? = null
        val root = FileManagerUiRenderer.render(
            RuntimeEnvironment.getApplication(),
            model(selectedPaths = setOf(file.path), supportedActions = actions, writable = false),
            rtl = false,
            onSearchChanged = {},
            onSortChanged = { _, _ -> },
            onToggleSelection = { path, checked ->
                toggledPath = path
                toggledChecked = checked
            },
            onSelectionAction = { assertEquals(FileManagerAction.COPY, it) },
            onItemAction = { _, _ -> },
            onEntryClick = {}
        )

        val checkbox = findByTag(root, FileManagerUiRenderer.selectionTag(file.path)) as CheckBox
        assertTrue(checkbox.isChecked)
        checkbox.performClick()
        assertEquals(file.path, toggledPath)
        assertEquals(false, toggledChecked)
        assertFalse(checkbox.isChecked)
        assertNotNull(findByTag(root, FileManagerUiRenderer.selectionActionTag(FileManagerAction.COPY)))
        assertNotNull(findByTag(root, FileManagerUiRenderer.selectionActionTag(FileManagerAction.DETAILS)))
        assertNotNull(findByTag(root, FileManagerUiRenderer.selectionActionTag(FileManagerAction.CLEAR_SELECTION)))
        // Button labels name their object, not a bare verb/noun.
        assertTrue(allText(root).contains("Show details"))
        assertTrue(allText(root).contains("Clear selection"))
        assertTrue(findByTag(root, FileManagerUiRenderer.selectionActionTag(FileManagerAction.COPY))!!.performClick())
        assertEquals(null, findByTag(root, FileManagerUiRenderer.selectionActionTag(FileManagerAction.DELETE)))
    }

    @Test
    fun itemActionsDispatchAndUnsupportedFileFolderActionsAreNotRendered() {
        val supported = setOf(
            FileManagerAction.OPEN_FOLDER,
            FileManagerAction.DOWNLOAD,
            FileManagerAction.PLAY_OR_OPEN,
            FileManagerAction.COPY_PATH
        )
        val dispatched = mutableListOf<Pair<String, FileManagerAction>>()
        val root = FileManagerUiRenderer.render(
            RuntimeEnvironment.getApplication(),
            model(entries = listOf(file, folder), supportedActions = supported),
            rtl = false,
            onSearchChanged = {},
            onSortChanged = { _, _ -> },
            onToggleSelection = { _, _ -> },
            onSelectionAction = {},
            onItemAction = { entry, action -> dispatched += entry.path to action },
            onEntryClick = {}
        )

        val download = findByTag(root, FileManagerUiRenderer.itemActionTag(file.path, FileManagerAction.DOWNLOAD))
        val openFolder = findByTag(root, FileManagerUiRenderer.itemActionTag(folder.path, FileManagerAction.OPEN_FOLDER))
        assertNotNull(download)
        assertNotNull(openFolder)
        assertEquals("Open folder", (openFolder as TextView).text.toString())
        // Repeated per-entry actions name their entry for screen readers.
        assertEquals("Download «movie.mp4»", download!!.contentDescription)
        assertEquals("Open folder «Movies»", openFolder!!.contentDescription)
        assertEquals(
            View.ACCESSIBILITY_LIVE_REGION_POLITE,
            findByTag(root, FileManagerUiRenderer.SUMMARY_TAG)!!.accessibilityLiveRegion
        )
        assertEquals(null, findByTag(root, FileManagerUiRenderer.itemActionTag(folder.path, FileManagerAction.DOWNLOAD)))
        assertTrue(download!!.performClick())
        assertTrue(openFolder!!.performClick())
        assertEquals(
            listOf(file.path to FileManagerAction.DOWNLOAD, folder.path to FileManagerAction.OPEN_FOLDER),
            dispatched
        )
    }

    @Test
    fun loadingAndArabicRtlStatesRenderProgressAndLocalizedStatus() {
        val root = FileManagerUiRenderer.render(
            RuntimeEnvironment.getApplication(),
            FileManagerUiPresentation.present(
                FileManagerUiFixture(status = FileManagerUiStatus.LOADING),
                arabic = true
            ),
            rtl = true,
            onSearchChanged = {},
            onSortChanged = { _, _ -> },
            onToggleSelection = { _, _ -> },
            onSelectionAction = {},
            onItemAction = { _, _ -> },
            onEntryClick = {}
        )

        assertEquals(View.LAYOUT_DIRECTION_RTL, root.layoutDirection)
        assertNotNull(findByTag(root, FileManagerUiRenderer.PROGRESS_TAG) as ProgressBar)
        assertTrue(allText(root).contains("جارٍ تحميل الملفات…"))
        assertTrue(allText(root).contains("مدير الملفات"))
        assertEquals(null, findByTag(root, FileManagerUiRenderer.itemTag(file.path)))
    }

    @Test
    fun refreshButtonIsShownOnlyWhenHostSupportsIt() {
        var refreshed = false
        val root = FileManagerUiRenderer.render(
            RuntimeEnvironment.getApplication(),
            model(supportedActions = setOf(FileManagerAction.REFRESH)),
            rtl = false,
            onSearchChanged = {},
            onSortChanged = { _, _ -> },
            onToggleSelection = { _, _ -> },
            onSelectionAction = { refreshed = it == FileManagerAction.REFRESH },
            onItemAction = { _, _ -> },
            onEntryClick = {}
        )

        val refresh = findByTag(root, FileManagerUiRenderer.REFRESH_TAG)
        assertNotNull(refresh)
        assertTrue(refresh!!.performClick())
        assertTrue(refreshed)
    }

    @Test
    fun longPressDelegatesSelectionWithoutNavigating() {
        var selectedPath: String? = null
        var selected: Boolean? = null
        var opened: RemoteEntry? = null
        val root = FileManagerUiRenderer.render(
            RuntimeEnvironment.getApplication(),
            model(),
            rtl = false,
            onSearchChanged = {},
            onSortChanged = { _, _ -> },
            onToggleSelection = { path, checked -> selectedPath = path; selected = checked },
            onSelectionAction = {},
            onItemAction = { _, _ -> },
            onEntryClick = { opened = it }
        )

        val item = findByTag(root, FileManagerUiRenderer.itemTag(file.path))
        assertNotNull(item)
        assertTrue(item!!.performLongClick())
        assertEquals(file.path, selectedPath)
        assertEquals(true, selected)
        assertEquals(null, opened)
    }

    @Test
    fun loadMoreIsOneSeparateHostSupportedControl() {
        var requestedAction: FileManagerAction? = null
        val root = FileManagerUiRenderer.render(
            RuntimeEnvironment.getApplication(),
            model(hasMore = true, supportedActions = setOf(FileManagerAction.LOAD_MORE)),
            rtl = false,
            onSearchChanged = {},
            onSortChanged = { _, _ -> },
            onToggleSelection = { _, _ -> },
            onSelectionAction = { requestedAction = it },
            onItemAction = { _, _ -> },
            onEntryClick = {}
        )

        val loadMore = findByTag(root, FileManagerUiRenderer.LOAD_MORE_TAG)
        assertNotNull(loadMore)
        assertEquals(null, findByTag(root, FileManagerUiRenderer.selectionActionTag(FileManagerAction.LOAD_MORE)))
        assertTrue(loadMore!!.performClick())
        assertEquals(FileManagerAction.LOAD_MORE, requestedAction)
    }

    @Test
    fun entryClickIsDelegatedWithoutPerformingNavigation() {
        var clicked: RemoteEntry? = null
        val root = FileManagerUiRenderer.render(
            RuntimeEnvironment.getApplication(),
            model(),
            rtl = false,
            onSearchChanged = {},
            onSortChanged = { _, _ -> },
            onToggleSelection = { _, _ -> },
            onSelectionAction = {},
            onItemAction = { _, _ -> },
            onEntryClick = { clicked = it }
        )

        assertTrue(findByTag(root, FileManagerUiRenderer.itemTag(file.path))!!.performClick())
        assertEquals(file, clicked)
    }

    @Test
    fun metadataLabelMatchesSizeAndModifiedCombinations() {
        assertEquals("2.0 KB • 2026-12-01", FileManagerUiRenderer.metadataLabel(file, rtl = false))
        assertEquals("2.0 KB", FileManagerUiRenderer.metadataLabel(file.copy(modified = " "), rtl = false))
        assertEquals("2026-12-01", FileManagerUiRenderer.metadataLabel(file.copy(size = -1L), rtl = false))
        assertEquals("", FileManagerUiRenderer.metadataLabel(file.copy(size = -1L, modified = ""), rtl = false))
        assertEquals("0 B", FileManagerUiRenderer.metadataLabel(file.copy(size = 0L, modified = ""), rtl = false))
        assertEquals("Folder", FileManagerUiRenderer.metadataLabel(folder, rtl = false))
        assertEquals("مجلد", FileManagerUiRenderer.metadataLabel(folder, rtl = true))
    }

    @Test
    fun metadataUsesReadableSizeAndShortModifiedDate() {
        val large = RemoteEntry(
            "large.mkv", "/Movies/large.mkv", false,
            1_610_612_736L, "2026-12-01T10:30:45Z"
        )
        val datedFolder = RemoteEntry(
            "Series", "/Series", true, 0L, "2026-11-20T08:15:00+03:00"
        )
        val root = FileManagerUiRenderer.render(
            RuntimeEnvironment.getApplication(),
            model(entries = listOf(large, datedFolder)),
            rtl = false,
            onSearchChanged = {},
            onSortChanged = { _, _ -> },
            onToggleSelection = { _, _ -> },
            onSelectionAction = {},
            onItemAction = { _, _ -> },
            onEntryClick = {}
        )

        val labels = allText(root)
        assertTrue(labels.contains("1.5 GB • 2026-12-01 10:30"))
        assertTrue(labels.contains("Folder • 2026-11-20 08:15"))
        assertFalse(labels.any { it.contains("1610612736 B") || it.contains("T10:30") })
        assertEquals("2.0 KB • 2026-12-01", FileManagerUiRenderer.metadataLabel(file, rtl = false))
        assertEquals("مجلد", FileManagerUiRenderer.metadataLabel(folder, rtl = true))
    }
}
