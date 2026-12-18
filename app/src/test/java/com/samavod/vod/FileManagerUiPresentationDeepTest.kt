package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15, gap 57: deep edges of [FileManagerUiPresentation] beyond the
 * 12 existing tests. The quirks first pinned here were fixed in the
 * gap 57/58 fix task; the tests below pin the corrected behaviour.
 */
class FileManagerUiPresentationDeepTest {
    private val file = RemoteEntry("movie.mp4", "/Movies/movie.mp4", false, 2048L, "2026-12-01")
    private val folder = RemoteEntry("Movies", "/Movies", true, 0L, "")

    private fun fixture(
        status: FileManagerUiStatus = FileManagerUiStatus.CONTENT,
        entries: List<RemoteEntry> = listOf(file),
        totalCount: Int? = entries.size,
        writable: Boolean = true,
        selectedPaths: Set<String> = emptySet(),
        clipboardCount: Int = 0,
        hasMore: Boolean = false,
        searchQuery: String = "",
        sort: FileManagerSort = FileManagerSort.NAME,
        descending: Boolean = false,
        foldersFirst: Boolean = true,
        gridView: Boolean = false,
        supportedActions: Set<FileManagerAction> = emptySet(),
        message: String? = null
    ) = FileManagerUiFixture(
        status = status,
        entries = entries,
        totalCount = totalCount,
        writable = writable,
        selectedPaths = selectedPaths,
        clipboardCount = clipboardCount,
        hasMore = hasMore,
        searchQuery = searchQuery,
        sort = sort,
        descending = descending,
        foldersFirst = foldersFirst,
        gridView = gridView,
        supportedActions = supportedActions,
        message = message
    )

    private fun present(
        fixture: FileManagerUiFixture,
        arabic: Boolean = false
    ) = FileManagerUiPresentation.present(fixture, arabic)

    @Test
    fun storedSortKeysAreTrimmedAndCaseFoldedWithNameFallback() {
        assertEquals(FileManagerSort.NAME, FileManagerSort.fromStored("name"))
        assertEquals(FileManagerSort.DATE, FileManagerSort.fromStored(" DATE "))
        assertEquals(FileManagerSort.SIZE, FileManagerSort.fromStored("Size"))
        assertEquals(FileManagerSort.TYPE, FileManagerSort.fromStored("type"))
        assertEquals(FileManagerSort.NAME, FileManagerSort.fromStored(null))
        assertEquals(FileManagerSort.NAME, FileManagerSort.fromStored(""))
        assertEquals(FileManagerSort.NAME, FileManagerSort.fromStored("modified"))
        assertEquals(
            listOf("name", "date", "size", "type"),
            FileManagerSort.values().map { it.key }
        )
    }

    @Test
    fun titleSearchHintSortAndDirectionLabelsAreExactInBothLanguages() {
        val sortsEn = mapOf(
            FileManagerSort.NAME to "Name",
            FileManagerSort.DATE to "Date",
            FileManagerSort.SIZE to "Size",
            FileManagerSort.TYPE to "Type"
        )
        val sortsAr = mapOf(
            FileManagerSort.NAME to "الاسم",
            FileManagerSort.DATE to "التاريخ",
            FileManagerSort.SIZE to "الحجم",
            FileManagerSort.TYPE to "النوع"
        )
        for ((sort, label) in sortsEn) {
            assertEquals(label, present(fixture(sort = sort)).sortLabel)
        }
        for ((sort, label) in sortsAr) {
            assertEquals(label, present(fixture(sort = sort), arabic = true).sortLabel)
        }
        val en = present(fixture(descending = true))
        assertEquals("File manager", en.title)
        assertEquals("Search files and folders", en.searchHint)
        assertEquals("Descending", en.directionLabel)
        assertEquals("Ascending", present(fixture()).directionLabel)
        val ar = present(fixture(descending = true), arabic = true)
        assertEquals("مدير الملفات", ar.title)
        assertEquals("ابحث في الملفات والمجلدات", ar.searchHint)
        assertEquals("تنازلي", ar.directionLabel)
        assertEquals("تصاعدي", present(fixture(), arabic = true).directionLabel)
    }

