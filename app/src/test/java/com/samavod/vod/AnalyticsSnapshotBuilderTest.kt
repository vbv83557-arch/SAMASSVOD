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

    @Test
    fun twinMimeSpellingsCountInTheirRealBucket() {
        val result = AnalyticsSnapshotBuilder.build(
            localItems = listOf(
                local("movie.mkv", " Video/MP4; codecs=avc1 ", 100),
                local("song.mp3", "AUDIO/MPEG", 10),
                local("cover.jpg", " image/jpeg ; charset=binary", 10),
                local("manual.pdf", " Application/PDF ", 10),
                local("opaque.mkv", "application/octet-stream", 10)
            ),
            cloudItems = listOf(cloud(name = "clip.mp4", size = 50)),
            mimeForName = { " Video/MP4; codecs=avc1 " }
        )
        assertEquals(2, result.videoCount)
        assertEquals(1, result.audioCount)
        assertEquals(1, result.imageCount)
        assertEquals(1, result.documentCount)
        assertEquals(1, result.otherCount)
        assertEquals("video", AnalyticsDashboardBuilder.fileType(" Video/MP4; codecs=avc1 ", "movie.mkv"))
        assertEquals("document", AnalyticsDashboardBuilder.fileType(" Application/PDF ", "manual.pdf"))
        assertEquals("archive", AnalyticsDashboardBuilder.fileType("application/octet-stream", "backup.ZIP "))
        assertEquals("other", AnalyticsDashboardBuilder.fileType("application/octet-stream", "opaque.mkv"))
    }
}
