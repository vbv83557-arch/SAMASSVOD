#!/usr/bin/env python3
"""Dry-run validator for P17 backup/session preparation fixtures (batch 9).

Statically checks tools/qa17/p17_backup_session_fixtures.json and its Arabic
companion P17_BACKUP_SESSION_FIXTURES_AR.md: explicit fake preparation data
for Prompt 17 items 34 (expired session/permissions), 61/74 (staged
incremental backup chains), 62 (interrupted backup/restore preparation) and
76 (intentionally corrupt chain cases), following the field names of
docs/INCREMENTAL_BACKUP_FORMAT.md (backupId, baseBackupId, delta.localUpserts,
delta.localDeletes, delta.remoteUpserts, delta.remoteDeletes, metadata,
recordCounts, sha256, samavod-incremental-baseline.json).

This is preparation dry-run only: it executes no scenario, touches no
device, server, or app, and rejects any claim of a live PASS/FAIL. Every
item stays NOT_RUN until executed on a device with a test OpenList server
per docs/PROMPT_17_QA_MATRIX_AR.md and tools/qa17/PROMPT17_SCENARIOS_AR.md.

Usage: python3 tools/qa17/validate_p17_backup_session_fixtures.py
Exit code 0 = fixtures complete and honestly labelled, 1 = problems found
(each printed as FAIL: ...).
"""
import hashlib
import json
import re
import sys
from pathlib import Path

EXPECTED_ITEMS = [34, 61, 74, 62, 76]  # task order; set-checked below
EXPECTED_ITEM_SET = {34, 61, 62, 74, 76}
BASELINE_FILE_NAME = "samavod-incremental-baseline.json"
DELTA_FIELDS = ("localUpserts", "localDeletes", "remoteUpserts", "remoteDeletes")
ALLOWED_REJECTION_REASONS = {
    "missing_base",
    "bad_checksum",
    "unparseable_manifest",
    "bad_record_count",
    "repeated_delta",
}
SECRET_KEY_RE = re.compile(r"(?i)(password|secret|api[_-]?key|cookie)")
FAKE_TOKEN_RE = re.compile(r"^FAKE-[A-Z-]+DO-NOT-USE-\d+$")


def canonical_sha256(delta_point):
    """SHA-256 of the canonical JSON of the sealed fields (prep definition)."""
    payload = {
        key: delta_point[key]
        for key in ("backupId", "baseBackupId", "delta", "metadata", "recordCounts")
    }
    raw = json.dumps(
        payload, sort_keys=True, ensure_ascii=False, separators=(",", ":")
    ).encode("utf-8")
    return hashlib.sha256(raw).hexdigest()


def actual_record_counts(delta):
    return {
        "localUpserts": len(delta["localUpserts"]),
        "localDeletes": len(delta["localDeletes"]),
        "remoteUpserts": sum(len(v) for v in delta["remoteUpserts"].values()),
        "remoteDeletes": len(delta["remoteDeletes"]),
    }


def _walk(obj):
    if isinstance(obj, dict):
        yield obj
        for value in obj.values():
            yield from _walk(value)
    elif isinstance(obj, list):
        for value in obj:
            yield from _walk(value)


def _check_delta_shape(point, label, problems):
    for field in ("backupId", "baseBackupId", "delta", "metadata",
                  "recordCounts", "sha256"):
        if field not in point:
            problems.append(f"{label}: delta point missing field {field!r}")
            return False
    for field in DELTA_FIELDS:
        if field not in point["delta"]:
            problems.append(f"{label}: delta missing field {field!r}")
            return False
    return True


