package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RemoteInventoryPolicyTest {

    @Test
    fun spellingsCollapseOntoOneIdentity() {
        val a = RemoteInventoryPolicy.canonical(
            " https://list.example/ ", "", "//Movies//./a.mkv",
            false, 10L, " 2026 ", " hash "
        )!!
        val b = RemoteInventoryPolicy.canonical(
            "https://list.example", "a.mkv", "Movies/a.mkv",
            false, 10L, "2026", "hash"
        )!!
        assertEquals(a, b)
        assertEquals("/Movies/a.mkv", a.path)
        assertEquals("a.mkv", a.name)
        val dir = RemoteInventoryPolicy.canonical(
            "https://list.example", "", "/Movies/",
            true, 0L, "", null
        )!!
        assertEquals("/Movies", dir.path)
        assertEquals("Movies", dir.name)
    }

    @Test
    fun blankIdentityDroppedAndFieldsSanitised() {
        assertNull(
            RemoteInventoryPolicy.canonical(
                " ", "a.mkv", "/a.mkv", false, 1L, "", null
            )
        )
        assertNull(
            RemoteInventoryPolicy.canonical(
                "https://list.example", "a.mkv", "  ", false, 1L, "", null
            )
        )
        val entry = RemoteInventoryPolicy.canonical(
            "https://list.example", "Movies/a.mkv", "/Movies/a.mkv",
            false, -5L, " 2026 ", "   ",
            thumbnail = "https://cdn.example/a.jpg?sign=secret"
        )!!
        assertEquals("a.mkv", entry.name)
        assertEquals(0L, entry.size)
        assertEquals("2026", entry.modified)
        assertNull(entry.hash)
        assertNull(entry.thumbnail)
    }

    @Test
    fun dotDotIsKeptAsWritten() {
        assertEquals(
            "/Movies/../a.mkv",
            RemoteInventoryPolicy.canonicalPath("/Movies/../a.mkv")
        )
        assertEquals("/", RemoteInventoryPolicy.canonicalPath("//"))
        assertEquals("", RemoteInventoryPolicy.canonicalPath("  "))
    }

    @Test
    fun accountIdentityMatchesFavoritesAndTokenKey() {
        // Host case, scheme case and the default port are the same
        // account favorites/recent and the token key already know.
        assertEquals(
            "https://list.example",
            RemoteInventoryPolicy.canonicalAccount(" HTTPS://List.Example:443/ ")
        )
        assertEquals(
            "http://list.example",
            RemoteInventoryPolicy.canonicalAccount("http://list.example:80/")
        )
        // A non-default port or a base path is a different account.
        assertEquals(
            "https://list.example:8443",
            RemoteInventoryPolicy.canonicalAccount("https://list.example:8443/")
        )
        assertEquals(
            "https://list.example/openlist",
            RemoteInventoryPolicy.canonicalAccount("https://list.example/openlist/")
        )
    }
}
