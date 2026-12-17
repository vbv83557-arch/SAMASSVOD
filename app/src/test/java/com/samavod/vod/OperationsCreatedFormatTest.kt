package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test
import java.text.DateFormat
import java.util.Date
import java.util.Locale

class OperationsCreatedFormatTest {
    @Test
    fun sharedFormatterMatchesFreshFormatterPerCard() {
        val shared = DateFormat.getDateTimeInstance(DateFormat.DEFAULT, DateFormat.DEFAULT, Locale.US)
        val created = listOf(0L, 1_700_000_000_000L, 1_735_689_600_000L)
        for (value in created) {
            val fresh = DateFormat.getDateTimeInstance(DateFormat.DEFAULT, DateFormat.DEFAULT, Locale.US)
            assertEquals(fresh.format(Date(value)), formatOperationCreated(value, shared))
        }
    }

    @Test
    fun reusingOneFormatterDoesNotLeakStateBetweenCards() {
        val shared = DateFormat.getDateTimeInstance(DateFormat.DEFAULT, DateFormat.DEFAULT, Locale.US)
        val first = formatOperationCreated(1_700_000_000_000L, shared)
        formatOperationCreated(0L, shared)
        assertEquals(first, formatOperationCreated(1_700_000_000_000L, shared))
    }
}
