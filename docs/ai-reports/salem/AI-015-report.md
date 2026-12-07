# AI-015 — Duplicate Finder and Operations Center

**Owner:** Salem  
**Prompts:** 3–4 — Duplicate Finder / Operations Center  
**Branch:** `ai/salem/prompt-3-4-duplicate-operations`  
**Status:** IMPLEMENTED — CI pending; independent review pending; not merged

## Existing safety behavior reviewed

- `DuplicateCleanupPolicy` protects the newest copy when every URI in a duplicate group is selected.
- Selecting only a subset leaves the unselected copy untouched.
- `DuplicateCleanupPolicyTest` covers newest-copy protection, partial selection, and multiple groups.
- `OperationQueue` uses a single worker, persisted task records, cancellation checkpoints, retry-safety metadata, recovery resolver, and per-account associations.

## Changes

- Added a per-original-operation retry-in-flight guard. Repeated retry requests for the same failed/cancelled task can no longer enqueue concurrent duplicate attempts.
- The guard is released when the retry attempt terminates.
- The guard is also released when a queued retry is cancelled before it starts.
- Added tests for partial progress retained on failure, active cancellation signalling and stopping at the next checkpoint, and rejection of duplicate concurrent retries.
- Existing process-recreation recovery, account scoping, safe retry, queued cancellation, and duplicate last-copy policy tests remain in place.

## Validation coverage

- `OperationQueueTest`: existing completion/progress, safe retry, process-recreation recovery, account association, unknown account scope, and queued cancellation tests; plus three new tests.
- `DuplicateCleanupPolicyTest`: last-copy protection and subset/multi-group coverage.
- `DuplicateManagerTest`: hash confidence, weak name+size candidates, differing-size exclusion, review-only folder matches, and row deduplication.
- CI has not yet completed on the current branch head.
- No live cloud deletion, OpenList, Emulator, Instrumentation, or physical-device test was run. These remain deferred to final QA.

## Review points

- Confirm retry lock release on completion/failure/cancellation.
- Confirm cancellation does not lose persisted partial progress.
- Confirm last-copy protection remains enforced by the cleanup engine, not only UI selection.
- Confirm no unrelated MainActivity/File Manager changes are included.

## CI

Pending. Do not mark AI-015 accepted until Android Lint, Unit Tests, Debug APK, and independent review pass on the latest head.
