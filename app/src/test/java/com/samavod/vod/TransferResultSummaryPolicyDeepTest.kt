package com.samavod.vod

import com.samavod.vod.CrossAccountTransfer.ItemStatus
import com.samavod.vod.TransferResultSummaryPolicy.ItemResult
import com.samavod.vod.TransferResultSummaryPolicy.Outcome
import com.samavod.vod.TransferResultSummaryPolicy.Summary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15 gap 53: deep edges of [TransferResultSummaryPolicy] beyond the
 * basic outcome cases — priority order between outcomes, retryable /
 * attention name lists, and the exact bilingual message. Quirks are
 * pinned as-is, not fixed: a lone PARTIAL outranks FAILED, skipped-only
 * progress turns a failure PARTIAL, and a hand-built inconsistent
 * [Summary] is rendered literally.
 */
class TransferResultSummaryPolicyDeepTest {
    private fun r(name: String, status: ItemStatus, detail: String? = null) =
        ItemResult(name, status, detail)

    private fun outcomeOf(vararg statuses: ItemStatus): Outcome =
        TransferResultSummaryPolicy.summarize(
            statuses.mapIndexed { i, s -> r("item$i", s) }
        ).outcome

    @Test fun cancelledOutranksPartialFailedAndNotAttempted() {
        assertEquals(
            Outcome.CANCELLED,
            outcomeOf(ItemStatus.PARTIAL, ItemStatus.FAILED, ItemStatus.CANCELLED)
        )
        assertEquals(
            Outcome.CANCELLED,
            outcomeOf(ItemStatus.NOT_ATTEMPTED, ItemStatus.CANCELLED)
        )
        assertEquals(Outcome.CANCELLED, outcomeOf(ItemStatus.CANCELLED))
    }

    @Test fun partialOutranksFailedEvenWithNothingCompleted() {
        // A lone partial is PARTIAL, never FAILED, and adding failures
        // does not demote it.
        assertEquals(Outcome.PARTIAL, outcomeOf(ItemStatus.PARTIAL))
        assertEquals(
            Outcome.PARTIAL,
            outcomeOf(ItemStatus.PARTIAL, ItemStatus.FAILED, ItemStatus.NOT_ATTEMPTED)
        )
    }

    @Test fun skippedOnlyProgressTurnsFailurePartial() {
        // Skipped counts as progress for the PARTIAL/FAILED split, even
        // though nothing was actually copied.
        assertEquals(
            Outcome.PARTIAL,
            outcomeOf(ItemStatus.SKIPPED, ItemStatus.FAILED)
        )
        assertEquals(
            Outcome.PARTIAL,
            outcomeOf(ItemStatus.SKIPPED, ItemStatus.NOT_ATTEMPTED)
        )
    }

    @Test fun failureOrNotAttemptedAloneIsFailed() {
        assertEquals(Outcome.FAILED, outcomeOf(ItemStatus.FAILED))
        assertEquals(Outcome.FAILED, outcomeOf(ItemStatus.NOT_ATTEMPTED))
        assertEquals(
            Outcome.FAILED,
            outcomeOf(ItemStatus.NOT_ATTEMPTED, ItemStatus.NOT_ATTEMPTED)
        )
    }

    @Test fun countsCoverEveryStatusAndSumToTotal() {
        val s = TransferResultSummaryPolicy.summarize(
            listOf(
                r("a", ItemStatus.COMPLETED), r("b", ItemStatus.COMPLETED),
                r("c", ItemStatus.SKIPPED),
                r("d", ItemStatus.PARTIAL),
                r("e", ItemStatus.FAILED), r("f", ItemStatus.FAILED),
                r("g", ItemStatus.FAILED),
                r("h", ItemStatus.CANCELLED),
                r("i", ItemStatus.NOT_ATTEMPTED), r("j", ItemStatus.NOT_ATTEMPTED),
            )
        )
        assertEquals(10, s.total)
        assertEquals(2, s.completed)
        assertEquals(1, s.skipped)
        assertEquals(1, s.partial)
        assertEquals(3, s.failed)
        assertEquals(1, s.cancelled)
        assertEquals(2, s.notAttempted)
        assertEquals(
            s.total,
            s.completed + s.skipped + s.partial + s.failed + s.cancelled + s.notAttempted
        )
    }

