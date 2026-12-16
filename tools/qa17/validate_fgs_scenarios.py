#!/usr/bin/env python3
"""Dry-run completeness validator for the QA17 FGS scenarios (batch 6 task 10).

Statically checks that tools/qa17/FGS_SCENARIOS_AR.md still contains all six
scenarios FGS-1..FGS-6, in order, each with its required sections and its
live status explicitly NOT_RUN, plus the shared rules and the result
template.

This is a documentation dry-run only: it executes no scenario, touches no
device, server, or app, and can never turn a scenario PASS. Live execution
of FGS-1..FGS-6 remains NOT_RUN until run on a device per
docs/PROMPT_17_QA_MATRIX_AR.md.

Usage: python3 tools/qa17/validate_fgs_scenarios.py [path-to-FGS_SCENARIOS_AR.md]
Exit code 0 = complete, 1 = problems found (each printed as FAIL: ...).
"""
import re
import sys
from pathlib import Path

EXPECTED_IDS = [f"FGS-{n}" for n in range(1, 7)]

# Required per-scenario markers. "خطوات" and "النتيجة المتوقعة" may carry a
# suffix (e.g. "خطوات 3-أ (من الإشعارة)", "النتيجة المتوقعة (لكل مسار)"),
# so headings are matched by prefix.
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
    "**سلوك الكود المرجعي (نصي):**",
]

SCENARIO_HEADING = re.compile(r"^## (FGS-\d+)\b.*$", re.MULTILINE)
NUMBERED_STEP = re.compile(r"^\d+\.\s+\S", re.MULTILINE)


def split_scenarios(text):
    """Return (preamble, [(scenario_id, body), ...]) split on ## FGS-n."""
    matches = list(SCENARIO_HEADING.finditer(text))
    preamble = text[: matches[0].start()] if matches else text
    scenarios = []
    for i, match in enumerate(matches):
        end = matches[i + 1].start() if i + 1 < len(matches) else len(text)
        # The result template after the last scenario is not part of it.
        body = text[match.end():end]
        template_at = body.find("\n## نموذج تسجيل نتيجة")
        if template_at != -1:
            body = body[:template_at]
        scenarios.append((match.group(1), body))
    return preamble, scenarios


def validate(text):
    """Return a list of problem strings; empty means the document is complete."""
    problems = []

    if "الحالة الحية لكل سيناريو في هذا الملف: `NOT_RUN`" not in text:
        problems.append("missing global NOT_RUN banner at top of file")
    if "## قواعد مشتركة (تنطبق على FGS-1..FGS-6)" not in text:
        problems.append("missing shared-rules section (قواعد مشتركة)")
    if "## نموذج تسجيل نتيجة" not in text:
        problems.append("missing result-recording template (نموذج تسجيل نتيجة)")
    if "تبقى FGS-1..FGS-6 جميعها" not in text or "`NOT_RUN`" not in text:
        problems.append("missing closing statement that FGS-1..FGS-6 stay NOT_RUN")

    _, scenarios = split_scenarios(text)
    found_ids = [sid for sid, _ in scenarios]
    if found_ids != EXPECTED_IDS:
        problems.append(
            f"scenario ids must be exactly {EXPECTED_IDS} in order, found {found_ids}"
        )

    for sid, body in scenarios:
        for marker in REQUIRED_BODY_MARKERS:
            if marker not in body:
                problems.append(f"{sid}: missing required marker {marker!r}")
        # A scenario must never claim a live result in this document.
        for claimed in ("**الحالة: `PASS`**", "**الحالة: `FAIL`**"):
            if claimed in body:
                problems.append(f"{sid}: claims live status {claimed!r}; must stay NOT_RUN")
        headings = re.findall(r"^### (.+)$", body, re.MULTILINE)
        for prefix in REQUIRED_HEADING_PREFIXES:
            if not any(h.startswith(prefix) for h in headings):
                problems.append(f"{sid}: missing section heading '### {prefix}...'")
        if not NUMBERED_STEP.search(body):
            problems.append(f"{sid}: no numbered execution steps found")
    return problems


def main(argv):
    path = Path(argv[1]) if len(argv) > 1 else Path(__file__).with_name(
        "FGS_SCENARIOS_AR.md"
    )
    if not path.is_file():
        print(f"FAIL: scenarios file not found: {path}")
        return 1
    text = path.read_text(encoding="utf-8")
    problems = validate(text)
    _, scenarios = split_scenarios(text)
    for sid, _ in scenarios:
        own = [p for p in problems if p.startswith(f"{sid}:")]
        print(f"{sid}: {'INCOMPLETE' if own else 'complete'} (live: NOT_RUN)")
    for problem in problems:
        print(f"FAIL: {problem}")
    if problems:
        print(f"RESULT: FAIL ({len(problems)} problem(s)); live execution NOT_RUN")
        return 1
    print(
        "RESULT: OK - all 6 FGS scenarios structurally complete; "
        "live execution remains NOT_RUN (dry-run only, nothing was executed)"
    )
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
