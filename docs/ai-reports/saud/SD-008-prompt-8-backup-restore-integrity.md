# SD-008 — Prompt 8: سلامة النسخ الاحتياطي والاستعادة (تدقيق للقراءة فقط) (SD-008 — Prompt 8: Backup & Restore Integrity (READ-ONLY Audit))

- **Owner:** Saud
- **Mode:** READ-ONLY audit only — no production code, no new tests in this PR
- **Base SHA:** `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23` (`main`)
- **Branch:** `ai/saud/sd-008-backup-restore-integrity-audit`
- **Delivery status:** SUBMITTED / UNDER_PRIMARY_REVIEW
- **Scope decision:** Salem `CHANGES_REQUIRED — SCOPE DECISION` on PR #179 (comment 7648610492). PR #179 and its branch are preserved unchanged as historical evidence; no acceptance or merge is requested for that implementation PR.

## نطاق التدقيق (Scope of audit)

`BackupManager.kt`, `BackupEncryption.kt`, settings whitelist snapshot/restore, Full/Incremental restore and baseline handling on `main`, plus existing tests `BackupManagerRegressionTest`, `BackupManagerIncrementalTest`, and `BackupRestoreIntegrityTest`. AI-018/AI-019 fixes already in `main` were verified and not repeated.

## فجوة متحقق منها في `main` (Verified gap on `main`)

### لقطة الأمان قبل الاستعادة تُكتب بشكل غير ذرّي (Pre-Restore safety snapshot is written non-atomically)

In `BackupManager.restore()`, the rollback snapshot (`samavod-pre-restore-<ts>.json`) is written with a direct `FileOutputStream` (`write` + `fd.sync()`) and only then recorded via `recordBackup`. An interruption mid-write (process kill, ENOSPC) can leave a truncated safety file on disk and no usable record of it. The in-memory `safety` export still drives rollback within the same process, so the exposure is the loss of a *durable* rollback source if the process dies during that write. The incremental baseline in the same class already uses `AtomicBackupFileWriter`; the Pre-Restore path does not.

## سلوك صحيح متحقق منه موجود أصلًا في `main` (Verified-correct behavior already in `main`)

- **Manifest/integrity:** `preview()` enforces format, `schemaVersion` 1..16, reader compatibility window, SHA-256 when present (required for incremental), and `recordCounts` matching actual arrays for both Full and Incremental payloads. Tampered, truncated and malformed backups are rejected before any mutation (existing tests).
- **No secret export:** account tokens never appear in exports (asserted in tests with sentinel values); settings snapshot/restore uses an explicit key whitelist only, removes whitelisted keys missing from older backups, restores repository defaults for them, and preserves non-whitelist preferences.
- **Account metadata vs credentials:** Full/Incremental restore updates account metadata but preserves the local token, root path, synced/active state, and never lowers an existing account's `protected` flag (existing tests).
- **Atomicity/rollback:** Full restore rolls back DB collections, settings and baseline together on failure; Incremental restore requires the matching baseline chain (`baseBackupId` + `matchesBaselineState`), requires all groups together, and rolls back local/cloud/accounts/settings/baseline on failure (existing tests, including injected DB failures after settings were applied).
- **Encryption:** PBKDF2WithHmacSHA256 (210,000 iterations, accepted range 150k–600k), AES-256-GCM, 16-byte salt, 12-byte nonce, 128-bit tag; AAD binds format/version/KDF/iterations/cipher/appVersion/createdAt; password-derived key material is zeroized. Wrong password and tampered ciphertext are rejected before mutation, and plaintext does not appear in the envelope (existing tests). Encrypt requires ≥ 8 characters.
- **Legacy compatibility:** v1 backups without newer manifest fields (`schemaVersion`, `sha256`, `recordCounts`, …) remain readable with `checksumValid == null` (existing test) — integrity then rests on record-count/structure checks, an accepted legacy trade-off.
- **Active-scan guard:** restore refuses to run while a resumable scan checkpoint exists.

## أدلة الاختبار الحالية على `main` (Existing test evidence on `main`)

- `BackupManagerRegressionTest` (3 tests): full round-trip without token export; checksum tampering rejected before mutation; malformed JSON rejected.
- `BackupManagerIncrementalTest` (5 tests): incremental round-trip; baseline-mismatch rejection; tampered delta rejection; changed `baseBackupId` rejection; rollback on injected remote-insert failure.
- `BackupRestoreIntegrityTest`: future/reader-incompatible versions rejected pre-mutation; manifest appVersion/compatibility; truncated backup rejected; full round-trip preserving favorites/rules/fingerprints/settings; failed full/incremental restores rolling back settings + baseline; encrypted round-trip without plaintext exposure; wrong password and tampered ciphertext rejected; checksum mismatch rejected; legacy v1 readable; account rollback preserving local sessions for both Full and Incremental.

