package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class DashboardDownloadTopThreeTest {
    private fun task(
        id: Long,
        type: String = "Download",
        status: String = "Running",
        created: Long = id,
        tag: String = "task-$id"
    ) = FileOperation(
        id = id,
        type = type,
        source = tag,
        target = "content://downloads/$id",
        total = 1,
        completed = 0,
        status = status,
        error = "",
        created = created,
        updated = created,
        resumePayload = ""
    )

    /** The previous filter + full sort + take(3) implementation, as reference. */
    private fun reference(tasks: List<FileOperation>): List<FileOperation> =
        tasks.filter {
            it.type.trim().equals("Download", ignoreCase = true) &&
                it.status.trim().lowercase() in setOf("running", "waiting", "paused")
        }.sortedWith(compareByDescending<FileOperation> { it.created }.thenByDescending { it.id }).take(3)

    @Test fun statusAndTypeSpellingsAreCanonical() {
        val tasks = listOf(
            task(1, status = "running"),
            task(2, type = "DOWNLOAD", status = "Waiting"),
            task(3, type = "download", status = "Paused"),
            task(4, status = "RUNNING")
        )
        assertEquals(listOf(4L, 3L, 2L), DashboardDownloadPresentation.active(tasks).map { it.id })
    }

    @Test fun equalKeysKeepOriginalOrder() {
        val tasks = listOf(
            task(7, created = 100, tag = "first"),
            task(7, created = 100, tag = "second"),
            task(7, created = 100, tag = "third"),
            task(7, created = 100, tag = "fourth"),
            task(9, created = 100, tag = "higher-id")
        )
        assertEquals(
            listOf("higher-id", "first", "second"),
            DashboardDownloadPresentation.active(tasks).map { it.source }
        )
    }

    @Test fun matchesReferenceOnRandomLists() {
        val random = Random(2601)
        val types = listOf("Download", "download", "DOWNLOAD", "Upload", "Copy")
        val statuses = listOf("Running", "Waiting", "Paused", "running", "Completed", "Failed")
        repeat(500) {
            val tasks = List(random.nextInt(0, 30)) {
                task(
                    id = random.nextLong(0, 6),
                    type = types.random(random),
                    status = statuses.random(random),
                    created = random.nextLong(0, 6),
                    tag = "task-$it"
                )
            }
            assertEquals(
                reference(tasks).map { it.source },
                DashboardDownloadPresentation.active(tasks).map { it.source }
            )
        }
    }
}
