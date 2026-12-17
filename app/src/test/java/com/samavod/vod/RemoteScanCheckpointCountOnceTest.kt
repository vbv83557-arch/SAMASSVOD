package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Guards reading the checkpoint count once per folder: progress counts and
 * the published inventory must match the per-page re-read behaviour.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RemoteScanCheckpointCountOnceTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun multiFolderScanReportsCumulativeCountsPerFolder() {
        val db = ScanDatabase(context).also { database = it }
        val account = "https://scan.example"
        val folderA = FileItem("A", "/A", true, 0, "2026-12-01T00:00:00Z")
        val folderB = FileItem("B", "/B", true, 0, "2026-12-01T00:00:00Z")
        val listings = mapOf(
            "/" to listOf(folderA, folderB, FileItem("root.mp4", "/root.mp4", false, 10, "2026-12-01")),
            "/A" to listOf(
                FileItem("a1.mp4", "/A/a1.mp4", false, 10, "2026-12-01"),
                FileItem("a2.mp4", "/A/a2.mp4", false, 10, "2026-12-01")
            ),
            "/B" to listOf(FileItem("b1.mp4", "/B/b1.mp4", false, 10, "2026-12-01"))
        )
        val api = OpenListApi(ConnectionConfig(account, "token"))
        val repository = OpenListRepository(api, CacheManager(context, db), account)
        val scanner = RemoteLibraryScanner(account, repository, db) { path, _, _, _, _ ->
            val items = listings[path]
            if (items == null) ApiResult.Failure("unexpected path $path")
            else ApiResult.Success(DirectoryPage(path, items, items.size, false))
        }

        val progress = mutableListOf<Pair<Int, String>>()
        val found = scanner.scan(root = "/", mode = "FULL", runId = 47L) { count, path ->
            progress += count to path
        }

        assertEquals(
            listOf("/A", "/A/a1.mp4", "/A/a2.mp4", "/B", "/B/b1.mp4", "/root.mp4"),
            found.map { it.path }.sorted()
        )
        // Root records 3 rows, then /A adds 2 and /B adds 1.
        assertEquals(listOf(3 to "/", 5 to "/A", 6 to "/B"), progress)
        assertEquals(6, db.remoteInventory(account).size)
    }
}
