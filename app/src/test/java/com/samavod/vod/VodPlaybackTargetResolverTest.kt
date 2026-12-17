package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VodPlaybackTargetResolverTest {
    @Test
    fun localLibraryEntryUsesExactLocalUri() {
        val local = MediaItem(0, "Film.mp4", "content://media/exact/42", 100, "video/mp4", 1, "")
        val file = FileItem("Film.mp4", "content://media/exact/42", false, 100, "2026-12-01")

        val target = VodPlaybackTargetResolver.resolve(file, listOf(local), "", false)

        assertTrue(target is VodPlaybackTarget.Local)
        assertEquals(local, (target as VodPlaybackTarget.Local).item)
    }

    @Test
    fun localEntryMatchesPaddedAndPathSpellingsButNotOtherTargets() {
        val padded = MediaItem(1, "Film.mp4", " content://media/exact/42 ", 100, "video/mp4", 1, "")
        val pathCopy = MediaItem(2, "Film.mkv", "//Movies//Film.mkv/", 100, "video/x-matroska", 1, "")

        val byUri = VodPlaybackTargetResolver.resolve(
            FileItem("Film.mp4", "content://media/exact/42", false, 100, ""),
            listOf(padded), "", false
        )
        val byPath = VodPlaybackTargetResolver.resolve(
            FileItem("Film.mkv", "/Movies/Film.mkv", false, 100, ""),
            listOf(pathCopy), "", false
        )
        val other = VodPlaybackTargetResolver.resolve(
            FileItem("Film.mp4", "content://media/exact/43", false, 100, ""),
            listOf(padded), "", false
        )

        assertEquals(padded, (byUri as VodPlaybackTarget.Local).item)
        assertEquals(pathCopy, (byPath as VodPlaybackTarget.Local).item)
        assertTrue(other is VodPlaybackTarget.RequiresConnection)
    }

    @Test
    fun connectedRemoteEntryPreservesExactOpenListPathAndMetadata() {
        val file = FileItem("Film.mkv", "/Movies/Arabic/Film.mkv", false, 987, "2026-12-02")

        val target = VodPlaybackTargetResolver.resolve(file, emptyList(), "https://list.example", true)

        assertTrue(target is VodPlaybackTarget.Remote)
        val remote = (target as VodPlaybackTarget.Remote).entry
        assertEquals("/Movies/Arabic/Film.mkv", remote.path)
        assertEquals("Film.mkv", remote.name)
        assertEquals(987L, remote.size)
        assertEquals("2026-12-02", remote.modified)
    }

    @Test
    fun remoteEntryRequiresConnectionWhenOfflineOrAccountMissing() {
        val file = FileItem("Film.mkv", "/Movies/Film.mkv", false, 100, "2026-12-01")

        val offline = VodPlaybackTargetResolver.resolve(file, emptyList(), "https://list.example", false)
        val noAccount = VodPlaybackTargetResolver.resolve(file, emptyList(), "", true)

        assertEquals(VodPlaybackTarget.RequiresConnection("/Movies/Film.mkv"), offline)
        assertEquals(VodPlaybackTarget.RequiresConnection("/Movies/Film.mkv"), noAccount)
    }
}
