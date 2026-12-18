package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Item 15 gap 10 (named extension, not from the task-262 map): overlap
 * edges the first slice did not pin — the root folder, case and spelling
 * variants of the same path, a file whose name prefixes another path,
 * child-first ordering, and that a dropped entry never covers later ones.
 * On move a missed overlap deletes a source before its own pass runs.
 */
class TransferOverlapEdgeTest {
    private fun entry(
        source: String,
        dir: Boolean = false,
        targetParent: String = "/destination",
        targetName: String = source.trimEnd('/').substringAfterLast('/')
    ) = TransferOverlapInput(source, dir, targetParent, targetName)

    @Test fun moveRootFolderCoversEverythingAfterIt() {
        val plan = TransferOverlapPolicy.plan(
            listOf(
                entry("/", dir = true, targetName = "all"),
                entry("/Series/ep.mkv", targetParent = "/elsewhere")
            ),
            move = true
        )
        assertEquals(listOf(0), plan.keptIndices)
        assertEquals(
            TransferOverlapReason.OVERLAPS_SELECTED_ITEM_ON_MOVE, plan.dropped[0].reason
        )
    }

    @Test fun copyRootFolderOnlyCoversMirroredDestinations() {
        val mirrored = TransferOverlapPolicy.plan(
            listOf(
                entry("/", dir = true, targetParent = "/", targetName = "all"),
                entry("/ep.mkv", targetParent = "/all")
            ),
            move = false
        )
        assertEquals(listOf(0), mirrored.keptIndices)
        assertEquals(
            TransferOverlapReason.COVERED_BY_SELECTED_FOLDER, mirrored.dropped[0].reason
        )

        val elsewhere = TransferOverlapPolicy.plan(
            listOf(
                entry("/", dir = true, targetParent = "/", targetName = "all"),
                entry("/ep.mkv", targetParent = "/elsewhere")
            ),
            move = false
        )
        assertEquals(listOf(0, 1), elsewhere.keptIndices)
    }

    @Test fun caseTrailingSlashAndRelativeSpellingsStillOverlapOnMove() {
        val plan = TransferOverlapPolicy.plan(
            listOf(
                entry("Series/", dir = true),
                entry("/series/EP.mkv", targetParent = "/elsewhere")
            ),
            move = true
        )
        assertEquals(listOf(0), plan.keptIndices)
        assertEquals(1, plan.dropped[0].index)
    }

    @Test fun duplicateDestinationIgnoresCasePaddingAndParentSlash() {
        val plan = TransferOverlapPolicy.plan(
            listOf(
                entry("/a/movie.mkv", targetParent = "/destination/"),
                entry("/b/other.mkv", targetName = "  MOVIE.mkv ")
            ),
            move = false
        )
        assertEquals(listOf(0), plan.keptIndices)
        assertEquals(
            TransferOverlapReason.DUPLICATE_DESTINATION, plan.dropped[0].reason
        )
    }

    @Test fun fileNamePrefixIsNotAFolderCover() {
        // "/a" as a file does not contain "/a/b"; both passes can run.
        val plan = TransferOverlapPolicy.plan(
            listOf(
                entry("/a", targetParent = "/one"),
                entry("/a/b", targetParent = "/two")
            ),
            move = true
        )
        assertEquals(listOf(0, 1), plan.keptIndices)
        assertEquals(emptyList<TransferOverlapDrop>(), plan.dropped)
    }

    @Test fun copyChildFirstThenFolderToMirroredDestinationDropsFolder() {
        val plan = TransferOverlapPolicy.plan(
            listOf(
                entry("/Series/ep.mkv", targetParent = "/destination/Series"),
                entry("/Series", dir = true)
            ),
            move = false
        )
        assertEquals(listOf(0), plan.keptIndices)
        assertEquals(1, plan.dropped[0].index)
        assertEquals(0, plan.dropped[0].coveredByIndex)
        assertEquals(
            TransferOverlapReason.COVERED_BY_SELECTED_FOLDER, plan.dropped[0].reason
        )
    }

    @Test fun droppedEntryDoesNotCoverLaterEntries() {
        // The child is dropped as covered by the folder copy; the
        // grandchild copied elsewhere is still its own pass.
        val plan = TransferOverlapPolicy.plan(
            listOf(
                entry("/Series", dir = true),
                entry("/Series/ep.mkv", targetParent = "/destination/Series"),
                entry("/Series/ep.mkv", targetParent = "/elsewhere")
            ),
            move = false
        )
        assertEquals(listOf(0, 2), plan.keptIndices)
        assertEquals(1, plan.dropped.size)
        assertEquals(1, plan.dropped[0].index)
    }

    @Test fun sameSourceAndDestinationOnMoveReportsDuplicateDestination() {
        val plan = TransferOverlapPolicy.plan(
            listOf(entry("/movie.mkv"), entry("/movie.mkv")),
            move = true
        )
        assertEquals(listOf(0), plan.keptIndices)
        assertEquals(
            TransferOverlapReason.DUPLICATE_DESTINATION, plan.dropped[0].reason
        )
    }

    @Test fun emptyAndSingleEntryPlansKeepEverything() {
        assertEquals(
            TransferOverlapPlan(emptyList(), emptyList()),
            TransferOverlapPolicy.plan(emptyList(), move = true)
        )
        val single = TransferOverlapPolicy.plan(listOf(entry("/movie.mkv")), move = true)
        assertEquals(listOf(0), single.keptIndices)
        assertEquals(emptyList<TransferOverlapDrop>(), single.dropped)
    }
}
