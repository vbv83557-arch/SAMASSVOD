#!/usr/bin/env python3
"""Unit tests for generate_sbom.py (stdlib only, no network)."""

import io
import json
import unittest

from generate_sbom import build_sbom, parse_dependencies, query_osv

SAMPLE = """\
releaseRuntimeClasspath - Runtime classpath of compilation 'release'.
+--- androidx.core:core-ktx:1.19.1
|    +--- androidx.annotation:annotation:1.9.1
|    +--- androidx.collection:collection:1.4.2 -> 1.5.0
|    \\--- org.jetbrains.kotlin:kotlin-stdlib:2.2.10 (*)
+--- androidx.annotation:annotation:1.9.1 (c)
\\--- project :app
"""


class ParseTest(unittest.TestCase):
    def test_parses_dedupes_and_resolves(self):
        self.assertEqual(
            parse_dependencies(SAMPLE),
            [
                ("androidx.annotation", "annotation", "1.9.1"),
                ("androidx.collection", "collection", "1.5.0"),
                ("androidx.core", "core-ktx", "1.19.1"),
                ("org.jetbrains.kotlin", "kotlin-stdlib", "2.2.10"),
            ],
        )

    def test_empty_input(self):
        self.assertEqual(parse_dependencies("No dependencies\n"), [])


class SbomTest(unittest.TestCase):
    def test_cyclonedx_shape_and_purls(self):
        sbom = build_sbom(parse_dependencies(SAMPLE), app_version="3.3")
        self.assertEqual(sbom["bomFormat"], "CycloneDX")
        self.assertEqual(sbom["specVersion"], "1.5")
        purls = [c["purl"] for c in sbom["components"]]
        self.assertIn("pkg:maven/androidx.core/core-ktx@1.19.1", purls)
        props = sbom["metadata"]["properties"]
        self.assertEqual(props[0]["value"], "releaseRuntimeClasspath")


class OsvTest(unittest.TestCase):
    def test_querybatch_mapping(self):
        def fake_opener(request, timeout):
            body = json.loads(request.data.decode())
            self.assertEqual(len(body["queries"]), 2)
            payload = {"results": [{}, {"vulns": [{"id": "GHSA-test"}]}]}
            return io.BytesIO(json.dumps(payload).encode())

        hits = query_osv(
            [("g1", "a", "1.0"), ("g2", "b", "2.0")], opener=fake_opener)
        self.assertEqual(hits, {"pkg:maven/g2/b@2.0": ["GHSA-test"]})


if __name__ == "__main__":
    unittest.main()
