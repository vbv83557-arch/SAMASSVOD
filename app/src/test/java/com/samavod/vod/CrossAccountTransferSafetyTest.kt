package com.samavod.vod

import android.content.Context
import com.sun.net.httpserver.HttpServer
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CrossAccountTransferSafetyTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val servers = mutableListOf<TransferServer>()
    private var database: ScanDatabase? = null

    @After fun cleanup() {
        servers.forEach { it.close() }
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    private fun fixture(source: TransferServer, target: TransferServer): CrossAccountTransfer {
        val db = database ?: ScanDatabase(context).also { database = it }
        val cache = CacheManager(context, db)
        return CrossAccountTransfer(
            OpenListRepository(OpenListApi(ConnectionConfig(source.baseUrl)), cache, source.baseUrl),
            OpenListApi(ConnectionConfig(source.baseUrl)),
            OpenListRepository(OpenListApi(ConnectionConfig(target.baseUrl)), cache, target.baseUrl),
            OpenListApi(ConnectionConfig(target.baseUrl))
        )
    }

    @Test
    fun cancellationAfterCopyBeforeMoveDeleteRetainsSource() {
        val source = server()
        val target = server()
        val payload = byteArrayOf(1, 2, 3, 4)
        source.files["/movie.mkv"] = payload
        target.directories += "/destination"
        val cancelled = AtomicBoolean(false)
        target.afterGet = { cancelled.set(true) }
        val statuses = mutableListOf<CrossAccountTransfer.ItemStatus>()

        var failure: Throwable? = null
        try {
            fixture(source, target).transferPaths(
                listOf(CrossAccountTransfer.PathEntry(FileItem("movie.mkv", "/movie.mkv", false, payload.size.toLong(), ""), "/", "/destination")),
                move = true,
                isCancelled = { cancelled.get() },
                progress = {},
                onItemStatus = { _, status, _ -> statuses += status }
            )
        } catch (error: Throwable) {
            failure = error
        }

        assertNotNull("Cancellation after upload must stop before deleting the source", failure)
        assertTrue(source.files.containsKey("/movie.mkv"))
        assertEquals(0, source.deleteCount.get())
        assertEquals(listOf(CrossAccountTransfer.ItemStatus.CANCELLED), statuses)
    }

    @Test
    fun skipConflictDoesNotDownloadOverwriteOrDeleteSource() {
        val source = server()
        val target = server()
        source.files["/movie.mkv"] = byteArrayOf(1, 2, 3)
        target.directories += "/destination"
        target.files["/destination/movie.mkv"] = byteArrayOf(9, 9)
        val statuses = mutableListOf<CrossAccountTransfer.ItemStatus>()

        fixture(source, target).transferPaths(
            listOf(CrossAccountTransfer.PathEntry(FileItem("movie.mkv", "/movie.mkv", false, 3, ""), "/", "/destination")),
            move = true,
            isCancelled = { false },
            progress = {},
            conflictResolver = { _, _ -> TransferConflictDecision(TransferConflictAction.SKIP) },
            onItemStatus = { _, status, _ -> statuses += status }
        )

        assertEquals(0, source.downloadCount.get())
        assertEquals(0, source.deleteCount.get())
        assertArrayEquals(byteArrayOf(9, 9), target.files["/destination/movie.mkv"])
        assertTrue(source.files.containsKey("/movie.mkv"))
        assertEquals(listOf(CrossAccountTransfer.ItemStatus.SKIPPED), statuses)
    }

    @Test
    fun ambiguousCaseVariantDestinationStopsMoveBeforeAnyMutation() {
        val source = server()
        val target = server()
        source.files["/movie.mkv"] = byteArrayOf(1, 2, 3)
        target.directories += "/destination"
        // A case-sensitive backend can hold both spellings at once. Acting on
        // only the first case-insensitive match would replace/verify against
        // one of them, leave the other behind, then delete the source.
        target.files["/destination/Movie.mkv"] = byteArrayOf(9, 9)
        target.files["/destination/movie.mkv"] = byteArrayOf(8, 8, 8)
        val statuses = mutableListOf<CrossAccountTransfer.ItemStatus>()
        var resolverCalls = 0

        var failure: Throwable? = null
        try {
            fixture(source, target).transferPaths(
                listOf(CrossAccountTransfer.PathEntry(FileItem("movie.mkv", "/movie.mkv", false, 3, ""), "/", "/destination")),
                move = true,
                isCancelled = { false },
                progress = {},
                conflictResolver = { _, _ ->
                    resolverCalls++
                    TransferConflictDecision(TransferConflictAction.REPLACE, confirmed = true)
                },
                onItemStatus = { _, status, _ -> statuses += status }
            )
        } catch (error: Throwable) {
            failure = error
        }

        assertTrue(failure?.message.orEmpty().contains("ambiguous"))
        assertEquals(0, resolverCalls)
        assertEquals(0, source.downloadCount.get())
        assertEquals(0, source.deleteCount.get())
        assertEquals(0, target.deleteCount.get())
        assertTrue(source.files.containsKey("/movie.mkv"))
        assertArrayEquals(byteArrayOf(9, 9), target.files["/destination/Movie.mkv"])
        assertArrayEquals(byteArrayOf(8, 8, 8), target.files["/destination/movie.mkv"])
        assertEquals(listOf(CrossAccountTransfer.ItemStatus.FAILED), statuses)
    }

    @Test
    fun renameConflictCopiesToNewUniqueNameAndPreservesBothFiles() {
        val source = server()
        val target = server()
        val payload = byteArrayOf(1, 2, 3)
        source.files["/movie.mkv"] = payload
        target.directories += "/destination"
        target.files["/destination/movie.mkv"] = byteArrayOf(9, 9)

        fixture(source, target).transferPaths(
            listOf(CrossAccountTransfer.PathEntry(FileItem("movie.mkv", "/movie.mkv", false, payload.size.toLong(), ""), "/", "/destination")),
            move = false,
            isCancelled = { false },
            progress = {},
            conflictResolver = { _, _ -> TransferConflictDecision(TransferConflictAction.RENAME, newName = "movie-copy.mkv") }
        )

        assertArrayEquals(byteArrayOf(9, 9), target.files["/destination/movie.mkv"])
        assertArrayEquals(payload, target.files["/destination/movie-copy.mkv"])
        assertEquals(1, source.downloadCount.get())
    }

    @Test
    fun confirmedReplaceUsesBackupAndRemovesBackupOnlyAfterVerifiedCopy() {
        val source = server()
        val target = server()
        val payload = byteArrayOf(1, 2, 3, 4)
        source.files["/movie.mkv"] = payload
        target.directories += "/destination"
        target.files["/destination/movie.mkv"] = byteArrayOf(9, 9)

        fixture(source, target).transferPaths(
            listOf(CrossAccountTransfer.PathEntry(FileItem("movie.mkv", "/movie.mkv", false, payload.size.toLong(), ""), "/", "/destination")),
            move = false,
            isCancelled = { false },
            progress = {},
            conflictResolver = { _, _ -> TransferConflictDecision(TransferConflictAction.REPLACE, confirmed = true) }
        )

        assertArrayEquals(payload, target.files["/destination/movie.mkv"])
        assertFalse(target.files.keys.any { it.contains(".samavod-backup-") })
    }

    @Test
    fun failedReplacementRestoresPreviousDestinationAndRetainsSource() {
        val source = server()
        val target = server()
        val oldDestination = byteArrayOf(8, 8, 8)
        source.files["/movie.mkv"] = byteArrayOf(1, 2, 3, 4)
        target.directories += "/destination"
        target.files["/destination/movie.mkv"] = oldDestination
        target.failUpload = true

        var failure: Throwable? = null
        try {
            fixture(source, target).transferPaths(
                listOf(CrossAccountTransfer.PathEntry(FileItem("movie.mkv", "/movie.mkv", false, 4, ""), "/", "/destination")),
                move = true,
                isCancelled = { false },
                progress = {},
                conflictResolver = { _, _ -> TransferConflictDecision(TransferConflictAction.REPLACE, confirmed = true) }
            )
        } catch (error: Throwable) {
            failure = error
        }

        assertNotNull(failure)
        assertArrayEquals(oldDestination, target.files["/destination/movie.mkv"])
        assertFalse(target.files.keys.any { it.contains(".samavod-backup-") })
        assertTrue(source.files.containsKey("/movie.mkv"))
        assertEquals(0, source.deleteCount.get())
    }


    @Test
    fun backupCleanupFailureKeepsVerifiedReplacementAndPreservedBackup() {
        val source = server()
        val target = server()
        val payload = byteArrayOf(1, 2, 3, 4)
        val oldDestination = byteArrayOf(9, 9)
        source.files["/movie.mkv"] = payload
        target.directories += "/destination"
        target.files["/destination/movie.mkv"] = oldDestination
        target.failDelete = true
        val statuses = mutableListOf<CrossAccountTransfer.ItemStatus>()

        var failure: Throwable? = null
        try {
            fixture(source, target).transferPaths(
                listOf(CrossAccountTransfer.PathEntry(FileItem("movie.mkv", "/movie.mkv", false, payload.size.toLong(), ""), "/", "/destination")),
                move = true,
                isCancelled = { false },
                progress = {},
                conflictResolver = { _, _ -> TransferConflictDecision(TransferConflictAction.REPLACE, confirmed = true) },
                onItemStatus = { _, status, _ -> statuses += status }
            )
        } catch (error: Throwable) {
            failure = error
        }

        assertNotNull(failure)
        // The verified replacement is kept; cleanup failure must not roll it back.
        assertArrayEquals(payload, target.files["/destination/movie.mkv"])
        val backupKey = target.files.keys.single { it.contains(".samavod-backup-") }
        assertArrayEquals(oldDestination, target.files[backupKey])
        assertTrue(source.files.containsKey("/movie.mkv"))
        assertEquals(0, source.deleteCount.get())
        assertEquals(listOf(CrossAccountTransfer.ItemStatus.PARTIAL), statuses)
    }

    @Test
    fun skippedNestedConflictMakesMovePartialAndRetainsWholeSourceFolder() {
        val source = server()
        val target = server()
        val payload = byteArrayOf(2, 4, 6)
        source.directories += "/Series"
        source.files["/Series/episode.mkv"] = payload
        target.directories += "/destination"
        target.afterMkdir = { target.files["/destination/Series/episode.mkv"] = byteArrayOf(9, 9) }
        val statuses = mutableListOf<CrossAccountTransfer.ItemStatus>()

        fixture(source, target).transferPaths(
            listOf(CrossAccountTransfer.PathEntry(FileItem("Series", "/Series", true, 0, ""), "/", "/destination")),
            move = true,
            isCancelled = { false },
            progress = {},
            conflictResolver = { _, _ -> TransferConflictDecision(TransferConflictAction.SKIP) },
            onItemStatus = { _, status, _ -> statuses += status }
        )

        assertTrue("A partially copied directory must remain at source", source.files.containsKey("/Series/episode.mkv"))
        assertTrue("The source directory must remain", "/Series" in source.directories)
        assertEquals(listOf(CrossAccountTransfer.ItemStatus.PARTIAL), statuses)
    }

    @Test
    fun caseVariantSiblingsStopPartialAndRetainBothOriginals() {
        val source = server()
        val target = server()
        source.directories += "/Series"
        source.files["/Series/Movie.mkv"] = byteArrayOf(1, 1, 1)
        source.files["/Series/movie.mkv"] = byteArrayOf(2, 2)
        target.directories += "/destination"
        val statuses = mutableListOf<CrossAccountTransfer.ItemStatus>()

        var failure: Throwable? = null
        try {
            fixture(source, target).transferPaths(
                listOf(CrossAccountTransfer.PathEntry(FileItem("Series", "/Series", true, 0, ""), "/", "/destination")),
                move = true,
                isCancelled = { false },
                progress = {},
                // Even a confirmed bulk REPLACE must not let one sibling
                // overwrite the other sibling's fresh copy.
                conflictResolver = { _, _ -> TransferConflictDecision(TransferConflictAction.REPLACE, confirmed = true) },
                onItemStatus = { _, status, _ -> statuses += status }
            )
        } catch (error: Throwable) {
            failure = error
        }

        assertNotNull("Case-variant siblings must stop the transfer", failure)
        assertEquals(listOf(CrossAccountTransfer.ItemStatus.PARTIAL), statuses)
        assertTrue(source.files.containsKey("/Series/Movie.mkv"))
        assertTrue(source.files.containsKey("/Series/movie.mkv"))
        assertEquals(0, source.deleteCount.get())
        assertEquals(0, source.downloadCount.get())
        val copied = listOf("/destination/Series/Movie.mkv", "/destination/Series/movie.mkv")
            .count { target.files.containsKey(it) }
        assertEquals("Duplicate-listing guard stops before either sibling is copied", 0, copied)
    }

    @Test
    fun sourceFolderChangedDuringCopyMakesMovePartialAndRetainsSource() {
        val source = server()
        val target = server()
        val payload = byteArrayOf(2, 4, 6)
        source.directories += "/Series"
        source.files["/Series/episode.mkv"] = payload
        target.directories += "/destination"
        // A new episode lands in the source folder while copying: it was
        // never copied, so deleting the source would lose it.
        target.afterUpload = { source.files["/Series/late.mkv"] = byteArrayOf(7) }
        val statuses = mutableListOf<CrossAccountTransfer.ItemStatus>()

        fixture(source, target).transferPaths(
            listOf(CrossAccountTransfer.PathEntry(FileItem("Series", "/Series", true, 0, ""), "/", "/destination")),
            move = true,
            isCancelled = { false },
            progress = {},
            onItemStatus = { _, status, _ -> statuses += status }
        )

        assertEquals(listOf(CrossAccountTransfer.ItemStatus.PARTIAL), statuses)
        assertTrue("Changed source folder must be retained", "/Series" in source.directories)
        assertTrue(source.files.containsKey("/Series/episode.mkv"))
        assertTrue(source.files.containsKey("/Series/late.mkv"))
        assertArrayEquals(payload, target.files["/destination/Series/episode.mkv"])
        assertEquals(0, source.deleteCount.get())
    }

    @Test
    fun cancellationMarksRemainingBatchItemsNotAttempted() {
        val source = server()
        val target = server()
        val statuses = mutableListOf<CrossAccountTransfer.ItemStatus>()

        var failure: Throwable? = null
        try {
            fixture(source, target).transferPaths(
                listOf(
                    CrossAccountTransfer.PathEntry(FileItem("one.mkv", "/one.mkv", false, 1, ""), "/", "/destination"),
                    CrossAccountTransfer.PathEntry(FileItem("two.mkv", "/two.mkv", false, 1, ""), "/", "/destination")
                ),
                move = false,
                isCancelled = { true },
                progress = {},
                onItemStatus = { _, status, _ -> statuses += status }
            )
        } catch (error: Throwable) {
            failure = error
        }

        assertNotNull(failure)
        assertEquals(
            listOf(CrossAccountTransfer.ItemStatus.CANCELLED, CrossAccountTransfer.ItemStatus.NOT_ATTEMPTED),
            statuses
        )
        assertEquals(0, source.downloadCount.get())
        assertEquals(0, source.deleteCount.get())
    }


    @Test
    fun cancelConflictLeavesDestinationAndSourceUntouched() {
        val source = server()
        val target = server()
        source.files["/movie.mkv"] = byteArrayOf(1, 2, 3)
        target.directories += "/destination"
        target.files["/destination/movie.mkv"] = byteArrayOf(9, 9)
        val statuses = mutableListOf<CrossAccountTransfer.ItemStatus>()

        var failure: Throwable? = null
        try {
            fixture(source, target).transferPaths(
                listOf(CrossAccountTransfer.PathEntry(FileItem("movie.mkv", "/movie.mkv", false, 3, ""), "/", "/destination")),
                move = true,
                isCancelled = { false },
                progress = {},
                conflictResolver = { _, _ -> TransferConflictDecision(TransferConflictAction.CANCEL) },
                onItemStatus = { _, status, _ -> statuses += status }
            )
        } catch (error: Throwable) {
            failure = error
        }

        assertNotNull(failure)
        assertEquals(0, source.downloadCount.get())
        assertEquals(0, source.deleteCount.get())
        assertTrue(source.files.containsKey("/movie.mkv"))
        assertArrayEquals(byteArrayOf(9, 9), target.files["/destination/movie.mkv"])
        assertEquals(listOf(CrossAccountTransfer.ItemStatus.CANCELLED), statuses)
    }


    @Test
    fun mismatchedSourceParentIsRejectedBeforeAnyDestinationMutation() {
        val source = server()
        val target = server()
        source.files["/movie.mkv"] = byteArrayOf(1, 2, 3)
        var failure: Throwable? = null

        try {
            fixture(source, target).transferPaths(
                listOf(CrossAccountTransfer.PathEntry(FileItem("movie.mkv", "/movie.mkv", false, 3, ""), "/wrong-parent", "/new/destination")),
                move = true,
                isCancelled = { false },
                progress = {}
            )
        } catch (error: Throwable) {
            failure = error
        }

        assertNotNull(failure)
        assertTrue(source.files.containsKey("/movie.mkv"))
        assertEquals(setOf("/"), target.directories)
        assertTrue(target.files.isEmpty())
        assertEquals(0, source.deleteCount.get())
    }

    @Test
    fun failedItemAndRemainingBatchItemsReceiveDistinctStatuses() {
        val source = server()
        val target = server()
        val statuses = mutableListOf<CrossAccountTransfer.ItemStatus>()

        var failure: Throwable? = null
        try {
            fixture(source, target).transferPaths(
                listOf(
                    CrossAccountTransfer.PathEntry(FileItem("missing.mkv", "/missing.mkv", false, 1, ""), "/", "/destination"),
                    CrossAccountTransfer.PathEntry(FileItem("later.mkv", "/later.mkv", false, 1, ""), "/", "/destination")
                ),
                move = false,
                isCancelled = { false },
                progress = {},
                onItemStatus = { _, status, _ -> statuses += status }
            )
        } catch (error: Throwable) {
            failure = error
        }

        assertNotNull(failure)
        assertEquals(
            listOf(CrossAccountTransfer.ItemStatus.FAILED, CrossAccountTransfer.ItemStatus.NOT_ATTEMPTED),
            statuses
        )
        assertEquals(0, target.files.size)
        assertEquals(0, source.deleteCount.get())
    }


    @Test
    fun partialDirectoryReplacementRestoresPreviousDestinationWhenNestedItemIsSkipped() {
        val source = server()
        val target = server()
        source.directories += "/Series"
        source.files["/Series/episode.mkv"] = byteArrayOf(1, 2, 3)
        target.directories += "/destination"
        target.directories += "/destination/Series"
        target.files["/destination/Series/old.mkv"] = byteArrayOf(8, 8)
        target.afterMkdir = { target.files["/destination/Series/episode.mkv"] = byteArrayOf(9, 9) }
        val statuses = mutableListOf<CrossAccountTransfer.ItemStatus>()

        fixture(source, target).transferPaths(
            listOf(CrossAccountTransfer.PathEntry(FileItem("Series", "/Series", true, 0, ""), "/", "/destination")),
            move = true,
            isCancelled = { false },
            progress = {},
            conflictResolver = { item, _ ->
                if (item.isDirectory) TransferConflictDecision(TransferConflictAction.REPLACE, confirmed = true)
                else TransferConflictDecision(TransferConflictAction.SKIP)
            },
            onItemStatus = { _, status, _ -> statuses += status }
        )

        assertTrue("Previous destination child must be restored", target.files.containsKey("/destination/Series/old.mkv"))
        assertFalse("Partial replacement child must not replace the old folder", target.files.containsKey("/destination/Series/episode.mkv"))
        assertFalse("No backup directory should remain", target.directories.any { it.contains(".samavod-backup-") })
        assertTrue("Source folder must remain after partial replacement", source.files.containsKey("/Series/episode.mkv"))
        assertEquals(listOf(CrossAccountTransfer.ItemStatus.PARTIAL), statuses)
    }

    @Test
    fun failedFirstTimeUploadIsReportedPartialAndSourceRemains() {
        val source = server()
        val target = server()
        val payload = byteArrayOf(1, 2, 3, 4)
        source.files["/movie.mkv"] = payload
        target.directories += "/destination"
        target.failUpload = true
        val statuses = mutableListOf<CrossAccountTransfer.ItemStatus>()

        var failure: Throwable? = null
        try {
            fixture(source, target).transferPaths(
                listOf(CrossAccountTransfer.PathEntry(FileItem("movie.mkv", "/movie.mkv", false, payload.size.toLong(), ""), "/", "/destination")),
                move = true,
                isCancelled = { false },
                progress = {},
                onItemStatus = { _, status, _ -> statuses += status }
            )
        } catch (error: Throwable) {
            failure = error
        }

        assertNotNull(failure)
        assertTrue(source.files.containsKey("/movie.mkv"))
        assertTrue("Partial destination is retained but must not be reported complete", (target.files["/destination/movie.mkv"]?.size ?: payload.size) < payload.size)
        assertEquals(listOf(CrossAccountTransfer.ItemStatus.PARTIAL), statuses)
    }

    @Test
    fun midUploadCancellationRetainsSourceAndReportsCancelledPartialDestination() {
        val source = server()
        val target = server()
        val payload = ByteArray(1024 * 1024) { (it % 127).toByte() }
        source.files["/movie.mkv"] = payload
        target.directories += "/destination"
        val cancelled = AtomicBoolean(false)
        source.afterDownloadChunk = { cancelled.set(true) }
        val statuses = mutableListOf<CrossAccountTransfer.ItemStatus>()

        var failure: Throwable? = null
        try {
            fixture(source, target).transferPaths(
                listOf(CrossAccountTransfer.PathEntry(FileItem("movie.mkv", "/movie.mkv", false, payload.size.toLong(), ""), "/", "/destination")),
                move = true,
                isCancelled = { cancelled.get() },
                progress = {},
                onItemStatus = { _, status, _ -> statuses += status }
            )
        } catch (error: Throwable) {
            failure = error
        }

        assertNotNull(failure)
        assertTrue(source.files.containsKey("/movie.mkv"))
        assertTrue(statuses.single() == CrossAccountTransfer.ItemStatus.CANCELLED)
        assertTrue("Any retained destination must be visibly incomplete", (target.files["/destination/movie.mkv"]?.size ?: 0) < payload.size)
    }

    @Test
    fun matchingHashesAreComparedWhenBothSidesExposeThem() {
        val source = server()
        val target = server()
        val payload = byteArrayOf(3, 2, 1)
        source.files["/movie.mkv"] = payload
        target.directories += "/destination"
        target.hashOnUpload = """{"md5":"same","sha1":"same-too"}"""

        fixture(source, target).transferPaths(
            listOf(CrossAccountTransfer.PathEntry(FileItem("movie.mkv", "/movie.mkv", false, 3, "", 0, """{"sha1":"same-too","md5":"same"}"""), "/", "/destination")),
            move = false,
            isCancelled = { false },
            progress = {}
        )

        assertArrayEquals(payload, target.files["/destination/movie.mkv"])
    }


    @Test
    fun matchingCommonHashIsAcceptedWhenOtherSideHasAnAdditionalAlgorithm() {
        val source = server()
        val target = server()
        val payload = byteArrayOf(7, 8, 9)
        source.files["/movie.mkv"] = payload
        target.directories += "/destination"
        target.hashOnUpload = """{"md5":"abc123"}"""

        fixture(source, target).transferPaths(
            listOf(CrossAccountTransfer.PathEntry(
                FileItem("movie.mkv", "/movie.mkv", false, payload.size.toLong(), "", 0, """{"md5":"ABC123","sha1":"extra-source-only"}"""),
                "/", "/destination"
            )),
            move = false,
            isCancelled = { false },
            progress = {}
        )

        assertArrayEquals(payload, target.files["/destination/movie.mkv"])
    }

    @Test
    fun mismatchingHashesFailVerificationAndRetainSource() {
        val source = server()
        val target = server()
        val payload = byteArrayOf(3, 2, 1)
        source.files["/movie.mkv"] = payload
        target.directories += "/destination"
        target.hashOnUpload = """{"md5":"different"}"""
        val statuses = mutableListOf<CrossAccountTransfer.ItemStatus>()

        var failure: Throwable? = null
        try {
            fixture(source, target).transferPaths(
                listOf(CrossAccountTransfer.PathEntry(FileItem("movie.mkv", "/movie.mkv", false, 3, "", 0, """{"md5":"expected"}"""), "/", "/destination")),
                move = true,
                isCancelled = { false },
                progress = {},
                onItemStatus = { _, status, _ -> statuses += status }
            )
        } catch (error: Throwable) {
            failure = error
        }

        assertNotNull(failure)
        assertTrue(source.files.containsKey("/movie.mkv"))
        assertEquals(listOf(CrossAccountTransfer.ItemStatus.PARTIAL), statuses)
    }

    @Test
    fun twinSpelledHashesAreComparedNotSkipped() {
        val source = server()
        val target = server()
        val payload = byteArrayOf(3, 2, 1)
        source.files["/movie.mkv"] = payload
        target.directories += "/destination"
        // Destination spells it {"sha-256": "<digest>"}; the source
        // row carries the prefixed bare spelling of the same digest.
        target.hashOnUpload = JSONObject().put("sha-256", "a".repeat(64)).toString()

        fixture(source, target).transferPaths(
            listOf(CrossAccountTransfer.PathEntry(
                FileItem("movie.mkv", "/movie.mkv", false, 3, "", 0, "SHA-256:" + "A".repeat(64)),
                "/", "/destination"
            )),
            move = true,
            isCancelled = { false },
            progress = {}
        )

        assertArrayEquals(payload, target.files["/destination/movie.mkv"])
        assertFalse(source.files.containsKey("/movie.mkv"))
    }

    @Test
    fun twinSpelledHashMismatchFailsVerificationAndRetainsSource() {
        val source = server()
        val target = server()
        val payload = byteArrayOf(3, 2, 1)
        source.files["/movie.mkv"] = payload
        target.directories += "/destination"
        // Same algorithm, different digest, spelled differently on
        // each side: this must be a hash mismatch, not a silent
        // size-only pass that deletes the source on a move.
        target.hashOnUpload = JSONObject().put("sha-256", "b".repeat(64)).toString()
        val statuses = mutableListOf<CrossAccountTransfer.ItemStatus>()

        var failure: Throwable? = null
        try {
            fixture(source, target).transferPaths(
                listOf(CrossAccountTransfer.PathEntry(
                    FileItem(
                        "movie.mkv", "/movie.mkv", false, 3, "", 0,
                        JSONObject().put("algorithm", "SHA-256")
                            .put("digest", "a".repeat(64)).toString()
                    ),
                    "/", "/destination"
                )),
                move = true,
                isCancelled = { false },
                progress = {},
                onItemStatus = { _, status, _ -> statuses += status }
            )
        } catch (error: Throwable) {
            failure = error
        }

        assertNotNull(failure)
        assertTrue(source.files.containsKey("/movie.mkv"))
        assertEquals(listOf(CrossAccountTransfer.ItemStatus.PARTIAL), statuses)
    }

    @Test
    fun sourceDeleteFailureIsReportedAndSourceRemainsAvailable() {
        val source = server()
        val target = server()
        val payload = byteArrayOf(1, 2, 3)
        source.files["/movie.mkv"] = payload
        source.failDelete = true
        target.directories += "/destination"
        val statuses = mutableListOf<CrossAccountTransfer.ItemStatus>()

        var failure: Throwable? = null
        try {
            fixture(source, target).transferPaths(
                listOf(CrossAccountTransfer.PathEntry(FileItem("movie.mkv", "/movie.mkv", false, 3, ""), "/", "/destination")),
                move = true,
                isCancelled = { false },
                progress = {},
                onItemStatus = { _, status, _ -> statuses += status }
            )
        } catch (error: Throwable) {
            failure = error
        }

        assertNotNull(failure)
        assertTrue(source.files.containsKey("/movie.mkv"))
        assertArrayEquals(payload, target.files["/destination/movie.mkv"])
        assertEquals(listOf(CrossAccountTransfer.ItemStatus.FAILED), statuses)
    }


    @Test
    fun deleteThatSucceededButReportedFailureIgnoresCaseVariantSibling() {
        val source = server()
        val target = server()
        val payload = byteArrayOf(1, 2, 3)
        val sibling = byteArrayOf(9, 9)
        source.files["/Movie.mkv"] = payload
        source.files["/movie.mkv"] = sibling
        source.deleteButReportFailure = true
        target.directories += "/destination"
        val statuses = mutableListOf<CrossAccountTransfer.ItemStatus>()

        fixture(source, target).transferPaths(
            listOf(CrossAccountTransfer.PathEntry(FileItem("Movie.mkv", "/Movie.mkv", false, 3, ""), "/", "/destination")),
            move = true,
            isCancelled = { false },
            progress = {},
            onItemStatus = { _, status, _ -> statuses += status }
        )

        assertEquals(listOf(CrossAccountTransfer.ItemStatus.COMPLETED), statuses)
        assertFalse(source.files.containsKey("/Movie.mkv"))
        assertArrayEquals("Case-variant sibling is a different item and stays", sibling, source.files["/movie.mkv"])
        assertArrayEquals(payload, target.files["/destination/Movie.mkv"])
    }


    @Test
    fun sameSizeSourceReplacementDuringCopyIsNotDeletedOnMove() {
        val source = server()
        val target = server()
        source.files["/movie.mkv"] = byteArrayOf(1, 2, 3, 4)
        source.hashes["/movie.mkv"] = """{"md5":"copied"}"""
        target.directories += "/destination"
        // Another client replaces the source with different bytes of the
        // same size while the copy runs; only the hash betrays the swap.
        target.afterUpload = {
            source.files["/movie.mkv"] = byteArrayOf(9, 9, 9, 9)
            source.hashes["/movie.mkv"] = """{"md5":"replacement"}"""
        }
        val statuses = mutableListOf<CrossAccountTransfer.ItemStatus>()

        var failure: Throwable? = null
        try {
            fixture(source, target).transferPaths(
                listOf(CrossAccountTransfer.PathEntry(
                    FileItem("movie.mkv", "/movie.mkv", false, 4, "", 0, """{"md5":"copied"}"""),
                    "/", "/destination"
                )),
                move = true,
                isCancelled = { false },
                progress = {},
                onItemStatus = { _, status, _ -> statuses += status }
            )
        } catch (error: Throwable) {
            failure = error
        }

        assertNotNull(failure)
        assertArrayEquals(byteArrayOf(9, 9, 9, 9), source.files["/movie.mkv"])
        assertEquals(0, source.deleteCount.get())
        assertArrayEquals(byteArrayOf(1, 2, 3, 4), target.files["/destination/movie.mkv"])
        assertEquals(listOf(CrossAccountTransfer.ItemStatus.FAILED), statuses)
    }

    @Test
    fun nestedSourceParentAndMissingDestinationParentsAreHandledWithoutLosingSource() {
        val source = server()
        val target = server()
        val payload = byteArrayOf(4, 5, 6)
        source.directories += "/Movies"
        source.directories += "/Movies/Season 1"
        source.files["/Movies/Season 1/episode.mkv"] = payload

        fixture(source, target).transferPaths(
            listOf(CrossAccountTransfer.PathEntry(
                FileItem("episode.mkv", "/Movies/Season 1/episode.mkv", false, payload.size.toLong(), ""),
                "/Movies/Season 1",
                "/Archive/Series"
            )),
            move = true,
            isCancelled = { false },
            progress = {}
        )

        assertTrue("/Archive should be created as a missing parent", "/Archive" in target.directories)
        assertTrue("/Archive/Series should be created", "/Archive/Series" in target.directories)
        assertArrayEquals(payload, target.files["/Archive/Series/episode.mkv"])
        assertFalse("Source should be removed only after the verified copy", source.files.containsKey("/Movies/Season 1/episode.mkv"))
    }


    @Test
    fun destinationChangedAfterVerificationRetainsSourceOnMove() {
        val source = server()
        val target = server()
        val payload = byteArrayOf(1, 2, 3, 4)
        source.files["/movie.mkv"] = payload
        target.directories += "/destination"
        // Another client replaces the destination after copy verification
        // (the details GET) but before the move deletes the source.
        target.afterGet = { target.files["/destination/movie.mkv"] = byteArrayOf(9) }
        val statuses = mutableListOf<CrossAccountTransfer.ItemStatus>()

        var failure: Throwable? = null
        try {
            fixture(source, target).transferPaths(
                listOf(CrossAccountTransfer.PathEntry(FileItem("movie.mkv", "/movie.mkv", false, payload.size.toLong(), ""), "/", "/destination")),
                move = true,
                isCancelled = { false },
                progress = {},
                onItemStatus = { _, status, _ -> statuses += status }
            )
        } catch (error: Throwable) {
            failure = error
        }

        assertNotNull("A changed destination must stop the move before source deletion", failure)
        assertTrue(source.files.containsKey("/movie.mkv"))
        assertEquals(0, source.deleteCount.get())
        assertEquals(listOf(CrossAccountTransfer.ItemStatus.FAILED), statuses)
    }


    @Test
    fun excessivelyNestedSourceFolderStopsCleanlyAndRetainsSource() {
        val source = server()
        val target = server()
        var deepPath = ""
        repeat(TransferDepthPolicy.MAX_ENTRY_DEPTH + 12) {
            deepPath += "/d"
            source.directories += deepPath
        }
        source.files["$deepPath/leaf.mkv"] = byteArrayOf(1, 2, 3)
        target.directories += "/destination"
        val statuses = mutableListOf<CrossAccountTransfer.ItemStatus>()

        var failure: Throwable? = null
        try {
            fixture(source, target).transferPaths(
                listOf(CrossAccountTransfer.PathEntry(
                    FileItem("d", "/d", true, 0L, ""), "/", "/destination")),
                move = true,
                isCancelled = { false },
                progress = {},
                onItemStatus = { _, status, _ -> statuses += status }
            )
        } catch (error: Throwable) {
            failure = error
        }

        assertNotNull("Excessive nesting must stop the transfer instead of recursing without bound", failure)
        assertTrue(failure!!.message.orEmpty().contains("nested deeper"))
        assertEquals(listOf(CrossAccountTransfer.ItemStatus.FAILED), statuses)
        assertTrue("The whole source tree must be retained", deepPath in source.directories)
        assertTrue(source.files.containsKey("$deepPath/leaf.mkv"))
        assertEquals(0, source.deleteCount.get())
        assertEquals(0, source.downloadCount.get())
        val deepestCreated = target.directories.maxOf { it.count { ch -> ch == '/' } }
        assertTrue(
            "No destination folder beyond the depth cap may be created",
            deepestCreated <= TransferDepthPolicy.MAX_ENTRY_DEPTH + 2
        )
    }


    @Test
    fun moveFolderAndItsChildTogetherProcessesChildOnce() {
        val source = server()
        val target = server()
        val payload = byteArrayOf(7, 8, 9)
        source.directories += "/Series"
        source.files["/Series/episode.mkv"] = payload
        target.directories += "/destination"
        val statuses = mutableListOf<CrossAccountTransfer.ItemStatus>()

        fixture(source, target).transferPaths(
            listOf(
                CrossAccountTransfer.PathEntry(FileItem("Series", "/Series", true, 0, ""), "/", "/destination"),
                CrossAccountTransfer.PathEntry(
                    FileItem("episode.mkv", "/Series/episode.mkv", false, payload.size.toLong(), ""),
                    "/Series", "/destination/Series"
                )
            ),
            move = true,
            isCancelled = { false },
            progress = {},
            onItemStatus = { _, status, _ -> statuses += status }
        )

        assertEquals(
            listOf(
                CrossAccountTransfer.ItemStatus.SKIPPED,
                CrossAccountTransfer.ItemStatus.COMPLETED
            ),
            statuses
        )
        assertArrayEquals(payload, target.files["/destination/Series/episode.mkv"])
        assertFalse(source.files.containsKey("/Series/episode.mkv"))
        assertEquals(1, source.downloadCount.get())
    }

    private fun server(): TransferServer = TransferServer().also { servers += it }

    private class TransferServer {
        val files = ConcurrentHashMap<String, ByteArray>()
        val hashes = ConcurrentHashMap<String, String>()
        val directories = ConcurrentHashMap.newKeySet<String>().apply { add("/") }
        val deleteCount = AtomicInteger()
        val downloadCount = AtomicInteger()
        @Volatile var failDelete = false
        @Volatile var deleteButReportFailure = false
        @Volatile var failUpload = false
        @Volatile var partialOnFailedUpload = true
        @Volatile var hashOnUpload: String? = null
        @Volatile var afterDownloadChunk: (() -> Unit)? = null
        @Volatile var afterUpload: (() -> Unit)? = null
        @Volatile var afterGet: (() -> Unit)? = null
        @Volatile var afterMkdir: (() -> Unit)? = null
        private val http = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val baseUrl = "http://127.0.0.1:${http.address.port}"

        init {
            http.createContext("/") { exchange ->
                try {
                    val path = exchange.requestURI.path
                    val request = if (path in setOf("/api/fs/list", "/api/fs/get", "/api/fs/mkdir", "/api/fs/rename", "/api/fs/remove")) {
                        runCatching { JSONObject(exchange.requestBody.bufferedReader().use { it.readText() }) }.getOrDefault(JSONObject())
                    } else JSONObject()
                    when {
                        path == "/api/fs/list" -> {
                            val parent = request.optString("path", "/").trimEnd('/').ifBlank { "/" }
                            if (parent !in directories) respond(exchange, 200, JSONObject().put("code", 404).put("message", "Folder not found"))
                            else {
                                val prefix = if (parent == "/") "/" else "$parent/"
                                val names = linkedMapOf<String, Boolean>()
                                files.keys.filter { it.startsWith(prefix) }.forEach { key ->
                                    val rest = key.removePrefix(prefix)
                                    if (rest.isNotBlank() && !rest.contains('/')) names[rest] = false
                                }
                                directories.filter { it.startsWith(prefix) && it != parent }.forEach { key ->
                                    val rest = key.removePrefix(prefix).trimEnd('/')
                                    if (rest.isNotBlank() && !rest.contains('/')) names[rest] = true
                                }
                                val content = JSONArray()
                                names.forEach { (name, directory) ->
                                    val full = prefix + name
                                    content.put(JSONObject().put("name", name).put("is_dir", directory).put("size", files[full]?.size ?: 0).put("modified", ""))
                                }
                                respond(exchange, 200, JSONObject().put("code", 200).put("data", JSONObject().put("content", content).put("total", content.length()).put("write", true)))
                            }
                        }
                        path == "/api/fs/get" -> {
                            val filePath = request.optString("path")
                            val bytes = files[filePath]
                            if (bytes == null) respond(exchange, 200, JSONObject().put("code", 404).put("message", "File not found"))
                            else {
                                val encodedDownloadPath = filePath.split("/").joinToString("/") { segment ->
                                    java.net.URLEncoder.encode(segment, Charsets.UTF_8.name()).replace("+", "%20")
                                }
                                val data = JSONObject().put("name", filePath.substringAfterLast('/')).put("size", bytes.size).put("is_dir", false).put("raw_url", "$baseUrl/download${encodedDownloadPath}")
                                hashes[filePath]?.let { data.put("hash_info", JSONObject(it)) }
                                respond(exchange, 200, JSONObject().put("code", 200).put("data", data))
                                afterGet?.invoke()
                            }
                        }
                        path.startsWith("/download/") -> {
                            downloadCount.incrementAndGet()
                            val filePath = path.removePrefix("/download")
                            val bytes = files[filePath] ?: byteArrayOf()
                            exchange.sendResponseHeaders(200, bytes.size.toLong())
                            exchange.responseBody.use {
                                val callback = afterDownloadChunk
                                if (callback != null && bytes.size > 1) {
                                    val split = bytes.size / 2
                                    it.write(bytes, 0, split)
                                    it.flush()
                                    callback.invoke()
                                    it.write(bytes, split, bytes.size - split)
                                } else it.write(bytes)
                            }
                        }
                        path == "/api/fs/put" -> {
                            val filePath = URLDecoder.decode(exchange.requestHeaders.getFirst("File-Path"), Charsets.UTF_8.name())
                            val bytes = exchange.requestBody.use { it.readBytes() }
                            if (failUpload) {
                                if (partialOnFailedUpload && bytes.isNotEmpty()) files[filePath] = bytes.copyOf((bytes.size / 2).coerceAtLeast(1))
                                respond(exchange, 500, JSONObject().put("code", 500).put("message", "upload failed"))
                            } else {
                                files[filePath] = bytes
                                hashOnUpload?.let { hashes[filePath] = it }
                                afterUpload?.invoke()
                                respond(exchange, 200, JSONObject().put("code", 200).put("message", "ok"))
                            }
                        }
                        path == "/api/fs/mkdir" -> {
                            directories += request.optString("path")
                            afterMkdir?.invoke()
                            respond(exchange, 200, JSONObject().put("code", 200).put("message", "ok"))
                        }
                        path == "/api/fs/rename" -> {
                            val oldPath = request.optString("path")
                            val newPath = oldPath.substringBeforeLast('/').ifBlank { "/" }.trimEnd('/') + "/" + request.optString("name")
                            val bytes = files.remove(oldPath)
                            if (bytes != null) {
                                files[newPath] = bytes
                                hashes.remove(oldPath)?.let { hashes[newPath] = it }
                            } else if (oldPath in directories) {
                                val prefix = oldPath.trimEnd('/') + "/"
                                val nestedDirs = directories.filter { it.startsWith(prefix) }
                                val nestedFiles = files.filterKeys { it.startsWith(prefix) }
                                directories.remove(oldPath)
                                directories += newPath
                                nestedDirs.forEach { nested -> directories.remove(nested); directories += newPath + nested.removePrefix(oldPath) }
                                nestedFiles.forEach { (nested, content) ->
                                    files.remove(nested)
                                    val moved = newPath + nested.removePrefix(oldPath)
                                    files[moved] = content
                                    hashes.remove(nested)?.let { hashes[moved] = it }
                                }
                            }
                            respond(exchange, 200, JSONObject().put("code", 200).put("message", "ok"))
                        }
                        path == "/api/fs/remove" -> {
                            deleteCount.incrementAndGet()
                            if (failDelete) respond(exchange, 200, JSONObject().put("code", 500).put("message", "delete failed"))
                            else {
                                val parent = request.optString("dir").trimEnd('/')
                                val names = request.optJSONArray("names") ?: JSONArray()
                                for (i in 0 until names.length()) {
                                    val target = "$parent/${names.getString(i)}"
                                    files.remove(target)
                                    hashes.remove(target)
                                    val prefix = target.trimEnd('/') + "/"
                                    files.keys.filter { it.startsWith(prefix) }.forEach { nested -> files.remove(nested); hashes.remove(nested) }
                                    directories.filter { it.startsWith(prefix) }.forEach { nested -> directories.remove(nested) }
                                    directories.remove(target)
                                }
                                if (deleteButReportFailure) respond(exchange, 200, JSONObject().put("code", 500).put("message", "delete failed"))
                                else respond(exchange, 200, JSONObject().put("code", 200).put("message", "ok"))
                            }
                        }
                        else -> respond(exchange, 404, JSONObject().put("code", 404).put("message", "unknown endpoint"))
                    }
                } catch (error: Throwable) {
                    respond(exchange, 500, JSONObject().put("code", 500).put("message", error.message ?: "server error"))
                }
            }
            http.start()
        }

        fun close() = http.stop(0)

        private fun respond(exchange: com.sun.net.httpserver.HttpExchange, status: Int, body: JSONObject) {
            val bytes = body.toString().toByteArray()
            exchange.sendResponseHeaders(status, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
    }
}
