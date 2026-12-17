package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferConflictKindPolicyTest {
    @Test
    fun classifyCoversAllFourKinds() {
        assertEquals(TransferConflictKind.FILE_OVER_FILE, TransferConflictKindPolicy.classify(false, false))
        assertEquals(TransferConflictKind.DIR_OVER_DIR, TransferConflictKindPolicy.classify(true, true))
        assertEquals(TransferConflictKind.FILE_OVER_DIR, TransferConflictKindPolicy.classify(false, true))
        assertEquals(TransferConflictKind.DIR_OVER_FILE, TransferConflictKindPolicy.classify(true, false))
    }

    @Test
    fun replaceOnlyOfferedForFileOverFile() {
        assertTrue(TransferConflictAction.REPLACE in TransferConflictKindPolicy.allowedActions(TransferConflictKind.FILE_OVER_FILE))
        listOf(
            TransferConflictKind.DIR_OVER_DIR,
            TransferConflictKind.FILE_OVER_DIR,
            TransferConflictKind.DIR_OVER_FILE
        ).forEach { kind ->
            assertTrue(TransferConflictAction.REPLACE !in TransferConflictKindPolicy.allowedActions(kind))
            assertTrue(TransferConflictAction.RENAME in TransferConflictKindPolicy.allowedActions(kind))
            assertTrue(TransferConflictAction.SKIP in TransferConflictKindPolicy.allowedActions(kind))
        }
    }

    @Test
    fun confirmedReplaceOfFolderIsStillRejected() {
        val decision = TransferConflictDecision(TransferConflictAction.REPLACE, confirmed = true)
        listOf(
            TransferConflictKind.DIR_OVER_DIR,
            TransferConflictKind.FILE_OVER_DIR,
            TransferConflictKind.DIR_OVER_FILE
        ).forEach { kind ->
            assertTrue(TransferConflictKindPolicy.guard(kind, decision) is TransferConflictResolution.Reject)
        }
    }

    @Test
    fun fileOverFileAndNonReplaceDecisionsPassThrough() {
        assertNull(
            TransferConflictKindPolicy.guard(
                TransferConflictKind.FILE_OVER_FILE,
                TransferConflictDecision(TransferConflictAction.REPLACE, confirmed = true)
            )
        )
        assertNull(
            TransferConflictKindPolicy.guard(
                TransferConflictKind.DIR_OVER_DIR,
                TransferConflictDecision(TransferConflictAction.RENAME, newName = "Season (1)")
            )
        )
        assertNull(
            TransferConflictKindPolicy.guard(
                TransferConflictKind.FILE_OVER_DIR,
                TransferConflictDecision(TransferConflictAction.SKIP)
            )
        )
    }
}