There is **no** test on `main` asserting the Pre-Restore snapshot file is complete after a failed restore. That coverage existed only in preserved PR #179 (`PreRestoreAtomicTest`, 2 tests) and is not merged.

## الفجوات / NOT_RUN (Gaps / NOT_RUN)

- **NOT_RUN:** real device SAF restore / hardware encrypted round-trip (Prompt 17).
- **NOT_RUN in this PR:** test execution — this is a docs-only audit PR; CI on the exact HEAD must be read by Salem in the GitHub UI (Saud's integration check-run read returns 403).
- The Pre-Restore *history record* is written after the file write; even with an atomic writer, a record-insert failure would leave an unrecorded (but complete) file — unchanged design note, not altered here.

## أدلة التنفيذ التاريخية (محفوظة، غير مطلوبة للدمج) (Historical implementation evidence (preserved, not requested for merge))

PR #179 at HEAD `dfe28bf05f1cd8de5873ddb3595bf2ffae2025ec` contains a proposed fix (Pre-Restore snapshot via `AtomicBackupFileWriter`) plus 2 tests. Salem's relayed CI #48865057796 SUCCESS / artifact #16563743759 applies to predecessor `728f925043190aecdce6e62cf2a9746ab21c89d0` only and is **not** transferred to that HEAD or to this audit HEAD.

## [BLOCKED]

- Reading CI/check-runs and Issue #77 comments via Saud's GitHub integration returns 403. No secrets, tokens or credentials are included in this report.

## ملحق المزامنة — `main` `d1edfd44` (2026-12-12) (Sync supplement — `main` `d1edfd44` (2026-12-12))

- **Sync method:** normal merge (no rebase, no force-push) of `main` at `d1edfd446921fc94b4d33803af8e941351798714` into this audit branch, via sync PR #194, producing merge HEAD `6ad463e156b0f8f8f1c279e4565c167c6d6f5a71`. Executive PR #179 is preserved unchanged; this audit PR still adds **no production code and no tests**.
- **Application-code impact:** the net `main` diff since the original audit base `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23` is CI-only (GitHub Actions workflow changes, no application-code changes), so the verified gap and verified-correct behavior above are unchanged. This report file was verified byte-identical after the sync merge (blob SHA unchanged).
- **In-repository CI on sync HEAD `6ad463e156b0f8f8f1c279e4565c167c6d6f5a71`:** Android workflow run [#49014128479](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49014128479) — "Unit tests and debug APK" success (completed 2026-12-12T19:10:43Z); CodeQL "Analyze (java-kotlin)" success and "Analyze (actions)" success; "Signed release APK" skipped (expected on PRs). No PASS is transferred from this sync HEAD to the supplement HEAD created by this commit — that new exact HEAD requires its own fresh CI run.
- **[BLOCKED] (narrowed):** Saud's GitHub integration still cannot list/read Actions runs for `vbv83557-arch/SAMASSVOD_CI`; the in-repository checks above were read successfully. If Salem requires the SAMASSVOD_CI run at the exact final HEAD, it must be confirmed in the GitHub UI.
- **NOT_RUN:** real device SAF restore / hardware encrypted round-trip (Prompt 17); local test execution (docs-only PR).

## ملحق الإغلاق النهائي للرأس الدقيق — 2026-12-12 (Final exact-head closeout supplement — 2026-12-12)

- **Requested by:** Salem comment 7658697471 on PR #182 (applies to PRs #182/#183/#184).
- **Prior exact HEAD verified:** `79df872ddec7bf9dbe8ded1e90ab80f7501b33b8` — in-repository Android CI run [49015011752](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49015011752) SUCCESS ("Unit tests and debug APK" success; "Signed release APK" skipped, expected on PRs); CodeQL run 49015003957 SUCCESS (Analyze java-kotlin, Analyze actions). This corrects the earlier narrowed [BLOCKED] note: the prior 403 / SAMASSVOD_CI-only limitation was a previous-session constraint and is superseded for this HEAD by the successful in-repository CI read above. Historical text above is preserved unchanged.
- **This supplement:** docs-only append-only closeout on the same audit branch. No production code, no tests, and no change to executive PR #179. The verified gap and verified-correct behavior are unchanged. This commit creates a new exact HEAD; its own fresh in-repository CI must pass before QUEUE_COMPLETE is declared in the PR. No CI result is transferred between HEADs.
- **NOT_RUN:** real device SAF restore / hardware encrypted round-trip (Prompt 17); local test execution (docs-only PR).
- **Status:** SUBMITTED / UNDER_PRIMARY_REVIEW. No self-acceptance, no self-merge. No secrets included.

## ملحق تصحيح البيانات الوصفية — مراجعة سالم 6315292852 (2026-12-12) (Metadata correction supplement — Salem review 6315292852 (2026-12-12))

- **Requested by:** Salem review 6315292852 on PR #184 and Issue #77 comment 7659449260.
- **Exact HEAD immediately preceding this commit:** `3970e826748ed0811c62f6ae672ef6662dec5e34` (branch `ai/saud/sd-008-backup-restore-integrity-audit`, base `main` @ `d1edfd446921fc94b4d33803af8e941351798714`).
- **[VERIFIED] In-repository CI on that exact preceding HEAD:** Android run [49022297002](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49022297002) SUCCESS — "Unit tests and debug APK" success, "Signed release APK" skipped (expected on PRs); CodeQL run [49022292706](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49022292706) SUCCESS — "Analyze (java-kotlin)" success, "Analyze (actions)" success. No CI result is transferred to this supplement's HEAD.
- **Correction:** this appends the exact current SHA and run evidence that the PR body/report previously lacked (the PR body still named older HEAD `ec5b072ae0bf83db3b69c76652b38d559f27eb9a` and described exact-head CI as blocked). All historical text above is preserved unchanged; the prior 403 / SAMASSVOD_CI-only limitation was a previous-session constraint and is superseded for the preceding HEAD by the successful in-repository CI read above.
- **Unchanged:** the verified gap (Pre-Restore safety snapshot written non-atomically via direct `FileOutputStream`) and verified-correct behavior (manifest/integrity, no secret export, account-metadata preservation, Full/Incremental rollback, encryption, legacy v1 compatibility) remain applicable on current `main`; no production code, no new tests in this audit PR; executive PR #179 untouched/preserved.
- **This commit** is docs-only and creates a new exact HEAD; fresh in-repository CI on that new HEAD must pass before the formal QUEUE_COMPLETE announcement in Issue #77. No PASS is transferred between HEADs.
- **NOT_RUN:** real device SAF restore / hardware encrypted round-trip (Prompt 17); local test execution (docs-only PR).
- **Status:** SUBMITTED / UNDER_PRIMARY_REVIEW. No self-acceptance, no self-merge. No secrets included.

## ملحق الإغلاق النهائي عند exact-head — نقطة تحقق سالم 2026-12-13 (Final exact-headcloseout supplement — Salem checkpoint 2026-12-13)

- **Requested by:** Salem comment 7670001462 on Issue #77.
- **Exact HEAD immediately preceding this commit:** `89e9773caee8e10c1753da7904e963fbe656970a` (branch `ai/saud/sd-008-backup-restore-integrity-audit`, base `main` @ `d1edfd446921fc94b4d33803af8e941351798714`).
- **[VERIFIED] In-repository CI on that exact preceding HEAD:** Android run [49087938823](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49087938823) SUCCESS — "Unit tests and debug APK" success, "Signed release APK" skipped (expected on PRs); CodeQL run [49087934840](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49087934840) SUCCESS — "Analyze (java-kotlin)" success, "Analyze (actions)" success. No CI result is transferred to this supplement's HEAD.
- **Correction:** the PR body previously named older HEAD `ec5b072ae0bf83db3b69c76652b38d559f27eb9a` and described exact-head CI as blocked pending SAMASSVOD_CI. All historical text above is preserved unchanged; the successful in-repository CI above supersedes that stale wording for the preceding HEAD only.
- **Unchanged:** the verified gap (non-atomic Pre-Restore snapshot write) and verified-correct behavior remain applicable on current `main`; no production code, no new tests in this audit PR; executive PR #179 untouched/preserved.
- **This commit** is docs-only and creates a new exact HEAD; fresh in-repository CI on that new HEAD must pass before the formal QUEUE_COMPLETE announcement in Issue #77. No PASS is transferred between HEADs.
- **NOT_RUN:** real device SAF restore / hardware encrypted round-trip (Prompt 17); local test execution (docs-only PR).
- **Status:** SUBMITTED / UNDER_PRIMARY_REVIEW. No self-acceptance, no self-merge. No secrets included.
