package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

class RemoteTransferPathSinglePassTest {
    private fun entry(name: String, path: String, directory: Boolean = false) =
        RemoteEntry(name, path, directory, 0, "")

    /**
     * The previous three-scan implementation, as reference, with the
     * current semantics: RemoteRenamePolicy.isSafeSegment delegation,
     * canonical account identity, slash-collapsing normalize, and the
     * Arabic messages.
     */
    private fun reference(
        sourceAccount: String,
        sourcePath: String,
        items: List<RemoteEntry>,
        targetAccount: String,
        targetPath: String,
        arabic: Boolean = false
    ): String? {
        fun isSafeSegment(value: String): Boolean =
            RemoteRenamePolicy.isSafeSegment(value)
        fun isSafeAbsolutePath(value: String): Boolean {
            val path = value.trim()
            if (!path.startsWith('/') ||
                path.any { (it != '/' && RemoteRenamePolicy.isSeparator(it)) || RemoteRenamePolicy.isControlCharacter(it) }
            ) return false
            return path.split('/').drop(1).all { it.isEmpty() || isSafeSegment(it) }
        }
        fun normalize(path: String): String {
            val segments = path.trim().split('/').filter { it.isNotEmpty() }
            return if (segments.isEmpty()) "/" else "/" + segments.joinToString("/")
        }

        if (!isSafeAbsolutePath(sourcePath) || !isSafeAbsolutePath(targetPath)) {
            return if (arabic) "مسار المصدر أو الوجهة يحتوي مقطعًا غير صالح؛ اختر مجلدًا آخر." else "Source or destination path contains an invalid path segment"
        }
        val unsafeItem = items.firstOrNull { item ->
            !isSafeSegment(item.name) ||
                !isSafeAbsolutePath(item.path) ||
                item.path.substringAfterLast('/') != item.name
        }
        if (unsafeItem != null) return if (arabic) "أحد العناصر المحددة له مسار مصدر غير صالح: ${unsafeItem.path}" else "A selected item has an invalid source path: ${unsafeItem.path}"
        if (AccountTokenKey.normalize(sourceAccount) != AccountTokenKey.normalize(targetAccount)) return null
        val target = normalize(targetPath)
        val invalidFolder = items.firstOrNull { item ->
            if (!item.isDir) false else {
                val folder = normalize(item.path)
                target == folder || target.startsWith("$folder/")
            }
        }
        if (invalidFolder != null) return if (arabic) "لا يمكن نسخ مجلد أو نقله إلى داخل نفسه؛ اختر وجهة خارج هذا المجلد." else "A folder cannot be copied or moved inside itself"
        val sameParentItem = items.firstOrNull { item ->
            normalize(item.path.substringBeforeLast('/').ifBlank { "/" }) == target
        }
        return if (sameParentItem != null) { if (arabic) "المصدر والوجهة هما المجلد نفسه؛ اختر مجلدًا آخر." else "Source and destination are the same folder" } else null
    }

    @Test fun unsafeItemLaterInListStillWinsOverInvalidFolder() {
        val items = listOf(
            entry("Series", "/Movies/Series", directory = true),
            entry("secret.txt", "/Movies/../secret.txt")
        )
        assertEquals(
            "A selected item has an invalid source path: /Movies/../secret.txt",
            RemoteTransferPathPolicy.validate("one", "/Movies", items, "one", "/Movies/Series/Season 1")
        )
        assertEquals(
            "أحد العناصر المحددة له مسار مصدر غير صالح: /Movies/../secret.txt",
            RemoteTransferPathPolicy.validate("one", "/Movies", items, "one", "/Movies/Series/Season 1", arabic = true)
        )
        // An unsafe item is reported even cross-account.
        assertEquals(
            "A selected item has an invalid source path: /Movies/../secret.txt",
            RemoteTransferPathPolicy.validate("one", "/Movies", items, "two", "/Archive")
        )
    }

    @Test fun invalidFolderStillWinsOverSameParent() {
        val items = listOf(
            entry("a.mkv", "/Archive/a.mkv"),
            entry("Series", "/Movies/Series", directory = true)
        )
        assertEquals(
            "A folder cannot be copied or moved inside itself",
            RemoteTransferPathPolicy.validate("one", "/", items, "one", "/Movies/Series")
        )
        // Repeated slashes name the same folder.
        assertEquals(
            "A folder cannot be copied or moved inside itself",
            RemoteTransferPathPolicy.validate("one", "/", items, "one", "//Movies//Series")
        )
        // Same-parent alone (target is the file's parent) still reported.
        assertEquals(
            "Source and destination are the same folder",
            RemoteTransferPathPolicy.validate("one", "/", items, "one", "/Archive")
        )
        // Cross-account keeps the allowance.
        assertNull(
            RemoteTransferPathPolicy.validate("one", "/", items, "two", "/Movies/Series")
        )
    }

    @Test fun matchesReferenceOnRandomCases() {
        val random = Random(2602)
        val segments = listOf(
            "Movies", "Series", "Season 1", "a.mkv", "b", ".", "..", " ", "",
            "back\\slash", "trailing ", " leading", "...", ".hidden"
        )
        fun randomPath(): String {
            val depth = random.nextInt(0, 4)
            val joined = List(depth) { segments.random(random) }.joinToString("/")
            return when (random.nextInt(0, 5)) {
                0 -> "/$joined/"
                1 -> " /$joined"
                2 -> joined
                else -> "/$joined"
            }
        }
        repeat(2_000) {
            val items = List(random.nextInt(0, 5)) {
                val path = randomPath()
                val name = if (random.nextBoolean()) {
                    path.substringAfterLast('/')
                } else {
                    segments.random(random)
                }
                entry(name, path, directory = random.nextBoolean())
            }
            val sourceAccount = if (random.nextBoolean()) "one" else "two"
            val sourcePath = randomPath()
            val targetPath = randomPath()
            val arabic = random.nextBoolean()
            assertEquals(
                reference(sourceAccount, sourcePath, items, "one", targetPath, arabic),
                RemoteTransferPathPolicy.validate(sourceAccount, sourcePath, items, "one", targetPath, arabic)
            )
        }
    }
}
