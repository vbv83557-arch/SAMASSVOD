package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Batch 7 task 8: which backup-rules mechanism applies on which API level,
 * for this app's minSdk/targetSdk window, and that the manifest actually
 * wires both mechanisms to the shipped files.
 *
 * Official basis (developer.android.com/identity/data/autobackup):
 * - Devices on Android 11 (API 30) or lower are controlled through
 *   `android:fullBackupContent` pointing at a `<full-backup-content>` file.
 * - Devices on Android 12 (API 31) or higher, for apps targeting API 31+,
 *   use `android:dataExtractionRules` pointing at a
 *   `<data-extraction-rules>` file with `<cloud-backup>` and
 *   `<device-transfer>` sections; a missing section leaves that mode
 *   fully enabled, so both sections must be present.
 * - The same nine domains, including the four device-protected
 *   `device_*` domains, are valid in both formats, so the legacy file
 *   needs no domain removed for older devices.
 *
 * With minSdk 26 and targetSdk 36 both mechanisms are live: API 26-30
 * devices read the legacy file, API 31+ devices read the extraction
 * rules. Deleting either file/attribute as "unused" would silently
 * re-enable backup on one side of that split.
 *
 * Deliberately NOT asserted here: the domain lists themselves.
 * BackupRulesDeviceDomainsTest (merged earlier) already proves every
 * section excludes all nine domains with path="." and includes nothing;
 * duplicating that would only add a second place to update. This test
 * covers the gap that test cannot see: manifest wiring, root/section
 * shape, and the SDK window that makes both files necessary. It parses
 * the shipped files statically, following NetworkSecurityConfigLoopbackTest,
 * and performs no backup, restore, or device access.
 */
class BackupRulesApiApplicabilityTest {

    private fun repoFile(relativeFromRepoRoot: String): File {
        // Unit tests may run with the repo root or the app module as the
        // working directory depending on the runner; accept both.
        val candidates = listOf(
            File(relativeFromRepoRoot),
            File(relativeFromRepoRoot.removePrefix("app/"))
        )
        return candidates.firstOrNull { it.isFile }
            ?: fail("Cannot locate $relativeFromRepoRoot from ${File(".").absolutePath}")
                .let { candidates.first() }
    }

    private fun parseXml(file: File): Element {
        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = true
        // The shipped files are plain local XML; forbid DTDs/entities so
        // the parser can never be turned into an XXE vector by a bad edit.
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        return factory.newDocumentBuilder().parse(file).documentElement
    }

    private fun childElements(parent: Element): List<Element> {
        val nodes = parent.childNodes
        return (0 until nodes.length)
            .map { nodes.item(it) }
            .filterIsInstance<Element>()
    }

    private fun sdkValue(gradleText: String, name: String): Int {
        val match = Regex("""$name\s*=\s*(\d+)""").find(gradleText)
            ?: fail("$name not found in app/build.gradle.kts")
                .let { throw AssertionError("unreachable") }
        return match.groupValues[1].toInt()
    }

    @Test
    fun sdkWindowStraddlesApi31SoBothRuleFilesAreRequired() {
        val gradle = repoFile("app/build.gradle.kts").readText()
        val minSdk = sdkValue(gradle, "minSdk")
        val targetSdk = sdkValue(gradle, "targetSdk")
        // API 26-30 devices exist in the supported window, so the legacy
        // fullBackupContent file is the only thing governing them. If
        // minSdk ever rises above 30 this assertion fails on purpose:
        // removing the legacy file then becomes a deliberate decision.
        assertTrue(
            "minSdk=$minSdk: expected <= 30 while legacy backup rules ship",
            minSdk <= 30
        )
        // Targeting 31+ is what makes data-extraction-rules the governing
        // format on Android 12+ devices.
        assertTrue(
            "targetSdk=$targetSdk: expected >= 31 for data-extraction-rules",
            targetSdk >= 31
        )
    }

    @Test
    fun manifestWiresBothRuleFilesAndKeepsAllowBackupOff() {
        val manifest = parseXml(repoFile("app/src/main/AndroidManifest.xml"))
        val applications = childElements(manifest).filter { it.tagName == "application" }
        assertEquals("exactly one <application>", 1, applications.size)
        val app = applications[0]
        val androidNs = "http://schemas.android.com/apk/res/android"
        // allowBackup=false alone is not the whole defence: for apps
        // targeting API 31+, some manufacturers' device-to-device
        // migration cannot be disabled that way (official <application>
        // reference), which is why the deny-all device-transfer section
        // must stay wired as well.
        assertEquals("false", app.getAttributeNS(androidNs, "allowBackup"))
        assertEquals(
            "@xml/data_extraction_rules",
            app.getAttributeNS(androidNs, "dataExtractionRules")
        )
        assertEquals(
            "@xml/backup_rules",
            app.getAttributeNS(androidNs, "fullBackupContent")
        )
    }

    @Test
    fun extractionRulesHaveBothSectionsExactlyOnce() {
        val root = parseXml(repoFile("app/src/main/res/xml/data_extraction_rules.xml"))
        assertEquals("data-extraction-rules", root.tagName)
        val sections = childElements(root).map { it.tagName }
        // A missing section leaves that transfer mode fully enabled, so
        // presence (not just the domain lists checked elsewhere) matters.
        assertEquals(
            "cloud-backup must appear exactly once",
            1, sections.count { it == "cloud-backup" }
        )
        assertEquals(
            "device-transfer must appear exactly once",
            1, sections.count { it == "device-transfer" }
        )
        // No unknown/typo section may ride along. cross-platform-transfer
        // (Android 16 QPR2, API 36.1) is the only other section the
        // official syntax defines; adding it needs its required
        // platform-specific-params and a deliberate review, so it is
        // tolerated by name here but never required by this test.
        val known = setOf("cloud-backup", "device-transfer", "cross-platform-transfer")
        assertTrue(
            "unknown sections in data_extraction_rules.xml: ${sections - known}",
            sections.all { it in known }
        )
    }

    @Test
    fun legacyRulesUseLegacyRootWithoutExtractionSections() {
        val root = parseXml(repoFile("app/src/main/res/xml/backup_rules.xml"))
        assertEquals("full-backup-content", root.tagName)
        // The API 26-30 format has no cloud/device-transfer split; those
        // section tags in this file would be silently meaningless there.
        val childTags = childElements(root).map { it.tagName }.toSet()
        assertTrue(
            "legacy file must not contain extraction-rule sections: $childTags",
            childTags.intersect(setOf("cloud-backup", "device-transfer")).isEmpty()
        )
    }
}
