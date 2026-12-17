package com.samavod.vod

import android.content.Context
import org.json.JSONObject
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
class BackupPrivacyExportPolicyTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private var database: ScanDatabase? = null

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
        context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun inclusionFollowsEachToggleIndependently() {
        assertEquals(
            BackupPrivacyExportPolicy.Inclusion(recent = true, activity = true),
            BackupPrivacyExportPolicy.decide(recentHistoryEnabled = true, diagnosticLoggingEnabled = true)
        )
        assertEquals(
            BackupPrivacyExportPolicy.Inclusion(recent = false, activity = true),
            BackupPrivacyExportPolicy.decide(recentHistoryEnabled = false, diagnosticLoggingEnabled = true)
        )
        assertEquals(
            BackupPrivacyExportPolicy.Inclusion(recent = true, activity = false),
            BackupPrivacyExportPolicy.decide(recentHistoryEnabled = true, diagnosticLoggingEnabled = false)
        )
        assertEquals(
            BackupPrivacyExportPolicy.Inclusion(recent = false, activity = false),
            BackupPrivacyExportPolicy.decide(recentHistoryEnabled = false, diagnosticLoggingEnabled = false)
        )
    }

    @Test
    fun backupExportOmitsRecordedRecentAndActivityWhenPrivacyIsOff() {
        val db = ScanDatabase(context).also { database = it }
        // Record while both settings are on, then turn them off: the rows
        // still exist locally but must not leave in a backup file.
        db.addRecent("https://list.example", "/Movies")
        db.addRecentFile("https://list.example", "/Movies/movie.mkv", "movie.mkv")
        db.operation("OPEN", "/Movies/movie.mkv")
        val settings = SettingsRepository(context)
        settings.setRecentHistoryEnabled(false)
        settings.setDiagnosticLoggingEnabled(false)

        val raw = BackupManager(db, context).export()
        val json = JSONObject(raw)

        assertEquals(0, json.getJSONArray("recent").length())
        assertEquals(0, json.getJSONArray("recentFiles").length())
        assertEquals(0, json.getJSONArray("activity").length())
        assertFalse(raw.contains("/Movies/movie.mkv"))
        // Local data is untouched; only the export is gated.
        assertEquals(1, db.recentFiles().size)
        assertEquals(1, db.activitySnapshot().length())
    }

    @Test
    fun backupExportKeepsRecentAndActivityWhenPrivacyIsOn() {
        val db = ScanDatabase(context).also { database = it }
        db.addRecentFile("https://list.example", "/Movies/movie.mkv", "movie.mkv")
        db.operation("OPEN", "/Movies/movie.mkv")

        val json = JSONObject(BackupManager(db, context).export())

        assertEquals(1, json.getJSONArray("recentFiles").length())
        assertEquals(1, json.getJSONArray("activity").length())
        assertTrue(json.getJSONArray("recentFiles").getJSONObject(0)
            .getString("path").contains("movie.mkv"))
    }
}
