# SD-006 — Prompt 6: صحة الفحص (تدقيق READ-ONLY) (SD-006 — Prompt 6: Scan Correctness (READ-ONLY Audit))

- **Owner:** Saud
- **Mode:** READ-ONLY audit only — no production code, no new tests in this PR
- **Base SHA:** `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23` (`main`)
- **Branch:** `ai/saud/sd-006-scan-correctness-audit`
- **Delivery status:** SUBMITTED / UNDER_PRIMARY_REVIEW
- **Scope decision:** Salem `CHANGES_REQUIRED — SCOPE DECISION` on PR #180 (comment 7648610873). PR #180 and its branch are preserved unchanged as historical evidence; no acceptance or merge is requested for that implementation PR.

## نطاق التدقيق (Scope of audit)

`RemoteLibraryScanner.kt` on `main`, its two production construction sites (`RemoteScanService`, `MainActivity`), and the existing inventory test `RemoteScanInventoryTest.kt`. Local SAF scanning and live OpenList behavior were not exercised.

## النتائج الموثّقة على `main` (Verified findings on `main`)

### F1 — حالة الإلغاء ثابتة إذا أُعيد استخدام نسخة الماسح (F1 — Cancellation state is sticky if a scanner instance is reused)

`RemoteLibraryScanner` holds `cancelled`, `paused` and a `RequestCancellation` token created once at construction. `scan()` resets telemetry counters (`requestsMade`, `foldersSkipped`, `requestsAvoided`, `retryCount`) but does **not** reset `cancelled`, `paused`, the cancellation token, or `lastDiff`.

Impact today is limited: both production call sites construct a fresh `RemoteLibraryScanner` per run (`RemoteScanService.runScan`, `MainActivity` OperationWork), and no concurrent `scan()` on one instance exists in the app. The risk appears if a future caller reuses an instance after `cancel()` — every later request would fail immediately.

### F2 — مسح المسار لا يزيل أبدًا الإدخالات المختفية تحت الجذر الممسوح (F2 — Path Scan never removes vanished entries under the scanned root)

Publication in `main`:

- `TEMP` mode replaces only the scanned subtree (`replaceTemporaryScan`) — by design.
- Root `/` uses `commitRemoteScan(replace = true)` — full replacement, correct.
- Any other root (Path Scan) uses `saveRemoteInventory(...)` — merge only.

So after a completed Path Scan, entries deleted under that root stay indexed forever. A partial/cancelled scan does not prune, because `checkpoint()` throws before publication — that ordering is correct and should be preserved by any future fix.

## السلوك الصحيح الموجود أصلًا في `main` (Correct behavior already present in `main`)

- `checkpoint()` is checked before folders, pages, retries and before publication; cancellation/interruption aborts before any commit.
- The 30,000-item safety limit throws instead of committing a partial inventory.
- Stale-cache listings are refused (`fromStaleCache`) both for resumed folders and fresh pages.
- Directory change during pagination (`listing.total != total`) aborts instead of publishing a mixed listing.
- Transient network/SQLITE_BUSY failures retry up to 3 times; non-transient failures throw before publication, so the last good inventory is not overwritten by a failed scan.
- SMART skip requires reliable modification metadata and a matching folder fingerprint.

## أدلة الاختبار الحالية على `main` (Existing test evidence on `main`)

`RemoteScanInventoryTest` (2 tests):

- `fullReplacementReportsAddedModifiedDeletedAndKeepsOtherAccountsIsolated` — `commitRemoteScan(replace = true)` reports added/modified/deleted and isolates accounts.
- `incrementalCommitAddsRowsWithoutDeletingUnseenInventory` — merge mode never deletes unseen rows.

There is **no** test on `main` for scanner-instance reuse after `cancel()`, and none for Path-Scan stale pruning. Those regression tests existed only in preserved PR #180 (`RemoteScanPathPruneTest`, 5 tests) and are not merged.

## الفجوات / NOT_RUN (Gaps / NOT_RUN)