def validate(data, doc_text):
    """Return a list of problem strings; empty means fixtures are complete."""
    problems = []

    # --- global honesty labels -------------------------------------------
    if data.get("fixtureOnly") is not True:
        problems.append("fixtures: fixtureOnly must be true")
    if data.get("liveStatus") != "NOT_RUN":
        problems.append("fixtures: liveStatus must be NOT_RUN")
    if data.get("baselineFileName") != BASELINE_FILE_NAME:
        problems.append(f"fixtures: baselineFileName must be {BASELINE_FILE_NAME!r}")
    if "NOT_RUN" not in str(data.get("warningAr", "")):
        problems.append("fixtures: warningAr must state items stay NOT_RUN")

    # No live verdict anywhere, and every labelled status stays NOT_RUN.
    for node in _walk(data):
        for key, value in node.items():
            if key in ("liveStatus", "status") and isinstance(value, str) \
                    and value in ("PASS", "FAIL"):
                problems.append(f"fixtures: claims live status {value!r}; "
                                "must stay NOT_RUN")
            if key == "liveStatus" and value != "NOT_RUN":
                problems.append(f"fixtures: liveStatus {value!r} is not NOT_RUN")
            if SECRET_KEY_RE.search(key):
                problems.append(f"fixtures: secret-like key {key!r} must not "
                                "appear in preparation data")

    # --- item coverage ----------------------------------------------------
    items = data.get("items", [])
    item_ids = [entry.get("item") for entry in items]
    if set(item_ids) != EXPECTED_ITEM_SET or len(item_ids) != 5:
        problems.append(
            f"fixtures: items must be exactly {sorted(EXPECTED_ITEM_SET)}, "
            f"found {item_ids}"
        )
    all_fixture_ids = set()
    for section in ("backupChains", "corruptCases", "interruptedCases",
                    "sessionCases"):
        for case in data.get(section, []):
            all_fixture_ids.add(case.get("fixtureId"))
    for entry in items:
        if entry.get("liveStatus") != "NOT_RUN":
            problems.append(f"بند {entry.get('item')}: liveStatus must be NOT_RUN")
        for fixture_id in entry.get("fixtureIds", []):
            if fixture_id not in all_fixture_ids:
                problems.append(
                    f"بند {entry.get('item')}: unknown fixtureId {fixture_id!r}"
                )
        if not entry.get("fixtureIds"):
            problems.append(f"بند {entry.get('item')}: no fixtureIds listed")

    # --- valid staged chain (61, 74) --------------------------------------
    chains = {c.get("fixtureId"): c for c in data.get("backupChains", [])}
    chain = chains.get("chain-valid-prep")
    chain_point_ids = []
    if chain is None:
        problems.append("fixtures: missing chain-valid-prep backup chain")
    else:
        full = chain.get("full", {})
        if full.get("baselineFileName") != BASELINE_FILE_NAME:
            problems.append("chain-valid-prep: full point must name "
                            f"{BASELINE_FILE_NAME!r}")
        if full.get("fixtureOnly") is not True:
            problems.append("chain-valid-prep: full point must be fixtureOnly")
        deltas = chain.get("deltas", [])
        if len(deltas) < 3:
            problems.append("chain-valid-prep: need Full + at least 3 staged "
                            "deltas for items 61/74")
        expected_base = full.get("backupId")
        chain_point_ids.append(expected_base)
        seen_ops = set()
        for point in deltas:
            label = f"chain-valid-prep/{point.get('backupId')}"
            if not _check_delta_shape(point, label, problems):
                continue
            if point["baseBackupId"] != expected_base:
                problems.append(
                    f"{label}: baseBackupId {point['baseBackupId']!r} does "
                    f"not continue the chain from {expected_base!r}"
                )
            if point["recordCounts"] != actual_record_counts(point["delta"]):
                problems.append(f"{label}: recordCounts do not match delta")
            if point["sha256"] != canonical_sha256(point):
                problems.append(f"{label}: sha256 does not match canonical "
                                "seal of the delta point")
            for field in DELTA_FIELDS:
                if point["delta"][field]:
                    seen_ops.add(field)
            expected_base = point["backupId"]
            chain_point_ids.append(expected_base)
        for field in DELTA_FIELDS:
            if field not in seen_ops:
                problems.append(f"chain-valid-prep: no staged {field} "
                                "exercised across the chain (items 61/74)")
        if len(chain.get("expectedStateAfterEachPointAr", [])) != len(deltas) + 1:
            problems.append("chain-valid-prep: expected state must be "
                            "documented after Full and after each delta")

    # --- intentionally corrupt cases (76) ---------------------------------
    corrupt = {c.get("fixtureId"): c for c in data.get("corruptCases", [])}
    for fixture_id in ("corrupt-missing-link", "corrupt-checksum-mismatch",
                       "corrupt-truncated-manifest",
                       "corrupt-record-count-mismatch",
                       "corrupt-repeated-delta"):
        if fixture_id not in corrupt:
            problems.append(f"fixtures: missing corrupt case {fixture_id!r}")
    for fixture_id, case in corrupt.items():
        label = str(fixture_id)
        if case.get("item") != 76 or case.get("liveStatus") != "NOT_RUN":
            problems.append(f"{label}: must belong to item 76 and stay NOT_RUN")
        if case.get("intentionalCorruption") is not True:
            problems.append(f"{label}: intentionalCorruption must be true")
        if case.get("expectedRejectionReason") not in ALLOWED_REJECTION_REASONS:
            problems.append(f"{label}: unknown expectedRejectionReason "
                            f"{case.get('expectedRejectionReason')!r}")
        kind = case.get("corruptionKind")
        if kind == "missing_link":
            point = case.get("delta", {})
            if _check_delta_shape(point, label, problems):
                if point["baseBackupId"] in chain_point_ids:
                    problems.append(f"{label}: baseBackupId exists in the "
                                    "valid chain; corruption is absent")
                if point["sha256"] != canonical_sha256(point):
                    problems.append(f"{label}: seal must stay valid so the "
                                    "missing link is the only defect")
        elif kind == "checksum_mismatch":
            point = case.get("delta", {})
            if _check_delta_shape(point, label, problems):
                if point["sha256"] == canonical_sha256(point):
                    problems.append(f"{label}: sha256 actually matches; "
                                    "corruption is absent")
        elif kind == "truncated_manifest":
            raw = case.get("truncatedManifestRaw", "")
            try:
                json.loads(raw)
            except (json.JSONDecodeError, TypeError):
                pass
            else:
                problems.append(f"{label}: manifest parses as JSON; "
                                "truncation is absent")
        elif kind == "record_count_mismatch":
            point = case.get("delta", {})
            if _check_delta_shape(point, label, problems):
                if point["recordCounts"] == actual_record_counts(point["delta"]):
                    problems.append(f"{label}: recordCounts actually match; "
                                    "corruption is absent")
                if point["sha256"] != canonical_sha256(point):
                    problems.append(f"{label}: seal must stay valid so the "
                                    "count mismatch is the only defect")
        elif kind == "repeated_delta":
            if case.get("repeatedBackupId") not in chain_point_ids[1:]:
                problems.append(f"{label}: repeatedBackupId must name a "
                                "delta already in the valid chain")
        else:
            problems.append(f"{label}: unknown corruptionKind {kind!r}")

    # --- interrupted backup/restore preparation (62) ----------------------
    interrupted = {c.get("fixtureId"): c
                   for c in data.get("interruptedCases", [])}
    for fixture_id in ("interrupted-backup-prep", "interrupted-restore-prep"):
        case = interrupted.get(fixture_id)
        if case is None:
            problems.append(f"fixtures: missing interrupted case {fixture_id!r}")
            continue
        if case.get("item") != 62 or case.get("liveStatus") != "NOT_RUN":
            problems.append(f"{fixture_id}: must belong to item 62 and stay "
                            "NOT_RUN")
        if case.get("priorGoodChainFixtureId") not in chains:
            problems.append(f"{fixture_id}: priorGoodChainFixtureId must "
                            "reference the valid preparation chain")
        if not case.get("simulatedInterruptionPointAr"):
            problems.append(f"{fixture_id}: interruption point not documented")
        if "لا نتيجة" not in str(case.get("expectedLiveBehaviorAr", "")):
            problems.append(f"{fixture_id}: expected behaviour must be "
                            "labelled an expectation, not a result")

    # --- expired session / permissions / weak network (34) ----------------
    session = {c.get("fixtureId"): c for c in data.get("sessionCases", [])}
    for fixture_id in ("session-expired-token", "session-revoked",
                       "session-insufficient-permission",
                       "session-weak-network"):
        if fixture_id not in session:
            problems.append(f"fixtures: missing session case {fixture_id!r}")
    for fixture_id, case in session.items():
        label = str(fixture_id)
        if case.get("item") != 34 or case.get("liveStatus") != "NOT_RUN":
            problems.append(f"{label}: must belong to item 34 and stay NOT_RUN")
        token = case.get("token")
        if token is not None and not FAKE_TOKEN_RE.match(str(token)):
            problems.append(f"{label}: token must be an explicit "
                            "FAKE-...-DO-NOT-USE value, never a real secret")
        sample = case.get("sampleHttpResponse")
        if sample is not None:
            if sample.get("sampleNotCaptured") is not True:
                problems.append(f"{label}: sample response must be labelled "
                                "sampleNotCaptured (not captured live)")
            if sample.get("status") not in (401, 403):
                problems.append(f"{label}: sample status must be 401 or 403")
    expired = session.get("session-expired-token", {})
    if not str(expired.get("expiresAt", "")).startswith("2000-"):
        problems.append("session-expired-token: expiresAt must be an "
                        "obviously past fake date (year 2000)")

    # --- companion document ------------------------------------------------
    if "**الحالة الحية لكل بند: `NOT_RUN`.**" not in doc_text:
        problems.append("doc: missing global NOT_RUN banner at top of file")
    for item in sorted(EXPECTED_ITEM_SET):
        if f"## بند {item} " not in doc_text and f"## بند {item} —" not in doc_text:
            problems.append(f"doc: missing section for item {item}")
    for fixture_id in sorted(fid for fid in all_fixture_ids if fid):
        if fixture_id not in doc_text:
            problems.append(f"doc: fixture {fixture_id!r} not documented")
    for claimed in ("**الحالة: `PASS`**", "**الحالة: `FAIL`**",
                    "| `PASS` |", "| `FAIL` |"):
        if claimed in doc_text:
            problems.append(f"doc: claims live status {claimed!r}; "
                            "must stay NOT_RUN")
    if "لا تدّعي" not in doc_text and "لا يدّعي" not in doc_text:
        problems.append("doc: must state the fixtures claim no live execution")

    return problems


def main(argv):
    here = Path(__file__).resolve().parent
    fixtures_path = here / "p17_backup_session_fixtures.json"
    doc_path = here / "P17_BACKUP_SESSION_FIXTURES_AR.md"
    for path in (fixtures_path, doc_path):
        if not path.is_file():
            print(f"FAIL: file not found: {path}")
            return 1
    try:
        data = json.loads(fixtures_path.read_text(encoding="utf-8"))
    except json.JSONDecodeError as exc:
        print(f"FAIL: fixtures JSON does not parse: {exc}")
        return 1
    doc_text = doc_path.read_text(encoding="utf-8")
    problems = validate(data, doc_text)
    for entry in data.get("items", []):
        print(f"بند {entry.get('item')}: fixtures prepared "
              f"({len(entry.get('fixtureIds', []))} case(s)), live: NOT_RUN")
    for problem in problems:
        print(f"FAIL: {problem}")
    if problems:
        print(f"RESULT: FAIL ({len(problems)} problem(s)); "
              "live execution NOT_RUN")
        return 1
    print("RESULT: OK - P17 backup/session preparation fixtures complete "
          "for items 34/61/62/74/76; live execution remains NOT_RUN "
          "(dry-run only, nothing was executed)")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
