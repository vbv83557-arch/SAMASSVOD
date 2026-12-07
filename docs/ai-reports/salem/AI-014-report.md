# AI-014 — File Manager state, pagination and search

**Owner:** Salem  
**Prompt:** 2 — File Manager  
**Branch:** `ai/salem/prompt-2-file-manager-state`  
**Status:** IMPLEMENTED — CI SUCCESS; Salem review complete; Ali independent review pending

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
- Kept OpenList endpoints, request parameters, headers, authentication, redirect behavior, and response parsing contract unchanged.

## Tests

- Added three `RemoteRequestEpochTest` cases for newer-request invalidation and explicit invalidation.
- Extended `RemotePaginationTest` for page sizes 50/100/200 and duplicate-free ordered accumulation.
- Extended `RemoteListingPresentationTest` for 429, 500 and 503 server failures; existing 401/403 authentication and offline cases remain covered.
- Extended `RemoteSearchSpecTest` for Arabic and long filenames.
- No live OpenList, Emulator, Instrumentation, or physical-device test was run; those remain deferred to final QA.

## Review points

- Verify that all File Manager state changes from asynchronous listing/search/page callbacks are guarded and occur on the UI thread.
- Verify cancellation is not interpreted as an application error.
- Confirm that server page progression remains one-based and uses the selected page size.
- Confirm no OpenList API/HTTP behavior or unrelated Settings/Favorites/Help files changed.

## CI evidence

- Initial CI run [47812232135](https://github.com/SACM871/SAMASSVOD/actions/runs/47812232135) failed at Kotlin compilation because the first `appendDistinct` implementation returned `List<RemoteEntry>` while Activity state requires `MutableList<RemoteEntry>`. The exact compiler output was inspected; no tests were run on that failed head.
- Corrected the helper return type to `MutableList<RemoteEntry>` and extended the error/search tests.
- Latest code/test head: `67c1451afe3a8c68e9c496dca7871de7a8b222dd`.
- Latest-head CI [47812927353](https://github.com/SACM871/SAMASSVOD/actions/runs/47812927353): **SUCCESS** — Android Lint, Unit Tests, Debug APK build, and artifact upload all passed.
- Unit test report: **186 tests / 0 failures / 0 skipped**.
- Debug APK artifact: `samavod-debug-1aacbfb7336d2bbe521100fab5860d18a303a39a`, artifact ID `16057481343`, size 3,703,379 bytes.
- Signed Release APK job was skipped by the PR workflow.
- No Emulator, Instrumentation, live OpenList, or physical-device validation was performed.

CI is green on the latest code/test head. Salem's diff review is complete; Ali's independent read-only review remains requested. Do not merge or mark the ten-task program complete from this CI result alone.
