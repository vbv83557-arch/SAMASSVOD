package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15 gap 41 (named extension after the six of map 262): deep edges of
 * [DuplicateDetectionEngine] beyond DuplicateDetectionEngineTest — hash
 * spellings the canonicaliser does and does not recognise, copy-suffix name
 * canonicalisation, identity de-duplication, overlap between evidence
 * levels, and failure/cancellation edges. The five defects this file
 * originally pinned are fixed; the assertions below pin the corrected
 * behaviour.
 */
class DuplicateDetectionEngineDeepTest {

    private fun file(name: String, path: String, size: Long, hash: String? = null) =
        FileItem(name, path, false, size, "2026-01-01T00:00:00Z", hash = hash)

    @Test
    fun rawSha512AndOddLengthDigestsGetLengthDerivedLabels() {
        val sha512 = "b".repeat(128)
        val odd = "c".repeat(48)
        val result = DuplicateDetectionEngine().scan(listOf(
            file("a.bin", "/a.bin", 1, sha512.uppercase()),
            file("b.bin", "/b.bin", 2, sha512),
            file("c.bin", "/c.bin", 3, odd),
            file("d.bin", "/d.bin", 4, odd.uppercase()),
        ))

        assertEquals(2, result.groups.size)
        assertTrue(result.groups.all { it.level == DuplicateMatchLevel.HASH })
        assertTrue(result.groups.any { it.confidenceLabel == "hash:sha512:$sha512" })
        // A 48-hex raw digest matches no known algorithm length.
        assertTrue(result.groups.any { it.confidenceLabel == "hash:digest:$odd" })
    }

    @Test
    fun sha512PrefixedAndJsonSpellingsAreRecognisedAsHashEvidence() {
        // Fixed: sha512 is a named algorithm like the others, so its
        // prefixed/JSON spellings group with the raw spelling.
        val sha512 = "b".repeat(128)
        val key = "sha512:$sha512"
        assertEquals(key, DuplicateDetectionEngine.canonicalHash("sha512:$sha512"))
        assertEquals(key, DuplicateDetectionEngine.canonicalHash("SHA512=${sha512.uppercase()}"))
        assertEquals(key, DuplicateDetectionEngine.canonicalHash("{\"sha512\":\"$sha512\"}"))
        assertEquals(
            key,
            DuplicateDetectionEngine.canonicalHash(
                "{\"algorithm\":\"sha512\",\"digest\":\"$sha512\"}"
            )
        )
        assertEquals(
            key,
            DuplicateDetectionEngine.canonicalHash(
                "{\"algorithm\":\"SHA512\",\"value\":\"$sha512\"}"
            )
        )
        // A sha512 label on a wrong-length digest is not accepted.
        assertNull(DuplicateDetectionEngine.canonicalHash("sha512:" + "b".repeat(64)))
        assertNull(
            DuplicateDetectionEngine.canonicalHash(
                "{\"algorithm\":\"sha512\",\"digest\":\"" + "b".repeat(127) + "\"}"
            )
        )

        val result = DuplicateDetectionEngine().scan(listOf(
            file("same.bin", "/a/same.bin", 10, "sha512:$sha512"),
            file("same.bin", "/b/same.bin", 10, sha512),
        ))
        assertEquals(1, result.groups.size)
        assertEquals(DuplicateMatchLevel.HASH, result.groups.single().level)
    }

    @Test
    fun hashSpellingEdgesEqualsSignSpacingValueKeyAndFieldOrder() {
        val digest = "a".repeat(64)
        val key = "sha256:$digest"
        assertEquals(key, DuplicateDetectionEngine.canonicalHash("sha256=$digest"))
        assertEquals(key, DuplicateDetectionEngine.canonicalHash(" sha256 : $digest "))
        assertEquals(
            key,
            DuplicateDetectionEngine.canonicalHash(
                "{\"algorithm\":\"sha256\",\"size\":5,\"value\":\"$digest\"}"
            )
        )
        assertEquals("hash:$digest", DuplicateDetectionEngine.canonicalHash("HASH:$digest"))
        // Digest before algorithm is not recognised.
        assertNull(
            DuplicateDetectionEngine.canonicalHash(
                "{\"digest\":\"$digest\",\"algorithm\":\"sha256\"}"
            )
        )
        // Trailing junk after a prefixed digest is not recognised either.
        assertNull(DuplicateDetectionEngine.canonicalHash("sha256:${digest}extra"))
        assertNull(DuplicateDetectionEngine.canonicalHash("x$digest"))
    }

