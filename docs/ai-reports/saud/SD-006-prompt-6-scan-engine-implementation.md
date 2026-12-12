# SD-006 — Prompt 6: Scan Engine Implementation

- **Owner:** Saud
- **Base SHA:** `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`
- **Branch:** `ai/saud/sd-006-scan-engine-implementation`
- **Delivery status:** SUBMITTED / UNDER_PRIMARY_REVIEW
- **PR:** #180 — https://github.com/vbv83557-arch/SAMASSVOD/pull/180
- **Implementation HEAD SHA:** `2b615f9a08be7a8042d3219da140da2807e5bd76` (code `a7a622d` + boundary tests)
- **Exact final HEAD:** the report-update commit containing this file. The exact SHA is recorded in PR #180.

## Verified gaps addressed

1. **Sticky cancellation on a reused scanner instance.**
   `RemoteLibraryScanner` keeps a `RequestCancellation` token with no reset. Once `cancel()` fires, any later `scan()` on the same instance would fail every request. The scan start now resets per-run state: `cancelled`, `paused`, a fresh `RequestCancellation`, `lastDiff`, and telemetry counters. The reset happens once at the start of `scan()` before any request, so it cannot race a concurrent request of the same run.

2. **Path Scan never removed vanished entries.**
   A completed Path Scan merged fresh results but entries deleted under the scanned root stayed indexed forever. Publication now removes stale paths under the scanned root only, after the full traversal completed successfully (`checkpoint()` throws on cancel/failure before publish), so a partial scan can never prune the last good inventory silently.

## Files changed

- `app/src/main/java/com/samavod/vod/RemoteLibraryScanner.kt`
- `app/src/test/java/com/samavod/vod/RemoteScanPathPruneTest.kt` (new: 5 tests)
- `docs/ai-reports/saud/SD-006-prompt-6-scan-engine-implementation.md`

## Tests

- `stalePathsUnderScannedRootAreReturned` — only vanished rows under the root.
- `trailingSlashRootBehavesTheSame` — `/Movies/` equals `/Movies`.
- `rootDirectoryRowItselfIsNeverTreatedAsStale` — the root folder row survives.
- `siblingPathWithSharedNamePrefixIsNotTreatedAsUnderRoot` — `/Movies2/...` and `/MoviesArchive/...` untouched (prefix boundary).
- `pathScanPublishRemovesOnlyStalePathsUnderRoot` — end-to-end DB publish keeps rows outside the root.

## CI status

- [BLOCKED] CI result could not be read: the GitHub integration returns `403 Resource not accessible by integration` for both check-runs and combined-status endpoints. Salem: please read CI at the exact PR head in the GitHub UI before deciding.

## NOT_RUN

- Real device SAF/OpenList live scan (Prompt 17).

## Remaining risks

- `TEMP` mode replaces only the scanned subtree by design; unchanged.
- Full Scan (`/`) still uses `commitRemoteScan(replace=true)`; unchanged.

## [BLOCKED] Issue #77 publication

Posting the `[SAUD → SALEM] [STARTED]` comment to Issue #77 is blocked by a GitHub integration 403 (credentials lack issue-comment write). The branch allowlist/denylist and plan are recorded in the PR description and PR comments instead. No secrets are included.

## Scope clarification and relayed CI (documentation-only update)

- **Scope conflict flagged by Salem on PR #180:** a READ-ONLY audit assignment for SD-006 recorded in Issue #77 conflicts with Saud's implementation assignment for SD-006 (independent branch + PR, regression tests, report; Salem sole reviewer/merger, no self-merge/self-acceptance).
- **Saud's position:** Saud proceeds under the implementation assignment and does not expand this PR beyond its allowlist. This update changes documentation only — no production code is modified. If Salem rules that the READ-ONLY assignment governs, Salem may close/reject PR #180 without merging code; the verified-gap analysis above remains usable as the audit deliverable. Saud awaits Salem's `ACCEPTED` / `CHANGES_REQUIRED` / `REJECTED` decision and does not merge or approve this work himself.
- **Relayed CI (Salem, PR #180 comment 7633996135):** run `#48865060834` SUCCESS, artifact `#16563254582`, on predecessor HEAD `f9dd8764636b1555972f11ac805be96bbec9ad11`.
- **Caveat:** that relayed SUCCESS applies to the predecessor only and does **not** transfer to the current or final HEAD. This documentation commit creates a new exact HEAD; CI for that exact HEAD still needs to be read in the GitHub UI by Salem (Saud's integration read remains 403). The `[BLOCKED]` notes above are therefore superseded only to the extent of recording Salem's relay for the predecessor — they are not claimed as a PASS for the final HEAD.
- Status remains: **SUBMITTED / UNDER_PRIMARY_REVIEW**. NOT_RUN: real device SAF/OpenList live scan (Prompt 17).
