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

## [SUBMITTED] Salem review follow-up: cancel/pause race and real scan/publish tests — 2026-12-13

[SALEM → BUFFY] طلب Salem في #77 (تعليق 7674607594) إصلاح سباق cancel/pause وإضافة اختبارات لمسار scan/publish الفعلي.

سباق الإلغاء:

- `scan()` كان يصفّر `cancelled` ويستبدل `requestCancellation` في بداية كل تشغيل. فأي `cancel()` يصل في تلك اللحظة كان يُمسح، ويُستأنف الفحص كأن المستخدم لم يطلب الإلغاء. وكان `cancel()` قد يلغي رمز الطلب القديم بعد الاستبدال، فلا يوقف الطلب الجاري.
- الإصلاح: عدّاد `cancelRequests` تصاعدي. `cancel()` يزيده أولاً ثم يضع العلامة ويلغي الرمز. بداية التشغيل تأخذ لقطة العداد قبل التصفير داخل `stateLock`، وتقارنها بعده: إن تحرّك العداد يُعاد الإلغاء على الرمز الجديد. ثم يُرفض التشغيل قبل فتح checkpoint إذا كان ملغى، فلا يبقى checkpoint بلا نشر.
- `pause(true)` أثناء الطلب يعمل كما كان: `checkpoint()` ينتظر الإلغاء ويخرج فور وصوله، من دون deadlock.

منفذ الاختبار والإنتاج:

- أُضيف `listPage` كوسيط اختياري رابع بقيمة افتراضية `repository::list`، فبقي `RemoteLibraryScanner(accountUrl, repository, db)` في `MainActivity` و`RemoteScanService` كما هو.
- أُضيف hook داخلي `afterRunStateReset` (اختبار فقط) لتحديد لحظة الإلغاء المتزامن بدقة.

اختبارات مسار scan/publish الحقيقي في `RemoteScanPathPruneTest` (Robolectric + `ScanDatabase` حقيقي):

- `pathScanPublishesTheTraversalAndPrunesOnlyInsideRoot` — الفحص الكامل ينشر ويحذف الصفوف الزائلة داخل الجذر فقط، ويترك `/Other` سليماً.
- `cancelledTraversalDoesNotPublishOrPrune` — الإلغاء أثناء الجلب لا ينشر ولا يحذف، والفهرس يبقى كما هو.
- `cancelThatLandsAtRunStartIsNotSwallowedByTheStateReset` — الإلغاء عند بداية التشغيل ينجو من التصفير، ولا تقرير تقدّم ولا صفوف جديدة.
- `cancelReleasesAWorkerThatIsPausedMidRun` — عامل متوقف مؤقتاً يتحرر بالإلغاء ويبلّغ الإلغاء.

حدود المهمة لم تتغير: لا تغيير في DB/schema أو OpenList/auth أو الواجهة. لا بناء محلي (لا JDK/Gradle)؛ Android CI وCodeQL على exact HEAD في وصف PR #201. اختبار OpenList حي وSAF وscan على جهاز يبقى NOT_RUN حتى Prompt 17.
