package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test
import java.security.MessageDigest
import kotlin.random.Random

class BackupSha256HexTest {
    private fun legacy(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    @Test fun knownVectorsAndEmptyInput() {
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            backupSha256Hex("")
        )
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            backupSha256Hex("abc")
        )
    }

    @Test fun arabicEmojiAndChunkBoundariesMatchLegacy() {
        // Surrogate pairs straddling the 8192-char chunk boundary must not be
        // split, or the digest input would differ from the legacy encoding.
        val boundary = "a".repeat(8191) + "🎬" + "b".repeat(9000) + "🎬"
        assertEquals(legacy(boundary), backupSha256Hex(boundary))
        val arabic = "نسخة احتياطية ".repeat(3000)
        assertEquals(legacy(arabic), backupSha256Hex(arabic))
    }

    @Test fun randomStringsMatchLegacy() {
        val random = Random(35)
        val alphabet = "abcXYZ012 {}[]\":,./-_éü🎬🍿مسلسل"
        repeat(200) {
            val length = random.nextInt(0, 20_000)
            val value = buildString {
                repeat(length) { append(alphabet[random.nextInt(alphabet.length)]) }
            }
            assertEquals(legacy(value), backupSha256Hex(value))
        }
    }
}
