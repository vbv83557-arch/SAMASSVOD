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
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupManagerIncrementalTest {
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
    fun incrementalBackupRestoresLocalCloudAndFavoriteChangesFromFullBaseline() {
        val db = ScanDatabase(context)
        database = db
        val account = "https://list.example"

        db.put("old-local.mp4", "content://media/old", 100L, "video/mp4", 1L, "old")
        db.put("keep-local.mp4", "content://media/keep", 200L, "video/mp4", 2L, "keep")
        db.saveSource(account, "")
        db.setAccount(account, "Primary", "FULL", false)
        db.replaceRemoteInventory(
            account,
            listOf(
                FileItem("old-cloud.mp4", "/old-cloud.mp4", false, 300L, "2026-12-01", hash = "old"),
                FileItem("keep-cloud.mp4", "/keep-cloud.mp4", false, 400L, "2026-12-02", hash = "keep"),
            ),
        )
        db.favorite(account, "/Old", "Old", "folder")

        val manager = BackupManager(db, context)
        val full = manager.export()
        manager.rememberFullBaseline(full)

        db.remove("content://media/old")
        db.put("new-local.mp4", "content://media/new", 500L, "video/mp4", 3L, "new")
        db.replaceRemoteInventory(
            account,
            listOf(
                FileItem("keep-cloud.mp4", "/keep-cloud.mp4", false, 400L, "2026-12-02", hash = "keep"),
                FileItem("new-cloud.mp4", "/new-cloud.mp4", false, 600L, "2026-12-03", hash = "new"),
            ),
        )
        db.removeFavorite(account, "/Old")
        db.favorite(account, "/New", "New", "folder")

        val incremental = manager.exportIncremental(since = 0L)
        val preview = manager.preview(incremental)
        assertTrue(preview.incremental)
        assertEquals(true, preview.checksumValid)

        // Restore the matching full snapshot first, then apply its incremental delta.
        manager.restore(full)
        val restored = manager.restore(incremental)

        assertTrue(restored.incremental)
        assertEquals(
            setOf("content://media/keep", "content://media/new"),
            db.items().map { it.uri }.toSet(),
        )
        assertEquals(
            setOf("/keep-cloud.mp4", "/new-cloud.mp4"),
            db.remoteInventory(account).map { it.path }.toSet(),
        )
        assertEquals(listOf("/New"), db.favoriteEntries().map { it.path })
    }

    @Test
    fun incrementalRestoreRejectsWhenCurrentLibraryDoesNotMatchItsBaseline() {
        val db = ScanDatabase(context)
        database = db
        db.put("base.mp4", "content://media/base", 100L, "video/mp4", 1L, "base")

        val manager = BackupManager(db, context)
        manager.rememberFullBaseline(manager.export())
        db.put("delta.mp4", "content://media/delta", 200L, "video/mp4", 2L, "delta")
        val incremental = manager.exportIncremental(since = 0L)

        db.put("unexpected.mp4", "content://media/unexpected", 300L, "video/mp4", 3L, "unexpected")
        val before = db.items().map { it.uri }.toSet()

        assertThrows(IllegalArgumentException::class.java) {
            manager.restore(incremental)
        }
        assertEquals(before, db.items().map { it.uri }.toSet())
    }

    @Test
    fun incrementalRestoreRejectsTamperedPayloadBeforeChangingLibrary() {
        val db = ScanDatabase(context)
        database = db
        db.put("base.mp4", "content://media/base", 100L, "video/mp4", 1L, "base")

        val manager = BackupManager(db, context)
        manager.rememberFullBaseline(manager.export())
        val incremental = JSONObject(manager.exportIncremental(since = 0L))
        incremental.getJSONObject("delta").put("localUpserts", org.json.JSONArray().put(
            JSONObject().put("name", "tampered.mp4").put("uri", "content://media/tampered")
                .put("size", 999L).put("mime", "video/mp4").put("modified", 9L).put("hash", "tampered")
        ))
        val before = db.items().map { it.uri }.toSet()

        assertThrows(IllegalArgumentException::class.java) {
            manager.restore(incremental.toString(2))
        }
        assertEquals(before, db.items().map { it.uri }.toSet())
    }

    @Test
    fun incrementalRestoreRejectsAChangedBaseBackupId() {
        val db = ScanDatabase(context)
        database = db
        db.put("base.mp4", "content://media/base", 100L, "video/mp4", 1L, "base")

        val manager = BackupManager(db, context)
        manager.rememberFullBaseline(manager.export())
        val incremental = JSONObject(manager.exportIncremental(since = 0L))
        incremental.put("baseBackupId", "not-the-current-base")
        incremental.remove("sha256")
        incremental.put("sha256", sha256(incremental.toString(2)))

        assertThrows(IllegalArgumentException::class.java) {
            manager.restore(incremental.toString(2))
        }
        assertEquals(listOf("content://media/base"), db.items().map { it.uri })
    }

    @Test
    fun incrementalRestoreRollsBackLocalAndCloudChangesWhenRemoteWriteFails() {
        val db = ScanDatabase(context)
        database = db
        val account = "https://list.example"
        db.put("base.mp4", "content://media/base", 100L, "video/mp4", 1L, "base")
        db.saveSource(account, "")
        db.setAccount(account, "Primary", "FULL", false)
        db.replaceRemoteInventory(
            account,
            listOf(FileItem("base-cloud.mp4", "/base-cloud.mp4", false, 200L, "2026-12-01", hash = "base")),
        )

        val manager = BackupManager(db, context)
        val full = manager.export()
        manager.rememberFullBaseline(full)

        db.remove("content://media/base")
        db.put("delta.mp4", "content://media/delta", 300L, "video/mp4", 2L, "delta")
        db.replaceRemoteInventory(
            account,
            listOf(
                FileItem("base-cloud.mp4", "/base-cloud.mp4", false, 200L, "2026-12-01", hash = "base"),
                FileItem("force-failure.mp4", "/force-failure", false, 400L, "2026-12-02", hash = "failure"),
            ),
        )
        val incremental = manager.exportIncremental(since = 0L)

        // Return to the exact baseline state before applying the delta.
        manager.restore(full)
        db.writableDatabase.execSQL(
            """
            CREATE TRIGGER fail_incremental_remote_insert
            BEFORE INSERT ON remote_inventory
            WHEN NEW.path = '/force-failure'
            BEGIN
                SELECT RAISE(ABORT, 'injected incremental restore failure');
            END
            """.trimIndent(),
        )

        assertThrows(IllegalStateException::class.java) {
            manager.restore(incremental)
        }

        db.writableDatabase.execSQL("DROP TRIGGER fail_incremental_remote_insert")
        assertEquals(listOf("content://media/base"), db.items().map { it.uri })
        assertEquals(listOf("/base-cloud.mp4"), db.remoteInventory(account).map { it.path })

        val stillBasedOnOriginalFull = manager.exportIncremental(since = 0L)
        assertTrue(manager.preview(stillBasedOnOriginalFull).incremental)
    }

    @Test
    fun twinSpelledBaselineIsSameLibraryWithEmptyDelta() {
        val db = ScanDatabase(context)
        database = db
        val account = "https://list.example"
        db.put("base.mp4", "content://media/base", 100L, "video/mp4", 1L, "base")
        db.saveSource(account, "")
        db.setAccount(account, "Primary", "FULL", false)
        db.replaceRemoteInventory(
            account,
            listOf(FileItem("base-cloud.mp4", "/base-cloud.mp4", false, 200L, "2026-12-01", hash = "base")),
        )

        val manager = BackupManager(db, context)
        // The same library as an older build spelled it: padded local
        // uri, twin account spelling, doubled/trailing remote slashes.
        val baseline = JSONObject(manager.export())
        baseline.getJSONArray("localFiles").getJSONObject(0)
            .put("uri", " content://media/base ")
        val remoteGroup = baseline.getJSONArray("remoteInventories").getJSONObject(0)
        remoteGroup.put("accountUrl", "HTTPS://LIST.EXAMPLE:443/")
        remoteGroup.getJSONArray("files").getJSONObject(0)
            .put("path", "//base-cloud.mp4/")
        baseline.remove("sha256")
        baseline.put("sha256", sha256(baseline.toString(2)))
        manager.rememberFullBaseline(baseline.toString(2))

        val incremental = JSONObject(manager.exportIncremental(since = 0L))
        val counts = incremental.getJSONObject("recordCounts")
        assertEquals(0, counts.getInt("localUpserts"))
        assertEquals(0, counts.getInt("localDeletes"))
        assertEquals(0, counts.getInt("remoteUpserts"))
        assertEquals(0, counts.getInt("remoteDeletes"))

        // And the empty delta restores onto this library instead of
        // being rejected as a different baseline.
        val restored = manager.restore(incremental.toString(2))
        assertTrue(restored.incremental)
        assertEquals(listOf("content://media/base"), db.items().map { it.uri })
        assertEquals(listOf("/base-cloud.mp4"), db.remoteInventory(account).map { it.path })
    }

    @Test
    fun twinSpelledMetadataBaselineIsSameLibrary() {
        val db = ScanDatabase(context)
        database = db
        val account = "https://list.example"
        db.put("base.mp4", "content://media/base", 100L, "video/mp4", 1L, "base")
        db.saveSource(account, "")
        db.setAccount(account, "Primary", "FULL", false)
        db.favorite(account, "/Movies/Series", "Series", "folder")
        db.addRecent(account, "/Movies/Series")
        db.saveAutomationRule(
            AutomationRule(
                0, "Rule", "mkv", "", "/Movies", false,
                pathPrefix = "/Movies/Series", accountUrl = account,
            ),
        )
        context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE)
            .edit().putBoolean("dark", true).putString("language", "ar").commit()

        val manager = BackupManager(db, context)
        // The same library as an older build spelled its metadata:
        // twin account URL everywhere, doubled/trailing path slashes,
        // and appSettings keys in the other order.
        val baseline = JSONObject(manager.export())
        val twin = "HTTPS://LIST.EXAMPLE:443/"
        baseline.getJSONArray("accounts").getJSONObject(0).put("url", twin)
        baseline.getJSONArray("favorites").getJSONObject(0)
            .put("account", twin).put("path", "//Movies//Series/")
        baseline.getJSONArray("recent").getJSONObject(0)
            .put("account", twin).put("path", "//Movies//Series/")
        baseline.getJSONArray("automationRules").getJSONObject(0)
            .put("accountUrl", twin).put("target", "//Movies/")
            .put("pathPrefix", "//Movies//Series/")
        val settings = baseline.getJSONObject("appSettings")
        baseline.put(
            "appSettings",
            JSONObject()
                .put("language", settings.optString("language"))
                .put("dark", settings.optBoolean("dark")),
        )
        baseline.remove("sha256")
        baseline.put("sha256", sha256(baseline.toString(2)))
        manager.rememberFullBaseline(baseline.toString(2))

        val incremental = manager.exportIncremental(since = 0L)

        // A real metadata difference is still a different library:
        // only identity spellings and key order are normalised.
        val different = JSONObject(baseline.toString(2))
        different.getJSONArray("favorites").getJSONObject(0).put("label", "Other")
        different.remove("sha256")
        different.put("sha256", sha256(different.toString(2)))
        manager.rememberFullBaseline(different.toString(2))
        assertThrows(IllegalArgumentException::class.java) {
            manager.restore(incremental)
        }

        manager.rememberFullBaseline(baseline.toString(2))
        val restored = manager.restore(incremental)
        assertTrue(restored.incremental)
        assertEquals(listOf("/Movies/Series"), db.favoriteEntries().map { it.path })
    }

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
