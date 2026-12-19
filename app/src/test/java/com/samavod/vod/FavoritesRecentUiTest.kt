package com.samavod.vod

import android.app.AlertDialog
import android.content.pm.ApplicationInfo
import android.content.Context
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.widget.ScrollView
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlertDialog
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FavoritesRecentUiTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private var controller: org.robolectric.android.controller.ActivityController<MainActivity>? = null
    private var activity: MainActivity? = null
    private var database: ScanDatabase? = null

    private fun launch(language: String, section: Sections) {
        context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE).edit().putString("language", language).commit()
        if (language == "ar") context.applicationInfo.flags = context.applicationInfo.flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        activity = controller!!.get()
        database = activity!!.privateField("db") as ScanDatabase
        activity!!.privateField("section", section)
        activity!!.privateMethod("renderSection")
    }

    @After
    fun tearDown() {
        controller?.pause()?.stop()?.destroy()
        database?.close()
        context.deleteDatabase("samavod.db")
        context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("vault", Context.MODE_PRIVATE).edit().clear().apply()
    }

    @Test
    fun favoritesSearchSortAndEmptyResultAreRenderedByTheScreen() {
        launch("en", Sections.FAVORITES)
        val db = requireNotNull(database)
        db.favorite("https://one.example", "/Movies/Beta.mkv", "Beta", "video/mp4")
        db.favorite("https://one.example", "/Movies/Alpha.mkv", "Alpha", "video/mp4")
        db.favorite("https://two.example", "/Movies/Gamma.mkv", "Gamma", "video/mp4")
        activity!!.privateMethod("renderSection")

        val search = findEditText("Search favorites")
        val sort = findTextView { it.text.toString() == "Sort: name A-Z" }
        assertNotNull(sort)
        assertEquals(listOf("Alpha", "Beta", "Gamma"), favoriteRows().map { it.text.toString().substringAfter("★  ").substringBefore("\n") })

        sort!!.performClick()
        assertTrue(findTextView { it.text.toString() == "Sort: name Z-A" } != null)
        assertEquals(listOf("Gamma", "Beta", "Alpha"), favoriteRows().map { it.text.toString().substringAfter("★  ").substringBefore("\n") })

        search.setText("beta")
        assertEquals(1, favoriteRows().size)
        assertTrue(favoriteRows().single().text.toString().contains("Beta"))
        search.setText("does-not-exist")
        assertTrue(allText().any { it == "No results." })
        assertTrue(favoriteRows().isEmpty())
    }

    @Test
    fun removingFavoriteFromOneAccountDoesNotRemoveSamePathFromAnotherAccount() {
        launch("en", Sections.FAVORITES)
        val db = requireNotNull(database)
        val sharedPath = "/Movies/shared.mkv"
        db.favorite("https://one.example", sharedPath, "Shared A", "video/mp4")
        db.favorite("https://two.example", sharedPath, "Shared B", "video/mp4")
        activity!!.privateMethod("renderSection")

        val row = findTextView { it.text.toString().startsWith("★  Shared A") }
        assertNotNull(row)
        assertTrue(row!!.performLongClick())
        val dialog = ShadowAlertDialog.getLatestAlertDialog()
        assertNotNull(dialog)
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(listOf("https://two.example"), db.favoriteEntries().map { it.account })
        assertEquals("Shared B", favoriteRows().single().text.toString().substringAfter("★  ").substringBefore("\n"))
    }

    @Test
    fun recentSearchShowsEmptyStateAndUnavailableAccountDoesNotEraseHistory() {
        launch("en", Sections.RECENT)
        val db = requireNotNull(database)
        db.addRecentFile("https://orphan.example", "/Moved/episode.mkv", "Episode", "video/mp4")
        db.addRecentFile("https://other.example", "/Movies/another.mkv", "Another", "video/mp4")
        activity!!.privateMethod("renderSection")

        val search = findEditText("Search history")
        search.setText("episode")
        val row = findTextView { it.text.toString().contains("orphan.example") && it.isClickable }
        assertNotNull(row)
        row!!.performClick()
        assertEquals(2, db.recentFileEntries().size)
        assertTrue(db.recentFileEntries().any { it.path == "/Moved/episode.mkv" })
        assertTrue(ShadowToast.getTextOfLatestToast().toString().contains("Account unavailable"))

        search.setText("no-such-entry")
        assertTrue(allText().any { it == "No results." })
    }

    @Test
    fun clearRecentRequiresConfirmationAndPreservesFavoritesAndSourceRecords() {
        launch("en", Sections.RECENT)
        val db = requireNotNull(database)
        db.favorite("https://one.example", "/Movies/keep.mkv", "Keep favorite", "video/mp4")
        db.put("local-source.mp4", "content://samavod/test/local-source.mp4", 4096L, "video/mp4", 1L, "test-hash")
        db.addRecent("https://one.example", "/Movies")
        db.addRecentFile("https://one.example", "/Movies/recent.mkv", "Recent", "video/mp4")
        activity!!.privateMethod("renderSection")

        val clear = findTextView { it.text.toString() == "Clear recent history" }
        assertNotNull(clear)
        clear!!.performClick()
        var dialog = ShadowAlertDialog.getLatestAlertDialog()
        assertNotNull(dialog)
        assertTrue(dialog.findViewById<TextView>(android.R.id.message).text.toString().contains("files and favorites will remain"))
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).performClick()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1, db.recentFileEntries().size)
        assertEquals(1, db.recent().size)

        clear.performClick()
        dialog = ShadowAlertDialog.getLatestAlertDialog()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(db.recentFileEntries().isEmpty())
        assertTrue(db.recent().isEmpty())
        assertEquals("Keep favorite", db.favoriteEntries().single().label)
        assertEquals(1, db.count())
        assertEquals("content://samavod/test/local-source.mp4", db.items().single().uri)
    }

    @Test
    fun removingRecentFileFromOneAccountPreservesTheSamePathForAnotherAccount() {
        launch("en", Sections.RECENT)
        val db = requireNotNull(database)
        val sharedPath = "/Movies/shared.mkv"
        db.addRecentFile("https://one.example", sharedPath, "Shared A", "video/mp4")
        db.addRecentFile("https://two.example", sharedPath, "Shared B", "video/mp4")
        activity!!.privateMethod("renderSection")

        val row = findTextView { it.text.toString().contains("https://one.example") && it.isClickable }
        assertNotNull(row)
        assertTrue(row!!.performLongClick())
        val dialog = ShadowAlertDialog.getLatestAlertDialog()
        assertNotNull(dialog)
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(listOf("https://two.example"), db.recentFileEntries().map { it.account })
        assertEquals(sharedPath, db.recentFileEntries().single().path)
    }

    @Test
    fun arabicFavoritesScreenUsesLocalizedLabelsAndSearchHints() {
        launch("ar", Sections.FAVORITES)
        val search = findEditText("ابحث في المفضلة")
        assertNotNull(findTextView { it.text.toString() == "الترتيب: الاسم أ-ي" })
        assertTrue(allText().any { it == "لا توجد مفضلات بعد." })

        activity!!.privateField("section", Sections.RECENT)
        activity!!.privateMethod("renderSection")
        val recentSearch = findEditText("ابحث في السجل")
        assertNotNull(findTextView { it.text.toString() == "مسح سجل آخر الملفات والمجلدات" })
    }


    @Test
    @Config(sdk = [35], qualifiers = "en")
    fun favoritesAndRecentPageRootsUseRtlForArabicAppPreferenceWithEnglishSystemResources() {
        launch("ar", Sections.FAVORITES)
        assertEquals(View.LAYOUT_DIRECTION_LTR, context.resources.configuration.layoutDirection)
        assertTrue(LanguageManager.rtl(requireNotNull(activity)))
        assertEquals(View.LAYOUT_DIRECTION_RTL, visiblePageRoot().layoutDirection)

        activity!!.privateField("section", Sections.RECENT)
        activity!!.privateMethod("renderSection")
        assertEquals(View.LAYOUT_DIRECTION_RTL, visiblePageRoot().layoutDirection)
    }

    @Test
    @Config(sdk = [35], qualifiers = "en")
    fun favoritesAndRecentPageRootsUseLtrForEnglishAppPreference() {
        launch("en", Sections.FAVORITES)
        assertEquals(View.LAYOUT_DIRECTION_LTR, context.resources.configuration.layoutDirection)
        assertEquals(View.LAYOUT_DIRECTION_LTR, visiblePageRoot().layoutDirection)

        activity!!.privateField("section", Sections.RECENT)
        activity!!.privateMethod("renderSection")
        assertEquals(View.LAYOUT_DIRECTION_LTR, visiblePageRoot().layoutDirection)
    }

    @Test
    fun favoritesSortIncludesTheVisibleTypeOrderOption() {
        launch("en", Sections.FAVORITES)
        val db = requireNotNull(database)
        db.favorite("https://one.example", "/video.mp4", "Video", "video/mp4")
        db.favorite("https://one.example", "/image.png", "Picture", "image/png")
        db.favorite("https://one.example", "/audio.mp3", "Audio", "audio/mpeg")
        activity!!.privateMethod("renderSection")

        val sort = findTextView { it.text.toString() == "Sort: name A-Z" }
        assertNotNull(sort)
        sort!!.performClick()
        sort.performClick()

        assertEquals("Sort: type", findTextView { it.text.toString() == "Sort: type" }?.text.toString())
        assertEquals(listOf("Audio", "Picture", "Video"), favoriteRows().map {
            it.text.toString().substringAfter("★  ").lineSequence().first().trim()
        })
    }

    @Test
    fun unavailableRecentPathDoneDismissalPreservesFavoriteAndRecentRecords() {
        launch("en", Sections.RECENT)
        val db = requireNotNull(database)
        val account = "https://one.example"
        val path = "/Moved/episode.mkv"
        db.favorite(account, path, "Episode", "video/mp4")
        db.addRecentFile(account, path, "Episode", "video/mp4")

        showUnavailableDialog(account, path)
        val dialog = ShadowAlertDialog.getLatestAlertDialog()
        assertNotNull(dialog)
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).performClick()
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(1, db.favoriteEntries().size)
        assertEquals(1, db.recentFileEntries().size)
    }

    @Test
    fun unavailableRecentPathRemoveFromHistoryPreservesFavorite() {
        launch("en", Sections.RECENT)
        val db = requireNotNull(database)
        val account = "https://one.example"
        val path = "/Moved/episode.mkv"
        db.favorite(account, path, "Episode", "video/mp4")
        db.addRecentFile(account, path, "Episode", "video/mp4")

        showUnavailableDialog(account, path)
        ShadowAlertDialog.getLatestAlertDialog().getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        shadowOf(Looper.getMainLooper()).idle()

        assertTrue(db.recentFileEntries().isEmpty())
        assertEquals("Episode", db.favoriteEntries().single().label)
    }

    @Test
    fun unavailableRecentPathRemoveFavoritePreservesRecentHistory() {
        launch("en", Sections.RECENT)
        val db = requireNotNull(database)
        val account = "https://one.example"
        val path = "/Moved/episode.mkv"
        db.favorite(account, path, "Episode", "video/mp4")
        db.addRecentFile(account, path, "Episode", "video/mp4")

        showUnavailableDialog(account, path)
        ShadowAlertDialog.getLatestAlertDialog().getButton(AlertDialog.BUTTON_NEUTRAL).performClick()
        shadowOf(Looper.getMainLooper()).idle()

        assertTrue(db.favoriteEntries().isEmpty())
        assertEquals(path, db.recentFileEntries().single().path)
    }

    private fun visiblePageRoot(): View {
        val body = requireNotNull(activity).privateField("body") as ViewGroup
        val scroll = body.getChildAt(0) as ScrollView
        return scroll.getChildAt(0)
    }

    private fun showUnavailableDialog(account: String, path: String) {
        // Item 13 section 11: the dialog moved to AnalyticsFavoritesRecentOffline.kt
        // as a MainActivity extension, so reflect on the file facade class.
        val method = Class.forName("com.samavod.vod.AnalyticsFavoritesRecentOfflineKt")
            .getDeclaredMethod(
                "showRecentFileUnavailableDialog",
                MainActivity::class.java,
                String::class.java,
                String::class.java
            ).apply { isAccessible = true }
        method.invoke(null, activity, account, path)
    }

    private fun favoriteRows(): List<TextView> =
        allViews().filterIsInstance<TextView>().filter { it.text.toString().startsWith("★  ") }

    private fun allText(): List<String> =
        allViews().filterIsInstance<TextView>().map { it.text.toString() }

    private fun findEditText(hint: String): EditText =
        allViews().filterIsInstance<EditText>().first { it.hint.toString() == hint }

    private fun findTextView(predicate: (TextView) -> Boolean): TextView? =
        allViews().filterIsInstance<TextView>().firstOrNull(predicate)

    private fun allViews(): List<View> {
        val root = requireNotNull(activity).window.decorView
        val result = mutableListOf<View>()
        fun visit(view: View) {
            result += view
            if (view is ViewGroup) {
                for (index in 0 until view.childCount) visit(view.getChildAt(index))
            }
        }
        visit(root)
        return result
    }

    private fun Any.privateField(name: String): Any {
        val field = javaClass.getDeclaredField(name).apply { isAccessible = true }
        return field.get(this)
    }

    private fun Any.privateField(name: String, value: Any) {
        javaClass.getDeclaredField(name).apply { isAccessible = true }.set(this, value)
    }

    private fun Any.privateMethod(name: String) {
        try {
            javaClass.getDeclaredMethod(name).apply { isAccessible = true }.invoke(this)
        } catch (_: NoSuchMethodException) {
            // Item 13: extracted MainActivity sections live as extension
            // functions in MainActivity<Section>.kt files.
            var invoked = false
            for (sectionFile in listOf("MainActivityShellHomeKt")) {
                try {
                    Class.forName("com.samavod.vod.$sectionFile")
                        .getDeclaredMethod(name, MainActivity::class.java)
                        .apply { isAccessible = true }.invoke(null, this)
                    invoked = true
                    break
                } catch (_: NoSuchMethodException) {
                }
            }
            if (!invoked) throw NoSuchMethodException(name)
        }
    }
}
