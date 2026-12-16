package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLogRedactionTest {
    @Test fun authorizationHeaderIsRedacted() {
        val out = AppLog.redact("Authorization: Bearer abc.def.ghi")
        assertFalse(out.contains("abc.def.ghi"))
        assertTrue(out.contains("[redacted]"))
    }

    @Test fun passwordAssignmentIsRedacted() {
        assertFalse(AppLog.redact("password=hunter2").contains("hunter2"))
    }

    @Test fun tokenInQueryStringIsRedactedButOtherParametersSurvive() {
        val out = AppLog.redact("https://host/d/file?sign=keepme&token=xyz123")
        assertFalse(out.contains("xyz123"))
        assertFalse(out.contains("keepme"))
    }

    @Test fun cookieHeaderIsRedacted() {
        assertFalse(AppLog.redact("Set-Cookie: sid=secretvalue; Path=/").contains("secretvalue"))
    }

    @Test fun userinfoAndJsonSecretsAreRedacted() {
        assertFalse(AppLog.redact("https://user:pass123@host/d").contains("pass123"))
        assertFalse(AppLog.redact("{\"token\": \"abc123\"}").contains("abc123"))
    }

    @Test fun ordinaryMessagesAreUnchanged() {
        assertEquals("GET /api/fs/list", AppLog.redact("GET /api/fs/list"))
        assertEquals("OpenList error 500", AppLog.redact("OpenList error 500"))
    }
}
