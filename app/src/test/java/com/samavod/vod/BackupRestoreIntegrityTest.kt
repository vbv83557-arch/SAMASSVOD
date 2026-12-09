package com.samavod.vod

import android.content.ContentValues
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
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupRestoreIntegrityTest {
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
            ?.filter {
                it.name.startsWith("samavod-pre-restore-") ||
                    it.name == "samavod-incremental-baseline.json" ||
                    it.name == "samavod-incremental-baseline.json.tmp"
            }
            ?.forEach { it.delete() }
    }

    @Test
    fun futureFormatVersionIsRejectedBeforeExistingLibraryChanges() {
        val db = ScanDatabase(context)
        database = db
        db.put("keep.mp4", "content://media/keep", 10L, "video/mp4", 1L, "keep")
        val manager = BackupManager(db, context)
        val future = JSONObject(manager.export()).put("schemaVersion", 17)
        replaceChecksum(future)

        assertThrows(IllegalArgumentException::class.java) {
            manager.restore(future.toString(2))
        }

        assertEquals(listOf("content://media/keep"), db.items().map { it.uri })
    }

    @Test
    fun truncatedBackupIsRejectedWithoutMutatingExistingLibrary() {
        val db = ScanDatabase(context)
        database = db
        db.put("keep.mp4", "content://media/keep", 10L, "video/mp4", 1L, "keep")

        assertThrows(Exception::class.java) {
            BackupManager(db, context).restore("{\"format\":\"samavod-library-backup\",\"localFiles\":[")
        }

        assertEquals(listOf("content://media/keep"), db.items().map { it.uri })
    }

    @Test
    fun fullRestoreRoundTripPreservesFavoritesRulesIndexAndMetadata() {
        val account = "https://list.example"
        val source = ScanDatabase(context)
        database = source
        source.put("poster.jpg", "content://media/poster", 2048L, "image/jpeg", 123L, "poster-hash")
        source.saveSource(account, "must-not-be-exported")
        source.setAccount(account, "Primary", "FULL", false)
        source.replaceRemoteInventory(
            account,
            listOf(FileItem("movie.mp4", "/Movies/movie.mp4", false, 4096L, "2026-12-01", hash = "cloud-hash")),
        )
        source.favorite(account, "/Movies", "Movies", "folder")
        source.addRecent(account, "/Movies")
        source.addRecentFile(account, "/Movies/movie.mp4", "movie.mp4", "video")

        val ruleId = source.writableDatabase.insertOrThrow(
            "automation_rules",
            null,
            ContentValues().apply {
                put("name", "Keep movies")
                put("extension", "mp4")
                put("contains_text", "")
                put("target_path", "/Movies")
                put("move", 0)
                put("created", 100L)
                put("enabled", 1)
                put("priority", 3)
                put("min_size_bytes", 100L)
                put("max_size_bytes", 10000L)
                put("path_prefix", "/incoming")
                put("account_url", account)
                put("last_run_at", 1234L)
                put("last_result", "Completed")
            },
        )
        source.recordAutomationRuleItemResult(ruleId, 77L, "/incoming/movie.mp4", "Completed", "")
        source.writableDatabase.insertOrThrow(
            "inventory_fingerprints",
            null,
            ContentValues().apply {
                put("account_url", account)
                put("path", "/Movies/movie.mp4")
                put("fingerprint", "fingerprint-value")
                put("algorithm", "SAMAVOD-META-SHA256-v1")
                put("created", 456L)
            },
        )
        val scanId = source.beginScan(account, "FULL")
        source.finishScan(scanId, 1, "Completed")
        context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE)
            .edit().putBoolean("dark", true).putInt("page_size", 200).commit()

        val raw = BackupManager(source, context).export()
        assertFalse("Account credentials must not be exported", raw.contains("must-not-be-exported"))

        source.close()
        database = null
        context.deleteDatabase("samavod.db")
        context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE)
            .edit().clear().commit()

        val restored = ScanDatabase(context)
        database = restored
        val summary = BackupManager(restored, context).restore(raw)

        assertFalse(summary.incremental)
        assertEquals("poster-hash", restored.items().single().hash)
        assertEquals(listOf("/Movies"), restored.favoriteEntries().map { it.path })
        assertEquals(listOf("/Movies"), restored.recent().map { it.second })
        assertEquals(listOf("/Movies/movie.mp4"), restored.recentFiles().map { it.second })
        assertEquals(listOf("Keep movies"), restored.automationRules().map { it.name })
        assertEquals("Completed", restored.automationRuleItemResults(77L).single().status)
        assertEquals("/Movies/movie.mp4", restored.remoteInventory(account).single().path)
        assertEquals("Completed", restored.lastIndexedScan(account)?.split("|")?.get(3))
        assertTrue(context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE).getBoolean("dark", false))
        assertEquals(200, context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE).getInt("page_size", 0))

        val restoredSnapshot = JSONObject(BackupManager(restored, context).export())
        assertEquals(
            "fingerprint-value",
            restoredSnapshot.getJSONArray("fingerprints").getJSONObject(0).getString("fingerprint"),
        )
        assertEquals(1, restoredSnapshot.getJSONArray("scanRuns").length())
    }

    @Test
    fun failedFullRestoreRollsBackLocalFavoritesAndRulesTogether() {
        val db = ScanDatabase(context)
        database = db
        val account = "https://list.example"
        db.put("existing.mp4", "content://media/existing", 100L, "video/mp4", 1L, "existing")
        db.favorite(account, "/Existing", "Existing", "folder")
        db.writableDatabase.insertOrThrow(
            "automation_rules",
            null,
            ContentValues().apply {
                put("id", 1L)
                put("name", "Existing rule")
                put("extension", "mp4")
                put("contains_text", "")
                put("target_path", "/Existing")
                put("move", 0)
                put("created", 1L)
            },
        )

        val manager = BackupManager(db, context)
        val incoming = JSONObject(manager.export())
        incoming.getJSONArray("localFiles").put(
            JSONObject()
                .put("name", "new.mp4")
                .put("uri", "content://media/new")
                .put("size", 200L)
                .put("mime", "video/mp4")
                .put("modified", 2L)
                .put("hash", "new"),
        )
        incoming.getJSONArray("favorites").put(
            JSONObject()
                .put("account", account)
                .put("path", "/Incoming")
                .put("label", "Incoming")
                .put("kind", "folder"),
        )
        incoming.getJSONArray("automationRules").put(
            JSONObject()
                .put("id", 2L)
                .put("name", "explode")
                .put("extension", "mp4")
                .put("contains", "")
                .put("target", "/Incoming")
                .put("move", false),
        )
        incoming.getJSONObject("recordCounts")
            .put("deviceFiles", incoming.getJSONArray("localFiles").length())
            .put("favorites", incoming.getJSONArray("favorites").length())
        replaceChecksum(incoming)

        db.writableDatabase.execSQL(
            """
            CREATE TRIGGER fail_selected_restore_rule
            BEFORE INSERT ON automation_rules
            WHEN NEW.name = 'explode'
            BEGIN
                SELECT RAISE(ABORT, 'injected full restore failure');
            END
            """.trimIndent(),
        )

        assertThrows(IllegalStateException::class.java) {
            manager.restore(incoming.toString(2))
        }

        assertEquals(listOf("content://media/existing"), db.items().map { it.uri })
        assertEquals(listOf("/Existing"), db.favoriteEntries().map { it.path })
        assertEquals(listOf("Existing rule"), db.automationRules().map { it.name })
    }


    @Test
    fun checksumMismatchIsRejectedBeforeExistingLibraryChanges() {
        val db = ScanDatabase(context)
        database = db
        db.put("keep.mp4", "content://media/keep", 10L, "video/mp4", 1L, "keep")
        val manager = BackupManager(db, context)
        val tampered = JSONObject(manager.export())
        tampered.getJSONArray("localFiles").put(
            JSONObject()
                .put("name", "injected.mp4")
                .put("uri", "content://media/injected")
                .put("size", 20L)
                .put("mime", "video/mp4")
                .put("modified", 2L)
                .put("hash", "injected"),
        )

        assertThrows(IllegalArgumentException::class.java) {
            manager.restore(tampered.toString(2))
        }

        assertEquals(listOf("content://media/keep"), db.items().map { it.uri })
    }

    @Test
    fun legacyVersionOneBackupWithoutNewerManifestFieldsRemainsReadable() {
        val source = ScanDatabase(context)
        database = source
        source.put("legacy.mp4", "content://media/legacy", 512L, "video/mp4", 9L, "legacy-hash")
        source.favorite("https://list.example", "/Legacy", "Legacy", "folder")
        val legacy = JSONObject(BackupManager(source, context).export())
        listOf(
            "schemaVersion",
            "backupId",
            "scanRuns",
            "fingerprints",
            "activity",
            "appSettings",
            "recordCounts",
            "sha256",
        ).forEach(legacy::remove)

        source.close()
        database = null
        context.deleteDatabase("samavod.db")

        val restored = ScanDatabase(context)
        database = restored
        val manager = BackupManager(restored, context)
        assertEquals(1, manager.preview(legacy.toString(2)).let { 1 })
        assertEquals(null, manager.preview(legacy.toString(2)).checksumValid)
        manager.restore(legacy.toString(2))

        assertEquals("legacy-hash", restored.items().single().hash)
        assertEquals(listOf("/Legacy"), restored.favoriteEntries().map { it.path })
    }

    private fun replaceChecksum(json: JSONObject) {
        json.remove("sha256")
        json.put("sha256", sha256(json.toString(2)))
    }

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
