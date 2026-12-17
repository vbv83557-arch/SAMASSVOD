package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InventoryFingerprintPolicyTest {

    @Test
    fun folderSpellingsCollapseOntoOneIdentity() {
        val a = InventoryFingerprintPolicy.canonical(
            " https://list.example/ ", " folder://Movies// ",
            " fp-a ", "", 1_000L, now = 2_000L
        )!!
        val b = InventoryFingerprintPolicy.canonical(
            "https://list.example", "FOLDER:Movies",
            "fp-a", " samavod-meta-sha256-v1 ", 1_000L, now = 2_000L
        )!!
        assertEquals(a, b)
        assertEquals("folder:/Movies", a.path)
        assertEquals(
            InventoryFingerprintPolicy.FOLDER_ALGORITHM, a.algorithm
        )
        assertEquals(
            "folder:/",
            InventoryFingerprintPolicy.folderPath("//")
        )
    }

    @Test
    fun itemAlgorithmResolvesAndUnknownIsKeptHonest() {
        val item = InventoryFingerprintPolicy.canonical(
            "https://list.example", "Movies//a.mkv", "fp",
            InventoryFingerprintPolicy.FOLDER_ALGORITHM, 5L, now = 10L
        )!!
        assertEquals("/Movies/a.mkv", item.path)
        assertEquals(InventoryFingerprintPolicy.ITEM_ALGORITHM, item.algorithm)
        val unknown = InventoryFingerprintPolicy.canonical(
            "https://list.example", "folder:/Movies", "fp",
            " custom-v9 ", 5L, now = 10L
        )!!
        assertEquals("custom-v9", unknown.algorithm)
    }

    @Test
    fun blankIdentityDroppedAndCreatedClamped() {
        assertNull(
            InventoryFingerprintPolicy.canonical(
                " ", "/a.mkv", "fp", "", 1L, now = 10L
            )
        )
        assertNull(
            InventoryFingerprintPolicy.canonical(
                "https://list.example", "folder: ", "fp", "", 1L, now = 10L
            )
        )
        assertNull(
            InventoryFingerprintPolicy.canonical(
                "https://list.example", "/a.mkv", "  ", "", 1L, now = 10L
            )
        )
        val future = InventoryFingerprintPolicy.canonical(
            "https://list.example", "/a.mkv", "fp", "",
            999_999L, now = 10L
        )!!
        assertEquals(10L, future.created)
        val negative = InventoryFingerprintPolicy.canonical(
            "https://list.example", "/a.mkv", "fp", "",
            -5L, now = 10L
        )!!
        assertEquals(0L, negative.created)
    }
}