    @Test
    fun algorithmLabelIsNotTrustedWhenDigestLengthDisagrees() {
        // Fixed: a named algorithm whose standard length disagrees with
        // the digest is not hash evidence under either label.
        val digest = "d".repeat(64)
        assertNull(DuplicateDetectionEngine.canonicalHash("md5:$digest"))
        assertNull(DuplicateDetectionEngine.canonicalHash("sha1:$digest"))
        assertNull(DuplicateDetectionEngine.canonicalHash("sha256:" + "d".repeat(32)))
        assertNull(
            DuplicateDetectionEngine.canonicalHash(
                "{\"md5\":\"$digest\"}"
            )
        )
        assertNull(
            DuplicateDetectionEngine.canonicalHash(
                "{\"algorithm\":\"sha256\",\"digest\":\"" + "d".repeat(40) + "\"}"
            )
        )
        // Correct lengths keep working, and the generic "hash" label
        // has no standard length to disagree with.
        assertEquals(
            "md5:" + "d".repeat(32),
            DuplicateDetectionEngine.canonicalHash("md5:" + "d".repeat(32))
        )
        assertEquals(
            "sha1:" + "d".repeat(40),
            DuplicateDetectionEngine.canonicalHash("sha1:" + "d".repeat(40))
        )
        assertEquals("hash:$digest", DuplicateDetectionEngine.canonicalHash("hash:$digest"))

        val result = DuplicateDetectionEngine().scan(listOf(
            file("a.bin", "/a.bin", 1, "md5:$digest"),
            file("b.bin", "/b.bin", 2, "sha256:$digest"),
        ))
        assertTrue(result.groups.isEmpty())
    }

    @Test
    fun duplicateHashKeyPlaceholdersAreRejectedInAnyCaseOrSpacing() {
        // Fixed: placeholders are rejected after trimming, without case
        // sensitivity, so unrelated files storing "NULL" or "{ }" never
        // count as one hash group.
        assertNull(DuplicateDetectionEngine.duplicateHashKey("NULL"))
        assertNull(DuplicateDetectionEngine.duplicateHashKey(" Null "))
        assertNull(DuplicateDetectionEngine.duplicateHashKey("{ }"))
        assertNull(DuplicateDetectionEngine.duplicateHashKey(" null "))
        assertNull(DuplicateDetectionEngine.duplicateHashKey(" {} "))
        assertNull(DuplicateDetectionEngine.duplicateHashKey("{  }"))
        assertNull(DuplicateDetectionEngine.canonicalHash("NULL"))
        assertNull(DuplicateDetectionEngine.canonicalHash("{ }"))
        // Near-placeholders are still ordinary legacy keys.
        assertEquals("nullx", DuplicateDetectionEngine.duplicateHashKey(" Nullx "))
        assertEquals("{x}", DuplicateDetectionEngine.duplicateHashKey("{x}"))
    }

