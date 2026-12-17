package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BulkTransferPreflightPolicyTest {
    private fun file(name: String, path: String) =
        RemoteEntry(name, path, false, 10L, "2025-01-01T00:00:00Z")

    @Test
    fun destinationConflictsAreCaseInsensitiveAndNeverAllowed() {
        val conflicting = file("movie.MKV", "/source/movie.MKV")
        val unique = file("Other.mkv", "/source/Other.mkv")

        val result = BulkTransferPreflightPolicy.evaluate(
            listOf(conflicting, unique),
            setOf("MOVIE.mkv")
        )

        assertEquals(listOf("/source/Other.mkv"), result.allowed.map { it.path })
        assertEquals(1, result.conflicts.size)
        assertEquals(BulkTransferConflictReason.DESTINATION_EXISTS, result.conflicts.single().reason)
    }

    @Test
    fun everyDuplicateSelectedNameIsConflicted() {
        val first = file("episode.mkv", "/source/one/episode.mkv")
        val second = file("EPISODE.MKV", "/source/two/EPISODE.MKV")
        val unique = file("film.mp4", "/source/film.mp4")

        val result = BulkTransferPreflightPolicy.evaluate(listOf(first, second, unique), emptySet())

        assertEquals(listOf("/source/film.mp4"), result.allowed.map { it.path })
        assertEquals(setOf(first.path, second.path), result.conflicts.map { it.item.path }.toSet())
        assertTrue(result.conflicts.all { it.reason == BulkTransferConflictReason.DUPLICATE_SELECTION })
    }

    @Test
    fun paddedSpellingsShareOneIdentity() {
        val paddedDestination = file("movie.mkv", "/source/movie.mkv")
        val paddedItem = file(" other.mkv ", "/source/other.mkv")
        val unique = file("film.mp4", "/source/film.mp4")

        val destinationResult = BulkTransferPreflightPolicy.evaluate(
            listOf(paddedDestination, paddedItem, unique),
            setOf(" movie.MKV ", "OTHER.mkv")
        )

        assertEquals(listOf("/source/film.mp4"), destinationResult.allowed.map { it.path })
        assertEquals(2, destinationResult.conflicts.size)
        assertTrue(destinationResult.conflicts.all {
            it.reason == BulkTransferConflictReason.DESTINATION_EXISTS
        })

        val first = file("episode.mkv", "/source/one/episode.mkv")
        val second = file(" EPISODE.MKV ", "/source/two/episode.mkv")
        val duplicateResult = BulkTransferPreflightPolicy.evaluate(
            listOf(first, second, unique), emptySet()
        )

        assertEquals(listOf("/source/film.mp4"), duplicateResult.allowed.map { it.path })
        assertEquals(setOf(first.path, second.path), duplicateResult.conflicts.map { it.item.path }.toSet())
        assertTrue(duplicateResult.conflicts.all {
            it.reason == BulkTransferConflictReason.DUPLICATE_SELECTION
        })
    }

    @Test
    fun allUniqueItemsAreAllowedWhenNoDestinationConflictExists() {
        val items = listOf(file("one.mkv", "/one.mkv"), file("two.mkv", "/two.mkv"))

        val result = BulkTransferPreflightPolicy.evaluate(items, emptySet())

        assertEquals(items.map { it.path }, result.allowed.map { it.path })
        assertTrue(result.conflicts.isEmpty())
    }
}
