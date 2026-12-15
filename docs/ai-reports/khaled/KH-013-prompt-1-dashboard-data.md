# KH-013 — Prompt 1: تجميع بيانات لوحة التحكم (KH-013 — Prompt 1: Dashboard data aggregation)

## الحالة (Status)

SUBMITTED

## النسخة المراجعة (Reviewed revision)

- Original base SHA: `3be0aebb24138d923d5f5df991b2d7d2de3e9b99`
- Synchronized main SHA merged normally: `517b0ed728014fe754e48c53efd85c2adda0bb53` (`Merge AI-030 isolated File Manager UI presentation`)
- Normal merge commit: `6eb11e18cffbdd618164d5efa999f974e97b4243` (`Merge current main into KH-013`)
- Branch: `ai/khaled/prompt-1-dashboard-data`
- Scope: عقد وتجميع بيانات Dashboard واختبارات JVM فقط
- Owner: Khaled

## الملخص التنفيذي (Executive summary)

أضيف عقد بيانات مستقل للـDashboard يميز حالات الحساب والجلسة والفهرس والملفات والعمليات والتخزين. يعتمد العقد على قيم يمررها مصدر التطبيق ولا يولد أرقاماً أو سعة خادم غير موجودة.

يعالج العقد فجوة `TEMP` بتوفير `hasSuccessfulIndex` و`lastIndexedAtMillis` كمدخلين منفصلين. وجود سجل scan عابر لا يكفي لإثبات توفر فهرس صالح.

لم يتغير `MainActivity.kt` أو `ScanDatabase.kt` أو أي ملف UI. نقطة الربط مع الواجهة مخصصة لـAI-029 وفق قرار سالم في Issue #77.

## الملفات المعدّلة (Files changed)

- `app/src/main/java/com/samavod/vod/DashboardData.kt`
- `app/src/test/java/com/samavod/vod/DashboardDataTest.kt`
- `docs/ai-reports/khaled/KH-013-prompt-1-dashboard-data.md`

## العقد المنفّذ (Implemented contract)

`DashboardDataBuilder` ينتج نموذجاً immutable يتضمن:

- `DashboardAccountState`: لا حسابات، حسابات بلا حساب نشط، أو حساب نشط بمعرفه وعنوانه واسمه.
- `savedAccountCount` و`savedAccountIds`: عدد ومعرفات العناصر في قائمة `accounts` نفسها التي تدخل `build()`، دون إعادة استعلام أو مصدر ثانٍ. القائمة الفارغة تعطي `0` و`[]`، وتحافظ القائمة غير الفارغة على العدد والمعرفات كما وردت من المصدر.
- `DashboardSessionState`: Connected وConnecting وOffline وSessionExpired وError.
- `DashboardIndexState`: Empty وIndexing وUpToDate وStale وFailed وOffline.
- `DashboardFilesState`: Empty وUnavailable وReady مع file count وfolder count وindexed bytes.
- `DashboardOperationsState`: ملخص عددي مستقل يحفظ `runningCount` و`waitingCount` و`pausedCount` و`failedCount` و`completedCount`. Running فقط هو active، Waiting وPaused لا يندمجان معه، وCompleted يضم Completed وRetried. Cancelled لا يدخل أي عداد.
- `DashboardStorageState`: Unavailable عند غياب `indexedBytes`، أو NoIndexedStorage عند صفر بايت، أو IndexedStorage عند قيمة موجبة. لا توجد quota أو capacity غير مسندة إلى مصدر.

ترتيب أولوية حالات الفهرس هو Offline ثم Indexing ثم Failed ثم Empty عند غياب فهرسة ناجحة، وبعدها freshness بحسب `staleAfterMillis`. ملخص العمليات لا يستخدم أولوية تسقط الحالات؛ يحفظ كل عداد مستقلاً لدعم المجموعات المختلطة.

## تعيين المصادر وحدود التكامل (Source mapping and integration boundary)

هذا الإصدار يقدم contract وpure builder فقط. لم ينفذ production aggregation أو wiring داخل `MainActivity.kt`. مصادر التطبيق التي يجب أن يغذي بها integration task العقد هي:

