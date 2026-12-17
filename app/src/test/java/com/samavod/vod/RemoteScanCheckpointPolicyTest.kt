package com.samavod.vod

import android.content.ContentValues
import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RemoteScanCheckpointPolicyTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun sameRunAnotherSpellingResumesDifferentRunStillThrows() {
        val db = ScanDatabase(context); database = db
        val runId = db.beginScan("https://scan.example", "FULL")
        // Checkpoint stored by an older build in raw spellings.
        db.writableDatabase.insert("remote_scan_checkpoint", null, ContentValues().apply {
            put("run_id", runId); put("account_url", " https://scan.example/ ")
            put("mode", " full "); put("root", "//Movies//"); put("created", 1L)
        })
        db.writableDatabase.insert("remote_scan_pending", null, ContentValues().apply {
            put("run_id", runId); put("path", "//Movies//")
        })
        // Resume with the canonical spelling: same run, no throw.
        db.beginRemoteScanCheckpoint(runId, "https://scan.example", "FULL", "/Movies")
        assertEquals("/Movies", db.nextRemoteScanFolder(runId))
        val resumable = db.resumableScan()
        assertEquals("/Movies", resumable?.root)
        assertEquals("/Movies", resumable?.activePath)
        assertThrows(IllegalStateException::class.java) {
            db.beginRemoteScanCheckpoint(runId, "https://other.example", "FULL", "/Movies")
        }
        assertThrows(IllegalStateException::class.java) {
            db.beginRemoteScanCheckpoint(runId, "https://scan.example", "TEMP", "/Movies")
        }
    }

    @Test
    fun recordClearsPendingTwinsAndQueuesChildrenOnce() {
        val db = ScanDatabase(context); database = db
        val runId = db.beginScan("https://scan.example", "FULL")
        db.beginRemoteScanCheckpoint(runId, " https://scan.example/ ", " full ", " //Movies// ")
        assertEquals("/Movies", db.nextRemoteScanFolder(runId))
        // A pending twin and an already-visited child in other spellings.
        db.writableDatabase.insert("remote_scan_pending", null, ContentValues().apply {
            put("run_id", runId); put("path", "Movies/")
        })
        db.writableDatabase.insert("remote_scan_visited", null, ContentValues().apply {
            put("run_id", runId); put("path", "//Movies//Done")
        })
        db.recordRemoteScanFolder(
            runId, "//Movies//",
            listOf(FileItem("a.mkv", "/Movies/a.mkv", false, 1L, "")),
            listOf("/Movies/Child", "//Movies//Child/", "/Movies/Done", "/Movies", "  "),
            " fp-movies ",
            mapOf("//Movies//Child" to " fp-child ", "/Movies/Blank" to "  ")
        )
        assertEquals("/Movies/Child", db.nextRemoteScanFolder(runId))
        db.recordRemoteScanFolder(
            runId, "/Movies/Child", emptyList(), emptyList(), "fp-child", emptyMap()
        )
        assertNull(db.nextRemoteScanFolder(runId))
        assertEquals(
            mapOf("/Movies" to "fp-movies", "/Movies/Child" to "fp-child"),
            db.remoteScanCheckpointFingerprints(runId)
        )
    }

    @Test
    fun checkpointItemsAndCountCollapsePathTwins() {
        val db = ScanDatabase(context); database = db
        fun rawItem(path: String, name: String?, size: Long, hash: String?) {
            db.writableDatabase.insert("remote_scan_items", null, ContentValues().apply {
                put("run_id", 9L); put("path", path); put("name", name)
                put("is_dir", 0); put("size", size); put("modified", " 2026 ")
                put("hash", hash)
                put("thumb", "https://cdn.example/a.jpg?sign=secret")
            })
        }
        rawItem("//Movies//a.mkv", "", -4L, " ")
        rawItem("/Movies/a.mkv", "a.mkv", 7L, " abc ")
        rawItem("Movies/b.mkv", "b.mkv", 3L, null)
        assertEquals(2, db.remoteScanCheckpointCount(9L))
        val items = db.remoteScanCheckpointItems(9L)
        assertEquals(listOf("/Movies/a.mkv", "/Movies/b.mkv"), items.map { it.path })
        assertEquals(7L, items[0].size)
        assertEquals("abc", items[0].hash)
        assertNull(items[0].thumbnail)
    }

    @Test
    fun storedFingerprintSpellingsCollapseAndBlankIsDropped() {
        val db = ScanDatabase(context); database = db
        fun rawFingerprint(key: String, value: String) {
            db.writableDatabase.insert("remote_scan_fingerprints", null, ContentValues().apply {
                put("run_id", 9L); put("path", key); put("fingerprint", value)
            })
        }
        rawFingerprint("folder://Movies//", " fp-old ")
        rawFingerprint("folder:/Movies", "fp-new")
        rawFingerprint("folder:/Blank", "  ")
        rawFingerprint("folder:", "fp-rootless")
        assertEquals(
            mapOf("/Movies" to "fp-new"),
            db.remoteScanCheckpointFingerprints(9L)
        )
        assertEquals("", RemoteScanCheckpointPolicy.canonicalFingerprintFolder("folder:"))
        assertNull(RemoteScanCheckpointPolicy.canonicalPendingPath("  "))
    }
}
