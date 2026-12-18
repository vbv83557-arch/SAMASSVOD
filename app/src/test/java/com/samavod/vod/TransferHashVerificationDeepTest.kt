package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Deep edges of transfer hash comparison beyond
 * TransferHashVerificationPolicyTest: on a move the source is deleted
 * after verification, so a digest spelling that is silently trusted,
 * truncated or dropped decides whether a corrupted same-size copy
 * passes. Null (size-only) is the safe answer for anything malformed.
 */
class TransferHashVerificationDeepTest {
    private val md5 = "c".repeat(32)
    private val sha1 = "d".repeat(40)
    private val sha224 = "e".repeat(56)
    private val sha256 = "a".repeat(64)
    private val otherSha256 = "b".repeat(64)
    private val sha384 = "f".repeat(96)
    private val sha512 = "9".repeat(128)

    @Test
    fun everyNamedAlgorithmCanonicalisesAndLowercases() {
        assertEquals(
            mapOf("md5" to md5),
            TransferHashVerificationPolicy.normalizedHashMap("MD5=$md5")
        )
        assertEquals(
            mapOf("sha1" to sha1),
            TransferHashVerificationPolicy.normalizedHashMap("sha-1: ${sha1.uppercase()}")
        )
        assertEquals(
            mapOf("sha224" to sha224),
            TransferHashVerificationPolicy.normalizedHashMap("{\"sha_224\":\"$sha224\"}")
        )
        assertEquals(
            mapOf("sha384" to sha384),
            TransferHashVerificationPolicy.normalizedHashMap("SHA-384 = $sha384")
        )
        assertEquals(
            mapOf("sha512" to sha512),
            TransferHashVerificationPolicy.normalizedHashMap("sha512:$sha512")
        )
    }

    @Test
    fun bareDigestLengthAloneSelectsTheAlgorithm() {
        assertEquals(
            mapOf("sha1" to sha1),
            TransferHashVerificationPolicy.normalizedHashMap(" 0X${sha1.uppercase()} ")
        )
        assertEquals(
            mapOf("sha224" to sha224),
            TransferHashVerificationPolicy.normalizedHashMap(sha224)
        )
        assertEquals(
            mapOf("sha384" to sha384),
            TransferHashVerificationPolicy.normalizedHashMap("0x$sha384")
        )
        assertEquals(
            mapOf("sha512" to sha512),
            TransferHashVerificationPolicy.normalizedHashMap(sha512)
        )
        // Lengths no known algorithm produces are not comparable at all,
        // even one character either side of a real digest length.
        for (length in listOf(31, 33, 48, 63, 65, 95, 97, 127, 129)) {
            assertEquals(
                "length $length",
                emptyMap<String, String>(),
                TransferHashVerificationPolicy.normalizedHashMap("a".repeat(length))
            )
        }
    }

    @Test
    fun namedDigestWithWrongLengthIsIgnoredForEveryAlgorithm() {
        // One extra hex character contradicts the named algorithm just as
        // a truncated digest does; neither may be trusted or trimmed.
        assertEquals(
            emptyMap<String, String>(),
            TransferHashVerificationPolicy.normalizedHashMap("sha256:${sha256}a")
        )
        assertEquals(
            emptyMap<String, String>(),
            TransferHashVerificationPolicy.normalizedHashMap("sha1:${sha1.dropLast(1)}")
        )
        assertEquals(
            emptyMap<String, String>(),
            TransferHashVerificationPolicy.normalizedHashMap("md5:$sha256")
        )
        assertNull(
            TransferHashVerificationPolicy.hashesMatchWhenComparable(
                "sha256:${sha256}a", sha256
            )
        )
    }

    @Test
    fun overlongSha512IsRejectedInsteadOfTruncatedAndTrusted() {
        // A 129-character sha512 value is malformed metadata: it must be
        // ignored whole, never truncated to its first 128 and trusted.
        assertEquals(
            emptyMap<String, String>(),
            TransferHashVerificationPolicy.normalizedHashMap("sha512:${sha512}9")
        )
        assertNull(
            TransferHashVerificationPolicy.hashesMatchWhenComparable(
                "sha512:${sha512}9", sha512
            )
        )
        // The exact 128-character value is still comparable and trusted.
        assertEquals(
            mapOf("sha512" to sha512),
            TransferHashVerificationPolicy.normalizedHashMap("sha512:$sha512")
        )
    }

