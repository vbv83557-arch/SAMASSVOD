#!/usr/bin/env python3
"""Unit tests for the unified QA17 dry-run entry point (batch 8 task 8).

These tests only exercise the static document checkers through the
aggregating entry point. Live execution of FGS-1..FGS-6 and of the 31
Prompt 17 items on a device remains NOT_RUN; nothing here runs a
scenario.

Run: python3 tools/qa17/test_validate_qa17.py
"""
import contextlib
import importlib.util
import io
import tempfile
import unittest
from pathlib import Path

_spec = importlib.util.spec_from_file_location(
    "validate_qa17", Path(__file__).with_name("validate_qa17.py"))
unified = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(unified)

HERE = Path(__file__).resolve().parent
REAL_FGS = HERE / "FGS_SCENARIOS_AR.md"
REAL_PROMPT17 = HERE / "PROMPT17_SCENARIOS_AR.md"


def run_main(argv):
    stdout = io.StringIO()
    with contextlib.redirect_stdout(stdout):
        code = unified.main(argv)
    return code, stdout.getvalue()


class UnifiedQa17Tests(unittest.TestCase):
    def test_real_documents_both_complete(self):
        results = unified.run_checks()
        self.assertEqual([r.name for r in results], ["fgs", "prompt17"])
        self.assertEqual([r.problems for r in results], [[], []])
        self.assertEqual(unified.aggregate(results), (True, 0))

    def test_main_real_documents_exits_0_and_stays_not_run(self):
        code, out = run_main([])
        self.assertEqual(code, 0)
        self.assertIn("[fgs]", out)
        self.assertIn("[prompt17]", out)
        self.assertIn("RESULT: OK", out)
        self.assertIn("live execution remains NOT_RUN", out)
        # A dry-run must never present itself as a live pass.
        self.assertNotIn("RESULT: PASS", out)
        self.assertNotIn("live: PASS", out)

    def test_broken_fgs_does_not_hide_prompt17_verdict(self):
        with tempfile.TemporaryDirectory() as tmp:
            broken = Path(tmp) / "FGS_SCENARIOS_AR.md"
            broken.write_text("# فارغ\n", encoding="utf-8")
            code, out = run_main(["--fgs", str(broken)])
        self.assertEqual(code, 1)
        self.assertIn("[fgs] FGS scenarios FGS-1..FGS-6: FAIL", out)
        self.assertIn("FAIL: [fgs]", out)
        # The second check still ran and reported its own verdict.
        self.assertIn("[prompt17] Prompt 17 items (31): OK", out)
        self.assertIn("RESULT: FAIL", out)
        self.assertIn("live execution NOT_RUN", out)

    def test_broken_prompt17_does_not_hide_fgs_verdict(self):
        with tempfile.TemporaryDirectory() as tmp:
            broken = Path(tmp) / "PROMPT17_SCENARIOS_AR.md"
            broken.write_text("# فارغ\n", encoding="utf-8")
            code, out = run_main(["--prompt17", str(broken)])
        self.assertEqual(code, 1)
        self.assertIn("[fgs] FGS scenarios FGS-1..FGS-6: OK", out)
        self.assertIn("[prompt17] Prompt 17 items (31): FAIL", out)
        self.assertIn("FAIL: [prompt17]", out)
        self.assertIn("RESULT: FAIL", out)

    def test_both_broken_aggregates_problem_count(self):
        with tempfile.TemporaryDirectory() as tmp:
            fgs = Path(tmp) / "fgs.md"
            prompt17 = Path(tmp) / "prompt17.md"
            fgs.write_text("# فارغ\n", encoding="utf-8")
            prompt17.write_text("# فارغ\n", encoding="utf-8")
            results = unified.run_checks(fgs, prompt17)
            code, out = run_main(
                ["--fgs", str(fgs), "--prompt17", str(prompt17)])
        all_ok, total = unified.aggregate(results)
        self.assertFalse(all_ok)
        self.assertEqual(
            total, sum(len(r.problems) for r in results))
        self.assertGreater(total, 0)
        self.assertEqual(code, 1)
        self.assertIn(f"RESULT: FAIL ({total} problem(s) across 2 of 2 "
                      "checks)", out)

    def test_missing_files_are_problems_not_crashes(self):
        with tempfile.TemporaryDirectory() as tmp:
            missing_fgs = Path(tmp) / "no-fgs.md"
            missing_prompt17 = Path(tmp) / "no-prompt17.md"
            results = unified.run_checks(missing_fgs, missing_prompt17)
            code, out = run_main(["--fgs", str(missing_fgs),
                                  "--prompt17", str(missing_prompt17)])
        self.assertEqual(code, 1)
        for result in results:
            self.assertFalse(result.ok)
            self.assertIn("not found", result.problems[0])
        self.assertIn("FAIL: [fgs] scenarios file not found", out)
        self.assertIn("FAIL: [prompt17] scenarios file not found", out)

    def test_explicit_missing_matrix_fails_prompt17_only(self):
        with tempfile.TemporaryDirectory() as tmp:
            missing_matrix = Path(tmp) / "no-matrix.md"
            code, out = run_main(["--matrix", str(missing_matrix)])
        self.assertEqual(code, 1)
        self.assertIn("[fgs] FGS scenarios FGS-1..FGS-6: OK", out)
        self.assertIn("[prompt17] Prompt 17 items (31): FAIL", out)
        self.assertIn("matrix file not found", out)

    def test_real_matrix_cross_check_is_wired_by_default(self):
        # The default matrix exists in this tree, so no skip note and
        # the 31 definitions are cross-checked (drift would fail).
        results = unified.run_checks(REAL_FGS, REAL_PROMPT17)
        self.assertEqual(results[1].notes, [])
        self.assertEqual(results[1].problems, [])


if __name__ == "__main__":
    unittest.main()
