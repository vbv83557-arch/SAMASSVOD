# سجل التغييرات — SAMAVOD

يتبع هذا الملف تنسيقاً قريباً من Keep a Changelog. يسجل التغييرات التي أصبحت جزءاً من خط التطوير المعتمد؛ لا تُسجل طلبات السحب المفتوحة على أنها إصدارات أو ميزات مدمجة.

## [Unreleased]

### Added
- إضافة فهرس توثيق موحد ووثائق البنية المعمارية وقاعدة البيانات وOpenList والأمن والاختبارات والتطوير.
- إضافة سجل تغييرات منظم للمراحل التالية.
- إضافة محرك قواعد تنظيم الملفات مع شروط قابلة للتحقق وترتيب أولوية ومعاينة قبل التنفيذ.
- إضافة سياسة preflight مستقلة لتعارضات الوجهة والأسماء المكررة، وتسجيل نتيجة كل عنصر من عناصر العمليات الجماعية.
- إضافة حفظ واستعادة نتائج عناصر قواعد التنظيم في النسخ الاحتياطي.

### Changed
- توصيل إلغاء OperationQueue بطلبات OpenList النشطة في عمليات النقل same-server وcross-server.
- عرض جميع مسارات المعاينة والتعارضات بدلاً من الاقتصار على أول 30 عنصراً.

### Fixed
- منع تكرار معاينات/تأكيدات القاعدة نفسها، وإيقاف طلب OpenList الجاري عند إلغاء المعاينة.
- منع حذف المصدر في Move إذا أُلغي النقل قبل مرحلة حذف المصدر.
- استعادة automation_rule_item_results بعد استعادة Backup snapshot.
- إيقاف تنظيف stale SAF index عند فشل المسح أو إلغائه، ومعاملة null cursor كفشل صريح.

### Security
- تُسجل هنا التغييرات الأمنية بعد دمجها.

## [3.3] — 2026-12-06

### Baseline
- توثيق خط الأساس المعروف للتطبيق عند versionName 3.3 وversionCode 8.
- الحد الأدنى Android API 26، وcompileSdk/targetSdk 36.
- يحتوي خط الأساس على فهرسة محلية وسحابية، حسابات OpenList، إدارة عمليات الملفات، المفضلة والحديث، التحليلات، النسخ الاحتياطي الكامل والتزايدي، وسياسات المكررات والتنظيم بحسب حالة الكود والمواصفات.

### Notes
- هذا أول سجل تغييرات منظم في المستودع، وليس إعادة بناء كاملة لكل تاريخ commits السابقة.
- راجع PROJECT_EXECUTION_STATUS.md وسجل PRs التاريخي لمعرفة تفاصيل التطوير السابقة.
- PRs المفتوحة لا تُدرج في سجل إصدار 3.3 حتى تدمج وتتحقق.




## 2026-12-09 — Current-main verification

- PR #125 merged the AI-017 File Manager presentation edge test slice; it does not close Prompt 2 in full.
- main is at `6860614ff9e7e2fda201aa5d4310609c935e4375`; CI [48263147169](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48263147169) passed Lint, Unit/Robolectric, Debug APK, and Signed Release APK.
- AI-018 / PR #124 and AI-019 / PR #127 remain open and are not release entries. Do not describe their code as merged until reviewed and merged.

## 2026-12-10 — KH-004 Offline Index deletion

- Merged KH-004 / PR #137 at af8588652b978bac1f13c7e2c2750d7350774871 after independent review.
- Added account-scoped transactional cleanup for remote inventory, scan staging, fingerprints, temporary scan rows, scan history, and checkpoint child rows.
- Deletion is blocked for unfinished Running/Paused/Interrupted scans, including TEMP; the transaction rechecks active state before deleting.
- Main CI #48521640724 passed Android Lint, Unit/Robolectric, Debug APK, and Signed Release APK. Debug artifact #16391998792; Release artifact #16392361648.
- No live-device, SAF-provider, or OpenList-server QA is claimed.


