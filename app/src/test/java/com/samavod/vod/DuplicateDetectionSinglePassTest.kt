package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DuplicateDetectionSinglePassTest {
    private fun file(name: String, path: String, size: Long, hash: String? = null) =
        FileItem(name, path, false, size, "2026-01-01T00:00:00Z", hash = hash)

    @Test
    fun identityIsComputedAtMostOncePerFilePerEvidencePass() {
        var identityCalls = 0
        val hash = "a".repeat(64)
        val items = listOf(
            file("one.mkv", "/one.mkv", 100, hash),
            file("renamed.mkv", "/renamed.mkv", 100, hash),
            file("other.mkv", "/other.mkv", 200),
        )
        val result = DuplicateDetectionEngine().scan(items, identity = { item ->
            identityCalls++
            "account\u0000https://example.invalid\u0000" + item.path
        })
        assertEquals(1, result.groups.size)
        assertEquals(DuplicateMatchLevel.HASH, result.groups.single().level)
        // Three evidence passes over three files is the ceiling; the previous
        // filter/distinct/map pipeline recomputed identities inside each pass.
        assertTrue("identityCalls=$identityCalls", identityCalls <= items.size * 3)
    }

    @Test
    fun repeatedIdentityCollapsesAndGroupOrderIsFirstSeen() {
        val result = DuplicateDetectionEngine().scan(
            listOf(
                file("b.bin", "/b.bin", 10),
                file("a.bin", "/a.bin", 20),
                file("b.bin", "/b.bin", 10),
                file("c.bin", "/c.bin", 10),
                file("d.bin", "/d.bin", 20),
            )
        )
        // Size-only groups keep first-seen key order (10 before 20) and the
        // repeated /b.bin identity appears once inside its group.
        assertEquals(listOf("size: 10 bytes", "size: 20 bytes"), result.groups.map { it.confidenceLabel })
        assertEquals(listOf("/b.bin", "/c.bin"), result.groups[0].items.map { it.path })
        assertEquals(listOf("/a.bin", "/d.bin"), result.groups[1].items.map { it.path })
    }

    @Test
    fun largeLibraryWithoutDuplicatesScansCleanly() {
        val items = (1..1_000).map { file("file$it.bin", "/file$it.bin", it.toLong()) }
        val result = DuplicateDetectionEngine().scan(items)
        assertEquals(DuplicateScanStatus.COMPLETED, result.status)
        assertEquals(1_000, result.scannedFiles)
        assertTrue(result.groups.isEmpty())
    }
}
