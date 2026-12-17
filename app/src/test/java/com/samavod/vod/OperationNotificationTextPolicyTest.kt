package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OperationNotificationTextPolicyTest {
    @Test
    fun onlyFinalNameSegmentIsShown() {
        assertEquals(
            "movie.mkv → backup",
            OperationNotificationTextPolicy.description(
                "/private/family/movie.mkv", "/mnt/secret/backup/", ""
            )
        )
        assertEquals("movie.mkv", OperationNotificationTextPolicy.displayName("movie.mkv"))
        assertEquals("", OperationNotificationTextPolicy.displayName("/"))
        assertEquals("", OperationNotificationTextPolicy.displayName("  "))
    }

    @Test
    fun signedUrlQueryNeverReachesNotification() {
        val text = OperationNotificationTextPolicy.description(
            "https://host.example/d/private/movie.mkv?sign=SECRET#frag", "", ""
        )
        assertEquals("movie.mkv", text)
        assertFalse(text.contains("SECRET"))
        assertFalse(text.contains("host.example"))
    }

    @Test
    fun errorPathsAreShortenedAfterRedaction() {
        val text = OperationNotificationTextPolicy.description(
            "/a/movie.mkv", "",
            "Failed at /private/family/movie.mkv token=abc"
        ) { it.replace("token=abc", "token=[redacted]") }
        assertEquals("movie.mkv • Failed at …/movie.mkv token=[redacted]", text)
        assertFalse(text.contains("/private"))
    }

    @Test
    fun longNamesAreCapped() {
        val name = OperationNotificationTextPolicy.displayName("/x/" + "a".repeat(200))
        assertTrue(name.length <= 80)
        assertTrue(name.endsWith("…"))
    }

    @Test
    fun blankTargetAndErrorAreOmitted() {
        assertEquals(
            "movie.mkv",
            OperationNotificationTextPolicy.description("/a/movie.mkv", " ", " ")
        )
    }
}
