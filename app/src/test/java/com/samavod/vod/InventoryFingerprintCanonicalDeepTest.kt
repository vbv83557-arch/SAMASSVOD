package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gap 24 (named extension after map 262's six): the direct
 * [InventoryFingerprintPolicy] path/algorithm canonicalisation that
 * decides whether a smart scan may skip an unchanged folder. The
 * existing tests reach it only through canonical(); no test called
 * canonicalPath, folderPath, or canonicalAlgorithm directly, so the
 * "folder:" prefix spellings and the kind-algorithm resolution were
 * pinned only for the few combinations canonical() was fed.
 */
class InventoryFingerprintCanonicalDeepTest {

    @Test
    fun canonicalPathRecognisesOnlyTheExactFolderPrefix() {
        assertEquals("", InventoryFingerprintPolicy.canonicalPath(""))
        assertEquals("", InventoryFingerprintPolicy.canonicalPath("   "))
        assertEquals("", InventoryFingerprintPolicy.canonicalPath("folder:"))
        assertEquals(
            "",
            InventoryFingerprintPolicy.canonicalPath("folder:   ")
        )
        assertEquals(
            "folder:/",
            InventoryFingerprintPolicy.canonicalPath("folder:/")
        )
        assertEquals(
            "folder:/Movies",
            InventoryFingerprintPolicy.canonicalPath("FOLDER://Movies//")
        )
        assertEquals(
            "folder:/Movies/a",
            InventoryFingerprintPolicy.canonicalPath("folder:Movies/./a")
        )
        assertEquals(
            "/Movies/a.mkv",
            InventoryFingerprintPolicy.canonicalPath("Movies//a.mkv")
        )
        // ".." is kept as written, for items and folders alike.
        assertEquals(
            "/../Movies",
            InventoryFingerprintPolicy.canonicalPath("/../Movies")
        )
        assertEquals(
            "folder:/../Movies",
            InventoryFingerprintPolicy.canonicalPath("folder:/../Movies")
        )
        // Pinned as-is: only the exact "folder:" prefix is special.
        // A near-miss stays an item path whose first segment carries
        // the colon, so it can never match a folder lookup.
        assertEquals(
            "/folderx:/Movies",
            InventoryFingerprintPolicy.canonicalPath("folderx:/Movies")
        )
        assertEquals(
            "/folder :/Movies",
            InventoryFingerprintPolicy.canonicalPath(" folder :/Movies")
        )
    }

    @Test
    fun folderPathHelperPrefixesRawPathsOnly() {
        assertEquals("", InventoryFingerprintPolicy.folderPath(""))
        assertEquals("", InventoryFingerprintPolicy.folderPath("  "))
        assertEquals("folder:/", InventoryFingerprintPolicy.folderPath("/"))
        assertEquals(
            "folder:/Movies",
            InventoryFingerprintPolicy.folderPath("//Movies//")
        )
        // Pinned as-is: "." is the root folder here, not blank.
        assertEquals("folder:/", InventoryFingerprintPolicy.folderPath("."))
        // Pinned as-is: the helper expects a raw folder path.
        // Feeding it an already-stored "folder:" path double-prefixes
        // instead of recognising its own output.
        assertEquals(
            "folder:/folder:/Movies",
            InventoryFingerprintPolicy.folderPath("folder:/Movies")
        )
    }

    @Test
    fun canonicalAlgorithmResolvesToThePathKind() {
        val item = InventoryFingerprintPolicy.ITEM_ALGORITHM
        val folder = InventoryFingerprintPolicy.FOLDER_ALGORITHM
        assertEquals(
            folder,
            InventoryFingerprintPolicy.canonicalAlgorithm("", true)
        )
        assertEquals(
            item,
            InventoryFingerprintPolicy.canonicalAlgorithm("   ", false)
        )
        // A known algorithm of the wrong kind becomes this kind's:
        // a folder fingerprint is never an item fingerprint.
        assertEquals(
            folder,
            InventoryFingerprintPolicy.canonicalAlgorithm(item, true)
        )
        assertEquals(
            item,
            InventoryFingerprintPolicy.canonicalAlgorithm(folder, false)
        )
        assertEquals(
            folder,
            InventoryFingerprintPolicy.canonicalAlgorithm(
                " samavod-folder-meta-sha256-v1 ", true
            )
        )
        // An unknown algorithm is kept trimmed with its case, so its
        // value is never compared as if it were ours.
        assertEquals(
            "Custom-V9",
            InventoryFingerprintPolicy.canonicalAlgorithm(
                " Custom-V9 ", true
            )
        )
        assertEquals(
            "Custom-V9",
            InventoryFingerprintPolicy.canonicalAlgorithm(
                " Custom-V9 ", false
            )
        )
        // A near-miss of a known name is unknown, not resolved.
        assertEquals(
            "$item-x",
            InventoryFingerprintPolicy.canonicalAlgorithm("$item-x", false)
        )
    }

    @Test
    fun entryKindDerivesFromTheStoredPathSpellingOnly() {
        val folder = InventoryFingerprintPolicy.Entry(
            "https://list.example", "folder:/Movies", "fp",
            InventoryFingerprintPolicy.FOLDER_ALGORITHM, 1L
        )
        assertTrue(folder.isFolder)
        assertEquals("/Movies", folder.folderPath)
        val item = InventoryFingerprintPolicy.Entry(
            "https://list.example", "/Movies", "fp",
            InventoryFingerprintPolicy.ITEM_ALGORITHM, 1L
        )
        assertFalse(item.isFolder)
        assertEquals("/Movies", item.folderPath)
        // Pinned as-is: isFolder is case-sensitive on the stored
        // path. canonical() lower-cases the prefix, but a raw entry
        // built or read back with "FOLDER:" reads as an item.
        val raw = InventoryFingerprintPolicy.Entry(
            "https://list.example", "FOLDER:/Movies", "fp",
            InventoryFingerprintPolicy.FOLDER_ALGORITHM, 1L
        )
        assertFalse(raw.isFolder)
        assertEquals("FOLDER:/Movies", raw.folderPath)
        val bare = InventoryFingerprintPolicy.Entry(
            "https://list.example", "folder:", "fp",
            InventoryFingerprintPolicy.FOLDER_ALGORITHM, 1L
        )
        assertTrue(bare.isFolder)
        assertEquals("", bare.folderPath)
    }

    @Test
    fun canonicalAccountMatchesTheInventoryIdentity() {
        assertEquals(
            "https://list.example",
            InventoryFingerprintPolicy.canonicalAccount(
                " HTTPS://List.Example:443/ "
            )
        )
        assertEquals(
            "https://list.example:8443",
            InventoryFingerprintPolicy.canonicalAccount(
                "https://list.example:8443/"
            )
        )
    }

    @Test
    fun dotPathsBecomeRootRowsInsteadOfBeingDropped() {
        // Pinned as-is: a restored "folder:." row canonicalises to
        // the root folder fingerprint, and a "." item row to a root
        // item, rather than being dropped as blank identity.
        val folder = InventoryFingerprintPolicy.canonical(
            "https://list.example", "folder:.", "fp", "", 1L, now = 10L
        )!!
        assertEquals("folder:/", folder.path)
        assertEquals(
            InventoryFingerprintPolicy.FOLDER_ALGORITHM, folder.algorithm
        )
        assertTrue(folder.isFolder)
        val item = InventoryFingerprintPolicy.canonical(
            "https://list.example", ".", "fp", "", 1L, now = 10L
        )!!
        assertEquals("/", item.path)
        assertEquals(
            InventoryFingerprintPolicy.ITEM_ALGORITHM, item.algorithm
        )
        assertFalse(item.isFolder)
        assertNull(
            InventoryFingerprintPolicy.canonical(
                "https://list.example", "folder:", "fp", "", 1L, now = 10L
            )
        )
    }
}
