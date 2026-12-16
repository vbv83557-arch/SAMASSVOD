package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 4 task 5: cleartext rejection for loopback lookalikes. The
 * networkSecurityConfig allows plain HTTP only for literal localhost /
 * 127.0.0.1 / ::1, and Connection.isSecureUrl must enforce the same literal
 * allowlist in code so a lookalike host can never downgrade a connection.
 */
class ConnectionCleartextRejectionTest {

    @Test
    fun loopbackLookalikeHostsAreRejected() {
        assertFalse(Connection.isSecureUrl("http://localhost.evil.example:5244"))
        assertFalse(Connection.isSecureUrl("http://evil-localhost.example:5244"))
        assertFalse(Connection.isSecureUrl("http://sub.localhost:5244"))
        assertFalse(Connection.isSecureUrl("http://127.0.0.1.evil.example:5244"))
    }

    @Test
    fun nonLiteralLoopbackFormsAreRejected() {
        // Alternate encodings of 127.0.0.1 and the unspecified address are
        // not on the literal allowlist, even though some resolvers map
        // them to loopback.
        assertFalse(Connection.isSecureUrl("http://127.1:5244"))
        assertFalse(Connection.isSecureUrl("http://2130706433:5244"))
        assertFalse(Connection.isSecureUrl("http://0.0.0.0:5244"))
        assertFalse(Connection.isSecureUrl("http://[::ffff:127.0.0.1]:5244"))
    }

    @Test
    fun literalLoopbackAndHttpsStayAccepted() {
        assertTrue(Connection.isSecureUrl("http://localhost:5244"))
        assertTrue(Connection.isSecureUrl("http://LOCALHOST:5244"))
        assertTrue(Connection.isSecureUrl("http://127.0.0.1:5244"))
        assertTrue(Connection.isSecureUrl("http://[::1]:5244"))
        assertTrue(Connection.isSecureUrl("https://files.example.com"))
    }

    @Test
    fun lookalikeDownloadTargetsAreRejectedEvenForLocalBase() {
        val localBase = "http://localhost:5244"
        assertFalse(
            Connection.isSecureDownloadUrl(
                localBase, "http://localhost.evil.example:5244/d/file"
            )
        )
        assertFalse(
            Connection.isSecureDownloadUrl(
                localBase, "http://127.1:5244/d/file"
            )
        )
        assertTrue(
            Connection.isSecureDownloadUrl(
                localBase, "http://127.0.0.1:5244/d/file"
            )
        )
    }
}
