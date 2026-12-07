# AI-014 — File Manager state, pagination and search

**Owner:** Salem  
**Prompt:** 2 — File Manager  
**Branch:** `ai/salem/prompt-2-file-manager-state`  
**Status:** IMPLEMENTED — CI pending; not accepted or merged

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
- Existing `RemoteSearchSpecTest` and `RemoteListingPresentationTest` remain unchanged.
- No live OpenList, Emulator, Instrumentation, or physical-device test was run; those remain deferred to final QA.

## Review points

- Verify that all File Manager state changes from asynchronous listing/search/page callbacks are guarded and occur on the UI thread.
- Verify cancellation is not interpreted as an application error.
- Confirm that server page progression remains one-based and uses the selected page size.
- Confirm no OpenList API/HTTP behavior or unrelated Settings/Favorites/Help files changed.

## CI evidence

Pending on the PR head. Do not mark AI-014 accepted until Android Lint, Unit Tests, Debug APK, and independent review complete on the latest head.
