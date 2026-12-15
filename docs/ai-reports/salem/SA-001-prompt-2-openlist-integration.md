# SA-001 — Prompt 2: تدقيق عقد تكامل OpenList (SA-001 — Prompt 2: OpenList integration contract audit)

## الحالة (Status)
IMPLEMENTED — static source/test audit and contract-document correction. No production or test code changed. Live OpenList/device verification remains NOT_RUN.

## الأساس والملكية (Basis and ownership)
- Owner: Salem
- Base main: `26b03c9b2180b562bacf830dcfcd2632d6c4f561`
- Branch: `ai/salem/prompt-2-openlist-integration`
- Report: `docs/ai-reports/salem/SA-001-prompt-2-openlist-integration.md`
- Updated contract: `docs/OPENLIST_API_CONTRACT_AR.md`
- Coordination: GitHub Issue #77, scope comment 7591884183 and documentation-scope update 7591916842.
- Production/test files were read-only.

## ما تم فحصه (What was inspected)
- `Connection.kt`: transport policy, origin comparison, Authorization handling, redirects, timeouts, request/download/upload cancellation.
- `OpenListApi.kt`: actual methods, routes, request JSON/header fields, response-envelope handling and raw download URL.
- `OpenListRepository.kt`: cache keys, stale-cache fallback, invalidation, ApiResult conversion and cancellation handling.
- `AccountRepository.kt` and `SecureStore.kt`: account token lookup/storage.
- `AppErrorMapper.kt`, `AccountConnectionFailureClassifier.kt`, `DashboardConnectionPresentation.kt`: error/session mapping.
- `OperationQueue.kt`: cancel propagation.
- `AppLog.kt` and prior KH-001 audit: diagnostic redaction/security risks.
- Tests: ConnectionCancellationTest, ConnectionRedirectTest, ConnectionTransportSecurityTest, AppErrorMapperTest and AccountConnectionFailureClassifierTest.

## عقد التنفيذ الموثق (Verified implementation contract)

### النقل وبيانات الاعتماد (Transport and credentials)
- Remote base URLs require HTTPS. HTTP is accepted only for localhost/127.0.0.1.
- Connection sends the stored `config.token` verbatim as the Authorization header; it does not add a Bearer prefix.
- API redirects are followed manually for at most five hops and only while scheme/host/port remain the original origin.
- Download redirects require HTTPS and may cross origin, but Authorization is sent only to the original OpenList origin.
- Upload redirects are rejected rather than replaying the request stream.
- Timeouts: API 12s connect / 20s read; download 12s / 30s; upload 15s / 30s.
- Upload uses PUT `/api/fs/put`, URL-encoded File-Path, Content-Type and fixed-length streaming.

### مسارات OpenListApi الفعلية (Actual OpenListApi routes)
The current `OpenListApi.kt` implements:
- POST `/api/fs/list`: path, password, page, per_page, refresh.
- POST `/api/fs/get`: path, password.
- POST `/api/fs/mkdir`: path.
- POST `/api/fs/rename`: path, name.
- POST `/api/fs/copy`: src_dir, dst_dir, names.
- POST `/api/fs/move`: src_dir, dst_dir, names.
- POST `/api/fs/remove`: dir, names.
- POST `/api/fs/search`: parent, keywords, scope, page, per_page, password.
- PUT `/api/fs/put`: File-Path header and streamed content.
- Download uses the raw_url returned from get-file details; no independent download endpoint is constructed.

`listAccountsAndStorages()` is a helper over root listing (page 1, 200, refresh=true), not a separate API route. It returns emptyList when data is absent. No current OpenListApi method for `/api/fs/batch_rename` or `rename_objects` was found; the previous contract table overstated this capability and has been corrected. No server quota/capacity endpoint is implemented in this layer.

