package com.samavod.vod

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScanDatabaseMigrationTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    @After
    fun cleanDatabase() {
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun upgradesVersion13To22WithoutLosingExistingScanRowsOrCheckpoint() {
        val legacy = context.openOrCreateDatabase("samavod.db", Context.MODE_PRIVATE, null)
        legacy.execSQL(
            "CREATE TABLE operation_queue(id INTEGER PRIMARY KEY, type TEXT, source TEXT, target TEXT, total INTEGER, completed INTEGER, status TEXT, error TEXT, created INTEGER, updated INTEGER, resume_payload TEXT NOT NULL DEFAULT '')"
        )
        legacy.execSQL("CREATE TABLE automation_rules(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,extension TEXT NOT NULL DEFAULT '',contains_text TEXT NOT NULL DEFAULT '',target_path TEXT NOT NULL,move INTEGER NOT NULL DEFAULT 0,created INTEGER NOT NULL)")
        legacy.execSQL(
            """
            CREATE TABLE scan_runs(
                id INTEGER PRIMARY KEY,
                account_url TEXT NOT NULL,
                mode TEXT NOT NULL,
                started INTEGER NOT NULL,
                finished INTEGER NOT NULL DEFAULT 0,
                item_count INTEGER NOT NULL DEFAULT 0,
                status TEXT NOT NULL,
                error TEXT NOT NULL DEFAULT '',
                added_count INTEGER NOT NULL DEFAULT 0,
                modified_count INTEGER NOT NULL DEFAULT 0,
                deleted_count INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        legacy.execSQL(
            """
            CREATE TABLE remote_scan_checkpoint(
                run_id INTEGER PRIMARY KEY,
                account_url TEXT NOT NULL,
                mode TEXT NOT NULL,
                root TEXT NOT NULL,
                created INTEGER NOT NULL
            )
            """.trimIndent()
        )
        legacy.execSQL(
            "INSERT INTO scan_runs(id,account_url,mode,started,item_count,status) VALUES(7,'https://list.example','FULL',1234,42,'Interrupted')"
        )
        legacy.execSQL(
            "INSERT INTO remote_scan_checkpoint(run_id,account_url,mode,root,created) VALUES(7,'https://list.example','FULL','/media',1235)"
        )
        legacy.version = 13
        legacy.close()

        val helper = ScanDatabase(context)
        try {
            val upgraded = helper.writableDatabase
            assertEquals(25, upgraded.version)

            upgraded.rawQuery(
                "SELECT account_url,mode,root FROM remote_scan_checkpoint WHERE run_id=7",
                null
            ).use { cursor ->
                assertTrue("Legacy checkpoint must survive the migration", cursor.moveToFirst())
                assertEquals("https://list.example", cursor.getString(0))
                assertEquals("FULL", cursor.getString(1))
                assertEquals("/media", cursor.getString(2))
            }

            upgraded.rawQuery(
                "SELECT item_count,status FROM scan_runs WHERE id=7",
                null
            ).use { cursor ->
                assertTrue("Legacy scan history must survive the migration", cursor.moveToFirst())
                assertEquals(42, cursor.getInt(0))
                assertEquals("Interrupted", cursor.getString(1))
            }

            val checkpointColumns = tableColumns(upgraded, "remote_scan_checkpoint")
            assertTrue(checkpointColumns.containsAll(setOf(
                "active_path", "next_page", "page_total", "first_page_fingerprint"
            )))
            val scanColumns = tableColumns(upgraded, "scan_runs")
            assertTrue(scanColumns.containsAll(setOf(
                "requests_made", "folders_skipped", "requests_avoided", "retry_count", "current_path"
            )))
            assertTrue(tableExists(upgraded, "remote_scan_page_items"))
            assertTrue(tableExists(upgraded, "temporary_scan"))
        } finally {
            helper.close()
        }
    }

    @Test
    fun upgradesVersion16ByCreatingTemporaryScanTable() {
        val legacy = context.openOrCreateDatabase("samavod.db", Context.MODE_PRIVATE, null)
        legacy.execSQL(
            "CREATE TABLE operation_queue(id INTEGER PRIMARY KEY, type TEXT, source TEXT, target TEXT, total INTEGER, completed INTEGER, status TEXT, error TEXT, created INTEGER, updated INTEGER, resume_payload TEXT NOT NULL DEFAULT '')"
        )
        legacy.execSQL("CREATE TABLE automation_rules(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,extension TEXT NOT NULL DEFAULT '',contains_text TEXT NOT NULL DEFAULT '',target_path TEXT NOT NULL,move INTEGER NOT NULL DEFAULT 0,created INTEGER NOT NULL)")
        legacy.version = 16
        legacy.close()

        val helper = ScanDatabase(context)
        try {
            val upgraded = helper.writableDatabase
            assertEquals(25, upgraded.version)
            assertTrue(tableExists(upgraded, "temporary_scan"))
            val columns = tableColumns(upgraded, "temporary_scan")
            assertTrue(columns.containsAll(setOf(
                "account_url", "path", "name", "is_dir", "size", "modified", "hash", "root", "created"
            )))
            assertTrue(tableColumns(upgraded, "operation_queue").contains("account_scope_known"))
            assertTrue(tableExists(upgraded, "operation_accounts"))
        } finally {
            helper.close()
        }
    }

    @Test
    fun temporaryScanDoesNotReplaceLastIndexedAccountScan() {
        val helper = ScanDatabase(context)
        try {
            val full = helper.beginScan("https://a.example", "FULL")
            helper.finishScan(full, 12, "Completed")
            val temporary = helper.beginScan("https://a.example", "TEMP")
            helper.finishScan(temporary, 99, "Completed")

            val indexed = helper.lastIndexedScan("https://a.example")!!.split("|")
            assertEquals("FULL", indexed[0])
            assertEquals("12", indexed[2])
            assertEquals("Completed", indexed[3])
        } finally {
            helper.close()
        }
    }

    @Test
    fun migrationBackfillsExplicitAccountMetadataAndKeepsUnknownRowsUnknown() {
        val legacy = context.openOrCreateDatabase("samavod.db", Context.MODE_PRIVATE, null)
        legacy.execSQL(
            "CREATE TABLE operation_queue(id INTEGER PRIMARY KEY, type TEXT, source TEXT, target TEXT, total INTEGER, completed INTEGER, status TEXT, error TEXT, created INTEGER, updated INTEGER, resume_payload TEXT NOT NULL DEFAULT '')"
        )
        legacy.execSQL("CREATE TABLE automation_rules(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,extension TEXT NOT NULL DEFAULT '',contains_text TEXT NOT NULL DEFAULT '',target_path TEXT NOT NULL,move INTEGER NOT NULL DEFAULT 0,created INTEGER NOT NULL)")
        legacy.execSQL(
            """INSERT INTO operation_queue(id,type,resume_payload) VALUES
                (1,'Download','{"kind":"download","account":"https://a.example"}'),
                (2,'Rename','')"""
        )
        legacy.version = 17
        legacy.close()

        val helper = ScanDatabase(context)
        try {
            val upgraded = helper.writableDatabase
            assertEquals(25, upgraded.version)
            assertEquals(listOf("https://a.example"), helper.operationAccounts(1))
            assertEquals("Download", helper.tasks().first { it.id == 1L }.type)
            assertTrue(helper.operationScopeKnown(1))
            assertTrue(!helper.operationScopeKnown(2))
            assertNull(helper.operationCountForAccount("https://a.example"))
        } finally {
            helper.close()
        }
    }

    @Test
    fun upgradesVersion18AutomationRulesWithoutLosingExistingRules() {
        val legacy = context.openOrCreateDatabase("samavod.db", Context.MODE_PRIVATE, null)
        legacy.execSQL(
            "CREATE TABLE automation_rules(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,extension TEXT NOT NULL DEFAULT '',contains_text TEXT NOT NULL DEFAULT '',target_path TEXT NOT NULL,move INTEGER NOT NULL DEFAULT 0,created INTEGER NOT NULL)"
        )
        legacy.execSQL(
            "INSERT INTO automation_rules(id,name,extension,contains_text,target_path,move,created) VALUES(7,'Old rule','mkv','show','/Archive',0,1234)"
        )
        legacy.version = 18
        legacy.close()

        val helper = ScanDatabase(context)
        try {
            val upgraded = helper.writableDatabase
            assertEquals(25, upgraded.version)
            val columns = tableColumns(upgraded, "automation_rules")
            assertTrue(columns.containsAll(setOf(
                "enabled", "priority", "min_size_bytes", "max_size_bytes",
                "modified_before", "modified_after", "path_prefix", "account_url",
                "last_run_at", "last_result"
            )))
            val rule = helper.automationRules().single()
            assertEquals(7L, rule.id)
            assertEquals("Old rule", rule.name)
            assertTrue(rule.enabled)
            assertEquals(0, rule.priority)
            assertNull(rule.minSizeBytes)
            assertEquals("", rule.lastResult)
        } finally {
            helper.close()
        }
    }

    @Test
    fun storesAndUpdatesAdvancedRuleCriteriaAndExecutionResult() {
        val helper = ScanDatabase(context)
        try {
            val id = helper.saveAutomationRule(
                AutomationRule(
                    0, "Large media", "mkv", "concert", "/Archive", true,
                    enabled = false, priority = 8, minSizeBytes = 1024,
                    maxSizeBytes = 4096, modifiedBeforeMillis = 2000,
                    modifiedAfterMillis = 1000, pathPrefix = "/media",
                    accountUrl = "https://a.example"
                )
            )
            val saved = helper.automationRules().single()
            assertEquals(id, saved.id)
            assertFalse(saved.enabled)
            assertEquals(8, saved.priority)
            assertEquals(1024L, saved.minSizeBytes)
            assertEquals(4096L, saved.maxSizeBytes)
            assertEquals("/media", saved.pathPrefix)
            assertEquals("https://a.example", saved.accountUrl)

            helper.updateAutomationRule(saved.copy(enabled = true, priority = 10))
            helper.updateAutomationRuleRun(id, "Queued 3 items", 3000)
            val updated = helper.automationRules().single()
            assertTrue(updated.enabled)
            assertEquals(10, updated.priority)
            assertEquals(3000L, updated.lastRunAtMillis)
            assertEquals("Queued 3 items", updated.lastResult)
        } finally {
            helper.close()
        }
    }

    @Test
    fun upgradesVersion19AndPersistsEveryRuleItemResult() {
        val legacy = context.openOrCreateDatabase("samavod.db", Context.MODE_PRIVATE, null)
        legacy.execSQL(
            "CREATE TABLE automation_rules(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,extension TEXT NOT NULL DEFAULT '',contains_text TEXT NOT NULL DEFAULT '',target_path TEXT NOT NULL,move INTEGER NOT NULL DEFAULT 0,created INTEGER NOT NULL,enabled INTEGER NOT NULL DEFAULT 1,priority INTEGER NOT NULL DEFAULT 0,min_size_bytes INTEGER,max_size_bytes INTEGER,modified_before INTEGER,modified_after INTEGER,path_prefix TEXT NOT NULL DEFAULT '',account_url TEXT NOT NULL DEFAULT '',last_run_at INTEGER,last_result TEXT NOT NULL DEFAULT '')"
        )
        legacy.execSQL(
            "INSERT INTO automation_rules(id,name,extension,target_path,created) VALUES(9,'Rule','mkv','/Archive',100)"
        )
        legacy.version = 19
        legacy.close()

        val helper = ScanDatabase(context)
        try {
            val upgraded = helper.writableDatabase
            assertEquals(25, upgraded.version)
            assertTrue(tableExists(upgraded, "automation_rule_item_results"))
            assertEquals("Rule", helper.automationRules().single().name)
            helper.recordAutomationRuleItemResult(9L, 42L, "/Movies/a.mkv", "Completed")
            helper.recordAutomationRuleItemResult(9L, 42L, "/Movies/b.mkv", "Failed", "Network error")
            val results = helper.automationRuleItemResults(42L)
            assertEquals(2, results.size)
            assertEquals(listOf("Completed", "Failed"), results.map { it.status })
            assertEquals("Network error", results.last().error)
        } finally {
            helper.close()
        }
    }

    @Test
    fun previewStatusDoesNotOverwriteLastExecutionTimestamp() {
        val helper = ScanDatabase(context)
        try {
            val id = helper.saveAutomationRule(
                AutomationRule(0, "Preview", "mkv", "", "/Archive", false)
            )
            helper.updateAutomationRuleRun(id, "Queued", 3000L)
            helper.updateAutomationRulePreview(id, "Previewed 4 files; not executed")
            val saved = helper.automationRules().single()
            assertEquals(3000L, saved.lastRunAtMillis)
            assertEquals("Previewed 4 files; not executed", saved.lastResult)
        } finally {
            helper.close()
        }
    }

    @Test
    fun backupAndRestorePreserveAdvancedAutomationRuleSettings() {
        val helper = ScanDatabase(context)
        try {
            val ruleId = helper.saveAutomationRule(
                AutomationRule(
                    0, "Old media", "mkv", "film", "/Archive", true,
                    enabled = false, priority = 4, minSizeBytes = 500,
                    maxSizeBytes = 5000, modifiedBeforeMillis = 9000,
                    modifiedAfterMillis = 1000, pathPrefix = "/media",
                    accountUrl = "https://a.example", lastRunAtMillis = 8000,
                    lastResult = "Completed: 2 items"
                )
            )
            helper.recordAutomationRuleItemResult(ruleId, 88L, "/media/one.mkv", "Completed")
            helper.recordAutomationRuleItemResult(ruleId, 88L, "/media/two.mkv", "Failed", "No permission")
            val snapshot = helper.exportSnapshot()
            helper.restoreSnapshotReplacing(snapshot, setOf("saved"))
            val restored = helper.automationRules().single()
            assertEquals("Old media", restored.name)
            assertFalse(restored.enabled)
            assertEquals(4, restored.priority)
            assertEquals(500L, restored.minSizeBytes)
            assertEquals(5000L, restored.maxSizeBytes)
            assertEquals(9000L, restored.modifiedBeforeMillis)
            assertEquals(1000L, restored.modifiedAfterMillis)
            assertEquals("/media", restored.pathPrefix)
            assertEquals("https://a.example", restored.accountUrl)
            assertEquals(8000L, restored.lastRunAtMillis)
            assertEquals("Completed: 2 items", restored.lastResult)
            val itemResults = helper.automationRuleItemResults(88L)
            assertEquals(2, itemResults.size)
            assertEquals(ruleId, itemResults.first().ruleId)
            assertEquals(88L, itemResults.first().operationId)
            assertEquals("/media/one.mkv", itemResults.first().itemPath)
            assertEquals("Completed", itemResults.first().status)
            assertEquals("/media/two.mkv", itemResults.last().itemPath)
            assertEquals("Failed", itemResults.last().status)
            assertEquals("No permission", itemResults.last().error)
            assertTrue(itemResults.all { it.updatedAt > 0L })
        } finally {
            helper.close()
        }
    }

    @Test
    fun updatesSavedWorkflowWithoutCreatingDuplicate() {
        val helper = ScanDatabase(context)
        try {
            val id = helper.saveWorkflow(SavedWorkflow(0, "Original", "mkv", "", -1, "", "", "COPY", "/Archive"))
            val original = helper.workflows().single()
            assertEquals(id, original.id)
            helper.updateWorkflow(original.copy(name = "Edited", action = "MOVE", targetPath = "/Series"))
            val updated = helper.workflows().single()
            assertEquals(id, updated.id)
            assertEquals("Edited", updated.name)
            assertEquals("MOVE", updated.action)
            assertEquals("/Series", updated.targetPath)
        } finally {
            helper.close()
        }
    }


    @Test
    fun upgradesVersion20RecentFilesWithoutLosingExistingRows() {
        val legacy = context.openOrCreateDatabase("samavod.db", Context.MODE_PRIVATE, null)
        legacy.execSQL("CREATE TABLE recent_files(id INTEGER PRIMARY KEY, account_url TEXT NOT NULL, path TEXT NOT NULL, opened INTEGER NOT NULL, UNIQUE(account_url,path))")
        legacy.execSQL("INSERT INTO recent_files(id,account_url,path,opened) VALUES(3,'https://a.example','/Movies/film.mkv',1234)")
        legacy.version = 20
        legacy.close()

        val helper = ScanDatabase(context)
        try {
            val upgraded = helper.writableDatabase
            assertEquals(25, upgraded.version)
            assertTrue(tableColumns(upgraded, "recent_files").containsAll(setOf("label", "kind")))
            val recent = helper.recentFileEntries().single()
            assertEquals("https://a.example", recent.account)
            assertEquals("/Movies/film.mkv", recent.path)
            assertEquals(1234L, recent.opened)
            assertEquals("film.mkv", recent.label)
            assertEquals("file", recent.kind)
        } finally {
            helper.close()
        }
    }

    @Test
    fun favoritesAndRecentHistoryAreDeduplicatedAndAccountScoped() {
        val helper = ScanDatabase(context)
        try {
            helper.favorite("https://a.example", "/Movies/film.mkv", "Film", "file")
            helper.favorite("https://a.example", "/Movies/film.mkv", "Film renamed", "file")
            helper.favorite("https://b.example", "/Movies/film.mkv", "Film", "file")
            assertEquals(2, helper.favoriteEntries().size)
            assertEquals("Film renamed", helper.favoriteEntries().first { it.account == "https://a.example" }.label)

            helper.addRecentFile("https://a.example", "/Movies/film.mkv", "Film", "file")
            helper.addRecentFile("https://a.example", "/Movies/film.mkv", "Film updated", "file")
            helper.addRecentFile("https://b.example", "/Movies/film.mkv", "Film", "file")
            assertEquals(2, helper.recentFileEntries().size)
            assertEquals("Film updated", helper.recentFileEntries().first { it.account == "https://a.example" }.label)

            helper.removeRecentFile("https://a.example", "/Movies/film.mkv")
            assertEquals(1, helper.recentFileEntries().size)
            assertEquals("https://b.example", helper.recentFileEntries().single().account)
            helper.addRecentFile("https://a.example", "/Movies/film.mkv", "Film restored", "video/*")

            helper.addRecent("https://a.example", "/Movies")
            helper.clearRecentHistory()
            assertTrue(helper.recentFileEntries().isEmpty())
            assertTrue(helper.recent().isEmpty())
            assertEquals(2, helper.favoriteEntries().size)
        } finally {
            helper.close()
        }
    }


    @Test
    fun upgradesVersion23FavoritesWithUnknownAddedAt() {
        val legacy = context.openOrCreateDatabase("samavod.db", Context.MODE_PRIVATE, null)
        legacy.execSQL("CREATE TABLE favorites(id INTEGER PRIMARY KEY, account_url TEXT NOT NULL, path TEXT NOT NULL, label TEXT NOT NULL, kind TEXT NOT NULL, UNIQUE(account_url,path))")
        legacy.execSQL("INSERT INTO favorites(id,account_url,path,label,kind) VALUES(5,'https://a.example','/Movies/film.mkv','Film','file')")
        legacy.version = 23
        legacy.close()

        val helper = ScanDatabase(context)
        try {
            val upgraded = helper.writableDatabase
            assertEquals(25, upgraded.version)
            assertTrue(tableColumns(upgraded, "favorites").contains("added_at"))
            val favorite = helper.favoriteEntries().single()
            assertEquals("Film", favorite.label)
            // Pre-existing favorites have no known add time; 0, not invented.
            assertEquals(0L, favorite.addedAt)
            // Re-adding a legacy favorite stamps it from then on.
            helper.favorite("https://a.example", "/Movies/film.mkv", "Film", "file", addedAt = 1_700_000_000_000L)
            assertEquals(1_700_000_000_000L, helper.favoriteEntries().single().addedAt)
        } finally {
            helper.close()
        }
    }


    @Test
    fun upgradesVersion24CollapsingStoredFavoriteAndRecentTwins() {
        val legacy = context.openOrCreateDatabase("samavod.db", Context.MODE_PRIVATE, null)
        legacy.execSQL("CREATE TABLE favorites(id INTEGER PRIMARY KEY, account_url TEXT NOT NULL, path TEXT NOT NULL, label TEXT NOT NULL, kind TEXT NOT NULL, added_at INTEGER NOT NULL DEFAULT 0, UNIQUE(account_url,path))")
        legacy.execSQL("CREATE TABLE recent_locations(id INTEGER PRIMARY KEY, account_url TEXT NOT NULL, path TEXT NOT NULL, opened INTEGER NOT NULL, UNIQUE(account_url,path))")
        legacy.execSQL("CREATE TABLE recent_files(id INTEGER PRIMARY KEY, account_url TEXT NOT NULL, path TEXT NOT NULL, opened INTEGER NOT NULL, label TEXT NOT NULL DEFAULT '', kind TEXT NOT NULL DEFAULT 'file', UNIQUE(account_url,path))")
        // Twins stored before identity normalisation, plus a root row that
        // must stay "/" and a different account that must stay separate.
        legacy.execSQL("INSERT INTO favorites(account_url,path,label,kind,added_at) VALUES('https://a.example/','/Movies/','Movies','folder',300)")
        legacy.execSQL("INSERT INTO favorites(account_url,path,label,kind,added_at) VALUES('https://a.example','/Movies','أفلامي','folder',100)")
        legacy.execSQL("INSERT INTO favorites(account_url,path,label,kind,added_at) VALUES('https://b.example','/Movies','Other','folder',200)")
        legacy.execSQL("INSERT INTO recent_locations(account_url,path,opened) VALUES('https://a.example/','/Movies/',10)")
        legacy.execSQL("INSERT INTO recent_locations(account_url,path,opened) VALUES('https://a.example','/Movies',30)")
        legacy.execSQL("INSERT INTO recent_locations(account_url,path,opened) VALUES('https://a.example','/',20)")
        legacy.execSQL("INSERT INTO recent_files(account_url,path,opened,label,kind) VALUES('https://a.example/','/Movies/film.mkv/',10,'Old','file')")
        legacy.execSQL("INSERT INTO recent_files(account_url,path,opened,label,kind) VALUES('https://a.example','/Movies/film.mkv',40,'Film','video/mp4')")
        legacy.version = 24
        legacy.close()

        val helper = ScanDatabase(context)
        try {
            assertEquals(25, helper.writableDatabase.version)
            val favorites = helper.favoriteEntries()
            assertEquals(2, favorites.size)
            val merged = favorites.single { it.account == "https://a.example" }
            assertEquals("/Movies", merged.path)
            // Canonical twin's custom label wins; earliest known added_at.
            assertEquals("أفلامي", merged.label)
            assertEquals(100L, merged.addedAt)
            assertTrue(helper.isFavorite("https://a.example/", "/Movies/"))
            val recent = helper.recent()
            assertEquals(2, recent.size)
            assertEquals(30L, recent.single { it.second == "/Movies" }.third)
            assertEquals(20L, recent.single { it.second == "/" }.third)
            val files = helper.recentFileEntries()
            assertEquals(1, files.size)
            assertEquals(40L, files.single().opened)
            assertEquals("Film", files.single().label)
            assertEquals("video/mp4", files.single().kind)
        } finally {
            helper.close()
        }
    }


    @Test
    fun removingAutomationRuleAlsoRemovesItsItemResultsOnly() {
        val helper = ScanDatabase(context)
        try {
            val doomed = helper.saveAutomationRule(AutomationRule(0, "Doomed", "mkv", "", "/Archive", false))
            val kept = helper.saveAutomationRule(AutomationRule(0, "Kept", "mkv", "", "/Archive", false))
            helper.recordAutomationRuleItemResult(doomed, 10L, "/a.mkv", "done")
            helper.recordAutomationRuleItemResult(doomed, 10L, "/b.mkv", "failed", "boom")
            helper.recordAutomationRuleItemResult(kept, 10L, "/c.mkv", "done")

            helper.removeAutomationRule(doomed)

            assertEquals(listOf(kept), helper.automationRules().map { it.id })
            assertEquals(listOf("/c.mkv"), helper.automationRuleItemResults(10L).map { it.itemPath })
        } finally {
            helper.close()
        }
    }

    @Test
    fun removingUnknownAutomationRuleLeavesEverythingUntouched() {
        val helper = ScanDatabase(context)
        try {
            val kept = helper.saveAutomationRule(AutomationRule(0, "Kept", "mkv", "", "/Archive", false))
            helper.recordAutomationRuleItemResult(kept, 7L, "/c.mkv", "done")

            helper.removeAutomationRule(kept + 999L)

            assertEquals(listOf(kept), helper.automationRules().map { it.id })
            assertEquals(1, helper.automationRuleItemResults(7L).size)
        } finally {
            helper.close()
        }
    }

    @Test
    fun ruleItemResultsArePrunedToTheNewestTwoHundredOperations() {
        val helper = ScanDatabase(context)
        try {
            val rule = helper.saveAutomationRule(AutomationRule(0, "R", "mkv", "", "/Archive", false))
            for (operation in 1L..205L) {
                helper.recordAutomationRuleItemResult(rule, operation, "/f$operation.mkv", "done")
            }

            // The five oldest operations fall out; the newest 200 stay whole.
            for (operation in 1L..5L) {
                assertEquals(0, helper.automationRuleItemResults(operation).size)
            }
            assertEquals(1, helper.automationRuleItemResults(6L).size)
            assertEquals(1, helper.automationRuleItemResults(205L).size)
            assertEquals(1, helper.automationRules().size)
        } finally {
            helper.close()
        }
    }

    @Test
    fun recordingManyItemsForOneOperationKeepsEveryItem() {
        val helper = ScanDatabase(context)
        try {
            val rule = helper.saveAutomationRule(AutomationRule(0, "R", "mkv", "", "/Archive", false))
            repeat(50) { index ->
                helper.recordAutomationRuleItemResult(rule, 42L, "/f$index.mkv", "done")
            }
            // Re-recording an item updates it in place instead of duplicating.
            helper.recordAutomationRuleItemResult(rule, 42L, "/f0.mkv", "failed", "boom")

            val results = helper.automationRuleItemResults(42L)
            assertEquals(50, results.size)
            assertEquals("failed", results.first { it.itemPath == "/f0.mkv" }.status)
        } finally {
            helper.close()
        }
    }

    private fun tableExists(db: SQLiteDatabase, name: String): Boolean =
        db.rawQuery(
            "SELECT 1 FROM sqlite_master WHERE type='table' AND name=?",
            arrayOf(name)
        ).use { it.moveToFirst() }

    private fun tableColumns(db: SQLiteDatabase, table: String): Set<String> {
        val columns = linkedSetOf<String>()
        db.rawQuery("PRAGMA table_info($table)", null).use { cursor ->
            while (cursor.moveToNext()) columns += cursor.getString(1)
        }
        return columns
    }
}
