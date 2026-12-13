package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RemoteScanPathPruneTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun stalePathsUnderScannedRootAreReturned() {
        val existing = listOf(
            FileItem("keep.mp4", "/Movies/keep.mp4", false, 100, "2026-12-01"),
            FileItem("old.mp4", "/Movies/old.mp4", false, 100, "2026-12-01"),
            FileItem("other.mp4", "/Other/other.mp4", false, 100, "2026-12-01"),
        )
        val found = listOf(FileItem("keep.mp4", "/Movies/keep.mp4", false, 100, "2026-12-01"))

        assertEquals(listOf("/Movies/old.mp4"), staleInventoryPaths(existing, found, "/Movies"))
    }

    @Test
    fun trailingSlashRootBehavesTheSame() {
        val existing = listOf(FileItem("old.mp4", "/Movies/old.mp4", false, 1, "2026-12-01"))

        assertEquals(listOf("/Movies/old.mp4"), staleInventoryPaths(existing, emptyList(), "/Movies/"))
    }

    @Test
    fun rootDirectoryRowItselfIsNeverTreatedAsStale() {
        val existing = listOf(
            FileItem("Movies", "/Movies", true, 0, "2026-12-01"),
            FileItem("old.mp4", "/Movies/old.mp4", false, 1, "2026-12-01"),
        )

        assertEquals(listOf("/Movies/old.mp4"), staleInventoryPaths(existing, emptyList(), "/Movies"))
    }

    @Test
    fun siblingPathWithSharedNamePrefixIsNotTreatedAsUnderRoot() {
        val existing = listOf(
            FileItem("x.mp4", "/Movies2/x.mp4", false, 1, "2026-12-01"),
            FileItem("y.mp4", "/MoviesArchive/y.mp4", false, 1, "2026-12-01"),
        )

        assertEquals(emptyList<String>(), staleInventoryPaths(existing, emptyList(), "/Movies"))
    }

    @Test
    fun pathScanPublishRemovesOnlyStalePathsUnderRoot() {
        val db = ScanDatabase(context).also { database = it }
        val account = "https://scan.example"
        val keep = FileItem("keep.mp4", "/Movies/keep.mp4", false, 100, "2026-12-01")
        db.saveRemoteInventory(
            account,
            listOf(
                keep,
                FileItem("old.mp4", "/Movies/old.mp4", false, 100, "2026-12-01"),
                FileItem("other.mp4", "/Other/other.mp4", false, 100, "2026-12-01"),
            ),
        )
        val found = listOf(keep)

        val stale = staleInventoryPaths(db.remoteInventory(account), found, "/Movies")
        db.saveRemoteInventory(account, found)
        stale.forEach { db.removeRemoteInventory(account, it) }

        assertEquals(
            listOf("/Movies/keep.mp4", "/Other/other.mp4"),
            db.remoteInventory(account).map { it.path }.sorted(),
        )
    }
}