### معالجة الاستجابات والأخطاء (Response and error handling)
- OpenListApi.call parses a JSON object; absent `code` defaults to 200; non-2xx API code becomes OpenListApiException.
- Malformed JSON becomes an invalid-response exception.
- Non-2xx HTTP status is thrown earlier by Connection.request as a generic HTTP exception containing up to 300 response-body characters.
- AppErrorMapper classifies 401 as session expired, 403 as authentication/permission failure, 429 and 5xx as server errors, and distinguishes timeout/network/local storage.
- AccountConnectionFailureClassifier only distinguishes 401, 403 and a catch-all NETWORK; therefore it classifies 429/5xx differently from AppErrorMapper.
- DashboardConnectionPresentation maps ConnectionState plus error information to Connected/Connecting/Offline/Session Expired/Error.

### الإلغاء وذاكرة التخزين المؤقت (Cancellation and cache)
- RequestCancellation can attach the active HttpURLConnection and an upload InputStream. cancel marks the token, disconnects the connection and closes the attached stream.
- Connection.request, download and upload accept the token. OperationQueue.cancel signals OperationContext.onCancel.
- OpenListRepository.list handles a cancelled token specially in its request-failure path. The generic result helper maps only InterruptedException to ApiResult.Cancelled and maps other exceptions to Failure. A disconnect surfaced as IOException in details/search/mutation wrappers can therefore be represented as Failure instead of Cancelled; add focused regression tests and normalize cancellation in a separate code task before treating Cancelled as uniform across all repository methods.
- list() uses account/path/page/limit cache keys, can return explicitly stale cached data after a network failure, and invalidates affected paths after mutations.

## نتائج المراجعة والمخاطر المتبقية (Review findings and residual risks)

1. **[CONFIRMED — documentation drift]** The previous OpenList contract document said active download/upload cancellation was not implemented and cited PR #58 as pending. Current main Connection.download/upload accept RequestCancellation, and ConnectionCancellationTest covers active download and upload. The document was corrected on this branch.
2. **[CONFIRMED — unsupported route in current API wrapper]** The previous contract table listed `/api/fs/batch_rename` and `rename_objects`, but no corresponding OpenListApi method exists in current main. The normative table now lists only implemented methods.
3. **[CONFIRMED — cancellation result inconsistency]** The repository result helper only converts InterruptedException to Cancelled; cancellation-induced IO exceptions in wrappers without the explicit list() cancellation check can become Failure. This is a code-level gap, not a claim that every cancellation currently fails.
4. **[CONFIRMED — account failure classifier mismatch]** 429/5xx are SERVER_ERROR in AppErrorMapper but fall into NETWORK in AccountConnectionFailureClassifier.
5. **[KNOWN SECURITY FINDING — not fixed here]** Connection.request embeds an HTTP error-body prefix in an exception, OpenListApi.call logs that exception, and AppLog redaction does not guarantee coverage of arbitrary JSON secret fields such as access_token/refresh_token. This was independently documented in KH-001; no source changes were authorized here.
6. **[KNOWN SECURITY FINDING — not fixed here]** AccountRepository derives SecureStore key names from URL.hashCode(), so distinct URLs with colliding String hashes can share a vault key. This is documented in KH-001 and remains outside this report-only audit.
7. **[UNKNOWN — live server]** No OpenList server version, real credentials, live TLS endpoint, or live request/response was tested. Do not infer server-version compatibility from source inspection or local HTTP-server tests.

## أدلة الاختبار وحدوده (Test evidence and limitations)
Inspected test coverage:
- ConnectionTransportSecurityTest: HTTPS/loopback URL policy.
- ConnectionRedirectTest: same-origin API redirect, cross-origin API redirect rejection, upload redirect rejection.
- ConnectionCancellationTest: active download, active search, active mutation, active upload and pre-cancelled download.
- AppErrorMapperTest: typed 401/403/429/5xx, timeout, network and local storage mapping.
- AccountConnectionFailureClassifierTest: 401, 403 and transport errors.
- Additional repository/pagination tests are listed in the updated contract document.

