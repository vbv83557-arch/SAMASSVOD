package com.samavod.vod

import android.content.Context
import org.json.JSONArray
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
 * Item 79: `remote_inventory.added_at` — migration keeps pre-column
 * rows unknown (0), the first sighting stamps, later scans preserve
 * the original stamp, a future stamp clamps to now, and the
 * recently-added order puts unknowns last with a deterministic
 * name/path/account tie-break.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RemoteInventoryAddedAtTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    private fun db(): ScanDatabase = ScanDatabase(context).also { database = it }

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    private fun item(name: String, path: String) =
        FileItem(name, path, false, 10L, "2026-01-01")

    private fun storedAddedAt(db: ScanDatabase, account: String, path: String): Long =
        db.readableDatabase.rawQuery(
            "SELECT added_at FROM remote_inventory WHERE account_url=? AND path=?",
            arrayOf(account, path)
        ).use { cursor ->
            assertTrue("row $account $path must exist", cursor.moveToFirst())
            cursor.getLong(0)
        }

    private fun seedAddedAt(db: ScanDatabase, account: String, path: String, addedAt: Long) {
        db.writableDatabase.execSQL(
            "UPDATE remote_inventory SET added_at=? WHERE account_url=? AND path=?",
            arrayOf(addedAt, account, path)
        )
    }

    @Test
    fun policyStampsPreservesClampsAndSorts() {
        val now = 1_700_000_000_000L
        // First sighting stamps now; a known stamp is preserved.
        assertEquals(now, RemoteInventoryAddedAtPolicy.stamp(null, now))
        assertEquals(now, RemoteInventoryAddedAtPolicy.stamp(0L, now))
        assertEquals(now - 5_000L, RemoteInventoryAddedAtPolicy.stamp(now - 5_000L, now))
        // A future stamp clamps to now instead of pinning the row.
        assertEquals(now, RemoteInventoryAddedAtPolicy.stamp(now + 999_999L, now))
        assertEquals(0L, RemoteInventoryAddedAtPolicy.sane(-7L, now))
        // Restore merge keeps the earliest known stamp.
        assertEquals(now - 9_000L, RemoteInventoryAddedAtPolicy.resolve(now - 9_000L, now - 1_000L, now))
        assertEquals(now - 9_000L, RemoteInventoryAddedAtPolicy.resolve(0L, now - 9_000L, now))
        assertEquals(now, RemoteInventoryAddedAtPolicy.resolve(0L, 0L, now))

        val rows = listOf(
            RemoteInventoryAddedAtPolicy.Row("https://b.example", "same.mkv", "/same.mkv", now - 1_000L),
            RemoteInventoryAddedAtPolicy.Row("https://a.example", "same.mkv", "/same.mkv", now - 1_000L),
            RemoteInventoryAddedAtPolicy.Row("https://a.example", "newest.mkv", "/newest.mkv", now + 999_999L),
            RemoteInventoryAddedAtPolicy.Row("https://a.example", "alpha.mkv", "/z/alpha.mkv", now - 1_000L),
            RemoteInventoryAddedAtPolicy.Row("https://a.example", "alpha.mkv", "/a/alpha.mkv", now - 1_000L),
            RemoteInventoryAddedAtPolicy.Row("https://a.example", "unknown.mkv", "/unknown.mkv", 0L),
            RemoteInventoryAddedAtPolicy.Row("https://a.example", "broken.mkv", "/broken.mkv", -3L)
        )
        val sorted = RemoteInventoryAddedAtPolicy.sortedRecentlyAdded(rows, now)
        assertEquals(
            listOf(
                "/newest.mkv",      // future clamped to now, still newest
                "/a/alpha.mkv",     // tie: name, then path
                "/z/alpha.mkv",
                "/same.mkv",        // tie: name, path, then account
                "/same.mkv",
                "/broken.mkv",      // unknown (negative) after every stamp
                "/unknown.mkv"
            ),
            sorted.map { it.path }
        )
        assertEquals("https://a.example", sorted[3].account)
        assertEquals("https://b.example", sorted[4].account)
        assertEquals(now, sorted[0].addedAt)
        assertEquals(0L, sorted[5].addedAt)
        assertEquals(0L, sorted[6].addedAt)
    }

    @Test
    fun upgradesVersion25KeepingInventoryRowsUnknown() {
        val legacy = context.openOrCreateDatabase("samavod.db", Context.MODE_PRIVATE, null)
        legacy.execSQL(
            "CREATE TABLE remote_inventory(account_url TEXT NOT NULL, path TEXT NOT NULL, " +
                "name TEXT, is_dir INTEGER, size INTEGER, modified TEXT, mime TEXT, " +
                "hash TEXT, scanned INTEGER, thumb TEXT, PRIMARY KEY(account_url,path))"
        )
        legacy.execSQL(
            "INSERT INTO remote_inventory(account_url,path,name,is_dir,size,modified,mime,hash,scanned) " +
                "VALUES('https://a.example','/Movies/film.mkv','film.mkv',0,123,'2026-01-01','video/mp4','h1',111)"
        )
        legacy.execSQL(
            "INSERT INTO remote_inventory(account_url,path,name,is_dir,size,modified,mime,hash,scanned) " +
                "VALUES('https://a.example','/Movies','Movies',1,0,'2026-01-01',NULL,NULL,111)"
        )
        // Support tables a real version-25 database already has; the
        // scan commit below writes through both.
        legacy.execSQL(
            "CREATE TABLE scan_stage(account_url TEXT NOT NULL,path TEXT NOT NULL,name TEXT," +
                "is_dir INTEGER,size INTEGER,modified TEXT,mime TEXT,hash TEXT,scanned INTEGER," +
                "thumb TEXT,PRIMARY KEY(account_url,path))"
        )
        legacy.execSQL(
            "CREATE TABLE inventory_fingerprints(account_url TEXT NOT NULL,path TEXT NOT NULL," +
                "fingerprint TEXT NOT NULL,algorithm TEXT NOT NULL,created INTEGER NOT NULL," +
                "PRIMARY KEY(account_url,path))"
        )
        legacy.version = 25
        legacy.close()

        val helper = db()
        assertEquals(26, helper.writableDatabase.version)
        // Representative rows survive untouched; the stamp is unknown,
        // not an invented migration time.
        assertEquals(2, helper.remoteInventory("https://a.example").size)
        assertEquals(0L, storedAddedAt(helper, "https://a.example", "/Movies/film.mkv"))
        assertEquals(0L, storedAddedAt(helper, "https://a.example", "/Movies"))

        // The first scan that sees them stamps them from then on, and
        // a later scan does not refresh that stamp.
        helper.commitRemoteScan(
            "https://a.example",
            listOf(item("film.mkv", "/Movies/film.mkv")),
            replace = false
        )
        val stamped = storedAddedAt(helper, "https://a.example", "/Movies/film.mkv")
        assertTrue(stamped > 0L)
        seedAddedAt(helper, "https://a.example", "/Movies/film.mkv", 1_600_000_000_000L)
        helper.commitRemoteScan(
            "https://a.example",
            listOf(item("film.mkv", "/Movies/film.mkv")),
            replace = true
        )
        assertEquals(1_600_000_000_000L, storedAddedAt(helper, "https://a.example", "/Movies/film.mkv"))
    }

    @Test
    fun firstInsertStampsAndUpdatesPreserveAcrossWritePaths() {
        val db = db()
        val account = "https://a.example"
        db.saveRemoteInventory(account, listOf(item("a.mkv", "/a.mkv")))
        val first = storedAddedAt(db, account, "/a.mkv")
        assertTrue(first > 0L)

        seedAddedAt(db, account, "/a.mkv", 1_600_000_000_000L)
        db.saveRemoteInventory(account, listOf(item("a.mkv", "/a.mkv")))
        assertEquals(1_600_000_000_000L, storedAddedAt(db, account, "/a.mkv"))

        // Full replace clears the table first, yet the known stamp of
        // a surviving entry is preserved and a new entry is stamped.
        db.replaceRemoteInventory(account, listOf(item("a.mkv", "/a.mkv"), item("b.mkv", "/b.mkv")))
        assertEquals(1_600_000_000_000L, storedAddedAt(db, account, "/a.mkv"))
        assertTrue(storedAddedAt(db, account, "/b.mkv") > 0L)

        // Path scan prunes under its root first, same preservation.
        seedAddedAt(db, account, "/b.mkv", 1_610_000_000_000L)
        db.commitRemotePathScan(account, "/", listOf(item("b.mkv", "/b.mkv")), emptyMap())
        assertEquals(1_610_000_000_000L, storedAddedAt(db, account, "/b.mkv"))
    }

    @Test
    fun futureStoredStampClampsOnWriteAndRead() {
        val db = db()
        val account = "https://a.example"
        db.saveRemoteInventory(account, listOf(item("a.mkv", "/a.mkv")))
        seedAddedAt(db, account, "/a.mkv", System.currentTimeMillis() + 86_400_000_000L)
        // Read clamps instead of reporting the far future.
        val read = db.remoteInventoryAddedAtIndex()["$account\n/a.mkv"] ?: -1L
        assertTrue(read in 1..System.currentTimeMillis())
        // The next write stores the clamped value, not the future.
        db.commitRemoteScan(account, listOf(item("a.mkv", "/a.mkv")), replace = false)
        val stored = storedAddedAt(db, account, "/a.mkv")
        assertTrue(stored in 1..System.currentTimeMillis())
    }

    @Test
    fun recentlyAddedReadsUnknownLastWithDeterministicTies() {
        val db = db()
        db.saveRemoteInventory(
            "https://b.example",
            listOf(item("same.mkv", "/same.mkv"))
        )
        db.saveRemoteInventory(
            "https://a.example",
            listOf(
                item("old.mkv", "/old.mkv"),
                item("same.mkv", "/same.mkv"),
                item("unknown.mkv", "/unknown.mkv")
            )
        )
        seedAddedAt(db, "https://a.example", "/old.mkv", 1_600_000_000_000L)
        seedAddedAt(db, "https://a.example", "/same.mkv", 1_650_000_000_000L)
        seedAddedAt(db, "https://b.example", "/same.mkv", 1_650_000_000_000L)
        seedAddedAt(db, "https://a.example", "/unknown.mkv", 0L)

        val all = db.remoteInventoryRecentlyAdded()
        assertEquals(
            listOf("/same.mkv", "/same.mkv", "/old.mkv", "/unknown.mkv"),
            all.map { it.path }
        )
        assertEquals("https://a.example", all[0].account)
        assertEquals("https://b.example", all[1].account)
        assertEquals(0L, all[3].addedAt)

        val onlyA = db.remoteInventoryRecentlyAdded("https://a.example")
        assertEquals(listOf("/same.mkv", "/old.mkv", "/unknown.mkv"), onlyA.map { it.path })
    }

    @Test
    fun restoreKeepsEarliestKnownStampAndExportCarriesIt() {
        val db = db()
        val account = "https://a.example"
        db.saveRemoteInventory(account, listOf(item("a.mkv", "/a.mkv")))
        seedAddedAt(db, account, "/a.mkv", 1_620_000_000_000L)

        val backup = JSONObject().put(
            "remoteInventories",
            JSONArray().put(
                JSONObject()
                    .put("accountUrl", account)
                    .put(
                        "files",
                        JSONArray()
                            .put(
                                JSONObject()
                                    .put("name", "a.mkv").put("path", "/a.mkv")
                                    .put("directory", false).put("size", 10L)
                                    .put("modified", "2026-01-01").put("hash", "")
                                    .put("addedAt", 1_610_000_000_000L)
                            )
                            .put(
                                JSONObject()
                                    .put("name", "b.mkv").put("path", "/b.mkv")
                                    .put("directory", false).put("size", 10L)
                                    .put("modified", "2026-01-01").put("hash", "")
                            )
                    )
            )
        )
        db.restoreSnapshot(backup, setOf("cloud"))
        // Earliest known stamp wins over the stored one.
        assertEquals(1_610_000_000_000L, storedAddedAt(db, account, "/a.mkv"))
        // A restored entry with no known stamp is stamped on arrival.
        assertTrue(storedAddedAt(db, account, "/b.mkv") > 0L)

        val files = db.exportSnapshot()
            .getJSONArray("remoteInventories").getJSONObject(0)
            .getJSONArray("files")
        val exported = (0 until files.length()).associate {
            files.getJSONObject(it).getString("path") to files.getJSONObject(it).optLong("addedAt", -1L)
        }
        assertEquals(1_610_000_000_000L, exported["/a.mkv"])
        assertTrue((exported["/b.mkv"] ?: 0L) > 0L)
    }

    @Test
    fun replacingRestoreFromOldBackupKeepsStoredStamp() {
        val db = db()
        val account = "https://a.example"
        db.saveRemoteInventory(
            account,
            listOf(item("a.mkv", "/a.mkv"), item("gone.mkv", "/gone.mkv"))
        )
        seedAddedAt(db, account, "/a.mkv", 1_620_000_000_000L)

        // Old backup: no addedAt anywhere. The replacing restore
        // deletes remote_inventory first, so without capturing the
        // stored stamp before that delete, /a.mkv would be stamped
        // with arrival time instead of keeping its stored stamp.
        val oldBackup = JSONObject().put(
            "remoteInventories",
            JSONArray().put(
                JSONObject()
                    .put("accountUrl", account)
                    .put(
                        "files",
                        JSONArray()
                            .put(
                                JSONObject()
                                    .put("name", "a.mkv").put("path", "/a.mkv")
                                    .put("directory", false).put("size", 10L)
                                    .put("modified", "2026-01-01").put("hash", "")
                            )
                            .put(
                                JSONObject()
                                    .put("name", "b.mkv").put("path", "/b.mkv")
                                    .put("directory", false).put("size", 10L)
                                    .put("modified", "2026-01-01").put("hash", "")
                            )
                    )
            )
        )
        db.restoreSnapshotReplacing(oldBackup, setOf("cloud"))
        assertEquals(1_620_000_000_000L, storedAddedAt(db, account, "/a.mkv"))
        // A genuinely new entry is stamped on arrival, and rows the
        // replacing restore dropped stay dropped.
        assertTrue(storedAddedAt(db, account, "/b.mkv") > 0L)
        assertEquals(
            listOf("/a.mkv", "/b.mkv"),
            db.remoteInventory(account).map { it.path }.sorted()
        )
    }
}
