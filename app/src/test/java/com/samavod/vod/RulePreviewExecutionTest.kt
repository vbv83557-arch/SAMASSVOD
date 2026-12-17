package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RulePreviewExecutionTest {
    @Test
    fun executionGateAllowsOnlyOneInFlightPreviewPerRule() {
        val gate = RulePreviewExecutionGate()

        assertTrue(gate.tryAcquire(10L))
        assertFalse(gate.tryAcquire(10L))
        assertTrue(gate.tryAcquire(11L))

        gate.release(10L)
        assertTrue(gate.tryAcquire(10L))
    }

    @Test
    fun cancellationIsObservedAtTheNextTraversalCheckpoint() {
        val cancellation = RulePreviewCancellation()

        cancellation.checkpoint()
        cancellation.cancel()

        assertTrue(cancellation.isCancelled)
        assertTrue(cancellation.requestToken.isCancelled)
        try {
            cancellation.checkpoint()
            throw AssertionError("Expected cancellation checkpoint to stop traversal")
        } catch (expected: InterruptedException) {
            assertEquals("Rule preview cancelled", expected.message)
        }
    }

    @Test
    fun previewDetailsRetainAllPathsAndConflictReasons() {
        val paths = (1..35).map { "/media/file-$it.mkv" }
        val renderedPaths = RulePreviewDetails.allPaths(paths)
        assertTrue(renderedPaths.contains("/media/file-1.mkv"))
        assertTrue(renderedPaths.contains("/media/file-35.mkv"))
        assertEquals(35, renderedPaths.lines().size)

        val conflicts = RulePreviewDetails.conflictDetails(
            listOf(
                "/media/existing.mkv" to "already exists",
                "/media/duplicate.mkv" to "duplicate selection"
            )
        )
        assertTrue(conflicts.contains("/media/existing.mkv — already exists"))
        assertTrue(conflicts.contains("/media/duplicate.mkv — duplicate selection"))
    }

    @Test
    fun previewPagingCompletesWhenClaimedTotalIsCovered() {
        assertEquals(RulePreviewPaging.Decision.COMPLETE, RulePreviewPaging.afterPage(1, 0, 0))
        assertEquals(RulePreviewPaging.Decision.COMPLETE, RulePreviewPaging.afterPage(1, 200, 200))
        assertEquals(RulePreviewPaging.Decision.COMPLETE, RulePreviewPaging.afterPage(3, 450, 50))
        assertEquals(RulePreviewPaging.Decision.CONTINUE, RulePreviewPaging.afterPage(1, 450, 200))
        assertEquals(RulePreviewPaging.Decision.CONTINUE, RulePreviewPaging.afterPage(2, 450, 200))
    }

    @Test
    fun previewPagingFailsFastOnRepeatedOrEmptyPage() {
        // Server claims 450 but page 2 repeats page 1: no new items.
        assertEquals(RulePreviewPaging.Decision.NO_PROGRESS, RulePreviewPaging.afterPage(2, 450, 0))
        assertTrue(RulePreviewPaging.failureMessage(true, RulePreviewPaging.Decision.NO_PROGRESS).contains("المعاينة"))
        assertTrue(RulePreviewPaging.failureMessage(false, RulePreviewPaging.Decision.NO_PROGRESS).contains("partial"))
    }

    @Test
    fun previewPagingCapsAtMaxPagesWithBilingualMessage() {
        assertEquals(RulePreviewPaging.Decision.TOO_LARGE, RulePreviewPaging.afterPage(1000, 500_000, 200))
        assertTrue(RulePreviewPaging.failureMessage(true, RulePreviewPaging.Decision.TOO_LARGE).contains("بأمان"))
        assertEquals("", RulePreviewPaging.failureMessage(true, RulePreviewPaging.Decision.CONTINUE))
    }
}