    @Test
    fun summaryLabelPluralisesByTotalAndReconcilesInconsistentTotals() {
        assertEquals(
            "Loaded 0 of 1 item",
            present(fixture(entries = emptyList(), totalCount = 1)).summaryLabel
        )
        assertEquals(
            "Loaded 1 of 2 items",
            present(fixture(totalCount = 2)).summaryLabel
        )
        assertEquals(
            "تم تحميل 1 من 2 عنصرًا",
            present(fixture(totalCount = 2), arabic = true).summaryLabel
        )
        assertEquals(
            "عدد العناصر: 1",
            present(fixture(totalCount = 1), arabic = true).summaryLabel
        )
        assertEquals(
            "العناصر المحمّلة: 1",
            present(fixture(totalCount = null), arabic = true).summaryLabel
        )
        // A total smaller than the loaded count (including a negative
        // total) is reconciled up to the loaded ground truth instead
        // of being silently dropped.
        assertEquals(
            "Items: 1",
            present(fixture(totalCount = 0)).summaryLabel
        )
        assertEquals(
            "Items: 1",
            present(fixture(totalCount = -5)).summaryLabel
        )
        assertEquals(
            "عدد العناصر: 1",
            present(fixture(totalCount = 0), arabic = true).summaryLabel
        )
    }

    @Test
    fun customMessageWinsVerbatimAndBlankMessageFallsBack() {
        // Quirk pinned as-is: a non-blank custom message keeps its
        // padding exactly, in every status.
        assertEquals(
            "  custom  ",
            present(fixture(message = "  custom  ")).stateMessage
        )
        assertEquals(
            "custom",
            present(
                fixture(
                    status = FileManagerUiStatus.CONTENT,
                    entries = emptyList(),
                    totalCount = null,
                    message = "custom"
                )
            ).stateMessage
        )
        assertEquals(
            "No entries loaded.",
            present(
                fixture(
                    status = FileManagerUiStatus.CONTENT,
                    entries = emptyList(),
                    totalCount = null,
                    message = "   "
                )
            ).stateMessage
        )
        assertNull(present(fixture()).stateMessage)
        assertEquals(
            "لم يتم تحميل عناصر.",
            present(
                fixture(
                    status = FileManagerUiStatus.CONTENT,
                    entries = emptyList(),
                    totalCount = null
                ),
                arabic = true
            ).stateMessage
        )
    }

    @Test
    fun hiddenEntryStatusesDoNotCountSummaryOrSelection() {
        // EMPTY/ERROR/UNAUTHORIZED/LOADING hide the rows and must not
        // count the supplied entries in the summary or the selection.
        val supported = FileManagerAction.values().toSet()
        for (status in listOf(
            FileManagerUiStatus.EMPTY,
            FileManagerUiStatus.ERROR,
            FileManagerUiStatus.UNAUTHORIZED,
            FileManagerUiStatus.LOADING
        )) {
            val model = present(
                fixture(
                    status = status,
                    entries = listOf(file),
                    totalCount = 1,
                    selectedPaths = setOf(file.path),
                    supportedActions = supported
                )
            )
            assertFalse(status.name, model.showEntries)
            assertTrue(status.name, model.entries.isEmpty())
            assertTrue(status.name, model.entryRows.isEmpty())
            assertTrue(status.name, model.itemActions.isEmpty())
            assertEquals(
                status.name,
                if (status == FileManagerUiStatus.EMPTY) "Items: 0" else "Loaded 0 of 1 item",
                model.summaryLabel
            )
            assertTrue(status.name, model.selectedPaths.isEmpty())
            assertTrue(status.name, model.selectionActions.isEmpty())
            assertEquals(
                status.name,
                status == FileManagerUiStatus.LOADING,
                model.showProgress
            )
        }
    }

    @Test
    fun gridAndListLayoutRowsColumnsAndToggle() {
        val entries = listOf(
            RemoteEntry("a.mp4", "/a.mp4", false, 1L, ""),
            RemoteEntry("b.mp4", "/b.mp4", false, 1L, ""),
            RemoteEntry("c.mp4", "/c.mp4", false, 1L, "")
        )
        val grid = present(fixture(entries = entries, gridView = true))
        assertEquals(FileManagerLayout.GRID, grid.layout)
        assertEquals(2, grid.layoutColumns)
        assertEquals(
            listOf(listOf("a.mp4", "b.mp4"), listOf("c.mp4")),
            grid.entryRows.map { row -> row.map { it.name } }
        )
        assertEquals("☷", grid.layoutToggleLabel)

        val list = present(fixture(entries = entries, gridView = false))
        assertEquals(FileManagerLayout.LIST, list.layout)
        assertEquals(1, list.layoutColumns)
        assertEquals(
            listOf(listOf("a.mp4"), listOf("b.mp4"), listOf("c.mp4")),
            list.entryRows.map { row -> row.map { it.name } }
        )
        assertEquals("▦", list.layoutToggleLabel)
        // The toggle glyph is not localised.
        assertEquals(
            "▦",
            present(fixture(entries = entries), arabic = true).layoutToggleLabel
        )
    }

