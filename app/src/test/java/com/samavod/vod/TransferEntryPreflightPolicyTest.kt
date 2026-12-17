package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferEntryPreflightPolicyTest {
    private fun entry(
        name: String = "a.mkv",
        parent: String = "/src",
        targetParent: String = "/dst",
        targetName: String = name,
        size: Long = 10L,
        directory: Boolean = false
    ) = CrossAccountTransfer.PathEntry(
        FileItem(name, "$parent/$name", directory, size, ""),
        parent, targetParent, targetName
    )

    @Test
    fun validBatchAndZeroByteFilePass() {
        assertNull(TransferEntryPreflightPolicy.firstInvalid(listOf(entry(), entry("b.mkv", size = 0L))))
        assertNull(TransferEntryPreflightPolicy.firstInvalid(emptyList()))
    }

    @Test
    fun negativeFileSizeIsRejectedBeforeAnyMutation() {
        val invalid = TransferEntryPreflightPolicy.firstInvalid(listOf(entry(), entry("b.mkv", size = -1L)))
        assertEquals(1, invalid?.index)
        assertTrue(invalid!!.reason.contains("size is unknown"))
    }

    @Test
    fun directorySizeIsIgnored() {
        assertNull(TransferEntryPreflightPolicy.invalidReason(entry("folder", size = -1L, directory = true)))
    }

    @Test
    fun mismatchedSourceParentAndUnsafeTargetNameAreRejected() {
        assertTrue(
            TransferEntryPreflightPolicy.invalidReason(entry().copy(sourceParent = "/other"))!!
                .contains("Source parent does not match")
        )
        assertTrue(
            TransferEntryPreflightPolicy.invalidReason(entry(targetName = "../escape"))!!
                .contains("not a safe path segment")
        )
    }

    @Test
    fun firstInvalidWinsSoBatchReportsOneCause() {
        val invalid = TransferEntryPreflightPolicy.firstInvalid(
            listOf(entry("a.mkv", size = -5L), entry("b.mkv", targetName = "x/y"))
        )
        assertEquals(0, invalid?.index)
    }
}
