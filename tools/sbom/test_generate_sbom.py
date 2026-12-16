#!/usr/bin/env python3
"""Unit tests for generate_sbom.py (stdlib only, no network)."""

import contextlib
import io
import json
import os
import sys
import tempfile
import unittest
from unittest import mock

from generate_sbom import build_sbom, main, parse_dependencies, query_osv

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


class MalformedParseTest(unittest.TestCase):
    """Empty/malformed Gradle output.

    Where the behaviour on malformed input is not specified anywhere,
    these tests pin what the current code actually does: DEP_RE is an
    unanchored search over each line, so a coordinate embedded in
    surrounding garbage is still found, and only the first coordinate
    on a line is taken. Changing that leniency should be a deliberate,
    reviewed change that updates these tests.
    """

    def test_empty_and_whitespace_only_inputs(self):
        for text in (
            "",
            "   \n\t\n",
            "\r\n\r\n",
            "+---\n|    \\---\n",
            "-----\n=====\n",
            "releaseRuntimeClasspath - Runtime classpath\n",
            "BUILD FAILED in 1s\n",
        ):
            with self.subTest(text=text):
                self.assertEqual(parse_dependencies(text), [])

    def test_lines_without_full_coordinate_are_skipped(self):
        text = """\
+--- androidx.core:core-ktx
+--- androidx.core:core-ktx:
+--- androidx.core::1.19.1
+--- :core-ktx:1.19.1
+--- androidx.core: :1.19.1
+--- androidx.core : core-ktx : 1.19.1
+--- com.example:lib:[1.0,2.0)
+--- com.example:lib:{strictly 1.0}
+--- com.example:lib FAILED
+--- com.example:lib: FAILED
Could not resolve all files for configuration ':app:releaseRuntimeClasspath'.
"""
        self.assertEqual(parse_dependencies(text), [])

    def test_valid_lines_survive_surrounding_garbage(self):
        text = """\
releaseRuntimeClasspath - Runtime classpath of compilation 'release'.

FAILURE: Build failed with an exception.
+--- com.example:lib
+--- androidx.core:core-ktx:1.19.1
-----
|    \\--- org.jetbrains.kotlin:kotlin-stdlib:2.2.10 (*)
BUILD FAILED in 1s
"""
        self.assertEqual(
            parse_dependencies(text),
            [
                ("androidx.core", "core-ktx", "1.19.1"),
                ("org.jetbrains.kotlin", "kotlin-stdlib", "2.2.10"),
            ],
        )

    def test_crlf_cr_and_tab_indentation(self):
        text = "+--- g:a:1.0\r\n|\t+--- g:b:2.0\r\\--- g:c:3.0\n"
        self.assertEqual(
            parse_dependencies(text),
            [("g", "a", "1.0"), ("g", "b", "2.0"), ("g", "c", "3.0")],
        )

    def test_duplicates_dedupe_but_versions_coexist(self):
        text = """\
+--- g:a:1.0
|    +--- g:a:1.0 (*)
+--- g:a:0.9 -> 1.0 (c)
+--- g:a:2.0
+--- g:b:1.0 -> 1.1
+--- g:b:1.0 -> 1.2
"""
        self.assertEqual(
            parse_dependencies(text),
            [
                ("g", "a", "1.0"),
                ("g", "a", "2.0"),
                ("g", "b", "1.1"),
                ("g", "b", "1.2"),
            ],
        )

    def test_sorting_is_lexicographic_not_semver(self):
        # Pin current behaviour: plain tuple sort, so "10.0" < "2.0".
        text = "+--- g:a:2.0\n+--- g:a:10.0\n"
        self.assertEqual(
            parse_dependencies(text),
            [("g", "a", "10.0"), ("g", "a", "2.0")],
        )

    def test_resolved_arrow_variants(self):
        text = (
            "+--- g:a:1.0\t->\t1.1\n"
            "+--- g:b:1.0 ->\n"
            "+--- g:c:1.0 -> (c)\n"
            "+--- g:d:1.0 -> 1.1 -> 1.2\n"
            "+--- g:e:1.0->1.1\n"
            "+--- g:f:1.0 -> 1.1-SNAPSHOT\n"
        )
        # Pin current behaviour for the malformed arrows: a missing
        # resolved version falls back to the requested one, a second
        # arrow is ignored, and "1.0->1.1" (no spaces, so the arrow
        # group does not match) keeps the "-" in the version.
        self.assertEqual(
            parse_dependencies(text),
            [
                ("g", "a", "1.1"),
                ("g", "b", "1.0"),
                ("g", "c", "1.0"),
                ("g", "d", "1.1"),
                ("g", "e", "1.0-"),
                ("g", "f", "1.1-SNAPSHOT"),
            ],
        )

    def test_version_charset_and_trailing_junk(self):
        text = """\
+--- g:a:1.0-SNAPSHOT
+--- g:b:1.0+build.5
+--- g:c:1.0_alpha
+--- g:d:1.0:aar
+--- g:e:1.0.
+--- g:f:1.0)
+--- g:g:latest.release
"""
        # Pin current behaviour: a ":classifier" suffix and a closing
        # paren end the version, a trailing dot is kept in it.
        self.assertEqual(
            parse_dependencies(text),
            [
                ("g", "a", "1.0-SNAPSHOT"),
                ("g", "b", "1.0+build.5"),
                ("g", "c", "1.0_alpha"),
                ("g", "d", "1.0"),
                ("g", "e", "1.0."),
                ("g", "f", "1.0"),
                ("g", "g", "latest.release"),
            ],
        )
        # The \w class is Unicode-aware, so non-ASCII coordinates also parse.
        self.assertEqual(
            parse_dependencies("+--- gröup:näme_1:1.0\n"),
            [("gröup", "näme_1", "1.0")],
        )

    def test_only_first_coordinate_per_line_is_parsed(self):
        text = "+--- g:a:1.0 g:b:2.0\n+--- g:c:3.0, g:d:4.0\n"
        self.assertEqual(
            parse_dependencies(text),
            [("g", "a", "1.0"), ("g", "c", "3.0")],
        )

    def test_coordinate_embedded_in_garbage_is_still_found(self):
        # Pin current behaviour: the search is not anchored to the
        # tree prefix, so coordinates in warnings/URLs, after a BOM
        # or a U+FFFD replacement char, are still picked up.
        text = (
            "WARNING: could not resolve g:a:1.0 from cache\n"
            "see https://example.invalid/g:b:2.0 for details\n"
            + chr(0xFEFF) + "+--- g:c:3.0\n"
            + chr(0xFFFD) + "+--- g:d:4.0\n"
        )
        self.assertEqual(
            parse_dependencies(text),
            [
                ("g", "a", "1.0"),
                ("g", "b", "2.0"),
                ("g", "c", "3.0"),
                ("g", "d", "4.0"),
            ],
        )
        # A replacement char inside the group truncates it to the
        # substring after the replacement char.
        self.assertEqual(
            parse_dependencies(
                "+--- androidx" + chr(0xFFFD) + "core:core-ktx:1.0\n"),
            [("core", "core-ktx", "1.0")],
        )

    def test_project_lines(self):
        # "project :x" lines are skipped whole, even if a coordinate
        # appears later on the same line.
        text = "\\--- project :app\n+--- project :lib (g:a:1.0)\n"
        self.assertEqual(parse_dependencies(text), [])
        # Pin current behaviour: without the space it is not treated
        # as a project line and parses as a normal coordinate.
        self.assertEqual(
            parse_dependencies("+--- project:app:1.0\n"),
            [("project", "app", "1.0")],
        )


