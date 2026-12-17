package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class TransferDirectoryEnsurePolicyTest {
    private fun decision(name: String) = TransferDirectoryEnsurePolicy.Decision.valueOf(name)

    @Test fun existingDirectoryNeedsNoCreate() {
        assertEquals(decision("ENSURED"),
            TransferDirectoryEnsurePolicy.afterProbe(TransferDirectoryEnsurePolicy.Probe.EXISTS))
    }

    @Test fun missingDirectoryIsCreatedAndCancelledProbeStops() {
        assertEquals(decision("CREATE"),
            TransferDirectoryEnsurePolicy.afterProbe(TransferDirectoryEnsurePolicy.Probe.FAILED))
        assertEquals(decision("CANCELLED"),
            TransferDirectoryEnsurePolicy.afterProbe(TransferDirectoryEnsurePolicy.Probe.CANCELLED))
        assertEquals(decision("FAIL"),
            TransferDirectoryEnsurePolicy.afterProbe(TransferDirectoryEnsurePolicy.Probe.INDETERMINATE))
    }

    @Test fun failedCreateIsRecheckedOnceForTheConcurrentCreatorRace() {
        assertEquals(decision("RECHECK"),
            TransferDirectoryEnsurePolicy.afterCreate(TransferDirectoryEnsurePolicy.Probe.FAILED))
        assertEquals(decision("RECHECK"),
            TransferDirectoryEnsurePolicy.afterCreate(TransferDirectoryEnsurePolicy.Probe.INDETERMINATE))
        assertEquals(decision("ENSURED"),
            TransferDirectoryEnsurePolicy.afterCreate(TransferDirectoryEnsurePolicy.Probe.EXISTS))
        assertEquals(decision("CANCELLED"),
            TransferDirectoryEnsurePolicy.afterCreate(TransferDirectoryEnsurePolicy.Probe.CANCELLED))
    }

    @Test fun onlyAFreshListableDirectoryRescuesAFailedCreate() {
        assertEquals(decision("ENSURED"),
            TransferDirectoryEnsurePolicy.afterRecheck(TransferDirectoryEnsurePolicy.Probe.EXISTS))
        // Auth/network failures stay failures: never assume the folder exists.
        assertEquals(decision("FAIL"),
            TransferDirectoryEnsurePolicy.afterRecheck(TransferDirectoryEnsurePolicy.Probe.FAILED))
        assertEquals(decision("FAIL"),
            TransferDirectoryEnsurePolicy.afterRecheck(TransferDirectoryEnsurePolicy.Probe.INDETERMINATE))
        assertEquals(decision("CANCELLED"),
            TransferDirectoryEnsurePolicy.afterRecheck(TransferDirectoryEnsurePolicy.Probe.CANCELLED))
    }
}
