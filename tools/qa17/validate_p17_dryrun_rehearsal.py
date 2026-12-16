#!/usr/bin/env python3
"""One dry-run rehearsal linking all Prompt 17 preparation artifacts.

Preparation only: this rehearses the *linkage* between the prep matrix
(#302 P17_PREP_AR.md), the seed generator gaps (#303 generate_seed.py
--library-count / seasons-episodes), the backup/session fixtures
(#304 p17_backup_session_fixtures.json) and the evidence runsheet
(#305 p17_evidence_runsheet.json) in a single pass, verifying that every
one of the 31 Prompt 17 items has both its preparation data and its
evidence template, and that no item carries a live verdict.

It executes no scenario and touches no device, server, or app. Any PASS
or FAIL verdict, any filled live evidence, or any missing prep source is
rejected: every item stays NOT_RUN until a documented live run on a test
device with a test OpenList server. Until #302-#305 are merged, running
this against main correctly reports the missing sources instead of
pretending the rehearsal passed.

Usage: python3 tools/qa17/validate_p17_dryrun_rehearsal.py [tools/qa17-dir]
Exit code 0 = rehearsal linkage complete (all NOT_RUN), 1 = problems.
"""
import json
import re
import sys
from pathlib import Path

EXPECTED_IDS = [
    16, 22, 23, 32, 33, 34, 40, 41, 48, 49, 50, 53, 54, 60, 61, 62,
    68, 69, 73, 74, 76, 80, 81, 86, 87, 95, 96, 115, 116, 122, 139,
]

# Items whose preparation data lives in the #304 fixtures file.
FIXTURE_ITEMS = {34, 61, 62, 74, 76}
# Items whose preparation data needs the #303 seed-generator gaps
# (large library for 41/69, seasons/episodes tree for 81).
SEED_GAP_ITEMS = {41, 69, 81}

COVERAGE_VALUES = ("مغطى", "جزئي", "يدوي")
PREP_ROW = re.compile(
    r"^\|\s*(\d+)\s*\|([^|]+)\|([^|]+)\|\s*(مغطى|جزئي|يدوي)\s*\|"
    r"\s*`NOT_RUN`\s*\|",
    re.MULTILINE,
)

SOURCES = {
    "prep matrix (#302)": "P17_PREP_AR.md",
    "seed generator (#303)": "generate_seed.py",
    "backup/session fixtures (#304)": "p17_backup_session_fixtures.json",
    "evidence runsheet (#305)": "p17_evidence_runsheet.json",
}


def _load_json(path, label, problems):
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except (OSError, ValueError) as exc:
        problems.append(f"{label}: cannot parse {path.name}: {exc}")
        return None


def _check_prep_matrix(text, problems):
    if "**الحالة الحية لكل بند: `NOT_RUN`.**" not in text:
        problems.append("prep matrix (#302): missing global NOT_RUN banner")
    rows = PREP_ROW.findall(text)
    found = [int(item_id) for item_id, _, _, _ in rows]
    if found != EXPECTED_IDS:
        problems.append(
            f"prep matrix (#302): item ids {found} != the 31 ids {EXPECTED_IDS}"
        )
    for item_id, data_prep, device_prep, coverage in rows:
        if not data_prep.strip() or not device_prep.strip():
            problems.append(f"item {item_id}: prep matrix row has empty prep cell")
        if coverage not in COVERAGE_VALUES:
            problems.append(f"item {item_id}: unknown seed coverage {coverage!r}")
    # No live verdict may hide anywhere in the preparation document.
    for claimed in re.findall(r"`(PASS|FAIL)`", text):
        problems.append(
            f"prep matrix (#302): claims live status {claimed!r}; must stay NOT_RUN"
        )


def _check_seed_generator(text, problems):
    # The #303 gaps must actually be present, not just referenced.
    if "--library-count" not in text:
        problems.append(
            "seed generator (#303): no --library-count; large-library prep "
            "for items 41/69 is missing"
        )
    if "series_specs" not in text:
        problems.append(
            "seed generator (#303): no series_specs; seasons/episodes prep "
            "for item 81 is missing"
        )


