package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecentSearchTest {

    private fun file(
        label: String,
        path: String = "/$label",
        account: String = "https://a.example",
        opened: Long = 0L
    ) = RecentFileEntry(account, path, opened, label, "file")

    @Test
    fun arabicQueryMatchesRecentFilesAcrossSpellingVariants() {
        val entries = listOf(
            file("مدرسة الأحد.mkv"),
            file("مسلسل آخر.mkv"),
            file("حلقة 12.mkv")
        )

        // ة typed as ه, أ typed as ا: the old raw contains() missed both.
        assertEquals(
            listOf("مدرسة الأحد.mkv"),
            RecentSearch.filterFiles(entries, "مدرسه الاحد").map { it.label }
        )
        // Diacritics and tatweel in the query are ignored.
        assertEquals(
            listOf("مدرسة الأحد.mkv"),
            RecentSearch.filterFiles(entries, "مَدْرَســة").map { it.label }
        )
        // Arabic-Indic digits read as Western digits.
        assertEquals(
            listOf("حلقة 12.mkv"),
            RecentSearch.filterFiles(entries, "حلقه ١٢").map { it.label }
        )
    }

    @Test
    fun recentFilesMatchByDisplayedAccountNameWithAndSemantics() {
        val entries = listOf(
            file("مسلسل الشام.mkv", account = "https://one.example"),
            file("مسلسل بغداد.mkv", account = "https://two.example")
        )
        val names = mapOf(
            "https://one.example" to "حساب البيت",
            "https://two.example" to "حساب العمل"
        )

        // One token in the label, one in the displayed account name.
        assertEquals(
            listOf("مسلسل الشام.mkv"),
            RecentSearch.filterFiles(entries, "مسلسل البيت") { names[it] }.map { it.label }
        )
        // AND semantics: no entry satisfies both tokens.
        assertTrue(RecentSearch.filterFiles(entries, "الشام بغداد") { names[it] }.isEmpty())
        // The account URL stays searchable when the name is unknown.
        assertEquals(
            listOf("مسلسل بغداد.mkv"),
            RecentSearch.filterFiles(entries, "two.example").map { it.label }
        )
    }

    @Test
    fun recentFoldersMatchByPathAndAccountName() {
        val folders = listOf(
            Triple("https://one.example", "/مسلسلات/مدرسة الأحد", 300L),
            Triple("https://two.example", "/أفلام/الأحد", 200L)
        )
        val names = mapOf(
            "https://one.example" to "حساب البيت",
            "https://two.example" to "حساب العمل"
        )

        assertEquals(
            listOf("/مسلسلات/مدرسة الأحد"),
            RecentSearch.filterFolders(folders, "مدرسه البيت") { names[it] }.map { it.second }
        )
        assertEquals(
            listOf("/أفلام/الأحد"),
            RecentSearch.filterFolders(folders, "two.example").map { it.second }
        )
    }

    @Test
    fun blankQueryReturnsEntriesUntouchedAndOrderIsPreserved() {
        val files = listOf(file("ب", opened = 3L), file("أ", opened = 2L), file("ج", opened = 1L))
        val folders = listOf(
            Triple("https://a.example", "/ب", 3L),
            Triple("https://a.example", "/أ", 2L)
        )

        assertEquals(files, RecentSearch.filterFiles(files, "  "))
        assertEquals(folders, RecentSearch.filterFolders(folders, ""))
        assertTrue(RecentSearch.filterFiles(files, "غير موجود").isEmpty())
        assertTrue(RecentSearch.filterFolders(folders, "غير موجود").isEmpty())
    }
}
