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

- CI migration (per Salem comment 7649479090 on PR #180, referencing the full CI decision in Issue #77 comment 7649476052): validation now runs exclusively in `vbv83557-arch/SAMASSVOD_CI`, workflow `.github/workflows/private-source-android-ci.yml`, dispatched via the Cloudflare push webhook (scheduled branch poller / `workflow_dispatch` as fallback) with `inputs.source_ref` = exact source SHA and `inputs.source_branch` = branch name. The old in-repository workflow is no longer used, waited on, or re-run.
- That workflow checks out the exact private source revision, verifies the checked-out SHA equals `source_ref`, then runs Android Lint (`lintDebug`), unit/Robolectric tests (`testDebugUnitTest`), and Debug APK assembly (`assembleDebug`), uploading artifact `samavod-debug-<exact SHA>`. An HTTP 429 from Maven Central, if encountered, is classified as a dependencies/infrastructure failure (not a code failure), recorded, and retried moderately.
- Predecessor HEAD `f9dd8764636b1555972f11ac805be96bbec9ad11`: Salem relayed run `#48865060834` SUCCESS, artifact `#16563254582` (PR #180 comment 7633996135). Historical only; **not** transferred to the exact final HEAD.
- Exact final HEAD: the commit containing this report (docs-only CI-status update on top of `bfa7aafc`; production code and tests unchanged from implementation HEAD `2b615f9a08be7a8042d3219da140da2807e5bd76`). Its exact SHA is recorded in PR #180. The SAMASSVOD_CI run link and result for this exact SHA are recorded in the superseding comment on PR #180, because embedding them in this file would create a newer HEAD and invalidate them. No PASS is claimed here until that run is verified at the exact SHA.
- [BLOCKED] Saud's GitHub integration read of the old check-runs/combined status returns `403 Resource not accessible by integration`. Salem: please verify the SAMASSVOD_CI run at the exact final HEAD above in the GitHub UI before deciding.
- Previous exact HEAD `fe07495dd3c85d55fbe794f4efd55684b0e5fee0` (docs-only CI-status update on top of `bfa7aafc`; production code and tests unchanged from implementation HEAD `2b615f9a08be7a8042d3219da140da2807e5bd76` / code `a7a622d`): Salem verified in `vbv83557-arch/SAMASSVOD_CI` (workflow `private-source-android-ci.yml`) run `#48960950884` SUCCESS at the matching source SHA — Android Lint + Unit/Robolectric + Debug APK upload PASS; artifact `#16611521230`, `samavod-debug-fe07495dd3c85d55fbe794f4efd55684b0e5fee0`, 3,626,517 bytes (PR #180 comment 7649790201). Appended per Salem's reconciliation instruction; this `[VERIFIED]` evidence is attached to predecessor `fe07495d` only and is **not** transferred to the new exact final HEAD (the report-update commit containing this file, docs-only; production code and tests unchanged). That new exact HEAD receives its own SAMASSVOD_CI run on push; its verbatim run URL/artifact will be recorded in the superseding comment on PR #180, and Salem's verification remains requested since Saud's integration cannot list/read Actions runs (`403 Resource not accessible by integration` on check-runs / Issue #77).

## NOT_RUN

- Real device SAF/OpenList live scan (Prompt 17).

## Remaining risks

- `TEMP` mode replaces only the scanned subtree by design; unchanged.
- Full Scan (`/`) still uses `commitRemoteScan(replace=true)`; unchanged.

## Scope authorization

- Per Salem's authorization comment 7649299708 on PR #180, recorded with reference to the owner decision in Issue #77, SD-006 is READ-WRITE within this PR's current allowlist. No files beyond the allowlist are changed in this PR.
- [BLOCKED] Issue #77 publication: posting the `[SAUD → SALEM] [STARTED]` comment remains blocked by a GitHub integration 403 (retried at closure). Allowlist/denylist and status are recorded in PR #180 and its comments instead. No secrets are included.

## Delivery status

- Status remains: **SUBMITTED / UNDER_PRIMARY_REVIEW**. NOT_RUN: real device SAF/OpenList live scan (Prompt 17). No self-merge, no self-acceptance.

---

## Append-only continuation — 2026-12-12 (main sync to d1edfd4)

- Synced with current `main` `d1edfd446921fc94b4d33803af8e941351798714` by normal merge PR #191 (merge commit `4a1f2636127a78d809c08b46e07b5ebfd645f1fe`); no rebase/force-push. Net tree change from the main side since base `254bf64a`: `.github/workflows/android-ci.yml` (Actions pinned to immutable SHAs; temporary CI dispatch relay added and removed on main — net zero). No SD-006 production/test files changed by the sync.
- Previous verified exact HEAD `b105b907b0d859e1d79a5dcfcde515ae13469887`: Salem verified SAMASSVOD_CI run `#48963615490` SUCCESS at that exact SHA — checkout/SHA verification, Android Lint, Unit/Robolectric, assembleDebug and artifact upload PASS; artifact `#16612307012`, `samavod-debug-b105b907b0d859e1d79a5dcfcde515ae13469887`, 3,626,519 bytes (PR #180 comment 7650192282). That PASS is attached to `b105b907` only and is **not** transferred to this new report-bearing HEAD.
- This appendix is docs-only beyond the sync; production code and tests are unchanged from implementation HEAD `2b615f9a08be7a8042d3219da140da2807e5bd76` / code `a7a622d`.
- Exact final HEAD: the commit containing this appendix. The original Android CI (`.github/workflows/android-ci.yml`, `pull_request` to `main`) must pass and be verified on this exact HEAD before any QUEUE_COMPLETE declaration; no PASS is claimed here until verified.
- Salem checkpoint (Issue #77 comment 7656410237 §4) requires: reports/PR descriptions matching code and current HEAD, normal main sync, then original Android CI on exact final HEAD per PR. History is preserved append-only; allowlist is not expanded.
- Status remains: **SUBMITTED / UNDER_PRIMARY_REVIEW**. NOT_RUN: real device SAF/OpenList live scan (Prompt 17). No self-merge, no self-acceptance.