| Contract input | المصدر الفعلي | ملاحظة الصدق |
|---|---|---|
| Accounts | `AccountRepository.all()`، مع تحديد active من بيانات الحساب و`activeUrl` | `savedAccountCount` و`savedAccountIds` مشتقان مباشرة من نفس قائمة `accounts`؛ لا يُخترع حساب أو معرف أو حساب نشط |
| Session | `ConnectionState` و`remoteError` عبر `DashboardConnectionPresentation.resolve` | يحافظ على Connected/Connecting/Offline/SessionExpired/Error |
| Index | `ScanDatabase.lastIndexedScan(account)` و`hasSuccessfulIndexedScan(account)` و`lastSuccessfulIndexedScan(account)`، مع قراءة حالة scan الفعلية قبل تعيين `indexing` | لا تستخدم `lastScan()` لإثبات فهرسة ناجحة؛ يجب استبعاد TEMP. `hasActiveScan(account)` تشمل Running وPaused وInterrupted، ولذلك لا تساوي actively indexing |
| Files | `db.count() + db.remoteFileCount()` و`db.remoteFolderCount()` | بيانات فهرس محلية/سحابية، وليست quota |
| Indexed storage | `db.totalRemoteSizeAll() + db.items().sumOf { it.size }` | indexed metadata فقط، وليست server capacity |
| Operations | `db.tasks()` | يطابق ملخص `OperationsCenter`: Running في active، Waiting في waiting، Paused مستقل، Failed في failed، وCompleted/Retried في completed؛ Cancelled غير مصنف |
| Downloads | `DashboardDownloadPresentation.active(db.tasks())` | الواجهة الحالية تعرض indeterminate progress لـRunning |
| Recent files/videos | `db.recentFiles()` و`db.recentRemoteVideos(activeUrl)` و`db.recentVideos(12)` | مرتبطة بالحساب والمسار الفعليين |
| Partial data/alerts | حالة الاتصال مع وجود الفهرس/الملفات المحلية | تُحافظ على alerts الحالية |

سيتم تنفيذ production wiring في مهمة تكامل مستقلة يحدد سالم نطاقها. لا تعدل هذه المهمة `MainActivity.kt` أو `ScanDatabase.kt` أو ملفات علي/سالم.

### تبعية تعيين حالة الفحص (Scan status mapping dependency)

`DashboardIndexInput.indexing = true` يجب أن يُبنى على حالة scan الفعلية `Running` فقط. لا يجوز استخدام `hasActiveScan(account)` وحدها لهذا الغرض، لأنها تشمل `Running` و`Paused` و`Interrupted` غير المكتمل. يجب أن يحافظ adapter القادم على `Paused` و`Interrupted` كحالات منفصلة أو يربطهما بـ`Stale`/`Unavailable` وفق العقد المعتمد، من دون اختزالهما إلى `Indexing` بلا دليل. استخراج الحالة الدقيقة يحتاج query أو adapter منفصلاً في مهمة التكامل، ولا يغير ذلك builder أو `ScanDatabase` ضمن KH-013.

## الاختبارات (Tests)

أضيفت اختبارات JVM تغطي:

- عدم وجود الحسابات والحسابات دون حساب نشط والحساب النشط.
- صفر حسابات، حساب واحد، عدة حسابات، واتساق `savedAccountCount` و`savedAccountIds` مع نفس قائمة الإدخال، بما في ذلك حساب نشط موجود ضمن القائمة.
- الفصل بين TEMP-only/غياب الفهرسة الناجحة وبين الفهرس المتاح.
- Offline وIndexing وFailed وUpToDate وStale.
- Empty وUnavailable وReady للملفات.
- الفرق بين storage `Unavailable` عند `indexedBytes == null` و`NoIndexedStorage` عند صفر بايت، مع عدم اختلاق quota أو أرقام سالبة.
- تصنيف كل حالة عملية منفردة: Running وWaiting وPaused وRetried وCancelled وFailed وCompleted.
- حفظ العدادات المستقلة في مجموعة مختلطة، مع جمع Retried ضمن completed وعدم دمج Waiting أو Paused مع Running.
- قابلية بناء النموذج في حالة Offline دون UI أو شبكة.

## التحقق (Verification)

