package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoBackupAfterFullScanPolicyTest {
    @Test
    fun completedFullScanTriggersWhenEnabled() {
        assertTrue(AutoBackupAfterFullScanPolicy.shouldTrigger(true, "FULL", "Completed", false))
        assertTrue(AutoBackupAfterFullScanPolicy.shouldTrigger(true, " full ", "completed", false))
    }

    @Test
    fun disabledSettingNeverTriggers() {
        assertFalse(AutoBackupAfterFullScanPolicy.shouldTrigger(false, "FULL", "Completed", false))
    }

    @Test
    fun partialCancelledAndTemporaryScansNeverTrigger() {
        assertFalse(AutoBackupAfterFullScanPolicy.shouldTrigger(true, "FULL", "Cancelled", false))
        assertFalse(AutoBackupAfterFullScanPolicy.shouldTrigger(true, "FULL", "Failed", false))
        assertFalse(AutoBackupAfterFullScanPolicy.shouldTrigger(true, "FULL", "Running", false))
        assertFalse(AutoBackupAfterFullScanPolicy.shouldTrigger(true, "TEMP", "Completed", false))
        assertFalse(AutoBackupAfterFullScanPolicy.shouldTrigger(true, null, "Completed", false))
        assertFalse(AutoBackupAfterFullScanPolicy.shouldTrigger(true, "FULL", null, false))
    }

    @Test
    fun oneRunTriggersAtMostOnce() {
        assertFalse(AutoBackupAfterFullScanPolicy.shouldTrigger(true, "FULL", "Completed", true))
    }
}
