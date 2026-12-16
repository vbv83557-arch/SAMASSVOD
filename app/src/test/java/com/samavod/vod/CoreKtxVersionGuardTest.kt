package com.samavod.vod

import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * Batch 14 task 132: version guard for the isolated core-ktx upgrade
 * 1.19.1 -> 1.20.0 (official stable, 2026-12-16). Only the core-ktx line
 * in app/build.gradle.kts changed; no other dependency moved with it.
 * The -ktx artifact itself is kept as directed; migrating to the base
 * androidx.core:core artifact is a separate decision for the project lead.
 */
class CoreKtxVersionGuardTest {

    private fun repoFile(relativeFromRepoRoot: String): File {
        val candidates = listOf(
            File(relativeFromRepoRoot),
            File(relativeFromRepoRoot.removePrefix("app/"))
        )
        return candidates.firstOrNull { it.isFile }
            ?: fail("Cannot locate $relativeFromRepoRoot from ${File(".").absolutePath}")
                .let { candidates.first() }
    }

    @Test
    fun coreKtxIsPinnedAt1200InIsolation() {
        val gradle = repoFile("app/build.gradle.kts").readText()
        assertTrue(
            gradle.contains(
                "implementation(\"androidx.core:core-ktx:1.20.0\")"
            )
        )
        // Exactly one core-ktx declaration, and the old pin is gone.
        assertTrue(gradle.split("androidx.core:core-ktx:").size == 2)
        assertTrue(!gradle.contains("androidx.core:core-ktx:1.19.1"))
    }
}
