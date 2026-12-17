package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ManualTransferRenamePolicyTest {

    private fun conflict(
        name: String,
        reason: BulkTransferConflictReason =
            BulkTransferConflictReason.DESTINATION_EXISTS
    ) = BulkTransferConflict(
        RemoteEntry(name, "/dest/$name", false, 1L, ""),
        reason
    )

    @Test
    fun acceptsFreeSafeNamesAndReservesThemCaseInsensitively() {
        val plan = ManualTransferRenamePolicy.plan(
            listOf(
                ManualRenameRequest(conflict("a.mkv"), "  A-copy.mkv "),
                ManualRenameRequest(conflict("b.mkv"), "a-COPY.mkv")
            ),
            destinationNames = setOf("a.mkv", "b.mkv")
        )
        assertEquals("A-copy.mkv", plan.entries[0].acceptedName)
        assertEquals(
            ManualRenameRejection.DUPLICATE_PROPOSED_NAME,
            plan.entries[1].rejection
        )
        assertFalse(plan.allAccepted)
    }

    @Test
    fun keepingExistingDestinationNameIsRejectedNeverReplaced() {
        val plan = ManualTransferRenamePolicy.plan(
            listOf(ManualRenameRequest(conflict("movie.mkv"), "MOVIE.mkv")),
            destinationNames = setOf("movie.mkv")
        )
        assertNull(plan.entries[0].acceptedName)
        assertEquals(
            ManualRenameRejection.SAME_AS_EXISTING_DESTINATION,
            plan.entries[0].rejection
        )
        assertEquals("movie (1).mkv", plan.entries[0].suggestedName)
    }

    @Test
    fun firstDuplicateMayKeepItsFreeOriginalName() {
        val plan = ManualTransferRenamePolicy.plan(
            listOf(
                ManualRenameRequest(
                    conflict("movie.mkv", BulkTransferConflictReason.DUPLICATE_SELECTION),
                    "movie.mkv"
                )
            ),
            destinationNames = emptySet()
        )
        assertTrue(plan.allAccepted)
        assertEquals("movie.mkv", plan.entries[0].acceptedName)
    }

    @Test
    fun blankUnsafeAndTakenNamesAreRejectedWithoutReserving() {
        val plan = ManualTransferRenamePolicy.plan(
            listOf(
                ManualRenameRequest(conflict("a.mkv"), "  "),
                ManualRenameRequest(conflict("b.mkv"), "../evil.mkv"),
                ManualRenameRequest(conflict("c.mkv"), "taken.mkv"),
                // Rejected names reserve nothing, so this later free name works.
                ManualRenameRequest(conflict("d.mkv"), "free.mkv")
            ),
            destinationNames = setOf("a.mkv", "b.mkv", "c.mkv", "d.mkv", "taken.mkv"),
            allowedNames = setOf("allowed.mkv")
        )
        assertEquals(ManualRenameRejection.BLANK, plan.entries[0].rejection)
        assertEquals(ManualRenameRejection.UNSAFE_NAME, plan.entries[1].rejection)
        assertEquals(
            ManualRenameRejection.NAME_ALREADY_EXISTS,
            plan.entries[2].rejection
        )
        assertEquals("free.mkv", plan.entries[3].acceptedName)
        assertEquals(3, plan.rejected.size)
    }

    @Test
    fun allowedNamesBlockManualTargets() {
        val plan = ManualTransferRenamePolicy.plan(
            listOf(ManualRenameRequest(conflict("a.mkv"), "allowed.mkv")),
            destinationNames = setOf("a.mkv"),
            allowedNames = setOf("ALLOWED.mkv")
        )
        assertEquals(
            ManualRenameRejection.NAME_ALREADY_EXISTS,
            plan.entries[0].rejection
        )
    }
}
