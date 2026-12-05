package com.samavod.vod

import android.content.Context
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupManagerRegressionTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
        context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE)
            .edit().clear().commit()
        context.filesDir.listFiles()
            ?.filter { it.name.startsWith("samavod-pre-restore-") || it.name == "samavod-incremental-baseline.json" || it.name == "samavod-incremental-baseline.json.tmp" }
            ?.forEach { it.delete() }
    }

    @Test
    fun fullBackupRoundTripRestoresLibraryDataWithoutExportingAccountToken() {
        val source = ScanDatabase(context)
        database = source
        source.put("movie.mp4", "content://media/movie/1", 2048L, "video/mp4", 123L, "hash-1")
        source.saveSource("https://list.example", "do-not-export-this-token")
        source.favorite("https://list.example", "/Movies", "Movies", "folder")

        val manager = BackupManager(source, context)
        val raw = manager.export()

        assertFalse("Account credentials must never appear in a backup", raw.contains("do-not-export-this-token"))
        assertTrue(manager.preview(raw).checksumValid == true)

        source.close()
        database = null
        context.deleteDatabase("samavod.db")

        val restored = ScanDatabase(context)
        database = restored
        val summary = BackupManager(restored, context).restore(
            raw,
            setOf("device", "accounts", "cloud", "favorites", "paths", "saved", "scan", "activity")
        )

        assertFalse(summary.incremental)
        assertEquals(1, restored.count())
        assertEquals("content://media/movie/1", restored.items().single().uri)
        assertEquals(listOf("https://list.example" to ""), restored.sources())
        assertEquals(1, restored.favoriteEntries().size)
        assertEquals("/Movies", restored.favoriteEntries().single().path)
    }

    @Test
    fun checksumTamperingIsRejectedBeforeExistingLibraryIsChanged() {
        val db = ScanDatabase(context)
        database = db
        db.put("keep.mp4", "content://media/keep", 10L, "video/mp4", 1L, "keep-hash")
        val manager = BackupManager(db, context)
        val tampered = JSONObject(manager.export())
            .put("localFiles", org.json.JSONArray())

        assertThrows(IllegalArgumentException::class.java) {
            manager.preview(tampered.toString(2))
        }
        assertThrows(IllegalArgumentException::class.java) {
            manager.restore(tampered.toString(2))
        }

        assertEquals(1, db.count())
        assertEquals("content://media/keep", db.items().single().uri)
    }

    @Test
    fun malformedJsonIsRejected() {
        val db = ScanDatabase(context)
        database = db

        assertThrows(Exception::class.java) {
            BackupManager(db, context).preview("{not-json")
        }
    }
}
