package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class AnalyticsSnapshotBuilderTest {
    private fun local(name: String, mime: String, size: Long) =
        MediaItem(0, name, "local://$name", size, mime, 0, "")

    private fun cloud(
        account: String = "https://list.example",
        name: String,
        directory: Boolean = false,
        size: Long = 0
    ) = AnalyticsCloudFile(account, name, directory, size)

    private fun mimeFor(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "mkv", "mp4" -> "video/*"
        "mp3" -> "audio/*"
        "jpg", "png" -> "image/*"
        "pdf" -> "application/pdf"
        "txt", "srt" -> "text/plain"
        else -> "*/*"
    }

    @Test
    fun aggregatesLocalAndCloudFilesWithoutCountingFoldersAsFilesOrBytes() {
        val result = AnalyticsSnapshotBuilder.build(
            localItems = listOf(
                local("local.mp4", "video/mp4", 100),
                local("notes.txt", "text/plain", 20),
                local("archive.bin", "application/octet-stream", 30)
            ),
            cloudItems = listOf(
                cloud(name = "movie.mkv", size = 200),
                cloud(name = "cover.jpg", size = 40),
                cloud(name = "manual.pdf", size = 50),
                cloud(name = "music.mp3", size = 60),
                cloud(name = "unknown.dat", size = 70),
                cloud(name = "Folder", directory = true, size = 999)
            ),
            mimeForName = ::mimeFor
        )

        assertEquals(8, result.files)
        assertEquals(1, result.folders)
        assertEquals(3, result.localFileCount)
        assertEquals(6, result.cloudEntryCount)
        assertEquals(570L, result.totalBytes)
        assertEquals(2, result.videoCount)
        assertEquals(1, result.audioCount)
        assertEquals(1, result.imageCount)
        assertEquals(2, result.documentCount)
        assertEquals(2, result.otherCount)
    }

    @Test
    fun emptyIndexesProduceZeroCounts() {
        val result = AnalyticsSnapshotBuilder.build(emptyList(), emptyList(), ::mimeFor)

        assertEquals(0, result.files)
        assertEquals(0, result.folders)
        assertEquals(0, result.localFileCount)
        assertEquals(0, result.cloudEntryCount)
        assertEquals(0L, result.totalBytes)
        assertEquals(0, result.videoCount)
        assertEquals(0, result.audioCount)
        assertEquals(0, result.imageCount)
        assertEquals(0, result.documentCount)
        assertEquals(0, result.otherCount)
    }

    @Test
    fun textAndPdfAreDocumentsWhileUnclassifiedFilesRemainOther() {
        val result = AnalyticsSnapshotBuilder.build(
            localItems = listOf(
                local("captions.srt", "text/plain", 10),
                local("manual.pdf", "application/pdf", 20),
                local("opaque.dat", "application/octet-stream", 30)
            ),
            cloudItems = emptyList(),
            mimeForName = ::mimeFor
        )

        assertEquals(3, result.files)
        assertEquals(2, result.documentCount)
        assertEquals(1, result.otherCount)
    }
}
