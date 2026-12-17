package com.samavod.vod

import android.content.Context
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * Guards the single-parse full restore: preview, snapshot, settings and the
 * baseline write all reuse the one parsed backup object, with the same
 * restored data, settings and baseline bytes as the multi-parse path.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupRestoreSingleParseTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
        context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE)
            .edit().clear().commit()
        context.noBackupFilesDir.listFiles()
            ?.filter { it.name.startsWith("samavod-pre-restore-") || it.name.startsWith("samavod-incremental-baseline") }
            ?.forEach { it.delete() }
    }

    private fun prefs() =
        context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE)

    @Test
    fun fullRestoreReusesParsedBackupAndWritesRawBaseline() {
        val source = ScanDatabase(context)
        database = source
        source.put("movie.mp4", "content://media/movie/1", 2048L, "video/mp4", 123L, "hash-1")
        prefs().edit().putString("language", "en").commit()
        val raw = BackupManager(source, context).export()
        source.close()
        database = null
        context.deleteDatabase("samavod.db")
        prefs().edit().clear().commit()

        val restored = ScanDatabase(context)
        database = restored
        var baselineWrites = 0
        var baselineBytes: ByteArray? = null
        val manager = BackupManager(restored, context) { file: File, bytes: ByteArray ->
            baselineWrites++
            baselineBytes = bytes
            AtomicBackupFileWriter.write(file, bytes)
        }
        val summary = manager.restore(raw)

        assertTrue(summary.checksumValid == true)
        assertEquals(1, restored.count())
        assertEquals("content://media/movie/1", restored.items().single().uri)
        assertEquals("en", prefs().getString("language", null))
        assertEquals(1, baselineWrites)
        assertEquals(raw, String(baselineBytes!!, Charsets.UTF_8))
    }

    @Test
    fun selectiveRestoreDoesNotWriteBaseline() {
        val source = ScanDatabase(context)
        database = source
        source.put("movie.mp4", "content://media/movie/1", 2048L, "video/mp4", 123L, "hash-1")
        val raw = BackupManager(source, context).export()
        source.close()
        database = null
        context.deleteDatabase("samavod.db")

        val restored = ScanDatabase(context)
        database = restored
        var baselineWrites = 0
        val manager = BackupManager(restored, context) { file: File, bytes: ByteArray ->
            baselineWrites++
            AtomicBackupFileWriter.write(file, bytes)
        }
        manager.restore(raw, setOf("device"))

        assertEquals(1, restored.count())
        assertEquals(0, baselineWrites)
    }

    @Test
    fun previewStillRejectsTamperedChecksum() {
        val db = ScanDatabase(context)
        database = db
        db.put("keep.mp4", "content://media/keep", 10L, "video/mp4", 1L, "keep-hash")
        val manager = BackupManager(db, context)
        val raw = manager.export()
        assertEquals(manager.preview(raw), manager.preview(raw))
        val tampered = JSONObject(raw).put("localFiles", org.json.JSONArray())
        assertThrows(IllegalArgumentException::class.java) {
            manager.preview(tampered.toString(2))
        }
        assertThrows(IllegalArgumentException::class.java) {
            manager.restore(tampered.toString(2))
        }
        assertEquals(1, db.count())
    }
}
