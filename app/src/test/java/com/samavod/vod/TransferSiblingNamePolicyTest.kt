package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TransferSiblingNamePolicyTest {
    @Test fun distinctSiblingsAreSafe() {
        val policy = TransferSiblingNamePolicy()
        assertNull(policy.register("Movie.mkv"))
        assertNull(policy.register("episode.mkv"))
        assertNull(policy.register("Movie.srt"))
    }

    @Test fun caseVariantSiblingCollidesWithTheFirst() {
        val policy = TransferSiblingNamePolicy()
        assertNull(policy.register("Movie.mkv"))
        assertEquals("Movie.mkv", policy.register("movie.mkv"))
        assertEquals("Movie.mkv", policy.register("MOVIE.MKV"))
    }

    @Test fun exactDuplicateIsNotACaseCollision() {
        val policy = TransferSiblingNamePolicy()
        assertNull(policy.register("Movie.mkv"))
        assertNull(policy.register("Movie.mkv"))
    }

    @Test fun collisionIsReportedAgainstTheEarliestSiblingAcrossPages() {
        val policy = TransferSiblingNamePolicy()
        assertNull(policy.register("a.mkv"))
        assertNull(policy.register("B.mkv"))
        assertEquals("B.mkv", policy.register("b.mkv"))
    }
}
