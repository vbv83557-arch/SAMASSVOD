package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class TransferFreshListingPolicyTest {
    private fun page(stale: Boolean) = DirectoryPage(
        parent = "/destination",
        items = emptyList(),
        total = 0,
        writable = true,
        fromStaleCache = stale
    )

    @Test
    fun freshListingIsAccepted() {
        val fresh = page(stale = false)
        assertTrue(TransferFreshListingPolicy.isFresh(fresh))
        assertEquals(fresh, TransferFreshListingPolicy.requireFresh(fresh, "Destination conflict check"))
    }

    @Test
    fun staleListingIsRejectedWithPurposeAndNoOverwritePromise() {
        val stale = page(stale = true)
        assertFalse(TransferFreshListingPolicy.isFresh(stale))
        try {
            TransferFreshListingPolicy.requireFresh(stale, "Destination conflict check")
            fail("stale listing must not prove the destination is empty")
        } catch (error: IllegalStateException) {
            assertTrue(error.message.orEmpty().contains("Destination conflict check"))
            assertTrue(error.message.orEmpty().contains("stale cached listing"))
            assertTrue(error.message.orEmpty().contains("nothing was overwritten or deleted"))
        }
    }

    @Test
    fun staleSourceFolderListingIsRejectedBeforeCopyingChildren() {
        try {
            TransferFreshListingPolicy.requireFresh(page(stale = true), "Copying a source folder")
            fail("stale children must not be copied as if complete")
        } catch (error: IllegalStateException) {
            assertTrue(error.message.orEmpty().contains("Copying a source folder"))
        }
    }
}
