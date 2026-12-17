package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class ActivityLogPolicyTest {

    @Test
    fun restoredSecretsAreRedactedLikeLiveEntries() {
        val entry = ActivityLogPolicy.canonical(
            " SYNC ",
            "GET https://list.example/d/a.mkv?sign=abc123 token=hunter2",
            1_000L,
            now = 2_000L
        )!!
        assertEquals("SYNC", entry.action)
        assertFalse(entry.detail.contains("abc123"))
        assertFalse(entry.detail.contains("hunter2"))
    }

    @Test
    fun timeIsClampedAndUnknownStaysUnknown() {
        assertEquals(
            2_000L,
            ActivityLogPolicy.canonical("A", "d", 9_999L, now = 2_000L)!!.time
        )
        assertEquals(
            0L,
            ActivityLogPolicy.canonical("A", "d", -5L, now = 2_000L)!!.time
        )
        assertEquals(
            0L,
            ActivityLogPolicy.canonical("A", "d", 0L, now = 2_000L)!!.time
        )
    }

    @Test
    fun blankRowIsDroppedButDetailOnlyRowSurvives() {
        assertNull(ActivityLogPolicy.canonical("  ", "", 1_000L, now = 2_000L))
        assertEquals(
            "detail",
            ActivityLogPolicy.canonical("", " detail ", 1_000L, now = 2_000L)!!.detail
        )
    }
}
