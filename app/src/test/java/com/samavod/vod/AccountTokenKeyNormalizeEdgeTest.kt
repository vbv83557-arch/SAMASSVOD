package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * Item 15 gap 12 (named extension, not from the task-262 map): account
 * identity normalisation edges behind the token key. Two spellings that
 * normalise alike share one stored token; two that differ must never
 * collide into one account's credential slot.
 */
class AccountTokenKeyNormalizeEdgeTest {

    @Test
    fun userInfoQueryAndFragmentKeepAccountsDistinct() {
        val base = "https://example.com/base"
        assertNotEquals(
            AccountTokenKey.current(base),
            AccountTokenKey.current("https://user@example.com/base")
        )
        assertNotEquals(
            AccountTokenKey.current("https://alice@example.com/base"),
            AccountTokenKey.current("https://bob@example.com/base")
        )
        assertNotEquals(
            AccountTokenKey.current(base),
            AccountTokenKey.current("$base?tenant=one")
        )
        assertNotEquals(
            AccountTokenKey.current("$base?tenant=one"),
            AccountTokenKey.current("$base?tenant=two")
        )
        assertNotEquals(
            AccountTokenKey.current(base),
            AccountTokenKey.current("$base#section")
        )
    }

    @Test
    fun onlyTheSchemesOwnDefaultPortIsDropped() {
        assertEquals(
            "http://example.com",
            AccountTokenKey.normalize("http://Example.COM:80/")
        )
        assertEquals(
            "https://example.com:80",
            AccountTokenKey.normalize("https://example.com:80/")
        )
        assertEquals(
            "http://example.com:443",
            AccountTokenKey.normalize("http://example.com:443/")
        )
        assertEquals(
            "https://example.com:8443/base",
            AccountTokenKey.normalize("https://example.com:8443/base/")
        )
    }

    @Test
    fun pathQueryAndPercentEncodingCaseStaySignificant() {
        assertEquals(
            "https://example.com/Base/%2f%2F?Q=Ab",
            AccountTokenKey.normalize("HTTPS://EXAMPLE.COM/Base/%2f%2F?Q=Ab")
        )
        assertNotEquals(
            AccountTokenKey.current("https://example.com/a%2Fb"),
            AccountTokenKey.current("https://example.com/a%2fb")
        )
        assertNotEquals(
            AccountTokenKey.current("https://example.com/base?Q=Ab"),
            AccountTokenKey.current("https://example.com/base?Q=ab")
        )
    }

    @Test
    fun repeatedTrailingSlashesCollapseButInnerPathIsKept() {
        assertEquals(
            "https://example.com/a/b",
            AccountTokenKey.normalize("  https://example.com/a/b///  ")
        )
        assertEquals(
            AccountTokenKey.current("https://example.com/a/b"),
            AccountTokenKey.current("https://example.com/a/b//")
        )
        assertNotEquals(
            AccountTokenKey.current("https://example.com/a//b"),
            AccountTokenKey.current("https://example.com/a/b")
        )
    }

    @Test
    fun ipv6HostsStayDistinctFromEachOther() {
        assertNotEquals(
            AccountTokenKey.current("https://[::1]:8443/base"),
            AccountTokenKey.current("https://[::2]:8443/base")
        )
        assertNotEquals(
            AccountTokenKey.current("https://[::1]:8443/base"),
            AccountTokenKey.current("https://[::1]:9443/base")
        )
    }

    @Test
    fun unparseableOrHostlessInputFallsBackToTrimmedSpelling() {
        assertEquals("example.com/base", AccountTokenKey.normalize(" example.com/base/ "))
        assertEquals("mailto:user@example.com", AccountTokenKey.normalize("mailto:user@example.com"))
        assertEquals(
            "https://exa mple.com/base",
            AccountTokenKey.normalize("https://exa mple.com/base")
        )
        assertEquals(
            "https://example.com:abc/base",
            AccountTokenKey.normalize("https://example.com:abc/base")
        )
        assertEquals("", AccountTokenKey.normalize("   "))
        assertEquals("", AccountTokenKey.normalize(""))
        // Fallback spellings still hash deterministically and distinctly.
        assertEquals(
            AccountTokenKey.current("example.com/base"),
            AccountTokenKey.current(" example.com/base/ ")
        )
        assertNotEquals(
            AccountTokenKey.current("example.com/base"),
            AccountTokenKey.current("example.com/other")
        )
    }

    @Test
    fun legacyKeyTrimsButDoesNotNormalise() {
        assertEquals(
            AccountTokenKey.legacy("https://Example.COM/"),
            AccountTokenKey.legacy("  https://Example.COM/  ")
        )
        assertNotEquals(
            AccountTokenKey.legacy("https://Example.COM/"),
            AccountTokenKey.legacy("https://example.com")
        )
    }
}
