# SAMAVOD 3.3 — Execution Status


## Current verified baseline — 2026-12-05

- Latest merged `main` commit: `db6c1766ec154dbd485e9aa7e5addf96d6c3fbdc`.
- Application identity remains `com.samavod.vod`, version `3.3` (`versionCode 8`); namespace is unchanged.
- Native Kotlin/Android Views project; `compileSdk 36`, `targetSdk 36`, `minSdk 26`; SQLite schema version `17`.
- Merged PR #2: native foundation audit and staged Prompt 0 plan.
- Merged PR #3: OpenList credential-forwarding redirect protection and transport policy (HTTPS for remote endpoints; cleartext limited to loopback).
- Merged PR #4: Robolectric SQLite migration regression tests.
- Merged PR #5: backup/restore round-trip, token exclusion, checksum-tamper, and malformed-JSON regression tests.
- Merged PR #6: idempotent delete retry verification and background Analytics aggregation.
- Merged PR #7: corrected Prompt 0 execution-status documentation.
- Merged PR #8: Arabic physical-device QA handoff checklist at [docs/ANDROID_DEVICE_QA_CHECKLIST_AR.md](docs/ANDROID_DEVICE_QA_CHECKLIST_AR.md).
- The current test inventory contains nine files: `AccountSafetyTest`, `AppLogRedactionTest`, `BackupManagerRegressionTest`, `ConnectionOriginTest`, `ConnectionRedirectTest`, `ConnectionTransportSecurityTest`, `OpenListRepositoryDeleteRetryTest`, `RemoteSearchSpecTest`, and `ScanDatabaseMigrationTest`.
- Combined post-merge CI for the code changes through PR #6 passed at [run 47527393734](https://github.com/SACM871/SAMASSVOD/actions/runs/47527393734). Documentation-only PRs #7 and #8 also passed their PR CI: [PR #7 run 47527796550](https://github.com/SACM871/SAMASSVOD/actions/runs/47527796550), [PR #8 run 47527879531](https://github.com/SACM871/SAMASSVOD/actions/runs/47527879531).
- Shared UI baseline exists in `Ds.kt` (palette/theme-state helpers) and `UiKit.kt` (text, card, button, danger button, row, input styling, and chip primitives). The current baseline uses native Android Views.
- No physical-device installation, live OpenList operation, or visual QA is claimed. CI success is not device QA.
- Foundation audit and staged Prompt 0 plan: [docs/NATIVE_ANDROID_FOUNDATION_AUDIT_AR.md](docs/NATIVE_ANDROID_FOUNDATION_AUDIT_AR.md).

Status definitions: `IMPLEMENTED_UNVERIFIED` means source changes exist but a full Android build/device test has not been run. `BLOCKED` is reserved for external dependencies. Code presence is not proof of runtime success.

## Changes made in this delivery

### Dashboard / Scan Center
- [IMPLEMENTED_UNVERIFIED] Reworked the Home Dashboard layout: branded connection hero, primary OpenList connect/browse action, compact 3-column metric tiles, categorized Quick Actions, and a styled Operations Center card with status/progress rows and a full-log action.
- [IMPLEMENTED_UNVERIFIED] Dashboard metrics and action destinations use existing database/account/task sources; no mock counts or fabricated storage totals were introduced.
- [IMPLEMENTED_UNVERIFIED] Continue Watching and library navigation sections remain after the new dashboard panels.
- [IMPLEMENTED_UNVERIFIED] Existing Index Overview retained and treated as Overview card.
- [IMPLEMENTED_UNVERIFIED] Added Live Scan Monitor card using the active resumable scan row and persisted telemetry; the active run label/path/count is refreshed by the existing monitor tick. No fabricated speed or ETA is shown.
- [IMPLEMENTED_UNVERIFIED] Added Scan Analytics aggregated from the most recent 50 persisted scan-run rows (success/error, added/modified/deleted, requests/retries/avoided requests).
- [IMPLEMENTED_UNVERIFIED] Added Activity Timeline combining operation log, scan history and backup history timestamps.
- [IMPLEMENTED_UNVERIFIED] Expanded Backup Center with backup-history rows and SHA-256 prefix display.
- [IMPLEMENTED_UNVERIFIED] Existing Scan Center scan controls and media analysis retained.

