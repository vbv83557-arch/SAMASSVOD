package com.samavod.vod

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Locale

/**
 * readable() now shares one units array instead of allocating it per row.
 * The format call is untouched; these cases pin the exact output,
 * including boundaries, the TB ceiling, and locale digits.
 */
class InsightsReadableBytesTest {
    private lateinit var previous: Locale

    @Before
    fun setUp() {
        previous = Locale.getDefault()
        Locale.setDefault(Locale.US)
    }

    @After
    fun tearDown() {
        Locale.setDefault(previous)
    }

    @Test
    fun boundariesKeepTheirExactText() {
        assertEquals("-5 B", Insights.readableBytes(-5))
        assertEquals("0 B", Insights.readableBytes(0))
        assertEquals("1023 B", Insights.readableBytes(1023))
        assertEquals("1.0 KB", Insights.readableBytes(1024))
        assertEquals("1.5 KB", Insights.readableBytes(1536))
        assertEquals("1024.0 KB", Insights.readableBytes(1024L * 1024 - 1))
        assertEquals("1.0 MB", Insights.readableBytes(1024L * 1024))
        assertEquals("2.5 GB", Insights.readableBytes(5L * 1024 * 1024 * 512))
        assertEquals("1.0 TB", Insights.readableBytes(1024L * 1024 * 1024 * 1024))
        // Beyond TB the value keeps growing in TB, as before.
        assertEquals("1024.0 TB", Insights.readableBytes(1024L * 1024 * 1024 * 1024 * 1024))
    }

    @Test
    fun defaultLocaleDigitsArePreserved() {
        Locale.setDefault(Locale.forLanguageTag("ar-EG"))
        // Whatever the default locale renders for %.1f is still what
        // readableBytes returns, because the format call did not change.
        assertEquals("%.1f %s".format(1.5, "KB"), Insights.readableBytes(1536))
        assertEquals("%.1f %s".format(2.5, "GB"), Insights.readableBytes(5L * 1024 * 1024 * 512))
    }
}
