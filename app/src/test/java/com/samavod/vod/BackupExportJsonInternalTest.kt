package com.samavod.vod

import android.content.Context
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Guards the internal exportJson() path: incremental export, baseline
 * advance and incremental restore must behave exactly as when they
 * re-parsed JSONObject(export()).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupExportJsonInternalTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
        context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE)
            .edit().clear().commit()
        listOf(context.filesDir, context.noBackupFilesDir).forEach { dir ->
            dir.listFiles()
                ?.filter { it.name.startsWith("samavod-incremental-baseline.json") }
                ?.forEach { it.delete() }
        }
    }

    @Test
    fun unchangedLibraryProducesEmptyIncrementalDelta() {
        val db = ScanDatabase(context)
        database = db
        db.put("keep.mp4", "content://media/keep", 200L, "video/mp4", 2L, "keep")

        val manager = BackupManager(db, context)
        manager.rememberFullBaseline(manager.export())

        val delta = JSONObject(manager.exportIncremental(since = 0L))
        val counts = delta.getJSONObject("recordCounts")
        assertEquals(0, counts.getInt("localUpserts"))
        assertEquals(0, counts.getInt("localDeletes"))
        assertEquals(0, counts.getInt("remoteUpserts"))
        assertEquals(0, counts.getInt("remoteDeletes"))
        assertEquals(true, manager.preview(delta.toString(2)).checksumValid)
    }

    @Test
    fun changedLibraryDeltaAdvancesBaselineAndRestores() {
        val db = ScanDatabase(context)
        database = db
        db.put("base.mp4", "content://media/base", 100L, "video/mp4", 1L, "base")

        val manager = BackupManager(db, context)
        val full = manager.export()
        manager.rememberFullBaseline(full)

        db.put("delta.mp4", "content://media/delta", 200L, "video/mp4", 2L, "delta")
        val incremental = manager.exportIncremental(since = 0L)
        val counts = JSONObject(incremental).getJSONObject("recordCounts")
        assertEquals(1, counts.getInt("localUpserts"))

        // Advancing must promote the delta to the next baseline, so a
        // second incremental against the same library is empty.
        manager.advanceBaselineAfterIncremental(incremental)
        val second = JSONObject(manager.exportIncremental(since = 0L))
        assertEquals(0, second.getJSONObject("recordCounts").getInt("localUpserts"))

        // The original full + delta chain still restores both files.
        manager.restore(full)
        val restored = manager.restore(incremental)
        assertTrue(restored.incremental)
        assertEquals(
            setOf("content://media/base", "content://media/delta"),
            db.items().map { it.uri }.toSet()
        )
    }
}
