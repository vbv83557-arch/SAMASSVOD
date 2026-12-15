# SAH-008 — KH-016 تراجع تنظيف إعادة المحاولة الحتمية (SAH-008 — KH-016 deterministic retry cleanup regression)

- **Owner:** Salem (owner-delegated takeover).
- **Source:** KH-016 / PR #177, historical branch retained and untouched.
- **Replacement branch:** `ai/salem/SAH-008-kh016-deterministic-retry-test`
- **Base:** main `6c922f74aea3ea745e277c3bded7f5992a457d42` (includes #171 and #176).
- **Scope:** `OperationQueue.kt`, `OperationQueueTest.kt`, and this Salem report only.

## ملاحظة (Finding)

The accepted KH-016 retry race regression waited for the retry's Completed status, then used `Thread.sleep(200)` to try to ensure the worker had passed its `finally` cleanup before `retry()` returned. The status latch is deterministic, but the sleep is not a proof that cleanup completed.

## الإصلاح (Repair)

- Added an internal test seam emitted only after worker cleanup has removed active context, running/cancelled/paused entries, active key, retry-origin linkage, and the origin's `retryInFlight` guard.
- Replaced the sleep with a `CountDownLatch` that is released by that exact cleanup event.
- The test now asserts both terminal status and completion of `finally` cleanup before `retry()` returns its synchronous EnqueueResult.
- Production queue behavior and public enqueue/retry contracts are unchanged; the hook is null outside tests.

## حدود التحقق (Validation boundary)

- Full diff will be reviewed against current main; no branch or report belonging to Khaled is edited.
- No local Gradle run is claimed.
- Android PR, Android Push, and Dynamic/CodeQL must pass on the exact report-bearing HEAD.
- No schema/migration, database version, user data, package identity, signing, OpenList/auth/session, or RTL behavior changes.
- Prompt 17 live device/SAF/OpenList/playback/install-upgrade/restore remains NOT_RUN.


## تسوية قاعدة CI (CI-base reconciliation)

- This replacement branch is based on main `1934bc77aa715a62f837a688f66c8a18d1c67d6e`, which includes merged SAH-004 / PR #203. The earlier #207 run used the pre-#203 workflow and failed solely on the known MavenArtifactFetcher IOException; the new exact-head CI will use the hardened retry behavior.
- Historical PR #207 and its branch are preserved; no force-push or rewrite.
