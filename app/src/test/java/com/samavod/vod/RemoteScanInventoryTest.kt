package com.samavod.vod

import android.content.ContentValues
import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RemoteScanInventoryTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    private fun db(): ScanDatabase = ScanDatabase(context).also { database = it }

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun fullReplacementReportsAddedModifiedDeletedAndKeepsOtherAccountsIsolated() {
        val db = db()
        db.saveRemoteInventory(
            "https://account-a.example",
            listOf(
                FileItem("keep.mp4", "/keep.mp4", false, 100, "2026-12-01"),
                FileItem("remove.mp4", "/remove.mp4", false, 200, "2026-12-01")
            )
        )
        db.saveRemoteInventory(
            "https://account-b.example",
            listOf(FileItem("private.mp4", "/private.mp4", false, 300, "2026-12-01"))
        )

        val diff = db.commitRemoteScan(
            "https://account-a.example",
            listOf(
                FileItem("keep.mp4", "/keep.mp4", false, 150, "2026-12-02"),
                FileItem("new.mp4", "/new.mp4", false, 50, "2026-12-02")
            ),
            replace = true
        )

        assertEquals(1, diff.added)
        assertEquals(1, diff.modified)
        assertEquals(1, diff.deleted)
        assertEquals(setOf("/keep.mp4", "/new.mp4"), db.remoteInventory("https://account-a.example").map { it.path }.toSet())
        assertEquals(listOf("/private.mp4"), db.remoteInventory("https://account-b.example").map { it.path })
    }

    @Test
    fun incrementalCommitAddsRowsWithoutDeletingUnseenInventory() {
        val db = db()
        db.saveRemoteInventory(
            "https://account.example",
            listOf(FileItem("existing.mp4", "/existing.mp4", false, 100, "2026-12-01"))
        )

        val diff = db.commitRemoteScan(
            "https://account.example",
            listOf(FileItem("new.mp4", "/new.mp4", false, 50, "2026-12-02")),
            replace = false
        )

        assertEquals(1, diff.added)
        assertEquals(0, diff.modified)
        assertEquals(0, diff.deleted)
        assertEquals(setOf("/existing.mp4", "/new.mp4"), db.remoteInventory("https://account.example").map { it.path }.toSet())
    }

    @Test
    fun remoteInventoryKeepsHashAndAllFieldsWithoutMimeColumn() {
        val db = db()
        db.saveRemoteInventory(
            "https://account.example",
            listOf(
                FileItem("movie.mp4", "/movie.mp4", false, 123L, "2026-12-02", hash = "abc123"),
                FileItem("folder", "/folder", true, 0L, "", hash = null)
            )
        )
        val rows = db.remoteInventory("https://account.example").associateBy { it.path }
        assertEquals("movie.mp4", rows["/movie.mp4"]?.name)
        assertEquals(123L, rows["/movie.mp4"]?.size)
        assertEquals("2026-12-02", rows["/movie.mp4"]?.modified)
        assertEquals("abc123", rows["/movie.mp4"]?.hash)
        assertEquals(true, rows["/folder"]?.isDirectory)
        assertEquals(null, rows["/folder"]?.hash)
    }

    @Test
    fun recentRemoteVideosKeepsHashAndExcludesNonVideo() {
        val db = db()
        db.saveRemoteInventory(
            "https://account.example",
            listOf(
                FileItem("clip.mkv", "/clip.mkv", false, 10L, "2026-12-02", hash = "h1"),
                FileItem("notes.txt", "/notes.txt", false, 5L, "2026-12-02", hash = "h2")
            )
        )
        val rows = db.recentRemoteVideos("https://account.example")
        assertEquals(listOf("/clip.mkv"), rows.map { it.path })
        assertEquals("h1", rows.single().hash)
    }

    @Test
    fun unsignedThumbnailSurvivesIndexRoundTripButSignedOneIsDropped() {
        val db = db()
        db.commitRemoteScan(
            "https://account.example",
            listOf(
                FileItem("poster.mp4", "/poster.mp4", false, 100, "2026-12-01",
                    thumbnail = "https://image.example/poster.jpg"),
                FileItem("signed.mp4", "/signed.mp4", false, 100, "2026-12-01",
                    thumbnail = "https://account.example/d/signed.mp4?sign=secret"),
                FileItem("relative.mp4", "/relative.mp4", false, 100, "2026-12-01",
                    thumbnail = "/thumbs/relative.jpg")
            ),
            replace = true
        )
        val byPath = db.remoteInventory("https://account.example").associateBy { it.path }
        assertEquals("https://image.example/poster.jpg", byPath["/poster.mp4"]?.thumbnail)
        assertNull(byPath["/signed.mp4"]?.thumbnail)
        assertEquals("/thumbs/relative.jpg", byPath["/relative.mp4"]?.thumbnail)
        assertEquals(
            "https://image.example/poster.jpg",
            db.recentRemoteVideos("https://account.example")
                .first { it.path == "/poster.mp4" }.thumbnail
        )
    }

    @Test
    fun twinSpellingsAndPaddedAccountCommitAsOneCanonicalRow() {
        val db = db()
        val diff = db.commitRemoteScan(
            " https://account.example/ ",
            listOf(
                FileItem("", "//Movies//a.mkv", false, -5, " 2026-12-01 ", hash = "  "),
                FileItem("a.mkv", "/Movies/a.mkv", false, 100, "2026-12-01")
            ),
            replace = true
        )
        assertEquals(1, diff.added)
        assertEquals(0, diff.deleted)
        val rows = db.remoteInventory("https://account.example")
        assertEquals(listOf("/Movies/a.mkv"), rows.map { it.path })
        assertEquals("a.mkv", rows.single().name)
        assertEquals(100L, rows.single().size)
        assertNull(rows.single().hash)
        assertEquals(listOf("/Movies/a.mkv"),
            db.recentRemoteVideos("https://account.example").map { it.path })
    }

    @Test
    fun fullReplaceClearsStoredTwinAccountAndStageRows() {
        val db = db()
        val raw = db.writableDatabase
        fun seed(table: String, account: String, path: String) {
            raw.insert(table, null, ContentValues().apply {
                put("account_url", account); put("path", path)
                put("name", path.substringAfterLast('/')); put("is_dir", 0)
                put("size", 10L); put("modified", "2026-12-01")
                put("mime", "video/x-matroska"); put("scanned", 1L)
            })
        }
        seed("remote_inventory", " https://account.example/ ", "/old.mkv")
        seed("scan_stage", "https://account.example/", "/stale.mkv")
        seed("remote_inventory", "https://other.example", "/private.mkv")

        val diff = db.commitRemoteScan(
            "https://account.example",
            listOf(FileItem("new.mkv", "/new.mkv", false, 50, "2026-12-02")),
            replace = true
        )

        assertEquals(1, diff.added)
        assertEquals(1, diff.deleted)
        assertEquals(listOf("/new.mkv"),
            db.remoteInventory("https://account.example").map { it.path })
        assertEquals(listOf("/private.mkv"),
            db.remoteInventory("https://other.example").map { it.path })
        val exported = db.exportSnapshot().toString()
        assertEquals(false, exported.contains("/old.mkv"))
        assertEquals(false, exported.contains("/stale.mkv"))
        raw.rawQuery("SELECT COUNT(*) FROM scan_stage", null).use {
            assertEquals(true, it.moveToFirst())
            assertEquals(0, it.getInt(0))
        }
    }

    @Test
    fun countersCollapseStoredTwinsAndSkipInvalidRows() {
        val db = db()
        val raw = db.writableDatabase
        fun seed(account: String, path: String, isDir: Int) {
            raw.insert("remote_inventory", null, ContentValues().apply {
                put("account_url", account); put("path", path)
                put("name", path.substringAfterLast('/')); put("is_dir", isDir)
                put("size", 10L); put("modified", "2026-12-01")
                put("mime", "video/x-matroska"); put("scanned", 1L)
            })
        }
        val account = "https://account.example"
        seed(account, "/Movies/a.mkv", 0)
        seed(" https://account.example/ ", "//Movies//a.mkv", 0)
        seed(" https://account.example/ ", "//Movies//", 1)
        seed("https://other.example", "/b.mkv", 0)
        seed(account, "  ", 0)
        seed("  ", "/ghost.mkv", 0)

        assertEquals(2, db.remoteCount(account))
        assertEquals(2, db.remoteCount(" https://account.example/ "))
        assertEquals(1, db.remoteFileCount(account))
        assertEquals(1, db.remoteFolderCount(account))
        assertEquals(2, db.remoteFileCount())
        assertEquals(1, db.remoteFolderCount())
        assertEquals(0, db.remoteCount("  "))
    }

    @Test
    fun remoteSizesAndDuplicatesCollapseStoredTwins() {
        val db = db()
        val raw = db.writableDatabase
        fun seed(account: String, path: String, isDir: Int, size: Long, hash: String?) {
            raw.insert("remote_inventory", null, ContentValues().apply {
                put("account_url", account); put("path", path)
                put("name", path.substringAfterLast('/')); put("is_dir", isDir)
                put("size", size); put("modified", "2026-12-01")
                put("mime", "video/x-matroska"); put("hash", hash); put("scanned", 1L)
            })
        }
        val account = "https://account.example"
        seed(account, "/Movies/a.mkv", 0, 100L, "hash-a")
        seed(" https://account.example/ ", "//Movies//a.mkv", 0, 100L, " hash-a ")
        seed(account, "/Movies", 1, 999L, "hash-a")
        seed(account, "/Movies/c.mkv", 0, -5L, "  ")
        seed("https://other.example", "/b.mkv", 0, 50L, "hash-a")
        seed("  ", "/ghost.mkv", 0, 1000L, "hash-a")
        seed(account, "  ", 0, 1000L, "hash-a")

        assertEquals(100L, db.totalRemoteSize(account))
        assertEquals(100L, db.totalRemoteSize(" https://account.example/ "))
        assertEquals(150L, db.totalRemoteSizeAll())
        // Only a.mkv/b.mkv are a real duplicate pair; the twin
        // spelling of a.mkv is the same file, not a second copy.
        assertEquals(1, db.remoteDuplicateCountAll())
    }

    @Test
    fun remoteSubtreeSeesStoredTwinSpellingsBelowDirectChildren() {
        val db = db()
        val raw = db.writableDatabase
        fun seed(account: String, path: String, isDir: Int, size: Long) {
            raw.insert("remote_inventory", null, ContentValues().apply {
                put("account_url", account); put("path", path)
                put("name", path.trimEnd('/').substringAfterLast('/')); put("is_dir", isDir)
                put("size", size); put("modified", "2026-12-01")
                put("mime", "video/x-matroska"); put("scanned", 1L)
            })
        }
        val account = "https://account.example"
        // Direct child: excluded, the caller adds the fresh listing.
        seed(account, "/Movies/direct.mkv", 0, 10L)
        // Deeper entry only under twin spellings of account and path.
        seed(" https://account.example/ ", "//Movies//Series//a.mkv", 0, 100L)
        // Canonical twin of the same deeper file wins the collapse.
        seed(account, "/Movies/Series/a.mkv", 0, 200L)
        seed(account, "/Movies/Series", 1, 0L)
        seed("https://other.example", "/Movies/Series/private.mkv", 0, 50L)
        seed(account, "/Other/Series/b.mkv", 0, 50L)

        val subtree = db.remoteSubtree(" https://account.example/ ", "//Movies//")
        // /Movies/Series itself is a direct child, so only the
        // deeper file is retained here.
        assertEquals(listOf("/Movies/Series/a.mkv"), subtree.map { it.path })
        assertEquals(200L, subtree.first { it.path == "/Movies/Series/a.mkv" }.size)
        assertEquals(emptyList<String>(), db.remoteSubtree("  ", "/Movies").map { it.path })
    }

    @Test
    fun recentRemoteVideosSeesStoredTwinSpellingsNewestFirst() {
        val db = db()
        val raw = db.writableDatabase
        fun seed(account: String, path: String, name: String, isDir: Int, scanned: Long) {
            raw.insert("remote_inventory", null, ContentValues().apply {
                put("account_url", account); put("path", path); put("name", name)
                put("is_dir", isDir); put("size", 10L); put("modified", "2026-12-01")
                put("mime", "application/octet-stream"); put("scanned", scanned)
            })
        }
        val account = "https://account.example"
        // Only under twin spellings, with a padded file name.
        seed(" https://account.example/ ", "//Movies//new.mkv", " new.mkv ", 0, 300L)
        // Twin of the same file, older sighting: collapses, newest wins.
        seed(account, "/Movies/new.mkv", "new.mkv", 0, 100L)
        seed(account, "/Movies/old.mp4", "old.mp4", 0, 200L)
        seed(account, "/Movies/notes.srt", "notes.srt", 0, 400L)
        seed(account, "/Movies/folder.mkv", "folder.mkv", 1, 500L)
        seed("https://other.example", "/private.mkv", "private.mkv", 0, 600L)

        assertEquals(
            listOf("/Movies/new.mkv", "/Movies/old.mp4"),
            db.recentRemoteVideos(" https://account.example/ ").map { it.path }
        )
        assertEquals(
            listOf("/Movies/new.mkv"),
            db.recentRemoteVideos(account, limit = 1).map { it.path }
        )
        assertEquals(emptyList<String>(), db.recentRemoteVideos("  ").map { it.path })
    }

    @Test
    fun remoteInventorySeesStoredTwinSpellingsCanonicalWins() {
        val db = db()
        val raw = db.writableDatabase
        fun seed(account: String, path: String, name: String, size: Long) {
            raw.insert("remote_inventory", null, ContentValues().apply {
                put("account_url", account); put("path", path); put("name", name)
                put("is_dir", 0); put("size", size); put("modified", "2026-12-01")
                put("mime", "application/octet-stream"); put("scanned", 100L)
            })
        }
        val account = "https://account.example"
        // Only under a twin account spelling, with a twin path spelling.
        seed(" https://account.example/ ", "//Movies//only-twin.mkv", "only-twin.mkv", 10L)
        // Twin pair: the canonical spelling's row wins.
        seed(" https://account.example/ ", "/Movies/pair.mkv", "pair.mkv", 999L)
        seed(account, "/Movies/pair.mkv", "pair.mkv", 20L)
        seed("https://other.example", "/private.mkv", "private.mkv", 30L)

        val inventory = db.remoteInventory(" https://account.example/ ")
        assertEquals(
            listOf("/Movies/only-twin.mkv", "/Movies/pair.mkv"),
            inventory.map { it.path }.sorted()
        )
        assertEquals(20L, inventory.single { it.path == "/Movies/pair.mkv" }.size)
        // The public list and the counter now agree.
        assertEquals(db.remoteCount(account), inventory.size)
        assertEquals(emptyList<String>(), db.remoteInventory("  ").map { it.path })
    }

    @Test
    fun removeRemoteInventoryReachesStoredTwinSpellings() {
        val db = db()
        val raw = db.writableDatabase
        fun seed(account: String, path: String) {
            raw.insert("remote_inventory", null, ContentValues().apply {
                put("account_url", account); put("path", path)
                put("name", path.substringAfterLast('/')); put("is_dir", 0)
                put("size", 10L); put("modified", "2026-12-01")
                put("mime", "application/octet-stream"); put("scanned", 100L)
            })
        }
        val account = "https://account.example"
        seed(" https://account.example/ ", "//Movies//gone.mkv")
        seed(account, "/Movies/./gone.mkv")
        seed(account, "/Movies/kept.mkv")
        seed(account, "/Series/ep1.mkv")
        seed(account, "Series/nested/ep2.mkv")
        seed(account, "/Series2/ep3.mkv")
        seed("https://other.example", "/Movies/gone.mkv")

        // Single removal reaches both twin spellings, nothing else.
        db.removeRemoteInventory(account, "/Movies/gone.mkv")
        assertEquals(
            listOf("/Movies/kept.mkv", "/Series/ep1.mkv", "/Series/nested/ep2.mkv", "/Series2/ep3.mkv"),
            db.remoteInventory(account).map { it.path }.sorted()
        )
        // Tree removal reaches the relative-spelling child but not
        // the sibling folder sharing the name prefix.
        db.removeRemoteInventoryTree(" https://account.example/ ", "/Series/")
        assertEquals(
            listOf("/Movies/kept.mkv", "/Series2/ep3.mkv"),
            db.remoteInventory(account).map { it.path }.sorted()
        )
        // Blank identity removes nothing; the other account is intact.
        db.removeRemoteInventory("  ", "/Movies/kept.mkv")
        db.removeRemoteInventoryTree(account, "  ")
        assertEquals(2, db.remoteCount(account))
        assertEquals(1, db.remoteCount("https://other.example"))
    }

    @Test
    fun hostCaseAndDefaultPortSpellingsAreTheSameAccount() {
        val db = db()
        val raw = db.writableDatabase
        fun seed(account: String, path: String, scanned: Long) {
            raw.insert("remote_inventory", null, ContentValues().apply {
                put("account_url", account); put("path", path)
                put("name", path.substringAfterLast('/')); put("is_dir", 0)
                put("size", 10L); put("modified", "2026-12-01")
                put("mime", "video/x-matroska"); put("scanned", scanned)
            })
        }
        // Stored only under host-case / default-port spellings.
        seed("https://ACCOUNT.example:443/", "/Movies/only.mkv", 200L)
        seed("HTTPS://account.example", "/Movies/second.mkv", 100L)
        seed("https://account.example:8443", "/Movies/other-port.mkv", 300L)

        val account = "https://account.example"
        assertEquals(
            listOf("/Movies/only.mkv", "/Movies/second.mkv"),
            db.remoteInventory(account).map { it.path }.sorted()
        )
        assertEquals(2, db.remoteCount("https://Account.Example:443/"))
        assertEquals(
            listOf("/Movies/only.mkv", "/Movies/second.mkv"),
            db.recentRemoteVideos(account).map { it.path }
        )
        // Removal and clear reach those spellings; the other port stays.
        db.removeRemoteInventory(account, "/Movies/only.mkv")
        assertEquals(1, db.remoteCount(account))
        db.clearRemoteInventory("https://ACCOUNT.example/")
        assertEquals(0, db.remoteCount(account))
        assertEquals(1, db.remoteCount("https://account.example:8443"))
    }

    @Test
    fun scanAndIndexTablesShareTheAccountIdentity() {
        val db = db()
        val raw = db.writableDatabase
        val account = "https://account.example"
        val spelling = "https://ACCOUNT.example:443/"
        raw.insert("scan_runs", null, ContentValues().apply {
            put("account_url", spelling); put("mode", "FULL")
            put("started", 1_000L); put("status", "Running")
        })
        raw.insert("remote_inventory", null, ContentValues().apply {
            put("account_url", spelling); put("path", "/Movies/a.mkv")
            put("name", "a.mkv"); put("is_dir", 0); put("size", 10L)
            put("modified", "2026-12-01"); put("scanned", 100L)
        })
        raw.insert("temporary_scan", null, ContentValues().apply {
            put("account_url", spelling); put("path", "/Movies/a.mkv")
            put("name", "a.mkv"); put("is_dir", 0); put("size", 10L)
            put("modified", "2026-12-01")
        })
        raw.insert("operation_queue", null, ContentValues().apply {
            put("id", 1L); put("type", "COPY"); put("status", "Waiting")
            put("account_scope_known", 1)
        })
        raw.insert("operation_accounts", null, ContentValues().apply {
            put("operation_id", 1L); put("account_url", spelling)
        })

        // The active scan, temporary library and operation all belong
        // to the canonical account, so index deletion is refused.
        assertTrue(db.hasActiveScan(account))
        assertEquals(1, db.temporaryScan(account).size)
        assertEquals(1, db.operationCountForAccount(account))
        try {
            db.clearRemoteIndex(account)
            fail("clearRemoteIndex must refuse while a scan is active")
        } catch (expected: IllegalStateException) {
            // expected
        }

        raw.execSQL("UPDATE scan_runs SET status='Completed',finished=2000")
        db.clearRemoteIndex("https://Account.Example/")
        assertEquals(0, db.remoteCount(account))
        assertEquals(0, db.temporaryScan(account).size)
        assertNull(db.lastScan(account))
    }
}
