package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import kotlin.random.Random

class TransferRenameBatchSinglePassTest {
    // Reference: the old batch loop, which rebuilt and lowercased the whole
    // taken set for every name through the public single-name entry point.
    private fun oldPlanBatchNames(names: List<String>, destinationNames: Set<String>): List<String> {
        val taken = destinationNames.toMutableSet()
        return names.map { name ->
            val planned = TransferRenamePlanner.suggestAvailableName(name, taken)
            taken += planned
            planned
        }
    }

    @Test
    fun batchMatchesOldLoopOnCaseDuplicatesAndExtensions() {
        val destination = setOf("a.txt", "A (1).TXT", "movie.mkv", ".hidden", "folder")
        val names = listOf(
            "a.txt", "A.TXT", "a.txt", "movie.mkv", "new.mkv", ".hidden",
            "folder", "folder", "archive.tar.gz", "archive.tar.gz", "  spaced.txt  "
        )
        assertEquals(oldPlanBatchNames(names, destination),
            TransferRenamePlanner.planBatchNames(names, destination))
        assertEquals(
            listOf("a (2).txt", "A (3).TXT", "a (4).txt"),
            TransferRenamePlanner.planBatchNames(listOf("a.txt", "A.TXT", "a.txt"), destination)
        )
    }

    @Test
    fun batchMatchesOldLoopOnRandomCases() {
        val random = Random(24)
        val pool = listOf("a.txt", "A.TXT", "b.mkv", "B (1).mkv", "c", ".hidden", "d.tar.gz", "e (2).txt")
        repeat(500) {
            val destination = pool.shuffled(random).take(random.nextInt(0, pool.size + 1)).toSet()
            val names = List(random.nextInt(0, 12)) { pool[random.nextInt(pool.size)] }
            assertEquals(oldPlanBatchNames(names, destination),
                TransferRenamePlanner.planBatchNames(names, destination))
        }
    }

    @Test
    fun batchRejectsUnsafeNameAndHandlesLargeDestination() {
        assertThrows(IllegalArgumentException::class.java) {
            TransferRenamePlanner.planBatchNames(listOf("ok.txt", "bad/name.txt"), emptySet())
        }
        val destination = (1..5_000).map { "file$it.mkv" }.toSet()
        assertEquals(
            listOf("file1 (1).mkv", "FILE1 (2).MKV", "fresh.mkv"),
            TransferRenamePlanner.planBatchNames(listOf("file1.mkv", "FILE1.MKV", "fresh.mkv"), destination)
        )
    }
}
