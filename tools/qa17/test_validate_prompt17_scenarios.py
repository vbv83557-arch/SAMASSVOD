#!/usr/bin/env python3
"""Unit tests for the QA17 Prompt 17 scenarios dry-run validator (batch 7 task 10).

These tests only exercise the static document checker. Live execution of
the 31 Prompt 17 items on a device remains NOT_RUN; nothing here runs a
scenario.

Run: python3 tools/qa17/test_validate_prompt17_scenarios.py
"""
import importlib.util
import unittest
from pathlib import Path

_spec = importlib.util.spec_from_file_location(
    "validate_prompt17_scenarios",
    Path(__file__).with_name("validate_prompt17_scenarios.py"),
)
validator = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(validator)

REAL_DOC = Path(__file__).with_name("PROMPT17_SCENARIOS_AR.md")
REAL_MATRIX = (Path(__file__).resolve().parent.parent.parent
               / "docs" / "PROMPT_17_QA_MATRIX_AR.md")


def item_block(item_id, status="NOT_RUN", omit_heading=None, steps=3,
               definition="تعريف تجريبي."):
    headings = ["شروط مسبقة", "خطوات", "النتيجة المتوقعة", "أدلة خاصة", "نجاح/فشل"]
    parts = [
        f"## بند {item_id} — عنوان",
        f"**الحالة: `{status}`** — بيئة مطلوبة: جهاز/خادم تجريبي.",
        f"**التعريف (المصفوفة):** «{definition}»",
    ]
    for heading in headings:
        if heading == omit_heading:
            continue
        parts.append(f"### {heading}")
        if heading == "خطوات":
            parts.append("\n".join(f"{n}. خطوة {n}." for n in range(1, steps + 1)))
        else:
            parts.append("نص.")
    return "\n\n".join(parts)


def synthetic_doc(blocks):
    return "\n\n".join(
        [
            "# سيناريوهات Prompt 17",
            "> **الحالة الحية لكل بند في هذا الملف: `NOT_RUN`.**",
            "## قواعد مشتركة (تنطبق على البنود الـ31 كلها)\n\nقواعد.",
            *blocks,
            "## نموذج تسجيل نتيجة (يُنسخ لكل بند عند التنفيذ الحي)\n\nنموذج.",
            "حتى يُملأ هذا النموذج، تبقى البنود الـ31 جميعها\n`NOT_RUN`.",
        ]
    )


def full_blocks(**kwargs):
    return [item_block(item_id, **kwargs) for item_id in validator.EXPECTED_IDS]


class ValidatePrompt17ScenariosTests(unittest.TestCase):
    def test_real_document_is_complete_against_real_matrix(self):
        problems = validator.validate(
            REAL_DOC.read_text(encoding="utf-8"),
            REAL_MATRIX.read_text(encoding="utf-8"),
        )
        self.assertEqual([], problems)

    def test_expected_ids_are_the_31_matrix_ids(self):
        self.assertEqual(31, len(validator.EXPECTED_IDS))
        matrix_ids = sorted(validator.parse_matrix(
            REAL_MATRIX.read_text(encoding="utf-8")))
        self.assertEqual(sorted(validator.EXPECTED_IDS), matrix_ids)

    def test_synthetic_complete_document_passes(self):
        self.assertEqual([], validator.validate(synthetic_doc(full_blocks())))

    def test_missing_item_fails(self):
        blocks = full_blocks()[:-1]
        problems = validator.validate(synthetic_doc(blocks))
        self.assertTrue(any("item ids" in p for p in problems), problems)

    def test_out_of_order_items_fail(self):
        blocks = full_blocks()
        blocks[0], blocks[1] = blocks[1], blocks[0]
        problems = validator.validate(synthetic_doc(blocks))
        self.assertTrue(any("item ids" in p for p in problems), problems)

    def test_missing_expected_result_section_fails(self):
        blocks = full_blocks()
        blocks[4] = item_block(validator.EXPECTED_IDS[4],
                               omit_heading="النتيجة المتوقعة")
        problems = validator.validate(synthetic_doc(blocks))
        self.assertTrue(
            any(p.startswith(f"بند {validator.EXPECTED_IDS[4]}:")
                and "النتيجة المتوقعة" in p for p in problems),
            problems,
        )

    def test_too_few_steps_fails(self):
        blocks = full_blocks()
        blocks[0] = item_block(validator.EXPECTED_IDS[0], steps=1)
        problems = validator.validate(synthetic_doc(blocks))
        self.assertTrue(
            any("numbered step" in p for p in problems), problems)

    def test_claimed_live_pass_fails(self):
        blocks = full_blocks()
        blocks[0] = item_block(validator.EXPECTED_IDS[0], status="PASS")
        problems = validator.validate(synthetic_doc(blocks))
        self.assertTrue(
            any(p.startswith(f"بند {validator.EXPECTED_IDS[0]}:")
                for p in problems),
            problems,
        )

    def test_definition_drift_against_matrix_fails(self):
        matrix = "\n".join(
            f"| {item_id} | تعريف المصفوفة {item_id}. | `NOT_RUN` | جهاز/خادم تجريبي |"
            for item_id in validator.EXPECTED_IDS
        )
        # Synthetic blocks carry a different definition text.
        problems = validator.validate(synthetic_doc(full_blocks()), matrix)
        self.assertTrue(
            any("drifted" in p for p in problems), problems)

    def test_missing_banner_and_template_fail(self):
        doc = synthetic_doc(full_blocks())
        doc = doc.replace("الحالة الحية لكل بند في هذا الملف: `NOT_RUN`", "حالة")
        doc = doc.replace("## نموذج تسجيل نتيجة", "## نموذج آخر")
        problems = validator.validate(doc)
        self.assertTrue(any("banner" in p for p in problems), problems)
        self.assertTrue(any("template" in p for p in problems), problems)


if __name__ == "__main__":
    unittest.main()
