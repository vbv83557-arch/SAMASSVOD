# SAMAVOD Native Android Foundation Audit (Prompt 0)

**Audit date:** 2026-12-05  
**Audited ref:** `main` at `75917a5b8cfabc01019aeea9bc944e45f00bee2d`  
**Audit branch:** `chore/prompt-0-native-foundation`  
**Scope:** Historical read-only inspection of the existing project at the audited ref. No application source, manifest, Gradle, database, signing, or OpenList configuration was changed in that audit.

> **Post-audit update (2026-12-05):** This document records the state at commit `75917a5b8cfabc01019aeea9bc944e45f00bee2d`; statements below about the manifest, test inventory, and architecture are historical observations from that snapshot. Subsequent merged work is summarized in `PROJECT_EXECUTION_STATUS.md`. In particular, PR #3 narrowed cleartext networking to loopback and added redirect/transport-security tests; PR #4 and PR #5 added database migration and backup/restore regression coverage; PR #6 added delete-retry safeguards and background Analytics loading. The current test inventory is nine files, not the four found in this historical audit.
> **Latest repository update:** PR #7 and PR #8 are also merged. The current main commit is `db6c1766ec154dbd485e9aa7e5addf96d6c3fbdc`; the physical-device handoff checklist is `docs/ANDROID_DEVICE_QA_CHECKLIST_AR.md`. The historical approval guardrail in section 6 predates the owner's later explicit authorization to merge safe, CI-passing project PRs; it should not be interpreted as requiring another approval for every such merge.

## 1. Verified project baseline

| Item | Verified value |
|---|---|
| Application ID | `com.samavod.vod` |
| Namespace | `com.samavod.vod` |
| Android compile SDK | 36 |
| Android target SDK | 36 |
| Minimum SDK | 26 |
| Version | 3.3 |
| Version code | 8 |
| UI implementation | Native Android Views; main UI entry is `MainActivity` |
| Local persistence | SQLite via `SQLiteOpenHelper`, database schema version 17 |
| Remote storage integration | Existing Kotlin `OpenListApi` and connection/repository classes |
| CI | GitHub Actions workflow `.github/workflows/android-ci.yml` |
| Unit-test files found | 4 under `app/src/test/java/com/samavod/vod` |

The project is an existing native Kotlin/Android application. It must not be migrated to React, Capacitor, Flutter, or a replacement application as part of this plan.

## 2. Existing capabilities found in source

The repository already contains implementations or partial implementations for the following areas. Their presence is not, by itself, proof of complete device-level correctness:

- Dashboard and scan-center summaries.
- OpenList browsing, search, file information, directory creation, rename, batch rename, copy, move, remove, upload, and download API calls.
- Duplicate review and evidence/confidence classification.
- Operation queue and operation history.
- Remote inventory and offline metadata index.
- Scan checkpoints, resumable scan state, and scan telemetry.
- Favorites and recent-file/location records.
- Backup history and full/incremental backup and restore logic.
- Account safety classification and account-associated local data.
- Help content and multiple dashboard/library/settings-related UI paths.

Do not rebuild these capabilities from scratch. First verify their implementation, then make focused changes only where a concrete gap is demonstrated.

## 3. Architecture observations

### 3.1 MainActivity concentration

The main UI implementation is heavily concentrated in `MainActivity.kt`. This increases change risk and makes isolated UI testing harder. The safe direction is incremental extraction of cohesive screens/components and presentation logic, preserving existing navigation and behavior. Do not perform a large rewrite or mass move in one change.

### 3.2 Persistence and migrations

`ScanDatabase` uses SQLiteOpenHelper with schema version 17. It creates and evolves multiple tables for media, accounts/sources, favorites, recent items, operations, remote inventory, scan state, automation rules, and backup history.

Any future schema change must:
- include a forward migration from supported existing versions;
- preserve user data;
- have migration tests where feasible;
- avoid destructive fallback migrations.

No database schema or migration was changed during this audit.