class EmptyComponentsTest(unittest.TestCase):
    def test_build_sbom_with_no_components(self):
        # main() refuses empty input, but build_sbom itself just
        # produces a document with an empty component list.
        sbom = build_sbom([])
        self.assertEqual(sbom["components"], [])
        self.assertEqual(sbom["metadata"]["component"]["name"], "SAMAVOD")


class MainMalformedInputTest(unittest.TestCase):
    """main() on empty/malformed input files and stdin."""

    def run_main(self, data):
        with tempfile.TemporaryDirectory() as tmp:
            input_path = os.path.join(tmp, "deps.txt")
            output_path = os.path.join(tmp, "sbom.cdx.json")
            with open(input_path, "wb") as fh:
                fh.write(data)
            stderr = io.StringIO()
            with contextlib.redirect_stderr(stderr):
                code = main(
                    ["--input", input_path, "--output", output_path])
            output = None
            if os.path.exists(output_path):
                with open(output_path, encoding="utf-8") as fh:
                    output = fh.read()
            return code, stderr.getvalue(), output

    def test_empty_or_garbage_file_returns_1_and_writes_nothing(self):
        for data in (
            b"",
            b" \t\r\n\n",
            b"No dependencies\n",
            b"releaseRuntimeClasspath - Runtime classpath\n"
            b"+--- com.example:lib\nBUILD FAILED\n",
        ):
            with self.subTest(data=data):
                code, stderr, output = self.run_main(data)
                self.assertEqual(code, 1)
                self.assertIn("no dependencies parsed", stderr)
                self.assertIsNone(output)

    def test_invalid_utf8_only_returns_1_instead_of_raising(self):
        # Input is read with errors="replace", so undecodable bytes
        # become U+FFFD and simply yield no dependencies.
        code, stderr, output = self.run_main(b"\xff\xfe\x00\x01garbage\n")
        self.assertEqual(code, 1)
        self.assertIn("no dependencies parsed", stderr)
        self.assertIsNone(output)

    def test_utf16_encoded_output_returns_1(self):
        # Pin current behaviour: the reader is UTF-8, so UTF-16LE
        # output (e.g. a Windows shell redirect) decodes to
        # NUL-separated characters and no coordinate matches.
        data = "releaseRuntimeClasspath\n+--- g:a:1.0\n".encode("utf-16-le")
        code, stderr, output = self.run_main(data)
        self.assertEqual(code, 1)
        self.assertIn("no dependencies parsed", stderr)
        self.assertIsNone(output)

    def test_invalid_bytes_around_valid_coordinate_still_succeed(self):
        code, stderr, output = self.run_main(
            b"\xff\xfe\n+--- g:a:1.0\n\x80\x81\n")
        self.assertEqual(code, 0)
        self.assertIn("components: 1", stderr)
        purls = [c["purl"] for c in json.loads(output)["components"]]
        self.assertEqual(purls, ["pkg:maven/g/a@1.0"])

    def test_bom_prefixed_valid_output_succeeds(self):
        code, stderr, output = self.run_main(
            b"\xef\xbb\xbf+--- g:a:1.0\n")
        self.assertEqual(code, 0)
        purls = [c["purl"] for c in json.loads(output)["components"]]
        self.assertEqual(purls, ["pkg:maven/g/a@1.0"])

    def test_empty_stdin_returns_1(self):
        for text in ("", "  \n", "No dependencies\n"):
            with self.subTest(text=text):
                stderr = io.StringIO()
                with mock.patch.object(sys, "stdin", io.StringIO(text)):
                    with contextlib.redirect_stderr(stderr):
                        code = main(["--input", "-"])
                self.assertEqual(code, 1)
                self.assertIn("no dependencies parsed", stderr.getvalue())

    def test_missing_input_file_raises(self):
        # Pin current behaviour: a missing input file is an unhandled
        # FileNotFoundError, not a clean exit code.
        with tempfile.TemporaryDirectory() as tmp:
            missing = os.path.join(tmp, "does-not-exist.txt")
            with self.assertRaises(FileNotFoundError):
                main(["--input", missing])


if __name__ == "__main__":
    unittest.main()
