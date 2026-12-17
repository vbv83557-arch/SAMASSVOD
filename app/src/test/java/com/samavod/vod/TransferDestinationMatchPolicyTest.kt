package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class TransferDestinationMatchPolicyTest {

    private fun item(name: String, isDirectory: Boolean = false) =
        FileItem(name, "/destination/$name", isDirectory, 3, "")

    @Test fun noMatchReturnsNull() {
        assertNull(TransferDestinationMatchPolicy.select("movie.mkv", emptyList()))
    }

    @Test fun singleCaseInsensitiveMatchIsReturned() {
        val existing = item("Movie.mkv")
        assertEquals(existing, TransferDestinationMatchPolicy.select("movie.mkv", listOf(existing)))
    }

    @Test fun exactRepeatFromShiftingPageIsOneItemNotAmbiguity() {
        val existing = item("movie.mkv")
        assertEquals(
            existing,
            TransferDestinationMatchPolicy.select("movie.mkv", listOf(existing, existing.copy()))
        )
    }

    @Test fun caseVariantSiblingsAreAmbiguousAndNamed() {
        try {
            TransferDestinationMatchPolicy.select(
                "movie.mkv",
                listOf(item("Movie.mkv"), item("movie.mkv"))
            )
            fail("Case-variant destination siblings must be rejected as ambiguous")
        } catch (error: IllegalStateException) {
            assertTrue(error.message.orEmpty().contains("ambiguous"))
            assertTrue(error.message.orEmpty().contains("Movie.mkv"))
            assertTrue(error.message.orEmpty().contains("source item was retained"))
        }
    }

    @Test fun fileAndFolderDifferingOnlyByCaseAreAmbiguous() {
        try {
            TransferDestinationMatchPolicy.select(
                "Series",
                listOf(item("Series", isDirectory = true), item("series"))
            )
            fail("A file/folder case-variant pair must be rejected as ambiguous")
        } catch (error: IllegalStateException) {
            assertTrue(error.message.orEmpty().contains("ambiguous"))
        }
    }
}
