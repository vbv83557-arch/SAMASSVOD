package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionTransportSecurityTest {
    @Test fun remoteHttpIsRejected() {
        assertFalse(Connection.isSecureUrl("http://files.example.com"))
        try {
            Connection.requireSecureUrl("http://files.example.com")
            throw AssertionError("Expected remote HTTP to be rejected")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().contains("HTTPS"))
        }
    }

    @Test fun httpsAndLoopbackDevelopmentUrlsAreAccepted() {
        assertTrue(Connection.isSecureUrl("https://files.example.com"))
        assertTrue(Connection.isSecureUrl("http://localhost:5244"))
        assertTrue(Connection.isSecureUrl("http://127.0.0.1:5244"))
        assertTrue(Connection.isSecureUrl("http://[::1]:5244"))
    }

    @Test fun unsupportedSchemesAndMalformedUrlsAreRejected() {
        assertFalse(Connection.isSecureUrl("ftp://files.example.com"))
        assertFalse(Connection.isSecureUrl("not a url"))
    }
}
