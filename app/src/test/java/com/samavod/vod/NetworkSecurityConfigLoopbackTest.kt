package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Batch 6 task 9: static cross-check that the Android network security
 * config, the manifest flags, and the code-level loopback allowlist in
 * [Connection] describe exactly the same cleartext exception.
 *
 * Existing tests (ConnectionCleartextRejectionTest, ConnectionIpv6LoopbackTest)
 * prove the code side only; nothing read the XML itself, so the XML could
 * silently drift (extra domain, includeSubdomains=true, base-config opened)
 * while every code test stayed green. This test closes that gap by parsing
 * the shipped files. It performs no network access.
 */
class NetworkSecurityConfigLoopbackTest {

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
        // The shipped config is a plain local file; forbid DTDs/entities so
        // the parser can never be turned into an XXE vector by a bad edit.
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        return factory.newDocumentBuilder().parse(file).documentElement
    }

    private fun childElements(parent: Element, tag: String): List<Element> {
        val nodes = parent.getElementsByTagName(tag)
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }

    @Test
    fun xmlCleartextExceptionIsExactlyTheLiteralLoopbackSet() {
        val root = parseXml(repoFile("app/src/main/res/xml/network_security_config.xml"))
        assertEquals("network-security-config", root.tagName)

        val baseConfigs = childElements(root, "base-config")
        assertEquals("exactly one base-config", 1, baseConfigs.size)
        assertEquals(
            "base-config must forbid cleartext",
            "false", baseConfigs[0].getAttribute("cleartextTrafficPermitted")
        )

        val domainConfigs = childElements(root, "domain-config")
        assertEquals("exactly one domain-config", 1, domainConfigs.size)
        assertEquals(
            "true", domainConfigs[0].getAttribute("cleartextTrafficPermitted")
        )

        val domains = childElements(domainConfigs[0], "domain")
        assertEquals(
            setOf("localhost", "127.0.0.1", "::1"),
            domains.map { it.textContent.trim() }.toSet()
        )
        assertEquals("no duplicate domains", 3, domains.size)
        domains.forEach { domain ->
            assertEquals(
                "includeSubdomains must stay false for ${domain.textContent.trim()}",
                "false", domain.getAttribute("includeSubdomains")
            )
        }

        // No other element may widen trust or cleartext beyond the above.
        listOf("debug-overrides", "trust-anchors", "certificates", "pin-set")
            .forEach { tag ->
                assertTrue(
                    "unexpected <$tag> in network security config",
                    childElements(root, tag).isEmpty()
                )
            }
    }

    @Test
    fun xmlDomainsMatchCodeLoopbackAllowlistExactly() {
        val root = parseXml(repoFile("app/src/main/res/xml/network_security_config.xml"))
        val xmlDomains = childElements(root, "domain")
            .map { it.textContent.trim() }.toSet()

        val connectionSource =
            repoFile("app/src/main/java/com/samavod/vod/Connection.kt").readText()
        val match = Regex("""loopbackHosts\s*=\s*setOf\(([^)]*)\)""")
            .find(connectionSource)
            ?: fail("loopbackHosts setOf(...) not found in Connection.kt")
                .let { throw AssertionError("unreachable") }
        val codeHosts = Regex(""""([^"]+)"""").findAll(match.groupValues[1])
            .map { it.groupValues[1] }.toSet()

        assertEquals(
            "XML cleartext domains and Connection.loopbackHosts must be identical",
            codeHosts, xmlDomains
        )

        // Behavioural tie-in: every XML exception host is accepted over
        // plain HTTP by the code, and a subdomain of one is not (matching
        // includeSubdomains=false).
        xmlDomains.forEach { host ->
            val authority = if (host.contains(':')) "[$host]" else host
            assertTrue(
                "http://$authority must be accepted",
                Connection.isSecureUrl("http://$authority:5244")
            )
        }
        assertFalse(Connection.isSecureUrl("http://sub.localhost:5244"))
        assertFalse(Connection.isSecureUrl("http://files.example.com:5244"))
    }

    @Test
    fun manifestKeepsCleartextOffAndPointsAtThisConfig() {
        val manifest = repoFile("app/src/main/AndroidManifest.xml").readText()
        assertTrue(
            "manifest must keep usesCleartextTraffic=false",
            manifest.contains("""android:usesCleartextTraffic="false"""")
        )
        assertFalse(
            "manifest must never enable cleartext globally",
            manifest.contains("""android:usesCleartextTraffic="true"""")
        )
        assertTrue(
            "manifest must reference @xml/network_security_config",
            manifest.contains(
                """android:networkSecurityConfig="@xml/network_security_config""""
            )
        )
    }
}
