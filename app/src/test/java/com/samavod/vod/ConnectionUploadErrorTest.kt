package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.StringReader

class ConnectionUploadErrorTest {

    @Test fun shortBodyIsNotTruncated() {
        val body = Connection.readUploadResponse(StringReader("{\"code\":200}"))
        assertEquals("{\"code\":200}", body.text)
        assertFalse(body.truncated)
    }

    @Test fun emptyBodyIsNotTruncated() {
        val body = Connection.readUploadResponse(StringReader(""))
        assertEquals("", body.text)
        assertFalse(body.truncated)
    }

    @Test fun bodyExactlyAtCapIsNotTruncated() {
        val exact = "a".repeat(Connection.UPLOAD_RESPONSE_MAX_CHARS)
        val body = Connection.readUploadResponse(StringReader(exact))
        assertEquals(exact, body.text)
        assertFalse(body.truncated)
    }

    @Test fun bodyBeyondCapIsTruncatedAndCappedExactly() {
        val body = Connection.readUploadResponse(
            StringReader("a".repeat(Connection.UPLOAD_RESPONSE_MAX_CHARS + 5000)),
        )
        assertEquals(Connection.UPLOAD_RESPONSE_MAX_CHARS, body.text.length)
        assertTrue(body.truncated)
    }

    @Test fun oneCharacterBeyondCapCountsAsTruncated() {
        val body = Connection.readUploadResponse(
            StringReader("b".repeat(Connection.UPLOAD_RESPONSE_MAX_CHARS + 1)),
        )
        assertEquals(Connection.UPLOAD_RESPONSE_MAX_CHARS, body.text.length)
        assertTrue(body.truncated)
    }

    @Test fun errorMessageFlagsTruncation() {
        val body = Connection.UploadResponseBody("server exploded", truncated = true)
        val message = Connection.formatUploadError(500, body)
        assertTrue(message.startsWith("HTTP 500: server exploded"))
        assertTrue(message.contains("truncated at ${Connection.UPLOAD_RESPONSE_MAX_CHARS} characters"))
        assertTrue(message.contains("may be incomplete"))
    }

    @Test fun errorMessageWithoutTruncationIsUnchanged() {
        val body = Connection.UploadResponseBody("permission denied", truncated = false)
        assertEquals("HTTP 403: permission denied", Connection.formatUploadError(403, body))
    }

    @Test fun errorExcerptIsStillCappedAt250Characters() {
        val body = Connection.UploadResponseBody("x".repeat(1000), truncated = true)
        val message = Connection.formatUploadError(500, body)
        assertTrue(message.startsWith("HTTP 500: " + "x".repeat(250) + " ["))
    }
}
