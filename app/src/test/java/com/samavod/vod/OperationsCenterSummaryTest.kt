package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class OperationsCenterSummaryTest {
    private fun task(
        id: Long,
        status: String,
        completed: Int = 0,
        total: Int = 4,
        error: String = ""
    ) = FileOperation(id, "Download", "src", "dst", total, completed, status, error, 0L, 0L)

    @Test
    fun emptyListHasEmptySignatureAndZeroCounters() {
        val summary = OperationsCenterSummary.summarize(emptyList())
        assertEquals("", summary.signature)
        assertEquals(0, summary.running + summary.waiting + summary.done + summary.failed)
        assertFalse(summary.hasActive)
    }

    @Test
    fun pausedIsActiveButNotCountedAndUnknownStatusesOnlyReachSignature() {
        val tasks = listOf(
            task(1, "Paused", completed = 2),
            task(2, "Cancelled"),
            task(3, "SomethingElse", error = "boom")
        )
        val summary = OperationsCenterSummary.summarize(tasks)
        assertEquals(
            "1:Paused:2:4:|2:Cancelled:0:4:|3:SomethingElse:0:4:boom",
            summary.signature
        )
        assertEquals(0, summary.running + summary.waiting + summary.done + summary.failed)
        assertTrue(summary.hasActive)
    }

    @Test
    fun matchesReferenceScansOnSeededRandomLists() {
        val statuses = listOf(
            "Running", "Waiting", "Paused", "Completed", "Retried",
            "Failed", "Cancelled", "running", ""
        )
        val random = Random(20261216)
        repeat(500) {
            val tasks = List(random.nextInt(0, 15)) { index ->
                task(
                    id = index.toLong(),
                    status = statuses.random(random),
                    completed = random.nextInt(0, 5),
                    total = random.nextInt(0, 5),
                    error = if (random.nextBoolean()) "" else "e$index"
                )
            }
            val summary = OperationsCenterSummary.summarize(tasks)
            assertEquals(
                tasks.joinToString("|") {
                    "${it.id}:${it.status}:${it.completed}:${it.total}:${it.error}"
                },
                summary.signature
            )
            assertEquals(tasks.count { it.status == "Running" }, summary.running)
            assertEquals(tasks.count { it.status == "Waiting" }, summary.waiting)
            assertEquals(
                tasks.count { it.status in setOf("Completed", "Retried") },
                summary.done
            )
            assertEquals(tasks.count { it.status == "Failed" }, summary.failed)
            assertEquals(
                tasks.any {
                    it.status == "Running" || it.status == "Waiting" || it.status == "Paused"
                },
                summary.hasActive
            )
        }
    }
}