    @Test
    fun unknownOrDecoratedAlgorithmNamesAreNotTrusted() {
        for (raw in listOf(
            "crc32:$md5",
            "x-sha256:$sha256",
            "hash_sha256:$sha256",
            "sha256x:$sha256",
            "sha 256:$sha256",
            "'sha256':'$sha256'"
        )) {
            assertEquals(
                raw,
                emptyMap<String, String>(),
                TransferHashVerificationPolicy.normalizedHashMap(raw)
            )
        }
        // An unknown entry beside a valid one is dropped; the valid
        // digest still compares.
        assertEquals(
            mapOf("sha256" to sha256),
            TransferHashVerificationPolicy.normalizedHashMap(
                "{\"crc32\":\"$md5\",\"sha256\":\"$sha256\"}"
            )
        )
    }

    @Test
    fun prefixAndQuotingAsymmetriesStayUncomparable() {
        // Bare digests accept an uppercase 0X prefix; named ones accept
        // only lowercase 0x, so the uppercase spelling drops to size-only.
        assertEquals(
            mapOf("sha256" to sha256),
            TransferHashVerificationPolicy.normalizedHashMap("sha256:0x$sha256")
        )
        assertEquals(
            emptyMap<String, String>(),
            TransferHashVerificationPolicy.normalizedHashMap("sha256:0X$sha256")
        )
        // A quoted bare digest and a digest with internal spaces are not
        // digests this policy recognises.
        assertEquals(
            emptyMap<String, String>(),
            TransferHashVerificationPolicy.normalizedHashMap("\"$sha256\"")
        )
        assertEquals(
            emptyMap<String, String>(),
            TransferHashVerificationPolicy.normalizedHashMap(
                sha256.chunked(8).joinToString(" ")
            )
        )
    }

    @Test
    fun emptySpellingsNeverCompare() {
        for (raw in listOf<String?>(null, "", "   ", "null", " null ", "NULL", "{}", "{ }", "[]")) {
            assertEquals(
                "raw=$raw",
                emptyMap<String, String>(),
                TransferHashVerificationPolicy.normalizedHashMap(raw)
            )
            assertNull(
                TransferHashVerificationPolicy.hashesMatchWhenComparable(raw, sha256)
            )
        }
    }

    @Test
    fun duplicateAlgorithmEntriesKeepTheLastValue() {
        // Pinned current behaviour: when one side repeats an algorithm,
        // the last entry wins and the earlier one is forgotten, so the
        // comparison is decided by the final spelling alone.
        val repeated = "{\"sha256\":\"$otherSha256\",\"sha256\":\"$sha256\"}"
        assertEquals(
            mapOf("sha256" to sha256),
            TransferHashVerificationPolicy.normalizedHashMap(repeated)
        )
        assertTrue(
            TransferHashVerificationPolicy.hashesMatchWhenComparable(repeated, sha256)!!
        )
        assertFalse(
            TransferHashVerificationPolicy.hashesMatchWhenComparable(
                "{\"sha256\":\"$sha256\",\"sha256\":\"$otherSha256\"}", sha256
            )!!
        )
    }

    @Test
    fun oneMismatchingCommonAlgorithmFailsEvenIfAnotherMatches() {
        val source = "{\"md5\":\"$md5\",\"sha256\":\"$sha256\"}"
        val destination = "{\"md5\":\"${"0".repeat(32)}\",\"sha256\":\"$sha256\"}"
        assertFalse(
            TransferHashVerificationPolicy.hashesMatchWhenComparable(source, destination)!!
        )
        // A malformed entry on one side does not poison a valid common
        // algorithm: it is ignored and the valid digest decides.
        assertTrue(
            TransferHashVerificationPolicy.hashesMatchWhenComparable(
                "{\"sha256\":\"$md5\",\"md5\":\"$md5\"}", md5
            )!!
        )
    }
}
