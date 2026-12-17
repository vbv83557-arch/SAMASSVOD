package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TransferChildListingPolicyTest {
    @Test
    fun uniqueChildrenAcrossPagesAreAccepted() {
        val tracker = TransferChildListingTracker()
        assertNull(tracker.checkPage(listOf("a.mkv", "b.mkv")))
        assertNull(tracker.checkPage(listOf("c.mkv")))
        assertNull(tracker.checkPage(emptyList()))
    }

    @Test
    fun duplicateWithinOnePageIsReported() {
        val tracker = TransferChildListingTracker()
        assertEquals("a.mkv", tracker.checkPage(listOf("a.mkv", "b.mkv", "a.mkv")))
    }

    @Test
    fun duplicateAcrossPagesIsReportedCaseInsensitively() {
        val tracker = TransferChildListingTracker()
        assertNull(tracker.checkPage(listOf("Movie.mkv", "b.mkv")))
        // A shifted second page repeating an earlier child (any casing) means
        // some other child may have been omitted from the listing.
        assertEquals("movie.MKV", tracker.checkPage(listOf("c.mkv", "movie.MKV")))
    }

    @Test
    fun rejectedPageIsNotRecordedAndSimilarNamesAreNotDuplicates() {
        val tracker = TransferChildListingTracker()
        assertNull(tracker.checkPage(listOf("Series", "Series2")))
        assertEquals("series", tracker.checkPage(listOf("new.mkv", "series")))
        // The rejected page recorded nothing, so its new names can be
        // checked again once the listing is corrected.
        assertNull(tracker.checkPage(listOf("new.mkv")))
    }
}
