package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class RemoteTransferPathPolicyTest {
    private fun entry(path: String, directory: Boolean = true) =
        RemoteEntry(path.substringAfterLast('/'), path, directory, 0, "")

    @Test
    fun rejectsTraversalAndUnsafeSourceSegments() {
        val safe = entry("/Movies/episode.mkv", false)
        val traversal = entry("/Movies/../secret.txt", false)
        val unsafeName = RemoteEntry("../secret.txt", "/Movies/../secret.txt", false, 0, "")
        assertEquals(
            "Source or destination path contains an invalid path segment",
            RemoteTransferPathPolicy.validate("https://one", "/Movies/../", listOf(safe), "https://one", "/Archive")
        )
        assertEquals(
            "Source or destination path contains an invalid path segment",
            RemoteTransferPathPolicy.validate("https://one", "/Movies", listOf(safe), "https://one", "/Archive/../")
        )
        assertEquals(
            "A selected item has an invalid source path: ${traversal.path}",
            RemoteTransferPathPolicy.validate("https://one", "/Movies", listOf(traversal), "https://one", "/Archive")
        )
        assertEquals(
            "A selected item has an invalid source path: ${unsafeName.path}",
            RemoteTransferPathPolicy.validate("https://one", "/Movies", listOf(unsafeName), "https://two", "/Archive")
        )
    }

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

    @Test
    fun sameAccountOtherSpellingStillGuarded() {
        val folder = entry("/Movies/Series")
        // Host case / default port / trailing slash is the same
        // account, so into-itself and same-folder guards still run.
        assertEquals(
            "A folder cannot be copied or moved inside itself",
            RemoteTransferPathPolicy.validate(
                "https://Example.COM:443/", "/Movies", listOf(folder),
                "https://example.com", "/Movies/Series/Season 1"
            ),
        )
        assertEquals(
            "Source and destination are the same folder",
            RemoteTransferPathPolicy.validate(
                "https://example.com", "/Movies", listOf(entry("/Movies/a", false)),
                " HTTPS://EXAMPLE.com:443/ ", "/Movies/"
            ),
        )
        // A non-default port is a different account: allowance stays.
        assertEquals(
            null,
            RemoteTransferPathPolicy.validate(
                "https://example.com:8443", "/Movies", listOf(folder),
                "https://example.com", "/Movies/Series"
            ),
        )
    }

    @Test
    fun repeatedSlashDestinationStillGuarded() {
        val folder = entry("/Movies/Series")
        assertEquals(
            "A folder cannot be copied or moved inside itself",
            RemoteTransferPathPolicy.validate("https://one", "/Movies", listOf(folder), "https://one", "//Movies//Series//Season 1"),
        )
        assertEquals(
            "Source and destination are the same folder",
            RemoteTransferPathPolicy.validate("https://one", "/Movies", listOf(entry("/Movies/a", false)), "https://one", "//Movies//"),
        )
        // Unrelated repeated-slash destination stays allowed.
        assertEquals(null, RemoteTransferPathPolicy.validate("https://one", "/Movies", listOf(folder), "https://one", "//Archive//2026"))
    }
}
