#!/usr/bin/env python3
"""Unit tests for the QA17 FGS scenarios dry-run validator (batch 6 task 10).

These tests only exercise the static document checker. Live execution of
FGS-1..FGS-6 on a device remains NOT_RUN; nothing here runs a scenario.

Run: python3 tools/qa17/test_validate_fgs_scenarios.py
"""
import importlib.util
import unittest
from pathlib import Path

_spec = importlib.util.spec_from_file_location(
    "validate_fgs_scenarios",
    Path(__file__).with_name("validate_fgs_scenarios.py"),
)
validator = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(validator)

REAL_DOC = Path(__file__).with_name("FGS_SCENARIOS_AR.md")


def scenario_block(n, status="NOT_RUN", omit_heading=None):
    headings = ["شروط مسبقة", "خطوات", "النتيجة المتوقعة", "أدلة خاصة", "نجاح/فشل"]
    parts = [
        f"## FGS-{n} — عنوان",
        f"**الحالة: `{status}`** — بيئة مطلوبة: جهاز تجريبي.",
        "**التعريف (المصفوفة):** «تعريف.»",
        "**سلوك الكود المرجعي (نصي):** مرجع.",
    ]
    for heading in headings:
        if heading == omit_heading:
            continue
        parts.append(f"### {heading}")
        parts.append("1. خطوة." if heading == "خطوات" else "نص.")
    return "\n\n".join(parts)


def synthetic_doc(blocks):
    return "\n\n".join(
        [
            "# سيناريوهات FGS",
            "> **الحالة الحية لكل سيناريو في هذا الملف: `NOT_RUN`.**",
            "## قواعد مشتركة (تنطبق على FGS-1..FGS-6)\n\nقواعد.",
            *blocks,
            "## نموذج تسجيل نتيجة (يُنسخ لكل حالة عند التنفيذ الحي)\n\nنموذج.",
            "حتى يُملأ هذا النموذج، تبقى FGS-1..FGS-6 جميعها\n`NOT_RUN`.",
        ]
    )


class ValidateFgsScenariosTests(unittest.TestCase):
    def test_real_document_is_complete(self):
        problems = validator.validate(REAL_DOC.read_text(encoding="utf-8"))
        self.assertEqual([], problems)

    def test_synthetic_complete_document_passes(self):
        doc = synthetic_doc([scenario_block(n) for n in range(1, 7)])
        self.assertEqual([], validator.validate(doc))

    def test_missing_scenario_fails(self):
        doc = synthetic_doc([scenario_block(n) for n in range(1, 6)])
        problems = validator.validate(doc)
        self.assertTrue(any("scenario ids" in p for p in problems), problems)

    def test_out_of_order_scenarios_fail(self):
        order = [1, 2, 3, 5, 4, 6]
        doc = synthetic_doc([scenario_block(n) for n in order])
        problems = validator.validate(doc)
        self.assertTrue(any("scenario ids" in p for p in problems), problems)

    def test_missing_section_fails(self):
        blocks = [scenario_block(n) for n in range(1, 7)]
        blocks[2] = scenario_block(3, omit_heading="أدلة خاصة")
        problems = validator.validate(synthetic_doc(blocks))
        self.assertTrue(
            any(p.startswith("FGS-3:") and "أدلة خاصة" in p for p in problems),
            problems,
        )

    def test_claimed_live_pass_fails(self):
        blocks = [scenario_block(n) for n in range(1, 7)]
        blocks[0] = scenario_block(1, status="PASS")
        problems = validator.validate(synthetic_doc(blocks))
        self.assertTrue(any(p.startswith("FGS-1:") for p in problems), problems)

    def test_missing_banner_and_template_fail(self):
        doc = synthetic_doc([scenario_block(n) for n in range(1, 7)])
        doc = doc.replace("الحالة الحية لكل سيناريو في هذا الملف: `NOT_RUN`", "حالة")
        doc = doc.replace("## نموذج تسجيل نتيجة", "## نموذج آخر")
        problems = validator.validate(doc)
        self.assertTrue(any("banner" in p for p in problems), problems)
        self.assertTrue(any("template" in p for p in problems), problems)

    def test_split_headings_with_suffixes_are_accepted(self):
        # FGS-3/FGS-6 use "خطوات 3-أ ..." style headings in the real file.
        block = scenario_block(3).replace("### خطوات", "### خطوات 3-أ (من الإشعارة)")
        blocks = [scenario_block(n) for n in range(1, 7)]
        blocks[2] = block
        self.assertEqual([], validator.validate(synthetic_doc(blocks)))


if __name__ == "__main__":
    unittest.main()