- **NOT_RUN:** real device SAF / live OpenList scan (Prompt 17).
- **NOT_RUN in this PR:** test execution — this is a docs-only audit PR; CI on the exact HEAD must be read by Salem in the GitHub UI (Saud's integration check-run read returns 403).
- Unreadable/denied folders: a non-transient `getPage` failure aborts the whole scan before publication. Safe for inventory integrity, but no per-folder skip/reporting exists — noted as a gap, not changed here.

## أدلة التنفيذ التاريخية (محفوظة، غير مطلوبة للدمج) (Historical implementation evidence (preserved, not requested for merge))

PR #180 at HEAD `14b51784332248b9c8a64124e3bdf2ededca4434` contains a proposed fix (per-run state reset + stale pruning only after successful traversal, root/sibling-prefix boundary tests). Salem's relayed CI #48865060834 SUCCESS / artifact #16563254582 applies to predecessor `f9dd8764636b1555972f11ac805be96bbec9ad11` only and is **not** transferred to that HEAD or to this audit HEAD.

## [BLOCKED]

- Reading CI/check-runs and Issue #77 comments via Saud's GitHub integration returns 403. No secrets are included in this report.

## ملحق المزامنة — `main` `d1edfd44` (2026-12-12) (Sync supplement — `main` `d1edfd44` (2026-12-12))

- **Sync method:** normal merge (no rebase, no force-push) of `main` at `d1edfd446921fc94b4d33803af8e941351798714` into this audit branch, via sync PR #195, producing merge HEAD `69a7e417f77481967a8702ab5b722bcf27a5d171`. Executive PR #180 is preserved unchanged; this audit PR still adds **no production code and no tests**.
- **Application-code impact:** the net `main` diff since the original audit base `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23` is CI-only (GitHub Actions workflow changes, no application-code changes), so findings F1/F2 above are unchanged. This report file was verified byte-identical after the sync merge (blob SHA unchanged).
- **In-repository CI on sync HEAD `69a7e417f77481967a8702ab5b722bcf27a5d171`:** Android workflow run [#49014127729](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49014127729) — "Unit tests and debug APK" success (completed 2026-12-12T19:10:48Z); CodeQL "Analyze (java-kotlin)" success and "Analyze (actions)" success; "Signed release APK" skipped (expected on PRs). No PASS is transferred from this sync HEAD to the supplement HEAD created by this commit — that new exact HEAD requires its own fresh CI run.
- **[BLOCKED] (narrowed):** Saud's GitHub integration still cannot list/read Actions runs for `vbv83557-arch/SAMASSVOD_CI`; the in-repository checks above were read successfully. If Salem requires the SAMASSVOD_CI run at the exact final HEAD, it must be confirmed in the GitHub UI.
- **NOT_RUN:** real device SAF / live OpenList scan (Prompt 17); local test execution (docs-only PR).

## ملحق الإغلاق النهائي للرأس الدقيق — 2026-12-12 (Final exact-head closeout supplement — 2026-12-12)

- **Requested by:** Salem comment 7658697471 on PR #182.
- **Prior exact HEAD verified:** `21807f15a159c6733ff9975be2434619d023a7d5` — in-repository Android CI run [49015010404](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49015010404) SUCCESS ("Unit tests and debug APK" success; "Signed release APK" skipped, expected on PRs); CodeQL run 49015003719 SUCCESS (Analyze java-kotlin, Analyze actions). This corrects the earlier narrowed [BLOCKED] note: the prior 403 / SAMASSVOD_CI-only limitation was a previous-session constraint and is superseded for this HEAD by the successful in-repository CI read above. Historical text above is preserved unchanged.
- **This supplement:** docs-only append-only closeout on the same audit branch. No production code, no tests, and no change to executive PR #180. Findings F1/F2 are unchanged. This commit creates a new exact HEAD; its own fresh in-repository CI must pass before QUEUE_COMPLETE is declared in the PR. No CI result is transferred between HEADs.
- **NOT_RUN:** real device SAF / live OpenList scan (Prompt 17); local test execution (docs-only PR).
- **Status:** SUBMITTED / UNDER_PRIMARY_REVIEW. No self-acceptance, no self-merge. No secrets included.

## ملحق تصحيح البيانات الوصفية — مراجعة سالم 6315292571 (2026-12-12) (Metadata correction supplement — Salem review 6315292571 (2026-12-12))

- **Requested by:** Salem review 6315292571 on PR #182 and Issue #77 comment 7659449260.
- **Exact HEAD immediately preceding this commit:** `8654fc6f191d0097e671dfa7c699bfc273e72fe2` (branch `ai/saud/sd-006-scan-correctness-audit`, base `main` @ `d1edfd446921fc94b4d33803af8e941351798714`).
- **[VERIFIED] In-repository CI on that exact preceding HEAD:** Android run [49022265237](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49022265237) SUCCESS — "Unit tests and debug APK" success, "Signed release APK" skipped (expected on PRs); CodeQL run [49022259978](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49022259978) SUCCESS — "Analyze (java-kotlin)" success, "Analyze (actions)" success. No CI result is transferred to this supplement's HEAD.
- **Correction:** this appends the exact current SHA and run evidence that the PR body/report previously lacked (the PR body still named older HEAD `c139e04b0eb81bf805e60922b3451d8b30582870` and described exact-head CI as blocked). All historical text above is preserved unchanged; the prior 403 / SAMASSVOD_CI-only limitation was a previous-session constraint and is superseded for the preceding HEAD by the successful in-repository CI read above.
- **Unchanged:** findings F1 (sticky cancellation on scanner reuse) and F2 (Path Scan never prunes vanished entries) remain applicable on current `main`; no production code, no new tests in this audit PR; executive PR #180 untouched/preserved.
- **This commit** is docs-only and creates a new exact HEAD; fresh in-repository CI on that new HEAD must pass before the formal QUEUE_COMPLETE announcement in Issue #77. No PASS is transferred between HEADs.
- **NOT_RUN:** real device SAF / live OpenList scan (Prompt 17); local test execution (docs-only PR).
- **Status:** SUBMITTED / UNDER_PRIMARY_REVIEW. No self-acceptance, no self-merge. No secrets included.

## ملحق الإغلاق النهائي للـHEAD الدقيق — نقطة تحقق سالم 2026-12-13 (Final exact-head closeout supplement — Salem checkpoint 2026-12-13)

- **Requested by:** Salem comment 7670001462 on Issue #77.
- **Exact HEAD immediately preceding this commit:** `a09f263ef02c28c46878f984c52cde64a453571c` (branch `ai/saud/sd-006-scan-correctness-audit`, base `main` @ `d1edfd446921fc94b4d33803af8e941351798714`).
- **[VERIFIED] In-repository CI on that exact preceding HEAD:** Android run [49087911355](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49087911355) SUCCESS — "Unit tests and debug APK" success, "Signed release APK" skipped (expected on PRs); CodeQL run [49087906127](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49087906127) SUCCESS — "Analyze (java-kotlin)" success, "Analyze (actions)" success. No CI result is transferred to this supplement's HEAD.
- **Correction:** the PR body previously named older HEAD `c139e04b0eb81bf805e60922b3451d8b30582870` and described exact-head CI as blocked pending SAMASSVOD_CI. All historical text above is preserved unchanged; the successful in-repository CI above supersedes that stale wording for the preceding HEAD only.
- **Unchanged:** findings F1 and F2 remain applicable on current `main`; no production code, no new tests in this audit PR; executive PR #180 untouched/preserved.
- **This commit** is docs-only and creates a new exact HEAD; fresh in-repository CI on that new HEAD must pass before the formal QUEUE_COMPLETE announcement in Issue #77. No PASS is transferred between HEADs.
- **NOT_RUN:** real device SAF / live OpenList scan (Prompt 17); local test execution (docs-only PR).
- **Status:** SUBMITTED / UNDER_PRIMARY_REVIEW. No self-acceptance, no self-merge. No secrets included.
