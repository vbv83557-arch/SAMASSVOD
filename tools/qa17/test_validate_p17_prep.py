#!/usr/bin/env python3
"""Tests for validate_p17_prep.py (dry-run only; live Prompt 17 is NOT_RUN).

Run: python3 tools/qa17/test_validate_p17_prep.py
"""
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import validate_p17_prep as v

HERE = Path(__file__).resolve().parent
PREP_TEXT = (HERE / "P17_PREP_AR.md").read_text(encoding="utf-8")
MATRIX_PATH = HERE.parent.parent / "docs" / "PROMPT_17_QA_MATRIX_AR.md"
MATRIX_TEXT = (MATRIX_PATH.read_text(encoding="utf-8")
               if MATRIX_PATH.is_file() else None)


class ValidateP17PrepTest(unittest.TestCase):
    def test_real_document_is_complete(self):
        self.assertEqual([], v.validate(PREP_TEXT, MATRIX_TEXT))

    def test_all_31_items_in_matrix_order(self):
        ids = [item_id for item_id, _, _, _ in v.parse_prep(PREP_TEXT)]
        self.assertEqual(v.EXPECTED_IDS, ids)

    def test_every_item_not_run_with_coverage(self):
        for _, data_prep, device_prep, coverage in v.parse_prep(PREP_TEXT):
            self.assertTrue(data_prep)
            self.assertTrue(device_prep)
            self.assertIn(coverage, v.COVERAGE_VALUES)

    def test_missing_item_is_reported(self):
        broken = "\n".join(
            line for line in PREP_TEXT.splitlines()
            if not line.startswith("| 139 |")
        )
        problems = v.validate(broken, MATRIX_TEXT)
        self.assertTrue(any("31 matrix ids" in p for p in problems))

    def test_pass_claim_is_rejected(self):
        broken = PREP_TEXT.replace(
            "| 16 |", "| 16 |", 1).replace("`NOT_RUN` |", "`PASS` |", 1)
        problems = v.validate(broken, MATRIX_TEXT)
        self.assertTrue(problems)

    def test_unknown_coverage_is_not_parsed_as_prepared(self):
        broken = PREP_TEXT.replace("| مغطى |", "| كامل |", 1)
        problems = v.validate(broken, MATRIX_TEXT)
        self.assertTrue(any("31 matrix ids" in p for p in problems))

    def test_matrix_drift_is_reported(self):
        if MATRIX_TEXT is None:
            self.skipTest("matrix file not available")
        drifted = MATRIX_TEXT.replace("| 139 |", "| 140 |", 1)
        problems = v.validate(PREP_TEXT, drifted)
        self.assertTrue(any("matrix" in p for p in problems))


if __name__ == "__main__":
    unittest.main(verbosity=2)