- Tested: `git diff --check` على محتوى المستودع الموجود؛ لم تظهر أخطاء whitespace في الملفات المتتبعة.
- Tested: فحص وجود الملفين الجديدين وحصر `git status` بهما قبل التقرير.
- Tested in CI run `48576611278` on initial HEAD `ab89f3aa540787b2f363dda1eb9aa94a5ce290e7`: Lint completed, but Unit tests failed because the test expected `IndexedStorage(0L)` while the contract correctly returns `NoIndexedStorage` for zero bytes.
- Fixed after CI: `DashboardDataTest.invalidOrMissingFileMetricsAreUnavailableAndNeverInvented` now distinguishes `Unavailable` for null bytes from `NoIndexedStorage` for zero bytes.
- Tested in CI run `48585476707` on exact final HEAD `d7f8bfdb72b69de0d8f2022ac57ad4b88199d5ae`: Android scope guard, Lint, Unit/Robolectric, Debug APK, and artifact upload passed. Signed Release APK was skipped for the pull-request workflow.
- Debug artifact: `16425460269`, `samavod-debug-4aaf3a9a8f290e8a4855299e7be0bcb9f2249c22`, 3,895,915 bytes.
- Tested in CI run `48586565046` on exact report-bearing HEAD `0681d9ffd9839fc70419f5ae23679f2880cb5d6b`: Android scope guard, Lint, Unit/Robolectric, Debug APK, and artifact upload passed. Signed Release APK was skipped for the pull-request workflow.
- Debug artifact: `16425361215`, `samavod-debug-d22ecd930f7df59f3ef47e590fc50831593651b1`, 3,899,650 bytes.
- Tested in CI run `48587965294` on exact HEAD `dfb8d8ff2d1de802f7ae116bed697132451c6bf3`: Android scope guard, Lint, Unit/Robolectric, Debug APK, and artifact upload passed. Signed Release APK was skipped for the pull-request workflow.
- Debug artifact: `16425816977`, `samavod-debug-000d1b08393bd0ecdcad1660fdb5fbe0c47d8f12`, 3,893,094 bytes.
- CI run `48595293994` exposed a fixture error in `DashboardDataTest`: the test named null-vs-zero passed `0L` while expecting `Unavailable`. The fixture now passes `null`, while the separate zero-byte test expects `NoIndexedStorage`.
- Tested in CI run `48596674989` on exact HEAD `9937689fa89903867681692e3426f5c6524f498b`: Android scope guard, Lint, Unit/Robolectric, Debug APK, and artifact upload passed. Signed Release APK was skipped for the pull-request workflow.
- Debug artifact: `16427684197`, `samavod-debug-3b2faad47b432366e86053af8fbbb6f69ad3c566`, 3,895,386 bytes.
- Review follow-up: negative `indexedBytes` is now explicitly `Unavailable`, with a regression test for `DashboardFilesInput(1, 1, -1L)`.
- Tested in CI run `48734995690` on exact code HEAD `1cbd754aa14a40fdcea9fe419ad7218080fe543a`: Android scope guard, Lint, Unit/Robolectric, Debug APK, and artifact upload passed. Signed Release APK was skipped for the pull-request workflow.
- Debug artifact: `16495708479`, `samavod-debug-a902be401a171f133c602eb2b0fc2011664daaa5`, 3,896,141 bytes.
- Tested in CI run `48735547801` on exact report-bearing HEAD `178ef345e4e7e4a8709442941dd038c5ccdb9695`: Android scope guard, Lint, Unit/Robolectric, Debug APK, and artifact upload passed. Signed Release APK was skipped for the pull-request workflow.
- Debug artifact: `16497160518`, `samavod-debug-f95cee23488d545c9729802e9e6f6077f9fea38c`, 3,894,368 bytes.
- Final verification: CI run `48736380500` passed on exact report-bearing HEAD `bb0ba7269892ee652396c6498afdcbcde6d84e88`; scope guard, Lint, Unit/Robolectric, Debug APK, and artifact upload passed. Signed Release APK was skipped for the pull-request workflow.
- Debug artifact: `16497071779`, `samavod-debug-2af638708d8682a2cc68e5a3183e4cecd08dfb0d`, 3,895,225 bytes.
- Main synchronization: merged `origin/main` at `517b0ed728014fe754e48c53efd85c2adda0bb53` with a normal merge and no rebase or force-push. The post-merge diff remains limited to the three authorized files listed above.
- Tested in CI run `48742655369` on exact synchronized code HEAD `209905479c284eadef2874b2e5f4722089a1ea4e`: scope guard, Lint, Unit/Robolectric, Debug APK, and artifact upload passed. Signed Release APK was skipped for the pull-request workflow.
- Debug artifact: `16500670008`, `samavod-debug-f9fe15dfc168b3e9bcccee7b5ac58408ee97f63e`, 3,916,018 bytes.
- Final exact-head CI run `48743493747` passed on report-bearing HEAD `add02d4c24e04a4d1826b62663d8da2e08733a07`: scope guard, Lint, Unit/Robolectric, Debug APK, and artifact upload passed. Signed Release APK was skipped for the pull-request workflow.
- Debug artifact: `16498914423`, `samavod-debug-6db8c98e9981ab0604c94cd2f68b13df81a91cd3`, 3,919,178 bytes.
- Final CI run `48744099460` passed on exact report-bearing HEAD `0eff98be80e3e2d3ef7add588ef558318cdff636`: scope guard, Lint, Unit/Robolectric, Debug APK, and artifact upload passed. Signed Release APK was skipped for the pull-request workflow.
- Final debug artifact: `16501136220`, `samavod-debug-6f457e58ca03261c9a7bfc29e7b104f90d91efb8`, 3,919,086 bytes.
- Source-mapping correction CI `48747120319` passed on exact corrected HEAD `e9126c248a5b5469237109401e574b67d386f1f2`: scope guard, Lint, Unit/Robolectric, Debug APK, and artifact upload passed. Signed Release APK was skipped for the pull-request workflow.
- Debug artifact: `16501502110`, `samavod-debug-ea8abf053307384817c0b07fc4baee3f58fe4f78`, 3,918,240 bytes.
- Final verification CI `48748049707` passed on exact report-bearing HEAD `8cfdd4341bbd8a1028ca5021f6027838298bc2ed`: scope guard, Lint, Unit/Robolectric, Debug APK, and artifact upload passed. Signed Release APK was skipped for the pull-request workflow.
- Final debug artifact: `16501438132`, `samavod-debug-5507606fd331a8c76ba417b784c35b8fba2e4ebe`, 3,917,062 bytes.
- This final verification is recorded on the exact report-bearing HEAD; no further code or report changes are pending in KH-013.
- Operations mapping CI `48750290573` passed on exact code/test HEAD `8cd6b658bd31c5569e8bb93e7c80853e8472053b`: scope guard, Lint, Unit/Robolectric, Debug APK, and artifact upload passed. Signed Release APK was skipped for the pull-request workflow.
- Debug artifact: `16503810642`, `samavod-debug-8724220a90064a414831eb5616a7503726d9a322`, 3,916,700 bytes.
- Final operations verification CI `48751291339` passed on exact report-bearing HEAD `91ad247287fce7c17c5a99c3ae0836c201a1a21a`: scope guard, Lint, Unit/Robolectric, Debug APK, and artifact upload passed. Signed Release APK was skipped for the pull-request workflow.
- Final debug artifact: `16503299836`, `samavod-debug-a4a086a7a3931413ff870ea2751249ebd29ca107`, 3,917,965 bytes.
- Contract follow-up added `savedAccountCount` and `savedAccountIds` to `DashboardData`, derived directly from the builder's `accounts` input; JVM coverage now includes zero, one, and multiple accounts with a consistent active account.
- Code/test commit for this contract follow-up: `6ca602068cb5bb0449666aa4eeadb57f2423c59b`. The report-bearing HEAD is the subsequent commit containing this verification note.
- The first attempt for the report-bearing HEAD was cancelled during the main Android step without failure logs; it was rerun without code changes.
- CI run `48753632789` passed on exact code/report predecessor `f1dd9317154bef4aa040c423d66e53820a732371`: scope guard, Android Lint, Unit/Robolectric, Debug APK, and artifact upload passed. Signed Release APK was skipped for the pull-request workflow.
- Debug artifact: `16505860387`, `samavod-debug-f2e28b1a1981be5c39f8accad4d020a5531dca0e`, 3,917,675 bytes.
- Rerun CI `48754611903` passed on exact report-bearing HEAD `e95a3480a68aef417c7204552759a62e481cd2b5`: scope guard, Android Lint, Unit/Robolectric, Debug APK, and artifact upload passed. Signed Release APK was skipped for the pull-request workflow.
- Rerun debug artifact: `16507740390`, `samavod-debug-1c3336f9511998173e93f3d0990b968a8b2e797e`, 3,921,237 bytes.
- This evidence is recorded on the current report-bearing HEAD; a subsequent report-only update, if any, requires its own exact-head CI.
- Not Tested locally: Gradle Unit/Robolectric، Android Lint، compile، وDebug APK؛ لا يوجد `gradlew` أو Gradle نظامية في بيئة التنفيذ الحالية.
- Not Tested: هاتف Android فعلي، OpenList حي، SAF حي، playback واقعي؛ هذه الاختبارات مؤجلة إلى Prompt 17.
- Deferred: production wiring داخل `MainActivity.kt` واختبارات rendering/navigation؛ الملف مشترك مع UI ownership وليس ضمن allowlist KH-013.

