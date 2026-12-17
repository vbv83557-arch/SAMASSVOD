package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DuplicateDetectionEngineTest {
    private fun file(name: String, path: String, size: Long, hash: String? = null, directory: Boolean = false) =
        FileItem(name, path, directory, size, "2026-01-01T00:00:00Z", hash = hash)

    @Test
    fun hashMatchWinsOverNameAndSizeAndDifferentNamesAreGrouped() {
        val hash = "a".repeat(64)
        val result = DuplicateDetectionEngine().scan(listOf(
            file("one.mkv", "/one.mkv", 100, hash),
            file("renamed.mkv", "/renamed.mkv", 100, hash),
        ))

        assertEquals(DuplicateScanStatus.COMPLETED, result.status)
        assertEquals(1, result.groups.size)
        assertEquals(DuplicateMatchLevel.HASH, result.groups.single().level)
    }

    @Test
    fun equivalentRawAndStructuredHashesUseOneCanonicalHashGroup() {
        val digest = "b".repeat(64)
        val result = DuplicateDetectionEngine().scan(listOf(
            file("one.bin", "/one.bin", 100, digest.uppercase()),
            file("two.bin", "/two.bin", 101, "{\"algorithm\":\"SHA256\",\"digest\":\"$digest\"}"),
            file("three.bin", "/three.bin", 102, "sha256:$digest"),
        ))

        assertEquals(1, result.groups.size)
        assertEquals(DuplicateMatchLevel.HASH, result.groups.single().level)
        assertEquals(3, result.groups.single().items.size)
    }

    @Test
    fun rawMd5AndSha1DigestsReuseTheStructuredAlgorithmForm() {
        val md5 = "e".repeat(32)
        val sha1 = "f".repeat(40)
        val result = DuplicateDetectionEngine().scan(listOf(
            file("md5-raw.bin", "/md5-raw.bin", 10, md5.uppercase()),
            file("md5-json.bin", "/md5-json.bin", 11, "{\"md5\":\"$md5\"}"),
            file("md5-text.bin", "/md5-text.bin", 12, "MD5:$md5"),
            file("sha1-raw.bin", "/sha1-raw.bin", 20, sha1),
            file("sha1-json.bin", "/sha1-json.bin", 21, "{\"algorithm\":\"SHA1\",\"digest\":\"$sha1\"}"),
        ))

        assertEquals(DuplicateScanStatus.COMPLETED, result.status)
        assertEquals(2, result.groups.size)
        assertTrue(result.groups.all { it.level == DuplicateMatchLevel.HASH })
        assertEquals(listOf(3, 2), result.groups.map { it.items.size }.sortedDescending())
        assertTrue(result.groups.any { it.confidenceLabel == "hash:md5:$md5" })
        assertTrue(result.groups.any { it.confidenceLabel == "hash:sha1:$sha1" })
    }

    @Test
    fun duplicateHashKeyUnifiesSpellingsAndRejectsPlaceholders() {
        val digest = "c".repeat(64)
        val key = DuplicateDetectionEngine.duplicateHashKey(digest.uppercase())
        assertEquals(key, DuplicateDetectionEngine.duplicateHashKey("sha256:$digest"))
        assertEquals(key, DuplicateDetectionEngine.duplicateHashKey("{\"algorithm\":\"SHA256\",\"digest\":\"$digest\"}"))
        assertEquals("custom-id", DuplicateDetectionEngine.duplicateHashKey(" Custom-ID "))
        assertNull(DuplicateDetectionEngine.duplicateHashKey("null"))
        assertNull(DuplicateDetectionEngine.duplicateHashKey("{}"))
        assertNull(DuplicateDetectionEngine.duplicateHashKey("  "))
        assertNull(DuplicateDetectionEngine.duplicateHashKey(null))
    }

    @Test
    fun nameAndSizeIsOnlyAWeakCandidateAndNameAloneDoesNotMatch() {
        val result = DuplicateDetectionEngine().scan(listOf(
            file("Movie.mkv", "/a/Movie.mkv", 100),
            file("Movie (1).mkv", "/b/Movie (1).mkv", 100),
            file("Movie.mkv", "/c/Movie.mkv", 101),
        ))

        assertEquals(1, result.groups.size)
        assertEquals(DuplicateMatchLevel.NAME_AND_SIZE, result.groups.single().level)
        assertEquals(2, result.groups.single().items.size)
    }

    @Test
    fun sizeOnlyCandidateIsReportedAsWeakEvidenceNotProof() {
        val result = DuplicateDetectionEngine().scan(listOf(
            file("first.bin", "/first.bin", 200),
            file("different.bin", "/different.bin", 200),
        ))

        assertEquals(1, result.groups.size)
        assertEquals(DuplicateMatchLevel.SIZE_ONLY, result.groups.single().level)
        assertTrue(result.groups.single().confidenceLabel.startsWith("size:"))
    }

    @Test
    fun directoriesAreNotScannedOrGrouped() {
        val result = DuplicateDetectionEngine().scan(listOf(
            file("Folder", "/a", 0, directory = true),
            file("Folder", "/b", 0, directory = true),
        ))

        assertEquals(0, result.groups.size)
        assertEquals(0, result.scannedFiles)
    }

    @Test
    fun cancellationReturnsNoPartialGroupsAndTruthfulStatus() {
        var checks = 0
        val result = DuplicateDetectionEngine().scan(
            listOf(file("a", "/a", 1), file("b", "/b", 1)),
            isCancelled = { ++checks > 1 },
        )

        assertEquals(DuplicateScanStatus.CANCELLED, result.status)
        assertTrue(result.groups.isEmpty())
        assertEquals(1, result.scannedFiles)
    }

    @Test
    fun cancellationDuringGroupingReturnsCancelledWithoutPartialGroups() {
        val firstHash = "c".repeat(64)
        val secondHash = "d".repeat(64)
        var checks = 0
        val result = DuplicateDetectionEngine().scan(
            listOf(
                file("a.bin", "/a.bin", 1, firstHash),
                file("b.bin", "/b.bin", 1, firstHash),
                file("c.bin", "/c.bin", 2, secondHash),
                file("d.bin", "/d.bin", 2, secondHash),
            ),
            isCancelled = { ++checks > 4 },
        )

        assertEquals(DuplicateScanStatus.CANCELLED, result.status)
        assertTrue(result.groups.isEmpty())
        assertEquals(4, result.scannedFiles)
    }

    @Test
    fun providerFailureReturnsFailureAndScannedCount() {
        val source = object : Iterable<FileItem> {
            override fun iterator(): Iterator<FileItem> = object : Iterator<FileItem> {
                private var index = 0
                override fun hasNext(): Boolean {
                    if (index == 1) throw IllegalStateException("permission denied")
                    return index < 2
                }
                override fun next(): FileItem = file("item$index", "/item$index", 1).also { index++ }
            }
        }

        val result = DuplicateDetectionEngine().scan(source)

        assertEquals(DuplicateScanStatus.FAILED, result.status)
        assertEquals(1, result.scannedFiles)
        assertTrue(result.errorMessage!!.contains("permission denied"))
        assertTrue(result.groups.isEmpty())
    }
}