### Backup / Incremental chain
- [IMPLEMENTED_UNVERIFIED] Incremental export now requires a persisted, checksum-validated Full Backup baseline. If none exists, it returns a clear actionable error rather than generating an unanchored timestamp-filtered file.
- [IMPLEMENTED_UNVERIFIED] Delta payload now includes Base Backup ID, local upserts/deletes, remote inventory upserts/deletes, record counts, metadata collections and SHA-256.
- [IMPLEMENTED_UNVERIFIED] Added baseline persistence in app-private storage after a Full Backup is successfully written or fully restored.
- [IMPLEMENTED_UNVERIFIED] Successful incremental export-save advances the local chain point to the delta Backup ID; next delta links to that ID.
- [IMPLEMENTED_UNVERIFIED] Incremental restore checks exact Base Backup ID and manifest counts; replays local and remote tombstones/upserts; refreshes metadata collections; and advances chain only after successful application.
- [IMPLEMENTED_UNVERIFIED] Incremental restore is intentionally all-groups only; selective restore is redirected to a clear explanatory confirmation.
- [IMPLEMENTED_UNVERIFIED] Restore uses selected-group replacement instead of blindly merging stale inventory rows. Existing account credentials are not overwritten by backup metadata.
- [IMPLEMENTED_UNVERIFIED] Pre-Restore JSON snapshot is recorded; restore failure attempts restoration of the snapshot and settings. Failure of the rollback attempt is attached as a suppressed exception.

## Build compatibility

- [CHANGED] Android Gradle Plugin 8.7.3 + Gradle 8.9 + Kotlin Android plugin 2.0.21.
- [CHANGED] compileSdk/targetSdk 35, minSdk 26, versionCode 7 / versionName 3.2.
- [ADDED] gradle/wrapper/gradle-wrapper.properties (distribution declaration only; wrapper scripts/JAR are not bundled).
- [ADDED] gradle.properties and CodeAssist import instructions.

The AGP/Gradle pairing follows the Android Developers compatibility table: AGP 8.7 requires Gradle 8.9; API 35 is supported by AGP 8.6+. Source: https://developer.android.com/build/releases/about-agp

## Verification performed in this environment

- [PASS] ZIP extracted and project tree inspected.
- [PASS] Kotlin parser pass produced no `expecting`, `unclosed`, or `unexpected tokens` diagnostics for the edited Kotlin files when invoked with kotlinc; this is only syntax-level screening.
- [PASS] BackupManager type-checked against lightweight Android/SQLite/JSON interface stubs; this is not a substitute for Android SDK compilation.
- [NOT_RUN] Gradle sync / `assembleDebug`: no Gradle installation, Android SDK, Android platform JAR, or cached AGP artifacts available in this environment.
- [NOT_RUN] APK install, ADB, Monkey and Logcat: no Android device/emulator available in this environment.
- [NOT_RUN] Full/Incremental round-trip, SHA-256 corruption test, deletion tombstone test and rollback fault-injection: require Android runtime/SQLite test execution.
- [BLOCKED] OpenList live scans/connection tests: server is unavailable per the provided project status; no remote success is claimed.
- [NOT_RUN] RTL/LTR, Dark/Light and small-screen visual QA: requires running UI on Android/CodeAssist emulator or device.

## Remaining work (not falsely marked complete)

1. Run Gradle sync and assembleDebug in CodeAssist; repair any compiler/API issues.
2. Test Full → add/modify/delete → Incremental → restore Full + delta → exact inventory equality in isolated SQLite.
3. Corrupt checksum and manifest and verify rejection.
4. Inject restore failure and verify Pre-Restore rollback equality.
5. Verify selective Full Restore group boundaries and credential preservation.
6. Device UI test Arabic/English, RTL/LTR, dark/light, small screens, and live monitor refresh.
7. Test FULL/UPDATE/SMART/TEMP against reachable OpenList; confirm UPDATE's API behavior and SMART skip accuracy.
8. Review actual SQLITE_BUSY origin with fresh server/client logs.

## Delivery classification

This ZIP is an updated Android Studio/CodeAssist-importable source project, not a verified release build. No APK is included because this environment cannot run Android Gradle Plugin or Android SDK tasks. Do not label it production-ready until the NOT_RUN items pass.

## Compiler-warning cleanup (2026-12-05)
- Added AndroidX Core KTX 1.15.0 and switched to `WindowCompat.setDecorFitsSystemWindows(window, false)` with `WindowInsetsCompat.Type.systemBars()` padding.
- System bar appearance now uses `WindowInsetsControllerCompat`; bars are transparent for edge-to-edge.
- Replaced deprecated `Locale(String)` with `Locale.forLanguageTag`.
- Removed redundant explicit `Unit` expressions from OpenList repository mutation wrappers.
- Remote scan notifications now use the API-26+ channel builder and `Icon` action builder (project minSdk is 26); legacy warning suppression remains localized to notification API method.
- Not verified by a full Android Gradle build in this environment; run Build in CodeAssist and report any errors. The generic manifest-merger targetSdk-35 advisory may still print even when insets are handled.


## Dashboard redesign delivery note
- [IMPLEMENTED_UNVERIFIED] MainActivity.home() was rewritten for a new dashboard hierarchy and compact visual treatment. It has not been screenshot-reviewed on device; CodeAssist build and device QA remain required.

