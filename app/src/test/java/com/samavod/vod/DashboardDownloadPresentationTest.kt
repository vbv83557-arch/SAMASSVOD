package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardDownloadPresentationTest {
    private fun task(id: Long, type: String, status: String) = FileOperation(
        id = id,
        type = type,
        source = "/remote/file-$id",
        target = "content://downloads/$id",
        total = 1,
        completed = 0,
        status = status,
        error = "",
        created = id,
        updated = id,
        resumePayload = ""
    )

    @Test fun includesOnlyActiveDownloadTasksAndKeepsNewestFirst() {
        val tasks = listOf(
            task(5, "Download", "Running"),
            task(4, "Upload", "Running"),
            task(3, "Download", "Waiting"),
            task(2, "Download", "Paused"),
            task(1, "Download", "Completed")
        )

        assertEquals(listOf(5L, 3L, 2L), DashboardDownloadPresentation.active(tasks).map { it.id })
    }

    @Test fun limitsDashboardToThreeActiveDownloads() {
        val tasks = (1L..5L).map { task(it, "Download", "Running") }

        assertEquals(listOf(5L, 4L, 3L), DashboardDownloadPresentation.active(tasks).map { it.id })
    }

    @Test fun paddedAndCaseVariantSpellingsAreStillActiveDownloads() {
        val tasks = listOf(
            task(5, " Download ", " running "),
            task(4, "download", "WAITING"),
            task(3, "Download", " Paused"),
            task(2, " Upload ", "Running"),
            task(1, "Download", " Completed ")
        )

        assertEquals(listOf(5L, 4L, 3L), DashboardDownloadPresentation.active(tasks).map { it.id })
    }
}
