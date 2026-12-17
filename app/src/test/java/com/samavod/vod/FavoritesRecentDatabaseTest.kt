package com.samavod.vod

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
    fun renamingFavoriteChangesOnlyItsLabelAndKeepsAddedAt() {
        val db = database()
        db.favorite("https://a.example", "/Movies", "Movies", "folder", addedAt = 1234L)
        db.favorite("https://b.example", "/Movies", "Movies", "folder", addedAt = 5678L)

        assertTrue(db.renameFavorite("https://a.example", "/Movies", "  أفلامي  "))

        val renamed = db.favoriteEntries().first { it.account == "https://a.example" }
        assertEquals("أفلامي", renamed.label)
        assertEquals("folder", renamed.kind)
        assertEquals(1234L, renamed.addedAt)
        // The identically named favorite on the other account is untouched.
        assertEquals("Movies", db.favoriteEntries().first { it.account == "https://b.example" }.label)
    }

    @Test
    fun renamingFavoriteRejectsBlankAndUnknownRows() {
        val db = database()
        db.favorite("https://a.example", "/Movies", "Movies", "folder")

        assertFalse(db.renameFavorite("https://a.example", "/Movies", "   "))
        assertFalse(db.renameFavorite("https://a.example", "/Missing", "Name"))
        assertEquals("Movies", db.favoriteEntries().single().label)
    }

    @Test
    fun favoriteRenameWordingIsBilingualAndHonest() {
        assertEquals("إعادة تسمية", FavoriteLabelTexts.renameLabel(true))
        assertEquals("Rename", FavoriteLabelTexts.renameLabel(false))
        assertTrue(FavoriteLabelTexts.dialogMessage(true).contains("فقط"))
        assertTrue(FavoriteLabelTexts.dialogMessage(false).contains("only"))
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

    @Test
    fun favoriteAddedAtIsStampedOnceAndPreservedOnReAdd() {
        val db = database()
        db.favorite("https://a.example", "/Movies/film.mkv", "Film", "file", addedAt = 1_700_000_000_000L)
        assertEquals(1_700_000_000_000L, db.favoriteEntries().single().addedAt)

        // Re-adding updates label/kind but never rewrites when it was added.
        db.favorite("https://a.example", "/Movies/film.mkv", "Film renamed", "video/mp4", addedAt = 1_800_000_000_000L)
        val entry = db.favoriteEntries().single()
        assertEquals("Film renamed", entry.label)
        assertEquals(1_700_000_000_000L, entry.addedAt)
    }

    @Test
    fun favoriteAddedAtSurvivesBackupExportAndRestore() {
        val db = database()
        db.favorite("https://a.example", "/Movies/film.mkv", "Film", "file", addedAt = 1_700_000_000_000L)
        val snapshot = db.exportSnapshot()
        assertEquals(
            1_700_000_000_000L,
            snapshot.getJSONArray("favorites").getJSONObject(0).getLong("addedAt")
        )

        db.removeFavorite("https://a.example", "/Movies/film.mkv")
        db.restoreSnapshot(snapshot, setOf("favorites"))
        assertEquals(1_700_000_000_000L, db.favoriteEntries().single().addedAt)
    }

    @Test
    fun legacyBackupWithoutAddedAtRestoresAsUnknown() {
        val db = database()
        val legacy = org.json.JSONObject(
            """{"favorites":[{"account":"https://a.example","path":"/Movies/old.mkv","label":"Old","kind":"file"}]}"""
        )
        db.restoreSnapshot(legacy, setOf("favorites"))
        // Unknown stays 0; no timestamp is fabricated for old backups.
        assertEquals(0L, db.favoriteEntries().single().addedAt)
    }

    @Test
    fun recentHistoryStorageIsPrunedToTheNewestFifty() {
        val db = database()
        for (i in 1..55) {
            db.addRecentFile("https://a.example", "/Movies/f$i.mkv", "f$i", "video/mp4")
            db.writableDatabase.execSQL(
                "UPDATE recent_files SET opened = ? WHERE path = ?",
                arrayOf(i.toLong(), "/Movies/f$i.mkv")
            )
        }
        // One more add triggers pruning with deterministic timestamps.
        db.addRecentFile("https://a.example", "/Movies/newest.mkv", "newest", "video/mp4")
        val paths = db.recentFileEntries().map { it.path }
        assertEquals(50, paths.size)
        assertEquals("/Movies/newest.mkv", paths.first())
        assertTrue("/Movies/f1.mkv" !in paths)
        assertTrue("/Movies/f55.mkv" in paths)
    }

    @Test
    fun recentFolderCanBeRemovedAloneWithoutClearingHistory() {
        val db = database()
        db.addRecent("https://a.example", "/Movies")
        db.addRecent("https://a.example", "/Series")
        db.addRecentFile("https://a.example", "/Movies/film.mkv", "Film", "video/mp4")

        db.removeRecentLocation("https://a.example", "/Movies")

        assertEquals(listOf("/Series"), db.recent().map { it.second })
        assertEquals(1, db.recentFileEntries().size)
    }

    @Test
    fun sameMillisecondRecentEntriesOrderByNewestRowFirst() {
        val db = database()
        db.addRecentFile("https://a.example", "/Movies/first.mkv", "first", "video/mp4")
        db.addRecentFile("https://a.example", "/Movies/second.mkv", "second", "video/mp4")
        db.writableDatabase.execSQL("UPDATE recent_files SET opened = 1000")
        assertEquals(
            listOf("/Movies/second.mkv", "/Movies/first.mkv"),
            db.recentFileEntries().map { it.path }
        )
    }

    @Test
    fun isFavoriteIsScopedToAccountAndPath() {
        val db = database()
        db.favorite("https://a.example", "/Movies/film.mkv", "Film", "file")
        assertTrue(db.isFavorite("https://a.example", "/Movies/film.mkv"))
        assertFalse(db.isFavorite("https://b.example", "/Movies/film.mkv"))
        assertFalse(db.isFavorite("https://a.example", "/Movies/other.mkv"))
    }

    @Test
    fun toggleFavoriteAddsThenRemovesAndReportsEachState() {
        val db = database()
        assertTrue(db.toggleFavorite("https://a.example", "/Movies/film.mkv", "Film", "file"))
        assertEquals(1, db.favoriteEntries().size)
        assertFalse(db.toggleFavorite("https://a.example", "/Movies/film.mkv", "Film", "file"))
        assertEquals(0, db.favoriteEntries().size)
    }

    @Test
    fun toggleFavoriteOnOneAccountLeavesTheOtherUntouched() {
        val db = database()
        db.favorite("https://a.example", "/Movies/film.mkv", "Film A", "file")
        db.favorite("https://b.example", "/Movies/film.mkv", "Film B", "file")
        assertFalse(db.toggleFavorite("https://a.example", "/Movies/film.mkv", "Film A", "file"))
        assertEquals(listOf("https://b.example"), db.favoriteEntries().map { it.account })
    }

    @Test
    fun orphanCountAndCleanupOnlyTouchRemovedAccounts() {
        val db = database()
        db.favorite("https://a.example", "/Movies/film.mkv", "Film A", "file")
        db.favorite("https://gone.example", "/Movies/film.mkv", "Film gone", "file")
        db.addRecentFile("https://gone.example", "/Movies/film.mkv", "Film gone", "video/mp4")
        db.addRecent("https://gone.example", "/Movies")
        db.addRecent("https://a.example", "/Movies")

        assertEquals(3, db.orphanFavoriteRecentCount(listOf("https://a.example")))
        assertEquals(3, db.removeOrphanFavoritesAndRecent(listOf("https://a.example")))
        assertEquals(listOf("https://a.example"), db.favoriteEntries().map { it.account })
        assertEquals(0, db.recentFileEntries().size)
        assertEquals(listOf("https://a.example"), db.recent().map { it.first })
        assertEquals(0, db.orphanFavoriteRecentCount(listOf("https://a.example")))
    }

    @Test
    fun orphanCleanupWithNoAccountsRemovesEverything() {
        val db = database()
        db.favorite("https://gone.example", "/Movies/film.mkv", "Film", "file")
        db.addRecentFile("https://gone.example", "/Movies/film.mkv", "Film", "video/mp4")

        assertEquals(2, db.orphanFavoriteRecentCount(emptyList()))
        assertEquals(2, db.removeOrphanFavoritesAndRecent(emptyList()))
        assertEquals(0, db.favoriteEntries().size)
        assertEquals(0, db.recentFileEntries().size)
    }

    @Test
    fun orphanCleanupKeepsAccountReaddedInAnotherUrlSpelling() {
        val db = database()
        db.favorite("https://a.example", "/Movies/film.mkv", "Film A", "file")
        db.addRecentFile("https://a.example", "/Movies/film.mkv", "Film A", "video/mp4")
        db.addRecent("https://a.example", "/Movies")
        db.favorite("https://gone.example", "/Movies/film.mkv", "Film gone", "file")

        // The same account re-added with case, the default port written
        // out, padding and a trailing slash is not an orphan: only the
        // truly removed account's row counts and is removed.
        val existing = listOf(" https://A.example:443/ ")
        assertEquals(1, db.orphanFavoriteRecentCount(existing))
        assertEquals(1, db.removeOrphanFavoritesAndRecent(existing))
        assertEquals(listOf("https://a.example"), db.favoriteEntries().map { it.account })
        assertEquals(1, db.recentFileEntries().size)
        assertEquals(listOf("https://a.example"), db.recent().map { it.first })
        // A different port is a different account and stays orphaned.
        assertEquals(3, db.orphanFavoriteRecentCount(listOf("https://a.example:8443")))
    }

    @Test
    fun trailingSlashVariantsAreOneFavoriteNotTwo() {
        val db = database()
        db.favorite("https://a.example/", "/Movies/", "Movies", "folder", addedAt = 1234L)
        db.favorite("https://a.example", "/Movies", "Movies", "folder", addedAt = 5678L)

        val entry = db.favoriteEntries().single()
        assertEquals("https://a.example", entry.account)
        assertEquals("/Movies", entry.path)
        assertEquals(1234L, entry.addedAt)
        assertTrue(db.isFavorite("https://a.example/", "/Movies/"))
        assertTrue(db.renameFavorite("https://a.example/", "/Movies/", "أفلامي"))
        assertEquals("أفلامي", db.favoriteEntries().single().label)
        db.removeFavorite("https://a.example/", "/Movies/")
        assertEquals(0, db.favoriteEntries().size)
    }

    @Test
    fun rootFavoriteAndRecentSlashVariantsStaySingle() {
        val db = database()
        db.favorite("https://a.example/", "/", "Account", "account")
        assertEquals("/", db.favoriteEntries().single().path)

        db.addRecent("https://a.example/", "/Movies/")
        db.addRecent("https://a.example", "/Movies")
        assertEquals(listOf("/Movies"), db.recent().map { it.second })
        db.removeRecentLocation("https://a.example/", "/Movies/")
        assertEquals(0, db.recent().size)

        db.addRecentFile("https://a.example/", "/Movies/film.mkv/", "film.mkv", "video/mp4")
        db.addRecentFile("https://a.example", "/Movies/film.mkv", "film.mkv", "video/mp4")
        assertEquals(listOf("/Movies/film.mkv"), db.recentFileEntries().map { it.path })
        db.removeRecentFile("https://a.example/", "/Movies/film.mkv/")
        assertEquals(0, db.recentFileEntries().size)
    }

    @Test
    fun restoringSlashTwinsCollapsesToOneRowEach() {
        val db = database()
        // A backup written before identity normalisation can hold the same
        // folder/account in both slash forms; restore must not resurrect
        // twin rows that isFavorite/removal then miss.
        val backup = org.json.JSONObject(
            """{"favorites":[
              {"account":"https://a.example/","path":"/Movies/","label":"Movies","kind":"folder","addedAt":5000},
              {"account":"https://a.example","path":"/Movies","label":"Movies","kind":"folder","addedAt":3000}],
             "recent":[
              {"account":"https://a.example/","path":"/Movies/","opened":9000},
              {"account":"https://a.example","path":"/Movies","opened":7000}],
             "recentFiles":[
              {"account":"https://a.example","path":"/Movies/film.mkv","opened":8000,"label":"film.mkv","kind":"video/mp4"},
              {"account":"https://a.example/","path":"/Movies/film.mkv/","opened":6000,"label":"stale","kind":"file"}]}"""
        )
        db.restoreSnapshot(backup, setOf("favorites", "paths"))

        val favorite = db.favoriteEntries().single()
        assertEquals("https://a.example", favorite.account)
        assertEquals("/Movies", favorite.path)
        // Earliest known added_at wins, whichever twin carried it.
        assertEquals(3000L, favorite.addedAt)
        assertTrue(db.isFavorite("https://a.example/", "/Movies/"))

        val recent = db.recent().single()
        assertEquals("/Movies", recent.second)
        assertEquals(9000L, recent.third)

        val recentFile = db.recentFileEntries().single()
        assertEquals("/Movies/film.mkv", recentFile.path)
        assertEquals(8000L, recentFile.opened)
        // Label/kind come from the newest sighting, not the last row read.
        assertEquals("film.mkv", recentFile.label)
        assertEquals("video/mp4", recentFile.kind)
    }

    @Test
    fun selectiveRestoreAlsoCollapsesSlashTwins() {
        val db = database()
        db.favorite("https://a.example", "/Old", "Old", "folder", addedAt = 1000L)
        val backup = org.json.JSONObject(
            """{"favorites":[
              {"account":"https://a.example/","path":"/Movies/","label":"","kind":"folder","addedAt":0},
              {"account":"https://a.example","path":"/Movies","label":"Movies","kind":"folder","addedAt":4000}],
             "recent":[
              {"account":"https://a.example/","path":"/Series/","opened":2000},
              {"account":"https://a.example","path":"/Series","opened":2500}],
             "recentFiles":[]}"""
        )
        db.replaceBackupCollections(backup, setOf("favorites", "paths"))

        // Selective restore replaces the collection, and the unknown
        // added_at twin does not erase the known one.
        val favorite = db.favoriteEntries().single()
        assertEquals("/Movies", favorite.path)
        assertEquals("Movies", favorite.label)
        assertEquals(4000L, favorite.addedAt)
        assertEquals(2500L, db.recent().single().third)
    }

    @Test
    fun accountUrlSpellingsAreOneFavoriteAndRecentIdentity() {
        val db = database()
        // Same account re-added/restored in another spelling: case,
        // default port written out, padding and a trailing slash.
        db.favorite("https://a.example", "/Movies", "Movies", "folder", addedAt = 1234L)
        db.favorite(" https://A.example:443/ ", "/Movies/", "Movies", "folder", addedAt = 5678L)

        val entry = db.favoriteEntries().single()
        assertEquals("https://a.example", entry.account)
        assertEquals(1234L, entry.addedAt)
        assertTrue(db.isFavorite("https://A.example:443", "/Movies"))
        assertTrue(db.renameFavorite("https://A.example:443/", "/Movies", "أفلامي"))
        assertEquals("أفلامي", db.favoriteEntries().single().label)
        // A different port is a different account, not the same favorite.
        assertFalse(db.isFavorite("https://a.example:8443", "/Movies"))
        assertFalse(db.toggleFavorite("https://A.example:443", "/Movies", "Movies", "folder"))
        assertEquals(0, db.favoriteEntries().size)

        db.addRecent("https://a.example", "/Series")
        db.addRecent("https://A.example:443/", "/Series/")
        assertEquals(listOf("https://a.example"), db.recent().map { it.first })
        db.addRecentFile("https://a.example", "/Series/ep.mkv", "Ep", "video/mp4")
        db.addRecentFile("https://A.example:443", "/Series/ep.mkv", "Ep", "video/mp4")
        assertEquals(1, db.recentFileEntries().size)
        db.removeRecentLocation("https://A.example:443/", "/Series")
        db.removeRecentFile("https://A.example:443/", "/Series/ep.mkv")
        assertTrue(db.recent().isEmpty())
        assertTrue(db.recentFileEntries().isEmpty())
    }

    @Test
    fun pathSpellingsAreOneFavoriteAndRecentIdentity() {
        val db = database()
        // Repeated slashes and "." segments (restored backup, joined
        // path) are the same folder, not a twin favorite.
        db.favorite("https://a.example", "/Movies/Series", "Series", "folder", addedAt = 1234L)
        db.favorite("https://a.example", "//Movies//Series/", "Series", "folder", addedAt = 5678L)
        db.favorite("https://a.example", "/Movies/./Series", "Series", "folder", addedAt = 9012L)

        val entry = db.favoriteEntries().single()
        assertEquals("/Movies/Series", entry.path)
        assertEquals(1234L, entry.addedAt)
        assertTrue(db.isFavorite("https://a.example", "//Movies/./Series//"))
        assertTrue(db.renameFavorite("https://a.example", "/Movies//Series", "مسلسلاتي"))
        assertEquals("مسلسلاتي", db.favoriteEntries().single().label)
        // A dotfile name and a ".." segment are not collapsed away.
        db.favorite("https://a.example", "/Movies/.hidden", ".hidden", "folder")
        db.favorite("https://a.example", "/Movies/../Series", "Up", "folder")
        assertEquals(
            setOf("/Movies/Series", "/Movies/.hidden", "/Movies/../Series"),
            db.favoriteEntries().map { it.path }.toSet()
        )
        assertFalse(db.toggleFavorite("https://a.example", "//Movies//Series", "Series", "folder"))

        db.addRecent("https://a.example", "/Docs")
        db.addRecent("https://a.example", "//Docs/./")
        assertEquals(listOf("/Docs"), db.recent().map { it.second })
        db.addRecentFile("https://a.example", "/Docs/a.mkv", "A", "video/mp4")
        db.addRecentFile("https://a.example", "/Docs//a.mkv", "A", "video/mp4")
        assertEquals(1, db.recentFileEntries().size)
        db.removeRecentLocation("https://a.example", "//Docs//")
        db.removeRecentFile("https://a.example", "/Docs/./a.mkv")
        assertTrue(db.recent().isEmpty())
        assertTrue(db.recentFileEntries().isEmpty())
        // The root stays the root in every spelling.
        db.addRecent("https://a.example", "//")
        assertEquals(listOf("/"), db.recent().map { it.second })
    }

    @Test
    fun blankFavoriteLabelFallsBackToPathNameOnAddAndRestore() {
        val db = database()
        // Added with no label (or only padding): the row must not show
        // nameless; the folder/file name from the path is the label.
        db.favorite("https://a.example", "/Movies/Series", "", "folder")
        db.favorite("https://a.example", "/Movies/film.mkv", "   ", "file")
        db.favorite("https://a.example", "/", "", "folder")
        // A typed label is kept, trimmed like renameFavorite trims.
        db.favorite("https://a.example", "/Docs", "  مستنداتي  ", "folder")
        val byPath = db.favoriteEntries().associateBy { it.path }
        assertEquals("Series", byPath.getValue("/Movies/Series").label)
        assertEquals("film.mkv", byPath.getValue("/Movies/film.mkv").label)
        assertEquals("/", byPath.getValue("/").label)
        assertEquals("مستنداتي", byPath.getValue("/Docs").label)
        assertEquals("Series", db.favorites().first { it.second == "/Movies/Series" }.third)

        // Re-adding with no label captured keeps the custom name.
        db.favorite("https://a.example", "/Docs", "", "folder")
        assertEquals("مستنداتي", db.favoriteEntries().first { it.path == "/Docs" }.label)
        // A restored backup row with a blank label heals the same way.
        val backup = org.json.JSONObject(
            """{"favorites":[{"account":"https://b.example","path":"/Shows/Drama/","label":"","kind":"folder"}]}"""
        )
        db.restoreSnapshot(backup, setOf("favorites"))
        assertEquals(
            "Drama",
            db.favoriteEntries().first { it.account == "https://b.example" }.label
        )
    }

    @Test
    fun blankFavoriteKindKeepsStoredKindOnReAddAndRestore() {
        val db = database()
        db.favorite("https://a.example", "/Movies/film.mkv", "film.mkv", "video/mp4")
        // Re-adding with no kind captured must not erase it: a blank kind
        // opens as a folder, so the file favorite would navigate wrongly.
        db.favorite("https://a.example", "/Movies/film.mkv", "film.mkv", "")
        assertEquals(
            "video/mp4",
            db.favoriteEntries().first { it.path == "/Movies/film.mkv" }.kind
        )
        // A captured kind is trimmed and replaces the stored one.
        db.favorite("https://a.example", "/Movies/film.mkv", "film.mkv", " file ")
        assertEquals(
            "file",
            db.favoriteEntries().first { it.path == "/Movies/film.mkv" }.kind
        )
        // A restored twin with a blank kind keeps the stored kind too.
        val backup = org.json.JSONObject(
            """{"favorites":[{"account":"https://a.example","path":"/Movies/film.mkv/","label":"film.mkv","kind":""}]}"""
        )
        db.restoreSnapshot(backup, setOf("favorites"))
        assertEquals(
            "file",
            db.favoriteEntries().first { it.path == "/Movies/film.mkv" }.kind
        )
        // No stored kind and none captured: stays blank, never guessed.
        db.favorite("https://a.example", "/Unknown", "Unknown", "  ")
        assertEquals("", db.favoriteEntries().first { it.path == "/Unknown" }.kind)
    }

    @Test
    fun blankRecentFileLabelAndKindKeepStoredValuesOnReAddAndRestore() {
        val db = database()
        db.addRecentFile("https://a.example", "/Movies/film.mkv", "film.mkv", "video/mp4")
        // Re-adding with nothing captured must not erase the stored
        // label/kind (blank kind read back as generic "file").
        db.addRecentFile("https://a.example", "/Movies/film.mkv", "", "  ")
        var entry = db.recentFileEntries().single()
        assertEquals("film.mkv", entry.label)
        assertEquals("video/mp4", entry.kind)
        // A captured label/kind is trimmed and replaces the stored one.
        db.addRecentFile("https://a.example", "/Movies/film.mkv", "  Film  ", " file ")
        entry = db.recentFileEntries().single()
        assertEquals("Film", entry.label)
        assertEquals("file", entry.kind)
        // A restored newest twin with blank label/kind keeps stored ones.
        val backup = org.json.JSONObject(
            """{"recentFiles":[{"account":"https://a.example/","path":"/Movies/film.mkv/","opened":9999999999999,"label":"","kind":""}]}"""
        )
        db.restoreSnapshot(backup, setOf("paths"))
        entry = db.recentFileEntries().single()
        assertEquals("Film", entry.label)
        assertEquals("file", entry.kind)
        // Nothing stored and nothing captured: path name and "file".
        db.addRecentFile("https://a.example", "/Movies/clip.mkv", "", "")
        val clip = db.recentFileEntries().first { it.path == "/Movies/clip.mkv" }
        assertEquals("clip.mkv", clip.label)
        assertEquals("file", clip.kind)
    }

    @Test
    fun blankAccountOrPathRowsAreNeverStoredOrRestored() {
        val db = database()
        // No account or no path: unopenable, nameless, orphan forever.
        db.favorite("", "/Movies", "Movies", "folder")
        db.favorite("https://a.example", "  ", "Movies", "folder")
        db.addRecent("", "/Movies")
        db.addRecentFile("https://a.example", "", "film.mkv", "file")
        assertTrue(db.favoriteEntries().isEmpty())
        assertTrue(db.recent().isEmpty())
        assertTrue(db.recentFileEntries().isEmpty())
        // Toggling a blank identity reports honestly instead of "added".
        assertFalse(db.toggleFavorite("", "/Movies", "Movies", "folder"))
        assertFalse(db.isFavorite("", "/Movies"))
        // A partial/hand-edited backup restores only its real rows.
        val backup = org.json.JSONObject(
            """{"favorites":[
              {"account":"","path":"/Movies","label":"Movies","kind":"folder"},
              {"account":"https://a.example","path":"","label":"Movies","kind":"folder"},
              {"account":"https://a.example","path":"/Movies","label":"Movies","kind":"folder"}],
             "recent":[{"account":"","path":"/Movies","opened":1000},
              {"account":"https://a.example","path":"/Movies","opened":2000}],
             "recentFiles":[{"account":"https://a.example","path":" ","opened":1000,"label":"","kind":""},
              {"account":"https://a.example","path":"/Movies/film.mkv","opened":2000,"label":"film.mkv","kind":"file"}]}"""
        )
        db.restoreSnapshot(backup, setOf("favorites", "paths"))
        assertEquals(listOf("/Movies"), db.favoriteEntries().map { it.path })
        assertEquals(listOf("/Movies"), db.recent().map { it.second })
        assertEquals(listOf("/Movies/film.mkv"), db.recentFileEntries().map { it.path })
        // Root favorite of a real account stays valid.
        db.favorite("https://a.example", "/", "Account", "account")
        assertTrue(db.isFavorite("https://a.example", "/"))
    }

    @Test
    fun restoredFutureOrNegativeOpenedCannotPinOrBuryRecentRows() {
        val db = database()
        val future = System.currentTimeMillis() + 86_400_000_000L
        val backup = org.json.JSONObject(
            """{"recent":[{"account":"https://a.example","path":"/Future","opened":$future},
              {"account":"https://a.example","path":"/Negative","opened":-5000}],
             "recentFiles":[{"account":"https://a.example","path":"/Future/film.mkv","opened":$future,"label":"film.mkv","kind":"file"}]}"""
        )
        db.restoreSnapshot(backup, setOf("paths"))
        // Clamped to now / epoch instead of pinning the top forever.
        assertTrue(db.recent().first().third <= System.currentTimeMillis())
        assertEquals(0L, db.recent().last().third)
        assertTrue(db.recentFileEntries().single().opened <= System.currentTimeMillis())
        // A real opening afterwards takes the top.
        db.addRecent("https://a.example", "/Now")
        assertEquals("/Now", db.recent().first().second)
    }

    @Test
    fun futureOrNegativeAddedAtCannotPinFavoriteSort() {
        val db = database()
        val future = System.currentTimeMillis() + 86_400_000_000L
        val backup = org.json.JSONObject(
            """{"favorites":[
              {"account":"https://a.example","path":"/Future","label":"Future","kind":"folder","addedAt":$future},
              {"account":"https://a.example","path":"/Negative","label":"Negative","kind":"folder","addedAt":-5000},
              {"account":"https://a.example/","path":"/Twin/","label":"Twin","kind":"folder","addedAt":$future},
              {"account":"https://a.example","path":"/Twin","label":"Twin","kind":"folder","addedAt":3000}]}"""
        )
        db.restoreSnapshot(backup, setOf("favorites"))
        val byPath = db.favoriteEntries().associateBy { it.path }
        // Future clamps to now instead of pinning "newest added" forever;
        // negative is unknown (0), never a fabricated stamp; the twin
        // keeps its earliest real stamp.
        assertTrue(byPath.getValue("/Future").addedAt in 1..System.currentTimeMillis())
        assertEquals(0L, byPath.getValue("/Negative").addedAt)
        assertEquals(3000L, byPath.getValue("/Twin").addedAt)
        // A direct write with a future stamp is clamped too.
        db.favorite("https://a.example", "/Direct", "Direct", "folder", addedAt = future)
        assertTrue(db.favoriteEntries().first { it.path == "/Direct" }.addedAt <= System.currentTimeMillis())
    }
}