## Dashboard implementation pass (2026-12-05)
- [IMPLEMENTED_UNVERIFIED] Centralized dark palette in `Ds`: background `#071F1B`, emerald surface `#0F2E27`, secondary surface `#163A31`, teal `#18C2B0`, amber `#E8B33A`, muted text `#9DBDB5`, danger `#E4573D`.
- [IMPLEMENTED_UNVERIFIED] Bottom navigation now exposes Home, Files, Duplicates, Operations and More; RTL/LTR layout direction follows the selected locale. Duplicate and active-operation counts are displayed when nonzero.
- [IMPLEMENTED_UNVERIFIED] Dashboard KPIs now use live persisted values for connected accounts, files, folders, known storage size, duplicate candidates and active operations. Last-scan timestamp and metadata-only index notice are shown; no sample KPI values are injected.
- [IMPLEMENTED_UNVERIFIED] Added a dedicated Offline Index view with metadata-only explanation, local search, account/path/size/date display, and background index loading capped to the first 500 displayed results.
- [IMPLEMENTED_UNVERIFIED] Added a searchable Help Center with task guides and explicit safety notes.
- [IMPLEMENTED_UNVERIFIED] Added central `AccountSafety` classification. Names containing `SAMA SA` + a number are treated as completed/FULL and protected; names containing `SAMASA` + a number are treated as temporary/TEMP. The database account mapper, save flow, account cards and duplicate review use the same rules.
- [IMPLEMENTED_UNVERIFIED] Deletion from a completed account and moving from a completed source account now require typing the exact account name after the ordinary confirmation. Temporary accounts receive a lighter confirmation. Cloud duplicate deletion applies the confirmation per distinct source account.
- [IMPLEMENTED_UNVERIFIED] File-row taps toggle selection while selection mode is active, rather than opening folders/files.
- [IMPLEMENTED_UNVERIFIED] Cloud duplicate groups now expose a safe-review detail dialog and evidence-based confidence labels (content-hash match, normalized-name-plus-size, or possible/name-only match). Scanning remains read-only.

### Verification for this pass
- [PASS] Kotlin parser screening (`kotlinc -Xuse-k2`) found no parser/syntax diagnostics in the project sources. The standalone account-safety classifier compiled and passed checks for `SAMA SA 09`, `SAMA SA 10`, `SAMASA34`, and tier derivation.
- [NOT_RUN] Android Gradle build, Android SDK compilation, APK install, emulator/device interaction, visual RTL review and live OpenList end-to-end tests. This environment has no Gradle executable, Android SDK/platform JARs, Gradle wrapper scripts/JAR or connected Android device. The many unresolved Android/project symbols in the standalone kotlinc run are expected without the Android classpath and are not a substitute for an Android build.

## Latest release verification — 2026-12-05

This section supersedes earlier delivery statements in this document that described an environment without Android SDK/Gradle build capability. Those statements are historical notes from the earlier source-ZIP delivery, not the current GitHub Actions result.

- Latest merged `main` commit: `533a21e2d3274fda3b172b5cee59b8245ee9240e` (PR #12).
- PR #9 corrected the baseline/approval-guardrail documentation; PR #10 documented the staged MainActivity extraction roadmap; PR #11 added persistent Android release signing; PR #12 isolated release-signing secrets from PR build/test jobs.
- Latest main push workflow: [run 47547676557](https://github.com/SACM871/SAMASSVOD/actions/runs/47547676557) — **success**.
- Unit tests and Debug APK job: **success**.
- Signed Release APK job: **success**; keystore preparation, signed Gradle build, and artifact upload all completed.
- Release artifact: `samavod-release-533a21e2d3274fda3b172b5cee59b8245ee9240e` (artifact ID `15944756315`; 2,522,417 bytes; expires 2027-01-04).
- The APK was downloaded from that artifact and its embedded signing certificate was inspected. SHA-1 `979A752450D994F7F75AD117EF4CBEA068C98D8F` and SHA-256 `3D8DD5EC0259A1F35471CC01D0F88DD1B295F5076D3C6D6F6100E2032EFD9FC7` match the owner's newly created persistent release certificate.
- This verifies CI build, artifact publication, and APK signing. It does **not** verify installation, update compatibility with the older differently signed install, live OpenList connectivity, or visual/device QA.
- Because the legacy installed APK uses a different signing certificate, do not attempt an in-place update and do not uninstall the existing app until user data has been safely exported and verified. The OpenList access token is excluded from backup and must be re-entered after migration.
- Next code milestone remains the roadmap's AnalyticsSnapshotBuilder extraction, but only after characterization tests capture current aggregation behavior. No source refactor is claimed complete by this release-verification update.
