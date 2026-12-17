package com.samavod.vod

import com.samavod.vod.CrossAccountTransfer.ItemStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferRetryPolicyTest {
    private fun outcome(name: String, status: ItemStatus) = TransferRetryPolicy.Outcome(name, status)

    @Test fun onlyFailedAndNotAttemptedAreRetried() {
        val plan = TransferRetryPolicy.plan(listOf(
            outcome("done", ItemStatus.COMPLETED),
            outcome("bad", ItemStatus.FAILED),
            outcome("skip", ItemStatus.SKIPPED),
            outcome("part", ItemStatus.PARTIAL),
            outcome("stop", ItemStatus.CANCELLED),
            outcome("never", ItemStatus.NOT_ATTEMPTED)
        ))
        assertEquals(listOf("bad", "never"), plan.retry)
        assertEquals(listOf("done", "skip", "part", "stop"), plan.excluded.map { it.item })
        assertTrue(plan.canRetry)
    }

    @Test fun duplicateOutcomesKeepLastStatusAndFirstOrder() {
        val plan = TransferRetryPolicy.plan(listOf(
            outcome("a", ItemStatus.FAILED),
            outcome("b", ItemStatus.FAILED),
            outcome("a", ItemStatus.COMPLETED)
        ))
        assertEquals(listOf("b"), plan.retry)
        assertEquals(listOf("a"), plan.excluded.map { it.item })
    }

    @Test fun allCompletedCannotRetryAndHasNoMessage() {
        val plan = TransferRetryPolicy.plan(listOf(outcome("a", ItemStatus.COMPLETED)))
        assertFalse(plan.canRetry)
        assertNull(TransferRetryPolicy.message(plan, rtl = true))
        assertNull(TransferRetryPolicy.message(plan, rtl = false))
    }

    @Test fun emptyOutcomesPlanIsEmpty() {
        val plan = TransferRetryPolicy.plan(emptyList<TransferRetryPolicy.Outcome<String>>())
        assertTrue(plan.retry.isEmpty() && plan.excluded.isEmpty())
        assertFalse(plan.canRetry)
    }

    @Test fun retryMessageIsBilingualWithCount() {
        val plan = TransferRetryPolicy.plan(listOf(
            outcome("a", ItemStatus.FAILED), outcome("b", ItemStatus.NOT_ATTEMPTED)))
        assertEquals("إعادة محاولة 2 عنصر لم يكتمل", TransferRetryPolicy.message(plan, rtl = true))
        assertEquals("Retry 2 incomplete item(s)", TransferRetryPolicy.message(plan, rtl = false))
    }
}
