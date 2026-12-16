package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 4 task 9: operation notification IDs must never collide with the
 * RemoteScanService foreground notification ID (73115), or an operation
 * update could replace the scan FGS notification (or vice versa).
 */
class OperationNotificationIdTest {

    @Test
    fun idsStayInTheirOwnRange() {
        for (taskId in listOf(0L, 1L, 73115L, 999_999L, 1_000_000_000L, Long.MAX_VALUE)) {
            val id = OperationNotifications.notificationId(taskId)
            assertTrue("id $id for task $taskId below range", id >= 100_000)
            assertTrue("id $id for task $taskId above range", id < 1_000_100_000)
            assertNotEquals(73115, id)
        }
    }

    @Test
    fun idsAreStableAndDistinctForNearbyTasks() {
        assertEquals(
            OperationNotifications.notificationId(42L),
            OperationNotifications.notificationId(42L)
        )
        assertNotEquals(
            OperationNotifications.notificationId(42L),
            OperationNotifications.notificationId(43L)
        )
    }
}