def _check_fixtures(doc, problems):
    if not isinstance(doc, dict):
        problems.append("fixtures (#304): top level must be an object")
        return
    if doc.get("liveStatus") != "NOT_RUN":
        problems.append("fixtures (#304): liveStatus must be NOT_RUN")
    if doc.get("fixtureOnly") is not True:
        problems.append("fixtures (#304): fixtureOnly must be true")
    items = doc.get("items")
    if not isinstance(items, list):
        problems.append("fixtures (#304): items must be a list")
        return
    by_id = {}
    for entry in items:
        if isinstance(entry, dict) and isinstance(entry.get("item"), int):
            by_id[entry["item"]] = entry
    for item_id in sorted(FIXTURE_ITEMS):
        entry = by_id.get(item_id)
        if entry is None:
            problems.append(f"item {item_id}: missing from fixtures (#304)")
            continue
        if entry.get("liveStatus") != "NOT_RUN":
            problems.append(f"item {item_id}: fixture liveStatus must be NOT_RUN")
        if not entry.get("fixtureIds"):
            problems.append(f"item {item_id}: fixtureIds must be non-empty")


def _check_runsheet(doc, problems):
    if not isinstance(doc, dict):
        problems.append("runsheet (#305): top level must be an object")
        return
    if doc.get("live_status") != "NOT_RUN":
        problems.append("runsheet (#305): live_status must be NOT_RUN")
    items = doc.get("items")
    if not isinstance(items, list):
        problems.append("runsheet (#305): items must be a list")
        return
    found = [entry.get("id") for entry in items if isinstance(entry, dict)]
    if found != EXPECTED_IDS:
        problems.append(
            f"runsheet (#305): item ids {found} != the 31 ids {EXPECTED_IDS}"
        )
    for entry in items:
        if not isinstance(entry, dict):
            problems.append("runsheet (#305): every item must be an object")
            continue
        item_id = entry.get("id")
        label = f"item {item_id}"
        verdict = entry.get("verdict")
        if verdict != "NOT_RUN":
            problems.append(
                f"{label}: verdict {verdict!r} is a live verdict; "
                "the rehearsal only accepts NOT_RUN"
            )
        evidence = entry.get("evidence") or {}
        if evidence.get("screenshots") or evidence.get("log") or evidence.get(
            "executed_at"
        ):
            problems.append(
                f"{label}: NOT_RUN template carries live-run evidence; "
                "evidence belongs to a documented live run, not the rehearsal"
            )
        for field in ("title", "steps_ref", "success_criterion"):
            if not str(entry.get(field) or "").strip():
                problems.append(f"{label}: runsheet field {field} is empty")
        prep_data = (entry.get("requirements") or {}).get("prep_data") or []
        if not prep_data:
            problems.append(f"{label}: no prep_data linked in runsheet (#305)")
            continue
        joined = " ".join(str(ref) for ref in prep_data)
        if "#302" not in joined:
            problems.append(f"{label}: prep_data does not link the #302 prep matrix")
        if item_id in FIXTURE_ITEMS and "#304" not in joined:
            problems.append(f"{label}: prep_data does not link its #304 fixtures")
        if item_id in SEED_GAP_ITEMS and "#303" not in joined:
            problems.append(f"{label}: prep_data does not link its #303 seed gap")


def validate(root):
    """Return a list of linkage problems for the qa17 directory at root."""
    root = Path(root)
    problems = []
    texts = {}
    for label, name in SOURCES.items():
        path = root / name
        if not path.is_file():
            problems.append(
                f"missing prep source {label}: {name} not found under {root} "
                "(not merged yet, or wrong directory)"
            )
        else:
            texts[name] = path
    if "P17_PREP_AR.md" in texts:
        _check_prep_matrix(
            texts["P17_PREP_AR.md"].read_text(encoding="utf-8"), problems
        )
    if "generate_seed.py" in texts:
        _check_seed_generator(
            texts["generate_seed.py"].read_text(encoding="utf-8"), problems
        )
    if "p17_backup_session_fixtures.json" in texts:
        doc = _load_json(
            texts["p17_backup_session_fixtures.json"], "fixtures (#304)", problems
        )
        if doc is not None:
            _check_fixtures(doc, problems)
    if "p17_evidence_runsheet.json" in texts:
        doc = _load_json(
            texts["p17_evidence_runsheet.json"], "runsheet (#305)", problems
        )
        if doc is not None:
            _check_runsheet(doc, problems)
    return problems


def main(argv):
    root = Path(argv[1]) if len(argv) > 1 else Path(__file__).resolve().parent
    problems = validate(root)
    if problems:
        for problem in problems:
            print(f"FAIL: {problem}")
        print(
            f"p17 dry-run rehearsal: {len(problems)} problem(s); "
            "all 31 items remain NOT_RUN"
        )
        return 1
    print(
        "OK: p17 dry-run rehearsal linkage complete for all 31 items "
        "(#302 prep + #303 seed gaps + #304 fixtures + #305 evidence "
        "templates); every item NOT_RUN, no live verdict"
    )
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
