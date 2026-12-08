# AI-014 — File Manager state, pagination and search

**Owner:** Salem  
**Prompt:** 2 — File Manager  
**Branch:** `ai/salem/prompt-2-file-manager-state`  
**Status:** ACCEPTED BY SALEM — latest-head CI SUCCESS and Ali's second independent read-only review completed; not merged

## Scope and findings

The existing browser kept its asynchronous request generation and pagination state inside `MainActivity`. The review found that the initial directory-list response updated Activity fields from the worker thread before posting only the final render to the UI thread. It also lacked a current-request guard for directory and subsequent-page responses, and page loading could append repeated paths.

## Changes

- Added `RemoteRequestEpoch` to invalidate responses from older searches/listings when a newer request starts or the browser is invalidated.
- Moved initial directory-list state mutation onto the UI thread and guarded it by the captured request epoch.
- Added cancellation of the active directory-list request when a new listing/search begins and when the Activity is destroyed.
- Passed cancellation through structured local-search pagination.
- Guarded search and pagination success/failure callbacks against stale responses.
- Prevented concurrent "Load more" requests and tracked the explicit current directory page.
- Added path-based duplicate suppression while appending pages, preserving first-seen order.
- Added `RemotePageLoadGate` so a first-page search/list request must finish before Load More can begin; every success/failure/cancel terminal path reopens the gate.
- Fixed the ordinary text-search first-page success path to clear loading state, restoring page 2+ pagination.
- Extended cancellation through `OpenListApi.search` and `OpenListRepository.search`; changing the query immediately invalidates the old epoch and disconnects its active HTTP request. Search-page requests and Activity destruction also cancel active requests.
- Kept the OpenList search/list endpoints, request body fields, headers, authentication, redirect behavior, and response parsing contract unchanged; cancellation is transport lifecycle only.

## Tests

- Added three `RemoteRequestEpochTest` cases for newer-request invalidation and explicit invalidation.
- Extended `RemotePaginationTest` for page sizes 50/100/200 and duplicate-free ordered accumulation.
- Extended `RemoteListingPresentationTest` for 429, 500 and 503 server failures; existing 401/403 authentication and offline cases remain covered.
- Extended `RemoteSearchSpecTest` for Arabic and long filenames.
- Added three `RemotePageLoadGateTest` cases covering first-page completion, sequential page gating, and a newer search superseding an in-flight page.
- Extended `ConnectionCancellationTest` to verify an active OpenList search request is disconnected when cancelled.
- No live OpenList, Emulator, Instrumentation, or physical-device test was run; those remain deferred to final QA.

## Review points and independent review response

Ali's read-only review on the first green code head identified a blocking defect: the ordinary text-search first-page success path left the page-loading flag set, preventing all subsequent Load More requests. Ali also noted that epoch guards ignored stale search responses but did not cancel the HTTP request itself.

Both findings have been addressed:
- Replaced the raw loading flag with `RemotePageLoadGate`; the ordinary search first-page success path now completes the gate, and a regression test covers it.
- Added `RequestCancellation` to the OpenList API and repository search methods, passed it from initial and subsequent search pages, and cancel the previous request immediately when the query changes.
- Added an HTTP cancellation test for `/api/fs/search`.
- No OpenList endpoint, body field, auth header, or response contract was changed.

Ali completed the second read-only review on PR #86 (COMMENT review `6221213194`) and confirmed no remaining blocking issue in the corrected page gate and request-cancellation flow. The reviewed code head is `ec8333ee401ac506bfd68e9787d623ff14ef264c`; the later `e6c16f5...` commit changed only this report.

## CI evidence

- Initial CI run [47812232135](https://github.com/SACM871/SAMASSVOD/actions/runs/47812232135) failed at Kotlin compilation because the first `appendDistinct` implementation returned `List<RemoteEntry>` while Activity state requires `MutableList<RemoteEntry>`. The exact compiler output was inspected; no tests were run on that failed head.
- Corrected the helper return type to `MutableList<RemoteEntry>` and extended the error/search tests.
- Latest code/test head: `67c1451afe3a8c68e9c496dca7871de7a8b222dd`.
- Latest-head CI [47812927353](https://github.com/SACM871/SAMASSVOD/actions/runs/47812927353): **SUCCESS** — Android Lint, Unit Tests, Debug APK build, and artifact upload all passed.
- Unit test report: **186 tests / 0 failures / 0 skipped**.
- Debug APK artifact: `samavod-debug-1aacbfb7336d2bbe521100fab5860d18a303a39a`, artifact ID `16057481343`, size 3,703,379 bytes.
- Signed Release APK job was skipped by the PR workflow.
- No Emulator, Instrumentation, live OpenList, or physical-device validation was performed.

- Corrective latest-head CI [47816685050](https://github.com/SACM871/SAMASSVOD/actions/runs/47816685050) on `ec8333ee401ac506bfd68e9787d623ff14ef264c`: **SUCCESS** — Android Lint, Unit Tests/Debug APK job, and artifact upload all passed.
- Corrective Debug APK artifact: `samavod-debug-7e1144c5a89c1358d13ee7d554bd405bc6720cf0`, artifact ID `16058281795`, size 3,704,608 bytes.
- The CI job log confirms `testDebugUnitTest` and `assembleDebug` completed in the successful Gradle job. The uploaded artifact contains the APK and lint reports; it does not expose the JUnit XML report, so no new exact test count is asserted here.
- Signed Release APK job was skipped by the PR workflow.

The corrected code now has green latest-head CI. Salem accepted AI-014 for implementation/automated validation after Ali's second independent read-only review found no blocking issue. PR #86 remains Draft/open/unmerged. Live OpenList, Emulator/Instrumentation and physical-device QA remain deferred; this is not final Prompt 2 device acceptance.
