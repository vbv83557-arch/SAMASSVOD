package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class TransferOverlapPolicyTest {
    private fun entry(
        source: String,
        dir: Boolean = false,
        targetParent: String = "/destination",
        targetName: String = source.substringAfterLast('/')
    ) = TransferOverlapInput(source, dir, targetParent, targetName)

    @Test fun moveFolderAndChildDropsChild() {
        val plan = TransferOverlapPolicy.plan(
            listOf(entry("/Series", dir = true), entry("/Series/ep.mkv")), move = true
        )
        assertEquals(listOf(0), plan.keptIndices)
        assertEquals(1, plan.dropped.size)
        assertEquals(1, plan.dropped[0].index)
        assertEquals(0, plan.dropped[0].coveredByIndex)
        assertEquals(
            TransferOverlapReason.OVERLAPS_SELECTED_ITEM_ON_MOVE, plan.dropped[0].reason
        )
    }

    @Test fun moveChildThenFolderDropsFolder() {
        val plan = TransferOverlapPolicy.plan(
            listOf(entry("/Series/ep.mkv"), entry("/Series", dir = true)), move = true
        )
        assertEquals(listOf(0), plan.keptIndices)
        assertEquals(1, plan.dropped[0].index)
    }

    @Test fun copyFolderAndChildToMirroredDestinationDropsChild() {
        val plan = TransferOverlapPolicy.plan(
            listOf(
                entry("/Series", dir = true),
                entry("/Series/ep.mkv", targetParent = "/destination/Series")
            ),
            move = false
        )
        assertEquals(listOf(0), plan.keptIndices)
        assertEquals(
            TransferOverlapReason.COVERED_BY_SELECTED_FOLDER, plan.dropped[0].reason
        )
    }

    @Test fun copyChildElsewhereAlongsideFolderIsAllowed() {
        val plan = TransferOverlapPolicy.plan(
            listOf(
                entry("/Series", dir = true),
                entry("/Series/ep.mkv", targetParent = "/elsewhere")
            ),
            move = false
        )
        assertEquals(listOf(0, 1), plan.keptIndices)
        assertEquals(emptyList<TransferOverlapDrop>(), plan.dropped)
    }

    @Test fun sameDestinationTwiceDropsSecondEvenForDifferentSources() {
        val plan = TransferOverlapPolicy.plan(
            listOf(
                entry("/a/movie.mkv"),
                entry("/b/MOVIE.mkv", targetName = "movie.mkv")
            ),
            move = false
        )
        assertEquals(listOf(0), plan.keptIndices)
        assertEquals(
            TransferOverlapReason.DUPLICATE_DESTINATION, plan.dropped[0].reason
        )
    }

    @Test fun sameSourceToTwoDestinationsIsAllowedOnCopy() {
        val plan = TransferOverlapPolicy.plan(
            listOf(
                entry("/movie.mkv", targetParent = "/one"),
                entry("/movie.mkv", targetParent = "/two")
            ),
            move = false
        )
        assertEquals(listOf(0, 1), plan.keptIndices)
    }

    @Test fun siblingPrefixIsNotDescendant() {
        val plan = TransferOverlapPolicy.plan(
            listOf(entry("/Series", dir = true), entry("/Series2/ep.mkv")), move = true
        )
        assertEquals(listOf(0, 1), plan.keptIndices)
    }
}
