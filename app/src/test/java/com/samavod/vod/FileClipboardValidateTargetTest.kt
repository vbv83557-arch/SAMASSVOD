package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

class FileClipboardValidateTargetTest {
    private fun snapshot(account: String = "a", source: String = "/src", items: List<RemoteEntry> = emptyList()) =
        ClipboardSnapshot(account, source, "COPY", 0L, items)

    private fun dir(path: String) = RemoteEntry(path.substringAfterLast('/'), path, true, 0L, "")
    private fun file(path: String) = RemoteEntry(path.substringAfterLast('/'), path, false, 0L, "")

    private fun old(snapshot: ClipboardSnapshot, targetAccount: String, targetPath: String): String? {
        val normalized = targetPath.trimEnd('/').ifBlank { "/" }
        if (snapshot.sourceAccount == targetAccount && normalized == snapshot.sourcePath.trimEnd('/').ifBlank { "/" })
            return "Source and destination are the same folder"
        if (snapshot.sourceAccount == targetAccount) {
            snapshot.items.firstOrNull {
                it.isDir && (normalized == it.path.trimEnd('/') || normalized.startsWith(it.path.trimEnd('/') + "/"))
            }?.let { return "A folder cannot be pasted inside itself" }
        }
        return null
    }

    @Test fun sameFolderAndInsideItselfAreRejected() {
        assertEquals(
            "Source and destination are the same folder",
            FileClipboard.validateTargetSnapshot(snapshot(source = "/src/"), "a", "/src")
        )
        assertEquals(
            "A folder cannot be pasted inside itself",
            FileClipboard.validateTargetSnapshot(snapshot(items = listOf(dir("/src/movie/"))), "a", "/src/movie/sub")
        )
        assertEquals(
            "A folder cannot be pasted inside itself",
            FileClipboard.validateTargetSnapshot(snapshot(items = listOf(dir("/"))), "a", "/anything")
        )
    }

    @Test fun otherAccountFilesAndSiblingPrefixesAreAllowed() {
        assertNull(FileClipboard.validateTargetSnapshot(snapshot(items = listOf(dir("/src"))), "b", "/src"))
        assertNull(FileClipboard.validateTargetSnapshot(snapshot(items = listOf(file("/src/a.mkv"))), "a", "/src/a.mkv"))
        // "/src2" only shares a text prefix with "/src"; it is not inside it.
        assertNull(FileClipboard.validateTargetSnapshot(snapshot(items = listOf(dir("/src"))), "a", "/src2"))
        // Blank target normalizes to "/" exactly like a "/" source.
        assertEquals(
            "Source and destination are the same folder",
            FileClipboard.validateTargetSnapshot(snapshot(source = "/"), "a", "")
        )
    }

    @Test fun matchesOldAlgorithmOnRandomizedCases() {
        val random = Random(27)
        val paths = listOf("", "/", "//", "/src", "/src/", "/src2", "/src/sub", "/a", "/a/b/", "rel", "rel/", "/مسلسل/حلقة")
        repeat(20_000) {
            val items = List(random.nextInt(0, 5)) {
                val path = paths[random.nextInt(paths.size)]
                if (random.nextBoolean()) dir(path) else file(path)
            }
            val snap = snapshot(
                account = if (random.nextBoolean()) "a" else "b",
                source = paths[random.nextInt(paths.size)],
                items = items
            )
            val targetAccount = if (random.nextBoolean()) "a" else "b"
            val target = paths[random.nextInt(paths.size)]
            assertEquals(old(snap, targetAccount, target), FileClipboard.validateTargetSnapshot(snap, targetAccount, target))
        }
    }
}