### 3.3 OpenList integration

The existing `OpenListApi` contains concrete calls for list/get/mkdir/rename/batch_rename/copy/move/remove/search and upload/download. Future work must follow the existing request/response handling and connection configuration. Do not assume a different API contract or hardcode a new server address.

### 3.4 Network cleartext policy

The audited manifest at this historical ref set `android:usesCleartextTraffic="true"` at application scope. This was a security-hardening candidate, but it could not safely be removed blindly because the deployed OpenList endpoint might use HTTP. This is not a description of the current manifest: the later PR #3 introduced a loopback-only cleartext policy and remote HTTPS enforcement.

Before narrowing this policy:
1. identify the actual supported endpoint schemes and current user configuration;
2. confirm whether local loopback or remote HTTP endpoints are required;
3. design the narrowest compatible Network Security Config/policy;
4. test both supported and rejected cases;
5. document any compatibility impact.

No network policy was changed in this audit.

### 3.5 Existing test coverage

Four unit-test source files were found:
- `AccountSafetyTest.kt`
- `AppLogRedactionTest.kt`
- `ConnectionOriginTest.kt`
- `RemoteSearchSpecTest.kt`

This is a useful baseline, but it does not demonstrate complete coverage of database migrations, backup/restore failure recovery, OpenList repository behavior, or Android UI flows. Do not claim an 80% coverage threshold unless a coverage tool is configured and the measured result supports it.

## 4. Baseline CI evidence

The push workflow for the audited main commit completed successfully:

- Workflow run: [47520964443](https://github.com/SACM871/SAMASSVOD/actions/runs/47520964443)
- Commit: `75917a5b8cfabc01019aeea9bc944e45f00bee2d`
- Job: `Unit tests and debug APK`
- Result: `success`
- Steps included unit tests/debug build and artifact upload.
- Debug artifact ID: `15933535963`
- Artifact expires: 2027-01-04.

This is CI evidence for the audited commit. It is not evidence of installation or runtime QA on a physical device, nor proof that a new commit has passed CI.

## 5. Prompt 0 implementation plan

Proceed in small, reviewable commits on this branch:

1. **Documentation baseline:** keep this audit and the current execution-status page aligned with version 3.3 and the verified CI run.
2. **Build and tooling review:** inspect Gradle/plugin/wrapper configuration and workflow consistency; change build configuration only when a specific issue is reproduced.
3. **Security review:** inspect credential storage, log redaction, connection-origin validation, and cleartext compatibility. Do not change endpoint behavior without tests.
4. **Persistence review:** map schema version 17 migrations and add focused migration/backup recovery tests before changing storage code.
5. **UI extraction plan:** identify cohesive sections inside MainActivity and propose an extraction order; do not refactor the entire activity at once.
6. **Shared UI baseline:** inventory existing design tokens/components and add only missing reusable pieces without changing screen behavior.
7. **Verification:** run the repository's actual Gradle unit-test, lint (if configured), and debug-APK tasks; inspect test reports and APK metadata.
8. **Device QA handoff:** document checks that CI cannot perform, including installation/update compatibility, RTL, theme modes, OpenList live operations, and background behavior.

## 6. Guardrails

- Keep `applicationId`, namespace, version values, signing configuration, and OpenList connection behavior unchanged unless a separately reviewed change is necessary.
- Do not commit secrets, signing keys, tokens, or credentials.
- Do not claim physical-device installation tests unless they were actually run.
- Do not mark an untested feature as complete.
- Merge only after reviewing the diff, confirming CI success and mergeability, and staying within the owner's explicit project-merge authorization; stop for failures, conflicts, secrets, or material risk.

## 7. Audit outcome

The project has a functioning native Android baseline and an existing feature set. Prompt 0 should focus on documentation accuracy, targeted safety/testing improvements, and a staged architecture plan—not a technology migration or wholesale rewrite.

**Current audit status:** inspection and preparation documented; implementation changes are intentionally limited to project documentation in this delivery.
