package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteSearchSpecTest {
    private fun file(name: String, size: Long = 1L, modified: String = "", path: String = "/v/$name") =
        RemoteEntry(name, path, false, size, modified)

    @Test fun blankQueryHasNoFilters() {
        val spec = RemoteSearchSpec.parse("   ")
        assertEquals("", spec.terms)
        assertNull(spec.extension)
        assertNull(spec.sizeBytes)
        assertNull(spec.type)
        assertNull(spec.folder)
        assertNull(spec.year)
    }

    @Test fun parsesExtensionSizeAndTerms() {
        val spec = RemoteSearchSpec.parse("movie extension:mkv size:>1GB")
        assertEquals("movie", spec.terms)
        assertEquals("mkv", spec.extension)
        assertEquals(">", spec.sizeOperator)
        assertEquals(1L shl 30, spec.sizeBytes)
    }

    @Test fun extensionLeadingDotIsRemoved() {
        assertEquals("mkv", RemoteSearchSpec.parse("extension:.mkv").extension)
    }

    @Test fun sizeOperatorsAreApplied() {
        val megabyte = 1L shl 20
        val atLeast = RemoteSearchSpec.parse("size:>=1MB")
        assertTrue(atLeast.matches(file("a.mkv", megabyte)))
        assertFalse(atLeast.matches(file("a.mkv", megabyte - 1)))
        val greater = RemoteSearchSpec.parse("size:>1MB")
        assertFalse(greater.matches(file("a.mkv", megabyte)))
        val smaller = RemoteSearchSpec.parse("size:<10MB")
        assertTrue(smaller.matches(file("a.mkv", 5 * megabyte)))
        assertFalse(smaller.matches(file("a.mkv", 20 * megabyte)))
    }

    @Test fun sizeFilterIgnoresFolders() {
        val spec = RemoteSearchSpec.parse("size:>1GB")
        assertTrue(spec.matches(RemoteEntry("Folder", "/Folder", true, 0L, "")))
    }

    @Test fun typeFilterSeparatesVideoSubtitleAndFolders() {
        val video = RemoteSearchSpec.parse("holiday type:video")
        assertEquals("holiday", video.terms)
        assertTrue(video.matches(file("holiday.mp4")))
        assertFalse(video.matches(file("holiday.srt")))
        assertFalse(video.matches(file("trip.mp4")))
        assertTrue(RemoteSearchSpec.parse("type:subtitle").matches(file("a.srt")))
        assertTrue(RemoteSearchSpec.parse("type:folder").matches(RemoteEntry("D", "/D", true, 0L, "")))
        assertFalse(RemoteSearchSpec.parse("type:video").matches(RemoteEntry("D", "/D", true, 0L, "")))
    }

    // Current behavior: an unrecognised type: value does not exclude anything (the filter is ignored).
    @Test fun unknownTypeFilterIsIgnored() {
        assertTrue(RemoteSearchSpec.parse("type:unknown").matches(file("a.mp4")))
    }

    @Test fun yearFilterUsesModifiedDateOrPath() {
        val spec = RemoteSearchSpec.parse("date:2023")
        assertEquals("2023", spec.year)
        assertTrue(spec.matches(file("a.mkv", modified = "2023-05-01T10:00:00Z")))
        assertTrue(spec.matches(file("b.mkv", modified = "", path = "/Movies/2023/b.mkv")))
        assertFalse(spec.matches(file("c.mkv", modified = "2020-01-01T00:00:00Z", path = "/x/c.mkv")))
    }

    @Test fun arabicAndLongNamesRemainSearchable() {
        val arabic = file("فيلم عربي طويل.mp4")
        assertTrue(RemoteSearchSpec.parse("عربي").matches(arabic))

        val longName = "a".repeat(240) + ".mkv"
        assertTrue(RemoteSearchSpec.parse("a".repeat(120)).matches(file(longName)))
    }

    @Test fun twinExtensionTypeAndNameSpellingsStillMatch() {
        assertEquals("mkv", RemoteSearchSpec.parse("extension:..MKV.").extension)
        assertTrue(RemoteSearchSpec.parse("extension:..MKV.").matches(file("movie.mkv ")))
        assertTrue(RemoteSearchSpec(terms = "", extension = " .MKV ", type = " Video ").matches(file("movie.MKV")))
        assertTrue(RemoteSearchSpec(terms = "", folder = " /Movies ", year = " 2023 ").matches(file("a.mkv", modified = "2023-05-01", path = "/Movies/a.mkv")))
        assertFalse(RemoteSearchSpec(terms = "", extension = ".mkv").matches(file("movie.mp4")))
        assertFalse(RemoteSearchSpec(terms = "", type = "Video").matches(file("movie.srt")))
    }

    @Test fun termsMatchNameOrPathCaseInsensitively() {
        val spec = RemoteSearchSpec.parse("HOLIDAY")
        assertTrue(spec.matches(file("holiday.mp4")))
        assertTrue(spec.matches(file("x.mp4", path = "/Holiday/x.mp4")))
        assertFalse(spec.matches(file("other.mp4")))
    }
}
