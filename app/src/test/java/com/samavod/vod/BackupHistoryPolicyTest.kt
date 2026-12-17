package com.samavod.vod

import android.content.ContentValues
import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupHistoryPolicyTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun knownStatusSpellingHealsAndUnknownStaysHonest() {
        assertEquals(
            "PreRestore",
            BackupHistoryPolicy.canonicalStatus(" prerestore ")
        )
        assertEquals(
            "Encrypted Manual",
            BackupHistoryPolicy.canonicalStatus("encrypted   manual")
        )
        val unknown = BackupHistoryPolicy.canonical(
            "id", 5L, 1L, "", "", " Weird|State ", now = 10L
        )
        assertEquals("Weird/State", unknown.status)
        assertFalse(unknown.isSuccessful)
        assertFalse(
            BackupHistoryPolicy.canonical(
                "id", 5L, 1L, "", "", " prerestore ", now = 10L
            ).isSuccessful
        )
        assertTrue(
            BackupHistoryPolicy.canonical(
                "id", 5L, 1L, "", "", " scheduled ", now = 10L
            ).isSuccessful
        )
    }

    @Test
    fun fieldsClampAndPipeCannotShiftColumns() {
        val entry = BackupHistoryPolicy.canonical(
            " id|1 ", 999_999L, -5L, " ABCDEF ",
            "/tmp/a|b.json?sign=secret", "Manual", now = 10L
        )
        assertEquals("id/1", entry.id)
        assertEquals(10L, entry.created)
        assertEquals(0L, entry.size)
        assertEquals("abcdef", entry.sha256)
        assertFalse(entry.destination.contains("secret"))
        assertEquals(6, entry.toPipeString().split("|").size)
        assertEquals(
            "",
            BackupHistoryPolicy.canonical(
                " null ", 1L, 1L, "", "", "Manual", now = 10L
            ).id
        )
    }

    @Test
    fun storedRowsHealAndOnlyKnownSuccessCountsAsLatest() {
        val db = ScanDatabase(context)
        database = db
        fun raw(id: String, created: Long, status: String) {
            db.writableDatabase.insert(
                "backup_history", null, ContentValues().apply {
                    put("backup_id", id)
                    put("created", created)
                    put("size", -3L)
                    put("sha256", "ABCD")
                    put("destination", "/tmp/a|b.json")
                    put("status", status)
                }
            )
        }
        val now = System.currentTimeMillis()
        raw("old", now - 10_000L, " manual ")
        raw("safety", now - 5_000L, " prerestore ")
        raw("future", now + 86_400_000L, "Mystery")
        // The future unknown row clamps to now for display order but
        // never counts as a successful backup; the padded PreRestore
        // does not either, so latest is the padded Manual row.
        assertEquals(now - 10_000L, db.latestBackupTime())
        val fields = db.lastBackup().orEmpty().split("|")
        assertEquals(6, fields.size)
        assertEquals("future", fields[0])
        assertEquals("Mystery", fields[5])
        assertEquals("0", fields[2])
        assertEquals(
            listOf("Mystery", "PreRestore", "Manual"),
            db.backupHistoryList(8).map { it.split("|")[5] }
        )
    }

    @Test
    fun blankIdMintsIdentityAtWriteOnly() {
        val db = ScanDatabase(context)
        database = db
        db.recordBackup(
            "  ", System.currentTimeMillis(), 12L, "AB12",
            "/tmp/x.json", " scheduled "
        )
        val fields = db.lastBackup().orEmpty().split("|")
        assertTrue(fields[0].isNotBlank())
        assertEquals("Scheduled", fields[5])
        assertEquals("ab12", fields[3])
    }
}
