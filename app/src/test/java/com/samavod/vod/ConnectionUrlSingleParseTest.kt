package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the single-parse URL validation: same decisions and messages as before. */
class ConnectionUrlSingleParseTest {
    @Test fun acceptedBaseUrlsStillPass() {
        listOf(
            "https://files.example.com",
            "  https://files.example.com/openlist/  ",
            "http://localhost:5244",
            "http://127.0.0.1:5244",
            "http://[::1]:5244",
            "https://files.example.com/a%3Fb%23c"
        ).forEach { Connection.validateBaseUrl(it) }
    }

    @Test fun rejectedBaseUrlsKeepTheirMessages() {
        val https = "OpenList connections must use HTTPS. HTTP is allowed only for localhost."
        listOf(
            "http://files.example.com",
            "not a url",
            "",
            "ftp://files.example.com",
            "http://192.168.1.10:5244"
        ).forEach { value ->
            val error = assertThrows(IllegalArgumentException::class.java) {
                Connection.validateBaseUrl(value)
            }
            assertEquals(https, error.message)
        }
        assertTrue(assertThrows(IllegalArgumentException::class.java) {
            Connection.validateBaseUrl("https://user:secret@files.example.com")
        }.message!!.contains("userinfo"))
        assertTrue(assertThrows(IllegalArgumentException::class.java) {
            Connection.validateBaseUrl("https://files.example.com?token=abc")
        }.message!!.contains("query string"))
        assertTrue(assertThrows(IllegalArgumentException::class.java) {
            Connection.validateBaseUrl("https://files.example.com#section")
        }.message!!.contains("fragment"))
    }

    @Test fun downloadUrlDecisionsAreUnchanged() {
        assertTrue(Connection.isSecureDownloadUrl("https://files.example.com", "https://cdn.example.com/a.mp4"))
        assertTrue(Connection.isSecureDownloadUrl("http://localhost:5244", "http://localhost:5244/a.mp4"))
        assertTrue(Connection.isSecureDownloadUrl("http://127.0.0.1:5244", "http://[::1]:5244/a.mp4"))
        assertFalse(Connection.isSecureDownloadUrl("https://files.example.com", "http://localhost:5244/a.mp4"))
        assertFalse(Connection.isSecureDownloadUrl("http://localhost:5244", "http://files.example.com/a.mp4"))
        assertFalse(Connection.isSecureDownloadUrl("not a url", "http://localhost:5244/a.mp4"))
        assertFalse(Connection.isSecureDownloadUrl("https://files.example.com", "not a url"))
    }
}
