package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

class PrivacyDisableClearPolicyTest {

    @Test
    fun onlyOnToOffTransitionPlansAClear() {
        assertEquals(
            PrivacyClearPlan(clearRecentHistory = true),
            PrivacyDisableClearPolicy.planForToggle(PrivacyDataKind.RECENT_HISTORY, true, false)
        )
        assertEquals(
            PrivacyClearPlan(clearDiagnosticLog = true),
            PrivacyDisableClearPolicy.planForToggle(PrivacyDataKind.DIAGNOSTIC_LOG, true, false)
        )
        // Turning on, staying on and staying off all clear nothing.
        assertTrue(PrivacyDisableClearPolicy
            .planForToggle(PrivacyDataKind.RECENT_HISTORY, false, true).isEmpty)
        assertTrue(PrivacyDisableClearPolicy
            .planForToggle(PrivacyDataKind.RECENT_HISTORY, true, true).isEmpty)
        assertTrue(PrivacyDisableClearPolicy
            .planForToggle(PrivacyDataKind.RECENT_HISTORY, false, false).isEmpty)
    }

    @Test
    fun togglesClearIndependently() {
        assertEquals(
            PrivacyClearPlan(clearRecentHistory = true),
            PrivacyDisableClearPolicy.plan(
                recentWasEnabled = true, recentIsEnabled = false,
                diagnosticWasEnabled = true, diagnosticIsEnabled = true
            )
        )
        assertEquals(
            PrivacyClearPlan(clearDiagnosticLog = true),
            PrivacyDisableClearPolicy.plan(
                recentWasEnabled = false, recentIsEnabled = false,
                diagnosticWasEnabled = true, diagnosticIsEnabled = false
            )
        )
        assertEquals(
            PrivacyClearPlan(clearRecentHistory = true, clearDiagnosticLog = true),
            PrivacyDisableClearPolicy.plan(
                recentWasEnabled = true, recentIsEnabled = false,
                diagnosticWasEnabled = true, diagnosticIsEnabled = false
            )
        )
        assertTrue(PrivacyDisableClearPolicy.plan(
            recentWasEnabled = false, recentIsEnabled = true,
            diagnosticWasEnabled = false, diagnosticIsEnabled = true
        ).isEmpty)
    }

    @Test
    fun clearerErasesOnlyWhatThePlanNames() {
        val cleared = mutableListOf<String>()
        val clearer = PrivacyExistingDataClearer(
            clearRecentHistory = { cleared += "recent" },
            clearDiagnosticLog = { cleared += "log" }
        )

        clearer.apply(PrivacyClearPlan())
        assertTrue(cleared.isEmpty())

        clearer.apply(PrivacyClearPlan(clearRecentHistory = true))
        assertEquals(listOf("recent"), cleared)

        clearer.apply(PrivacyClearPlan(clearDiagnosticLog = true))
        assertEquals(listOf("recent", "log"), cleared)
    }

    @Test
    fun clearerAttemptsBothClearsAndRethrowsTheFirstFailure() {
        val cleared = mutableListOf<String>()
        val clearer = PrivacyExistingDataClearer(
            clearRecentHistory = { throw IllegalStateException("recent failed") },
            clearDiagnosticLog = { cleared += "log" }
        )

        try {
            clearer.apply(PrivacyClearPlan(clearRecentHistory = true, clearDiagnosticLog = true))
            fail("expected the recent-history failure to be rethrown")
        } catch (expected: IllegalStateException) {
            assertEquals("recent failed", expected.message)
        }
        assertEquals(listOf("log"), cleared)
    }
}

/**
 * The clearer against the real tables: disabling recent history erases the
 * stored recent rows only, disabling diagnostic logging erases the stored
 * operations log only, and unrelated data (favorites) survives both.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PrivacyExistingDataClearerTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    private fun database(): ScanDatabase =
        database ?: ScanDatabase(context).also { database = it }

    @Before
    fun resetState() {
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        AppLog.init(context)
        AppLog.clear()
        database().clearRecentHistory()
    }

    @After
    fun cleanState() {
        AppLog.clear()
        database?.clearRecentHistory()
        database?.close()
        database = null
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun disablingRecentHistoryClearsStoredRecentOnly() {
        val db = database()
        db.addRecent("https://a.example", "/Movies")
        db.addRecentFile("https://a.example", "/Movies/film.mkv", "Film", "video/mp4")
        db.favorite("https://a.example", "/Movies/film.mkv", "Film", "video/mp4")
        AppLog.info("before-off", "stored while enabled")

        val settings = SettingsRepository(context)
        val plan = PrivacyDisableClearPolicy.planForToggle(
            PrivacyDataKind.RECENT_HISTORY,
            wasEnabled = settings.recentHistoryEnabled(), isEnabled = false
        )
        // Gate first, then erase: no new row can land after the clear.
        settings.setRecentHistoryEnabled(false)
        PrivacyExistingDataClearer(db).apply(plan)

        assertTrue(db.recent().isEmpty())
        assertTrue(db.recentFileEntries().isEmpty())
        assertEquals(1, AppLog.entries().size)
        assertEquals(1, db.favoriteEntries().size)
        // And the gate stays closed for future writes.
        db.addRecent("https://a.example", "/Series")
        assertTrue(db.recent().isEmpty())
    }

    @Test
    fun disablingDiagnosticLoggingClearsStoredLogOnly() {
        val db = database()
        db.addRecent("https://a.example", "/Movies")
        AppLog.info("before-off", "stored while enabled")
        assertEquals(1, AppLog.entries().size)

        val settings = SettingsRepository(context)
        val plan = PrivacyDisableClearPolicy.planForToggle(
            PrivacyDataKind.DIAGNOSTIC_LOG,
            wasEnabled = settings.diagnosticLoggingEnabled(), isEnabled = false
        )
        settings.setDiagnosticLoggingEnabled(false)
        PrivacyExistingDataClearer(db).apply(plan)

        assertTrue(AppLog.entries().isEmpty())
        assertEquals(1, db.recent().size)
        // AppLog write gate is post-P16 MainActivity-phase work; the
        // clearer itself is what this slice guarantees.
    }

    @Test
    fun setterAloneNeverClearsSoRestoreCannotErase() {
        val db = database()
        db.addRecent("https://a.example", "/Movies")
        AppLog.info("before-restore", "stored while enabled")

        // Backup restore writes the keys/setters directly; without the
        // explicit toggle path nothing already stored may disappear.
        val settings = SettingsRepository(context)
        settings.setRecentHistoryEnabled(false)
        settings.setDiagnosticLoggingEnabled(false)

        assertEquals(1, db.recent().size)
        assertEquals(1, AppLog.entries().size)
    }
}