    @Test
    fun copySuffixVariantsCanonicaliseToTheOriginalName() {
        val variants = listOf(
            "Movie copy.mkv", "Movie copy 2.mkv", "Movie [copy].mkv",
            "Movie-copy.mkv", "Movie_copy2.mkv", "Movie (12).mkv",
        )
        for (variant in variants) {
            val result = DuplicateDetectionEngine().scan(listOf(
                file("Movie.mkv", "/a/Movie.mkv", 100),
                file(variant, "/b/$variant", 100),
            ))
            assertEquals(variant, 1, result.groups.size)
            assertEquals(variant, DuplicateMatchLevel.NAME_AND_SIZE, result.groups.single().level)
        }
        // Only one suffix is stripped, and a suffix before a double
        // extension is not stripped at all.
        val doubleSuffix = DuplicateDetectionEngine().scan(listOf(
            file("Movie.mkv", "/a/Movie.mkv", 100),
            file("Movie (1) (2).mkv", "/b/Movie (1) (2).mkv", 100),
        ))
        assertEquals(DuplicateMatchLevel.SIZE_ONLY, doubleSuffix.groups.single().level)
        val doubleExtension = DuplicateDetectionEngine().scan(listOf(
            file("archive.tar.gz", "/a/archive.tar.gz", 100),
            file("archive copy.tar.gz", "/b/archive copy.tar.gz", 100),
        ))
        assertEquals(DuplicateMatchLevel.SIZE_ONLY, doubleExtension.groups.single().level)
    }

    @Test
    fun nameWhitespaceCollapsesButCopycatIsNotACopySuffix() {
        val spaced = DuplicateDetectionEngine().scan(listOf(
            file("My  Movie\tName.mkv", "/a/x.mkv", 100),
            file("my movie name.mkv", "/b/x.mkv", 100),
        ))
        assertEquals(DuplicateMatchLevel.NAME_AND_SIZE, spaced.groups.single().level)

        val copycat = DuplicateDetectionEngine().scan(listOf(
            file("Movie.mkv", "/a/Movie.mkv", 100),
            file("Movie copycat.mkv", "/b/Movie copycat.mkv", 100),
        ))
        assertEquals(DuplicateMatchLevel.SIZE_ONLY, copycat.groups.single().level)
    }

    @Test
    fun sameIdentityTwiceNeverFormsAGroupButAccountIdentityDoes() {
        val hash = "e".repeat(64)
        val samePath = DuplicateDetectionEngine().scan(listOf(
            file("a.bin", "/same/a.bin", 10, hash),
            file("a.bin", "/same/a.bin", 10, hash),
        ))
        assertEquals(2, samePath.scannedFiles)
        assertTrue(samePath.groups.isEmpty())

        // The same path on two accounts is two entries when the caller
        // supplies account + path identity, as the KDoc requires. The
        // identity lambda alternates accounts deterministically; it is
        // consulted once per file per evidence pass, and the hash pass
        // runs first, so the pair splits there.
        var call = 0
        val split = DuplicateDetectionEngine().scan(
            listOf(
                file("a.bin", "/same/a.bin", 10, hash),
                file("a.bin", "/same/a.bin", 10, hash),
            ),
            identity = { "account${call++ % 2}:/same/a.bin" },
        )
        assertEquals(1, split.groups.size)
        assertEquals(DuplicateMatchLevel.HASH, split.groups.single().level)
    }

    @Test
    fun strongerEvidenceConsumesItemsBeforeWeakerLevels() {
        val hash = "f".repeat(64)
        val result = DuplicateDetectionEngine().scan(listOf(
            file("a.bin", "/a.bin", 100, hash),
            file("b.bin", "/b.bin", 100, hash),
            // Same size as the hash pair: already used, so no size group
            // may pull a/b back in; c alone forms nothing.
            file("c.bin", "/c.bin", 100),
            file("d.bin", "/d.bin", 200),
            file("e.bin", "/e.bin", 200),
        ))

        assertEquals(2, result.groups.size)
        assertEquals(DuplicateMatchLevel.HASH, result.groups[0].level)
        assertEquals(listOf("/a.bin", "/b.bin"), result.groups[0].items.map { it.path })
        assertEquals(DuplicateMatchLevel.SIZE_ONLY, result.groups[1].level)
        assertEquals(listOf("/d.bin", "/e.bin"), result.groups[1].items.map { it.path })
    }

