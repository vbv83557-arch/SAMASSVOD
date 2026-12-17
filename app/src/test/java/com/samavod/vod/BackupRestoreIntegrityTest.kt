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
    fun backupManifestDeclaresAppVersionAndReaderCompatibility() {
        val db = ScanDatabase(context)
        database = db
        val manifest = JSONObject(BackupManager(db, context).export())

        assertTrue(manifest.optString("appVersion").isNotBlank())
        assertEquals(1, manifest.getJSONObject("compatibility").getInt("minReaderSchemaVersion"))
        assertEquals(16, manifest.getJSONObject("compatibility").getInt("maxReaderSchemaVersion"))
    }


    @Test
    fun backupExcludingCurrentReaderVersionIsRejectedBeforeMutation() {
        val db = ScanDatabase(context)
        database = db
        db.put("keep.mp4", "content://media/keep", 10L, "video/mp4", 1L, "keep")
        val incompatible = JSONObject(BackupManager(db, context).export())
            .put(
                "compatibility",
                JSONObject().put("minReaderSchemaVersion", 1).put("maxReaderSchemaVersion", 15),
            )
        replaceChecksum(incompatible)

        assertThrows(IllegalArgumentException::class.java) {
            BackupManager(db, context).restore(incompatible.toString(2))
        }

        assertEquals(listOf("content://media/keep"), db.items().map { it.uri })
    }

    @Test
    fun incrementalRestoreRoundTripPreservesAutomationRuleIdsAndItemResults() {
        val db = ScanDatabase(context)
        database = db
        fun insertRule(id: Long, name: String, extension: String, target: String) {
            db.writableDatabase.insertOrThrow(
                "automation_rules",
                null,
                ContentValues().apply {
                    put("id", id)
                    put("name", name)
                    put("extension", extension)
                    put("target_path", target)
                    put("move", 0)
                    put("created", 1L)
                },
            )
        }

        insertRule(11L, "Base rule", "mp4", "/base")
        db.recordAutomationRuleItemResult(11L, 77L, "/base.mp4", "Completed", "")
        val manager = BackupManager(db, context)
        val baseline = manager.export()
        val baselineResult = JSONObject(baseline).getJSONArray("automationRuleItemResults").getJSONObject(0)
        manager.rememberFullBaseline(baseline)

        db.writableDatabase.delete("automation_rule_item_results", null, null)
        db.writableDatabase.delete("automation_rules", null, null)
        insertRule(42L, "Updated rule", "mkv", "/updated")
        db.recordAutomationRuleItemResult(42L, 88L, "/updated.mkv", "Completed", "")
        db.addRecentFile("https://list.example", "/recent/new.mkv", "Custom recent label", "video")
        val delta = manager.exportIncremental(0L)

        db.writableDatabase.delete("automation_rule_item_results", null, null)
        db.writableDatabase.delete("automation_rules", null, null)
        db.clearRecentHistory()
        insertRule(11L, "Base rule", "mp4", "/base")
        db.writableDatabase.insertOrThrow(
            "automation_rule_item_results",
            null,
            ContentValues().apply {
                put("rule_id", baselineResult.getLong("ruleId"))
                put("operation_id", baselineResult.getLong("operationId"))
                put("item_path", baselineResult.getString("itemPath"))
                put("status", baselineResult.getString("status"))
                put("error", baselineResult.getString("error"))
                put("updated_at", baselineResult.getLong("updatedAt"))
            },
        )

        manager.restore(delta)

        assertEquals(42L, db.automationRules().single().id)
        assertTrue(db.automationRuleItemResults(77L).isEmpty())
        assertEquals(42L, db.automationRuleItemResults(88L).single().ruleId)
        assertEquals("/updated.mkv", db.automationRuleItemResults(88L).single().itemPath)
        assertEquals("Custom recent label", db.recentFileEntries().single().label)
        assertEquals("video", db.recentFileEntries().single().kind)
    }

    @Test
    fun backupRequiringNewerReaderIsRejectedBeforeMutation() {
        val db = ScanDatabase(context)
        database = db
        db.put("keep.mp4", "content://media/keep", 10L, "video/mp4", 1L, "keep")
        val incompatible = JSONObject(BackupManager(db, context).export())
            .put("compatibility", JSONObject().put("minReaderSchemaVersion", 17))
        replaceChecksum(incompatible)

        assertThrows(IllegalArgumentException::class.java) {
            BackupManager(db, context).restore(incompatible.toString(2))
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
        source.setAccount(account, "Primary", "FULL", true)
        source.activateAccount(account)
        source.replaceRemoteInventory(
            account,
            listOf(FileItem("movie.mp4", "/Movies/movie.mp4", false, 4096L, "2026-12-01", hash = "cloud-hash")),
        )
        source.favorite(account, "/Movies", "Movies", "folder")
        source.addRecent(account, "/Movies")
        source.addRecentFile(account, "/Movies/movie.mp4", "Custom movie label", "video")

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
        assertEquals("Custom movie label", restored.recentFileEntries().single().label)
        assertEquals("video", restored.recentFileEntries().single().kind)
        assertEquals("Primary", restored.accounts().single().name)
        assertEquals("FULL", restored.accounts().single().tier)
        assertTrue(restored.accounts().single().protected)
        assertFalse(restored.accounts().single().active)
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
    fun fullRestoreUpdatesAccountMetadataButPreservesLocalCredentialsAndSession() {
        val account = "https://list.example"
        val source = ScanDatabase(context)
        database = source
        source.saveSource(account, "backup-token-must-not-exist")
        source.setAccount(account, "Backup Name", "FULL", true)
        source.activateAccount(account)
        val backup = BackupManager(source, context).export()
        assertFalse(backup.contains("backup-token-must-not-exist"))
        source.close()
        database = null
        context.deleteDatabase("samavod.db")

        val target = ScanDatabase(context)
        database = target
        target.saveSource(account, "local-session-token", "/private-root")
        target.setAccount(account, "Old Name", "BASIC", false)
        target.activateAccount(account)
        target.writableDatabase.execSQL("UPDATE sources SET synced=1 WHERE url=?", arrayOf(account))
        val restored = BackupManager(target, context)
        restored.restore(backup)

        assertEquals("", target.sources().single().second)
        assertEquals("Backup Name", target.accounts().single().name)
        assertEquals("FULL", target.accounts().single().tier)
        assertTrue(target.accounts().single().protected)
        assertTrue(target.accounts().single().active)
        target.readableDatabase.rawQuery("SELECT path,synced FROM sources WHERE url=?", arrayOf(account)).use {
            assertTrue(it.moveToFirst())
            assertEquals("/private-root", it.getString(0))
            assertEquals(1, it.getInt(1))
        }
    }

    @Test
    fun restoreNeverLowersExistingAccountProtection() {
        val db = ScanDatabase(context)
        database = db
        val account = "https://protected.example"
        db.saveSource(account, "local-token")
        db.setAccount(account, "Protected account", "FULL", true)
        val incoming = JSONObject(BackupManager(db, context).export())
        incoming.getJSONArray("accounts").getJSONObject(0).put("protected", false)
        replaceChecksum(incoming)

        BackupManager(db, context).restore(incoming.toString(2))

        assertTrue(db.accounts().single().protected)
        assertEquals("", db.sources().single().second)
    }

    @Test
    fun incrementalSavedRestorePreservesRuleIdsAndReplacesStaleItemResults() {
        val db = ScanDatabase(context)
        database = db
        val oldRule = ContentValues().apply {
            put("id", 11L);put("name", "Old rule");put("extension", "mp4")
            put("target_path", "/old");put("move", 0);put("created", 1L)
        }
        db.writableDatabase.insertOrThrow("automation_rules", null, oldRule)
        db.recordAutomationRuleItemResult(11L, 77L, "/stale.mp4", "Old", "")
        val incoming = JSONObject()
            .put("automationRules", org.json.JSONArray().put(
                JSONObject().put("id", 42L).put("name", "New rule")
                    .put("extension", "mkv").put("contains", "").put("target", "/new")
                    .put("move", false).put("enabled", true),
            ))
            .put("automationRuleItemResults", org.json.JSONArray().put(
                JSONObject().put("ruleId", 42L).put("operationId", 88L)
                    .put("itemPath", "/new.mkv").put("status", "Completed"),
            ))
            .put("recentFiles", org.json.JSONArray().put(
                JSONObject().put("account", "https://list.example").put("path", "/recent/new.mkv")
                    .put("opened", 123L).put("label", "New label").put("kind", "video"),
            ))
            .put("activity", org.json.JSONArray().put(
                JSONObject().put("action", "NEW_ACTIVITY").put("detail", "restored").put("time", 123L),
            ))

        db.operation("OLD_ACTIVITY", "stale")
        db.replaceBackupCollections(incoming, setOf("saved", "paths", "activity"))

        assertEquals(42L, db.automationRules().single().id)
        assertTrue(db.automationRuleItemResults(77L).isEmpty())
        assertEquals(42L, db.automationRuleItemResults(88L).single().ruleId)
        assertEquals("/new.mkv", db.automationRuleItemResults(88L).single().itemPath)
        assertEquals("New label", db.recentFileEntries().single().label)
        assertEquals("video", db.recentFileEntries().single().kind)
        assertEquals(1, db.activitySnapshot().length())
        assertEquals("NEW_ACTIVITY", db.activitySnapshot().getJSONObject(0).getString("action"))
    }

    @Test
    fun restoredRulesWithCollidingNamesAreMadeDistinguishableKeepingIds() {
        val db = ScanDatabase(context)
        database = db
        fun ruleJson(id: Long, name: String) = JSONObject().put("id", id).put("name", name)
            .put("extension", "mkv").put("contains", "").put("target", "/new")
            .put("move", false).put("enabled", true)
        val incoming = JSONObject().put(
            "automationRules",
            org.json.JSONArray()
                .put(ruleJson(41L, "أفلام"))
                .put(ruleJson(42L, "افلام"))
                .put(ruleJson(43L, "مسلسلات")),
        )

        db.replaceBackupCollections(incoming, setOf("saved"))

        val byId = db.automationRules().associateBy { it.id }
        assertEquals("أفلام", byId.getValue(41L).name)
        assertEquals("افلام 2", byId.getValue(42L).name)
        assertEquals("مسلسلات", byId.getValue(43L).name)

        // The snapshot restore path applies the same guard.
        db.restoreSnapshotReplacing(incoming, setOf("saved"))
        val again = db.automationRules().associateBy { it.id }
        assertEquals("أفلام", again.getValue(41L).name)
        assertEquals("افلام 2", again.getValue(42L).name)
    }

    @Test
    fun failedIncrementalSavedRestoreRollsBackPreviousRulesAndItemResults() {
        val db = ScanDatabase(context)
        database = db
        db.writableDatabase.insertOrThrow(
            "automation_rules",
            null,
            ContentValues().apply {
                put("id", 11L);put("name", "Existing rule");put("extension", "mp4")
                put("target_path", "/existing");put("move", 0);put("created", 1L)
            },
        )
        db.recordAutomationRuleItemResult(11L, 77L, "/existing.mp4", "Completed", "")
        db.writableDatabase.execSQL(
            """
            CREATE TRIGGER fail_incremental_rule_restore
            BEFORE INSERT ON automation_rules
            WHEN NEW.name = 'explode'
            BEGIN
                SELECT RAISE(ABORT, 'injected incremental saved restore failure');
            END
            """.trimIndent(),
        )
        val incoming = JSONObject()
            .put("automationRules", org.json.JSONArray().put(
                JSONObject().put("id", 42L).put("name", "explode")
                    .put("extension", "mkv").put("target", "/new"),
            ))
            .put("automationRuleItemResults", org.json.JSONArray().put(
                JSONObject().put("ruleId", 42L).put("operationId", 88L)
                    .put("itemPath", "/new.mkv").put("status", "Completed"),
            ))

        assertThrows(Exception::class.java) {
            db.replaceBackupCollections(incoming, setOf("saved"))
        }

        assertEquals(11L, db.automationRules().single().id)
        assertEquals("Existing rule", db.automationRules().single().name)
        assertEquals("/existing.mp4", db.automationRuleItemResults(77L).single().itemPath)
        assertTrue(db.automationRuleItemResults(88L).isEmpty())
    }

    @Test
    fun failedIncrementalItemResultInsertRestoresOldRulesAndResults() {
        val db = ScanDatabase(context)
        database = db
        db.writableDatabase.insertOrThrow(
            "automation_rules",
            null,
            ContentValues().apply {
                put("id", 11L);put("name", "Existing rule");put("extension", "mp4")
                put("target_path", "/existing");put("move", 0);put("created", 1L)
            },
        )
        db.recordAutomationRuleItemResult(11L, 77L, "/existing.mp4", "Completed", "")
        db.writableDatabase.execSQL(
            """
            CREATE TRIGGER fail_incremental_item_result
            BEFORE INSERT ON automation_rule_item_results
            WHEN NEW.item_path = '/blocked.mkv'
            BEGIN
                SELECT RAISE(ABORT, 'injected item result failure');
            END
            """.trimIndent(),
        )
        val incoming = JSONObject()
            .put("automationRules", org.json.JSONArray().put(
                JSONObject().put("id", 42L).put("name", "New rule")
                    .put("extension", "mkv").put("target", "/new"),
            ))
            .put("automationRuleItemResults", org.json.JSONArray().put(
                JSONObject().put("ruleId", 42L).put("operationId", 88L)
                    .put("itemPath", "/blocked.mkv").put("status", "Completed"),
            ))

        assertThrows(Exception::class.java) {
            db.replaceBackupCollections(incoming, setOf("saved"))
        }

        assertEquals(11L, db.automationRules().single().id)
        assertEquals("Existing rule", db.automationRules().single().name)
        assertEquals("/existing.mp4", db.automationRuleItemResults(77L).single().itemPath)
        assertTrue(db.automationRuleItemResults(88L).isEmpty())
    }

    @Test
    fun failedRemoteInventoryInsertRollsBackFullRestore() {
        val db = ScanDatabase(context)
        database = db
        val account = "https://list.example"
        db.replaceRemoteInventory(account, listOf(FileItem("old.mp4", "/old.mp4", false, 1L, "old")))
        db.writableDatabase.execSQL(
            """
            CREATE TRIGGER fail_remote_restore
            BEFORE INSERT ON remote_inventory
            WHEN NEW.path = '/blocked.mp4'
            BEGIN
                SELECT RAISE(ABORT, 'injected remote inventory failure');
            END
            """.trimIndent(),
        )
        val incoming = JSONObject().put(
            "remoteInventories",
            org.json.JSONArray().put(
                JSONObject().put("accountUrl", account).put(
                    "files",
                    org.json.JSONArray().put(
                        JSONObject().put("name", "blocked.mp4").put("path", "/blocked.mp4")
                            .put("directory", false).put("size", 2L).put("modified", "new"),
                    ),
                ),
            ),
        )

        assertThrows(Exception::class.java) {
            db.restoreSnapshotReplacing(incoming, setOf("cloud"))
        }

        assertEquals(listOf("/old.mp4"), db.remoteInventory(account).map { it.path })
    }

    @Test
    fun fullRestoreFailureAfterSettingsRestoresPreferencesAndBaselineAtomically() {
        val db = ScanDatabase(context)
        database = db
        db.put("old.mp4", "content://media/old", 1L, "video/mp4", 1L, "old")
        context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE)
            .edit().putBoolean("dark", true).putInt("page_size", 200).commit()
        val normal = BackupManager(db, context)
        val oldBaseline = normal.export()
        normal.rememberFullBaseline(oldBaseline)

        val incoming = JSONObject(oldBaseline)
        incoming.getJSONArray("localFiles").put(
            JSONObject().put("name", "new.mp4").put("uri", "content://media/new")
                .put("size", 2L).put("mime", "video/mp4").put("modified", 2L).put("hash", "new"),
        )
        incoming.getJSONObject("appSettings").put("dark", false).put("page_size", 50)
        incoming.getJSONObject("recordCounts").put("deviceFiles", incoming.getJSONArray("localFiles").length())
        replaceChecksum(incoming)
        val failing = BackupManager(db, context) { file, bytes ->
            if (String(bytes, Charsets.UTF_8).contains("\"page_size\": 50")) {
                throw java.io.IOException("injected baseline promotion failure")
            }
            AtomicBackupFileWriter.write(file, bytes)
        }

        assertThrows(IllegalStateException::class.java) {
            failing.restore(incoming.toString(2))
        }

        assertEquals(listOf("content://media/old"), db.items().map { it.uri })
        assertTrue(context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE).getBoolean("dark", false))
        assertEquals(200, context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE).getInt("page_size", 0))
        assertEquals(oldBaseline, java.io.File(context.noBackupFilesDir, "samavod-incremental-baseline.json").readText())
    }

    @Test
    fun incrementalRestoreFailureAfterSettingsRestoresPreferencesAndBaselineAtomically() {
        val db = ScanDatabase(context)
        database = db
        db.put("base.mp4", "content://media/base", 1L, "video/mp4", 1L, "base")
        context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE)
            .edit().putBoolean("dark", true).putInt("page_size", 200).commit()
        val normal = BackupManager(db, context)
        val oldBaseline = normal.export()
        normal.rememberFullBaseline(oldBaseline)

        db.put("new.mp4", "content://media/new", 2L, "video/mp4", 2L, "new")
        context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE)
            .edit().putBoolean("dark", false).putInt("page_size", 50).commit()
        val delta = normal.exportIncremental(0L)

        db.remove("content://media/new")
        context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE)
            .edit().putBoolean("dark", true).putInt("page_size", 200).commit()
        val failing = BackupManager(db, context) { file, bytes ->
            if (String(bytes, Charsets.UTF_8).contains("\"page_size\": 50")) {
                throw java.io.IOException("injected incremental baseline promotion failure")
            }
            AtomicBackupFileWriter.write(file, bytes)
        }

        assertThrows(IllegalStateException::class.java) {
            failing.restore(delta)
        }

        assertEquals(listOf("content://media/base"), db.items().map { it.uri })
        assertTrue(context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE).getBoolean("dark", false))
        assertEquals(200, context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE).getInt("page_size", 0))
        assertEquals(oldBaseline, java.io.File(context.noBackupFilesDir, "samavod-incremental-baseline.json").readText())
    }

    @Test
    fun encryptedBackupRoundTripRestoresSnapshotWithoutExposingPlaintext() {
        val source = ScanDatabase(context)
        database = source
        source.put("private-name.mp4", "content://media/private-item", 2048L, "video/mp4", 10L, "private-hash")
        val manager = BackupManager(source, context)
        val encrypted = manager.exportEncrypted("correct-horse-battery-staple")
        assertTrue(BackupEncryption.isEncrypted(encrypted))
        assertFalse(encrypted.contains("content://media/private-item"))
        assertFalse(encrypted.contains("private-name.mp4"))

        source.close()
        database = null
        context.deleteDatabase("samavod.db")
        val restored = ScanDatabase(context)
        database = restored

        val summary = BackupManager(restored, context)
            .restoreEncrypted(encrypted, "correct-horse-battery-staple")

        assertFalse(summary.incremental)
        assertEquals("content://media/private-item", restored.items().single().uri)
        assertEquals("private-hash", restored.items().single().hash)
    }

    @Test
    fun wrongPasswordAndTamperedCiphertextAreRejectedBeforeMutation() {
        val db = ScanDatabase(context)
        database = db
        db.put("keep.mp4", "content://media/keep", 10L, "video/mp4", 1L, "keep")
        val manager = BackupManager(db, context)
        val encrypted = manager.exportEncrypted("correct-horse-battery-staple")

        assertThrows(IllegalArgumentException::class.java) {
            manager.restoreEncrypted(encrypted, "incorrect-password")
        }
        assertEquals(listOf("content://media/keep"), db.items().map { it.uri })

        val envelope = JSONObject(encrypted)
        val ciphertext = java.util.Base64.getDecoder().decode(envelope.getString("ciphertext"))
        ciphertext[0] = (ciphertext[0].toInt() xor 1).toByte()
        envelope.put("ciphertext", java.util.Base64.getEncoder().encodeToString(ciphertext))
        assertThrows(IllegalArgumentException::class.java) {
            manager.restoreEncrypted(envelope.toString(2), "correct-horse-battery-staple")
        }
        assertEquals(listOf("content://media/keep"), db.items().map { it.uri })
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
        ).forEach { key -> legacy.remove(key) }

        source.close()
        database = null
        context.deleteDatabase("samavod.db")

        val restored = ScanDatabase(context)
        database = restored
        val manager = BackupManager(restored, context)
        assertEquals(null, manager.preview(legacy.toString(2)).checksumValid)
        manager.restore(legacy.toString(2))

        assertEquals("legacy-hash", restored.items().single().hash)
        assertEquals(listOf("/Legacy"), restored.favoriteEntries().map { it.path })
    }

    @Test
    fun fullRestoreRoundTripPreservesAllSettingsRepositoryPreferences() {
        val db = ScanDatabase(context)
        database = db
        val prefs = context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean("dark", false)
            .putString("theme_mode", "system")
            .putString("language", "en")
            .putBoolean("high_contrast", true)
            .putBoolean("file_grid_view", true)
            .putString("file_sort_order", "size")
            .putBoolean("file_sort_descending", true)
            .putBoolean("show_file_size", false)
            .putBoolean("show_file_modified", false)
            .putBoolean("operation_notifications", true)
            .putInt("page_size", 150)
            .commit()

        val raw = BackupManager(db, context).export()
        val settings = JSONObject(raw).getJSONObject("appSettings")
        listOf(
            "theme_mode", "language", "high_contrast", "file_grid_view", "file_sort_order",
            "file_sort_descending", "show_file_size", "show_file_modified", "operation_notifications",
        ).forEach { key -> assertTrue("Backup must include $key", settings.has(key)) }

        prefs.edit().clear().commit()
        BackupManager(db, context).restore(raw)

        val restored = SettingsRepository(context).read()
        assertEquals(ThemeMode.SYSTEM, restored.themeMode)
        assertEquals("en", restored.language)
        assertTrue(restored.highContrast)
        assertTrue(restored.gridView)
        assertEquals("size", restored.sortOrder)
        assertTrue(restored.sortDescending)
        assertFalse(restored.showFileSize)
        assertFalse(restored.showFileModified)
        assertTrue(restored.operationNotifications)
        assertEquals(150, restored.pageSize)
    }

    @Test
    fun failedFullRestoreRemovesNewWhitelistKeysAndRestoresPreviousSettingsAndBaseline() {
        val db = ScanDatabase(context)
        database = db
        db.put("keep.mp4", "content://media/keep", 10L, "video/mp4", 1L, "keep")
        val prefs = context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("theme_mode", "light")
            .putString("language", "ar")
            .putString("file_sort_order", "name")
            .putString("outside_backup_whitelist", "preserve-me")
            .commit()
        assertFalse(prefs.contains("file_grid_view"))

        val normal = BackupManager(db, context)
        val previousBaseline = normal.export()
        normal.rememberFullBaseline(previousBaseline)
        val incoming = JSONObject(normal.export())
        incoming.getJSONObject("appSettings")
            .put("theme_mode", "system")
            .put("language", "en")
            .put("file_grid_view", true)
            .put("high_contrast", true)
        replaceChecksum(incoming)

        val failing = BackupManager(db, context) { file, bytes ->
            val payload = String(bytes, Charsets.UTF_8)
            if (payload.contains("\"file_grid_view\": true")) {
                throw java.io.IOException("injected failure after restored settings were applied")
            }
            AtomicBackupFileWriter.write(file, bytes)
        }

        assertThrows(IllegalStateException::class.java) {
            failing.restore(incoming.toString(2))
        }

        assertEquals("light", prefs.getString("theme_mode", null))
        assertEquals("ar", prefs.getString("language", null))
        assertFalse("Key absent before restore must be removed during rollback", prefs.contains("file_grid_view"))
        assertFalse(prefs.getBoolean("high_contrast", false))
        assertEquals("name", prefs.getString("file_sort_order", null))
        assertEquals("preserve-me", prefs.getString("outside_backup_whitelist", null))
        assertEquals(listOf("content://media/keep"), db.items().map { it.uri })
        assertEquals(previousBaseline, java.io.File(context.noBackupFilesDir, "samavod-incremental-baseline.json").readText())
    }


    @Test
    fun failedFullRestoreRemovesBackupAddedAccountAndPreservesExistingLocalSession() {
        val db = ScanDatabase(context)
        database = db
        val localUrl = "https://local.example"
        val importedUrl = "https://imported.example"
        db.saveSource(localUrl, "local-token", "/private-library")
        db.setAccount(localUrl, "Local account", "FULL", false)
        db.activateAccount(localUrl)
        db.writableDatabase.execSQL("UPDATE sources SET synced=1 WHERE url=?", arrayOf(localUrl))
        val previousLocalState = sourceState(db, localUrl)

        val incoming = JSONObject(BackupManager(db, context).export())
        val accounts = incoming.getJSONArray("accounts")
        for (i in 0 until accounts.length()) {
            val account = accounts.getJSONObject(i)
            if (account.optString("url") == localUrl) {
                account.put("name", "Backup account name")
                account.put("tier", "LIMITED")
                account.put("protected", true)
            }
        }
        accounts.put(
            JSONObject()
                .put("name", "Rollback sentinel full account")
                .put("url", importedUrl)
                .put("tier", "FULL")
                .put("protected", false),
        )
        incoming.getJSONObject("recordCounts").put("accounts", accounts.length())
        replaceChecksum(incoming)

        val failing = BackupManager(db, context) { file, bytes ->
            if (String(bytes, Charsets.UTF_8).contains("Rollback sentinel full account")) {
                throw java.io.IOException("injected failure after account metadata restore")
            }
            AtomicBackupFileWriter.write(file, bytes)
        }

        assertThrows(IllegalStateException::class.java) {
            failing.restore(incoming.toString(2))
        }

        assertTrue("Backup-created account must be removed on rollback", db.accounts().none { it.baseUrl == importedUrl })
        assertEquals(previousLocalState, sourceState(db, localUrl))
    }

    @Test
    fun failedIncrementalRestoreRemovesBackupAddedAccountAndPreservesExistingLocalSession() {
        val db = ScanDatabase(context)
        database = db
        val localUrl = "https://local.example"
        val importedUrl = "https://incremental-imported.example"
        db.saveSource(localUrl, "local-token", "/private-library")
        db.setAccount(localUrl, "Local account", "FULL", false)
        db.activateAccount(localUrl)
        db.writableDatabase.execSQL("UPDATE sources SET synced=1 WHERE url=?", arrayOf(localUrl))

        val manager = BackupManager(db, context)
        val base = manager.export()
        manager.rememberFullBaseline(base)
        db.setAccount(localUrl, "Backup account name", "LIMITED", true)
        db.saveSource(importedUrl, "incoming-token")
        db.setAccount(importedUrl, "Rollback sentinel incremental account", "FULL", false)
        val delta = manager.exportIncremental(0L)

        db.removeAccount(importedUrl)
        db.setAccount(localUrl, "Local account", "FULL", false)
        val previousLocalState = sourceState(db, localUrl)

        val failing = BackupManager(db, context) { file, bytes ->
            if (String(bytes, Charsets.UTF_8).contains("Rollback sentinel incremental account")) {
                throw java.io.IOException("injected incremental failure after account metadata restore")
            }
            AtomicBackupFileWriter.write(file, bytes)
        }

        assertThrows(IllegalStateException::class.java) {
            failing.restore(delta)
        }

        assertTrue("Incremental backup-created account must be removed on rollback", db.accounts().none { it.baseUrl == importedUrl })
        assertEquals(previousLocalState, sourceState(db, localUrl))
        assertEquals(base, java.io.File(context.noBackupFilesDir, "samavod-incremental-baseline.json").readText())
    }

    private fun sourceState(db: ScanDatabase, url: String): List<String> =
        db.readableDatabase.rawQuery(
            "SELECT token,path,synced,active,protected,account_name,tier FROM sources WHERE url=?",
            arrayOf(url),
        ).use { cursor ->
            if (!cursor.moveToFirst()) return@use emptyList()
            listOf(
                cursor.getString(0).orEmpty(),
                cursor.getString(1).orEmpty(),
                cursor.getInt(2).toString(),
                cursor.getInt(3).toString(),
                cursor.getInt(4).toString(),
                cursor.getString(5).orEmpty(),
                cursor.getString(6).orEmpty(),
            )
        }

    @Test
    fun restoredInvalidRuleIsDisabledInsteadOfSilentlyMatchingNothing() {
        val db = ScanDatabase(context)
        database = db
        val incoming = JSONObject().put(
            "automationRules",
            org.json.JSONArray()
                .put(JSONObject().put("name", "Valid").put("extension", "mkv")
                    .put("target", "/Archive").put("enabled", true))
                // No real condition: would restore enabled yet match
                // nothing on every run.
                .put(JSONObject().put("name", "Dead").put("extension", "")
                    .put("target", "/Archive").put("enabled", true))
                .put(JSONObject().put("name", "Padded").put("extension", "mkv")
                    .put("target", "/Archive ").put("enabled", true)),
        )
        db.replaceBackupCollections(incoming, setOf("saved"))
        val byName = db.automationRules().associateBy { it.name }
        assertTrue(byName.getValue("Valid").enabled)
        assertFalse(byName.getValue("Dead").enabled)
        assertFalse(byName.getValue("Padded").enabled)
    }

    @Test
    fun restoredDuplicateOrNonPositiveRuleIdsDoNotRollBackRestore() {
        val db = ScanDatabase(context)
        database = db
        fun ruleJson(id: Long?, name: String): JSONObject {
            val json = JSONObject().put("name", name).put("extension", "mkv")
                .put("target", "/Archive").put("enabled", true)
            if (id != null) json.put("id", id)
            return json
        }
        val incoming = JSONObject().put(
            "automationRules",
            org.json.JSONArray()
                .put(ruleJson(41L, "First"))
                .put(ruleJson(41L, "Duplicate"))
                .put(ruleJson(0L, "Zero"))
                .put(ruleJson(-7L, "Negative"))
                .put(ruleJson(null, "Missing"))
                .put(ruleJson(42L, "Later")),
        )
        db.replaceBackupCollections(incoming, setOf("saved"))
        val rules = db.automationRules()
        assertEquals(6, rules.size)
        // First positive ids keep their identity; every other rule gets
        // a distinct positive id above the reserved ones.
        assertEquals(41L, rules.first { it.name == "First" }.id)
        assertEquals(42L, rules.first { it.name == "Later" }.id)
        assertEquals(6, rules.map { it.id }.toSet().size)
        assertTrue(rules.all { it.id > 0L })
        assertTrue(rules.filter { it.name !in setOf("First", "Later") }.all { it.id > 42L })

        // The snapshot restore path applies the same guard.
        db.restoreSnapshotReplacing(incoming, setOf("saved"))
        assertEquals(6, db.automationRules().map { it.id }.toSet().size)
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
