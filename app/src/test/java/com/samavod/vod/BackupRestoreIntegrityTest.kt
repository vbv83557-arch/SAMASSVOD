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

    @Test
    fun restoredOrphanRuleItemResultsAreSkippedNotCarriedForever() {
        val db = ScanDatabase(context)
        database = db
        fun resultJson(ruleId: Long, operationId: Long, path: String): JSONObject =
            JSONObject().put("ruleId", ruleId).put("operationId", operationId)
                .put("itemPath", path).put("status", "Completed")
        val incoming = JSONObject()
            .put(
                "automationRules",
                org.json.JSONArray().put(
                    JSONObject().put("id", 41L).put("name", "Keep").put("extension", "mkv")
                        .put("target", "/Archive").put("enabled", true),
                ),
            )
            .put(
                "automationRuleItemResults",
                org.json.JSONArray()
                    .put(resultJson(41L, 77L, "/kept.mkv"))
                    // Rule 99 is not in the backup: no card can show this
                    // row and no rule deletion can ever reach it.
                    .put(resultJson(99L, 77L, "/orphan.mkv"))
                    .put(resultJson(0L, 78L, "/no-rule.mkv")),
            )
        db.replaceBackupCollections(incoming, setOf("saved"))
        assertEquals(listOf("/kept.mkv"), db.automationRuleItemResults(77L).map { it.itemPath })
        assertTrue(db.automationRuleItemResults(78L).isEmpty())
        // And it is not re-exported into the next backup.
        val exported = db.exportSnapshot().getJSONArray("automationRuleItemResults")
        assertEquals(1, exported.length())
        assertEquals(41L, exported.getJSONObject(0).getLong("ruleId"))

        // The snapshot restore path applies the same guard.
        db.restoreSnapshotReplacing(incoming, setOf("saved"))
        assertEquals(listOf("/kept.mkv"), db.automationRuleItemResults(77L).map { it.itemPath })
        assertTrue(db.automationRuleItemResults(78L).isEmpty())
    }

    @Test
    fun restoredRulePrioritiesAreNormalisedPreservingVisibleOrder() {
        val db = ScanDatabase(context)
        database = db
        fun ruleJson(name: String, priority: Int?): JSONObject {
            val json = JSONObject().put("name", name).put("extension", "mkv")
                .put("target", "/Archive").put("enabled", true)
            if (priority != null) json.put("priority", priority)
            return json
        }
        // Duplicates, a negative, an absurd value, and a missing one:
        // raw order would show Huge, then the tied pair by name, then
        // Missing (0), then Negative.
        val incoming = JSONObject().put(
            "automationRules",
            org.json.JSONArray()
                .put(ruleJson("Beta", 5))
                .put(ruleJson("Negative", -5))
                .put(ruleJson("Huge", 999999))
                .put(ruleJson("Alpha", 5))
                .put(ruleJson("Missing", null)),
        )
        db.replaceBackupCollections(incoming, setOf("saved"))
        val rules = db.automationRules()
        assertEquals(
            listOf("Huge", "Alpha", "Beta", "Missing", "Negative"),
            rules.map { it.name },
        )
        assertEquals(listOf(5, 4, 3, 2, 1), rules.map { it.priority })

        // The snapshot restore path applies the same normalisation.
        db.restoreSnapshotReplacing(incoming, setOf("saved"))
        assertEquals(listOf(5, 4, 3, 2, 1), db.automationRules().map { it.priority })
    }

    @Test
    fun restoredLastRunAtCannotBeFutureOrEpoch() {
        val db = ScanDatabase(context)
        database = db
        val now = System.currentTimeMillis()
        fun ruleJson(name: String, lastRun: Long?): JSONObject {
            val json = JSONObject().put("name", name).put("extension", "mkv")
                .put("target", "/Archive").put("enabled", true)
            if (lastRun != null) json.put("lastRunAtMillis", lastRun)
            return json
        }
        val incoming = JSONObject().put(
            "automationRules",
            org.json.JSONArray()
                .put(ruleJson("Future", now + 86_400_000L))
                .put(ruleJson("Epoch", 0L))
                .put(ruleJson("Negative", -5L))
                .put(ruleJson("Real", now - 60_000L))
                .put(ruleJson("Never", null)),
        )
        db.replaceBackupCollections(incoming, setOf("saved"))
        val byName = db.automationRules().associateBy { it.name }
        // Future clamps to about now, never beyond it.
        assertTrue(byName.getValue("Future").lastRunAtMillis!! in now..System.currentTimeMillis())
        // 0/negative mean never run, not a 1970 date on the card.
        assertEquals(null, byName.getValue("Epoch").lastRunAtMillis)
        assertEquals(null, byName.getValue("Negative").lastRunAtMillis)
        assertEquals(now - 60_000L, byName.getValue("Real").lastRunAtMillis)
        assertEquals(null, byName.getValue("Never").lastRunAtMillis)

        // The snapshot restore path applies the same sanity.
        db.restoreSnapshotReplacing(incoming, setOf("saved"))
        val again = db.automationRules().associateBy { it.name }
        assertEquals(null, again.getValue("Epoch").lastRunAtMillis)
        assertTrue(again.getValue("Future").lastRunAtMillis!! <= System.currentTimeMillis())
    }

    @Test
    fun restoredDuplicateRuleItemResultsLastWinsNotRolledBack() {
        val db = ScanDatabase(context)
        database = db
        fun resultJson(ruleId: Long, status: String): JSONObject =
            JSONObject().put("ruleId", ruleId).put("operationId", 77L)
                .put("itemPath", "/same.mkv").put("status", status)
        // Same (operation, path) twice, as a merged backup can carry:
        // the UNIQUE constraint must not roll back the whole restore.
        val incoming = JSONObject()
            .put(
                "automationRules",
                org.json.JSONArray()
                    .put(
                        JSONObject().put("id", 41L).put("name", "First").put("extension", "mkv")
                            .put("target", "/Archive").put("enabled", true),
                    )
                    .put(
                        JSONObject().put("id", 42L).put("name", "Second").put("extension", "mkv")
                            .put("target", "/Archive").put("enabled", true),
                    ),
            )
            .put(
                "automationRuleItemResults",
                org.json.JSONArray()
                    .put(resultJson(41L, "Failed"))
                    .put(resultJson(42L, "Completed")),
            )
        db.replaceBackupCollections(incoming, setOf("saved"))
        val results = db.automationRuleItemResults(77L)
        assertEquals(1, results.size)
        // Last write wins, exactly like live recording.
        assertEquals(42L, results[0].ruleId)
        assertEquals("Completed", results[0].status)

        // The snapshot restore path applies the same resolution.
        db.restoreSnapshotReplacing(incoming, setOf("saved"))
        assertEquals(1, db.automationRuleItemResults(77L).size)
        assertEquals("Completed", db.automationRuleItemResults(77L)[0].status)
    }

    @Test
    fun restoredItemResultUpdatedAtCannotBeFutureOrFabricated() {
        val db = ScanDatabase(context)
        database = db
        val now = System.currentTimeMillis()
        fun resultJson(path: String, updatedAt: Long?): JSONObject {
            val json = JSONObject().put("ruleId", 41L).put("operationId", 77L)
                .put("itemPath", path).put("status", "Completed")
            if (updatedAt != null) json.put("updatedAt", updatedAt)
            return json
        }
        val incoming = JSONObject()
            .put(
                "automationRules",
                org.json.JSONArray().put(
                    JSONObject().put("id", 41L).put("name", "Rule").put("extension", "mkv")
                        .put("target", "/Archive").put("enabled", true),
                ),
            )
            .put(
                "automationRuleItemResults",
                org.json.JSONArray()
                    .put(resultJson("/future.mkv", now + 86_400_000L))
                    .put(resultJson("/negative.mkv", -5L))
                    .put(resultJson("/missing.mkv", null))
                    .put(resultJson("/real.mkv", now - 60_000L)),
            )
        db.replaceBackupCollections(incoming, setOf("saved"))
        val byPath = db.automationRuleItemResults(77L).associateBy { it.itemPath }
        // Future clamps to about now, never beyond it.
        assertTrue(byPath.getValue("/future.mkv").updatedAt in now..System.currentTimeMillis())
        // Negative/missing mean unknown (0), not a fabricated "now".
        assertEquals(0L, byPath.getValue("/negative.mkv").updatedAt)
        assertEquals(0L, byPath.getValue("/missing.mkv").updatedAt)
        assertEquals(now - 60_000L, byPath.getValue("/real.mkv").updatedAt)

        // The snapshot restore path applies the same sanity.
        db.restoreSnapshotReplacing(incoming, setOf("saved"))
        val again = db.automationRuleItemResults(77L).associateBy { it.itemPath }
        assertEquals(0L, again.getValue("/missing.mkv").updatedAt)
        assertTrue(again.getValue("/future.mkv").updatedAt <= System.currentTimeMillis())
    }

    @Test
    fun itemResultPathSpellingsCollapseToOneItem() {
        val db = ScanDatabase(context)
        database = db
        fun resultJson(path: String, status: String): JSONObject =
            JSONObject().put("ruleId", 41L).put("operationId", 77L)
                .put("itemPath", path).put("status", status)
        // Same item spelled three ways, as a merged backup can carry:
        // one file must not be counted three times on the rule card.
        val incoming = JSONObject()
            .put(
                "automationRules",
                org.json.JSONArray().put(
                    JSONObject().put("id", 41L).put("name", "Rule").put("extension", "mkv")
                        .put("target", "/Archive").put("enabled", true),
                ),
            )
            .put(
                "automationRuleItemResults",
                org.json.JSONArray()
                    .put(resultJson("//Movies//a.mkv", "Failed"))
                    .put(resultJson("/Movies/./a.mkv", "Failed"))
                    .put(resultJson("/Movies/a.mkv", "Completed"))
                    .put(resultJson("/Movies/.hidden.mkv", "Completed")),
            )
        db.replaceBackupCollections(incoming, setOf("saved"))
        val results = db.automationRuleItemResults(77L)
        assertEquals(listOf("/Movies/a.mkv", "/Movies/.hidden.mkv"), results.map { it.itemPath })
        // Last spelling wins, exactly like live recording.
        assertEquals("Completed", results[0].status)

        // Live recording collapses spellings the same way.
        db.recordAutomationRuleItemResult(41L, 78L, "//Movies//b.mkv", "Failed")
        db.recordAutomationRuleItemResult(41L, 78L, "/Movies/b.mkv", "Completed")
        assertEquals(1, db.automationRuleItemResults(78L).size)
        assertEquals("Completed", db.automationRuleItemResults(78L)[0].status)

        // The snapshot restore path applies the same identity.
        db.restoreSnapshotReplacing(incoming, setOf("saved"))
        assertEquals(2, db.automationRuleItemResults(77L).size)
    }

    @Test
    fun itemResultStatusSpellingsRestoreCanonically() {
        val db = ScanDatabase(context)
        database = db
        fun resultJson(path: String, status: String): JSONObject =
            JSONObject().put("ruleId", 41L).put("operationId", 77L)
                .put("itemPath", path).put("status", status)
        val incoming = JSONObject()
            .put(
                "automationRules",
                org.json.JSONArray().put(
                    JSONObject().put("id", 41L).put("name", "Rule").put("extension", "mkv")
                        .put("target", "/Archive").put("enabled", true),
                ),
            )
            .put(
                "automationRuleItemResults",
                org.json.JSONArray()
                    .put(resultJson("/Movies/a.mkv", " completed "))
                    .put(resultJson("/Movies/b.mkv", "FAILED"))
                    .put(resultJson("/Movies/c.mkv", "")),
            )
        db.replaceBackupCollections(incoming, setOf("saved"))
        assertEquals(
            listOf("Completed", "Failed", "Unknown"),
            db.automationRuleItemResults(77L).map { it.status },
        )
        // Live recording canonicalizes the same way.
        db.recordAutomationRuleItemResult(41L, 78L, "/Movies/d.mkv", "not  attempted")
        assertEquals("Not attempted", db.automationRuleItemResults(78L).single().status)
    }

    @Test
    fun itemResultErrorPaddingRestoresAndExportsCanonically() {
        val db = ScanDatabase(context)
        database = db
        fun resultJson(path: String, error: String): JSONObject =
            JSONObject().put("ruleId", 41L).put("operationId", 77L)
                .put("itemPath", path).put("status", "Failed").put("error", error)
        val incoming = JSONObject()
            .put(
                "automationRules",
                org.json.JSONArray().put(
                    JSONObject().put("id", 41L).put("name", "Rule").put("extension", "mkv")
                        .put("target", "/Archive").put("enabled", true),
                ),
            )
            .put(
                "automationRuleItemResults",
                org.json.JSONArray()
                    .put(resultJson("/Movies/a.mkv", "   "))
                    .put(resultJson("/Movies/b.mkv", "  boom \n")),
            )
        db.replaceBackupCollections(incoming, setOf("saved"))
        assertEquals(
            listOf("", "boom"),
            db.automationRuleItemResults(77L).map { it.error },
        )
        val exported = db.exportSnapshot().getJSONArray("automationRuleItemResults")
        assertEquals("", exported.getJSONObject(0).getString("error"))
        assertEquals("boom", exported.getJSONObject(1).getString("error"))
        // Live recording canonicalizes the same way.
        db.recordAutomationRuleItemResult(41L, 78L, "/Movies/c.mkv", "Failed", "  padded  ")
        assertEquals("padded", db.automationRuleItemResults(78L).single().error)
    }

    @Test
    fun ruleLastResultSpellingsRestoreAndExportCanonically() {
        val db = ScanDatabase(context)
        database = db
        fun ruleJson(id: Long, name: String, lastResult: String): JSONObject =
            JSONObject().put("id", id).put("name", name).put("extension", "mkv")
                .put("target", "/Archive").put("enabled", true)
                .put("lastResult", lastResult)
        val incoming = JSONObject().put(
            "automationRules",
            org.json.JSONArray()
                .put(ruleJson(41L, "Padded", " operation: 12 | Completed: 1/2 "))
                .put(ruleJson(42L, "Dead", "operation:0|Failed")),
        )
        db.replaceBackupCollections(incoming, setOf("saved"))
        val byName = db.automationRules().associateBy { it.name }
        assertEquals("operation:12|Completed: 1/2", byName.getValue("Padded").lastResult)
        assertEquals("Failed", byName.getValue("Dead").lastResult)
        val exported = db.exportSnapshot().getJSONArray("automationRules")
        val exportedByName = (0 until exported.length())
            .map { exported.getJSONObject(it) }
            .associateBy { it.getString("name") }
        assertEquals(
            "operation:12|Completed: 1/2",
            exportedByName.getValue("Padded").getString("lastResult"),
        )
        // Live run/preview writes canonicalize the same way.
        val paddedId = byName.getValue("Padded").id
        db.updateAutomationRuleRun(paddedId, " operation: 13 | Queued 2 files ")
        assertEquals(
            "operation:13|Queued 2 files",
            db.automationRules().first { it.id == paddedId }.lastResult,
        )
        db.updateAutomationRulePreview(paddedId, "  No matches ")
        assertEquals(
            "No matches",
            db.automationRules().first { it.id == paddedId }.lastResult,
        )
    }

    @Test
    fun ruleExtensionAndContainsSpellingsRestoreAndExportCanonically() {
        val db = ScanDatabase(context)
        database = db
        val incoming = JSONObject().put(
            "automationRules",
            org.json.JSONArray().put(
                JSONObject().put("id", 41L).put("name", "Spelling")
                    .put("extension", "*.MKV").put("contains", "  حلقة  ")
                    .put("target", "/Archive").put("enabled", true)
            ),
        )
        db.replaceBackupCollections(incoming, setOf("saved"))
        val restored = db.automationRules().single()
        assertEquals("mkv", restored.extension)
        assertEquals("حلقة", restored.containsText)
        assertTrue(restored.enabled)
        val exported = db.exportSnapshot().getJSONArray("automationRules").getJSONObject(0)
        assertEquals("mkv", exported.getString("extension"))
        assertEquals("حلقة", exported.getString("contains"))
        // Live save/update canonicalise the same way.
        val id = db.saveAutomationRule(
            restored.copy(id = 0L, name = "Live", extension = " .MP4 ", containsText = "  فيلم ")
        )
        val live = db.automationRules().first { it.id == id }
        assertEquals("mp4", live.extension)
        assertEquals("فيلم", live.containsText)
        db.updateAutomationRule(live.copy(extension = "*.AVI", containsText = "   "))
        val updated = db.automationRules().first { it.id == id }
        assertEquals("avi", updated.extension)
        assertEquals("", updated.containsText)
    }

    @Test
    fun rulePathSlashSpellingsRestoreAndExportCanonically() {
        val db = ScanDatabase(context)
        database = db
        val incoming = JSONObject().put(
            "automationRules",
            org.json.JSONArray()
                .put(
                    JSONObject().put("id", 41L).put("name", "Slashes")
                        .put("extension", "mkv").put("target", "//Archive//2026/")
                        .put("pathPrefix", "//Movies//Series/").put("enabled", true)
                )
                .put(
                    JSONObject().put("id", 42L).put("name", "Padded")
                        .put("extension", "mkv").put("target", "/Archive ")
                        .put("enabled", true)
                ),
        )
        db.replaceBackupCollections(incoming, setOf("saved"))
        val byName = db.automationRules().associateBy { it.name }
        assertEquals("/Archive/2026", byName.getValue("Slashes").targetPath)
        assertEquals("/Movies/Series", byName.getValue("Slashes").pathPrefix)
        assertTrue(byName.getValue("Slashes").enabled)
        // A padded folder name is a different folder: it stays raw and
        // the rule restores disabled for the editor to fix.
        assertEquals("/Archive ", byName.getValue("Padded").targetPath)
        assertFalse(byName.getValue("Padded").enabled)
        val exported = db.exportSnapshot().getJSONArray("automationRules")
        val exportedByName = (0 until exported.length())
            .map { exported.getJSONObject(it) }
            .associateBy { it.getString("name") }
        assertEquals("/Archive/2026", exportedByName.getValue("Slashes").getString("target"))
        assertEquals("/Movies/Series", exportedByName.getValue("Slashes").getString("pathPrefix"))
        // Live save canonicalises the same way.
        val id = db.saveAutomationRule(
            byName.getValue("Slashes").copy(
                id = 0L, name = "Live", targetPath = "//Live//", pathPrefix = "/Movies/"
            )
        )
        val live = db.automationRules().first { it.id == id }
        assertEquals("/Live", live.targetPath)
        assertEquals("/Movies", live.pathPrefix)
    }

    @Test
    fun ruleAccountUrlSpellingsRestoreAndExportCanonically() {
        val db = ScanDatabase(context)
        database = db
        val incoming = JSONObject().put(
            "automationRules",
            org.json.JSONArray()
                .put(
                    JSONObject().put("id", 51L).put("name", "Padded account")
                        .put("extension", "mkv").put("target", "/Archive")
                        .put("accountUrl", " https://Example.COM:443/ ")
                        .put("enabled", true)
                )
                .put(
                    JSONObject().put("id", 52L).put("name", "Dead account")
                        .put("extension", "mkv").put("target", "/Archive")
                        .put("accountUrl", " https://example.com?x=1 ")
                        .put("enabled", true)
                ),
        )
        db.replaceBackupCollections(incoming, setOf("saved"))
        val byName = db.automationRules().associateBy { it.name }
        assertEquals("https://example.com", byName.getValue("Padded account").accountUrl)
        assertTrue(byName.getValue("Padded account").enabled)
        // A dead account condition stays visible and restores disabled.
        assertEquals("https://example.com?x=1", byName.getValue("Dead account").accountUrl)
        assertFalse(byName.getValue("Dead account").enabled)
        val exported = db.exportSnapshot().getJSONArray("automationRules")
        val exportedByName = (0 until exported.length())
            .map { exported.getJSONObject(it) }
            .associateBy { it.getString("name") }
        assertEquals(
            "https://example.com",
            exportedByName.getValue("Padded account").getString("accountUrl")
        )
        // Live save canonicalises the same way.
        val id = db.saveAutomationRule(
            byName.getValue("Padded account").copy(
                id = 0L, name = "Live", accountUrl = " HTTP://Example.com:80/base/ "
            )
        )
        assertEquals(
            "http://example.com/base",
            db.automationRules().first { it.id == id }.accountUrl
        )
    }

    @Test
    fun ruleBlankAndPaddedNamesRestoreIdentifiablyButBlankStaysDisabled() {
        SettingsRepository(context).setLanguage("en")
        val db = ScanDatabase(context)
        database = db
        val incoming = JSONObject().put(
            "automationRules",
            org.json.JSONArray()
                .put(
                    JSONObject().put("id", 61L).put("name", "  Movies ")
                        .put("extension", "mkv").put("target", "/Archive")
                        .put("enabled", true)
                )
                .put(
                    JSONObject().put("id", 62L).put("name", "   ")
                        .put("extension", "mkv").put("target", "/Archive")
                        .put("move", true).put("enabled", true)
                )
                .put(
                    JSONObject().put("id", 63L)
                        .put("extension", "mp4").put("target", "/Archive")
                        .put("enabled", true)
                ),
        )
        db.replaceBackupCollections(incoming, setOf("saved"))
        val byName = db.automationRules().associateBy { it.name }
        assertEquals(setOf("Movies", "Restored rule", "Restored rule 2"), byName.keys)
        assertTrue(byName.getValue("Movies").enabled)
        // The invented fallback title must not enable a MOVE rule the
        // backup left nameless; the user renames and enables it.
        assertFalse(byName.getValue("Restored rule").enabled)
        assertFalse(byName.getValue("Restored rule 2").enabled)
        val exported = db.exportSnapshot().getJSONArray("automationRules")
        val exportedNames = (0 until exported.length())
            .map { exported.getJSONObject(it).getString("name") }.toSet()
        assertEquals(setOf("Movies", "Restored rule", "Restored rule 2"), exportedNames)
        // Live save trims padding the same way.
        val id = db.saveAutomationRule(
            byName.getValue("Movies").copy(id = 0L, name = "  Live ")
        )
        assertEquals("Live", db.automationRules().first { it.id == id }.name)
    }

    @Test
    fun liveRulePriorityClampsNegativeAndHugeOnSaveUpdateAndExport() {
        val db = ScanDatabase(context)
        database = db
        fun live(name: String, priority: Int) = AutomationRule(
            id = 0L, name = name, extension = "mkv", containsText = "",
            targetPath = "/Archive", move = false, priority = priority
        )
        val negativeId = db.saveAutomationRule(live("Negative", -5))
        val hugeId = db.saveAutomationRule(live("Huge", Int.MAX_VALUE))
        val normalId = db.saveAutomationRule(live("Normal", 7))
        val byId = db.automationRules().associateBy { it.id }
        assertEquals(0, byId.getValue(negativeId).priority)
        assertEquals(
            AutomationRuleManagement.MAX_PRIORITY,
            byId.getValue(hugeId).priority
        )
        assertEquals(7, byId.getValue(normalId).priority)
        // The old -1 button below zero and +1 above the cap stay clamped.
        db.updateAutomationRule(byId.getValue(normalId).copy(priority = -1))
        assertEquals(0, db.automationRules().first { it.id == normalId }.priority)
        db.updateAutomationRule(
            byId.getValue(hugeId).copy(
                priority = AutomationRuleManagement.MAX_PRIORITY + 1
            )
        )
        assertEquals(
            AutomationRuleManagement.MAX_PRIORITY,
            db.automationRules().first { it.id == hugeId }.priority
        )
        val exported = db.exportSnapshot().getJSONArray("automationRules")
        val exportedPriorities = (0 until exported.length())
            .map { exported.getJSONObject(it).getInt("priority") }
        assertTrue(exportedPriorities.all { it in 0..AutomationRuleManagement.MAX_PRIORITY })
    }

    @Test
    fun workflowSpellingsRestoreExportAndSaveCanonically() {
        val db = ScanDatabase(context)
        database = db
        val incoming = JSONObject().put(
            "batchWorkflows",
            org.json.JSONArray()
                .put(
                    JSONObject().put("name", "  Move movies ").put("extension", "*.MKV")
                        .put("contains", "  حلقة ").put("renameMode", 99)
                        .put("action", " move ").put("target", "//Archive//2026/")
                )
                .put(
                    JSONObject().put("name", "Unknown action").put("extension", "mp4")
                        .put("action", "DELETE").put("target", "/Archive")
                )
                .put(
                    JSONObject().put("name", "Root move").put("extension", "avi")
                        .put("action", "MOVE").put("target", "")
                ),
        )
        db.replaceBackupCollections(incoming, setOf("saved"))
        val byName = db.workflows().associateBy { it.name }
        val moved = byName.getValue("Move movies")
        assertEquals("mkv", moved.extension)
        assertEquals("حلقة", moved.containsText)
        assertEquals(-1, moved.renameMode)
        assertEquals("MOVE", moved.action)
        assertEquals("/Archive/2026", moved.targetPath)
        // Unknown action must not copy; targetless MOVE must not hit "/".
        assertEquals("NONE", byName.getValue("Unknown action").action)
        assertEquals("", byName.getValue("Unknown action").targetPath)
        assertEquals("NONE", byName.getValue("Root move").action)
        val exported = db.exportSnapshot().getJSONArray("batchWorkflows")
        val exportedByName = (0 until exported.length())
            .map { exported.getJSONObject(it) }
            .associateBy { it.getString("name") }
        assertEquals("MOVE", exportedByName.getValue("Move movies").getString("action"))
        assertEquals("mkv", exportedByName.getValue("Move movies").getString("extension"))
        // Live save canonicalises the same way.
        val id = db.saveWorkflow(
            SavedWorkflow(0L, " Live ", ".MP4", "", -1, "", "", "copy", "//Series/")
        )
        val live = db.workflows().first { it.id == id }
        assertEquals("Live", live.name)
        assertEquals("mp4", live.extension)
        assertEquals("COPY", live.action)
        assertEquals("/Series", live.targetPath)
    }

    @Test
    fun batchCommandFieldsRestoreExportAndSaveCanonically() {
        val db = ScanDatabase(context)
        database = db
        val incoming = JSONObject().put(
            "savedBatchCommands",
            org.json.JSONArray()
                .put(
                    JSONObject().put("name", "  أفلام ").put("mode", 3)
                        .put("first", "S01E").put("second", " 007 ")
                )
                .put(
                    JSONObject().put("name", "افلام").put("mode", 99)
                        .put("first", "S01E").put("second", "1")
                )
                .put(
                    JSONObject().put("name", "  ").put("mode", 2)
                        .put("first", " ").put("second", "X")
                ),
        )
        db.replaceBackupCollections(incoming, setOf("saved"))
        val commands = db.batchCommands()
        assertEquals(3, commands.size)
        val numbering = commands.first { it.name == "أفلام" }
        assertEquals(3, numbering.mode)
        assertEquals("7", numbering.second)
        // Duplicate folded name is uniquified; unknown mode and blank
        // find pattern fail inert instead of numbering/inserting.
        val unknown = commands.first { it.name == "افلام 2" }
        assertEquals(0, unknown.mode)
        assertEquals("", unknown.first)
        val blank = commands.first { it.name != "أفلام" && it.name != "افلام 2" }
        assertTrue(blank.name.isNotBlank())
        assertEquals(0, blank.mode)
        assertEquals("", blank.first)
        assertEquals("", blank.second)
        val exported = db.exportSnapshot().getJSONArray("savedBatchCommands")
        val exportedModes = (0 until exported.length())
            .map { exported.getJSONObject(it).getInt("mode") }
        assertTrue(exportedModes.all { it in 0..3 })
        // Live save canonicalises the same way.
        db.saveBatchCommand(" Live ", 1, " [HD]", "stale")
        val live = db.batchCommands().first { it.name == "Live" }
        assertEquals(" [HD]", live.first)
        assertEquals("", live.second)
    }

    @Test
    fun workflowBlankAndDuplicateNamesRestoreIdentifiably() {
        val db = ScanDatabase(context)
        database = db
        val incoming = JSONObject().put(
            "batchWorkflows",
            org.json.JSONArray()
                .put(
                    JSONObject().put("name", "  أفلام ").put("extension", "mkv")
                        .put("action", "MOVE").put("target", "/Archive")
                )
                .put(
                    JSONObject().put("name", "افلام").put("extension", "mp4")
                        .put("action", "NONE")
                )
                .put(
                    JSONObject().put("name", "  ").put("extension", "avi")
                        .put("action", "NONE")
                )
                .put(
                    JSONObject().put("extension", "srt").put("action", "NONE")
                ),
        )
        db.replaceBackupCollections(incoming, setOf("saved"))
        val workflows = db.workflows()
        assertEquals(4, workflows.size)
        assertTrue(workflows.all { it.name.isNotBlank() })
        assertEquals(4, workflows.map { it.name }.toSet().size)
        val byName = workflows.associateBy { it.name }
        // First spelling kept (trimmed) with its transfer intact; the
        // folded duplicate is uniquified, not merged or dropped.
        assertEquals("MOVE", byName.getValue("أفلام").action)
        assertEquals("/Archive", byName.getValue("أفلام").targetPath)
        assertEquals("mp4", byName.getValue("افلام 2").extension)
        val exported = db.exportSnapshot().getJSONArray("batchWorkflows")
        val exportedNames = (0 until exported.length())
            .map { exported.getJSONObject(it).getString("name") }
        assertTrue(exportedNames.all { it.isNotBlank() })
        assertEquals(4, exportedNames.toSet().size)
    }

    @Test
    fun clipboardFieldsSaveAndReadCanonically() {
        val db = ScanDatabase(context)
        database = db
        // Live save: " move " still cuts, the signed raw URL is not
        // persisted, and duplicate-spelled items paste once.
        db.saveClipboard(
            "https://list.example", "//Movies/", " move ",
            listOf(
                RemoteEntry("", "//Movies//a.mkv", false, 10L, "2026", "https://cdn.example/a?sign=x"),
                RemoteEntry("a.mkv", "/Movies/a.mkv", false, 10L, "2026", "https://cdn.example/a?sign=x"),
            ),
        )
        val saved = db.clipboard()!!
        assertEquals("MOVE", saved.operation)
        assertEquals("/Movies", saved.sourcePath)
        assertEquals(listOf("/Movies/a.mkv"), saved.items.map { it.path })
        assertEquals("", saved.items.single().url)
        // A stored unknown operation reads back as no clipboard at
        // all instead of silently copying.
        db.writableDatabase.update(
            "app_clipboard",
            ContentValues().apply { put("operation", "DELETE") },
            null, null,
        )
        assertEquals(null, db.clipboard())
    }

    @Test
    fun scanRunFieldsRestoreCanonicallyWithoutPhantomActiveScan() {
        val db = ScanDatabase(context)
        database = db
        val account = "https://list.example"
        fun scanJson() = JSONObject().put(
            "scanRuns",
            org.json.JSONArray()
                .put(
                    JSONObject().put("account", " $account/ ").put("mode", " temp ")
                        .put("started", 1_000L).put("finished", 0L).put("items", -2)
                        .put("status", " paused ").put("error", "token=<redacted>")
                        .put("requestsMade", 7).put("retries", 2),
                )
                .put(
                    JSONObject().put("account", account).put("mode", " full ")
                        .put("started", 2_000L).put("finished", 0L).put("items", 9)
                        .put("status", " completed ").put("added", -1),
                ),
        )
        // Strict (incremental metadata) path first, then the additive
        // snapshot path: both canonicalise the same way.
        db.replaceBackupCollections(scanJson(), setOf("scan"))
        assertFalse(db.hasActiveScan(account))
        assertTrue(db.hasSuccessfulIndexedScan(account))
        assertEquals("Completed", db.lastIndexedScan(account)?.split("|")?.get(3))
        val snapshot = db.scanRunSnapshot()
        assertEquals(2, snapshot.length())
        assertEquals("Failed", snapshot.getJSONObject(0).getString("status"))
        assertEquals(7, snapshot.getJSONObject(0).getInt("requestsMade"))
        assertEquals(2, snapshot.getJSONObject(0).getInt("retries"))
        assertFalse(snapshot.toString().contains("hunter2"))
        db.restoreSnapshotReplacing(scanJson(), setOf("scan"))
        assertFalse(db.hasActiveScan(account))
        assertEquals(2, db.scanRunSnapshot().length())
        // A terminal row stored with finished=0 is not superseded
        // into Cancelled by the next scan.
        db.supersedeUnfinishedScans(except = -1L)
        assertEquals("Completed", db.lastIndexedScan(account)?.split("|")?.get(3))
    }

    @Test
    fun remoteInventoryFieldsRestoreCanonicallyWithoutTwins() {
        val db = ScanDatabase(context)
        database = db
        val account = "https://list.example"
        val incoming = JSONObject().put(
            "remoteInventories",
            org.json.JSONArray().put(
                JSONObject().put("accountUrl", " $account/ ").put(
                    "files",
                    org.json.JSONArray()
                        .put(
                            JSONObject().put("name", "").put("path", "//Movies//a.mkv")
                                .put("directory", false).put("size", -5L)
                                .put("modified", " 2026 ").put("hash", "   "),
                        )
                        .put(
                            JSONObject().put("name", "a.mkv").put("path", "Movies/a.mkv")
                                .put("directory", false).put("size", 10L)
                                .put("modified", "2026").put("hash", "hash-a"),
                        )
                        .put(
                            JSONObject().put("name", "").put("path", "/Movies/")
                                .put("directory", true).put("size", 0L),
                        )
                        .put(
                            JSONObject().put("name", "ghost.mkv").put("path", "  ")
                                .put("directory", false).put("size", 1L),
                        ),
                ),
            ),
        )
        db.restoreSnapshotReplacing(incoming, setOf("cloud"))
        val items = db.remoteInventory(account)
        assertEquals(listOf("/Movies", "/Movies/a.mkv"), items.map { it.path }.sorted())
        val file = items.single { !it.isDirectory }
        assertEquals("a.mkv", file.name)
        assertEquals(10L, file.size)
        assertEquals("hash-a", file.hash)
        assertEquals(2, db.remoteCount(account))
        assertEquals(10L, db.totalRemoteSizeAll())
        // Blank name healed to a video mime, so recent videos see it.
        assertEquals(listOf("/Movies/a.mkv"), db.recentRemoteVideos(account).map { it.path })
        // Incremental upsert spelling lands on the same row.
        db.saveRemoteInventory(
            "$account/",
            listOf(FileItem("", "//Movies//b.mkv", false, 3L, "2026", hash = " ")),
        )
        assertEquals(3, db.remoteCount(account))
        assertEquals(0, db.remoteDuplicateCountAll())
        db.removeRemoteInventory(account, "Movies/b.mkv")
        assertEquals(2, db.remoteCount(account))
    }

    @Test
    fun activityFieldsRestoreCanonicallyAndIncrementalDoesNotDuplicate() {
        val db = ScanDatabase(context)
        database = db
        val future = System.currentTimeMillis() + 86_400_000L
        fun activityJson() = JSONObject()
            .put("backupKind", "Incremental")
            .put(
                "activity",
                org.json.JSONArray()
                    .put(
                        JSONObject().put("action", " SYNC ")
                            .put("detail", "token=hunter2 done").put("time", future),
                    )
                    .put(JSONObject().put("action", "  ").put("detail", "").put("time", 5L))
                    .put(JSONObject().put("action", "OLD").put("detail", "no time")),
            )
        db.restoreSnapshot(activityJson(), setOf("activity"))
        // Restoring the same incremental backup again adds nothing.
        db.restoreSnapshot(activityJson(), setOf("activity"))
        val snapshot = db.activitySnapshot()
        assertEquals(2, snapshot.length())
        val details = (0 until snapshot.length())
            .map { snapshot.getJSONObject(it).getString("detail") }
        assertTrue(details.none { it.contains("hunter2") })
        val times = (0 until snapshot.length())
            .map { snapshot.getJSONObject(it).getLong("time") }
        assertTrue(times.all { it in 0..System.currentTimeMillis() })
        // Missing time stayed unknown (0), not invented as "now".
        assertTrue(times.contains(0L))
        assertTrue(db.logs().none { it.contains("hunter2") })
    }

    @Test
    fun fingerprintFieldsRestoreCanonicallyWithoutTwins() {
        val db = ScanDatabase(context)
        database = db
        val account = "https://list.example"
        fun fingerprintJson() = JSONObject().put(
            "fingerprints",
            org.json.JSONArray()
                .put(
                    JSONObject().put("account", " $account/ ")
                        .put("path", "folder://Movies/")
                        .put("fingerprint", " fp-movies ")
                        .put("created", 1_000L),
                )
                .put(
                    JSONObject().put("account", account)
                        .put("path", "FOLDER:Movies")
                        .put("fingerprint", "fp-movies")
                        .put("algorithm", "samavod-meta-sha256-v1")
                        .put("created", 2_000L),
                )
                .put(
                    JSONObject().put("account", account)
                        .put("path", "folder:/Movies/Sub")
                        .put("fingerprint", "fp-sub")
                        .put("algorithm", " SAMAVOD-FOLDER-META-SHA256-V1 ")
                        .put("created", System.currentTimeMillis() + 86_400_000L),
                )
                .put(
                    JSONObject().put("account", account)
                        .put("path", "Movies//a.mkv")
                        .put("fingerprint", "fp-item"),
                ),
        )
        // Strict (incremental metadata) path first, then the additive
        // snapshot path: both canonicalise the same way, twins once.
        db.replaceBackupCollections(fingerprintJson(), setOf("scan"))
        assertEquals("fp-movies", db.folderFingerprint(account, "/Movies/"))
        assertEquals(
            mapOf("/Movies/Sub" to "fp-sub"),
            db.folderFingerprintsUnder(account, "Movies"),
        )
        assertEquals(1, db.cachedSubtreeFolderCount(account, "/Movies"))
        assertEquals(3, db.fingerprintCount(account))
        val snapshot = db.fingerprintSnapshot()
        assertEquals(3, snapshot.length())
        val algorithms = (0 until snapshot.length())
            .map { snapshot.getJSONObject(it).getString("algorithm") }
        assertEquals(
            listOf(
                "SAMAVOD-FOLDER-META-SHA256-v1",
                "SAMAVOD-FOLDER-META-SHA256-v1",
                "SAMAVOD-META-SHA256-v1",
            ),
            algorithms.sorted(),
        )
        val created = (0 until snapshot.length())
            .map { snapshot.getJSONObject(it).getLong("created") }
        assertTrue(created.all { it in 0..System.currentTimeMillis() })
        db.restoreSnapshotReplacing(fingerprintJson(), setOf("scan"))
        assertEquals(3, db.fingerprintCount(account))
        assertEquals("fp-movies", db.folderFingerprint("$account/", "Movies"))
    }

    @Test
    fun localMediaFieldsRestoreCanonicallyWithoutTwins() {
        val db = ScanDatabase(context)
        database = db
        val future = System.currentTimeMillis() + 86_400_000L
        val incoming = JSONObject().put(
            "localFiles",
            org.json.JSONArray()
                .put(
                    JSONObject().put("name", "")
                        .put("uri", " content://media/a.mkv ")
                        .put("size", -5L)
                        .put("mime", "application/octet-stream")
                        .put("modified", future).put("hash", "   "),
                )
                .put(
                    JSONObject().put("name", "a.mkv")
                        .put("uri", "content://media/a.mkv")
                        .put("size", 10L).put("modified", 2_000L)
                        .put("hash", "hash-a"),
                )
                .put(
                    JSONObject().put("name", "ghost.mkv")
                        .put("uri", " null ").put("size", 1L),
                )
                .put(
                    JSONObject().put("name", "b.mp4")
                        .put("uri", "content://media/b.mp4")
                        .put("size", 20L).put("mime", " VIDEO/MP4 ")
                        .put("modified", 3_000L).put("hash", " hash-a "),
                ),
        )
        db.restoreSnapshotReplacing(incoming, setOf("device"))
        val items = db.items()
        assertEquals(
            listOf("content://media/a.mkv", "content://media/b.mp4"),
            items.map { it.uri }.sorted(),
        )
        assertEquals(2, db.count())
        assertEquals(30L, db.totalSize())
        // Blank name + generic mime healed: both are recent videos,
        // and the future modified no longer pins a.mkv on top.
        assertEquals(
            listOf("content://media/b.mp4", "content://media/a.mkv"),
            db.recentVideos().map { it.uri },
        )
        assertEquals(listOf("a.mkv"), db.items("A.MKV").map { it.name })
        assertEquals(2, db.items(type = "video").size)
        // Whitespace-padded twin hash is one duplicate pair, and a
        // padded remove reaches the stored row.
        assertEquals(1, db.localDuplicateCount())
        db.remove(" content://media/b.mp4 ")
        assertEquals(1, db.count())
        assertEquals(0, db.localDuplicateCount())
    }


    @Test
    fun restoringPrivacyOffClearsRecordedHistoryAndLogs() {
        val db = ScanDatabase(context)
        database = db
        db.put("keep.mp4", "content://media/keep", 10L, "video/mp4", 1L, "keep")
        db.addRecent("https://example.invalid", "/Movies")
        db.addRecentFile("https://example.invalid", "/Movies/keep.mp4")
        db.operation("TEST", "diagnostic detail")
        assertTrue(db.recent().isNotEmpty())
        assertTrue(db.recentFiles().isNotEmpty())
        assertTrue(db.logs().isNotEmpty())

        val manager = BackupManager(db, context)
        val incoming = JSONObject(manager.export())
        incoming.getJSONObject("appSettings")
            .put("recent_history_enabled", false)
            .put("diagnostic_logging_enabled", false)
        replaceChecksum(incoming)

        manager.restore(incoming.toString(2), setOf("settings"))

        val prefs = context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)
        assertFalse(prefs.getBoolean("recent_history_enabled", true))
        assertFalse(prefs.getBoolean("diagnostic_logging_enabled", true))
        assertTrue("Restored privacy-off must clear recorded recent locations", db.recent().isEmpty())
        assertTrue("Restored privacy-off must clear recorded recent files", db.recentFiles().isEmpty())
        assertTrue("Restored privacy-off must clear diagnostic logs", db.logs().isEmpty())
        assertEquals(listOf("content://media/keep"), db.items().map { it.uri })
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
