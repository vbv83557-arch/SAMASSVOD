#!/usr/bin/env python3
"""Validator for the Prompt 17 evidence runsheet (batch 9 task 90).

Preparation only: this checks the structure of an evidence-recording
template for the 31 Prompt 17 items. It executes nothing on a device or
server and can never turn an item PASS by itself. Its one hard rule is
that a PASS or FAIL verdict is rejected unless evidence is attached:
at least one screenshot or a log reference, plus executed_at,
app_version, and the full 40-hex main_sha the item ran on. Items left
NOT_RUN must carry no evidence claiming a live run.

Usage: python3 tools/qa17/validate_p17_evidence_runsheet.py [path]
Exit code 0 = valid, 1 = problems found (each printed as FAIL: ...).
"""
import json
import re
import sys
from pathlib import Path

EXPECTED_IDS = [
    16, 22, 23, 32, 33, 34, 40, 41, 48, 49, 50, 53, 54, 60, 61, 62,
    68, 69, 73, 74, 76, 80, 81, 86, 87, 95, 96, 115, 116, 122, 139,
]
VERDICTS = {"NOT_RUN", "PASS", "FAIL"}
SHA_RE = re.compile(r"^[0-9a-f]{40}$")
DEFAULT_PATH = Path(__file__).with_name("p17_evidence_runsheet.json")


def validate(doc):
    """Return a list of problem strings; empty means the sheet is valid."""
    problems = []
    if not isinstance(doc, dict):
        return ["runsheet root must be a JSON object"]
    items = doc.get("items")
    if not isinstance(items, list):
        return ["runsheet must contain an 'items' list"]
    ids = [item.get("id") for item in items if isinstance(item, dict)]
    if ids != EXPECTED_IDS:
        problems.append(
            f"item ids must be the 31 Prompt 17 ids in matrix order; got {ids}"
        )
    for item in items:
        if not isinstance(item, dict):
            problems.append("each item must be a JSON object")
            continue
        label = f"item {item.get('id')}"
        for field in ("title", "requirements", "steps_ref", "success_criterion"):
            if not item.get(field):
                problems.append(f"{label}: missing {field}")
        req = item.get("requirements") or {}
        for field in ("device", "server", "prep_data"):
            if not req.get(field):
                problems.append(f"{label}: requirements missing {field}")
        verdict = item.get("verdict")
        if verdict not in VERDICTS:
            problems.append(f"{label}: verdict must be one of {sorted(VERDICTS)}")
            continue
        ev = item.get("evidence") or {}
        screenshots = ev.get("screenshots") or []
        has_attachment = bool(screenshots) or bool(ev.get("log"))
        if verdict in ("PASS", "FAIL"):
            if not has_attachment:
                problems.append(
                    f"{label}: {verdict} without attached evidence "
                    "(screenshot or log) is rejected"
                )
            for field in ("executed_at", "app_version"):
                if not ev.get(field):
                    problems.append(f"{label}: {verdict} requires evidence.{field}")
            if not SHA_RE.match(str(ev.get("main_sha") or "")):
                problems.append(
                    f"{label}: {verdict} requires evidence.main_sha "
                    "as a full 40-hex SHA"
                )
        elif has_attachment or ev.get("executed_at"):
            problems.append(
                f"{label}: NOT_RUN must not carry live-run evidence; "
                "record a verdict with its evidence instead"
            )
    return problems


def main(argv):
    path = Path(argv[1]) if len(argv) > 1 else DEFAULT_PATH
    try:
        doc = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        print(f"FAIL: cannot read runsheet {path}: {exc}")
        return 1
    problems = validate(doc)
    for problem in problems:
        print(f"FAIL: {problem}")
    if problems:
        return 1
    verdicts = [item["verdict"] for item in doc["items"]]
    print(
        f"OK: {len(verdicts)} items, "
        f"NOT_RUN={verdicts.count('NOT_RUN')} "
        f"PASS={verdicts.count('PASS')} FAIL={verdicts.count('FAIL')}"
    )
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
