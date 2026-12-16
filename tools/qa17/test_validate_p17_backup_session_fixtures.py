#!/usr/bin/env python3
"""Tests for validate_p17_backup_session_fixtures.py (dry-run only).

Live Prompt 17 items 34/61/62/74/76 remain NOT_RUN; these tests exercise
only the local preparation-fixture validator.

Run: python3 tools/qa17/test_validate_p17_backup_session_fixtures.py
"""
import copy
import json
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import validate_p17_backup_session_fixtures as v

HERE = Path(__file__).resolve().parent
DATA = json.loads(
    (HERE / "p17_backup_session_fixtures.json").read_text(encoding="utf-8"))
DOC = (HERE / "P17_BACKUP_SESSION_FIXTURES_AR.md").read_text(encoding="utf-8")


def fresh():
    return copy.deepcopy(DATA)


class ValidateFixturesTest(unittest.TestCase):
    def test_real_fixtures_are_complete(self):
        self.assertEqual([], v.validate(DATA, DOC))

    def test_all_five_items_not_run(self):
        self.assertEqual({34, 61, 62, 74, 76},
                         {e["item"] for e in DATA["items"]})
        for entry in DATA["items"]:
            self.assertEqual("NOT_RUN", entry["liveStatus"])

    def test_valid_chain_is_linked_sealed_and_counted(self):
        chain = DATA["backupChains"][0]
        base = chain["full"]["backupId"]
        self.assertGreaterEqual(len(chain["deltas"]), 3)
        for point in chain["deltas"]:
            self.assertEqual(base, point["baseBackupId"])
            self.assertEqual(v.actual_record_counts(point["delta"]),
                             point["recordCounts"])
            self.assertEqual(v.canonical_sha256(point), point["sha256"])
            base = point["backupId"]

    def test_pass_claim_in_json_is_rejected(self):
        broken = fresh()
        broken["items"][0]["liveStatus"] = "PASS"
        self.assertTrue(v.validate(broken, DOC))

    def test_fail_claim_in_doc_is_rejected(self):
        broken_doc = DOC + "\n**الحالة: `FAIL`**\n"
        self.assertTrue(any("FAIL" in p for p in v.validate(DATA, broken_doc)))

    def test_missing_item_is_rejected(self):
        broken = fresh()
        broken["items"] = [e for e in broken["items"] if e["item"] != 76]
        self.assertTrue(any("items must be exactly" in p
                            for p in v.validate(broken, DOC)))

    def test_broken_chain_linkage_is_rejected(self):
        broken = fresh()
        broken["backupChains"][0]["deltas"][1]["baseBackupId"] = "fake-full-0001"
        self.assertTrue(any("does not continue the chain" in p
                            for p in v.validate(broken, DOC)))

    def test_tampered_valid_delta_checksum_is_rejected(self):
        broken = fresh()
        point = broken["backupChains"][0]["deltas"][0]
        point["delta"]["localDeletes"] = []
        self.assertTrue(v.validate(broken, DOC))

    def test_fixed_corrupt_checksum_is_rejected(self):
        # "Repairing" an intentional corruption must be caught: the case
        # would no longer prepare item 76.
        broken = fresh()
        case = next(c for c in broken["corruptCases"]
                    if c["fixtureId"] == "corrupt-checksum-mismatch")
        case["delta"]["sha256"] = v.canonical_sha256(case["delta"])
        self.assertTrue(any("corruption is absent" in p
                            for p in v.validate(broken, DOC)))

    def test_missing_link_pointing_at_real_point_is_rejected(self):
        broken = fresh()
        case = next(c for c in broken["corruptCases"]
                    if c["fixtureId"] == "corrupt-missing-link")
        case["delta"]["baseBackupId"] = "fake-full-0001"
        case["delta"]["sha256"] = v.canonical_sha256(case["delta"])
        self.assertTrue(any("corruption is absent" in p
                            for p in v.validate(broken, DOC)))

    def test_parseable_truncated_manifest_is_rejected(self):
        broken = fresh()
        case = next(c for c in broken["corruptCases"]
                    if c["fixtureId"] == "corrupt-truncated-manifest")
        case["truncatedManifestRaw"] = '{"backupId": "fake-delta-truncated"}'
        self.assertTrue(any("truncation is absent" in p
                            for p in v.validate(broken, DOC)))

    def test_unmarked_token_is_rejected(self):
        broken = fresh()
        case = next(c for c in broken["sessionCases"]
                    if c["fixtureId"] == "session-expired-token")
        case["token"] = "not-a-marked-fake-value"
        self.assertTrue(any("FAKE" in p for p in v.validate(broken, DOC)))

    def test_sample_response_must_be_labelled_not_captured(self):
        broken = fresh()
        case = next(c for c in broken["sessionCases"]
                    if c["fixtureId"] == "session-revoked")
        case["sampleHttpResponse"]["sampleNotCaptured"] = False
        self.assertTrue(any("sampleNotCaptured" in p
                            for p in v.validate(broken, DOC)))

    def test_secret_like_key_is_rejected(self):
        broken = fresh()
        broken["backupChains"][0]["deltas"][0]["metadata"]["password"] = "x"
        self.assertTrue(any("secret-like" in p
                            for p in v.validate(broken, DOC)))

    def test_undocumented_fixture_is_rejected(self):
        broken_doc = DOC.replace("corrupt-repeated-delta", "corrupt-removed")
        self.assertTrue(any("not documented" in p
                            for p in v.validate(DATA, broken_doc)))


if __name__ == "__main__":
    unittest.main(verbosity=2)
