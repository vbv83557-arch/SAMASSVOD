#!/usr/bin/env python3
"""Dry-run completeness validator for the full Prompt 17 checklist (batch 7 task 10).

Statically checks that tools/qa17/PROMPT17_SCENARIOS_AR.md covers all 31
Prompt 17 items from docs/PROMPT_17_QA_MATRIX_AR.md, in matrix order, each
with its matrix definition verbatim, live status explicitly NOT_RUN,
numbered execution steps, and an expected result, plus the shared rules
and the result-recording template. When the matrix file is available its
item ids and definitions are cross-checked against the scenarios file, so
the two documents cannot silently drift apart.

This is a documentation dry-run only: it executes no scenario, touches no
device, server, or app, and can never turn an item PASS. Live execution of
all 31 items remains NOT_RUN until run on a device with a test OpenList
server per docs/PROMPT_17_QA_MATRIX_AR.md.

Usage: python3 tools/qa17/validate_prompt17_scenarios.py [path-to-PROMPT17_SCENARIOS_AR.md]
Exit code 0 = complete, 1 = problems found (each printed as FAIL: ...).
"""
import re
import sys
from pathlib import Path

EXPECTED_IDS = [
    16, 22, 23, 32, 33, 34, 40, 41, 48, 49, 50, 53, 54, 60, 61, 62,
    68, 69, 73, 74, 76, 80, 81, 86, 87, 95, 96, 115, 116, 122, 139,
]

REQUIRED_HEADING_PREFIXES = [
    "شروط مسبقة",
    "خطوات",
    "النتيجة المتوقعة",
    "أدلة خاصة",
    "نجاح/فشل",
]
REQUIRED_BODY_MARKERS = [
    "**الحالة: `NOT_RUN`**",
    "**التعريف (المصفوفة):**",
]
MIN_NUMBERED_STEPS = 3

ITEM_HEADING = re.compile(r"^## بند (\d+)\b.*$", re.MULTILINE)
NUMBERED_STEP = re.compile(r"^\d+\.\s+\S", re.MULTILINE)
# Matrix rows for the original 31 items only: "| 16 | ... | `NOT_RUN` | ... |".
# FGS rows ("| FGS-1 | ...") intentionally do not match.
MATRIX_ROW = re.compile(r"^\|\s*(\d+)\s*\|\s*(.+?)\s*\|\s*`NOT_RUN`\s*\|", re.MULTILINE)


def split_items(text):
    """Return (preamble, [(item_id, body), ...]) split on ## بند <n>."""
    matches = list(ITEM_HEADING.finditer(text))
    preamble = text[: matches[0].start()] if matches else text
    items = []
    for i, match in enumerate(matches):
        end = matches[i + 1].start() if i + 1 < len(matches) else len(text)
        body = text[match.end():end]
        template_at = body.find("\n## نموذج تسجيل نتيجة")
        if template_at != -1:
            body = body[:template_at]
        items.append((int(match.group(1)), body))
    return preamble, items


def parse_matrix(text):
    """Return {item_id: definition} for the NOT_RUN rows of the QA matrix."""
    return {int(item_id): definition.strip()
            for item_id, definition in MATRIX_ROW.findall(text)}


def _normalize(text):
    return " ".join(text.split())


def validate(text, matrix_text=None):
    """Return a list of problem strings; empty means the document is complete."""
    problems = []

    if "الحالة الحية لكل بند في هذا الملف: `NOT_RUN`" not in text:
        problems.append("missing global NOT_RUN banner at top of file")
    if "## قواعد مشتركة (تنطبق على البنود الـ31 كلها)" not in text:
        problems.append("missing shared-rules section (قواعد مشتركة)")
    if "## نموذج تسجيل نتيجة" not in text:
        problems.append("missing result-recording template (نموذج تسجيل نتيجة)")
    if "تبقى البنود الـ31 جميعها" not in text or "`NOT_RUN`" not in text:
        problems.append("missing closing statement that all 31 items stay NOT_RUN")

    _, items = split_items(text)
    found_ids = [item_id for item_id, _ in items]
    if found_ids != EXPECTED_IDS:
        problems.append(
            f"item ids must be exactly the 31 matrix ids {EXPECTED_IDS} "
            f"in order, found {found_ids}"
        )

    definitions = parse_matrix(matrix_text) if matrix_text is not None else None
    if definitions is not None and sorted(definitions) != sorted(EXPECTED_IDS):
        problems.append(
            "matrix NOT_RUN item ids do not match the expected 31 ids: "
            f"matrix has {sorted(definitions)}"
        )

    for item_id, body in items:
        label = f"بند {item_id}"
        for marker in REQUIRED_BODY_MARKERS:
            if marker not in body:
                problems.append(f"{label}: missing required marker {marker!r}")
        # An item must never claim a live result in this document.
        for claimed in ("**الحالة: `PASS`**", "**الحالة: `FAIL`**"):
            if claimed in body:
                problems.append(f"{label}: claims live status {claimed!r}; must stay NOT_RUN")
        headings = re.findall(r"^### (.+)$", body, re.MULTILINE)
        for prefix in REQUIRED_HEADING_PREFIXES:
            if not any(h.startswith(prefix) for h in headings):
                problems.append(f"{label}: missing section heading '### {prefix}...'")
        steps = NUMBERED_STEP.findall(body)
        if len(steps) < MIN_NUMBERED_STEPS:
            problems.append(
                f"{label}: only {len(steps)} numbered step(s), "
                f"need at least {MIN_NUMBERED_STEPS}"
            )
        if definitions is not None and item_id in definitions:
            if _normalize(definitions[item_id]) not in _normalize(body):
                problems.append(
                    f"{label}: matrix definition not reproduced verbatim; "
                    "scenarios file and matrix have drifted"
                )
    return problems


def main(argv):
    here = Path(__file__).resolve().parent
    path = Path(argv[1]) if len(argv) > 1 else here / "PROMPT17_SCENARIOS_AR.md"
    if not path.is_file():
        print(f"FAIL: scenarios file not found: {path}")
        return 1
    text = path.read_text(encoding="utf-8")
    matrix_path = here.parent.parent / "docs" / "PROMPT_17_QA_MATRIX_AR.md"
    matrix_text = (matrix_path.read_text(encoding="utf-8")
                   if matrix_path.is_file() else None)
    if matrix_text is None:
        print(f"NOTE: matrix not found at {matrix_path}; "
              "definition cross-check skipped")
    problems = validate(text, matrix_text)
    _, items = split_items(text)
    for item_id, _ in items:
        own = [p for p in problems if p.startswith(f"بند {item_id}:")]
        print(f"بند {item_id}: {'INCOMPLETE' if own else 'complete'} (live: NOT_RUN)")
    for problem in problems:
        print(f"FAIL: {problem}")
    if problems:
        print(f"RESULT: FAIL ({len(problems)} problem(s)); live execution NOT_RUN")
        return 1
    print(
        "RESULT: OK - all 31 Prompt 17 items structurally complete; "
        "live execution remains NOT_RUN (dry-run only, nothing was executed)"
    )
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
