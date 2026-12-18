package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class AnalyticsSnapshotBuilderDeepTest {

    private fun local(name: String, mime: String, size: Long, uri: String = "local://$name") =
        MediaItem(0, name, uri, size, mime, 0, "")

    private fun cloud(
        name: String,
        size: Long,
        directory: Boolean = false,
        path: String = name
    ) = AnalyticsCloudFile("https://list.example", name, directory, size, path)

    @Test
    fun mimeSpellingStripsParametersAndCaseButNotInnerSpaces() {
        assertEquals("video/mp4", AnalyticsSnapshotBuilder.mimeSpelling(" Video/MP4; codecs=avc1 "))
        assertEquals("video/mp4", AnalyticsSnapshotBuilder.mimeSpelling("video/mp4;"))
        assertEquals("", AnalyticsSnapshotBuilder.mimeSpelling(";video/mp4"))
        assertEquals("", AnalyticsSnapshotBuilder.mimeSpelling("   "))
        assertEquals("text/plain", AnalyticsSnapshotBuilder.mimeSpelling("TEXT/PLAIN;charset=utf-8"))
        // Only the outer spelling is normalised; a space before the
        // slash keeps it from matching any known prefix below.
        assertEquals("video / mp4", AnalyticsSnapshotBuilder.mimeSpelling("video / mp4"))
    }

    @Test
    fun classificationNeedsTheSlashAndExactPdf() {
        val result = AnalyticsSnapshotBuilder.build(
            localItems = listOf(
                local("a", "video", 1),
                local("b", "video/", 1),
                local("c", "audio", 1),
                local("d", "image/", 1),
                local("e", "text", 1),
                local("f", "text/", 1),
                local("g", "application/pdf; version=1", 1),
                local("h", "application/pdfx", 1),
                local("i", "application/x-pdf", 1),
                local("j", "", 1),
                local("k", "video / mp4", 1)
            ),
            cloudItems = emptyList(),
            mimeForName = { "video/mp4" }
        )
        assertEquals(11, result.files)
        assertEquals(1, result.videoCount)
        assertEquals(0, result.audioCount)
        assertEquals(1, result.imageCount)
        assertEquals(2, result.documentCount)
        assertEquals(7, result.otherCount)
    }

    @Test
    fun foldersAreNotClassifiedAndNegativeSizesFlowIntoTotal() {
        val classified = mutableListOf<String>()
        val result = AnalyticsSnapshotBuilder.build(
            localItems = listOf(local("neg.bin", "application/octet-stream", -50)),
            cloudItems = listOf(
                cloud("Folder", 999, directory = true),
                cloud("clip.mp4", -10),
                cloud("song.mp3", 100)
            ),
            mimeForName = { name ->
                classified += name
                if (name.endsWith(".mp4")) "video/mp4" else "audio/mpeg"
            }
        )
        // mimeForName is never consulted for a folder.
        assertEquals(listOf("clip.mp4", "song.mp3"), classified)
        assertEquals(3, result.files)
        assertEquals(1, result.folders)
        assertEquals(1, result.localFileCount)
        assertEquals(3, result.cloudEntryCount)
        // Negative sizes are not floored; they subtract as-is.
        assertEquals(40L, result.totalBytes)
        assertEquals(1, result.videoCount)
        assertEquals(1, result.audioCount)
        assertEquals(1, result.otherCount)
    }

    @Test
    fun totalBytesSaturatesOnOverflow() {
        // The running Long sum saturates instead of wrapping, so a
        // corrupt near-max size cannot flip the total negative.
        val result = AnalyticsSnapshotBuilder.build(
            localItems = listOf(
                local("huge.bin", "application/octet-stream", Long.MAX_VALUE),
                local("one.bin", "application/octet-stream", 1)
            ),
            cloudItems = emptyList(),
            mimeForName = { "*/*" }
        )
        assertEquals(Long.MAX_VALUE, result.totalBytes)
        assertEquals(2, result.otherCount)
        // The low end saturates too: negative sizes subtract as-is,
        // but the sum never wraps back to a positive total.
        val underflow = AnalyticsSnapshotBuilder.build(
            localItems = listOf(
                local("huge-neg.bin", "application/octet-stream", Long.MIN_VALUE),
                local("minus-one.bin", "application/octet-stream", -1)
            ),
            cloudItems = emptyList(),
            mimeForName = { "*/*" }
        )
        assertEquals(Long.MIN_VALUE, underflow.totalBytes)
    }

    @Test
    fun largestFilesLimitEdgesAndNegativeSizes() {
        val locals = listOf(
            local("zero.bin", "application/octet-stream", 0),
            local("neg.bin", "application/octet-stream", -5),
            local("pos.bin", "application/octet-stream", 5)
        )
        assertEquals(
            emptyList<AnalyticsLargestFile>(),
            AnalyticsLargestFiles.top(locals, emptyList(), -1)
        )
        assertEquals(
            listOf("pos.bin"),
            AnalyticsLargestFiles.top(locals, emptyList(), 1).map { it.name }
        )
        // A limit above the population returns everything, worst last;
        // negative sizes rank below zero rather than being dropped.
        assertEquals(
            listOf("pos.bin", "zero.bin", "neg.bin"),
            AnalyticsLargestFiles.top(locals, emptyList(), 99).map { it.name }
        )
        // Local entries are labelled Device and carry their uri as path.
        val top = AnalyticsLargestFiles.top(locals, emptyList(), 1).single()
        assertEquals("Device", top.accountLabel)
        assertEquals("local://pos.bin", top.path)
    }

    @Test
    fun largestFilesTieBreakIsCaseInsensitiveThenInputOrder() {
        val result = AnalyticsLargestFiles.top(
            emptyList(),
            listOf(
                "beta" to cloud("same.bin", 100, path = "/B"),
                "Alpha" to cloud("same.bin", 100, path = "/z"),
                "alpha" to cloud("same.bin", 100, path = "/A")
            ),
            limit = 10
        )
        // Account compares case-insensitively first (alpha before beta),
        // then path case-insensitively (/A before /z).
        assertEquals(listOf("/A", "/z", "/B"), result.map { it.path })

        // A full tie (size, account key, path key) keeps input order,
        // and the earlier entry is not evicted by the later twin when
        // the limit cuts between them.
        val twins = AnalyticsLargestFiles.top(
            listOf(local("first.bin", "application/octet-stream", 100, uri = "/same")),
            listOf("device" to cloud("second.bin", 100, path = "/SAME")),
            limit = 1
        )
        assertEquals(listOf("first.bin"), twins.map { it.name })
    }

    @Test
    fun largestFilesHeapEvictsWorstByFullRankNotJustSize() {
        val result = AnalyticsLargestFiles.top(
            emptyList(),
            listOf(
                "Z account" to cloud("z.bin", 100, path = "/z"),
                "A account" to cloud("a.bin", 100, path = "/a"),
                // Same size as both, but ranks ahead of Z: Z is evicted.
                "M account" to cloud("m.bin", 100, path = "/m"),
                // Ranks behind the current worst (M): rejected outright.
                "Y account" to cloud("y.bin", 100, path = "/y"),
                // Smaller than every retained candidate: rejected.
                "A account" to cloud("small.bin", 99, path = "/small")
            ),
            limit = 2
        )
        assertEquals(listOf("a.bin", "m.bin"), result.map { it.name })

        // Ascending input forces an eviction on nearly every offer.
        val ascending = (1L..20L).map { local("f$it.bin", "application/octet-stream", it) }
        assertEquals(
            listOf("f20.bin", "f19.bin", "f18.bin"),
            AnalyticsLargestFiles.top(ascending, emptyList(), 3).map { it.name }
        )
    }
}