## حدود الملكية والتكامل (Ownership and integration boundary)

ملفات `MainActivity.kt` و`ScanDatabase.kt` و`DashboardConnectionPresentation.kt` وملفات UI الحالية لم تُعدّل. يستهلك AI-029 العقد من `DashboardData.kt` ويملك adapter والعرض ضمن ملفاته المصرح بها. إذا ظهر اختلاف في contract، يتوقف integration point وحده ولا يُعاد تعريف العقد في فرع UI.

## التسليم (Handoff)

- Coordination issue: https://github.com/vbv83557-arch/SAMASSVOD/issues/77
- Base main: `26b03c9b2180b562bacf830dcfcd2632d6c4f561` بعد دمج عادي داخل فرع المهمة.
- Draft PR: https://github.com/vbv83557-arch/SAMASSVOD/pull/155
- Decision owner: Salem
- Delivery state: SUBMITTED، وليست ACCEPTED أو MERGED.


## مزامنة main بعد دمج AI-031 — 2026-12-11

[VERIFIED] تمت مزامنة الفرع مع main الحالي `fb6b6756399bdef864a46080d22e61e81a2d6d9f` بدمج عادي عبر PR sync #163، دون rebase أو cherry-pick أو force-push.
- Merge commit على فرع KH-013: `6a5e2a3ef1d7be8622b0c4ffab67e1613fca2d1f`.
- Compare بعد المزامنة: 29 commits ahead / 0 behind؛ diff ما زال ثلاثة ملفات فقط: `DashboardData.kt` و`DashboardDataTest.kt` وهذا التقرير.
- CI #1189 / run `48754951093` أُلغي أثناء مزامنة الفرع؛ لا يُحتسب PASS.
- CI #1187 / run `48754611903` نجح على predecessor report HEAD `e95a3480a68aef417c7204552759a62e481cd2b5`، لكنه لا يغطي merge commit أو هذا التحديث.
- يلزم CI جديد على exact report-bearing HEAD الناتج عن هذا الملحق قبل قبول KH-013.

