package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

/**
 * Guards the allocation-free normalizePath/isSafeAbsolutePath scans in
 * OrganizationRuleEngine (P0-04): matchingFiles over generated paths must
 * agree with the previous split/filter/join reference, including blank
 * segments, dot segments, backslashes and trailing slashes.
 */
class OrganizationPathScanTest {
    private fun referenceNormalize(path: String): String {
        val segments = path.trim().split('/').filter { it.isNotBlank() }
        return if (segments.isEmpty()) "/" else "/" + segments.joinToString("/")
    }

    private fun referenceSafe(path: String): Boolean {
        if (!path.startsWith('/')) return false
        if (path.contains('\\')) return false
        return path.split('/').none { it == "." || it == ".." }
    }

    private fun referencePadded(path: String): Boolean =
        path.split('/').any { it.isNotEmpty() && it != it.trim() }

    private fun referenceMatches(prefix: String, itemPath: String): Boolean {
        // Current main semantics the reference must mirror: an unsafe or
        // padded path condition makes the rule invalid (matches nothing),
        // a padded candidate folder matches nothing, and a file already
        // in the exact target folder does not match again.
        if (!referenceSafe(prefix) || referencePadded(prefix)) return false
        if (!referenceSafe(itemPath) || referencePadded(itemPath)) return false
        if (referenceNormalize(itemPath.substringBeforeLast('/', "/")) == "/target") return false
        val root = referenceNormalize(prefix)
        val candidate = referenceNormalize(itemPath)
        return root == "/" || candidate == root || candidate.startsWith("$root/")
    }

    @Test
    fun matchingFilesAgreesWithSplitReference() {
        val random = Random(63)
        val pieces = listOf(
            "series", "Season 1", ".", "..", "", " ", "a\\b", "...", ".hidden",
            "حلقة", "x.mkv", "\t", "a b"
        )
        fun randomPath(): String {
            val count = random.nextInt(0, 5)
            val body = (0 until count).joinToString("/") { pieces.random(random) }
            val lead = if (random.nextBoolean()) "/" else ""
            val trail = if (random.nextBoolean()) "/" else ""
            return lead + body + trail
        }
        repeat(200) {
            val prefix = "/" + pieces.random(random).ifBlank { "series" }
            val rule = AutomationRule(
                id = 1, name = "rule", extension = "", containsText = "",
                targetPath = "/target", move = false, pathPrefix = prefix
            )
            val items = (0 until 40).map { index ->
                val path = randomPath()
                FileItem("f$index.mkv", path, false, 10L, "")
            }
            val expected = items.filter { referenceMatches(prefix, it.path) }
            assertEquals(
                "prefix=$prefix",
                expected,
                OrganizationRuleEngine.matchingFiles(rule, "https://a", items)
            )
        }
    }

    @Test
    fun dotAndBackslashPathsStayUnsafe() {
        val rule = AutomationRule(
            id = 1, name = "rule", extension = "mkv", containsText = "",
            targetPath = "/target", move = false
        )
        val items = listOf(
            FileItem("a.mkv", "/series/./a.mkv", false, 1L, ""),
            FileItem("a.mkv", "/series/../a.mkv", false, 1L, ""),
            FileItem("a.mkv", "/series\\a.mkv", false, 1L, ""),
            FileItem("a.mkv", "series/a.mkv", false, 1L, ""),
            FileItem("a.mkv", "/series//a.mkv", false, 1L, ""),
            FileItem("a.mkv", "/.../a.mkv", false, 1L, "")
        )
        assertEquals(
            listOf(items[4], items[5]),
            OrganizationRuleEngine.matchingFiles(rule, "https://a", items)
        )
    }
}
