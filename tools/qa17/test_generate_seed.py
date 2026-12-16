#!/usr/bin/env python3
"""Automated tests for the QA17 seed generator (batch 3 task 10).

Proves determinism, tamper detection, and refusal to overwrite a non-empty
directory. Live/device execution of Prompt 17 remains NOT_RUN: these tests only
exercise the local generator, never the app, a server, or a device.

Run: python3 -m unittest tools.qa17.test_generate_seed  (from repo root)
 or: python3 tools/qa17/test_generate_seed.py
"""
import hashlib
import importlib.util
import json
import sys
import tempfile
import unittest
from pathlib import Path

_spec = importlib.util.spec_from_file_location(
    "generate_seed", Path(__file__).with_name("generate_seed.py")
)
generate_seed = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(generate_seed)


def tree_hashes(root: Path) -> dict:
    return {
        p.relative_to(root).as_posix(): hashlib.sha256(p.read_bytes()).hexdigest()
        for p in sorted(root.rglob("*"))
        if p.is_file()
    }


class Qa17GeneratorTests(unittest.TestCase):
    def setUp(self):
        self._tmp = tempfile.TemporaryDirectory()
        self.base = Path(self._tmp.name)

    def tearDown(self):
        self._tmp.cleanup()

    def test_deterministic_byte_identical_bundles(self):
        a, b = self.base / "a", self.base / "b"
        manifest_a = generate_seed.generate(a, force=False)
        manifest_b = generate_seed.generate(b, force=False)
        self.assertEqual(manifest_a, manifest_b)
        self.assertEqual(tree_hashes(a), tree_hashes(b))
        self.assertEqual(
            (a / "manifest.json").read_bytes(), (b / "manifest.json").read_bytes()
        )
        self.assertEqual(manifest_a["live_execution"], "NOT_RUN")
        self.assertEqual(generate_seed.verify(a), [])

    def test_manifest_matches_files(self):
        out = self.base / "bundle"
        manifest = generate_seed.generate(out, force=False)
        on_disk = json.loads((out / "manifest.json").read_text(encoding="utf-8"))
        self.assertEqual(on_disk["file_count"], len(on_disk["files"]))
        self.assertEqual(on_disk["total_size"], sum(e["size"] for e in on_disk["files"]))
        for entry in on_disk["files"]:
            data = (out / entry["path"]).read_bytes()
            self.assertEqual(len(data), entry["size"], entry["path"])
            self.assertEqual(hashlib.sha256(data).hexdigest(), entry["sha256"], entry["path"])
        self.assertEqual(manifest["file_count"], on_disk["file_count"])

    def test_tamper_detection(self):
        out = self.base / "bundle"
        generate_seed.generate(out, force=False)
        target = out / "english.txt"
        target.write_bytes(target.read_bytes() + b"tampered")
        problems = generate_seed.verify(out)
        self.assertTrue(any("english.txt" in p for p in problems), problems)

    def test_missing_and_unlisted_files_detected(self):
        out = self.base / "bundle"
        generate_seed.generate(out, force=False)
        (out / "arabic.txt").unlink()
        (out / "extra.txt").write_text("extra", encoding="utf-8")
        problems = generate_seed.verify(out)
        self.assertTrue(any("missing file: arabic.txt" in p for p in problems), problems)
        self.assertTrue(any("unlisted file: extra.txt" in p for p in problems), problems)

    def test_refuses_to_overwrite_non_empty_without_force(self):
        out = self.base / "bundle"
        out.mkdir()
        (out / "keep.txt").write_text("keep", encoding="utf-8")
        with self.assertRaises(SystemExit):
            generate_seed.generate(out, force=False)
        self.assertEqual((out / "keep.txt").read_text(encoding="utf-8"), "keep")

    def test_series_tree_preparation_only(self):
        out = self.base / "bundle"
        manifest = generate_seed.generate(out, force=False)
        episodes = [e for e in manifest["files"] if e["kind"] == "episode-dummy"]
        self.assertEqual(manifest["series_episode_count"], len(episodes))
        self.assertEqual(len(episodes), 8)  # S00E01 + S01E01-04 + S02E01,02,04
        paths = {e["path"] for e in manifest["files"]}
        self.assertTrue(any("S02E04" in p for p in paths))
        self.assertFalse(any("S02E03" in p for p in paths))  # deliberate gap
        for entry in episodes:
            self.assertIn("NOT playable", entry["purpose"])
            self.assertLess(entry["size"], 1024)
            sidecar = entry["path"].removesuffix(".mp4") + ".ar.srt"
            self.assertIn(sidecar, paths)
        self.assertTrue(manifest["preparation_only"])
        self.assertEqual(generate_seed.verify(out), [])

    def test_library_count_configurable_and_deterministic(self):
        a, b = self.base / "a", self.base / "b"
        manifest_a = generate_seed.generate(a, force=False, library_count=250)
        manifest_b = generate_seed.generate(b, force=False, library_count=250)
        self.assertEqual(manifest_a, manifest_b)
        self.assertEqual(manifest_a["library_count"], 250)
        library = [e for e in manifest_a["files"] if e["kind"] == "library-dummy"]
        self.assertEqual(len(library), 250)
        self.assertEqual(generate_seed.verify(a), [])
        default = generate_seed.generate(self.base / "c", force=False)
        self.assertEqual(default["library_count"], 0)
        self.assertEqual(
            manifest_a["file_count"], default["file_count"] + 250
        )

    def test_library_count_bounds_rejected(self):
        for bad in (-1, generate_seed.MAX_LIBRARY_COUNT + 1):
            with self.assertRaises(ValueError):
                generate_seed.build_specs(bad)

    def test_verify_rejects_count_and_live_claim_tampering(self):
        out = self.base / "bundle"
        generate_seed.generate(out, force=False, library_count=5)
        manifest_path = out / "manifest.json"
        manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
        manifest["library_count"] = 999
        manifest["live_execution"] = "PASS"
        manifest_path.write_text(json.dumps(manifest), encoding="utf-8")
        problems = generate_seed.verify(out)
        self.assertTrue(any("library_count mismatch" in p for p in problems), problems)
        self.assertTrue(any("NOT_RUN" in p for p in problems), problems)

    def test_force_regenerates_identical_bundle(self):
        out = self.base / "bundle"
        first = generate_seed.generate(out, force=False)
        (out / "english.txt").write_bytes(b"corrupt")
        second = generate_seed.generate(out, force=True)
        self.assertEqual(first, second)
        self.assertEqual(generate_seed.verify(out), [])


if __name__ == "__main__":
    unittest.main(argv=[sys.argv[0], "-v"])
