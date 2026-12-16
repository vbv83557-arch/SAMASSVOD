#!/usr/bin/env python3
"""Validate the P17 device/server preparation checklist (documentation only).

Preparation only: every Prompt 17 item stays NOT_RUN. Any live verdict
(PASS/FAIL), missing item, unknown item, duplicate entry id, or entry
without a verification method is rejected. Standard library only.
"""
import json, sys
from pathlib import Path

EXPECTED_ITEMS = [16,22,23,32,33,34,40,41,48,49,50,53,54,60,61,62,68,69,
                  73,74,76,80,81,86,87,95,96,115,116,122,139]
REQUIRED_SECTIONS = ["device","server","seed","prep","preflight"]
FORBIDDEN = ("PASS","FAIL")

def validate(doc):
    errors = []
    if doc.get("live_status") != "NOT_RUN":
        errors.append("live_status must be NOT_RUN")
    if doc.get("items") != EXPECTED_ITEMS:
        errors.append("items must be exactly the 31 Prompt 17 items")
    sections = doc.get("sections") or []
    if [s.get("id") for s in sections] != REQUIRED_SECTIONS:
        errors.append(f"sections must be {REQUIRED_SECTIONS} in order")
    seen_ids, covered = set(), set()
    for section in sections:
        entries = section.get("entries") or []
        if not entries:
            errors.append(f"section {section.get('id')} has no entries")
        for entry in entries:
            eid = entry.get("id")
            if not eid or eid in seen_ids:
                errors.append(f"duplicate or missing entry id: {eid!r}")
            seen_ids.add(eid)
            if entry.get("status") != "NOT_RUN":
                errors.append(f"{eid}: status must be NOT_RUN")
            if not (entry.get("requirement") or "").strip():
                errors.append(f"{eid}: requirement is empty")
            if not (entry.get("verify") or "").strip():
                errors.append(f"{eid}: verify method is empty")
            items = entry.get("items") or []
            if not items:
                errors.append(f"{eid}: no Prompt 17 items referenced")
            for item in items:
                if item not in EXPECTED_ITEMS:
                    errors.append(f"{eid}: unknown Prompt 17 item {item}")
                covered.add(item)
    missing = [i for i in EXPECTED_ITEMS if i not in covered]
    if missing:
        errors.append(f"items not covered by any entry: {missing}")
    blob = json.dumps(doc, ensure_ascii=False)
    for word in FORBIDDEN:
        # PRE-2 legitimately names PASS/FAIL as forbidden; only reject a
        # verdict-shaped status value, handled above. Reject standalone
        # verdict claims elsewhere:
        if f'"status": "{word}"' in blob or f'"live_status": "{word}"' in blob:
            errors.append(f"live verdict {word} is not allowed in preparation")
    return errors

def main(argv):
    path = Path(argv[1]) if len(argv) > 1 else Path(__file__).with_name(
        "p17_device_server_checklist.json")
    doc = json.loads(path.read_text(encoding="utf-8"))
    errors = validate(doc)
    if errors:
        for error in errors:
            print(f"INVALID: {error}")
        return 1
    count = sum(len(s["entries"]) for s in doc["sections"])
    print(f"OK: {count} preparation entries cover all 31 items; live NOT_RUN")
    return 0

if __name__ == "__main__":
    raise SystemExit(main(sys.argv))
