package com.samavod.vod

import android.content.ContentValues
import android.content.Context
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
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
    fun pathScanPublishesCurrentFolderFingerprintsAndSmartScanReusesTheUpdatedSubtree() {
        val db = ScanDatabase(context).also { database = it }
        val account = "https://scan.example"
        val series = FileItem("Series", "/Movies/Series", true, 0, "2026-12-13T00:00:00Z")
        val oldEpisode = FileItem("old.mp4", "/Movies/Series/old.mp4", false, 10, "2026-12-12")
        val newEpisode = FileItem("new.mp4", "/Movies/Series/new.mp4", false, 20, "2026-12-13")
        var episodeListing = listOf(oldEpisode)

        fun listingScanner(): RemoteLibraryScanner = scanner(db) { path, _ ->
            when (path) {
                "/Movies" -> ApiResult.Success(DirectoryPage(path, listOf(series), 1, false))
                "/Movies/Series" -> ApiResult.Success(
                    DirectoryPage(path, episodeListing, episodeListing.size, false)
                )
                else -> ApiResult.Failure("unexpected path $path")
            }
        }

        listingScanner().scan(root = "/Movies", mode = "FULL", runId = 40L) { _, _ -> }
        val previousSeriesFingerprint = db.folderFingerprint(account, "/Movies/Series")
        assertTrue("initial full scan must persist the folder fingerprint",
            !previousSeriesFingerprint.isNullOrBlank())

        // The direct folder row is unchanged, but the nested listing has changed.
        episodeListing = listOf(newEpisode)
        listingScanner().scan(root = "/Movies", mode = "FULL", runId = 41L) { _, _ -> }
        val currentSeriesFingerprint = db.folderFingerprint(account, "/Movies/Series")

        assertTrue("Path Scan must replace the old nested folder fingerprint",
            previousSeriesFingerprint != currentSeriesFingerprint)
        assertEquals(listOf("/Movies/Series/new.mp4"),
            db.remoteInventory(account).filter { it.path.startsWith("/Movies/Series/") }.map { it.path })

        val smartRequests = mutableListOf<String>()
        val smartScanner = scanner(db) { path, _ ->
            smartRequests += path
            if (path == "/Movies") {
                ApiResult.Success(DirectoryPage(path, listOf(series), 1, false))
            } else {
                ApiResult.Failure("SMART should reuse the atomically published subtree: $path")
            }
        }
        val smartResult = smartScanner.scan(root = "/Movies", mode = "SMART", runId = 42L) { _, _ -> }

        assertEquals("unchanged root should reuse its cached subtree", listOf("/Movies"), smartRequests)
        assertTrue(smartResult.any { it.path == "/Movies/Series/new.mp4" })
        assertTrue(smartResult.none { it.path == "/Movies/Series/old.mp4" })
    }

    @Test
    fun pathScanRemovesOrphanedFingerprintsOnlyInsideItsRoot() {
        val db = ScanDatabase(context).also { database = it }
        val account = "https://scan.example"
        val existing = listOf(
            FileItem("old.mp4", "/Movies/Old/old.mp4", false, 10, "2026-12-12"),
            FileItem("other.mp4", "/Other/other.mp4", false, 10, "2026-12-12")
        )
        db.commitRemoteScan(
            account, existing, replace = true,
            folderFingerprints = mapOf(
                "/Movies" to "movies-before",
                "/Movies/Old" to "orphaned-old-folder",
                "/Other" to "outside-root"
            )
        )

        db.commitRemotePathScan(
            account,
            "/Movies",
            listOf(FileItem("new.mp4", "/Movies/New/new.mp4", false, 20, "2026-12-13")),
            mapOf("/Movies" to "movies-after", "/Movies/New" to "new-folder")
        )

        assertEquals("movies-after", db.folderFingerprint(account, "/Movies"))
        assertEquals("new-folder", db.folderFingerprint(account, "/Movies/New"))
        assertEquals(null, db.folderFingerprint(account, "/Movies/Old"))
        assertEquals("outside-root", db.folderFingerprint(account, "/Other"))
        assertEquals(listOf("/Other/other.mp4", "/Movies/New/new.mp4").sorted(),
            db.remoteInventory(account).map { it.path }.sorted())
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
    fun pathScanRejectsOutOfRootCheckpointDataWithoutMutatingInventoryOrFingerprints() {
        val db = ScanDatabase(context).also { database = it }
        val account = "https://scan.example"
        db.commitRemoteScan(
            account,
            listOf(
                FileItem("keep.mp4", "/Movies/keep.mp4", false, 100, "2026-12-01"),
                FileItem("other.mp4", "/Other/other.mp4", false, 100, "2026-12-01")
            ),
            replace = true,
            folderFingerprints = mapOf("/Movies" to "movies-before", "/Other" to "other-before")
        )

        var rejected = false
        try {
            db.commitRemotePathScan(
                account,
                "/Movies",
                listOf(FileItem("escape.mp4", "/Other/escape.mp4", false, 10, "2026-12-13")),
                emptyMap()
            )
        } catch (_: IllegalArgumentException) {
            rejected = true
        }

        assertTrue("Path Scan must reject checkpoint rows outside its requested root", rejected)
        assertEquals(
            listOf("/Movies/keep.mp4", "/Other/other.mp4").sorted(),
            db.remoteInventory(account).map { it.path }.sorted()
        )
        assertEquals("movies-before", db.folderFingerprint(account, "/Movies"))
        assertEquals("other-before", db.folderFingerprint(account, "/Other"))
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
    fun failedTraversalDoesNotPublishOrPruneInventoryOrFingerprints() {
        val db = ScanDatabase(context).also { database = it }
        val account = "https://scan.example"
        val oldSeries = FileItem("old.mp4", "/Movies/Series/old.mp4", false, 10, "2026-12-12")
        db.commitRemoteScan(
            account,
            listOf(
                FileItem("Series", "/Movies/Series", true, 0, "2026-12-12"),
                oldSeries,
                FileItem("outside.mp4", "/Other/outside.mp4", false, 20, "2026-12-12")
            ),
            replace = true,
            folderFingerprints = mapOf(
                "/Movies" to "movies-before",
                "/Movies/Series" to "series-before",
                "/Other" to "outside-before"
            )
        )

        val subject = scanner(db) { path, _ ->
            if (path == "/Movies") {
                ApiResult.Success(
                    DirectoryPage(
                        path,
                        listOf(FileItem("Series", "/Movies/Series", true, 0, "2026-12-13")),
                        1,
                        false
                    )
                )
            } else {
                ApiResult.Failure("injected Path Scan traversal failure")
            }
        }

        var failed = false
        try {
            subject.scan(root = "/Movies", mode = "FULL", runId = 13L) { _, _ -> }
        } catch (_: IllegalStateException) {
            failed = true
        }

        assertTrue("a failed traversal must surface its failure", failed)
        assertEquals(
            listOf("/Movies/Series", "/Movies/Series/old.mp4", "/Other/outside.mp4").sorted(),
            db.remoteInventory(account).map { it.path }.sorted()
        )
        assertEquals("movies-before", db.folderFingerprint(account, "/Movies"))
        assertEquals("series-before", db.folderFingerprint(account, "/Movies/Series"))
        assertEquals("outside-before", db.folderFingerprint(account, "/Other"))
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
        val pauseWaitEntered = CountDownLatch(1)
        lateinit var subject: RemoteLibraryScanner
        subject = scanner(db) { path, _ ->
            pageRequests++
            ApiResult.Success(DirectoryPage(path, emptyList(), 0, false))
        }
        subject.beginRun()
        subject.pause(true) // pause lands in the window after publish and before scan()
        subject.onPauseWait = { pauseWaitEntered.countDown() }

        val worker = Thread {
            try {
                subject.scan(root = "/Movies", mode = "FULL", runId = 12L) { _, _ -> }
            } catch (_: InterruptedException) {
            }
        }
        worker.start()

        assertTrue("paused run reached the wait", pauseWaitEntered.await(10, TimeUnit.SECONDS))
        assertEquals("a paused run must not request pages", 0, pageRequests)

        subject.pause(false)
        worker.join(10_000)
        assertEquals("resumed worker finishes", false, worker.isAlive)
        assertTrue("resumed run reaches the network", pageRequests > 0)
    }

    @Test
    fun twinRootAndStoredTwinRowsPruneCanonically() {
        val db = ScanDatabase(context).also { database = it }
        val account = "https://scan.example"
        val raw = db.writableDatabase
        fun seed(accountUrl: String, path: String) {
            raw.insert("remote_inventory", null, ContentValues().apply {
                put("account_url", accountUrl); put("path", path)
                put("name", path.substringAfterLast('/')); put("is_dir", 0)
                put("size", 10L); put("modified", "2026-12-01")
                put("mime", "video/mp4"); put("scanned", 1L)
            })
        }
        seed(" https://scan.example/ ", "//Movies//old.mp4")
        seed(account, "/Movies/keep.mp4")
        seed(account, "/Other/other.mp4")
        seed(account, "/Movies")

        val diff = db.commitRemotePathScan(
            " https://scan.example/ ",
            "//Movies//",
            listOf(
                FileItem("", "//Movies//keep.mp4", false, -1, "2026-12-01", hash = " "),
                FileItem("keep.mp4", "/Movies/keep.mp4", false, 100, "2026-12-01")
            ),
            mapOf("//Movies//" to "movies-after")
        )

        assertEquals(0, diff.added)
        assertEquals(1, diff.deleted)
        assertEquals(
            listOf("/Movies", "/Movies/keep.mp4", "/Other/other.mp4"),
            db.remoteInventory(account).map { it.path }.sorted()
        )
        assertEquals(false, db.exportSnapshot().toString().contains("old.mp4"))
        assertEquals("movies-after", db.folderFingerprint(account, "/Movies"))
        assertEquals(
            listOf("/Movies/old.mp4"),
            staleInventoryPaths(
                listOf(FileItem("old.mp4", "//Movies//old.mp4", false, 1, "2026-12-01")),
                listOf(FileItem("keep.mp4", "/Movies/keep.mp4", false, 1, "2026-12-01")),
                "//Movies//"
            )
        )
    }
}
