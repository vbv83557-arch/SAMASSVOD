#!/usr/bin/env python3
"""Tests for validate_p17_evidence_runsheet (batch 9 task 90)."""
import copy
import json
import unittest
from pathlib import Path

from validate_p17_evidence_runsheet import EXPECTED_IDS, validate

TEMPLATE = Path(__file__).with_name("p17_evidence_runsheet.json")


def load_template():
    return json.loads(TEMPLATE.read_text(encoding="utf-8"))


class RunsheetTemplateTest(unittest.TestCase):
    def test_template_is_valid_and_all_not_run(self):
        doc = load_template()
        self.assertEqual(validate(doc), [])
        self.assertEqual([i["id"] for i in doc["items"]], EXPECTED_IDS)
        self.assertTrue(all(i["verdict"] == "NOT_RUN" for i in doc["items"]))

    def test_pass_without_evidence_is_rejected(self):
        doc = load_template()
        doc["items"][0]["verdict"] = "PASS"
        problems = validate(doc)
        self.assertTrue(any("without attached evidence" in p for p in problems))
        self.assertTrue(any("main_sha" in p for p in problems))

    def test_fail_without_evidence_is_rejected(self):
        doc = load_template()
        doc["items"][0]["verdict"] = "FAIL"
        self.assertTrue(validate(doc))

    def test_pass_with_full_evidence_is_accepted(self):
        doc = load_template()
        item = doc["items"][0]
        item["verdict"] = "PASS"
        item["evidence"] = {
            "screenshots": ["evidence/16-after-process-death.png"],
            "log": "evidence/16-logcat.txt",
            "executed_at": "2026-12-20T10:00:00+03:00",
            "app_version": "1.0.0 (1)",
            "main_sha": "a" * 40,
            "notes": "observed as expected",
        }
        self.assertEqual(validate(doc), [])

    def test_pass_with_short_sha_is_rejected(self):
        doc = load_template()
        item = doc["items"][0]
        item["verdict"] = "PASS"
        item["evidence"].update(
            screenshots=["evidence/x.png"],
            executed_at="2026-12-20T10:00:00+03:00",
            app_version="1.0.0 (1)",
            main_sha="abc123",
        )
        self.assertTrue(any("main_sha" in p for p in validate(doc)))

    def test_not_run_with_live_evidence_is_rejected(self):
        doc = load_template()
        doc["items"][0]["evidence"]["screenshots"] = ["evidence/x.png"]
        self.assertTrue(any("NOT_RUN" in p for p in validate(doc)))

    def test_missing_or_reordered_items_are_rejected(self):
        doc = load_template()
        doc["items"] = doc["items"][:-1]
        self.assertTrue(validate(doc))
        doc = load_template()
        doc["items"][0], doc["items"][1] = doc["items"][1], doc["items"][0]
        self.assertTrue(validate(doc))

    def test_unknown_verdict_is_rejected(self):
        doc = copy.deepcopy(load_template())
        doc["items"][0]["verdict"] = "DONE"
        self.assertTrue(any("verdict" in p for p in validate(doc)))


if __name__ == "__main__":
    unittest.main()
