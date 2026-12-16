package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class AnalyticsSnapshotSinglePassTest {
    private fun local(name: String, mime: String, size: Long) =
        MediaItem(0, name, "local://$name", size, mime, 0, "")

    private fun cloud(name: String, directory: Boolean = false, size: Long = 0) =
        AnalyticsCloudFile("https://list.example", name, directory, size, "/$name")

    @Test
    fun mimeForNameIsCalledOncePerCloudFileAndNeverForFolders() {
        var calls = 0
        val result = AnalyticsSnapshotBuilder.build(
            localItems = listOf(local("a.mp4", "video/mp4", 10)),
            cloudItems = listOf(
                cloud("movie.mkv", size = 20),
                cloud("song.mp3", size = 30),
                cloud("Folder", directory = true, size = 999)
            ),
            mimeForName = { name ->
                calls++
                if (name.endsWith(".mkv")) "video/*" else "audio/*"
            }
        )
        assertEquals(2, calls)
        assertEquals(3, result.files)
        assertEquals(1, result.folders)
        assertEquals(60L, result.totalBytes)
        assertEquals(2, result.videoCount)
        assertEquals(1, result.audioCount)
        assertEquals(0, result.otherCount)
    }

    @Test
    fun negativeSizesAreSummedAsBeforeAndCategoriesStayExclusive() {
        val result = AnalyticsSnapshotBuilder.build(
            localItems = listOf(
                local("neg.mp4", "video/mp4", -5),
                local("doc.pdf", "application/pdf", 15),
                local("img.jpg", "image/jpeg", 10)
            ),
            cloudItems = listOf(cloud("notes.txt", size = 5)),
            mimeForName = { "text/plain" }
        )
        assertEquals(25L, result.totalBytes)
        assertEquals(1, result.videoCount)
        assertEquals(1, result.imageCount)
        assertEquals(2, result.documentCount)
        assertEquals(0, result.otherCount)
    }

    @Test
    fun largestFilesKeepsTieOrderExcludesFoldersAndHonoursLimit() {
        val localItems = listOf(
            local("same.bin", "application/octet-stream", 100),
            local("small.bin", "application/octet-stream", 1)
        )
        val cloudItems = listOf(
            "b-account" to cloud("same.bin", size = 100),
            "A-account" to cloud("same.bin", size = 100),
            "a-account" to cloud("aaa.bin", size = 100),
            "z-account" to cloud("huge-folder", directory = true, size = 10_000)
        )
        val top = AnalyticsLargestFiles.top(localItems, cloudItems, limit = 3)
        assertEquals(3, top.size)
        // Size ties: account label (case-insensitive), then path, then input order.
        assertEquals("A-account", top[0].accountLabel)
        assertEquals("/aaa.bin", top[0].path)
        assertEquals("A-account", top[1].accountLabel)
        assertEquals("/same.bin", top[1].path)
        assertEquals("b-account", top[2].accountLabel)
        assertEquals(emptyList<AnalyticsLargestFile>(), AnalyticsLargestFiles.top(localItems, cloudItems, limit = 0))
    }

    @Test
    fun largestFilesMatchesFullSortOnDeterministicLibrary() {
        val localItems = (0 until 60).map { i ->
            local("local$i.bin", "application/octet-stream", (i * 37 % 50).toLong())
        }
        val cloudItems = (0 until 60).map { i ->
            "acct${i % 3}" to cloud("cloud$i.bin", directory = i % 7 == 0, size = (i * 53 % 50).toLong())
        }
        val expected = (localItems.map {
            AnalyticsLargestFile("Device", it.name, it.uri, it.size)
        } + cloudItems.filterNot { it.second.isDirectory }.map { (account, item) ->
            AnalyticsLargestFile(account, item.name, item.path, item.size)
        }).sortedWith(
            compareByDescending<AnalyticsLargestFile> { it.size }
                .thenBy { it.accountLabel.lowercase() }
                .thenBy { it.path.lowercase() }
        ).take(10)
        assertEquals(expected, AnalyticsLargestFiles.top(localItems, cloudItems, limit = 10))
    }
}
