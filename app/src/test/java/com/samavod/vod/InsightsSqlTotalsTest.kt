package com.samavod.vod

import android.content.ContentValues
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
class InsightsSqlTotalsTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    @After
    fun cleanDatabase() {
        context.deleteDatabase("samavod.db")
    }

    private fun insertMedia(
        db: ScanDatabase,
        name: String?,
        uri: String,
        size: Long?,
        mime: String?
    ) {
        val values = ContentValues().apply {
            if (name == null) putNull("name") else put("name", name)
            put("uri", uri)
            if (size == null) putNull("size") else put("size", size)
            if (mime == null) putNull("mime") else put("mime", mime)
            put("modified", 1L)
            put("hash", "")
            put("scanned", 1L)
        }
        db.writableDatabase.insert("media", null, values)
    }

    @Test
    fun totalsMatchCanonicalItemsSemantics() {
        val db = ScanDatabase(context)
        insertMedia(db, "a", "u1", 100L, "video/mp4")
        insertMedia(db, "b", "u2", 50L, "VIDEO/mp4")
        insertMedia(db, "c", "u3", null, "audio/mpeg")
        insertMedia(db, null, "u4", 999L, "video/mp4")
        insertMedia(db, "", "u5", 7L, null)
        insertMedia(db, "d", "u6", -5L, "audio/x")

        val totals = db.libraryTotals()

        // Current main canonicalises on read (LocalMediaPolicy): the
        // NULL/blank names fall back to the uri segment and count, the
        // 'VIDEO/' mime is lower-cased and counts as video, a NULL size
        // reads as 0 and the negative size floors at 0. The pre-Haya
        // expectations (5 files / 152 bytes / 1 video) described the
        // raw-row semantics main no longer has.
        assertEquals(6, totals.totalFiles)
        assertEquals(1156L, totals.totalBytes)
        assertEquals(3, totals.videos)
        assertEquals(2, totals.audio)
        // And the aggregate is exactly the items() fold Insights used.
        val items = db.items()
        assertEquals(items.size, totals.totalFiles)
        assertEquals(items.sumOf { it.size }, totals.totalBytes)
        assertEquals(items.count { it.mime.startsWith("video/") }, totals.videos)
        assertEquals(items.count { it.mime.startsWith("audio/") }, totals.audio)
    }

    @Test
    fun emptyLibraryTotalsAreZero() {
        val db = ScanDatabase(context)
        assertEquals(LibraryTotals(0, 0L, 0, 0), db.libraryTotals())
    }

    @Test
    fun calculateKeepsTotalsAndOnlyFiveRecentOperations() {
        val db = ScanDatabase(context)
        insertMedia(db, "a", "u1", 100L, "video/mp4")
        for (i in 1..7) {
            db.writableDatabase.insert(
                "operations", null,
                ContentValues().apply {
                    put("action", "op$i"); put("detail", "d$i"); put("time", i * 1000L)
                }
            )
        }
        val group = listOf(
            MediaItem(1L, "a", "u1", 100L, "video/mp4", 1L, "h"),
            MediaItem(2L, "b", "u2", 50L, "video/mp4", 2L, "h")
        )
        val cleanup = DuplicateCleanupEngine({ listOf(group) }, { emptyList() }, { true }, { true })

        val insights = Insights(db, cleanup).calculate()

        assertEquals(1, insights.totalFiles)
        assertEquals(100L, insights.totalBytes)
        assertEquals(1, insights.duplicates)
        assertEquals(100L, insights.recoverableBytes)
        assertEquals(5, insights.recentOperations.size)
        assertTrue(insights.recentOperations.first().contains("op7"))
        assertTrue(insights.recentOperations.last().contains("op3"))
        assertEquals(2, db.logs(2).size)
        assertEquals(7, db.logs().size)
    }
}
