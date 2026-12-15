# AI-015 — مكتشف التكرارات ومركز العمليات (AI-015 — Duplicate Finder and Operations Center)

**Owner:** Salem  
**Prompts:** 3–4 — Duplicate Finder / Operations Center  
**Branch:** `ai/salem/prompt-3-4-duplicate-operations`  
**Status:** REVIEW FINDINGS ADDRESSED — latest-head CI SUCCESS; Ali re-review pending; not merged

## سلوك السلامة الحالي الذي تمت مراجعته (Existing safety behavior reviewed)

- `DuplicateCleanupPolicy` protects the newest copy when every URI in a duplicate group is selected.
- Selecting only a subset leaves the unselected copy untouched.
- `DuplicateCleanupPolicyTest` covers newest-copy protection, partial selection, and multiple groups.
- `OperationQueue` uses a single worker, persisted task records, cancellation checkpoints, retry-safety metadata, recovery resolver, and per-account associations.

## التغييرات (Changes)

- Added a per-original-operation retry-in-flight guard. Repeated retry requests for the same failed/cancelled task can no longer enqueue concurrent duplicate attempts.
- The guard is released when the retry attempt terminates.
- A successful retry atomically marks the retry task `Completed` and its original failed/cancelled task `Retried` in one SQLite transaction. The original partial-progress count is preserved; `canRetry()` rejects all statuses except Failed/Cancelled, including after process recreation.
- On successful resolution, the original task's in-memory retry work and retry-safety marker are also released.
- `canRetry()` now checks terminal retryable status first and safely returns false if the recovery resolver throws, instead of allowing an availability check to crash the Operations UI.
- The guard is also released when a queued retry is cancelled before it starts.
- Replaced direct `executor.submit` registration with a `FutureTask` registered before execution, so cancellation can reliably distinguish queued work from already-running work and avoid the Waiting/Running race.
- Added tests for partial progress retained on failure, active cancellation signalling and stopping at the next checkpoint, rejection of duplicate concurrent retries, successful retry resolution persisting across queue recreation, and recovery-resolver exceptions releasing the retry guard or crashing the Retry availability check.
- Existing process-recreation recovery, account scoping, safe retry, queued cancellation, and duplicate last-copy policy tests remain in place.

## تغطية التحقق (Validation coverage)

- `OperationQueueTest`: existing completion/progress, safe retry, process-recreation recovery, account association, unknown account scope, and queued cancellation tests; plus three new tests.
- Initial CI run [47813800418](https://github.com/SACM871/SAMASSVOD/actions/runs/47813800418) succeeded on the original code head: 183 tests / 0 failures / 0 skipped.
- Corrective latest-head CI [47822405356](https://github.com/SACM871/SAMASSVOD/actions/runs/47822405356) succeeded on head `0e6fb20c45e4c45892bf4517289891461eda6525`: Android Lint, Unit Tests, Debug APK and artifact upload passed.
- Corrective test report: **184 tests / 0 failures / 0 skipped**; `OperationQueueTest` contains 10 passing tests.
- Corrective Debug APK artifact: `samavod-debug-8091dab8f643451b4c1d161772d2c7e77c7e48f5`, artifact ID `16060572318`, size 3,700,943 bytes.
- Debug APK artifact: `samavod-debug-ea3b29d11f479eac3dad645f0121c34fc2969192`, artifact ID `16056869439`, size 3,699,516 bytes.
- Signed Release APK job was skipped by the PR workflow.
- `DuplicateCleanupPolicyTest`: last-copy protection and subset/multi-group coverage.
- `DuplicateManagerTest`: hash confidence, weak name+size candidates, differing-size exclusion, review-only folder matches, and row deduplication.
- Ali's independent review on PR #87 identified two blockers: successful retry left the original task retryable, and an exception from `workFor()` could leak the in-flight guard. Both findings are addressed in this follow-up.
- No live cloud deletion, OpenList, Emulator, Instrumentation, or physical-device test was run. These remain deferred to final QA.

## نقاط المراجعة (Review points)

- Confirm retry lock release on completion/failure/cancellation.
- Confirm cancellation does not lose persisted partial progress.
- Confirm last-copy protection remains enforced by the cleanup engine, not only UI selection.
- Confirm no unrelated MainActivity/File Manager changes are included.

## CI

CI is green on the latest code head. Salem's corrective implementation is committed. Latest-head CI is green. Ali's independent read-only re-review of the corrected head remains required. Do not merge or mark AI-015 accepted until that review completes.
