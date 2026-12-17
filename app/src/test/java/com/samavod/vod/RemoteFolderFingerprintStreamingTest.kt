package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** P0-04: streamed fingerprint must equal the previous material hash exactly. */
class RemoteFolderFingerprintStreamingTest {
    private fun item(
        path: String,
        name: String,
        size: Long,
        modified: String,
        hash: String? = null,
        directory: Boolean = false
    ) = FileItem(name, path, directory, size, modified, hash = hash)

    @Test
    fun matchesPreviousMaterialHashVector() {
        // SHA-256 of the old joined material for these two rows, sorted by path.
        val items = listOf(
            item("/b.mkv", "b.mkv", 200, "2026-01-02"),
            item("/a.mkv", "a.mkv", 100, "2026-01-01", hash = "hash1")
        )
        assertEquals(
            "d317ce55fa479475758dd24600cb98ffc9c9ac456e90b03bfc1a7a740017d088",
            remoteFolderFingerprint(items)
        )
        // Input order does not matter; sorting by path decides.
        assertEquals(remoteFolderFingerprint(items), remoteFolderFingerprint(items.reversed()))
    }

    @Test
    fun emptyFolderAndArabicNamesHashAsBefore() {
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            remoteFolderFingerprint(emptyList())
        )
        assertEquals(
            "e7e0dba34f42bc3b4ba304a47374d2c9fc67d9237128b0384e2aecf9deb6599d",
            remoteFolderFingerprint(
                listOf(item("/مسلسلات/حلقة.mkv", "حلقة.mkv", 123, "2026-01-01"))
            )
        )
    }

    @Test
    fun anyFieldChangeChangesFingerprint() {
        val base = item("/a.mkv", "a.mkv", 100, "2026-01-01", hash = "h")
        val baseFingerprint = remoteFolderFingerprint(listOf(base))
        assertNotEquals(baseFingerprint, remoteFolderFingerprint(listOf(base.copy(size = 101))))
        assertNotEquals(baseFingerprint, remoteFolderFingerprint(listOf(base.copy(modified = "2026-01-02"))))
        assertNotEquals(baseFingerprint, remoteFolderFingerprint(listOf(base.copy(hash = null))))
        assertNotEquals(baseFingerprint, remoteFolderFingerprint(listOf(base.copy(isDirectory = true))))
        assertNotEquals(baseFingerprint, remoteFolderFingerprint(listOf(base.copy(name = "renamed.mkv"))))
    }

    @Test
    fun duplicatePathsKeepStableRowOrder() {
        val first = item("/same.mkv", "first.mkv", 1, "2026-01-01")
        val second = item("/same.mkv", "second.mkv", 2, "2026-01-01")
        // Stable sort by path kept the original row order for equal paths.
        assertNotEquals(
            remoteFolderFingerprint(listOf(first, second)),
            remoteFolderFingerprint(listOf(second, first))
        )
    }

    @Test
    fun largeFolderProducesStableHexDigest() {
        val items = (1..5_000).map { index ->
            item("/Series/ep-$index.mkv", "ep-$index.mkv", index.toLong(), "2026-01-01")
        }
        val fingerprint = remoteFolderFingerprint(items)
        assertEquals(64, fingerprint.length)
        assertEquals(fingerprint, remoteFolderFingerprint(items.reversed()))
    }
}
