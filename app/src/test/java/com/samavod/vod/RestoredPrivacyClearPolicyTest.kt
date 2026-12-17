package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class RestoredPrivacyClearPolicyTest {

    @Test fun explicitFalseClearsOnlyItsOwnStore() {
        assertEquals(
            RestoredPrivacyClearPolicy.Decision(clearRecentHistory = true, clearDiagnosticLogs = false),
            RestoredPrivacyClearPolicy.decide(recentHistoryRestored = false, diagnosticLoggingRestored = true),
        )
        assertEquals(
            RestoredPrivacyClearPolicy.Decision(clearRecentHistory = false, clearDiagnosticLogs = true),
            RestoredPrivacyClearPolicy.decide(recentHistoryRestored = true, diagnosticLoggingRestored = false),
        )
        assertEquals(
            RestoredPrivacyClearPolicy.Decision(clearRecentHistory = true, clearDiagnosticLogs = true),
            RestoredPrivacyClearPolicy.decide(recentHistoryRestored = false, diagnosticLoggingRestored = false),
        )
    }

    @Test fun explicitTrueKeepsExistingData() {
        assertEquals(
            RestoredPrivacyClearPolicy.Decision(clearRecentHistory = false, clearDiagnosticLogs = false),
            RestoredPrivacyClearPolicy.decide(recentHistoryRestored = true, diagnosticLoggingRestored = true),
        )
    }

    @Test fun missingKeysRestoreDefaultsAndClearNothing() {
        assertEquals(
            RestoredPrivacyClearPolicy.Decision(clearRecentHistory = false, clearDiagnosticLogs = false),
            RestoredPrivacyClearPolicy.decide(recentHistoryRestored = null, diagnosticLoggingRestored = null),
        )
    }
}
