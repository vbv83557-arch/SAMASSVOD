package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FileManagerUiPresentationTest {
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
        supportedActions = supportedActions,
        message = message
    )

    @Test
    fun foldersFirstSettingControlsGrouping() {
        val alphaFile = RemoteEntry("aaa.mp4", "/aaa.mp4", false, 1L, "")
        val entries = listOf(alphaFile, folder)
        val grouped = FileManagerUiPresentation.present(
            fixture(entries = entries, foldersFirst = true), arabic = false
        )
        val mixed = FileManagerUiPresentation.present(
            fixture(entries = entries, foldersFirst = false), arabic = false
        )
        assertTrue(grouped.foldersFirst)
        assertEquals(listOf("Movies", "aaa.mp4"), grouped.entries.map { it.name })
        assertFalse(mixed.foldersFirst)
        assertEquals(listOf("aaa.mp4", "Movies"), mixed.entries.map { it.name })
    }

    @Test
    fun loadingAndRefreshingShowProgressWithLocalizedMessages() {
        val loading = FileManagerUiPresentation.present(
            fixture(status = FileManagerUiStatus.LOADING), arabic = true
        )
        val refreshing = FileManagerUiPresentation.present(
            fixture(status = FileManagerUiStatus.REFRESHING, entries = listOf(file)), arabic = false
        )

        assertTrue(loading.showProgress)
        assertFalse(loading.showEntries)
        assertTrue(loading.stateMessage!!.contains("جارٍ تحميل"))
        assertTrue(refreshing.showProgress)
        assertTrue(refreshing.showEntries)
        assertEquals("Refreshing listing…", refreshing.stateMessage)
    }

    @Test
    fun offlineCachedAndPartialStatesKeepTheirDataAndWarnings() {
        val offline = FileManagerUiPresentation.present(
            fixture(status = FileManagerUiStatus.OFFLINE_CACHED, entries = listOf(file)), arabic = false
        )
        val partial = FileManagerUiPresentation.present(
            fixture(status = FileManagerUiStatus.PARTIAL, entries = listOf(file)), arabic = true
        )

        assertTrue(offline.showEntries)
        assertTrue(offline.stateMessage!!.contains("Offline"))
        assertTrue(partial.showEntries)
        assertTrue(partial.stateMessage!!.contains("جزئية"))
    }

    @Test
    fun emptyErrorAndUnauthorizedStatesDoNotPretendToHaveRows() {
        val empty = FileManagerUiPresentation.present(
            fixture(status = FileManagerUiStatus.EMPTY, entries = emptyList(), totalCount = 0), arabic = false
        )
        val error = FileManagerUiPresentation.present(
            fixture(status = FileManagerUiStatus.ERROR, entries = emptyList()), arabic = false
        )
        val unauthorized = FileManagerUiPresentation.present(
            fixture(status = FileManagerUiStatus.UNAUTHORIZED, entries = emptyList()), arabic = true
        )

        assertFalse(empty.showEntries)
        assertEquals("This folder is empty. Go back to another folder or refresh the listing.", empty.stateMessage)
        assertFalse(error.showEntries)
        assertEquals("Could not load this folder. Check the connection and try again.", error.stateMessage)
        assertFalse(unauthorized.showEntries)
        assertTrue(unauthorized.stateMessage!!.contains("صلاحية"))
    }

    @Test
    fun unknownTotalIsNotPresentedAsZeroAndKnownEmptyTotalRemainsZero() {
        val unknown = FileManagerUiPresentation.present(
            fixture(entries = listOf(file), totalCount = null), arabic = false
        )
        val zero = FileManagerUiPresentation.present(
            fixture(status = FileManagerUiStatus.EMPTY, entries = emptyList(), totalCount = 0), arabic = false
        )

        assertEquals("Loaded items: 1", unknown.summaryLabel)
        assertEquals("Items: 0", zero.summaryLabel)
    }

    @Test
    fun sortingUsesExistingSorterAndSearchStateIsPreserved() {
        val entries = listOf(
            RemoteEntry("z.mp4", "/z.mp4", false, 1L, ""),
            RemoteEntry("a-folder", "/a-folder", true, 0L, ""),
            RemoteEntry("a.mp4", "/a.mp4", false, 2L, "")
        )
        val model = FileManagerUiPresentation.present(
            fixture(
                entries = entries,
                searchQuery = "type:video",
                sort = FileManagerSort.NAME,
                descending = true
            ),
            arabic = false
        )

        assertEquals("type:video", model.searchQuery)
        assertTrue(model.descending)
        assertEquals(listOf("a-folder", "z.mp4", "a.mp4"), model.entries.map { it.name })
    }

    @Test
    fun itemActionsRespectFileFolderWritableAndHostCapabilities() {
        val supported = FileManagerAction.values().toSet()
        val model = FileManagerUiPresentation.present(
            fixture(
                entries = listOf(file, folder),
                writable = false,
                clipboardCount = 2,
                supportedActions = supported
            ),
            arabic = false
        )
        val fileActions = model.itemActions.getValue(file.path)
        val folderActions = model.itemActions.getValue(folder.path)

        assertTrue(fileActions.contains(FileManagerAction.DOWNLOAD))
        assertTrue(fileActions.contains(FileManagerAction.PLAY_OR_OPEN))
        assertTrue(fileActions.contains(FileManagerAction.SHARE_LINK))
        assertFalse(fileActions.contains(FileManagerAction.OPEN_FOLDER))
        assertFalse(fileActions.contains(FileManagerAction.PASTE))
        assertFalse(fileActions.contains(FileManagerAction.CUT))
        assertFalse(fileActions.contains(FileManagerAction.MOVE_TO_ACCOUNT))

        assertTrue(folderActions.contains(FileManagerAction.OPEN_FOLDER))
        assertFalse(folderActions.contains(FileManagerAction.DOWNLOAD))
        assertFalse(folderActions.contains(FileManagerAction.PLAY_OR_OPEN))
        assertFalse(folderActions.contains(FileManagerAction.SHARE_LINK))
        assertFalse(folderActions.contains(FileManagerAction.PASTE))
    }

    @Test
    fun selectionActionsAreGatedByCapabilitiesWriteAccessAndSelectionCount() {
        val supported = setOf(
            FileManagerAction.SELECT_ALL, FileManagerAction.COPY, FileManagerAction.CUT,
            FileManagerAction.PASTE, FileManagerAction.MOVE_TO_ACCOUNT, FileManagerAction.RENAME,
            FileManagerAction.DETAILS, FileManagerAction.EXPORT, FileManagerAction.DELETE,
            FileManagerAction.CLEAR_SELECTION, FileManagerAction.LOAD_MORE, FileManagerAction.REFRESH
        )
        val model = FileManagerUiPresentation.present(
            fixture(
                entries = listOf(file),
                writable = false,
                selectedPaths = setOf(file.path),
                clipboardCount = 1,
                hasMore = true,
                supportedActions = supported
            ),
            arabic = false
        )

        assertTrue(model.selectionActions.contains(FileManagerAction.COPY))
        assertTrue(model.selectionActions.contains(FileManagerAction.DETAILS))
        assertTrue(model.selectionActions.contains(FileManagerAction.EXPORT))
        assertTrue(model.selectionActions.contains(FileManagerAction.CLEAR_SELECTION))
        assertTrue(model.hasMore)
        assertFalse(model.selectionActions.contains(FileManagerAction.LOAD_MORE))
        assertTrue(model.refreshEnabled)
        assertFalse(model.selectionActions.contains(FileManagerAction.REFRESH))
        assertFalse(model.selectionActions.contains(FileManagerAction.SELECT_ALL))
        assertFalse(model.selectionActions.contains(FileManagerAction.CUT))
        assertFalse(model.selectionActions.contains(FileManagerAction.PASTE))
        assertFalse(model.selectionActions.contains(FileManagerAction.MOVE_TO_ACCOUNT))
        assertFalse(model.selectionActions.contains(FileManagerAction.RENAME))
        assertFalse(model.selectionActions.contains(FileManagerAction.DELETE))

        val multiple = FileManagerUiPresentation.present(
            fixture(
                entries = listOf(file, folder),
                selectedPaths = setOf(file.path, folder.path),
                supportedActions = supported
            ),
            arabic = false
        )
        assertFalse(multiple.selectionActions.contains(FileManagerAction.DETAILS))
    }

    @Test
    fun contentWithNoLoadedEntriesDoesNotClaimTheFolderIsEmpty() {
        val model = FileManagerUiPresentation.present(
            fixture(status = FileManagerUiStatus.CONTENT, entries = emptyList(), totalCount = null),
            arabic = false
        )

        assertFalse(model.showEntries)
        assertEquals("No entries loaded.", model.stateMessage)
        assertEquals("Loaded items: 0", model.summaryLabel)
    }

    @Test
    fun unsupportedActionsAndLoadMoreNeverAppearWithoutHostSupport() {
        val model = FileManagerUiPresentation.present(
            fixture(entries = listOf(file), hasMore = true, supportedActions = setOf(FileManagerAction.COPY)),
            arabic = false
        )

        assertEquals(listOf(FileManagerAction.COPY), model.itemActions.getValue(file.path))
        assertTrue(model.selectionActions.isEmpty())
        assertFalse(model.hasMore)
        assertNull(model.stateMessage)
    }

    @Test
    fun foldersFirstSettingReachesTheSorter() {
        val entries = listOf(
            RemoteEntry("z-folder", "/z-folder", true, 0L, ""),
            RemoteEntry("a.mp4", "/a.mp4", false, 1L, "")
        )
        val foldersFirst = FileManagerUiPresentation.present(
            fixture(entries = entries), arabic = true
        )
        assertEquals(listOf("z-folder", "a.mp4"), foldersFirst.entries.map { it.name })

        val mixed = FileManagerUiPresentation.present(
            fixture(entries = entries, foldersFirst = false), arabic = true
        )
        assertEquals(listOf("a.mp4", "z-folder"), mixed.entries.map { it.name })
    }

    @Test
    fun twinSelectionSpellingsCountOnceAndBlankOrRootSelectNothing() {
        val supported = setOf(
            FileManagerAction.SELECT_ALL, FileManagerAction.CLEAR_SELECTION,
            FileManagerAction.DETAILS, FileManagerAction.DELETE
        )
        val twin = FileManagerUiPresentation.present(
            fixture(
                selectedPaths = setOf("//Movies//movie.mp4/", " /Movies/movie.mp4 "),
                supportedActions = supported
            ),
            arabic = false
        )
        assertEquals(setOf("/Movies/movie.mp4"), twin.selectedPaths)
        assertTrue(FileManagerAction.DETAILS in twin.selectionActions)
        assertFalse(FileManagerAction.SELECT_ALL in twin.selectionActions)

        val nothing = FileManagerUiPresentation.present(
            fixture(selectedPaths = setOf("", "  ", "/"), supportedActions = supported),
            arabic = false
        )
        assertEquals(emptySet<String>(), nothing.selectedPaths)
        assertFalse(FileManagerAction.DELETE in nothing.selectionActions)
        assertFalse(FileManagerAction.CLEAR_SELECTION in nothing.selectionActions)
        assertTrue(FileManagerAction.SELECT_ALL in nothing.selectionActions)
    }
}