No local Gradle execution was performed in this environment. No live OpenList, Android device, SAF provider, install/upgrade, or media playback test was performed. Those remain NOT_RUN and belong to the final QA gate where applicable.

## الملفات المعدّلة (Files changed)
1. `docs/OPENLIST_API_CONTRACT_AR.md` — corrected current API paths, cancellation status, error behavior and limitations.
2. `docs/ai-reports/salem/SA-001-prompt-2-openlist-integration.md` — this audit report.

No source, tests, database, Gradle, Manifest, signing, credential, or user-data files changed.

## التسليم (Handoff)
- PR: to be opened after report and contract documentation are both committed.
- Decision owner: Salem.
- Delivery is a documentation audit only; no production integration behavior is claimed as newly implemented.


## فهرس مواقع الكود (main عند SHA الأساسي) (Code-location index (main at base SHA))
- `Connection.kt:7-23` — RequestCancellation attach/detach/cancel/throwIfCancelled.
- `Connection.kt:27-45` — HTTPS/loopback policy and same-origin comparison.
- `Connection.kt:47-104` — API request, Authorization, redirect and HTTP error handling.
- `Connection.kt:106-133` — download redirect/auth/cancellation behavior.
- `Connection.kt:135-166` — upload headers, stream cancellation and HTTP status handling.
- `OpenListApi.kt:11-23` — actual route methods, request fields, raw_url download and JSON envelope handling.
- `OpenListRepository.kt:7-14` — listing/cache/stale fallback; `15-50` — operation wrappers; `51` — generic ApiResult conversion.
- `AccountRepository.kt:5-9`; `SecureStore.kt:10-15` — token key derivation and encrypted vault access.
- `AppErrorMapper.kt:26-80`; `AccountConnectionFailureClassifier.kt:10-19`; `DashboardConnectionPresentation.kt:1-23` — error/session classification.
- `OperationQueue.kt:52` and `74` — cancellation signal and onCancel bridge.
- `AppLog.kt:7-12` — redaction patterns and exception logging.
- Tests: `ConnectionCancellationTest.kt:15-226`; `ConnectionRedirectTest.kt:17-112`; `ConnectionTransportSecurityTest.kt:8-28`; `AppErrorMapperTest.kt:7-51`; `AccountConnectionFailureClassifierTest.kt:7-31`.

These ranges identify the inspected code; they do not imply live-server behavior beyond the test coverage explicitly described above.


## أدلة CI — مراجعة التقرير قبل هذا التحديث (CI evidence — report revision before this update)
- [VERIFIED] CI #1103 / run `48588161092` SUCCESS on exact HEAD `32310c14dee589f154760e90af885b153edb11da`.
- Android scope guard, Android Lint, Unit/Robolectric, Debug APK and artifact upload: SUCCESS.
- Debug artifact #16426547589, `samavod-debug-15577e66c1855b8e2cc5a840edcc199d786707b7`, 3,884,156 bytes.
- Signed Release APK: SKIPPED normally for pull_request.
- This report update creates a new commit; CI must run again on the new report-bearing HEAD before acceptance.


## التحقق من CI على HEAD النهائي — 2026-12-10 (Final-head CI verification — 2026-12-10)
- [VERIFIED] CI #1104 / run `48589312264` SUCCESS on exact report-bearing HEAD `933cdbc444ba770ff35c01aed5eefdd502046955`.
- Android scope guard, Lint, Unit/Robolectric, Debug APK and artifact upload: SUCCESS.
- Debug artifact #16426635781, `samavod-debug-714eebe6d90564eee1785a99b77792001d163a78`, 3,882,133 bytes.
- Signed Release APK: SKIPPED normally for pull_request.
- This entry is appended after the successful run; the report-bearing HEAD changes and requires another exact-head CI before acceptance.
