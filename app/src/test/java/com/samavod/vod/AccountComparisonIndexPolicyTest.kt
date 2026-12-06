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
}
