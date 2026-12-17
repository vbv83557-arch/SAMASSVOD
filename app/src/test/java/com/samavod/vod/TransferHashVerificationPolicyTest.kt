package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferHashVerificationPolicyTest {
    private val sha256 = "a".repeat(64)
    private val otherSha256 = "b".repeat(64)
    private val md5 = "c".repeat(32)

    @Test
    fun sameDigestInDifferentFormatsIsComparable() {
        assertTrue(
            TransferHashVerificationPolicy.hashesMatchWhenComparable(
                """{"sha256":"$sha256"}""", sha256.uppercase()
            )!!
        )
        assertTrue(
            TransferHashVerificationPolicy.hashesMatchWhenComparable(
                "sha-256:$sha256", """{"SHA_256":"0x$sha256"}"""
            )!!
        )
    }

    @Test
    fun mismatchedComparableDigestFailsVerification() {
        assertFalse(
            TransferHashVerificationPolicy.hashesMatchWhenComparable(
                """{"sha256":"$sha256"}""", otherSha256
            )!!
        )
    }

    @Test
    fun noCommonAlgorithmFallsBackToSizeOnly() {
        assertNull(
            TransferHashVerificationPolicy.hashesMatchWhenComparable(
                """{"md5":"$md5"}""", """{"sha256":"$sha256"}"""
            )
        )
        assertNull(TransferHashVerificationPolicy.hashesMatchWhenComparable(null, sha256))
        assertNull(TransferHashVerificationPolicy.hashesMatchWhenComparable("{}", "null"))
        assertNull(TransferHashVerificationPolicy.hashesMatchWhenComparable("not-a-hash", sha256))
    }

    @Test
    fun malformedNamedDigestIsIgnoredNotTrusted() {
        // 32 hex chars labelled sha256 contradicts the algorithm length.
        assertEquals(
            emptyMap<String, String>(),
            TransferHashVerificationPolicy.normalizedHashMap("""{"sha256":"$md5"}""")
        )
        assertNull(
            TransferHashVerificationPolicy.hashesMatchWhenComparable(
                """{"sha256":"$md5"}""", md5
            )
        )
    }

    @Test
    fun multipleAlgorithmsAllCommonOnesMustMatch() {
        assertTrue(
            TransferHashVerificationPolicy.hashesMatchWhenComparable(
                """{"md5":"$md5","sha256":"$sha256"}""", """{"sha256":"$sha256"}"""
            )!!
        )
        assertFalse(
            TransferHashVerificationPolicy.hashesMatchWhenComparable(
                """{"md5":"$md5","sha256":"$sha256"}""",
                """{"md5":"$md5","sha256":"$otherSha256"}"""
            )!!
        )
    }
}