## [Unreleased] — 2026-12-10

- Reassigned Prompts 1–5 into ten bounded, non-overlapping task packages across Khaled, Ali and Salem.
- Preserved already-started tasks and historical branches/PRs; paused unstarted legacy queues without deleting records.
- Defined Prompt 17 as final QA/verification only; automated CI quality gates remain mandatory for every implementation PR.


## تصحيح حالة AI-023 بعد الدمج — 2026-12-10

- PR #149 / AI-023 قُبل كتقرير تسوية فقط بعد مراجعة سالم ودمج بدمج عادي عند `6595b5e314e8abb80e4876390168b1b0b54f28ad`.
- Exact-head CI #48546343962 SUCCESS على `273f3c5bae6b56d8c859df06e09fa1a581ab9789`؛ Debug artifact #16405244872 (3,878,952 bytes). Signed Release SKIPPED في PR workflow.
- لا تغييرات تطبيقية في #149. تبقى فجوتا KH-010 فقط ضمن ملكية خالد: UI Add Favorite للملف/المجلد، وRecent row metadata assertions للـlabel/kind/account/path/opened timestamp.
- AI-023 لم يعد مهمة نشطة؛ لا يبدأ AI-029 قبل إغلاق KH-003/#136 وKH-005/#146 ومراجعة توثيقات سالم PR #151، ثم بوابة Prompt 1.
- آخر main بعد الدمج: `6595b5e314e8abb80e4876390168b1b0b54f28ad`؛ يجب إعادة التحقق من CI على هذا SHA قبل تسجيل main post-merge PASS.


## Main verification — 2026-12-10

- Main `6595b5e314e8abb80e4876390168b1b0b54f28ad` passed CI #48548706061: scope guard, Lint, Unit/Robolectric, Debug APK and Signed Release APK.
- Debug artifact #16407102470 (3,875,845 bytes); Release artifact #16406142302 (2,673,193 bytes).
- Physical-device and live SAF/OpenList QA remain deferred to Prompt 17.


## [Unreleased] — 2026-12-11

### Added
- دمج مكوّن File Manager UI presentation/renderer مستقل عبر PR #159؛ يشمل حالات العرض والبحث والفرز والتحديد وواجهات callbacks. المكوّن غير مربوط بعد بواجهة الإنتاج، والتكامل ينتظر KH-014 وseam معتمدة.

### Verification
- PR #159 merged at `517b0ed728014fe754e48c53efd85c2adda0bb53` بعد CI #1134 / run `48737199045` SUCCESS على exact pre-merge HEAD `0f3d7f003843ffbae82eac81a5d5dc98762937a3`.
- Main post-merge CI run `48742113144` كان IN_PROGRESS عند آخر تحديث؛ لا يسجل PASS حتى اكتماله.


## [Unreleased] — 2026-12-11 (متابعة)

### Added
- دمج AI-031 / PR #161: ثمانية اختبارات Robolectric مستقلة لـOperations Center (عرض التقدم والحالات، RTL، وعمليتا cancel/retry عبر queue). القبول اختبار-only؛ لا يعلن اكتمال Prompt 4 أو تكامل KH-016.

### Verification
- PR #161 exact-head CI #1158 / run `48750083081` SUCCESS على `9dbddc2d9c882549fffcd4dff77e946ad6432e10`.
- Main merge SHA `fb6b6756399bdef864a46080d22e61e81a2d6d9f` اجتاز CI #1184 / run `48753877228` بما في ذلك Signed Release.

## [Unreleased] — تحديث 2026-12-11 بعد دمج AI-031

### Added
- دمج AI-031 / PR #161 كاختبارات Robolectric مستقلة لمركز العمليات؛ لا تغيير إنتاجي ولا إغلاق Prompt 4.

