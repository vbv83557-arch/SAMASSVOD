package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class DuplicateCleanupPolicyTest {
    private fun item(name: String, uri: String, modified: Long) =
        MediaItem(0, name, uri, 100, "video/mp4", modified, "hash")

    @Test
    fun protectsNewestCopyWhenEveryDuplicateIsSelected() {
        val group = listOf(
            item("movie.mp4", "content://old", 100),
            item("movie-copy.mp4", "content://new", 200)
        )

        assertEquals(setOf("content://new"), DuplicateCleanupPolicy.protectedUris(group.let(::listOf), setOf("content://old", "content://new")))
        assertEquals(setOf("content://old"), DuplicateCleanupPolicy.safeSelection(group.let(::listOf), setOf("content://old", "content://new")))
    }

    @Test
    fun allowsRemovingSelectedSubsetWithoutBlockingRemainingCopy() {
        val group = listOf(
            item("movie.mp4", "content://old", 100),
            item("movie-copy.mp4", "content://new", 200)
        )

        assertEquals(emptySet<String>(), DuplicateCleanupPolicy.protectedUris(group.let(::listOf), setOf("content://old")))
        assertEquals(setOf("content://old"), DuplicateCleanupPolicy.safeSelection(group.let(::listOf), setOf("content://old")))
    }

    @Test
    fun protectsOneNewestCopyInEachFullySelectedGroup() {
        val first = listOf(item("a.mp4", "content://a1", 1), item("a2.mp4", "content://a2", 2))
        val second = listOf(item("b.mp4", "content://b1", 3), item("b2.mp4", "content://b2", 4))
        val requested = setOf("content://a1", "content://a2", "content://b1", "content://b2")

        assertEquals(setOf("content://a2", "content://b2"), DuplicateCleanupPolicy.protectedUris(listOf(first, second), requested))
        assertEquals(setOf("content://a1", "content://b1"), DuplicateCleanupPolicy.safeSelection(listOf(first, second), requested))
    }
}
