package com.samavod.vod

import com.samavod.vod.CrossAccountTransfer.ItemStatus
import com.samavod.vod.TransferResultSummaryPolicy.ItemResult
import com.samavod.vod.TransferResultSummaryPolicy.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferResultSummaryPolicyTest {
    private fun r(name: String, status: ItemStatus) = ItemResult(name, status)

    @Test fun emptyIsEmptyAndNotIncomplete() {
        val s = TransferResultSummaryPolicy.summarize(emptyList())
        assertEquals(Outcome.EMPTY, s.outcome)
        assertFalse(s.hasIncomplete)
        assertTrue(s.retryableNames.isEmpty())
    }

    @Test fun allCompleted() {
        val s = TransferResultSummaryPolicy.summarize(
            listOf(r("a", ItemStatus.COMPLETED), r("b", ItemStatus.COMPLETED)))
        assertEquals(Outcome.ALL_COMPLETED, s.outcome)
        assertEquals(2, s.completed)
        assertFalse(s.hasIncomplete)
    }

    @Test fun completedWithSkipsAndAllSkippedAreDistinct() {
        assertEquals(Outcome.COMPLETED_WITH_SKIPS, TransferResultSummaryPolicy.summarize(
            listOf(r("a", ItemStatus.COMPLETED), r("b", ItemStatus.SKIPPED))).outcome)
        assertEquals(Outcome.ALL_SKIPPED, TransferResultSummaryPolicy.summarize(
            listOf(r("a", ItemStatus.SKIPPED))).outcome)
    }

    @Test fun failureAfterSuccessIsPartialAndRetryableOnlyFailedAndNotAttempted() {
        val s = TransferResultSummaryPolicy.summarize(listOf(
            r("ok", ItemStatus.COMPLETED),
            r("bad", ItemStatus.FAILED),
            r("later", ItemStatus.NOT_ATTEMPTED),
            r("half", ItemStatus.PARTIAL),
            r("skip", ItemStatus.SKIPPED),
        ))
        assertEquals(Outcome.PARTIAL, s.outcome)
        assertEquals(listOf("bad", "later"), s.retryableNames)
        assertEquals(listOf("half"), s.attentionNames)
        assertTrue(s.hasIncomplete)
    }

    @Test fun failureWithNothingDoneIsFailedNotPartial() {
        val s = TransferResultSummaryPolicy.summarize(listOf(
            r("bad", ItemStatus.FAILED), r("later", ItemStatus.NOT_ATTEMPTED)))
        assertEquals(Outcome.FAILED, s.outcome)
    }

    @Test fun cancellationWinsOverOtherStates() {
        val s = TransferResultSummaryPolicy.summarize(listOf(
            r("ok", ItemStatus.COMPLETED), r("stop", ItemStatus.CANCELLED),
            r("later", ItemStatus.NOT_ATTEMPTED)))
        assertEquals(Outcome.CANCELLED, s.outcome)
        // Cancelled item itself is not auto-retryable; the untouched one is.
        assertEquals(listOf("later"), s.retryableNames)
    }

    @Test fun messageIsBilingualAndCountsOnlyNonZero() {
        val s = TransferResultSummaryPolicy.summarize(listOf(
            r("ok", ItemStatus.COMPLETED), r("bad", ItemStatus.FAILED)))
        assertTrue(s.message(rtl = false).contains("1 completed"))
        assertTrue(s.message(rtl = false).contains("1 failed"))
        assertFalse(s.message(rtl = false).contains("skipped"))
        assertTrue(s.message(rtl = true).contains("اكتمل 1"))
    }
}
