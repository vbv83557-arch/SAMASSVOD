package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Edge and priority cases of the same-account transfer guard beyond
 * RemoteTransferPathPolicyTest: sibling-prefix folders must not be
 * treated as inside the moved folder, path identity stays
 * case-sensitive, and the documented error priority (unsafe item,
 * then into-itself, then same-folder) holds when several findings
 * apply at once.
 */
class RemoteTransferPathPolicyEdgeTest {

    private fun entry(path: String, directory: Boolean = true) =
        RemoteEntry(path.substringAfterLast('/'), path, directory, 0, "")

    private fun validate(
        items: List<RemoteEntry>,
        targetPath: String,
        sourceAccount: String = "https://one",
        targetAccount: String = "https://one",
        sourcePath: String = "/Movies",
        arabic: Boolean = false
    ) = RemoteTransferPathPolicy.validate(
        sourceAccount, sourcePath, items, targetAccount, targetPath, arabic
    )

    @Test
    fun siblingPrefixFoldersAreNotInsideTheMovedFolder() {
        val folder = entry("/Movies/Series")
        // A shared name prefix is not containment: only the folder
        // itself and paths under "folder/" are blocked.
        assertNull(validate(listOf(folder), "/Movies/Series2"))
        assertNull(validate(listOf(folder), "/Movies/Series-Archive"))
        assertNull(validate(listOf(folder), "/Movies/Series2/Season 1"))
        assertEquals(
            "A folder cannot be copied or moved inside itself",
            validate(listOf(folder), "/Movies/Series/Season 1")
        )
    }

    @Test
    fun pathIdentityIsCaseSensitive() {
        val folder = entry("/Movies/Series")
        assertNull(validate(listOf(folder), "/movies/series"))
        assertNull(validate(listOf(entry("/Movies/a", false)), "/MOVIES"))
        assertEquals(
            "Source and destination are the same folder",
            validate(listOf(entry("/Movies/a", false)), "/Movies")
        )
    }

    @Test
    fun unsafeItemAnywhereBeatsIntoItselfFinding() {
        val folder = entry("/Movies/Series")
        val traversal = entry("/Movies/../secret.txt", false)
        // The into-itself finding is recorded first, but the unsafe
        // item later in the list is still the reported error.
        assertEquals(
            "A selected item has an invalid source path: ${traversal.path}",
            validate(listOf(folder, traversal), "/Movies/Series/Season 1")
        )
    }

    @Test
    fun intoItselfBeatsSameFolderWhenBothApply() {
        val inside = entry("/Movies/Series/a.mkv", false)
        val folder = entry("/Movies/Series")
        // Target is both the file's current folder and the folder
        // itself: the into-itself error wins.
        assertEquals(
            "A folder cannot be copied or moved inside itself",
            validate(listOf(inside, folder), "/Movies/Series")
        )
    }

    @Test
    fun arabicMessagesCoverAllThreeFindings() {
        assertEquals(
            "مسار المصدر أو الوجهة يحتوي مقطعًا غير صالح؛ اختر مجلدًا آخر.",
            validate(listOf(entry("/Movies/a", false)), "/Archive/../", arabic = true)
        )
        assertEquals(
            "لا يمكن نسخ مجلد أو نقله إلى داخل نفسه؛ اختر وجهة خارج هذا المجلد.",
            validate(listOf(entry("/Movies/Series")), "/Movies/Series", arabic = true)
        )
        assertEquals(
            "المصدر والوجهة هما المجلد نفسه؛ اختر مجلدًا آخر.",
            validate(listOf(entry("/Movies/a", false)), "/Movies", arabic = true)
        )
        val traversal = entry("/Movies/../secret.txt", false)
        assertEquals(
            "أحد العناصر المحددة له مسار مصدر غير صالح: ${traversal.path}",
            validate(listOf(traversal), "/Archive", arabic = true)
        )
    }

    @Test
    fun crossAccountStillRejectsUnsafePathsButAllowsIntoItselfSpelling() {
        val folder = entry("/Movies/Series")
        // A different base path is a different account, so the
        // into-itself allowance stays...
        assertNull(
            validate(
                listOf(folder), "/Movies/Series",
                sourceAccount = "https://example.com/base",
                targetAccount = "https://example.com/other"
            )
        )
        // ...but unsafe source/target/item paths are rejected for
        // every account pairing.
        assertEquals(
            "Source or destination path contains an invalid path segment",
            validate(
                listOf(folder), "/Archive/../",
                sourceAccount = "https://one", targetAccount = "https://two"
            )
        )
        val traversal = entry("/Movies/../secret.txt", false)
        assertEquals(
            "A selected item has an invalid source path: ${traversal.path}",
            validate(
                listOf(traversal), "/Archive",
                sourceAccount = "https://one", targetAccount = "https://two"
            )
        )
    }

    @Test
    fun nameMustMatchLastPathSegment() {
        val mismatched = RemoteEntry("b.mkv", "/Movies/a.mkv", false, 0, "")
        assertEquals(
            "A selected item has an invalid source path: /Movies/a.mkv",
            validate(listOf(mismatched), "/Archive")
        )
        val trailingSlash = RemoteEntry("a.mkv", "/Movies/a.mkv/", false, 0, "")
        assertEquals(
            "A selected item has an invalid source path: /Movies/a.mkv/",
            validate(listOf(trailingSlash), "/Archive")
        )
        val root = RemoteEntry("", "/", true, 0, "")
        assertEquals(
            "A selected item has an invalid source path: /",
            validate(listOf(root), "/Archive")
        )
    }

    @Test
    fun unsafeDestinationSegmentsAreRejected() {
        val safe = entry("/Movies/a", false)
        for (bad in listOf(
            "/Archive\\secret",
            "/Archive/%2Fsecret",
            "/Archive/name.",
            "/Archive/CON",
            "/Archive/\u0001bad",
            "Archive",
            ""
        )) {
            assertEquals(
                bad,
                "Source or destination path contains an invalid path segment",
                validate(listOf(safe), bad)
            )
        }
    }

    @Test
    fun emptySelectionHasNothingToGuard() {
        assertNull(validate(emptyList(), "/Movies"))
        assertNull(validate(emptyList(), "/"))
    }
}
