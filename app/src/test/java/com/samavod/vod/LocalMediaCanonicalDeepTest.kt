package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Gap 26 (named extension after map 262's six): the direct
 * [LocalMediaPolicy] name/mime canonicalisation a restored local
 * row is trusted by. The existing tests reach it only through
 * canonical(); no test called canonicalMime directly and
 * canonicalName was pinned only by one padded-uri row, so the
 * percent-decoding edges behind the name fallback and the
 * derive-vs-preserve mime decision were pinned only indirectly.
 * A wrong name makes a restored video unsearchable; a wrong mime
 * drops it from the video filter and recent videos.
 */
class LocalMediaCanonicalDeepTest {

    @Test
    fun storedNameKeepsOnlyItsLastSegment() {
        assertEquals(
            "a.mkv",
            LocalMediaPolicy.canonicalName(" Movies/a.mkv ", "content://x")
        )
        assertEquals(
            ".mkv",
            LocalMediaPolicy.canonicalName(" .mkv ", "content://x")
        )
        // A name that is only a path falls back to the uri segment,
        // exactly like a blank or "null" name.
        assertEquals(
            "b.mkv",
            LocalMediaPolicy.canonicalName("a/b/", "content://tree/b.mkv")
        )
        assertEquals(
            "b.mkv",
            LocalMediaPolicy.canonicalName("NULL", "content://tree/b.mkv")
        )
    }

    @Test
    fun blankNameDecodesTheUriSegment() {
        assertEquals(
            "My Movie.mkv",
            LocalMediaPolicy.canonicalName(
                "",
                "content://tree/My%20Movie.mkv?x=1#frag"
            )
        )
        assertEquals(
            "Folder",
            LocalMediaPolicy.canonicalName("", "content://tree/Folder/")
        )
        // Percent-encoded UTF-8 decodes as UTF-8, and an encoded
        // '?' is part of the name, not the query delimiter.
        assertEquals(
            "الفيلم.mkv",
            LocalMediaPolicy.canonicalName(
                "",
                "content://tree/%D8%A7%D9%84%D9%81%D9%8A%D9%84%D9%85.mkv"
            )
        )
        assertEquals(
            "a?b.mkv",
            LocalMediaPolicy.canonicalName("", "content://tree/a%3Fb.mkv")
        )
        // '+' is a literal plus, not a form-encoded space.
        assertEquals(
            "a+b.mkv",
            LocalMediaPolicy.canonicalName("", "content://tree/a+b.mkv")
        )
    }

    @Test
    fun malformedPercentSequencesStayLiteral() {
        assertEquals(
            "%zz.mkv",
            LocalMediaPolicy.canonicalName("", "content://tree/%zz.mkv")
        )
        assertEquals(
            "100%.mkv",
            LocalMediaPolicy.canonicalName("", "content://tree/100%.mkv")
        )
        assertEquals(
            "%2",
            LocalMediaPolicy.canonicalName("", "content://tree/%2")
        )
        // Documented as-is: a decoded segment that is the literal
        // text "null" is returned as the name, and a uri with no
        // segment at all yields a blank name.
        assertEquals(
            "null",
            LocalMediaPolicy.canonicalName("", "content://tree/null")
        )
        assertEquals("", LocalMediaPolicy.canonicalName("", "?x=1"))
    }

    @Test
    fun genericMimeDerivesFromTheNameExtension() {
        assertEquals(
            "video/*",
            LocalMediaPolicy.canonicalMime("", "movie.MKV")
        )
        assertEquals(
            "video/*",
            LocalMediaPolicy.canonicalMime(" NULL ", "archive.tar.mkv")
        )
        assertEquals(
            "text/*",
            LocalMediaPolicy.canonicalMime(
                "application/octet-stream; charset=utf-8",
                "subs.SRT"
            )
        )
        assertEquals(
            "audio/*",
            LocalMediaPolicy.canonicalMime(";", "song.flac")
        )
        // No usable extension keeps the generic default, including
        // a trailing dot and a trailing space after the extension.
        assertEquals(
            "application/octet-stream",
            LocalMediaPolicy.canonicalMime("", "movie.")
        )
        assertEquals(
            "application/octet-stream",
            LocalMediaPolicy.canonicalMime("", "movie.mkv ")
        )
        assertEquals(
            "application/octet-stream",
            LocalMediaPolicy.canonicalMime("", "README")
        )
        // A dotfile name still carries its extension.
        assertEquals(
            "video/*",
            LocalMediaPolicy.canonicalMime("", ".mkv")
        )
    }

    @Test
    fun specificMimeIsPreservedLowercasedWithoutParameters() {
        assertEquals(
            "video/mp4",
            LocalMediaPolicy.canonicalMime(
                " VIDEO/MP4 ; codecs=avc1",
                "movie.mkv"
            )
        )
        // A specific stored mime is never overridden by the name,
        // even when it disagrees with the extension.
        assertEquals(
            "text/plain",
            LocalMediaPolicy.canonicalMime("text/plain;charset=utf-8", "a.mkv")
        )
        assertEquals(
            "video/*",
            LocalMediaPolicy.canonicalMime("video/*", "song.mp3")
        )
        // Documented as-is: only the edges and parameters are
        // cleaned; inner spacing in a stored mime is preserved.
        assertEquals(
            "video / mp4",
            LocalMediaPolicy.canonicalMime(" video / mp4 ", "a.mkv")
        )
    }

    @Test
    fun canonicalUriTrimsAndRejectsOnlyTheNullSpelling() {
        assertEquals(
            "content://tree/a b.mkv",
            LocalMediaPolicy.canonicalUri(" content://tree/a b.mkv ")
        )
        assertEquals("", LocalMediaPolicy.canonicalUri(" NuLl "))
        assertEquals("nullx", LocalMediaPolicy.canonicalUri(" nullx "))
    }
}
