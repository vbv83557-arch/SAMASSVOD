package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 3 task 3: `http://[::1]` is accepted as loopback under a literal allowlist.
 * Link-local, unspecified and ULA IPv6 addresses stay rejected, and the expanded
 * form of ::1 is not accepted (literal strings only). Device verification NOT_RUN.
 */
class ConnectionIpv6LoopbackTest {
    @Test fun ipv6LoopbackHttpIsAccepted() {
        assertTrue(Connection.isSecureUrl("http://[::1]:5244"))
        assertTrue(Connection.isLoopbackHttpUrl("http://[::1]:5244"))
        assertTrue(Connection.isLoopbackHost("::1"))
        assertTrue(Connection.isLoopbackHost("[::1]"))
        Connection.requireSecureUrl("http://[::1]:5244")
    }

    @Test fun ipv6LoopbackDownloadFollowsLocalhostScope() {
        assertTrue(Connection.isSecureDownloadUrl("http://[::1]:5244", "http://[::1]:5244/d/file.mkv"))
        assertTrue(Connection.isSecureDownloadUrl("http://localhost:5244", "http://[::1]:5244/d/file.mkv"))
        assertFalse(Connection.isSecureDownloadUrl("https://files.example.com", "http://[::1]:5244/d/file.mkv"))
    }

    @Test fun nonLoopbackIpv6HttpIsRejected() {
        assertFalse(Connection.isSecureUrl("http://[fe80::1]:5244"))
        assertFalse(Connection.isSecureUrl("http://[::]:5244"))
        assertFalse(Connection.isSecureUrl("http://[fd00::1]:5244"))
        assertFalse(Connection.isLoopbackHttpUrl("http://[fe80::1]:5244"))
        assertFalse(Connection.isLoopbackHttpUrl("http://[::]:5244"))
        assertFalse(Connection.isLoopbackHttpUrl("http://[fd00::1]:5244"))
        assertFalse(Connection.isSecureDownloadUrl("http://[::1]:5244", "http://[fe80::1]:5244/d/file.mkv"))
    }

    @Test fun expandedAndZoneFormsAreNotLiteralAllowlist() {
        assertFalse(Connection.isLoopbackHost("0:0:0:0:0:0:0:1"))
        assertFalse(Connection.isSecureUrl("http://[0:0:0:0:0:0:0:1]:5244"))
        assertFalse(Connection.isLoopbackHost("fe80::1%lo"))
    }

    @Test fun existingLoopbackFormsStillAccepted() {
        assertTrue(Connection.isSecureUrl("http://localhost:5244"))
        assertTrue(Connection.isSecureUrl("http://127.0.0.1:5244"))
        assertFalse(Connection.isSecureUrl("http://192.168.1.5:5244"))
    }
}
