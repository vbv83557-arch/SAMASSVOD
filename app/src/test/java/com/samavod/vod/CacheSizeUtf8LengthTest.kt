package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class CacheSizeUtf8LengthTest {
    @Test fun countsAsciiArabicAndEmojiLikeToByteArray() {
        val samples = listOf(
            "",
            "account:test:/",
            "مسلسل تركي",
            "🎬🍿",
            "aé€🎬b",
            "{\"value\":\"حلقة\",\"expires\":123}"
        )
        for (sample in samples) {
            assertEquals(
                sample.toByteArray(Charsets.UTF_8).size.toLong(),
                CacheManager.utf8ByteLength(sample)
            )
        }
    }

    @Test fun unpairedSurrogatesCountAsOneReplacementByte() {
        val samples = listOf("\uD83C", "\uDFAC", "a\uD83Cb", "\uDFAC\uD83C", "\uD83C\uD83C\uDFAC")
        for (sample in samples) {
            assertEquals(
                sample.toByteArray(Charsets.UTF_8).size.toLong(),
                CacheManager.utf8ByteLength(sample)
            )
        }
    }

    @Test fun matchesToByteArrayOnRandomizedStrings() {
        val random = Random(27)
        repeat(20_000) {
            val length = random.nextInt(0, 40)
            val text = buildString {
                repeat(length) {
                    when (random.nextInt(5)) {
                        0 -> append(('a'.code + random.nextInt(26)).toChar())
                        1 -> append((0x0600 + random.nextInt(0x100)).toChar())
                        2 -> append((0x0800 + random.nextInt(0x800)).toChar())
                        3 -> appendCodePoint(0x1F300 + random.nextInt(0x200))
                        else -> append((0xD800 + random.nextInt(0x800)).toChar())
                    }
                }
            }
            assertEquals(
                text.toByteArray(Charsets.UTF_8).size.toLong(),
                CacheManager.utf8ByteLength(text)
            )
        }
    }
}
