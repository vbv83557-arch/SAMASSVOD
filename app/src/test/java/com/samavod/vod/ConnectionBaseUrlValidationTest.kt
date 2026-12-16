package com.samavod.vod

import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionBaseUrlValidationTest {
    @Test fun plainHttpsBaseUrlsAreAccepted() {
        Connection.validateBaseUrl("https://files.example.com")
        Connection.validateBaseUrl("https://files.example.com/")
        Connection.validateBaseUrl("https://files.example.com:5244/openlist")
        Connection.validateBaseUrl("  https://files.example.com/openlist/  ")
    }

    @Test fun loopbackHttpBaseUrlIsAccepted() {
        Connection.validateBaseUrl("http://localhost:5244")
        Connection.validateBaseUrl("http://127.0.0.1:5244")
    }

    @Test fun encodedDelimitersInPathAreAccepted() {
        // Percent-encoded '?' and '#' are path data, not a query or fragment.
        Connection.validateBaseUrl("https://files.example.com/a%3Fb%23c")
    }

    @Test fun userinfoIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            Connection.validateBaseUrl("https://user:secret@files.example.com")
        }
        assertThrows(IllegalArgumentException::class.java) {
            Connection.validateBaseUrl("https://user@files.example.com")
        }
    }

    @Test fun queryStringIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            Connection.validateBaseUrl("https://files.example.com?token=abc")
        }
        assertThrows(IllegalArgumentException::class.java) {
            Connection.validateBaseUrl("https://files.example.com/openlist?x=1")
        }
        // Even an empty query marker would corrupt path joining.
        assertThrows(IllegalArgumentException::class.java) {
            Connection.validateBaseUrl("https://files.example.com/?")
        }
    }

    @Test fun fragmentIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            Connection.validateBaseUrl("https://files.example.com#section")
        }
        assertThrows(IllegalArgumentException::class.java) {
            Connection.validateBaseUrl("https://files.example.com/openlist#")
        }
    }

    @Test fun insecureAndMalformedBaseUrlsAreStillRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            Connection.validateBaseUrl("http://files.example.com")
        }
        assertThrows(IllegalArgumentException::class.java) {
            Connection.validateBaseUrl("not a url")
        }
        assertThrows(IllegalArgumentException::class.java) {
            Connection.validateBaseUrl("")
        }
    }

    @Test fun rejectionMessagesNameTheProblem() {
        val userinfo = assertThrows(IllegalArgumentException::class.java) {
            Connection.validateBaseUrl("https://user:secret@files.example.com")
        }
        assertTrue(userinfo.message.orEmpty().contains("credentials"))
        val query = assertThrows(IllegalArgumentException::class.java) {
            Connection.validateBaseUrl("https://files.example.com?x=1")
        }
        assertTrue(query.message.orEmpty().contains("query"))
        val fragment = assertThrows(IllegalArgumentException::class.java) {
            Connection.validateBaseUrl("https://files.example.com#x")
        }
        assertTrue(fragment.message.orEmpty().contains("fragment"))
    }

    @Test fun downloadSourceUrlsMayStillCarryAQuery() {
        // The base-URL restriction must not leak into download sources: signed
        // source URLs legitimately carry a query, and only the transport
        // security check applies to them.
        assertTrue(Connection.isSecureUrl("https://files.example.com/d/file.mkv?sign=abc123"))
    }
}
