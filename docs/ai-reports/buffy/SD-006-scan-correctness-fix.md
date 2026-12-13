# SD-006 — Remote Scan Correctness Fix

- **Owner:** Buffy (assigned by the repository owner in chat, 2026-12-13)
- **Mode:** Production fix + regression tests
- **Base SHA:** `b7b1e70d73ba2af383fd479cef593a0d83f70a2a` (`main`)
- **Branch:** `ai/buffy/sd-006-path-scan-prune`
- **Source findings:** `docs/ai-reports/saud/SD-006-prompt-6-scan-correctness.md` (audit PR #182)
- **Delivery status:** SUBMITTED / CI PENDING

## Findings fixed

### F1 — Cancellation state was sticky when a scanner instance is reused
`scan()` now resets `cancelled`, `paused`, `lastDiff` and installs a fresh `RequestCancellation`
token at the start of every run. A scanner reused after `cancel()` works again instead of failing
every request.

### F2 — Path Scan never removed vanished entries
For a Path Scan (`root != "/"`, mode other than `TEMP`) the publish step now computes the paths
under the scanned root that the completed traversal no longer reports, saves the new inventory,
then deletes only those paths. Publishing still happens after the full traversal, so a cancelled
or failed scan prunes nothing.

`staleInventoryPaths` uses a `/`-bounded prefix, so `/Movies2` is not treated as under `/Movies`,
and the scanned root row itself is never marked stale.

## Files changed

- `app/src/main/java/com/samavod/vod/RemoteLibraryScanner.kt`
- `app/src/test/java/com/samavod/vod/RemoteScanPathPruneTest.kt`

## Tests added

- `stalePathsUnderScannedRootAreReturned`
- `trailingSlashRootBehavesTheSame`
- `rootDirectoryRowItselfIsNeverTreatedAsStale`
- `siblingPathWithSharedNamePrefixIsNotTreatedAsUnderRoot`
- `pathScanPublishRemovesOnlyStalePathsUnderRoot`

## Verification

- **NOT_RUN locally:** no Gradle wrapper and no JDK in the checkout, so no local compile or test run.
- **PENDING:** exact-head Android CI on this branch.
- **NOT_RUN:** live OpenList scan (Prompt 17).

Unchanged on purpose: TEMP subtree replacement, root `/` full replacement, cancellation before
publication, the 30,000-item safety limit, stale-cache refusal, and SMART fingerprints.
