package com.samavod.vod

import org.junit.Assert.assertEquals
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
        assertEquals(2, result.scannedFiles)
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
