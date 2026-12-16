#!/usr/bin/env python3
"""Tests for validate_p17_dryrun_rehearsal (preparation only, all NOT_RUN).

Run: python3 tools/qa17/test_validate_p17_dryrun_rehearsal.py
"""
import importlib.util
import json
import tempfile
import unittest
from pathlib import Path

_spec = importlib.util.spec_from_file_location(
    "validate_p17_dryrun_rehearsal",
    Path(__file__).with_name("validate_p17_dryrun_rehearsal.py"),
)
rehearsal = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(rehearsal)


def write_root(root, *, verdict="NOT_RUN", drop_source=None, seed_gaps=True,
               fixture_ref=True, evidence=None, drop_item=None):
    rows = "\n".join(
        f"| {item_id} | بيانات تحضير | جهاز/خادم تحضير | جزئي | `NOT_RUN` |"
        for item_id in rehearsal.EXPECTED_IDS
        if item_id != drop_item
    )
    files = {
        "P17_PREP_AR.md": (
            "# تحضير\n\n> **الحالة الحية لكل بند: `NOT_RUN`.**\n\n" + rows + "\n"
        ),
        "generate_seed.py": (
            "# --library-count\ndef series_specs():\n    return []\n"
            if seed_gaps else "# plain seed\n"
        ),
        "p17_backup_session_fixtures.json": json.dumps({
            "fixtureOnly": True,
            "liveStatus": "NOT_RUN",
            "items": [
                {"item": item_id, "liveStatus": "NOT_RUN",
                 "fixtureIds": [f"fixture-{item_id}"]}
                for item_id in sorted(rehearsal.FIXTURE_ITEMS)
            ],
        }),
        "p17_evidence_runsheet.json": json.dumps({
            "schema": "p17-evidence-runsheet/v1",
            "live_status": "NOT_RUN",
            "items": [
                {
                    "id": item_id,
                    "title": f"بند {item_id}",
                    "requirements": {"prep_data": (
                        ["#302 مصفوفة تحضير P17"]
                        + (["#304 بيانات"] if fixture_ref
                           and item_id in rehearsal.FIXTURE_ITEMS else [])
                        + (["#303 بذرة"] if item_id in rehearsal.SEED_GAP_ITEMS
                           else [])
                    )},
                    "steps_ref": "PROMPT17_SCENARIOS_AR.md",
                    "success_criterion": "النتيجة المتوقعة كما هي",
                    "verdict": verdict,
                    "evidence": evidence or {
                        "screenshots": [], "log": None, "executed_at": None,
                    },
                }
                for item_id in rehearsal.EXPECTED_IDS
            ],
        }, ensure_ascii=False),
    }
    for name, content in files.items():
        if name != drop_source:
            (root / name).write_text(content, encoding="utf-8")


class RehearsalTest(unittest.TestCase):
    def problems(self, **kwargs):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            write_root(root, **kwargs)
            return rehearsal.validate(root)

    def test_complete_linkage_passes(self):
        self.assertEqual(self.problems(), [])

    def test_missing_source_is_reported_not_passed(self):
        problems = self.problems(drop_source="p17_evidence_runsheet.json")
        self.assertTrue(any("#305" in p for p in problems), problems)

    def test_live_verdict_rejected(self):
        for verdict in ("PASS", "FAIL"):
            problems = self.problems(verdict=verdict)
            self.assertTrue(
                any("live verdict" in p for p in problems), (verdict, problems)
            )

    def test_filled_evidence_rejected(self):
        problems = self.problems(evidence={
            "screenshots": ["shot.png"], "log": None, "executed_at": None,
        })
        self.assertTrue(any("live-run evidence" in p for p in problems), problems)

    def test_missing_prep_row_rejected(self):
        problems = self.problems(drop_item=81)
        self.assertTrue(any("#302" in p for p in problems), problems)

    def test_seed_gaps_must_exist(self):
        problems = self.problems(seed_gaps=False)
        self.assertTrue(any("--library-count" in p for p in problems), problems)
        self.assertTrue(any("series_specs" in p for p in problems), problems)

    def test_fixture_items_must_link_fixtures(self):
        problems = self.problems(fixture_ref=False)
        self.assertTrue(any("#304" in p for p in problems), problems)


if __name__ == "__main__":
    unittest.main()
