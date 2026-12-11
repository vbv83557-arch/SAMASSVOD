# SD-006 — Prompt 6: Scan Engine Implementation

- **Owner:** Saud
- **Base SHA:** `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`
- **Branch:** `ai/saud/sd-006-scan-engine-implementation`
- **Delivery status:** SUBMITTED / UNDER_PRIMARY_REVIEW
- **PR:** #180 — https://github.com/vbv83557-arch/SAMASSVOD/pull/180
- **Implementation HEAD SHA:** `a7a622d71f2b23e42f3ed57e3c6b8acbae0ba2b3`
- **Exact final HEAD:** the report-update commit containing this file (report-only change; code HEAD above). The exact SHA is recorded in PR #180.

## Verified gaps addressed

1. **Sticky cancellation on a reused scanner instance.**
   `RemoteLibraryScanner` keeps a `RequestCancellation` token with no reset. Once `cancel()` fires, any later `scan()` on the same instance would fail every request. The scan start now resets per-run state: `cancelled`, `paused`, a fresh `RequestCancellation`, `lastDiff`, and telemetry counters.

2. **Path Scan never removed vanished entries.**
   A completed Path Scan merged fresh results but entries deleted under the scanned root stayed indexed forever. Publication now removes stale paths under the scanned root only, after the full traversal completed successfully (`checkpoint()` throws on cancel/failure before publish), so a partial scan can never prune the last good inventory silently.

## Files changed

- `app/src/main/java/com/samavod/vod/RemoteLibraryScanner.kt`
- `app/src/test/java/com/samavod/vod/RemoteScanPathPruneTest.kt` (new: 3 tests)

## Tests

- 3 tests in `RemoteScanPathPruneTest`: stale-only-under-root filtering, trailing-slash root, and end-to-end DB publish keeping rows outside the root.

## CI status

- [BLOCKED] CI result could not be read: the GitHub integration returns `403 Resource not accessible by integration` for both check-runs and combined-status endpoints on this HEAD. PR `mergeable_state` was `unstable` at last read (checks not completed/accessible). Salem: please read CI at the exact PR head before deciding.

## NOT_RUN

- Real device SAF/OpenList live scan (Prompt 17).

## Remaining risks

- `TEMP` mode replaces only the scanned subtree by design; unchanged.
- Full Scan (`/`) still uses `commitRemoteScan(replace=true)`; unchanged.

## [BLOCKED] Issue #77 publication

Posting the `[SAUD → SALEM] [STARTED]` comment to Issue #77 is blocked by a GitHub integration 403 (credentials lack issue-comment write). The branch allowlist/denylist and plan are recorded in the PR description instead. No secrets are included.