### Verification
- Main `fb6b6756399bdef864a46080d22e61e81a2d6d9f` post-merge CI run `48753877228`: SUCCESS.
- KH-013 وAI-029 وSA-002 ما زالت بواباتها الفردية مفتوحة كما هو مفصل في handoff؛ لا قبول أو دمج لمجرد نجاح CI على رأس سابق.

## Project execution status — 2026-12-11

- KH-013 Dashboard data contract merged into main (PR #155); production integration remains pending.
- AI-029 remains CHANGES_REQUIRED despite successful CI because UI ownership and metric semantics are not yet correct.
- SA-002 received an additional cloud cancellation-propagation fix and regression test; exact-head CI pending.
- Main SHA: `6e070508a82e29e970ce4ff3181ba72a1c2f9656` (CI `48760239304` SUCCESS).

## Operational handoff update — 2026-12-11

- KH-013 merged as contract only; AI-029 and SA-002 remain under review with exact-head CI states recorded below.
- KH-014 audit accepted; implementation waits for SA-002 merge to avoid MainActivity overlap.
- SA-002 cloud deletion now checkpoints after snapshot verification and immediately before delete; 26 targeted tests.

## Latest verified operational handoff — 2026-12-11

- Main `6e070508a82e29e970ce4ff3181ba72a1c2f9656`; Main CI `48760239304` SUCCESS.
- KH-013 / PR #155 MERGED (DashboardData contract only).
- AI-029 / PR #156 HEAD `ab7c7121a4f341ed7653c16300dbd28fdddf4f61`; exact-head CI `48768724423` IN_PROGRESS after enum and assertNull import corrections. Earlier failures #1247/#1259 belong to predecessors.
- SA-002 / PR #162 code HEAD `b0752e5b2ff14ee3f798ed3a189562d1472faa49`; CI `48768247193` SUCCESS, artifact #16515670278 (3,944,123 bytes). 26 tests. Report-bearing HEAD `5a4fa53ea848c7f5f89ea8c42f6b2972d3e5e2d3`; exact-head CI `48769091001` IN_PROGRESS.
- KH-014 audit accepted; implementation waits for SA-002 merge due MainActivity ownership. Findings: refresh stale-cache fallback, pagination no-progress, missing host navigation integration tests.
- KH-015/KH-016/KH-017 and Prompt 17 NOT_STARTED. Live SAF/OpenList/device/playback/install/restore NOT_RUN/DEFERRED.

## Verified project handoff — 2026-12-11

## الحالة الحاكمة الأحدث — 2026-12-11 (بعد دمج AI-029 ومزامنة SA-002)

هذه اللقطة هي المرجع التشغيلي الأحدث، وتعلو على أي snapshots أقدم داخل هذا الملف. راجع Issue #77 وGitHub قبل كل تغيير.

- **main:** `719722c945a7e838eb55bc7cff4f19c31be400a5`; Main CI `48769750152` SUCCESS على exact merge SHA، Debug وSigned Release artifacts موجودان.
- **KH-013 / PR #155:** MERGED؛ قبول عقد DashboardData فقط، لا production adapter.
- **AI-029 / PR #156:** ACCEPTED / MERGED عند `719722c945a7e838eb55bc7cff4f19c31be400a5`. القبول خمسة ملفات presentation/renderer/tests/report فقط؛ لا MainActivity wiring، ولا إغلاق Prompt 1 الإنتاجي.
- **SA-002 / PR #162:** UNDER_PRIMARY_REVIEW؛ synchronized code HEAD `1c3707ce4771bc16b6c84f2ec3321413c84acea8`; 56 ahead / 0 behind main. CI `48770915717` SUCCESS؛ Scope Guard/Lint/Unit-Robolectric/Debug artifact PASS، Signed Release SKIPPED. Artifact #16516761962 (3,964,931 bytes). Targeted tests 26. report-bearing HEAD `a1473cd3f95d16318cc5d5993d77c5b3d8f421c8`; exact-head CI `48772610178` IN_PROGRESS.
- **KH-014 / Prompt 2:** تدقيق خالد read-only مقبول؛ التنفيذ NOT_STARTED ومحجوب عن MainActivity حتى دمج SA-002. الفجوات: refresh stale-cache fallback، pagination no-progress، host/controller integration tests؛ نطاق Prompt 2 الكامل مسجل في Issue #77.
- **SA-001 / PR #157، AI-030 / PR #159، AI-031 / PR #161:** MERGED ضمن النطاقات المحدودة؛ لا يعني ذلك إكمال Prompt 2 أو Prompt 4.
- **KH-015 / KH-016 / KH-017:** NOT_STARTED. **Prompt 17:** NOT_STARTED.
- **QA الواقعي:** هاتف فعلي، SAF/OpenList live، playback، install/upgrade/restore = NOT_RUN / DEFERRED إلى Prompt 17.
- **Docs PR #160:** HEAD قبل هذه الإضافات `dbeb8184369208319df27e40a827e4530df7339a`; CI على predecessor `d76e9787ebd3802958e3606dfb7af4cdb21ed544` run `48771469419` SUCCESS، Debug artifact #16516898769 (3,940,445 bytes). هذه الإضافات تتطلب exact-head CI جديداً.
- PRs الوثائق القديمة #158/#153/#140/#135/#134 محفوظة تاريخياً وليست مهاماً نشطة.

لا دمج لمجرد CI أخضر. سالم وحده يراجع diff كاملاً، exact-head CI، سلامة البيانات والأمان والتوافق، ويقرر القبول والدمج. لا تحذف فروعاً أو تقارير تاريخية.

## Documentation/ownership status refresh — 2026-12-11

- Recorded AI-029 bounded merge, SA-002 final review gate, KH-014 dependency and AI-032 presentation-only assignment.
- Preserved all historical reports and separated Salem decisions from Ali-owned reports.

## الحالة الحاكمة بعد دمج AI-029 — 2026-12-11 (تحديث 14:39 +03)

هذه اللقطة هي الأحدث في هذا الملف وتعلو على الحالات الأقدم. المرجع الحي هو GitHub وIssue #77.

- **main:** `719722c945a7e838eb55bc7cff4f19c31be400a5`; CI بعد الدمج `48769750152` SUCCESS على SHA نفسه، مع Debug وSigned Release artifacts.
- **KH-013 / PR #155:** MERGED؛ القبول يخص DashboardData contract فقط، ولا يثبت production adapter.
- **AI-029 / PR #156:** ACCEPTED / MERGED عند `719722c945a7e838eb55bc7cff4f19c31be400a5`؛ خمسة ملفات presentation/renderer/tests/report. Prompt 1 production integration ما زال OPEN.
- **SA-002 / PR #162:** Draft / UNDER_PRIMARY_REVIEW؛ الفرع `ai/salem/prompt-3-duplicate-safety`، report-bearing HEAD `09ebbca377d2cb4feff427b2903217308d92694f`، 61 ahead / 0 behind، وتسعة ملفات allowlist بالضبط. CI `48775481430` على exact HEAD كان IN_PROGRESS عند آخر فحص؛ CI السابق `48774644084` على predecessor `999b9d9efeb33d99f3197ac404d59988e03551be` SUCCESS (Scope Guard/Lint/Unit-Robolectric/Debug artifact PASS، Release SKIPPED). 26 targeted tests: 7 local policy + 7 local engine + 12 cloud policy/executor. لا قبول أو دمج قبل exact-head CI النهائي ومراجعة المخاطر.
- **KH-014 / Prompt 2:** read-only audit ACCEPTED؛ التنفيذ NOT_STARTED حتى دمج SA-002. الفجوات المعتمدة: refresh stale-cache fallback، pagination no-progress termination، وhost/controller integration coverage. كل حالات Prompt 2 الكاملة في Issue #77 comment 7618752640.
- **AI-032 / Prompt 5 UI slice:** ASSIGNED لعلي على فرع جديد `ai/ali/prompt-5-more-hub-ui`؛ حتى 14:39 لم يظهر الفرع بعد. النطاق خمسة ملفات presentation/renderer/tests/report فقط؛ لا MainActivity أو SideDrawer أو navigation wiring. KH-017 يبقى ملك خالد للتكامل؛ AI-032 لا يغلق Prompt 5.
- **SA-001 / PR #157، AI-030 / PR #159، AI-031 / PR #161:** MERGED ضمن النطاقات المحدودة فقط. AI-031 اختبار UI مستقل ولا يغلق KH-016/Prompt 4.
- **KH-015 / KH-016 / KH-017:** NOT_STARTED. **Prompt 17:** NOT_STARTED.
- **الاختبارات الحية:** جهاز فعلي، SAF/OpenList live، playback، install/upgrade/restore = NOT_RUN / DEFERRED إلى Prompt 17.
- **تقارير علي:** تبقى في `docs/ai-reports/ali/` ويملك علي محتواها؛ قرارات سالم تحفظ في `docs/ai-reports/salem/` وIssue #77.

لا merge لمجرد CI أخضر. سالم وحده يراجع diff وCI exact-head ومخاطر البيانات والأمان ويصدر قرار القبول والدمج. تحفظ الفروع والتقارير التاريخية.

## 2026-12-11 — SA-002 merged

- Merged SA-002 / Prompt 3 duplicate-cleanup safety in PR #162 using normal merge commit 254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23.
- Added fail-closed local SAF snapshot/hash revalidation, duplicate-only deletion guardrails, cloud duplicate revalidation and disjoint outcome reporting; 30 targeted tests passed.
- Post-merge main CI 48780177959 passed on 254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23, including Signed Release APK.



## Unreleased — 2026-12-11

- SA-002 / PR #162 hardened local/cloud duplicate cleanup: fail-closed revalidation, explicit outcome classification, conservative hash-confirmed cloud selection, per-item failure continuation and cancellation checkpoints. Merged at `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`; post-merge main CI #48780177959 passed on that exact SHA. Live provider race limitations remain documented for Prompt 17.


## 2026-12-11 — Parallel execution directive

Activated parallel independent execution for Ali, Khaled and Saud per GitHub Issue #77 comment 7621591125. Saud's previous five-item audit queue is superseded by three READ-ONLY tasks: SD-006 Prompt 6 scan correctness; SD-007 Prompt 6 backup execution/atomicity/scheduling; SD-008 Prompt 8 backup/restore integrity/privacy/compatibility. Ali continues AI-032 and remaining AI-029/030/031 work if still open; Khaled continues KH-014..KH-017 on isolated branches. Each owner may advance independent work without waiting for another owner or Salem's ACK. Salem defers the final merge wave until all owners declare their assigned queues complete and deliver PRs/reports/exact-head CI; early review/feedback and documentation work may continue. No shared-file concurrent edits, no self-merge, and all quality/data/security/compatibility gates remain mandatory.


## 2026-12-11 — CI operations (not an app release)

- Adopted `SAMASSVOD_CI` as the daily Android task CI for exact-source checkout, Lint, Unit/Robolectric, Debug APK and artifact upload.
- Merged the Cloudflare push webhook relay (Controller PR #4) and source-branch run-title support (Controller PR #5). A push smoke test completed successfully on source SHA `99145e2848003b0ae2a8a0f6375e23a623fb4a2b` (run 48860172347; artifact #16561639290).
- The controller's scheduled polling remains every 10 minutes; the proposed 5-minute interval PR #3 is still open and is not active on main.
- Signed Release remains the responsibility of the private source-repository CI. This operational migration does not disable signing or change the app version.
- This entry records CI/coordination infrastructure only; it does not mark any open Android PR as merged or accepted.
