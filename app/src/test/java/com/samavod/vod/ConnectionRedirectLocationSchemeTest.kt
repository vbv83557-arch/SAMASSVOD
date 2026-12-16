package com.samavod.vod

import java.net.URL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 10 task 97: scheme/host/port edge cases for redirect `Location` values.
 *
 * [Connection.resolveRedirectLocation] already rejected blank, fragment-only,
 * whitespace/control-bearing, backslash-bearing and credential-bearing values
 * (batch 8 task 9). This pins the remaining layer: a redirect must never even
 * resolve to a non-HTTP(S) scheme that [URL] happens to parse (`ftp:`,
 * `file:`, `jar:`), to an empty host, or to an out-of-range port, and C1
 * control characters are rejected like C0/DEL. Downgrade and cross-origin
 * gating stay with the call sites ([Connection.sameOrigin] and
 * [Connection.isSecureDownloadUrl]); the last test pins that layering instead
 * of duplicating it in the resolver.
 */
class ConnectionRedirectLocationSchemeTest {

    private fun assertRejected(current: URL, location: String) {
        val error = assertThrows(IllegalStateException::class.java) {
            Connection.resolveRedirectLocation(current, location)
        }
        assertEquals("Invalid redirect Location", error.message)
    }

    @Test fun nonHttpSchemesAreRejectedEvenThoughUrlParsesThem() {
        val current = URL("https://127.0.0.1:8443/start")
        // ftp/file/jar all have java.net.URL handlers, so without an explicit
        // allowlist these resolved successfully and only the call-site gates
        // stopped them. mailto/javascript/data have no handler here and were
        // already rejected as unparseable; same uniform error either way.
        for (location in listOf(
            "ftp://127.0.0.1/file",
            "file:///etc/passwd",
            "jar:file:///tmp/x.jar!/",
            "mailto:someone@example.com",
            "javascript:alert(1)",
            "data:text/plain,hello"
        )) {
            assertRejected(current, location)
        }
    }

    @Test fun emptyHostAndOutOfRangePortsAreRejected() {
        val current = URL("https://127.0.0.1:8443/start")
        for (location in listOf(
            "https:///path",
            "http:///path",
            "//:8080/path",
            "https://127.0.0.1:0/path",
            "https://127.0.0.1:65536/path",
            "https://127.0.0.1:99999/path"
        )) {
            assertRejected(current, location)
        }
        // Boundary ports stay valid.
        assertEquals(
            1,
            Connection.resolveRedirectLocation(current, "https://127.0.0.1:1/path").port
        )
        assertEquals(
            65535,
            Connection.resolveRedirectLocation(current, "https://127.0.0.1:65535/path").port
        )
    }

    @Test fun c1ControlCharactersAreRejected() {
        val current = URL("http://127.0.0.1:8080/start")
        for (location in listOf("/target\u0080", "/target\u0085", "\u009f/target")) {
            assertRejected(current, location)
        }
    }

    @Test fun wellFormedEdgeValuesStillResolve() {
        val current = URL("http://127.0.0.1:8080/dir/start?q=1")
        // Fragment on a real path is kept in the resolved URL (never sent on
        // the wire by HttpURLConnection); only fragment-only is rejected.
        assertEquals(
            "http://127.0.0.1:8080/a#frag",
            Connection.resolveRedirectLocation(current, "/a#frag").toString()
        )
        // Dot segments normalise against the current directory.
        assertEquals(
            "http://127.0.0.1:8080/up",
            Connection.resolveRedirectLocation(current, "../up").toString()
        )
        // Bare "?" keeps the current path with an empty query.
        assertEquals(
            "http://127.0.0.1:8080/dir/start?",
            Connection.resolveRedirectLocation(current, "?").toString()
        )
        // Uppercase scheme/host are accepted; URL lowercases the scheme.
        val upper = Connection.resolveRedirectLocation(current, "HTTPS://127.0.0.1/X")
        assertEquals("https", upper.protocol)
        assertEquals("127.0.0.1", upper.host)
        // Protocol-relative inherits the current scheme, so from an HTTPS
        // page it can never silently downgrade to HTTP.
        val inherited = Connection.resolveRedirectLocation(
            URL("https://127.0.0.1:8443/start"), "//127.0.0.1/other"
        )
        assertEquals("https", inherited.protocol)
    }

    @Test fun downgradeResolvesButCallSiteGatesBlockIt() {
        // The resolver deliberately does not decide origin/security policy:
        // an absolute HTTPS -> HTTP downgrade resolves, and both call-site
        // gates then refuse it (API: same-origin; download: HTTPS-only
        // unless both base and target are loopback HTTP).
        val resolved = Connection.resolveRedirectLocation(
            URL("https://example.com/start"), "http://example.com/next"
        )
        assertEquals("http", resolved.protocol)
        assertFalse(Connection.sameOrigin("https://example.com", resolved.toString()))
        assertFalse(
            Connection.isSecureDownloadUrl("https://example.com", resolved.toString())
        )
        // The one documented exception stays intact: loopback base may
        // redirect within loopback HTTP.
        assertTrue(
            Connection.isSecureDownloadUrl(
                "http://127.0.0.1:8080", "http://127.0.0.1:8080/next"
            )
        )
    }
}
