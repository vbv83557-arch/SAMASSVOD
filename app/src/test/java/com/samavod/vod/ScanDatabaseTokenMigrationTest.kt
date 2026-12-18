package com.samavod.vod

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ScanDatabaseTokenMigrationTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        context.deleteDatabase("samavod.db")
    }

    private fun storedToken(db: ScanDatabase, url: String): String? =
        db.readableDatabase.rawQuery(
            "SELECT token FROM sources WHERE url=?",
            arrayOf(url)
        ).use { if (it.moveToFirst()) it.getString(0) else null }

    @Test
    fun upgradeFrom21ZeroesLegacySourceTokens() {
        val url = "https://example.com"
        val first = ScanDatabase(context)
        first.saveSource(url, "")
        first.writableDatabase.execSQL(
            "UPDATE sources SET token='legacy-plaintext' WHERE url=?",
            arrayOf(url)
        )
        first.writableDatabase.execSQL("PRAGMA user_version=21")
        first.close()

        val upgraded = ScanDatabase(context)
        assertEquals("", storedToken(upgraded, url))
        assertEquals(26, upgraded.readableDatabase.version)
        upgraded.close()
    }

    @Test
    fun saveSourceNeverPersistsTokenArgument() {
        val db = ScanDatabase(context)
        db.saveSource("https://example.com", "must-not-persist")
        assertEquals("", storedToken(db, "https://example.com"))
        assertEquals(listOf("https://example.com" to ""), db.sources())
        db.close()
    }

    @Test
    fun restoreSnapshotAndRollbackDoNotCarryToken() {
        val url = "https://example.com"
        val db = ScanDatabase(context)
        db.saveSource(url, "")
        db.writableDatabase.execSQL(
            "UPDATE sources SET token='legacy-plaintext' WHERE url=?",
            arrayOf(url)
        )
        val snapshot = db.accountRestoreSnapshot()
        assertEquals("", snapshot.single().token)
        db.rollbackRestoredAccounts(snapshot, emptySet())
        assertEquals("", storedToken(db, url))
        db.close()
    }
}
