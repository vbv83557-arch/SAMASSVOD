package com.samavod.vod

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Test

class AccountTokenKeyHexTest {

    @Test fun currentMatchesKnownSha256Vectors() {
        assertEquals(
            "openlist_v2_100680ad546ce6a577f42f52df33b4cfdca756859e664b8d7de329b150d09ce9",
            AccountTokenKey.current("https://example.com")
        )
        assertEquals(
            "openlist_v2_0f144488a426fc02d402f418ee04d763efd86f11e7d2cd34588b28b238300a83",
            AccountTokenKey.current("http://192.168.1.10:5244")
        )
    }

    @Test fun currentMatchesFormatterReferenceForManyUrls() {
        // Reference is the previous implementation: joinToString of
        // "%02x".format(byte) over the SHA-256 of the normalized URL.
        for (index in 0 until 200) {
            val url = "https://host$index.example.com:8443/dav/$index"
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(AccountTokenKey.normalize(url).toByteArray(StandardCharsets.UTF_8))
            val expected = "openlist_v2_" + digest.joinToString("") { "%02x".format(it) }
            assertEquals(expected, AccountTokenKey.current(url))
        }
    }
}
