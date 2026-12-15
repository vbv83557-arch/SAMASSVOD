# SD-006 — إصلاح صحة المسح عن بُعد (SD-006 — Remote Scan Correctness Fix)

- **Owner:** Buffy (assigned by the repository owner in chat, 2026-12-13)
- **Mode:** Production fix + regression tests
- **Base SHA:** `b7b1e70d73ba2af383fd479cef593a0d83f70a2a` (`main`)
- **Branch:** `ai/buffy/sd-006-path-scan-prune`
- **Source findings:** `docs/ai-reports/saud/SD-006-prompt-6-scan-correctness.md` (audit PR #182)
- **Delivery status:** SUBMITTED / CI PENDING

## الملاحظات المُصلحة (Findings fixed)

### F1 — حالة الإلغاء كانت ثابتة عند إعادة استخدام نسخة الماسح (F1 — Cancellation state was sticky when a scanner instance is reused)
`scan()` now resets `cancelled`, `paused`, `lastDiff` and installs a fresh `RequestCancellation`
token at the start of every run. A scanner reused after `cancel()` works again instead of failing
every request.

### F2 — فحص المسار لم يُزل قط الإدخالات المختفية (F2 — Path Scan never removed vanished entries)
For a Path Scan (`root != "/"`, mode other than `TEMP`) the publish step now computes the paths
under the scanned root that the completed traversal no longer reports, saves the new inventory,
then deletes only those paths. Publishing still happens after the full traversal, so a cancelled
or failed scan prunes nothing.

`staleInventoryPaths` uses a `/`-bounded prefix, so `/Movies2` is not treated as under `/Movies`,
and the scanned root row itself is never marked stale.

## الملفات المعدّلة (Files changed)

- `app/src/main/java/com/samavod/vod/RemoteLibraryScanner.kt`
- `app/src/test/java/com/samavod/vod/RemoteScanPathPruneTest.kt`

## الاختبارات المضافة (Tests added)

- `stalePathsUnderScannedRootAreReturned`
- `trailingSlashRootBehavesTheSame`
- `rootDirectoryRowItselfIsNeverTreatedAsStale`
- `siblingPathWithSharedNamePrefixIsNotTreatedAsUnderRoot`
- `pathScanPublishRemovesOnlyStalePathsUnderRoot`

## التحقق (Verification)

- **NOT_RUN locally:** no Gradle wrapper and no JDK in the checkout, so no local compile or test run.
- **PENDING:** exact-head Android CI on this branch.
- **NOT_RUN:** live OpenList scan (Prompt 17).

Unchanged on purpose: TEMP subtree replacement, root `/` full replacement, cancellation before
publication, the 30,000-item safety limit, stale-cache refusal, and SMART fingerprints.

## [مُقدَّم] متابعة مراجعة سالم: سباق الإلغاء/الإيقاف المؤقت واختبارات الفحص/النشر الحقيقية — 2026-12-13 ([SUBMITTED] Salem review follow-up: cancel/pause race and real scan/publish tests — 2026-12-13)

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

## [مُقدَّم] متابعة مراجعة سالم: سباق الإلغاء وتغطية مسار النشر الحقيقي — 2026-12-13 ([SUBMITTED] Salem review follow-up: cancel race and real publish-path coverage — 2026-12-13)

[SALEM → BUFFY] في PR #201 (تعليق `7674151619`) طلب Salem نقطتين: إغلاق سباق إلغاء يقع بين نشر `activeScanner` وبدء `scan()`، وإثبات أن مسار النشر الفعلي يزيل الصفوف الزائلة ولا يحذف عند الإلغاء أو الفشل، لا مجرد حساب helper ثم استدعاء الحذف يدوياً في الاختبار.

### 1) سباق الإلغاء
- `cancel()` يزيد عدّاداً رتيباً `cancelRequests` قبل ضبط `cancelled` وإلغاء الرمز.
- بداية كل تشغيل تأخذ `entryCancelCount`، ثم تعيد ضبط الحالة داخل `stateLock`.
- إن تحرك العدّاد أثناء الإعادة، تُستعاد الحالة `cancelled` ويُلغى الرمز الجديد، ثم يُرمى `InterruptedException` قبل فتح أي checkpoint أو كتابة أي صف، فلا يبدأ تشغيل أُلغي ثم ينشر.
- `afterRunStateReset` خطاف اختبار فقط يعمل داخل حدود الإعادة لتحديد لحظة الوصول بدقة.

### 2) اختبار مسار النشر الفعلي
`RemoteScanPathPruneTest` أصبح يستدعي `RemoteLibraryScanner.scan()` الحقيقي فوق `ScanDatabase` حقيقي (Robolectric)، مع `listPage` محقون بدل الشبكة:

- `pathScanPublishesTheTraversalAndPrunesOnlyInsideRoot` — الفحص الكامل ينشر الصفوف ويحذف الزائل داخل الجذر فقط، ويترك `/Other` سليماً.
- `cancelledTraversalDoesNotPublishOrPrune` — الإلغاء أثناء الجلب لا ينشر ولا يحذف، والفهرس يبقى كما هو.
- `cancelThatLandsAtRunStartIsNotSwallowedByTheStateReset` — إلغاء يصل عند بداية التشغيل لا يُمحى، ولا تقرير تقدّم ولا صفوف جديدة.
- `cancelReleasesAWorkerThatIsPausedMidRun` — الإلغاء يحرر عاملاً متوقفاً في المنتصف.
- اختبارات `staleInventoryPaths` النقية تبقى كما هي (بادئة بشرطة، صف الجذر، sibling).

### 3) الحدود
- `listPage` وسيط اختياري رابع بقيمة افتراضية `repository::list`، فبقي `RemoteLibraryScanner(accountUrl, repository, db)` في `MainActivity` و`RemoteScanService` بلا تغيير.
- لا تغيير في المخطط أو الواجهة أو التوقيع أو RTL/اللغتين.
- Android CI وCodeQL على exact final HEAD في وصف PR #201. فحص OpenList حي وجهاز فعلي يبقى NOT_RUN حتى Prompt 17.

---

## ملحق — إغلاق finding سالم على نافذة النشر/البداية (2026-12-13)

**الملاحظة (تعليق سالم 7678106083 على HEAD `792aba52`):** الخدمة تنشر `activeScanner` ثم تستدعي `scan()`. إذا وصل `ACTION_CANCEL` بعد النشر وقبل أخذ snapshot في `scan()`، كان العداد يُقرأ بعد الزيادة ثم يُصفَّر الحالة، فيبدأ الفحص رغم الإلغاء. وإذا وصل قبل تعيين `activeScanner` لم تكن الخدمة تحتفظ بطلب معلّق. الاختبار السابق يحقن الإلغاء من `afterRunStateReset` أي بعد الـsnapshot، فلا يغطي النافذة.

**الإصلاح:**
1. `RemoteLibraryScanner.beginRun()` جديد: يهيّئ حالة الـrun ويأخذ generation الإلغاء (`cancelRequests`) **قبل** إتاحة الـscanner للتحكم الخارجي. الـreset انتقل من `scan()` إلى هذه النقطة.
2. `scan()` يستخدم الـgeneration المُهيّأ إن وُجد، ويعتبر أي زيادة في `cancelRequests` بعد هذا الـsnapshot إلغاءً للـrun: يرمي `InterruptedException` **قبل** `beginRemoteScanCheckpoint` وقبل أي طلب صفحة أو نشر progress. سلوك الاستدعاء المباشر (بلا `beginRun`) يبقى كما كان.
3. `RemoteScanService` صار يحمي تعيين `activeScanner` بقفل `scannerLock` ويحتفظ بطلب `pendingCancel`/`pendingPause` إن وصل قبل النشر، ثم يطبّقه على الـrun الجديد بعد التعيين. الطلب لا يتسرب إلى run تالٍ (يُصفَّر في `finally`).
4. `pause` قبل `scan()` لم يبقَ يُمحى بـreset، لأن الـreset صار قبل النشر.

**الاختبارات الحتمية الجديدة:**
- `cancelThatLandsAfterPublishBeforeScanIsNotSwallowedByTheStateReset` — `beginRun()` ثم `cancel()` ثم `scan()`: إلغاء، صفر طلبات صفحات، صفر checkpoint لـrunId، لا progress، ولا صفوف مخزّنة.
- `pauseThatLandsAfterPublishBeforeScanIsNotErasedByTheStateReset` — `beginRun()` ثم `pause(true)` ثم `scan()` في عامل: صفر طلبات صفحات والعامل محتفظ بالـrun، وبعد `pause(false)` يكتمل ويصل للشبكة.

**حدود:** لا JDK ولا Gradle في الـSandbox ⇒ لا بناء محلي ولا أدّعي نتيجة. Android CI وCodeQL على exact final HEAD يُسجَّلان في وصف PR #201 وتعليق التسليم. جهاز/SAF/OpenList حي: NOT_RUN حتى Prompt 17.

---

## ملحق 2 — إغلاق finding سالم (CHANGES_REQUIRED: اختبارات مسارات الخدمة وتحكّم pause الحتمي)

- **التعليق المرجعي:** 7679413197 — «pendingCancel/pendingPause service paths تحتاج اختبارات حتمية، واختبار pause الحالي يعتمد sleep/isAlive».
- **التشخيص:** كان منطق `pendingCancel`/`pendingPause`/`scannerLock` مكتوباً **داخل** `RemoteScanService.onStartCommand` و`runScan`، فلا يمكن اختباره إلا بتشغيل خدمة Android وانتظار خيوط. والاختباران اللذان يغطيان pause كانا يستخدمان `Thread.sleep(400)` و`Thread.sleep(150)` قبل قراءة `isAlive`، وهذا يعتمد على الزمن لا على حالة يمكن ملاحظتها.
- **الإصلاح (استخراج آلة الحالة):**
  1. ملف إنتاجي جديد `ScanControlGate.kt`: المالك الوحيد لـ`pendingCancel`، `pendingPause`، والقفل. واجهته `pause()` / `resume()` / `cancel()` / `attach(scanner)` / `detach()`، كلها متزامنة وتعيد ما إذا كان الطلب وصل إلى تشغيل حي.
  2. `RemoteScanService` صار يفوّض كل قرار إلى الـgate: `ACTION_PAUSE/RESUME/CANCEL` تنادي `control.pause()/resume()/cancel()`، و`runScan` ينادي `control.attach(scanner)` بعد `beginRun()`، و`finally` ينادي `control.detach()`. لا نسخة ثانية من الحالة داخل الخدمة.
  3. `RemoteLibraryScanner` أضاف خطّاف اختبار `onPauseWait` (نمط `afterRunStateReset` الموجود) يُطلَق مرة واحدة عند دخول `checkpoint()` في الانتظار، و`isPaused` للقراءة فقط.
- **الاختبارات الحتمية الجديدة** (`RemoteScanServiceControlTest`، 7 اختبارات، بلا خيوط ولا sleep في مسارات التحكم):
  - `pauseThatLandsBeforeTheRunIsPublishedIsAppliedToIt`
  - `cancelThatLandsBeforeTheRunIsPublishedCancelsItOnAttach`
  - `resumeBeforePublishClearsTheQueuedPause`
  - `requestsAfterAttachReachTheLiveScanner`
  - `detachDropsRequestsThatBelongedToTheFinishedRun`
  - `controlBeforeAnyRunIsPreparedKeepsOnlyTheLastPauseDecision`
  - `cancelReleasesAWorkerParkedInThePausedWait` (بديل الاختبار المعتمد على sleep، الإشارة الآن `onPauseWait` + `CountDownLatch`)
- **تنظيف الاختبار القديم:** `RemoteScanPathPruneTest` صار **بلا أي `Thread.sleep`**؛ اختبار pause بعد النشر يستخدم `onPauseWait` + `CountDownLatch.await(10s)` بدل `Thread.sleep(400)`، واختبار cancel-while-paused المكرر أُزيل لأنه انتقل إلى الملف الجديد بصيغة حتمية.
- **لم يتغيّر:** سلوك المستخدم النهائي للخدمة، ونصوص الحالة في قاعدة البيانات، وترتيب `beginRun()` قبل النشر، وحارس `cancelRequests`، والـprune داخل الجذر.
- **الحالة:** SUBMITTED — لا قبول ولا دمج مني؛ القرار لسالم.
- **NOT_RUN:** لا JDK/Gradle محلياً؛ التحقق عبر CI على exact final HEAD. جهاز، SAF حي، OpenList حي، playback، install/upgrade/restore: NOT_RUN حتى Prompt 17.


---

## ملحق مزامنة main ومطابقة الرأس — SD-006 / 2026-12-14

- Production main عند المزامنة: `668ec83928a0dcf7e522b9e0d98eae6942281d70`.
- تمت مزامنة main بدمج عادي إلى فرع المهمة؛ لم يتغير كود SD-006 أو الاختبارات الوظيفية. فحوص CI السابقة تسبق هذا الرأس ولا تُعد دليلاً للرأس الجديد.
- Merge/sync commit: `258b626b44f3fa84abc61f2e96a9a1ada6b6ea58`.
- CI على report-bearing HEAD الناتج: PENDING وقت كتابة هذا الملحق؛ لا PASS مدعى.
- لا rebase أو force-push أو حذف لفروع/تقارير تاريخية. الحالة تبقى SUBMITTED/UNDER_PRIMARY_REVIEW بحسب قرار سالم السابق.

## إصلاح تولّي سالم المؤقت — 2026-12-14 (Salem temporary-takeover repair — 2026-12-14)

- Added `ScanDatabase.commitRemotePathScan`, which atomically publishes a completed Path Scan's remote_inventory rows, per-item fingerprints and folder fingerprints in one SQLite transaction.
- The transaction removes stale item/folder fingerprints only within the scanned root, retains the root directory row and all records outside that root, and rejects checkpoint data outside the requested root.
- `RemoteLibraryScanner.scan` now passes the completed checkpoint's folder fingerprints to this commit method instead of saving inventory and pruning rows separately; it also records the resulting InventoryDiff.
- Added a regression covering changed nested content under an unchanged direct folder entry, verifies the nested folder fingerprint is replaced, and proves a subsequent SMART scan reuses the current subtree without requesting the nested directory. Added a second test proving orphaned fingerprints are removed only under the target root.
- Exact report-bearing HEAD: pending CI-triggered commit result below. Android PR/Push and CodeQL have not yet been re-run on this report-bearing HEAD.
- No schema migration or database version change was introduced. Local Gradle was not run; no local test success is claimed. Prompt 17 live SAF/OpenList remains NOT_RUN.

## مطابقة سالم لـCI للـHEAD الدقيق — 2026-12-14 (Salem exact-head CI reconciliation — 2026-12-14)

- Exact implementation/report HEAD `956b32c191264352fd8516c1ffdc1ab15e3cc323` completed all required automated checks:
  - Android PR run #49249271655: SUCCESS.
  - Android Push run #49249261178: SUCCESS.
  - Dynamic/CodeQL run #49249261606: SUCCESS.
  - Signed Release: SKIPPED by PR workflow policy.
- The checks above all target the same exact HEAD. They validate the CI build/test scope only; they do not represent live OpenList/SAF or physical-device QA.
- This reconciliation creates a new report-bearing commit; fresh exact-head CI is required for that resulting HEAD. No PASS is claimed for the new report-bearing HEAD until those runs complete.
- Review disposition: implementation diff and regression tests reviewed; awaiting fresh exact-head CI on the report-bearing commit. No merge performed.


---

## معالجة سالم المفوّضة من المالك — مطابقة main الحالي وتغطية مسارات الفشل (2026-12-14) (Salem owner-delegated remediation — current-main reconciliation and failure-path coverage (2026-12-14))

- **Authority:** The repository owner explicitly delegated Salem to remediate PR #201 and PR #209. This is limited to these two PRs and their directly related reports/metadata.
- **Current production main synchronized:** `1ad2a863bebfdd3d4433cb289259f26b1946b9b5`.
- **Normal merge-only synchronization:** PR #210 merged `1838ab97a7ad5a0697141c353175529a6195f0e4` into this task branch at `e6af6c19b9299e36009fe7b4ac36750483063a5d`; after PR #209 was merged to main, PR #211 merged the resulting current main at `1ad2a863bebfdd3d4433cb289259f26b1946b9b5` into this task branch at `707435af75d8b1176290f3bca031112fc023406c`. Both were ordinary merge commits. No rebase or force-push was used.
- **Additional regression coverage:** `RemoteScanPathPruneTest` now verifies that a traversal failure after partial checkpoint collection leaves the previously published inventory and root/sibling folder fingerprints unchanged. It also verifies that the database publication API rejects checkpoint rows outside the requested root without mutating inventory or fingerprints. The earlier helper-only test was replaced; the real scanner success/cancellation tests remain.
- **Data-safety review:** Path Scan publication remains one SQLite transaction for inventory and item/folder fingerprints. It retains the scanned root row, preserves sibling roots, removes stale/orphan fingerprints only within the selected root, and rejects out-of-root checkpoint content. No schema version or migration change was made.
- **Compatibility review:** No change to applicationId, namespace, signing, version, OpenList API/auth/session, account credentials, or persisted user-data formats. The current task diff remains limited to the seven SD-006 files.
- **Local verification:** NOT_RUN; no local Gradle/JDK test result is claimed. The exact report-bearing HEAD is verified through the Android PR + Push and Dynamic/CodeQL checks linked in PR #201 after this append-only report update.
- **Live verification:** Physical Android device, live SAF provider, live OpenList/auth/session, playback, install/upgrade, and real backup/restore remain NOT_RUN until Prompt 17.
- **Disposition:** No self-acceptance and no merge by the implementer. Salem retains the independent final review and merge decision.
