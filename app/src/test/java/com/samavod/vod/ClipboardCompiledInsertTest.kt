package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Guards the compiled-statement clipboard insert in saveClipboard: rows land
 * in item order with the same values, a null hash stays null, the raw item
 * url is never persisted (current main stores url=""), and a second
 * save replaces the previous clipboard wholesale.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ClipboardCompiledInsertTest {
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
    fun clipboardRowsKeepOrderValuesAndNullHash() {
        val db = db()
        db.saveClipboard(
            "https://clip.example", "/src", "MOVE",
            listOf(
                RemoteEntry("one.mp4", "/src/one.mp4", false, 100, "2026-12-01", "https://x/1", 2, "abc"),
                RemoteEntry("sub", "/src/sub", true, 0, "2026-12-02")
            )
        )

        val snapshot = db.clipboard()!!
        assertEquals("https://clip.example", snapshot.sourceAccount)
        assertEquals("/src", snapshot.sourcePath)
        assertEquals("MOVE", snapshot.operation)
        assertTrue(snapshot.created > 0)
        assertEquals(listOf("/src/one.mp4", "/src/sub"), snapshot.items.map { it.path })
        assertEquals("abc", snapshot.items[0].hash)
        // Current main never persists the signed raw URL.
        assertEquals("", snapshot.items[0].url)
        assertEquals(2, snapshot.items[0].type)
        assertNull(snapshot.items[1].hash)
        assertEquals(true, snapshot.items[1].isDir)

        // A second save replaces the old clipboard entirely.
        db.saveClipboard(
            "https://clip.example", "/other", "COPY",
            listOf(RemoteEntry("two.mp4", "/other/two.mp4", false, 5, "2026-12-03"))
        )
        assertEquals(listOf("/other/two.mp4"), db.clipboard()!!.items.map { it.path })
    }
}
