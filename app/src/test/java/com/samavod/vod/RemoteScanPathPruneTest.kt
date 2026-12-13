package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    private fun scanner(
        db: ScanDatabase,
        list: (String, Int) -> ApiResult<DirectoryPage>,
    ): RemoteLibraryScanner {
        val baseUrl = "https://scan.example"
        val api = OpenListApi(ConnectionConfig(baseUrl, "token"))
        val repository = OpenListRepository(api, CacheManager(context, db), baseUrl)
        return RemoteLibraryScanner(baseUrl, repository, db) { path, page, _, _, _ -> list(path, page) }
    }

    @Test
    fun pathScanPublishesTheTraversalAndPrunesOnlyInsideRoot() {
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
        val subject = scanner(db) { path, _ ->
            if (path == "/Movies") {
                ApiResult.Success(DirectoryPage(path, listOf(keep), 1, false))
            } else {
                ApiResult.Failure("unexpected path $path")
            }
        }

        val found = subject.scan(root = "/Movies", mode = "FULL", runId = 7L) { _, _ -> }

        assertEquals(listOf("/Movies/keep.mp4"), found.map { it.path })
        assertEquals(
            listOf("/Movies/keep.mp4", "/Other/other.mp4"),
            db.remoteInventory(account).map { it.path }.sorted(),
        )
    }

    @Test
    fun cancelledTraversalDoesNotPublishOrPrune() {
        val db = ScanDatabase(context).also { database = it }
        val account = "https://scan.example"
        val keep = FileItem("keep.mp4", "/Movies/keep.mp4", false, 100, "2026-12-01")
        db.saveRemoteInventory(account, listOf(keep))
        var calls = 0
        lateinit var subject: RemoteLibraryScanner
        subject = scanner(db) { path, _ ->
            if (calls++ == 0) subject.cancel()
            ApiResult.Success(DirectoryPage(path, emptyList(), 0, false))
        }

        var cancelled = false
        try {
            subject.scan(root = "/Movies", mode = "FULL", runId = 8L) { _, _ -> }
        } catch (_: InterruptedException) {
            cancelled = true
        }

        assertEquals("a cancelled scan must stop instead of publishing", true, cancelled)
        assertEquals(listOf("/Movies/keep.mp4"), db.remoteInventory(account).map { it.path })
    }

    @Test
    fun cancelThatLandsAtRunStartIsNotSwallowedByTheStateReset() {
        val db = ScanDatabase(context).also { database = it }
        val account = "https://scan.example"
        val subject = scanner(db) { path, _ -> ApiResult.Success(DirectoryPage(path, emptyList(), 0, false)) }
        var published = false
        subject.afterRunStateReset = {
            // User pressed cancel exactly while the new run reset its flags.
            subject.cancel()
        }

        var cancelled = false
        try {
            subject.scan(root = "/Movies", mode = "FULL", runId = 9L) { _, _ -> published = true }
        } catch (_: InterruptedException) {
            cancelled = true
        }

        assertEquals("cancel at run start must survive the reset", true, cancelled)
        assertEquals(true, subject.isCancelled)
        assertEquals("no progress may be reported for a cancelled run", false, published)
        assertEquals(emptyList<String>(), db.remoteInventory(account).map { it.path })
    }

    @Test
    fun cancelThatLandsAfterPublishBeforeScanIsNotSwallowedByTheStateReset() {
        val db = ScanDatabase(context).also { database = it }
        val account = "https://scan.example"
        var pageRequests = 0
        val subject = scanner(db) { path, _ ->
            pageRequests++
            ApiResult.Success(DirectoryPage(path, emptyList(), 0, false))
        }
        // The service prepares the run, publishes the scanner to the UI, and only then calls scan.
        subject.beginRun()
        subject.cancel() // cancel lands in the window after publish and before scan()
        var published = false
        var cancelled = false

        try {
            subject.scan(root = "/Movies", mode = "FULL", runId = 11L) { _, _ -> published = true }
        } catch (_: InterruptedException) {
            cancelled = true
        }

        assertEquals("cancel after publish must survive scan's reset", true, cancelled)
        assertEquals("no page may be requested for a cancelled run", 0, pageRequests)
        assertEquals("no progress may be reported", false, published)
        assertEquals("no checkpoint may be opened", 0, db.remoteScanCheckpointCount(11L))
        assertEquals(emptyList<String>(), db.remoteInventory(account).map { it.path })
    }

    @Test
    fun pauseThatLandsAfterPublishBeforeScanIsNotErasedByTheStateReset() {
        val db = ScanDatabase(context).also { database = it }
        var pageRequests = 0
        lateinit var subject: RemoteLibraryScanner
        subject = scanner(db) { path, _ ->
            pageRequests++
            ApiResult.Success(DirectoryPage(path, emptyList(), 0, false))
        }
        subject.beginRun()
        subject.pause(true) // pause lands in the window after publish and before scan()

        val worker = Thread {
            try {
                subject.scan(root = "/Movies", mode = "FULL", runId = 12L) { _, _ -> }
            } catch (_: InterruptedException) {
            }
        }
        worker.start()
        Thread.sleep(400)

        assertEquals("a paused run must not request pages", 0, pageRequests)
        assertTrue("worker is still held by the pause", worker.isAlive)

        subject.pause(false)
        worker.join(10_000)
        assertEquals("resumed worker finishes", false, worker.isAlive)
        assertTrue("resumed run reaches the network", pageRequests > 0)
    }

    @Test
    fun cancelReleasesAWorkerThatIsPausedMidRun() {
        val db = ScanDatabase(context).also { database = it }
        lateinit var subject: RemoteLibraryScanner
        val pausedLatch = java.util.concurrent.CountDownLatch(1)
        subject = scanner(db) { path, _ ->
            // The user pauses while the first page is being processed.
            subject.pause(true)
            pausedLatch.countDown()
            ApiResult.Success(DirectoryPage(path, emptyList(), 0, false))
        }

        var cancelled = false
        val worker = Thread {
            try {
                subject.scan(root = "/Movies", mode = "FULL", runId = 10L) { _, _ -> }
            } catch (_: InterruptedException) {
                cancelled = true
            } catch (_: IllegalStateException) {
            }
        }
        worker.start()
        assertTrue("worker reached the paused state", pausedLatch.await(10, java.util.concurrent.TimeUnit.SECONDS))
        Thread.sleep(150)
        assertTrue("worker still holds the paused run", worker.isAlive)

        subject.cancel()
        worker.join(10_000)

        assertEquals("cancel must release a paused worker", false, worker.isAlive)
        assertEquals("paused-then-cancelled run reports cancellation", true, cancelled)
    }
}
