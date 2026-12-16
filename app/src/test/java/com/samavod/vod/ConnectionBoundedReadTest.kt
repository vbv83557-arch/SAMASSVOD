package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream

class ConnectionBoundedReadTest {
    @Test fun readsWithinLimit() {
        assertEquals("hello", Connection.readBounded(ByteArrayInputStream("hello".toByteArray()), 5))
    }

    @Test fun rejectsBeyondLimit() {
        assertThrows(IllegalArgumentException::class.java) {
            Connection.readBounded(ByteArrayInputStream(ByteArray(10)), 5)
        }
    }
}
