#!/usr/bin/env python3
import copy, json, unittest
from pathlib import Path
from validate_p17_device_server_checklist import validate, EXPECTED_ITEMS

DOC = json.loads((Path(__file__).parent /
                  "p17_device_server_checklist.json").read_text(encoding="utf-8"))

class ChecklistTest(unittest.TestCase):
    def test_shipped_checklist_is_valid(self):
        self.assertEqual(validate(copy.deepcopy(DOC)), [])
    def test_live_verdict_rejected(self):
        doc = copy.deepcopy(DOC); doc["live_status"] = "PASS"
        self.assertTrue(validate(doc))
    def test_entry_status_must_stay_not_run(self):
        doc = copy.deepcopy(DOC)
        doc["sections"][0]["entries"][0]["status"] = "FAIL"
        self.assertTrue(validate(doc))
    def test_missing_item_rejected(self):
        doc = copy.deepcopy(DOC); doc["items"] = EXPECTED_ITEMS[:-1]
        self.assertTrue(validate(doc))
    def test_unknown_item_rejected(self):
        doc = copy.deepcopy(DOC)
        doc["sections"][0]["entries"][0]["items"] = [999]
        self.assertTrue(validate(doc))
    def test_uncovered_item_rejected(self):
        doc = copy.deepcopy(DOC)
        for s in doc["sections"]:
            for e in s["entries"]:
                e["items"] = [i for i in e["items"] if i != 139] or [16]
        self.assertTrue(any("139" in e for e in validate(doc)))
    def test_duplicate_entry_id_rejected(self):
        doc = copy.deepcopy(DOC)
        doc["sections"][1]["entries"][0]["id"] = \
            doc["sections"][0]["entries"][0]["id"]
        self.assertTrue(validate(doc))
    def test_empty_verify_rejected(self):
        doc = copy.deepcopy(DOC)
        doc["sections"][2]["entries"][0]["verify"] = " "
        self.assertTrue(validate(doc))

if __name__ == "__main__":
    unittest.main(verbosity=2)
