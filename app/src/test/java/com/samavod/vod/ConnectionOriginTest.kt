package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionOriginTest {
    private val base = "http://192.168.1.5:5244"

    @Test fun sameHostAndPortIsTrusted() {
        assertTrue(Connection.sameOrigin(base, "http://192.168.1.5:5244/d/a%20b?sign=x"))
        assertTrue(Connection.sameOrigin("$base/", "http://192.168.1.5:5244/d/file.mkv"))
    }

    @Test fun defaultPortsAreNormalised() {
        assertTrue(Connection.sameOrigin("https://openlist.example.com", "https://openlist.example.com:443/d/x"))
        assertTrue(Connection.sameOrigin("http://h.example.com", "http://h.example.com:80/x"))
    }

    @Test fun hostComparisonIgnoresCase() {
        assertTrue(Connection.sameOrigin("HTTP://Host.Example.com:5244", "http://host.example.com:5244/x"))
    }

    @Test fun otherHostsNeverReceiveTheToken() {
        assertFalse(Connection.sameOrigin(base, "https://cdn.other.com/file.mkv"))
        assertFalse(Connection.sameOrigin(base, "http://192.168.1.6:5244/d/file"))
        assertFalse(Connection.sameOrigin(base, "http://192.168.1.5.evil.com:5244/d/file"))
    }

    @Test fun differentSchemeOrPortIsNotTrusted() {
        assertFalse(Connection.sameOrigin(base, "https://192.168.1.5:5244/x"))
        assertFalse(Connection.sameOrigin(base, "http://192.168.1.5:8080/x"))
    }

    @Test fun invalidInputsAreNotTrusted() {
        assertFalse(Connection.sameOrigin(base, "not a url"))
        assertFalse(Connection.sameOrigin(base, ""))
        assertFalse(Connection.sameOrigin("", base))
    }

    @Test fun nonAsciiPathsStillMatchTheirOrigin() {
        assertTrue(Connection.sameOrigin("http://h.example.com", "http://h.example.com/d/\u0645\u0644\u0641 \u0645\u0639 \u0645\u0633\u0627\u0641\u0629.mkv"))
    }
}
