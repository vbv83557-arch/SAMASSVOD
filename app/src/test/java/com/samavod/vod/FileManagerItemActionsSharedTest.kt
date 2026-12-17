package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class FileManagerItemActionsSharedTest {
    private fun entry(path: String, isDir: Boolean) =
        RemoteEntry(path.substringAfterLast('/'), path, isDir, 0L, "")

    private fun present(entries: List<RemoteEntry>) = FileManagerUiPresentation.present(
        FileManagerUiFixture(
            status = FileManagerUiStatus.CONTENT,
            entries = entries,
            writable = true,
            clipboardCount = 1,
            supportedActions = FileManagerAction.values().toSet()
        ),
        arabic = false
    )

    @Test fun fileAndDirectoryActionsMatchPerEntryRules() {
        val model = present(listOf(entry("/dir", true), entry("/file.mkv", false)))
        assertEquals(
            listOf(
                FileManagerAction.OPEN_FOLDER, FileManagerAction.COPY, FileManagerAction.CUT,
                FileManagerAction.PASTE, FileManagerAction.MOVE_TO_ACCOUNT,
                FileManagerAction.COPY_PATH, FileManagerAction.ADD_FAVORITE,
                FileManagerAction.DETAILS
            ),
            model.itemActions["/dir"]
        )
        assertEquals(
            listOf(
                FileManagerAction.COPY, FileManagerAction.CUT,
                FileManagerAction.MOVE_TO_ACCOUNT, FileManagerAction.DOWNLOAD,
                FileManagerAction.PLAY_OR_OPEN, FileManagerAction.COPY_PATH,
                FileManagerAction.ADD_FAVORITE, FileManagerAction.DETAILS,
                FileManagerAction.SHARE_LINK
            ),
            model.itemActions["/file.mkv"]
        )
    }

    @Test fun sameKindEntriesShareOneActionListInstance() {
        val entries = (0 until 500).map { entry("/f$it.mkv", false) } +
            (0 until 500).map { entry("/d$it", true) }
        val model = present(entries)
        assertEquals(1000, model.itemActions.size)
        assertSame(model.itemActions["/f0.mkv"], model.itemActions["/f499.mkv"])
        assertSame(model.itemActions["/d0"], model.itemActions["/d499"])
    }

    @Test fun duplicatePathKeepsLastEntryActions() {
        val model = present(listOf(entry("/same", true), entry("/same", false)))
        assertEquals(1, model.itemActions.size)
        assertTrue(FileManagerAction.DOWNLOAD in model.itemActions.getValue("/same"))
        assertTrue(FileManagerAction.OPEN_FOLDER !in model.itemActions.getValue("/same"))
    }
}
