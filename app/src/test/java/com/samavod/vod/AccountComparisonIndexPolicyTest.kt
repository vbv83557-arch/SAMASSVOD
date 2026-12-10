package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountComparisonIndexPolicyTest {
    @Test
    fun allowsComparisonOnlyWhenBothIndexesCompleted() {
        assertTrue(AccountComparisonIndexPolicy.canCompare("Completed", "Completed"))
        assertTrue(AccountComparisonIndexPolicy.canCompare("completed", "COMPLETED"))
    }

    @Test
    fun rejectsMissingOrUnfinishedIndexes() {
        assertFalse(AccountComparisonIndexPolicy.canCompare(null, "Completed"))
        assertFalse(AccountComparisonIndexPolicy.canCompare("Completed", null))
        assertFalse(AccountComparisonIndexPolicy.canCompare("Failed", "Completed"))
        assertFalse(AccountComparisonIndexPolicy.canCompare("Completed", "Running"))
        assertFalse(AccountComparisonIndexPolicy.canCompare("Paused", "Completed"))
        assertFalse(AccountComparisonIndexPolicy.canCompare("Interrupted", "Completed"))
    }

    @Test
    fun rejectsPartialCancelledAndUnknownIndexes() {
        listOf(
            "Completed With Errors",
            "Cancelled",
            "Unknown",
            "not_scanned",
            ""
        ).forEach { status ->
            assertFalse(
                "An index in state '$status' must not be compared",
                AccountComparisonIndexPolicy.canCompare(status, "Completed")
            )
            assertFalse(
                "An index in state '$status' must not be compared",
                AccountComparisonIndexPolicy.canCompare("Completed", status)
            )
        }
    }
}
