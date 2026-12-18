package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15 gap 19 (named extension after the six in map 262):
 * [DuplicateCleanupPolicy.distinctCopies] and
 * [DuplicateCleanupPolicy.matchesMetadata] are the live deletion guard
 * (DuplicateCleanupEngine verifies groups through distinctCopies,
 * FileOps re-checks metadata through matchesMetadata before deleting),
 * yet no test called either directly -- plan/protectedUris and
 * matchesSnapshot covered neighbouring paths only. A regression here
 * either deletes the only real copy or blocks a confirmed cleanup.
 */
class DuplicateCleanupDistinctMetadataTest {
    private fun item(
        name: String = "movie.mp4",
        uri: String = "content://movie",
        size: Long = 100,
        mime: String = "video/mp4",
        modified: Long = 200
    ) = MediaItem(0, name, uri, size, mime, modified, "hash")

    @Test
    fun distinctCopiesKeepsFirstSpellingAndOrder() {
        val padded = item(uri = " content://a ")
        val cleanTwin = item(uri = "content://a", modified = 999)
        val other = item(uri = "content://b")
        // First occurrence wins whole: the padded spelling and its
        // metadata survive, the later twin never replaces them.
        assertEquals(
            listOf(padded, other),
            DuplicateCleanupPolicy.distinctCopies(listOf(padded, cleanTwin, other))
        )
        assertEquals(
            listOf(cleanTwin, other),
            DuplicateCleanupPolicy.distinctCopies(listOf(cleanTwin, padded, other))
        )
    }

    @Test
    fun distinctCopiesDropsBlankUrisAndKeepsEmptyEmpty() {
        assertEquals(
            emptyList<MediaItem>(),
            DuplicateCleanupPolicy.distinctCopies(emptyList())
        )
        assertEquals(
            emptyList<MediaItem>(),
            DuplicateCleanupPolicy.distinctCopies(
                listOf(item(uri = ""), item(uri = "   "), item(uri = "\t\n"))
            )
        )
        val real = item(uri = "content://real")
        assertEquals(
            listOf(real),
            DuplicateCleanupPolicy.distinctCopies(listOf(item(uri = "  "), real))
        )
    }

    @Test
    fun distinctCopiesTreatsCaseSlashAndEncodingAsDifferentCopies() {
        // Only trimming canonicalises a URI here: case, a trailing
        // slash, and percent-encoding spellings stay distinct copies.
        val group = listOf(
            item(uri = "content://Movie"),
            item(uri = "content://movie"),
            item(uri = "content://movie/"),
            item(uri = "content://movie%20copy"),
            item(uri = "content://movie copy")
        )
        assertEquals(group, DuplicateCleanupPolicy.distinctCopies(group))
    }

    @Test
    fun distinctCopiesCountsNullSpellingAsACopy() {
        // Documented as-is: unlike LocalMediaPolicy.canonicalUri,
        // which treats "null" as no identity, uriKey only trims, so a
        // restored "null" row counts as a distinct copy beside the
        // real one (and its padded twin collapses into it).
        val nullRow = item(uri = "null")
        val real = item(uri = "content://real")
        assertEquals(
            listOf(nullRow, real),
            DuplicateCleanupPolicy.distinctCopies(
                listOf(nullRow, item(uri = " null "), real)
            )
        )
        // Case still matters: "NULL" is another spelling again.
        assertEquals(
            2,
            DuplicateCleanupPolicy.distinctCopies(
                listOf(item(uri = "null"), item(uri = "NULL"))
            ).size
        )
    }

    @Test
    fun matchesMetadataAcceptsPaddedNameAndMimeSpellings() {
        val indexed = item(name = " movie.mp4 ", mime = "Video/MP4; codecs=avc1")
        assertTrue(
            DuplicateCleanupPolicy.matchesMetadata(
                indexed, "movie.mp4", "video/mp4", 100, 200
            )
        )
        assertTrue(
            DuplicateCleanupPolicy.matchesMetadata(
                indexed, "  movie.mp4", " VIDEO/MP4 ; level=4", 100, 200
            )
        )
    }

    @Test
    fun matchesMetadataRejectsNameCaseAndInnerSpacingChanges() {
        val indexed = item(name = "my movie.mp4")
        // Trimming only: a case change or collapsed inner spacing is
        // a different name and must fail the deletion guard.
        assertFalse(
            DuplicateCleanupPolicy.matchesMetadata(
                indexed, "My movie.mp4", "video/mp4", 100, 200
            )
        )
        assertFalse(
            DuplicateCleanupPolicy.matchesMetadata(
                indexed, "my  movie.mp4", "video/mp4", 100, 200
            )
        )
        assertFalse(
            DuplicateCleanupPolicy.matchesMetadata(
                indexed, "my movie.mkv", "video/mp4", 100, 200
            )
        )
    }

    @Test
    fun matchesMetadataDerivesBlankOrGenericMimeFromTheName() {
        // Blank, "null", and the generic octet-stream default all
        // derive from the extension on both sides, so they match
        // each other -- but not a specific mime for the same file.
        for (spelling in listOf("", "  ", "null", "NULL", "application/octet-stream")) {
            assertTrue(
                spelling,
                DuplicateCleanupPolicy.matchesMetadata(
                    item(mime = spelling), "movie.mp4", "", 100, 200
                )
            )
            assertFalse(
                spelling,
                DuplicateCleanupPolicy.matchesMetadata(
                    item(mime = spelling), "movie.mp4", "video/mp4", 100, 200
                )
            )
        }
        // A subtitle name derives text/* on both sides, which still
        // does not equal a specific text/plain spelling.
        assertTrue(
            DuplicateCleanupPolicy.matchesMetadata(
                item(name = "movie.srt", mime = ""), "movie.srt", "", 100, 200
            )
        )
        assertFalse(
            DuplicateCleanupPolicy.matchesMetadata(
                item(name = "movie.srt", mime = ""), "movie.srt", "text/plain", 100, 200
            )
        )
        // Extensionless on both sides stays the generic default.
        assertTrue(
            DuplicateCleanupPolicy.matchesMetadata(
                item(name = "movie", mime = ""), "movie", "", 100, 200
            )
        )
    }

    @Test
    fun matchesMetadataRequiresExactSizeAndModified() {
        val indexed = item()
        assertFalse(
            DuplicateCleanupPolicy.matchesMetadata(
                indexed, "movie.mp4", "video/mp4", 99, 200
            )
        )
        assertFalse(
            DuplicateCleanupPolicy.matchesMetadata(
                indexed, "movie.mp4", "video/mp4", 101, 200
            )
        )
        assertFalse(
            DuplicateCleanupPolicy.matchesMetadata(
                indexed, "movie.mp4", "video/mp4", 100, 199
            )
        )
        assertFalse(
            DuplicateCleanupPolicy.matchesMetadata(
                indexed, "movie.mp4", "video/mp4", 100, 201
            )
        )
        // Equality is literal, with no flooring: equal negative
        // values (which canonicalisation should have prevented)
        // still match each other.
        assertTrue(
            DuplicateCleanupPolicy.matchesMetadata(
                item(size = -1, modified = -5), "movie.mp4", "video/mp4", -1, -5
            )
        )
    }
}
