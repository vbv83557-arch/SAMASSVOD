package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15 gap 6 (language/RTL/theme/accessibility) JVM slice: Arabic
 * tolerant search matching behind the favorites and recent screens.
 * On-device RTL layout, theme, and TalkBack behaviour stay NOT_RUN.
 */
class ArabicSearchTest {

    @Test
    fun tokensFoldArabicSpellingAndDigits() {
        assertEquals(listOf("المدرسه", "01"), ArabicSearch.tokens("  المدرسةُ  ٠١ "))
        assertEquals(listOf("الاحد"), ArabicSearch.tokens("الأحد"))
        assertEquals(listOf("موسيقي"), ArabicSearch.tokens("موسيقى"))
        assertEquals(listOf("رويه"), ArabicSearch.tokens("رؤية"))
        assertEquals(emptyList<String>(), ArabicSearch.tokens("   "))
    }

    @Test
    fun tokensSplitOnFilenameSeparators() {
        assertEquals(
            listOf("s01", "e02", "final", "mkv"),
            ArabicSearch.tokens("s01_e02-final.mkv")
        )
    }

    @Test
    fun matchesHowPeopleActuallyTypeArabic() {
        assertTrue(ArabicSearch.matches("مدرسه", "المدرسة الكبيرة"))
        assertTrue(ArabicSearch.matches("الاحد", "الأحد"))
        assertTrue(ArabicSearch.matches("النور", "النُّور"))
        assertTrue(ArabicSearch.matches("النور", "النـــور"))
        assertTrue(ArabicSearch.matches("حلقة ٢", "الحلقة 2"))
        assertTrue(ArabicSearch.matches("2", "۲"))
        assertTrue(ArabicSearch.matches("SHOW", "show name"))
    }

    @Test
    fun everyTokenMustMatchAcrossFields() {
        assertTrue(ArabicSearch.matches("مسلسل حسابي", "مسلسل النور", "حسابي"))
        assertFalse(ArabicSearch.matches("مسلسل غائب", "مسلسل النور", "حسابي"))
        assertFalse(ArabicSearch.matches("النور", "مسلسل الظلام"))
    }

    @Test
    fun blankQueryMatchesAndNullFieldsNeverCrash() {
        assertTrue(ArabicSearch.matches("", null, null))
        assertTrue(ArabicSearch.matches("   "))
        assertFalse(ArabicSearch.matches("النور", null, null))
        assertTrue(ArabicSearch.matches("النور", null, "النور"))
    }

    @Test
    fun preSplitTokensBehaveLikeTheRawQuery() {
        assertTrue(ArabicSearch.matches(emptyList(), arrayOf(null)))
        assertTrue(ArabicSearch.matches(listOf("نور"), arrayOf("النور", null)))
        assertFalse(ArabicSearch.matches(listOf("نور", "غائب"), arrayOf("النور")))
    }
}
