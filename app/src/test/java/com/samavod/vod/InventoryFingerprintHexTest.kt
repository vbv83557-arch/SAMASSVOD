package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.security.MessageDigest
import kotlin.random.Random

class InventoryFingerprintHexTest {
    private fun legacy(item: FileItem, mime: String): String {
        val raw = listOf(
            item.path, item.name, item.isDirectory.toString(), item.size.toString(),
            item.modified, item.hash.orEmpty(), mime
        ).joinToString("\u001f")
        return MessageDigest.getInstance("SHA-256")
            .digest(raw.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    @Test fun matchesLegacyMaterialForSamples() {
        val samples = listOf(
            FileItem("movie.mkv", "/films/movie.mkv", false, 123456789L, "2026-01-01", hash = "abc") to "video/*",
            FileItem("مسلسل", "/مسلسلات/مسلسل", true, 0L, "", hash = null) to "application/octet-stream",
            FileItem("ep.srt", "/s/ep.srt", false, -1L, "x", hash = "") to "text/*"
        )
        samples.forEach { (item, mime) ->
            assertEquals(legacy(item, mime), inventoryFingerprintHex(item, mime))
        }
    }

    @Test fun anyFieldChangeChangesFingerprint() {
        val base = FileItem("a.mkv", "/a.mkv", false, 10L, "t", hash = "h")
        val fp = inventoryFingerprintHex(base, "video/*")
        assertNotEquals(fp, inventoryFingerprintHex(base.copy(size = 11L), "video/*"))
        assertNotEquals(fp, inventoryFingerprintHex(base.copy(hash = null), "video/*"))
        assertNotEquals(fp, inventoryFingerprintHex(base, "text/*"))
    }

    @Test fun matchesLegacyForRandomItems() {
        val random = Random(28)
        val alphabet = "abcXYZ019 /._-مسلسل🎬"
        fun text(max: Int): String = buildString {
            repeat(random.nextInt(max + 1)) { append(alphabet[random.nextInt(alphabet.length)]) }
        }
        repeat(20_000) {
            val item = FileItem(
                name = text(20), path = "/" + text(30),
                isDirectory = random.nextBoolean(),
                size = random.nextLong(-5, 1_000_000_000),
                modified = text(12),
                hash = if (random.nextBoolean()) text(16) else null
            )
            val mime = listOf("video/*", "text/*", "audio/*", "application/octet-stream")[random.nextInt(4)]
            assertEquals(legacy(item, mime), inventoryFingerprintHex(item, mime))
        }
    }
}
