package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferNameNormalizationPolicyTest {
    // "café.mkv" composed (U+00E9) vs decomposed (e + U+0301).
    private val composed = "caf\u00E9.mkv"
    private val decomposed = "cafe\u0301.mkv"

    @Test fun decomposedDestinationMatchesComposedTarget() {
        assertTrue(TransferNameNormalizationPolicy.matches(decomposed, composed))
        assertTrue(TransferNameNormalizationPolicy.matches(composed, decomposed))
    }

    @Test fun caseDifferenceStillMatches() {
        assertTrue(TransferNameNormalizationPolicy.matches("Movie.MKV", "movie.mkv"))
        assertTrue(TransferNameNormalizationPolicy.matches("CAF\u00C9.mkv", decomposed))
    }

    @Test fun differentNamesDoNotMatch() {
        assertFalse(TransferNameNormalizationPolicy.matches("cafe.mkv", composed))
        assertFalse(TransferNameNormalizationPolicy.matches("caf\u00E9-2.mkv", composed))
        assertFalse(TransferNameNormalizationPolicy.matches("movie.mkv", "movie2.mkv"))
    }

    @Test fun exactNameMatchesItself() {
        assertTrue(TransferNameNormalizationPolicy.matches("movie.mkv", "movie.mkv"))
    }
}