    @Test
    fun itemActionOrderIsExactForFilesAndFolders() {
        val model = present(
            fixture(
                entries = listOf(file, folder),
                writable = true,
                clipboardCount = 1,
                supportedActions = FileManagerAction.values().toSet()
            )
        )
        assertEquals(
            listOf(
                FileManagerAction.COPY,
                FileManagerAction.CUT,
                FileManagerAction.MOVE_TO_ACCOUNT,
                FileManagerAction.DOWNLOAD,
                FileManagerAction.PLAY_OR_OPEN,
                FileManagerAction.COPY_PATH,
                FileManagerAction.ADD_FAVORITE,
                FileManagerAction.DETAILS,
                FileManagerAction.SHARE_LINK
            ),
            model.itemActions.getValue(file.path)
        )
        assertEquals(
            listOf(
                FileManagerAction.OPEN_FOLDER,
                FileManagerAction.COPY,
                FileManagerAction.CUT,
                FileManagerAction.PASTE,
                FileManagerAction.MOVE_TO_ACCOUNT,
                FileManagerAction.COPY_PATH,
                FileManagerAction.ADD_FAVORITE,
                FileManagerAction.DETAILS
            ),
            model.itemActions.getValue(folder.path)
        )
        // RENAME/DELETE/EXPORT are selection-only: never item actions,
        // even when the host supports them.
        for (actions in model.itemActions.values) {
            assertFalse(FileManagerAction.RENAME in actions)
            assertFalse(FileManagerAction.DELETE in actions)
            assertFalse(FileManagerAction.EXPORT in actions)
        }
    }

    @Test
    fun pasteNeedsFolderClipboardAndWritableForItems() {
        val supported = setOf(FileManagerAction.PASTE)
        fun actions(clipboard: Int, writable: Boolean) = present(
            fixture(
                entries = listOf(file, folder),
                writable = writable,
                clipboardCount = clipboard,
                supportedActions = supported
            )
        ).itemActions
        assertEquals(
            listOf(FileManagerAction.PASTE),
            actions(1, true).getValue(folder.path)
        )
        assertTrue(actions(1, true).getValue(file.path).isEmpty())
        assertTrue(actions(0, true).getValue(folder.path).isEmpty())
        // A negative clipboard count behaves like an empty clipboard.
        assertTrue(actions(-1, true).getValue(folder.path).isEmpty())
        assertTrue(actions(1, false).getValue(folder.path).isEmpty())
    }

    @Test
    fun duplicatePathsKeepLastSortedEntrysActions() {
        // Same path as folder and file: folders-first sorting puts the
        // folder first, so the file's action list wins the map entry
        // regardless of input order.
        val asFolder = RemoteEntry("dup", "/dup", true, 0L, "")
        val asFile = RemoteEntry("dup", "/dup", false, 1L, "")
        val supported = FileManagerAction.values().toSet()
        for (entries in listOf(listOf(asFolder, asFile), listOf(asFile, asFolder))) {
            val model = present(
                fixture(entries = entries, supportedActions = supported)
            )
            assertEquals(2, model.entries.size)
            assertEquals(setOf("/dup"), model.itemActions.keys)
            assertTrue(
                FileManagerAction.DOWNLOAD in model.itemActions.getValue("/dup")
            )
            assertFalse(
                FileManagerAction.OPEN_FOLDER in model.itemActions.getValue("/dup")
            )
        }
    }

    @Test
    fun selectionActionOrderIsExactWhenEverythingApplies() {
        val model = present(
            fixture(
                entries = listOf(file, folder),
                selectedPaths = setOf(file.path),
                clipboardCount = 1,
                supportedActions = FileManagerAction.values().toSet()
            )
        )
        assertEquals(
            listOf(
                FileManagerAction.SELECT_ALL,
                FileManagerAction.COPY,
                FileManagerAction.CUT,
                FileManagerAction.PASTE,
                FileManagerAction.MOVE_TO_ACCOUNT,
                FileManagerAction.RENAME,
                FileManagerAction.DETAILS,
                FileManagerAction.EXPORT,
                FileManagerAction.DELETE,
                FileManagerAction.CLEAR_SELECTION
            ),
            model.selectionActions
        )
    }

    @Test
    fun selectionPasteNeedsOnlyClipboardAndWritable() {
        val supported = setOf(
            FileManagerAction.SELECT_ALL,
            FileManagerAction.PASTE,
            FileManagerAction.CLEAR_SELECTION
        )
        // No selection at all: PASTE is still offered for the folder.
        val none = present(
            fixture(clipboardCount = 2, supportedActions = supported)
        )
        assertEquals(
            listOf(FileManagerAction.SELECT_ALL, FileManagerAction.PASTE),
            none.selectionActions
        )
        val readOnly = present(
            fixture(
                clipboardCount = 2,
                writable = false,
                supportedActions = supported
            )
        )
        assertFalse(FileManagerAction.PASTE in readOnly.selectionActions)
        val negative = present(
            fixture(clipboardCount = -2, supportedActions = supported)
        )
        assertFalse(FileManagerAction.PASTE in negative.selectionActions)
    }

