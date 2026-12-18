package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15 gap 20 (named extension after the six in map 262):
 * [OperationNotificationActionPolicy.isOperationNotificationId] is
 * the boundary OperationNotifications.cancelAll relies on to sweep
 * only operation cards when the user turns them off, yet no test
 * called it -- the decision matrix and the ID range were covered,
 * never the sweep predicate itself. If the boundary drifted, the
 * sweep could cancel the RemoteScanService foreground notification
 * (73115) or strand operation cards on screen.
 */
class OperationNotificationSweepIdTest {

    @Test
    fun sweepBoundaryIsExactlyOneHundredThousand() {
        assertFalse(OperationNotificationActionPolicy.isOperationNotificationId(99_999))
        assertTrue(OperationNotificationActionPolicy.isOperationNotificationId(100_000))
        assertTrue(OperationNotificationActionPolicy.isOperationNotificationId(100_001))
    }

    @Test
    fun sweepNeverClaimsTheScanForegroundIdOrBelow() {
        // 73115 is the RemoteScanService foreground notification.
        for (id in listOf(Int.MIN_VALUE, -1, 0, 1, 73_115, 99_999)) {
            assertFalse("$id", OperationNotificationActionPolicy.isOperationNotificationId(id))
        }
    }

    @Test
    fun sweepClaimsEverythingAtOrAboveTheBoundary() {
        // The predicate is a floor, not a range: even IDs far above
        // anything notificationId can mint are claimed, so cancelAll
        // must keep filtering by channel as it does today.
        for (id in listOf(100_000, 1_000_099_999, Int.MAX_VALUE)) {
            assertTrue("$id", OperationNotificationActionPolicy.isOperationNotificationId(id))
        }
    }

    @Test
    fun everyMintedOperationIdIsSwept() {
        val taskIds = listOf(
            0L, 1L, 42L, 73_115L, 999_999L, 999_999_999L,
            1_000_000_000L, Long.MAX_VALUE,
            -1L, -42L, -1_000_000_000L, Long.MIN_VALUE
        )
        for (taskId in taskIds) {
            val id = OperationNotifications.notificationId(taskId)
            assertTrue(
                "task $taskId minted $id outside the sweep",
                OperationNotificationActionPolicy.isOperationNotificationId(id)
            )
            assertNotEquals(73_115, id)
        }
    }

    @Test
    fun negativeTaskIdsWrapIntoTheSweepRange() {
        // Long.mod with a positive divisor never goes negative, so a
        // negative task ID wraps to the top of the range instead of
        // escaping below the sweep boundary.
        assertEquals(1_000_099_999, OperationNotifications.notificationId(-1L))
        assertEquals(100_000, OperationNotifications.notificationId(-1_000_000_000L))
        assertTrue(
            OperationNotificationActionPolicy.isOperationNotificationId(
                OperationNotifications.notificationId(Long.MIN_VALUE)
            )
        )
    }

    @Test
    fun taskIdsOneBillionApartShareAnId() {
        // Documented as-is: the range holds one billion IDs, so task
        // IDs a billion apart mint the same notification ID and the
        // later update replaces the earlier card.
        assertEquals(
            OperationNotifications.notificationId(42L),
            OperationNotifications.notificationId(1_000_000_042L)
        )
        assertEquals(
            OperationNotifications.notificationId(0L),
            OperationNotifications.notificationId(-1_000_000_000L)
        )
        // Nearby tasks still stay distinct.
        assertNotEquals(
            OperationNotifications.notificationId(42L),
            OperationNotifications.notificationId(43L)
        )
    }
}
