package com.samavod.vod

import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * Batch 11 task 106 (item 15): structural guard for the Instrumentation/UI
 * coverage skeleton. The androidTest suite itself is NOT_RUN (no device or
 * emulator yet; live execution belongs to Prompt 17 device QA). This unit
 * test only proves in CI that the runner, androidTest dependencies, test
 * sources, and the NOT_RUN readme stay in place so the suite remains
 * runnable later with `connectedDebugAndroidTest`.
 */
class InstrumentationCoverageStructureTest {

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
    fun instrumentationRunnerAndDependenciesAreDeclared() {
        val gradle = repoFile("app/build.gradle.kts").readText()
        assertTrue(
            gradle.contains(
                "testInstrumentationRunner = \"androidx.test.runner.AndroidJUnitRunner\""
            )
        )
        // HANA-128: ext:junit upgraded in isolation 1.2.1 -> 1.3.0;
        // core/runner stay pinned separately until their own slices.
        assertTrue(
            gradle.contains(
                "androidTestImplementation(\"androidx.test.ext:junit:1.3.0\")"
            )
        )
        for (dependency in listOf(
            "androidx.test.ext:junit:",
            "androidx.test:core:",
            "androidx.test:runner:"
        )) {
            assertTrue(
                "missing androidTestImplementation $dependency",
                gradle.contains("androidTestImplementation(\"$dependency")
            )
        }
    }

    @Test
    fun androidTestSourcesAndNotRunReadmeExist() {
        val launch = repoFile(
            "app/src/androidTest/java/com/samavod/vod/" +
                "MainActivityLaunchInstrumentationTest.kt"
        ).readText()
        assertTrue(launch.contains("ActivityScenario.launch(MainActivity::class.java)"))
        assertTrue(launch.contains("NOT_RUN"))

        val manifest = repoFile(
            "app/src/androidTest/java/com/samavod/vod/" +
                "AppManifestInstrumentationTest.kt"
        ).readText()
        assertTrue(manifest.contains("RemoteScanService::class.java"))
        assertTrue(manifest.contains("NOT_RUN"))

        val readme = repoFile("app/src/androidTest/README_AR.md").readText()
        assertTrue(readme.contains("NOT_RUN"))
        assertTrue(readme.contains("connectedDebugAndroidTest"))
    }
}
