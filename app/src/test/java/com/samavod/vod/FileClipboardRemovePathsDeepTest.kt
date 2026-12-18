package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Gap 27 (named extension after map 262's six): [FileClipboard.removePaths]
 * directly. No existing JVM test called it, yet it is what prunes a cut
 * clipboard after a paste/move lands: an item left behind here can be
 * pasted (and for MOVE, moved) a second time, and an item pruned by a
 * spelling that was not its own silently loses a pending paste. The
 * removal set is normalised with [ClipboardPolicy.normalizePath] while
 * the stored items were canonicalised on save, so which spellings do
 * and do not reach a stored item is pinned here as-is.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FileClipboardRemovePathsDeepTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    private fun entry(path: String, isDir: Boolean = false) =
        RemoteEntry(path.trimEnd('/').substringAfterLast('/'), path, isDir, 10L, "2026-01-01")

    private fun clipboardWith(vararg items: RemoteEntry): FileClipboard {
        val db = ScanDatabase(context)
        database = db
        val clipboard = FileClipboard(db)
        clipboard.put("https://list.example", "/Movies", items.toList(), cut = true)
        return clipboard
    }

    @Test
    fun respelledRemovalPathsPruneTheirStoredItems() {
        val clipboard = clipboardWith(
            entry("/Movies/a.mkv"),
            entry("/Movies/b.mkv"),
            entry("/Movies/c.mkv")
        )

        // Repeated slashes, a trailing slash and a "." segment are the
        // same stored item, exactly as canonicalisation stored it.
        clipboard.removePaths(setOf("//Movies//a.mkv/", "/Movies/./b.mkv"))

        val remaining = clipboard.current()!!
        assertEquals(listOf("/Movies/c.mkv"), remaining.items.map { it.path })
        // Pruning keeps the cut identity of what is left: same account,
        // source folder and MOVE operation, never a downgrade to COPY.
        assertEquals("https://list.example", remaining.sourceAccount)
        assertEquals("/Movies", remaining.sourcePath)
        assertEquals("MOVE", remaining.operation)
    }

    @Test
    fun removingEveryItemClearsTheClipboard() {
        val clipboard = clipboardWith(entry("/Movies/a.mkv"), entry("/Movies/b.mkv"))

        clipboard.removePaths(setOf("/Movies/a.mkv", "/Movies/b.mkv", "/Movies/b.mkv"))

        assertNull(clipboard.current())
    }

    @Test
    fun relativeBlankRootAndCaseSpellingsDoNotPrune() {
        val clipboard = clipboardWith(entry("/Movies/a.mkv"))

        // Documented as-is: a relative spelling normalises relative and
        // never reaches the stored absolute item, blank/root name no
        // item, and path identity is case-sensitive.
        clipboard.removePaths(setOf("Movies/a.mkv", "", "  ", "/", "/movies/a.mkv"))

        assertEquals(
            listOf("/Movies/a.mkv"),
            clipboard.current()!!.items.map { it.path }
        )
    }

    @Test
    fun paddedSegmentIsARealNameForRemoval() {
        val clipboard = clipboardWith(
            entry("/Movies/Series ", isDir = true),
            entry("/Movies/Series", isDir = true)
        )

        // "/Movies/Series " and "/Movies/Series" are two folders; only
        // the exact padded spelling prunes the padded one.
        clipboard.removePaths(setOf("/Movies/Series "))

        assertEquals(
            listOf("/Movies/Series"),
            clipboard.current()!!.items.map { it.path }
        )
    }

    @Test
    fun emptyRemovalSetAndEmptyClipboardAreNoOps() {
        val clipboard = clipboardWith(entry("/Movies/a.mkv"))

        clipboard.removePaths(emptySet())
        assertEquals(
            listOf("/Movies/a.mkv"),
            clipboard.current()!!.items.map { it.path }
        )

        clipboard.clear()
        // Pruning with nothing stored must not resurrect a clipboard.
        clipboard.removePaths(setOf("/Movies/a.mkv"))
        assertNull(clipboard.current())
    }

    @Test
    fun unknownPathsLeaveEveryItemAndOrderIntact() {
        val clipboard = clipboardWith(
            entry("/Movies/a.mkv"),
            entry("/Series/b.mkv"),
            entry("/Movies/c.mkv")
        )

        clipboard.removePaths(setOf("/Movies/missing.mkv", "/Other/a.mkv"))

        assertEquals(
            listOf("/Movies/a.mkv", "/Series/b.mkv", "/Movies/c.mkv"),
            clipboard.current()!!.items.map { it.path }
        )
    }
}
