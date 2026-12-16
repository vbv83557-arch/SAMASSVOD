package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

/**
 * Batch 6 task 1: every backup/transfer section must exclude all nine
 * domains, including the four device-protected `device_*` domains, and must
 * not include anything. Sections checked: `cloud-backup` and
 * `device-transfer` in data_extraction_rules.xml, plus the legacy
 * `full-backup-content` root in backup_rules.xml.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupRulesDeviceDomainsTest {

    private val allDomains = setOf(
        "root", "file", "database", "sharedpref", "external",
        "device_root", "device_file", "device_database", "device_sharedpref"
    )

    private data class Section(
        val excludedDomains: MutableSet<String> = mutableSetOf(),
        var includeCount: Int = 0,
        var nonDotPathCount: Int = 0
    )

    private fun parseSections(xmlRes: Int, sectionTags: Set<String>): Map<String, Section> {
        val parser = RuntimeEnvironment.getApplication().resources.getXml(xmlRes)
        val sections = sectionTags.associateWith { Section() }
        var current: String? = null
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name
                    if (tag in sectionTags) current = tag
                    val section = current?.let { sections[it] }
                    if (section != null && (tag == "exclude" || tag == "include")) {
                        val domain = parser.getAttributeValue(null, "domain")
                        val path = parser.getAttributeValue(null, "path")
                        if (path != ".") section.nonDotPathCount++
                        if (tag == "exclude") {
                            if (domain != null) section.excludedDomains.add(domain)
                        } else {
                            section.includeCount++
                        }
                    }
                }
                XmlPullParser.END_TAG -> if (parser.name == current) current = null
            }
            event = parser.next()
        }
        return sections
    }

    private fun assertCompleteDenyAll(name: String, section: Section) {
        assertEquals("$name must exclude all nine domains", allDomains, section.excludedDomains)
        assertEquals("$name must not include anything", 0, section.includeCount)
        assertEquals("$name excludes must all use path=\".\"", 0, section.nonDotPathCount)
    }

    @Test
    fun dataExtractionRulesExcludeDeviceDomainsInBothSections() {
        val sections = parseSections(
            R.xml.data_extraction_rules,
            setOf("cloud-backup", "device-transfer")
        )
        assertTrue(sections.keys.containsAll(setOf("cloud-backup", "device-transfer")))
        assertCompleteDenyAll("cloud-backup", sections.getValue("cloud-backup"))
        assertCompleteDenyAll("device-transfer", sections.getValue("device-transfer"))
    }

    @Test
    fun legacyBackupRulesExcludeDeviceDomains() {
        val sections = parseSections(R.xml.backup_rules, setOf("full-backup-content"))
        assertCompleteDenyAll("full-backup-content", sections.getValue("full-backup-content"))
    }
}