[UNDER_PRIMARY_REVIEW] هذا التسليم يثبت عقد DashboardData فقط. لا production adapter أو MainActivity wiring في هذا PR؛ يظل ذلك في مهمة AI-029 بعد اعتماد العقد وتحديد seam تكامل مستقلة. لا هاتف فعلي أو OpenList/SAF حي تم اختباره.


## نتيجة CI بعد مزامنة main — 2026-12-11

[VERIFIED] CI #1196 / run `48756054085` اكتمل SUCCESS على exact synchronized HEAD `8cfcbfe9343fa8e7e2dc84187d261d83bc964c71`:
- Standalone scope guard: PASS.
- Android Lint: PASS.
- Unit/Robolectric: PASS.
- Debug APK: PASS.
- Debug artifact upload: PASS.
- Signed Release APK: SKIPPED بصورة متوقعة في pull_request workflow.
- Debug artifact #16508047684: `samavod-debug-eedf4d026ffa8b5481027a523cc86105fd3880f8`, 3,921,222 bytes, SHA-256 `7c9084fea0a8c24f88ef63e710af721a3815536e63c8406252737f7f5c5f42c8`.

هذا الملحق يغيّر report-bearing HEAD؛ يلزم CI جديد على الرأس الناتج لتأكيد التقرير النهائي. لا يتغير نطاق الملفات الثلاثة أو حالة المراجعة.


## إعادة تشغيل CI على exact report-bearing HEAD — 2026-12-11

[VERIFIED] إعادة تشغيل Android job على exact HEAD `5656728dbb6153105c473f46922e0e40a2e723d7` اكتملت بنجاح:
- CI #1217 / run `48757452262`: SUCCESS؛ Unit/Robolectric وAndroid Lint وDebug APK وartifact upload PASS، Signed Release SKIPPED بصورة متوقعة لحدث pull_request.
- Debug artifact #16508004735، 3,922,419 bytes، SHA-256 `e3583815b39173d97baaff98c41fe2ef8ff037c1601def082120b6bf0bf6a965`.

هذا الملحق يغيّر report-bearing HEAD؛ يلزم CI جديد على exact الرأس الناتج لتثبيت التقرير النهائي. لا يتغير نطاق الملفات الثلاثة أو قرار المراجعة.
