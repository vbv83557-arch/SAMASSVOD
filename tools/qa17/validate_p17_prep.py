#!/usr/bin/env python3
"""Dry-run completeness validator for the Prompt 17 preparation matrix.

Statically checks that tools/qa17/P17_PREP_AR.md prepares all 31 Prompt 17
items from docs/PROMPT_17_QA_MATRIX_AR.md, in matrix order, each with data/
account preparation, device/server preparation, an explicit seed-coverage
verdict (مغطى/جزئي/يدوي), and live status NOT_RUN. When the matrix file is
available its item ids are cross-checked so the documents cannot drift.

This is documentation dry-run only: it executes no scenario, touches no
device, server, or app, and can never turn an item PASS. Live execution of
all 31 items remains NOT_RUN until run on a device with a test OpenList
server per docs/PROMPT_17_QA_MATRIX_AR.md.

Usage: python3 tools/qa17/validate_p17_prep.py [path-to-P17_PREP_AR.md]
Exit code 0 = complete, 1 = problems found (each printed as FAIL: ...).
"""
import re
import sys
from pathlib import Path

EXPECTED_IDS = [
    16, 22, 23, 32, 33, 34, 40, 41, 48, 49, 50, 53, 54, 60, 61, 62,
    68, 69, 73, 74, 76, 80, 81, 86, 87, 95, 96, 115, 116, 122, 139,
]

COVERAGE_VALUES = ("مغطى", "جزئي", "يدوي")

# Prep rows: "| 16 | data prep | device prep | coverage | `NOT_RUN` |".
PREP_ROW = re.compile(
    r"^\|\s*(\d+)\s*\|([^|]+)\|([^|]+)\|\s*(مغطى|جزئي|يدوي)\s*\|"
    r"\s*`NOT_RUN`\s*\|",
    re.MULTILINE,
)
# Matrix rows for the original 31 items only (FGS rows do not match).
MATRIX_ROW = re.compile(
    r"^\|\s*(\d+)\s*\|.+?\|\s*`NOT_RUN`\s*\|", re.MULTILINE
)


def parse_prep(text):
    """Return [(item_id, data_prep, device_prep, coverage), ...] in order."""
    return [
        (int(item_id), data.strip(), device.strip(), coverage)
        for item_id, data, device, coverage in PREP_ROW.findall(text)
    ]


def parse_matrix_ids(text):
    """Return the NOT_RUN item ids declared by the QA matrix, in order."""
    return [int(item_id) for item_id in MATRIX_ROW.findall(text)]


def validate(text, matrix_text=None):
    """Return a list of problem strings; empty means the document is complete."""
    problems = []

    if "**الحالة الحية لكل بند: `NOT_RUN`.**" not in text:
        problems.append("missing global NOT_RUN banner at top of file")
    if "## قائمة التحضير العامة" not in text:
        problems.append("missing general preparation checklist section")
    if "البنود الـ31 جميعها تبقى `NOT_RUN`" not in text:
        problems.append("missing closing statement that all 31 items stay NOT_RUN")
    # An item must never claim a live result in this document.
    for claimed in ("| `PASS` |", "| `FAIL` |"):
        if claimed in text:
            problems.append(f"claims live status {claimed!r}; must stay NOT_RUN")

    rows = parse_prep(text)
    found_ids = [item_id for item_id, _, _, _ in rows]
    if found_ids != EXPECTED_IDS:
        problems.append(
            f"prep item ids must be exactly the 31 matrix ids {EXPECTED_IDS} "
            f"in order, found {found_ids}"
        )

    if matrix_text is not None:
        matrix_ids = parse_matrix_ids(matrix_text)
        if matrix_ids != EXPECTED_IDS:
            problems.append(
                "matrix NOT_RUN item ids do not match the expected 31 ids: "
                f"matrix has {matrix_ids}"
            )

    for item_id, data_prep, device_prep, coverage in rows:
        label = f"بند {item_id}"
        if len(data_prep) < 3:
            problems.append(f"{label}: data/account preparation is empty")
        if len(device_prep) < 1:
            problems.append(f"{label}: device/server preparation is empty")
        if coverage not in COVERAGE_VALUES:
            problems.append(f"{label}: unknown seed coverage {coverage!r}")
    return problems


def main(argv):
    here = Path(__file__).resolve().parent
    path = Path(argv[1]) if len(argv) > 1 else here / "P17_PREP_AR.md"
    if not path.is_file():
        print(f"FAIL: prep file not found: {path}")
        return 1
    text = path.read_text(encoding="utf-8")
    matrix_path = here.parent.parent / "docs" / "PROMPT_17_QA_MATRIX_AR.md"
    matrix_text = (matrix_path.read_text(encoding="utf-8")
                   if matrix_path.is_file() else None)
    if matrix_text is None:
        print(f"NOTE: matrix not found at {matrix_path}; "
              "id cross-check skipped")
    problems = validate(text, matrix_text)
    for item_id, _, _, coverage in parse_prep(text):
        own = [p for p in problems if p.startswith(f"بند {item_id}:")]
        print(f"بند {item_id}: {'INCOMPLETE' if own else 'prepared'} "
              f"(seed: {coverage}, live: NOT_RUN)")
    for problem in problems:
        print(f"FAIL: {problem}")
    if problems:
        print(f"RESULT: FAIL ({len(problems)} problem(s)); live execution NOT_RUN")
        return 1
    print(
        "RESULT: OK - all 31 Prompt 17 items have preparation entries; "
        "live execution remains NOT_RUN (dry-run only, nothing was executed)"
    )
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
