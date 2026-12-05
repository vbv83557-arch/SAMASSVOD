package com.samavod.vod

internal object DashboardDownloadPresentation {
    fun active(tasks: List<FileOperation>): List<FileOperation> =
        tasks.filter {
            it.type.equals("Download", ignoreCase = true) &&
                it.status in setOf("Running", "Waiting", "Paused")
        }.take(3)
}
