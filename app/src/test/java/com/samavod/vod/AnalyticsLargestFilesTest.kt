package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class AnalyticsLargestFilesTest {
    private fun local(name: String, size: Long) =
        MediaItem(0, name, "local://$name", size, "application/octet-stream", 0, "")

    private fun cloud(name: String, size: Long, directory: Boolean = false, path: String = "/$name") =
        AnalyticsCloudFile("https://list.example", name, directory, size, path)

    @Test fun ranksLocalAndCloudFilesByActualSizeAndExcludesFolders() {
        val result = AnalyticsLargestFiles.top(
            localItems = listOf(local("local-small.bin", 10), local("local-large.bin", 90)),
            cloudItems = listOf(
                "Cloud A" to cloud("cloud-medium.bin", 50),
                "Cloud A" to cloud("folder", 999, directory = true)
            ),
            limit = 10
        )

        assertEquals(listOf("local-large.bin", "cloud-medium.bin", "local-small.bin"), result.map { it.name })
        assertEquals(listOf(90L, 50L, 10L), result.map { it.size })
    }

    @Test fun appliesLimitAndReturnsEmptyForNonPositiveLimit() {
        val locals = (1L..5L).map { local("file-$it.bin", it * 10) }
        assertEquals(listOf("file-5.bin", "file-4.bin"),
            AnalyticsLargestFiles.top(locals, emptyList(), 2).map { it.name })
        assertEquals(emptyList<AnalyticsLargestFile>(), AnalyticsLargestFiles.top(locals, emptyList(), 0))
    }

    @Test fun deterministicTieBreakUsesAccountAndPath() {
        val result = AnalyticsLargestFiles.top(
            emptyList(),
            listOf(
                "Z account" to cloud("same.bin", 100, path = "/z"),
                "A account" to cloud("same.bin", 100, path = "/a")
            )
        )
        assertEquals(listOf("A account", "Z account"), result.map { it.accountLabel })
    }
}
