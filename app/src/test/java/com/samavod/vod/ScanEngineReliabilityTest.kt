package com.samavod.vod

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScanEngineReliabilityTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    @After
    fun cleanDatabase() {
        context.deleteDatabase("samavod.db")
    }

    private class FakeSource(
        private val documents: Map<String, List<LocalScanDocument>>,
        private val streams: Map<String, () -> InputStream?> = emptyMap(),
        private val failure: Exception? = null
    ) : LocalScanSource {
        override fun rootDocumentId(tree: Uri) = "root"

        override fun forEachChild(
            tree: Uri,
            parent: String,
            isCancelled: () -> Boolean,
            consume: (LocalScanDocument) -> Unit
        ) {
            failure?.let { throw it }
            for (document in documents[parent].orEmpty()) {
                if (isCancelled()) return
                consume(document)
            }
        }

        override fun openInputStream(uri: Uri): InputStream? =
            streams[Uri.decode(uri.lastPathSegment.orEmpty())]?.invoke()
    }

    private fun runScan(
        engine: ScanEngine,
        tree: Uri = Uri.parse("content://test/tree/root")
    ): LocalScanResult {
        val latch = CountDownLatch(1)
        var result: LocalScanResult? = null
        engine.scan(tree, { _, _ -> }, {
            result = it
            latch.countDown()
        })
        assertTrue("scan callback timed out", latch.await(5, TimeUnit.SECONDS))
        return requireNotNull(result)
    }

    @Test
    fun deniedTreePermissionReturnsFailureAndPreservesExistingIndex() {
        val db = ScanDatabase(context)
        try {
            val tree = Uri.parse("content://test/tree/root")
            val oldUri = "$tree/document/root%3Aold.mp4"
            db.put("old.mp4", oldUri, 10, "video/mp4", 1, "", 1)

            val result = runScan(
                ScanEngine(context, db, FakeSource(emptyMap(), failure = SecurityException("Permission denied"))),
                tree
            )

            assertNotNull(result.error)
            assertFalse(result.cancelled)
            assertEquals(1, db.count())
            assertEquals("old.mp4", db.items().single().name)
        } finally {
            db.close()
        }
    }

    @Test
    fun unreadableContentIsReportedAsPartialButMetadataIsIndexed() {
        val db = ScanDatabase(context)
        try {
            val tree = Uri.parse("content://test/tree/root")
            val doc = LocalScanDocument("root%3Alocked.mp4", "locked.mp4", "video/mp4", 12, 1)
            val source = FakeSource(mapOf("root" to listOf(doc)), mapOf("root:locked.mp4" to { throw SecurityException("Read denied") }))

            val result = runScan(ScanEngine(context, db, source), tree)

            assertEquals(1, result.count)
            assertEquals(1, result.unreadableCount)
            assertTrue(result.isPartial)
            assertEquals("locked.mp4", db.items().single().name)
            assertEquals("", db.items().single().hash)
        } finally {
            db.close()
        }
    }

    @Test
    fun cancellationKeepsPreviouslyIndexedRowsAndDoesNotPrune() {
        val db = ScanDatabase(context)
        try {
            val tree = Uri.parse("content://test/tree/root")
            db.put("old.mp4", "$tree/document/root%3Aold.mp4", 10, "video/mp4", 1, "", 1)
            val docs = (1..3).map {
                LocalScanDocument("root%3Anew$it.mp4", "new$it.mp4", "video/mp4", 1, it.toLong())
            }
            val engine = ScanEngine(context, db, FakeSource(mapOf("root" to docs)))
            val latch = CountDownLatch(1)
            var result: LocalScanResult? = null

            engine.scan(tree, { count, _ -> if (count == 1) engine.cancel() }, {
                result = it
                latch.countDown()
            })

            assertTrue("scan callback timed out", latch.await(5, TimeUnit.SECONDS))
            assertTrue(requireNotNull(result).cancelled)
            assertEquals(2, db.count())
            assertTrue(db.items().any { it.name == "old.mp4" })
        } finally {
            db.close()
        }
    }

    @Test
    fun successfulScanHashesReadableSmallFiles() {
        val db = ScanDatabase(context)
        try {
            val doc = LocalScanDocument("root%3Areadable.mp4", "readable.mp4", "video/mp4", 3, 1)
            val source = FakeSource(
                mapOf("root" to listOf(doc)),
                mapOf("root:readable.mp4" to { ByteArrayInputStream(byteArrayOf(1, 2, 3)) })
            )

            val result = runScan(ScanEngine(context, db, source))

            assertEquals(1, result.count)
            assertEquals(0, result.unreadableCount)
            assertFalse(result.isPartial)
            assertTrue(db.items().single().hash.isNotBlank())
        } finally {
            db.close()
        }
    }

    @Test
    fun deepDirectoryTraversalClosesEachCursorBeforeOpeningTheNext() {
        val db = ScanDatabase(context)
        try {
            val activeCursors = AtomicInteger()
            val overlappingCursors = AtomicBoolean(false)
            val visitedDirectories = AtomicInteger()
            val depthLimit = 1_200
            val source = object : LocalScanSource {
                override fun rootDocumentId(tree: Uri) = "dir0"

                override fun forEachChild(
                    tree: Uri,
                    parent: String,
                    isCancelled: () -> Boolean,
                    consume: (LocalScanDocument) -> Unit
                ) {
                    if (activeCursors.incrementAndGet() != 1) overlappingCursors.set(true)
                    try {
                        visitedDirectories.incrementAndGet()
                        val depth = parent.removePrefix("dir").toInt()
                        if (depth < depthLimit) {
                            consume(
                                LocalScanDocument(
                                    id = "dir${depth + 1}",
                                    name = "folder-${depth + 1}",
                                    mime = DocumentsContract.Document.MIME_TYPE_DIR,
                                    size = 0,
                                    modified = 0
                                )
                            )
                        } else {
                            consume(
                                LocalScanDocument(
                                    id = "leaf.mp4",
                                    name = "leaf.mp4",
                                    mime = "video/mp4",
                                    size = 3,
                                    modified = 1
                                )
                            )
                        }
                    } finally {
                        activeCursors.decrementAndGet()
                    }
                }

                override fun openInputStream(uri: Uri): InputStream =
                    ByteArrayInputStream(byteArrayOf(1, 2, 3))
            }

            val result = runScan(ScanEngine(context, db, source))

            assertEquals(1, result.count)
            assertEquals(depthLimit + 1, visitedDirectories.get())
            assertEquals(0, activeCursors.get())
            assertFalse("a parent cursor remained open while a child was queried", overlappingCursors.get())
            assertEquals("leaf.mp4", db.items().single().name)
        } finally {
            db.close()
        }
    }

    @Test
    fun cancellationStopsQueuedDirectoryTraversal() {
        val db = ScanDatabase(context)
        try {
            val visited = Collections.synchronizedList(mutableListOf<String>())
            val source = object : LocalScanSource {
                override fun rootDocumentId(tree: Uri) = "root"

                override fun forEachChild(
                    tree: Uri,
                    parent: String,
                    isCancelled: () -> Boolean,
                    consume: (LocalScanDocument) -> Unit
                ) {
                    if (isCancelled()) return
                    visited.add(parent)
                    when (parent) {
                        "root" -> {
                            consume(LocalScanDocument("first", "first", DocumentsContract.Document.MIME_TYPE_DIR, 0, 0))
                            consume(LocalScanDocument("second", "second", DocumentsContract.Document.MIME_TYPE_DIR, 0, 0))
                        }
                        "second" -> consume(LocalScanDocument("leaf.mp4", "leaf.mp4", "video/mp4", 3, 1))
                        "first" -> consume(LocalScanDocument("should-not-appear.mp4", "should-not-appear.mp4", "video/mp4", 3, 1))
                    }
                }

                override fun openInputStream(uri: Uri): InputStream =
                    ByteArrayInputStream(byteArrayOf(1, 2, 3))
            }
            val engine = ScanEngine(context, db, source)
            val latch = CountDownLatch(1)
            var result: LocalScanResult? = null

            engine.scan(Uri.parse("content://test/tree/root"), { count, _ ->
                if (count == 1) engine.cancel()
            }) {
                result = it
                latch.countDown()
            }

            assertTrue("scan callback timed out", latch.await(5, TimeUnit.SECONDS))
            assertTrue(requireNotNull(result).cancelled)
            assertEquals(listOf("root", "second"), visited.toList())
            assertEquals(listOf("leaf.mp4"), db.items().map { it.name })
        } finally {
            db.close()
        }
    }
}
