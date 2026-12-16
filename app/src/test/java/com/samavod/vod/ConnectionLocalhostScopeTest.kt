package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ConnectionLocalhostScopeTest {
    private val remoteBase = "https://files.example.com"
    private val localBase = "http://localhost:5244"

    @Test fun loopbackHttpSourceWithRemoteBaseIsRejected() {
        assertFalse(Connection.isSecureDownloadUrl(remoteBase, "http://localhost:5244/d/file.mkv"))
        assertFalse(Connection.isSecureDownloadUrl(remoteBase, "http://127.0.0.1:5244/d/file.mkv"))
        try {
            Connection.requireSecureDownloadUrl(remoteBase, "http://localhost:5244/d/file.mkv")
            fail("Expected loopback HTTP with a remote base to be rejected")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().contains("HTTPS"))
        }
    }

    @Test fun loopbackHttpSourceWithLocalBaseIsAccepted() {
        assertTrue(Connection.isSecureDownloadUrl(localBase, "http://localhost:5244/d/file.mkv"))
        assertTrue(Connection.isSecureDownloadUrl("http://127.0.0.1:5244", "http://127.0.0.1:5244/d/file.mkv"))
        assertTrue(Connection.isSecureDownloadUrl(localBase, "http://127.0.0.1:8080/d/file.mkv"))
        Connection.requireSecureDownloadUrl(localBase, "http://localhost:5244/d/file.mkv")
    }

    @Test fun httpsSourceIsAlwaysAccepted() {
        assertTrue(Connection.isSecureDownloadUrl(remoteBase, "https://cdn.example.com/file.mkv"))
        assertTrue(Connection.isSecureDownloadUrl(localBase, "https://cdn.example.com/file.mkv"))
        assertTrue(Connection.isSecureDownloadUrl(remoteBase, "https://localhost:5244/d/file.mkv"))
    }

    @Test fun remoteHttpSourceIsAlwaysRejected() {
        assertFalse(Connection.isSecureDownloadUrl(remoteBase, "http://files.example.com/file.mkv"))
        assertFalse(Connection.isSecureDownloadUrl(localBase, "http://files.example.com/file.mkv"))
        assertFalse(Connection.isSecureDownloadUrl(localBase, "http://192.168.1.5:5244/d/file.mkv"))
    }

    @Test fun loopbackDetectionAndMalformedTargets() {
        assertTrue(Connection.isLoopbackHttpUrl("http://localhost:5244"))
        assertTrue(Connection.isLoopbackHttpUrl("http://127.0.0.1:5244"))
        assertFalse(Connection.isLoopbackHttpUrl("https://localhost:5244"))
        assertFalse(Connection.isLoopbackHttpUrl("http://files.example.com"))
        assertFalse(Connection.isSecureDownloadUrl(remoteBase, "not a url"))
        assertFalse(Connection.isSecureDownloadUrl(remoteBase, "ftp://files.example.com/file"))
    }
}
