package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class RemoteTransferPathPolicyTest {
    private fun entry(path: String, directory: Boolean = true) =
        RemoteEntry(path.substringAfterLast('/'), path, directory, 0, "")

    @Test
    fun blocksSameFolderTransfers() {
        assertEquals(
            "Source and destination are the same folder",
            RemoteTransferPathPolicy.validate("https://one", "/Movies", listOf(entry("/Movies/a", false)), "https://one", "/Movies/"),
        )
    }

    @Test
    fun blocksSameParentForFilesFoundInRecursiveRulePreview() {
        assertEquals(
            "Source and destination are the same folder",
            RemoteTransferPathPolicy.validate(
                "https://one",
                "/",
                listOf(entry("/Movies/Season 1/episode.mkv", false)),
                "https://one",
                "/Movies/Season 1"
            )
        )
    }

    @Test
    fun blocksNoOpFolderTransferToItsCurrentParent() {
        assertEquals(
            "Source and destination are the same folder",
            RemoteTransferPathPolicy.validate(
                "https://one",
                "/Movies",
                listOf(entry("/Movies/Series")),
                "https://one",
                "/Movies"
            )
        )
    }

    @Test
    fun blocksMovingFolderIntoItselfOrDescendant() {
        val folder = entry("/Movies/Series")
        assertEquals(
            "A folder cannot be copied or moved inside itself",
            RemoteTransferPathPolicy.validate("https://one", "/Movies", listOf(folder), "https://one", "/Movies/Series"),
        )
        assertEquals(
            "A folder cannot be copied or moved inside itself",
            RemoteTransferPathPolicy.validate("https://one", "/Movies", listOf(folder), "https://one", "/Movies/Series/Season 1"),
        )
    }

    @Test
    fun allowsMovingNestedFileToRuleScopeRoot() {
        assertEquals(
            null,
            RemoteTransferPathPolicy.validate(
                "https://one",
                "/",
                listOf(entry("/Movies/Season 1/episode.mkv", false)),
                "https://one",
                "/"
            )
        )
    }

    @Test
    fun allowsUnrelatedAndCrossAccountDestinations() {
        val folder = entry("/Movies/Series")
        assertEquals(null, RemoteTransferPathPolicy.validate("https://one", "/Movies", listOf(folder), "https://one", "/Archive"))
        assertEquals(null, RemoteTransferPathPolicy.validate("https://one", "/Movies", listOf(folder), "https://two", "/Movies/Series"))
    }
}
