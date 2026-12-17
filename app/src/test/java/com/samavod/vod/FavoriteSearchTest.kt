package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoriteSearchTest {

    private fun entry(
        label: String,
        path: String = "/$label",
        account: String = "https://a.example"
    ) = FavoriteEntry(account, path, label, "file")

    @Test
    fun arabicQueryMatchesAcrossSpellingVariants() {
        val entries = listOf(
            entry("مدرسة الأحد"),
            entry("مسلسل آخر"),
            entry("حلقة 12")
        )

        // ة typed as ه, أ typed as ا: the old raw contains() missed both.
        assertEquals(
            listOf("مدرسة الأحد"),
            FavoriteSearch.filter(entries, "مدرسه الاحد").map { it.label }
        )
        // Diacritics and tatweel in the query are ignored.
        assertEquals(
            listOf("مدرسة الأحد"),
            FavoriteSearch.filter(entries, "مَدْرَســة").map { it.label }
        )
        // Arabic-Indic digits read as Western digits.
        assertEquals(
            listOf("حلقة 12"),
            FavoriteSearch.filter(entries, "حلقه ١٢").map { it.label }
        )
    }

    @Test
    fun everyTokenMustMatchButTokensMayHitDifferentFields() {
        val entries = listOf(
            entry("مسلسل الشام", path = "/series/sham", account = "https://one.example"),
            entry("مسلسل بغداد", path = "/series/baghdad", account = "https://two.example")
        )
        val names = mapOf(
            "https://one.example" to "حساب البيت",
            "https://two.example" to "حساب العمل"
        )

        // One token in the label, one in the displayed account name.
        assertEquals(
            listOf("مسلسل الشام"),
            FavoriteSearch.filter(entries, "مسلسل البيت") { names[it] }.map { it.label }
        )
        // AND semantics: no entry satisfies both tokens.
        assertTrue(FavoriteSearch.filter(entries, "الشام بغداد") { names[it] }.isEmpty())
        // The account URL stays searchable when the name is unknown.
        assertEquals(
            listOf("مسلسل بغداد"),
            FavoriteSearch.filter(entries, "two.example").map { it.label }
        )
    }

    @Test
    fun blankQueryReturnsEntriesUntouchedAndOrderIsPreserved() {
        val entries = listOf(entry("ب"), entry("أ"), entry("ج"))

        assertEquals(entries, FavoriteSearch.filter(entries, "  "))
        assertEquals(entries, FavoriteSearch.filter(entries, ""))
        assertTrue(FavoriteSearch.matches(entries[0], ""))
        assertFalse(FavoriteSearch.matches(entries[0], "غير موجود"))
    }

    @Test
    fun englishSearchStaysCaseInsensitive() {
        val entries = listOf(entry("Breaking Bad"), entry("Better Call Saul"))

        assertEquals(
            listOf("Breaking Bad"),
            FavoriteSearch.filter(entries, "BREAKING bad").map { it.label }
        )
    }
}
