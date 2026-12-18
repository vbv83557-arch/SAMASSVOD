package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Gap 25 (named extension after map 262's six): the direct
 * [DuplicateDetectionEngine.canonicalHash] identity behind duplicate
 * grouping. The existing tests reach it only through
 * duplicateHashKey/scan; no test called canonicalHash directly, so
 * the raw-length algorithm inference, the accepted prefixed/JSON
 * spellings, and the spellings that are not a digest at all were
 * pinned only indirectly. A wrong identity here groups unrelated
 * files as hash duplicates (the strongest evidence level) or splits
 * one digest into two groups.
 */
class DuplicateCanonicalHashDeepTest {

    private fun hex(length: Int, digit: Char = 'a'): String =
        digit.toString().repeat(length)

    @Test
    fun rawDigestAlgorithmIsInferredFromLengthOnly() {
        assertEquals(
            "md5:" + hex(32, 'b'),
            DuplicateDetectionEngine.canonicalHash(hex(32, 'b'))
        )
        assertEquals(
            "sha1:" + hex(40, 'd'),
            DuplicateDetectionEngine.canonicalHash(hex(40, 'd'))
        )
        assertEquals(
            "sha256:" + hex(64),
            DuplicateDetectionEngine.canonicalHash(hex(64))
        )
        assertEquals(
            "sha512:" + hex(128, 'c'),
            DuplicateDetectionEngine.canonicalHash(hex(128, 'c'))
        )
        // A raw digest of any other accepted length has no known
        // algorithm: it groups under the generic "digest" label,
        // never under a guessed named algorithm.
        assertEquals(
            "digest:" + hex(33, 'e'),
            DuplicateDetectionEngine.canonicalHash(hex(33, 'e'))
        )
        assertEquals(
            "digest:" + hex(96, 'f'),
            DuplicateDetectionEngine.canonicalHash(hex(96, 'f'))
        )
        // Case and padding are spelling, not identity.
        assertEquals(
            "sha256:" + hex(64),
            DuplicateDetectionEngine.canonicalHash("  " + hex(64, 'A') + " ")
        )
    }

    @Test
    fun placeholdersAndNonDigestsAreNotAHashIdentity() {
        assertNull(DuplicateDetectionEngine.canonicalHash(null))
        assertNull(DuplicateDetectionEngine.canonicalHash(""))
        assertNull(DuplicateDetectionEngine.canonicalHash("   "))
        assertNull(DuplicateDetectionEngine.canonicalHash("null"))
        assertNull(DuplicateDetectionEngine.canonicalHash("{}"))
        // An unknown format is not a digest here; duplicateHashKey
        // is the layer that keeps such a key for legacy grouping.
        assertNull(DuplicateDetectionEngine.canonicalHash("Custom-ID"))
        assertNull(DuplicateDetectionEngine.canonicalHash(hex(64, 'g')))
        // Outside the 32..128 digest window, raw or prefixed.
        assertNull(DuplicateDetectionEngine.canonicalHash(hex(31)))
        assertNull(DuplicateDetectionEngine.canonicalHash(hex(129)))
        assertNull(
            DuplicateDetectionEngine.canonicalHash("sha256:" + hex(31))
        )
        assertNull(
            DuplicateDetectionEngine.canonicalHash("sha256:" + hex(129))
        )
    }

    @Test
    fun prefixedSpellingsNormaliseCaseAndSeparator() {
        assertEquals(
            "sha256:" + hex(64),
            DuplicateDetectionEngine.canonicalHash("SHA256=" + hex(64, 'A'))
        )
        assertEquals(
            "sha1:" + hex(40, 'd'),
            DuplicateDetectionEngine.canonicalHash(" sha1 : " + hex(40, 'd'))
        )
        assertEquals(
            "hash:" + hex(32, 'b'),
            DuplicateDetectionEngine.canonicalHash("hash:" + hex(32, 'b'))
        )
        // A named algorithm is trusted only at its standard length:
        // a 64-hex digest labelled md5 is not hash evidence under
        // either label, so it does not group with the same raw digest.
        assertNull(
            DuplicateDetectionEngine.canonicalHash("md5:" + hex(64))
        )
    }

    @Test
    fun prefixedFormIsAnchoredToTheWholeValue() {
        // Leading or trailing junk makes the whole value a
        // non-digest, not a digest with decoration.
        assertNull(
            DuplicateDetectionEngine.canonicalHash("x sha256:" + hex(64))
        )
        assertNull(
            DuplicateDetectionEngine.canonicalHash("sha256:" + hex(64) + "xyz")
        )
    }

    @Test
    fun jsonSpellingsNormaliseAlgorithmAndDigest() {
        assertEquals(
            "sha256:" + hex(64),
            DuplicateDetectionEngine.canonicalHash(
                "{\"algorithm\":\"SHA256\",\"digest\":\"" + hex(64, 'A') + "\"}"
            )
        )
        assertEquals(
            "md5:" + hex(32, 'b'),
            DuplicateDetectionEngine.canonicalHash(
                "{\"algorithm\" : \"md5\" , \"value\" : \"" + hex(32, 'b') + "\"}"
            )
        )
        assertEquals(
            "sha256:" + hex(64),
            DuplicateDetectionEngine.canonicalHash(
                "{\"sha256\":\"" + hex(64) + "\"}"
            )
        )
        assertEquals(
            "hash:" + hex(32, 'b'),
            DuplicateDetectionEngine.canonicalHash(
                "{\"hash\":\"" + hex(32, 'b') + "\"}"
            )
        )
    }

    @Test
    fun jsonDigestBeforeAlgorithmIsNotRecognised() {
        // Documented as-is: the algorithm/digest JSON form is
        // matched in that field order only, so the same object with
        // digest first is not a canonical hash identity.
        assertNull(
            DuplicateDetectionEngine.canonicalHash(
                "{\"digest\":\"" + hex(64) +
                    "\",\"algorithm\":\"sha256\"}"
            )
        )
    }

    @Test
    fun sha512SpellingsGroupWithRawAndJsonIsFoundInsideSurroundingText() {
        // sha512 is a named algorithm: its prefixed and JSON spellings
        // group with the raw 128-hex spelling, at that length only.
        assertEquals(
            "sha512:" + hex(128, 'c'),
            DuplicateDetectionEngine.canonicalHash("sha512:" + hex(128, 'c'))
        )
        assertEquals(
            "sha512:" + hex(128, 'c'),
            DuplicateDetectionEngine.canonicalHash(
                "{\"algorithm\":\"sha512\",\"digest\":\"" +
                    hex(128, 'c') + "\"}"
            )
        )
        assertNull(
            DuplicateDetectionEngine.canonicalHash("sha512:" + hex(64, 'c'))
        )
        // The JSON form is searched, not anchored: surrounding text
        // around the object does not stop the digest being read.
        assertEquals(
            "sha256:" + hex(64),
            DuplicateDetectionEngine.canonicalHash(
                "prefix {\"algorithm\":\"sha256\",\"digest\":\"" +
                    hex(64) + "\"} suffix"
            )
        )
    }
}