    @Test fun retryableNamesKeepInputOrderDuplicatesAndBlankNames() {
        val s = TransferResultSummaryPolicy.summarize(
            listOf(
                r("dup", ItemStatus.FAILED),
                r("ok", ItemStatus.COMPLETED),
                r("", ItemStatus.NOT_ATTEMPTED),
                r("dup", ItemStatus.NOT_ATTEMPTED),
                r("  spaced  ", ItemStatus.FAILED),
            )
        )
        // Names are carried verbatim: duplicates, blanks and padding all
        // survive, in input order.
        assertEquals(listOf("dup", "", "dup", "  spaced  "), s.retryableNames)
    }

    @Test fun retryableExcludesCompletedSkippedPartialAndCancelled() {
        val s = TransferResultSummaryPolicy.summarize(
            listOf(
                r("done", ItemStatus.COMPLETED),
                r("skip", ItemStatus.SKIPPED),
                r("half", ItemStatus.PARTIAL),
                r("stop", ItemStatus.CANCELLED),
            )
        )
        assertTrue(s.retryableNames.isEmpty())
        assertEquals(listOf("half"), s.attentionNames)
    }

    @Test fun attentionNamesArePartialOnlyInInputOrder() {
        val s = TransferResultSummaryPolicy.summarize(
            listOf(
                r("half2", ItemStatus.PARTIAL),
                r("bad", ItemStatus.FAILED),
                r("half1", ItemStatus.PARTIAL),
            )
        )
        assertEquals(listOf("half2", "half1"), s.attentionNames)
        assertEquals(listOf("bad"), s.retryableNames)
    }

    @Test fun detailTextNeverAffectsOutcomeOrLists() {
        val withDetail = TransferResultSummaryPolicy.summarize(
            listOf(r("a", ItemStatus.FAILED, "disk full"), r("b", ItemStatus.COMPLETED, ""))
        )
        val without = TransferResultSummaryPolicy.summarize(
            listOf(r("a", ItemStatus.FAILED), r("b", ItemStatus.COMPLETED))
        )
        assertEquals(without, withDetail)
    }

    @Test fun hasIncompleteForEveryOutcome() {
        assertFalse(TransferResultSummaryPolicy.summarize(emptyList()).hasIncomplete)
        assertFalse(outcomeSummary(ItemStatus.COMPLETED).hasIncomplete)
        assertTrue(outcomeSummary(ItemStatus.COMPLETED, ItemStatus.SKIPPED).hasIncomplete)
        assertTrue(outcomeSummary(ItemStatus.SKIPPED).hasIncomplete)
        assertTrue(outcomeSummary(ItemStatus.PARTIAL).hasIncomplete)
        assertTrue(outcomeSummary(ItemStatus.FAILED).hasIncomplete)
        assertTrue(outcomeSummary(ItemStatus.CANCELLED).hasIncomplete)
    }

    private fun outcomeSummary(vararg statuses: ItemStatus): Summary =
        TransferResultSummaryPolicy.summarize(
            statuses.mapIndexed { i, s -> r("item$i", s) }
        )

    @Test fun englishMessageExactForEveryCategoryInFixedOrder() {
        // Input order is scrambled; the message order is fixed.
        val s = TransferResultSummaryPolicy.summarize(
            listOf(
                r("n", ItemStatus.NOT_ATTEMPTED),
                r("x", ItemStatus.CANCELLED),
                r("f", ItemStatus.FAILED),
                r("p", ItemStatus.PARTIAL),
                r("s", ItemStatus.SKIPPED),
                r("c", ItemStatus.COMPLETED),
            )
        )
        assertEquals(
            "Transfer cancelled: 1 completed, 1 skipped, 1 partial, " +
                "1 failed, 1 cancelled, 1 not attempted",
            s.message(rtl = false)
        )
    }