    @Test
    fun unknownSelectedPathsEnableNoSelectionActions() {
        // A selected path that is not among the entries selects
        // nothing, so DETAILS/COPY/DELETE stay disabled for a ghost.
        val model = present(
            fixture(
                selectedPaths = setOf("/ghost.mp4"),
                supportedActions = FileManagerAction.values().toSet()
            )
        )
        assertEquals(emptySet<String>(), model.selectedPaths)
        assertFalse(FileManagerAction.DETAILS in model.selectionActions)
        assertFalse(FileManagerAction.COPY in model.selectionActions)
        assertFalse(FileManagerAction.DELETE in model.selectionActions)
        assertFalse(FileManagerAction.CLEAR_SELECTION in model.selectionActions)
        assertTrue(FileManagerAction.SELECT_ALL in model.selectionActions)
    }

    @Test
    fun selectedPathsCanonicaliseDotsAndResolveDotDot() {
        val model = present(
            fixture(
                entries = listOf(
                    file,
                    RemoteEntry("secret.mp4", "/secret.mp4", false, 1L, ""),
                    RemoteEntry("path.mp4", "/relative/path.mp4", false, 1L, "")
                ),
                selectedPaths = setOf(
                    "/./Movies/./movie.mp4",
                    "/Movies/../secret.mp4",
                    "/../secret.mp4",
                    "relative/path.mp4"
                )
            )
        )
        // ".." segments resolve (clamped at the root), and a relative
        // path gains a leading slash.
        assertEquals(
            setOf(
                "/Movies/movie.mp4",
                "/secret.mp4",
                "/relative/path.mp4"
            ),
            model.selectedPaths
        )
    }

    @Test
    fun selectAllNeedsEntriesAndAnUnselectedEntry() {
        val supported = setOf(FileManagerAction.SELECT_ALL)
        val empty = present(
            fixture(
                entries = emptyList(),
                totalCount = 0,
                supportedActions = supported
            )
        )
        assertFalse(FileManagerAction.SELECT_ALL in empty.selectionActions)
        val superset = present(
            fixture(
                selectedPaths = setOf(file.path, "/ghost.mp4"),
                supportedActions = supported
            )
        )
        assertFalse(FileManagerAction.SELECT_ALL in superset.selectionActions)
    }

    @Test
    fun refreshAndHasMoreFollowHostSupportOnly() {
        val supported = setOf(
            FileManagerAction.REFRESH,
            FileManagerAction.LOAD_MORE
        )
        for (status in FileManagerUiStatus.values()) {
            val model = present(
                fixture(
                    status = status,
                    hasMore = true,
                    supportedActions = supported
                )
            )
            assertTrue(status.name, model.refreshEnabled)
            assertTrue(status.name, model.hasMore)
        }
        val unsupported = present(fixture(hasMore = true))
        assertFalse(unsupported.refreshEnabled)
        assertFalse(unsupported.hasMore)
        val noMore = present(
            fixture(hasMore = false, supportedActions = supported)
        )
        assertTrue(noMore.refreshEnabled)
        assertFalse(noMore.hasMore)
    }

    @Test
    fun passthroughFieldsAreVerbatim() {
        val model = present(
            fixture(
                searchQuery = "  padded query  ",
                sort = FileManagerSort.SIZE,
                descending = true,
                foldersFirst = false
            )
        )
        assertEquals("  padded query  ", model.searchQuery)
        assertEquals(FileManagerSort.SIZE, model.sort)
        assertTrue(model.descending)
        assertFalse(model.foldersFirst)
    }

    @Test
    fun sizeSortDescendingOrdersBySizeWhenMixed() {
        val entries = listOf(
            RemoteEntry("small.mp4", "/small.mp4", false, 10L, ""),
            RemoteEntry("big.mp4", "/big.mp4", false, 999L, ""),
            RemoteEntry("mid.mp4", "/mid.mp4", false, 100L, "")
        )
        val model = present(
            fixture(
                entries = entries,
                sort = FileManagerSort.SIZE,
                descending = true,
                foldersFirst = false
            )
        )
        assertEquals(
            listOf("big.mp4", "mid.mp4", "small.mp4"),
            model.entries.map { it.name }
        )
    }
}
