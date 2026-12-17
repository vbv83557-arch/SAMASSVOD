package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class TransferRestoreNamePolicyTest {
    @Test
    fun rollbackRestoresExactOriginalCase() {
        assertEquals("Movie.mkv", TransferRestoreNamePolicy.restoreName("Movie.mkv", "movie.mkv"))
    }

    @Test
    fun identicalNamesStayUnchanged() {
        assertEquals("movie.mkv", TransferRestoreNamePolicy.restoreName("movie.mkv", "movie.mkv"))
    }

    @Test
    fun unsafeOriginalFallsBackToIncomingName() {
        assertEquals("movie.mkv", TransferRestoreNamePolicy.restoreName("", "movie.mkv"))
        assertEquals("movie.mkv", TransferRestoreNamePolicy.restoreName("../Movie.mkv", "movie.mkv"))
        assertEquals("movie.mkv", TransferRestoreNamePolicy.restoreName("a/b.mkv", "movie.mkv"))
    }
}