    @Test fun arabicMessageExactForEveryCategoryInFixedOrder() {
        val s = TransferResultSummaryPolicy.summarize(
            listOf(
                r("n", ItemStatus.NOT_ATTEMPTED),
                r("x", ItemStatus.CANCELLED),
                r("f", ItemStatus.FAILED),
                r("p", ItemStatus.PARTIAL),
                r("s", ItemStatus.SKIPPED),
                r("c", ItemStatus.COMPLETED),
                r("c2", ItemStatus.COMPLETED),
            )
        )
        assertEquals(
            "أُلغي النقل: اكتمل 2، تُخطّي 1، جزئي 1، فشل 1، أُلغي 1، لم يُحاول 1",
            s.message(rtl = true)
        )
    }

    @Test fun messageHeadForEachOutcome() {
        assertEquals(
            "No items to transfer",
            TransferResultSummaryPolicy.summarize(emptyList()).message(false)
        )
        assertEquals(
            "لا عناصر للنقل",
            TransferResultSummaryPolicy.summarize(emptyList()).message(true)
        )
        assertEquals(
            "Transfer completed: 1 completed",
            outcomeSummary(ItemStatus.COMPLETED).message(false)
        )
        assertEquals(
            "Transfer finished with skips: 1 completed, 1 skipped",
            outcomeSummary(ItemStatus.COMPLETED, ItemStatus.SKIPPED).message(false)
        )
        // ALL_SKIPPED shares the COMPLETED_WITH_SKIPS head.
        assertEquals(
            "Transfer finished with skips: 1 skipped",
            outcomeSummary(ItemStatus.SKIPPED).message(false)
        )
        assertEquals(
            "انتهى النقل مع تخطٍّ: تُخطّي 1",
            outcomeSummary(ItemStatus.SKIPPED).message(true)
        )
        assertEquals(
            "Transfer partially completed: 1 partial",
            outcomeSummary(ItemStatus.PARTIAL).message(false)
        )
        assertEquals(
            "اكتمل النقل جزئيًا: جزئي 1",
            outcomeSummary(ItemStatus.PARTIAL).message(true)
        )
        assertEquals(
            "Transfer failed: 1 failed",
            outcomeSummary(ItemStatus.FAILED).message(false)
        )
        assertEquals(
            "فشل النقل: لم يُحاول 1",
            outcomeSummary(ItemStatus.NOT_ATTEMPTED).message(true)
        )
    }

    @Test fun inconsistentHandBuiltSummaryIsRenderedHonestly() {
        // total == 0 no longer silently ignores positive counts.
        val zeroTotal = Summary(
            total = 0, completed = 3, skipped = 0, partial = 0, failed = 0,
            cancelled = 0, notAttempted = 0, outcome = Outcome.ALL_COMPLETED,
            retryableNames = emptyList(), attentionNames = emptyList()
        )
        assertEquals("Transfer completed: 3 completed", zeroTotal.message(false))
        assertEquals("اكتمل النقل: اكتمل 3", zeroTotal.message(true))
        // A genuinely empty summary still says so, in both languages.
        val empty = zeroTotal.copy(completed = 0, outcome = Outcome.EMPTY)
        assertEquals("No items to transfer", empty.message(false))
        assertEquals("لا عناصر للنقل", empty.message(true))
        // A positive total with all-zero counts gets the head alone,
        // with no trailing colon and no categories.
        val zeroCounts = zeroTotal.copy(total = 2, completed = 0)
        assertEquals("Transfer completed", zeroCounts.message(false))
        assertEquals("اكتمل النقل", zeroCounts.message(true))
        // Negative counts are treated as absent, not clamped or shown.
        val negative = zeroTotal.copy(total = 1, completed = -2, failed = 1)
        assertEquals("Transfer completed: 1 failed", negative.message(false))
    }

    @Test fun largeCountsRenderVerbatim() {
        val s = TransferResultSummaryPolicy.summarize(
            List(1000) { r("f$it", ItemStatus.FAILED) } +
                List(999) { r("c$it", ItemStatus.COMPLETED) }
        )
        assertEquals(1999, s.total)
        assertEquals(Outcome.PARTIAL, s.outcome)
        assertEquals(1000, s.retryableNames.size)
        assertEquals(
            "Transfer partially completed: 999 completed, 1000 failed",
            s.message(false)
        )
    }
}