    @Test
    fun zeroAndNegativeSizesStillFormSizeOnlyGroups() {
        // Pinned as-is: size evidence has no positivity floor, so empty
        // (or corrupt negative-size) files group as weak candidates.
        val result = DuplicateDetectionEngine().scan(listOf(
            file("empty-a.bin", "/empty-a.bin", 0),
            file("empty-b.bin", "/empty-b.bin", 0),
            file("neg-a.bin", "/neg-a.bin", -5),
            file("neg-b.bin", "/neg-b.bin", -5),
        ))

        assertEquals(2, result.groups.size)
        assertTrue(result.groups.all { it.level == DuplicateMatchLevel.SIZE_ONLY })
        assertTrue(result.groups.any { it.confidenceLabel == "size: 0 bytes" })
        assertTrue(result.groups.any { it.confidenceLabel == "size: -5 bytes" })
    }

    @Test
    fun cancellationBeforeFirstItemScansNothing() {
        val result = DuplicateDetectionEngine().scan(
            listOf(file("a.bin", "/a.bin", 1)),
            isCancelled = { true },
        )
        assertEquals(DuplicateScanStatus.CANCELLED, result.status)
        assertEquals(0, result.scannedFiles)
        assertTrue(result.groups.isEmpty())
        assertNull(result.errorMessage)
    }

    @Test
    fun iteratorCreationFailureAndNullMessageFailureAreReported() {
        val broken = object : Iterable<FileItem> {
            override fun iterator(): Iterator<FileItem> =
                throw IllegalStateException("no provider")
        }
        val failed = DuplicateDetectionEngine().scan(broken)
        assertEquals(DuplicateScanStatus.FAILED, failed.status)
        assertEquals(0, failed.scannedFiles)
        assertEquals("no provider", failed.errorMessage)

        val silent = object : Iterable<FileItem> {
            override fun iterator(): Iterator<FileItem> = object : Iterator<FileItem> {
                override fun hasNext(): Boolean = throw RuntimeException()
                override fun next(): FileItem = file("x", "/x", 1)
            }
        }
        val silentFailed = DuplicateDetectionEngine().scan(silent)
        assertEquals(DuplicateScanStatus.FAILED, silentFailed.status)
        assertEquals("Could not read files", silentFailed.errorMessage)
    }

    @Test
    fun throwingCancellationCheckFailsDuringReadAndDuringGrouping() {
        // Fixed: a throwing isCancelled is caught as FAILED during
        // grouping exactly as during reading; it never escapes scan().
        var readChecks = 0
        val duringRead = DuplicateDetectionEngine().scan(
            listOf(file("a.bin", "/a.bin", 1), file("b.bin", "/b.bin", 1)),
            isCancelled = {
                if (++readChecks > 1) throw IllegalStateException("cancel check broke")
                false
            },
        )
        assertEquals(DuplicateScanStatus.FAILED, duringRead.status)
        assertEquals(1, duringRead.scannedFiles)

        val hash = "a".repeat(64)
        var groupChecks = 0
        val duringGrouping = DuplicateDetectionEngine().scan(
            listOf(
                file("a.bin", "/a.bin", 1, hash),
                file("b.bin", "/b.bin", 1, hash),
            ),
            isCancelled = {
                // Two read checks pass; the grouping check throws.
                if (++groupChecks > 2) throw IllegalStateException("cancel check broke")
                false
            },
        )
        assertEquals(DuplicateScanStatus.FAILED, duringGrouping.status)
        assertEquals(2, duringGrouping.scannedFiles)
        assertTrue(duringGrouping.groups.isEmpty())
        assertEquals("cancel check broke", duringGrouping.errorMessage)
    }

    @Test
    fun groupOrderIsFirstSeenKeyOrderAndItemOrderIsInputOrder() {
        val first = "1".repeat(64)
        val second = "2".repeat(64)
        val result = DuplicateDetectionEngine().scan(listOf(
            file("s1.bin", "/s1.bin", 1, second),
            file("f1.bin", "/f1.bin", 2, first),
            file("s2.bin", "/s2.bin", 3, second),
            file("f2.bin", "/f2.bin", 4, first),
        ))

        assertEquals(2, result.groups.size)
        assertEquals(listOf("/s1.bin", "/s2.bin"), result.groups[0].items.map { it.path })
        assertEquals(listOf("/f1.bin", "/f2.bin"), result.groups[1].items.map { it.path })
    }
}
