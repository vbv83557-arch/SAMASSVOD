# SAMAVOD Incremental Backup v16 — Chain Contract

## تصحيح حالي — 2026-12-15
- سلامة النسخ بـSHA-256 وعدّ سجلات، **لا تشفير محتوى**. دورة Full→Incremental→Restore الحية على جهاز ما زالت `NOT_RUN` في Prompt 17 (بنود 61/62/73/74/76).
---


## Establish a baseline

A Full Backup must be exported and successfully saved (or fully restored). SAMAVOD keeps a verified copy in app-private storage as `samavod-incremental-baseline.json`. No baseline means incremental export is refused.

## Delta payload

- `backupId`: unique chain point for this delta.
- `baseBackupId`: exact Full/previous delta point required to apply it.
- `delta.localUpserts`: added or modified local index rows keyed by URI.
- `delta.localDeletes`: local URI tombstones.
- `delta.remoteUpserts`: added/modified OpenList rows grouped by account and keyed by path.
- `delta.remoteDeletes`: account/path tombstones.
- `metadata`: current non-secret accounts metadata, favorites, recents, saved commands/rules/workflows, scan runs, fingerprints, activity and whitelisted settings.
- `recordCounts` and `sha256`: integrity manifest.

## Chain rules

1. Restore the matching Full Backup first.
2. Apply deltas in sequence; each Base Backup ID must match the current chain point.
3. The receiver's saved base state is compared against the current indexed inventory and metadata before applying a delta.
4. Incremental restore is all-groups only. Selective restore is supported for Full Backup.
5. On successful save/apply, SAMAVOD advances its private baseline to the new chain point.
6. A repeated delta, missing base, divergent state, bad checksum or bad record count is rejected.
7. App-private baseline is a convenience/cache for chain validation; keep external Full + Incremental files as the durable backup set.

## Important scope

These semantics are implemented in source but have not yet undergone Android-runtime round-trip and fault-injection tests in this ZIP delivery. Treat the feature as `IMPLEMENTED_UNVERIFIED` until those tests pass.
