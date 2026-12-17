package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FavoritesRecentDatabaseTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    private fun database(): ScanDatabase =
        database ?: ScanDatabase(context).also { database = it }

    @After
    fun cleanDatabase() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun addingSameFavoriteTwiceUpdatesItWithoutCreatingDuplicates() {
        val db = database()

        db.favorite("https://a.example", "/Movies/film.mkv", "Old label", "file")
        db.favorite("https://a.example", "/Movies/film.mkv", "Film", "video/mp4")

        val favorites = db.favoriteEntries()
        assertEquals(1, favorites.size)
        assertEquals("Film", favorites.single().label)
        assertEquals("video/mp4", favorites.single().kind)
    }

    @Test
    fun removingFavoriteIsScopedToItsAccount() {
        val db = database()
        db.favorite("https://a.example", "/Movies/film.mkv", "Film A", "file")
        db.favorite("https://b.example", "/Movies/film.mkv", "Film B", "file")

        db.removeFavorite("https://a.example", "/Movies/film.mkv")

        assertEquals(
            listOf("https://b.example"),
            db.favoriteEntries().map { it.account }
        )
    }

    @Test
    fun sameFavoriteAndRecentPathCanExistIndependentlyForMultipleAccounts() {
        val db = database()
        val path = "/Movies/shared-name.mkv"

        db.favorite("https://a.example", path, "A copy", "file")
        db.favorite("https://b.example", path, "B copy", "file")
        db.addRecentFile("https://a.example", path, "A copy", "video/mp4")
        db.addRecentFile("https://b.example", path, "B copy", "video/mp4")

        assertEquals(setOf("https://a.example", "https://b.example"), db.favoriteEntries().map { it.account }.toSet())
        assertEquals(setOf("https://a.example", "https://b.example"), db.recentFileEntries().map { it.account }.toSet())
        assertEquals(2, db.recentFileEntries().size)
    }

    @Test
    fun addingRecentFileAgainRefreshesTimestampAndMetadataWithoutDuplicates() {
        val db = database()
        val account = "https://a.example"
        val path = "/Movies/film.mkv"

        db.addRecentFile(account, path, "Old name", "file")
        assertEquals(1, db.recentFileEntries().size)

        // Seed a deterministic old timestamp instead of relying on wall-clock sleeps
        // or Robolectric clock advancement.
        db.writableDatabase.execSQL(
            "UPDATE recent_files SET opened = 1 WHERE account_url = ? AND path = ?",
            arrayOf(account, path)
        )
        assertEquals(1L, db.recentFileEntries().single().opened)

        db.addRecentFile(account, path, "Film", "video/mp4")

        val recentEntries = db.recentFileEntries()
        assertEquals(1, recentEntries.size)
        val recent = recentEntries.single()
        assertEquals("Film", recent.label)
        assertEquals("video/mp4", recent.kind)
        assertTrue("Re-adding an existing recent file must refresh its timestamp", recent.opened > 1L)
    }

    @Test
    fun recentFoldersAreDeduplicatedAndRemainAccountScoped() {
        val db = database()
        val path = "/Movies"

        db.addRecent("https://a.example", path)
        db.addRecent("https://a.example", path)
        db.addRecent("https://b.example", path)

        assertEquals(2, db.recent().size)
        assertEquals(setOf("https://a.example", "https://b.example"), db.recent().map { it.first }.toSet())
    }

    @Test
    fun clearingRecentHistoryDoesNotDeleteFavoritesOrFileMetadata() {
        val db = database()
        db.favorite("https://a.example", "/Movies/film.mkv", "Film", "file")
        db.addRecent("https://a.example", "/Movies")
        db.addRecentFile("https://a.example", "/Movies/film.mkv", "Film", "video/mp4")
        db.put("Local file", "content://test/local-file", 10L, "video/mp4", 1L, "hash")

        db.clearRecentHistory()

        assertTrue(db.recent().isEmpty())
        assertTrue(db.recentFileEntries().isEmpty())
        assertEquals(1, db.favoriteEntries().size)
        assertEquals(1, db.count())
    }

    @Test
    fun staleRemotePathIsPreservedUntilUserExplicitlyRemovesIt() {
        val db = database()
        db.addRecentFile("https://a.example", "/Movies/moved-or-deleted.mkv", "Old location", "video/mp4")

        // Existence is checked against OpenList by the UI; local history must not
        // guess a replacement path or silently erase the user's saved entry.
        assertEquals("/Movies/moved-or-deleted.mkv", db.recentFileEntries().single().path)

        db.removeRecentFile("https://a.example", "/Movies/moved-or-deleted.mkv")

        assertTrue(db.recentFileEntries().isEmpty())
    }

    @Test
    fun favoritesAndRecentHistorySurviveDatabaseRecreation() {
        val first = database()
        first.favorite("https://a.example", "/Movies/film.mkv", "Film", "file")
        first.addRecentFile("https://a.example", "/Movies/film.mkv", "Film", "video/mp4")
        first.close()
        database = null

        val reopened = database()

        assertEquals(1, reopened.favoriteEntries().size)
        assertEquals(1, reopened.recentFileEntries().size)
        assertEquals("Film", reopened.recentFileEntries().single().label)
    }

    @Test
    fun recentHistorySettingStopsRecordingButKeepsExistingRows() {
        val db = database()
        val settings = SettingsRepository(context)
        db.addRecentFile("https://a.example", "/Movies/before.mkv", "Before", "video/mp4")
        db.addRecent("https://a.example", "/Movies")
        try {
            settings.setRecentHistoryEnabled(false)
            db.addRecentFile("https://a.example", "/Movies/during.mkv", "During", "video/mp4")
            db.addRecent("https://a.example", "/Series")
            // Nothing new is recorded, and what was already there is not erased.
            assertEquals(listOf("/Movies/before.mkv"), db.recentFileEntries().map { it.path })
            assertEquals(listOf("/Movies"), db.recent().map { it.second })
        } finally {
            settings.setRecentHistoryEnabled(true)
        }
        db.addRecentFile("https://a.example", "/Movies/after.mkv", "After", "video/mp4")
        assertEquals(
            setOf("/Movies/before.mkv", "/Movies/after.mkv"),
            db.recentFileEntries().map { it.path }.toSet()
        )
    }
}
