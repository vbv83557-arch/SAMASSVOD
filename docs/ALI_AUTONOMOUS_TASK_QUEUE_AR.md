# طابور مهام علي المتتابع — SAMASSVOD

**تاريخ الإعداد:** 2026-12-07  
**المستودع:** [vbv83557-arch/SAMASSVOD](https://github.com/vbv83557-arch/SAMASSVOD)  
**الفرع الأساسي:** `main`  
**المنفذ:** علي  
**المرجع الحاكم:** [AI_WORK_ASSIGNMENTS.md](AI_WORK_ASSIGNMENTS.md)

## قواعد التشغيل

- يبدأ هذا الطابور بعد إغلاق علي تكليفاته الحالية AI-009 وAI-010 وAI-011 وتقديم PRs وتقاريرها.
- ينفذ علي المهام بالترتيب AI-017 ثم AI-018 ... AI-026. بعد اكتمال كل مهمة وفق تعريف الاكتمال أدناه، يبدأ التالية فوراً دون انتظار موافقة سالم أو المستخدم.
- تعريف الاكتمال: نطاق منفذ، مراجعة ذاتية، اختبارات مناسبة، CI أخضر على أحدث commit، PR إلى main، وتقرير يذكر النتائج والأدلة والمتبقي.
- إذا طلب سالم تعديلات على مهمة، علي هو المسؤول عن إصلاحها؛ لا ينتظر سالم ليصلحها نيابة عنه. لا يدمج PR فيه blocker، لكن يجوز مواصلة مهمة لاحقة مستقلة لا تتداخل ملفاتها.
- مهمة واحدة نشطة لعلي في كل مرة، مع السماح بإبقاء PR سابق مفتوحاً للمراجعة إذا كانت المهمة التالية مستقلة تماماً. لا تعدّل ملفات PR سابق دون تنسيق.
- لا تغيّر `applicationId = com.samavod.vod` أو OpenList auth/session أو signing أو بيانات المستخدم أو migrations دون حماية واختبارات.
- لا تشغيل لـ emulator/instrumentation المؤجل AI-006. كل QA حي (هاتف/SAF/OpenList) يظل Prompt 17.

## المهام العشر

### AI-017 — Prompt 2: File Manager pagination and request lifecycle
**الهدف:** إغلاق فجوات مدير الملفات بعد دمج PR #86 أو تسوية تغييره.  
**النطاق:** pagination boundary tests، منع فقد/تكرار العناصر، stale request/search/page response، cancellation، empty/error/unauthorized/large-directory states، RTL labels.  
**الحدود:** لا تعِد تنفيذ إصلاحات PR #86؛ افحص main أولاً. لا تغيّر OpenList API contract دون دليل.  
**القبول:** اختبارات JVM/Robolectric مناسبة + lint + unit tests + assembleDebug + CI أخضر. سجل live server QA كـ DEFERRED لـ17.

### AI-018 — Prompt 6: Scan & Backup reliability coverage
**الهدف:** سد فجوات الاختبارات الآلية لمسارات Scan & Backup الحالية.  
**النطاق:** scan cancellation/checkpoint/resume حيث مدعوم، partial read failures، storage permission denial، backup interrupted write، insufficient storage، truthful progress/result state.  
**الحدود:** لا تنفذ SAF أو OpenList الحقيقي على emulator؛ لا تضع credentials في backup أو logs.  
**القبول:** اختبارات deterministic مع fakes، تحقق عدم فساد النسخة السابقة، CI أخضر؛ SAF الفعلي مؤجل لـ17.

### AI-019 — Prompt 8: Backup & Restore integrity and migration
**الهدف:** تدقيق سلامة تنسيق النسخ والاستعادة والتوافق بين الإصدارات.  
**النطاق:** format version validation، checksum، malformed/truncated archives، unsupported future version، rollback عند فشل الاستعادة، preservation للمفضلة والقواعد والفهرس والصور/metadata إذا كانت ضمن النسخة الحالية.  
**الحدود:** لا تضمّن passwords/access tokens/API keys/signing secrets؛ لا تغيّر schema دون migration واختبار ترحيل.  
**القبول:** اختبارات استعادة/rollback/compatibility آلية وCI أخضر؛ اختبار الترقية على تثبيت حقيقي مؤجل لـ17.

### AI-020 — Prompt 9: Movies & Series scanner and library correctness
**الهدف:** مراجعة واستكمال أساس المكتبة بعد تسوية PR #94.  
**النطاق:** إصلاح أي compile/test defect، تصنيف movie/series/season/episode/unclassified من أسماء ومسارات فعلية، تجميع المواسم والحلقات، عدم اختراع عناوين/سنوات/ملصقات، وحفظ OpenList كمرجع المسار والملف.  
**الحدود:** TMDB وsource discovery والمكتبة الموحدة الموسعة موثقة كميزات مستقبلية ولا تدخل هنا؛ لا fake production metadata.  
**القبول:** اختبارات عربية/تركية/إنجليزية، ambiguous/unclassified، multiple seasons، playback target resolution، CI أخضر.

### AI-021 — Prompt 10: Analytics accuracy and lifecycle
**الهدف:** إغلاق فجوات الدقة والأداء في التحليلات بعد تسوية PR #93.  
**النطاق:** حسابات من بيانات فعلية فقط، empty/partial/stale states، filters والperiod snapshot، stale response rejection، عدم تنفيذ aggregation على Main Thread، دورة حياة الشاشة.  
**الحدود:** لا تنشئ أرقاماً تاريخية أو capacity غير موجودة في مصدر موثوق.  
**القبول:** اختبارات request generation/filtering وsnapshot accuracy وthreading policy، CI أخضر.

### AI-022 — Prompt 11: Account comparison isolation and unknown states
**الهدف:** تدقيق المقارنة والعزل بين الحسابات.  
**النطاق:** حسابان/أكثر، فهرس ناقص أو قديم، unknown connectivity/authentication، exclusion filters، عمليات قديمة ذات owner مجهول، منع تسرب بيانات أو خلط paths/results.  
**الحدود:** لا تحول unknown إلى offline أو authenticated دون دليل؛ لا تنفذ اتصالاً حياً تلقائياً.  
**القبول:** اختبارات عزل متعددة الحسابات وحالات N/A وpartial index وoperation ownership، CI أخضر.

### AI-023 — Prompt 14: Favorites & Recent UI behavior
**الهدف:** إكمال النواقص التي رصدتها مراجعة PR #91.  
**النطاق:** UI-level tests للبحث والفرز، empty states، remove/clear، الملف المنقول أو المحذوف، فتح عنصر ذي path غير متاح، رسائل واضحة دون تخمين مسار جديد.  
**الحدود:** لا تمسح ملفات OpenList عند مسح سجل Recent؛ إزالة السجل ليست حذفاً للمصدر.  
**القبول:** اختبارات UI مناسبة دون instrumentation مؤجل، account-scoping، CI أخضر.

### AI-024 — Prompt 15: Help Center content and RTL completion
**الهدف:** إكمال مركز التعليمات بعد حل ملاحظات PR #92.  
**النطاق:** تصحيح RTL الحقيقي لحقل البحث/العناصر، العربية والإنجليزية، topic navigation، search results/empty result، back navigation، الروابط الداخلية، دقة التعليمات مقابل الوظائف الموجودة.  
**الحدود:** لا تضع خطوات لميزة غير منفذة أو API غير مثبت؛ لا تضعف/تحذف اختبار RTL لإجباره على النجاح.  
**القبول:** اختبارات الاتجاه والبحث والتنقل والمحتوى، CI أخضر على أحدث head.

### AI-025 — Prompt 16: Settings requirements completion
**الهدف:** استكمال إعدادات التطبيق وفق المواصفات بعد تسوية PR #80.  
**النطاق:** جرد الإعدادات الموجودة مقابل المواصفات؛ تحديد النواقص الفعلية مثل System Default theme، cache/download/background/privacy preferences إن كانت لازمة وغير موجودة؛ persistence، reset/defaults، validation، language/theme recreation.  
**الحدود:** لا تضف toggle شكلياً؛ لا تضف إعداداً غير مدعوم بسلوك حقيقي؛ لا تمسح cache أو بيانات المستخدم دون تأكيد.  
**القبول:** اختبارات persistence/default/migration/RTL/English، CI أخضر.

### AI-026 — Prompt 0: Architecture and quality debt closure
**الهدف:** إغلاق الدين الهندسي المتبقي من Prompt 0 دون إعادة كتابة شاملة.  
**النطاق:** تحديد فرص استخراج مستقلة من MainActivity، قياس lint الحالي، إصلاح التحذيرات ذات الأثر العالي فقط، توثيق الحدود المعمارية، إضافة اختبارات للطبقات المستخرجة.  
**الحدود:** لا refactor واسع، لا تغيير UI stack، لا تغيير applicationId/namespace/signing/OpenList contract، ولا لمس ملفات عليها PR نشط دون تنسيق.  
**القبول:** diff صغير ومبرر، tests/lint/assembleDebug/CI أخضر، تقرير قبل/بعد وأثر المخاطر.

## بعد AI-026

يرفع علي تقرير إغلاق جامعاً يوضح حالة كل Prompt من 0–16 مع روابط PRs وCI، ويحدد البنود التي لا يمكن إلا اختبارها على الجهاز أو OpenList/SAF الحي. بعدها تبدأ مرحلة Prompt 17: QA شامل على جهاز حقيقي وخادم اختبار، فحص التوقيع والتحديث والبيانات، Debug/Release APK، artifacts، وتقرير إصدار نهائي. لا تسجل أي اختبار مؤجل PASS قبل تنفيذه.



## تصحيح الطابور بعد دمج AI-017 ومراجعة AI-018 — 2026-12-09

- **AI-017:** الشريحة الاختبارية انتقلت إلى PR #125 ودُمجت في main عند `6860614ff9e7e2fda201aa5d4310609c935e4375`. PR #120 أصبح تاريخياً/مستبدلاً؛ احتفظ بفرعه وسجله.
- **AI-018 / Prompt 6:** المهمة الحالية على PR #124، وليست PR #121. HEAD `5a3176f891d877d41b329ded2714f867024cbff9`، وCI [48278297997](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48278297997) SUCCESS على exact HEAD. الكود اجتاز مراجعة سالم لهذه الجولة؛ المتبقي تحديث تقرير AI-018 بالـ SHA/CI/artifact ثم CI على exact report-bearing HEAD.
- **AI-019 / Prompt 8:** PR #127 موجود لكنه متوقف مؤقتاً وفق قرار سالم حتى إغلاق AI-018. CI [48275336202](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48275336202) SUCCESS على HEAD التقرير الحالي، لكن توجد ملاحظات مفتوحة على restore insert paths واختبارات fault injection وrollback settings/baseline.
- بعد إغلاق AI-018، يعاد تفعيل AI-019 لمعالجة الملاحظات ثم CI ومراجعة مستقلة. لا يبدأ AI-020 قبل قرار سالم بإغلاق AI-019.
- QA الهاتف الحقيقي وSAF provider الحي وOpenList live تبقى ضمن Prompt 17 ولا تُسجل PASS من CI.



## أولوية قرار سالم على التنفيذ التلقائي — 2026-12-09

**استثناء تشغيلي نافذ:** رغم أن الطابور ينص عموماً على الانتقال التلقائي بين المهام، فإن AI-019 / PR #127 متوقف حالياً بقرار سالم المسجل في PR #127 وIssue #77. لا يبدأ علي commits أو تعديلات إضافية على AI-019، ولا ينتقل إلى AI-020، حتى يصدر سالم إعادة تفعيل صريحة بعد قبول AI-018. هذا الاستثناء المحدد يعلو على قاعدة الاستمرار التلقائي العامة. لا يحذف PR #127 أو فرعه أو تقريره؛ تحفظ التغييرات للمراجعة.



## حالة الطابور بعد تحديث main — 2026-12-09

- main = `7912ac24c87f084a723353a4fd11c0f4c5e85a50`.
- AI-018/#124: لا يزال ينتظر تحديث تقرير علي بنتيجة CI [48278297997](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48278297997) وartifact ثم CI على exact report-bearing HEAD.
- AI-019/#127: PAUSED بقرار سالم. بعد إعادة التفعيل يجب معالجة findings المسجلة في PR #127 وIssue #77، ثم CI ومراجعة exact HEAD.
- لا يبدأ AI-020 حتى إغلاق AI-019 بقرار سالم. هذا الاستثناء المحدد يعلو على الانتقال التلقائي العام.

## Reactivation of AI-019 after AI-018 merge — 2026-12-09

- The prior AI-019 pause is superseded by Salem's explicit reactivation in [Issue #77 comment 7550781849](https://github.com/vbv83557-arch/SAMASSVOD/issues/77#issuecomment-7550781849).
- AI-018 / PR #124 is ACCEPTED and merged at `69452b7cb7910d7f64a606de5212f37616b71c10`; main CI [48300036401](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48300036401) SUCCESS.
- AI-019 / PR #127 is now ACTIVE / CHANGES_REQUIRED. Ali must merge latest main into `ai/ali/prompt-8-backup-restore-integrity` without rebase/force-push, then close the documented Prompt 8 findings. Preserve AI-018 AtomicBackupFileWriter and use it for baseline rollback.
- AI-019 requires account metadata/token preservation, automation rule IDs/results integrity, recent_files label/kind, checked restore insert results, appVersion/compatibility, encrypted backup/wrong-password/tamper coverage, and rollback after settings apply.
- AI-020 must not start until AI-019 is accepted and merged by Salem.


---

## Additional Ali assignments AI-027 / AI-028 — 2026-12-10

These tasks were assigned separately after AI-026; this block extends the earlier queue without rewriting its historical task sequence.

### AI-027 — Prompt 14: Favorites & Recent database regression tests
- PR #91, Issue #138, branch ai/ali/prompt-14-favorites-recent.
- Scope: DB-test-only and report-only; eight Robolectric database tests. No production/schema/OpenList changes.
- Exact report-bearing HEAD 21e295fd831a8f4a3589cea8ef06617240be3f32; CI #48506354204 SUCCESS. Artifact #16383522420, 3,853,244 bytes, SHA-256 260494e2f8bd04224e741840a0dfbb2a4de55c5b72da69ef93d4535e11c34ad5.
- Salem's code review is positive. A stale pending-CI sentence remains in the report; Ali must append a dated correction and rerun CI on the new exact report-bearing HEAD. State: UNDER_PRIMARY_REVIEW, not accepted.

### AI-028 — Prompt 1/5: Dashboard and More navigation UI tests
- PR #99, Issue #139, branch ai/ali/prompt-1-5-dashboard-more-ui.
- Remains CHANGES_REQUIRED on HEAD 60868200c635d63dbeaa20b67e285265f392effb.
- Required: assert actual compact layout scroll range and perform scroll; add an Activity lifecycle/recreation test or document why it does not apply; make teardown failures observable. Keep test-only/report-only scope and synchronize with current main by normal merge when required.
- Ali must continue automatically after AI-027 is fully submitted with exact-head CI; no self-acceptance or merge.



---

## Current task-state correction — 2026-12-10

- Main: `9f9d9814ebe724eaa01df1dfc320c6437568d034`; post-merge CI #48507248753 SUCCESS.
- AI-027 / PR #91: report correction HEAD `1c574766e781a303dd864ce5bd367a1ff76a607a`; CI #48508201743 SUCCESS, artifact #16384658309 (3,858,690 bytes; SHA-256 2ac8308b20cebeafe1677af16318b6a7ac6133d501c90d0003843d6fa2f62660). Branch 22 ahead / 2 behind current main. Ali must merge main normally, update exact report/PR metadata and run CI again on synchronized HEAD. Salem code review positive; status UNDER_PRIMARY_REVIEW.
- AI-028 / PR #99 remains CHANGES_REQUIRED: actual compact scroll range/scroll interaction, lifecycle/recreation, observable teardown failure. Branch 28 ahead / 2 behind.
- KH-004 / PR #137: report-bearing HEAD `7263acbde8250a822701f7b2d1d08fb602783762`; CI #48508293946 SUCCESS, artifact #16384839781 (3,855,514 bytes; SHA-256 611bc1de6d52f2811e376d209452a187cff3b4d7861e907278711ea149d18ea2). Branch 11 ahead / 2 behind. Khaled must merge current main normally, update report/PR metadata and run exact-head CI again. Status UNDER_PRIMARY_REVIEW.
- KH-003 / PR #136 remains CHANGES_REQUIRED and is 6 ahead / 9 behind. After KH-004 is reconciled, continue KH-003 by merging current main normally, fixing query/filter and IME assertions, restoring 14dp spacing, and updating report/PR metadata.
- PR #143 status docs: CI #48508471555 SUCCESS on prior docs HEAD `00b138c3048ed48db268177fc3a830da408e70e9`; its branch is being updated with this latest dated delta and will need another exact-head CI.
- PR #140 is 28 ahead / 9 behind; PR #134 52 ahead / 57 behind; PR #135 64 ahead / 53 behind. Preserve history and reconcile unique content; do not merge stale snapshots.
- Prompt 17 remains NOT STARTED. Live device, SAF-provider and OpenList QA remain NOT_RUN.


---

## Latest live-state correction — 2026-12-10 (supersedes earlier dated snapshots)

### Verified base and main
- Current `main`: `9f9d9814ebe724eaa01df1dfc320c6437568d034`.
- Post-PR-142 main CI #48507248753: SUCCESS (Lint, Unit/Robolectric, Debug APK and Signed Release APK).
- The entries below are PR-head checks; Signed Release is skipped in Draft PR workflows and is not claimed as passing there.

### Ali — Favorites/Recent and Dashboard/More
- **AI-027 / PR #91:** synchronized report-bearing HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`, 24 commits ahead / 0 behind main. CI #48509430396 SUCCESS on that exact HEAD; Android scope guard, Lint, Unit/Robolectric, Debug APK and artifact upload PASS; Signed Release SKIPPED. Artifact #16385551643 (3,857,925 bytes). Code review is positive and test-only. However, the report still ends with a stale pending-CI statement and does not record this run/artifact. Status **UNDER_PRIMARY_REVIEW** until Ali corrects the report and PR body and CI passes on the resulting final report-bearing HEAD.
- **AI-028 / PR #99:** synchronized report-bearing HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`, 30 ahead / 0 behind. CI #48509437529 SUCCESS on exact HEAD; scope guard, Lint, Unit/Robolectric, Debug APK and artifact upload PASS; Signed Release SKIPPED. Artifact #16385234157 (3,869,147 bytes). Actual compact Dashboard/drawer scroll range and scroll interaction, Footer visibility, and observable teardown failures are now covered. Activity pause/resume is covered, but recreation is not; Ali must add recreation coverage or document evidence-based non-applicability. Report/PR metadata also need current run/artifact correction. Status **CHANGES_REQUIRED**.
- **AI-019 report correction / PR #144:** one documentation file only, HEAD `d2168872d46fc03348855951d3a8065e1a2047df`. CI #48511023694 was IN_PROGRESS at this snapshot. It appends the accepted/merged PR #127 decision and CI evidence without deleting the old historical block. Wait for exact-head CI, then record its outcome and rerun CI on the final report-bearing HEAD if the report changes.

### Khaled — Offline Index and Logs extraction
- **KH-004 / PR #137:** synchronized HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`, 14 ahead / 0 behind main. CI #48510909204 SUCCESS on exact HEAD; Lint, Unit/Robolectric, Debug APK and artifact upload PASS; Signed Release SKIPPED. Artifact #16386357729 (3,856,472 bytes). Independent code review is positive: active-scan guard covers Running/Paused/Interrupted including TEMP; deletion checks again inside the SQLite transaction; child rows are removed by run_id; account isolation and bilingual UI are tested. The KH-004 report still records the previous CI/HEAD and PR body still describes INDEXING-only behavior. Khaled must update report and PR body to exact current HEAD/run/artifact and precise active states, then run CI on the final report-bearing HEAD. Status **UNDER_PRIMARY_REVIEW**, not accepted.
- **KH-003 / PR #136:** still **CHANGES_REQUIRED**, 6 ahead / 9 behind main. Findings remain real query/filter result assertions, IME submit callback, restoring 14dp bottom spacing, and report/PR synchronization. KH-003 and KH-004 both touch MainActivity.kt; Khaled was instructed to pause new KH-003 MainActivity edits until KH-004 is finalized to avoid shared-file overlap. After KH-004 merge, sync current main normally and continue KH-003. No rebase/force-push.

### Salem documentation and historical branches
- **PR #143:** docs-only, 14 files, 27 commits at HEAD `a6c863d955a74bba9125daface31e8ba3d9d3f7d`; compare main: 27 ahead / 0 behind. CI #48510065392 SUCCESS on that exact HEAD (scope guard, Lint, Unit/Robolectric, Debug APK/artifact); artifact #16385761060 (3,851,660 bytes). This addendum creates a new docs HEAD, so CI must run again on the final PR head before merge.
- PR #140 remains 28 ahead / 9 behind; historical PR #134/#135 and branches #71/#83/#113/#122 remain preserved for unique-content reconciliation. Do not merge stale snapshots or delete historical refs.
- **Prompt 17 remains NOT STARTED.** Physical Android device, live SAF provider, live OpenList, install/upgrade/restore and external-player QA remain **NOT_RUN**.

### Review authority
- Green CI is necessary but not sufficient. No code PR is ACCEPTED or MERGED by this status update.
- Salem retains independent review, acceptance and merge authority. Preserve historical entries; this dated correction is the current operational reference.


---

## Live correction — 2026-12-10 (current operational state)

- main `9f9d9814ebe724eaa01df1dfc320c6437568d034`; post-merge CI #48507248753 SUCCESS.
- AI-027/#91: HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`; CI #48509430396 SUCCESS; artifact #16385551643. 24 ahead / 0 behind. Code review positive; report/PR metadata still stale, so UNDER_PRIMARY_REVIEW until report correction and exact final-head CI.
- AI-028/#99: HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`; CI #48509437529 SUCCESS; artifact #16385234157. 30 ahead / 0 behind. Compact scroll and teardown findings addressed; pause/resume exists but recreation still needs test or evidence-based non-applicability. CHANGES_REQUIRED.
- KH-004/#137: HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`; CI #48510909204 SUCCESS; artifact #16386357729. 14 ahead / 0 behind. Code review positive; report and PR body still need exact HEAD/run/artifact correction and final report-bearing CI. UNDER_PRIMARY_REVIEW.
- KH-003/#136: CHANGES_REQUIRED, 6 ahead / 9 behind; fix query/filter result assertions, IME submit callback, 14dp spacing and report/PR sync. Pause MainActivity edits while KH-004 is finalized because both tasks touch that file.
- PR #144: AI-019 post-merge report correction, docs-only; HEAD `d2168872d46fc03348855951d3a8065e1a2047df`; CI #48511023694 was IN_PROGRESS at this snapshot.
- PR #143: docs-only HEAD `a6c863d955a74bba9125daface31e8ba3d9d3f7d`; CI #48510065392 SUCCESS, artifact #16385761060. Current correction appended here creates a new head and requires another CI before merge.
- PR #140 remains 28 ahead / 9 behind. Preserve historical PR #134/#135 and #71/#83/#113/#122; do not merge stale snapshots or delete refs.
- Prompt 17 NOT STARTED; real-device, SAF-provider, OpenList-live and install/upgrade QA remain NOT_RUN. No code PR is accepted or merged by this update; Salem retains final authority.


---

## Newest live correction — 2026-12-10

- PR #143 previous docs HEAD `ff3e5820c3ff284e4c4d62103b2076ada7c6d1fd`: CI #48512731229 SUCCESS; artifact #16385927932 (3,855,031 bytes; SHA-256 `192637f3ae0bfd6f45fdb9e4d823b6ff049201de8bbaf8bc52bf8fd88eb2da3c`). This correction creates a new docs HEAD requiring fresh CI.
- AI-021 / PR #145 / Prompt 10: HEAD `f0ea45cca52bba9451fc0519709732a33f730356`; CI #48511982263 SUCCESS; artifact #16387667052 (3,853,126 bytes; SHA-256 `335b501ba5d8203c61e03d4294fb1082f9efa2350975f1db572994051d490921`). Code review positive, test-only, 3 ahead / 0 behind. Report/PR metadata still need exact CI correction and final report-bearing CI. AI-021 report must explain mapping: queue item AI-020 / Prompt 9 is attributed to PR #108 in the report, but PR #108 historically says AI-016 / Prompt 9. Map queue acceptance criteria explicitly; preserve historical IDs; do not silently skip AI-020.
- AI-019 report correction / PR #144: HEAD `d2168872d46fc03348855951d3a8065e1a2047df`; CI #48511023694 SUCCESS; artifact #16387206167 (3,855,337 bytes; SHA-256 `018eaa0347547afb62879f63a49ae7b3975db2b5105c95672292a24b0adcb5b6`). Report still needs this run recorded and another CI.
- AI-027/#91: HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`; CI #48509430396 SUCCESS; artifact #16385551643. Report still stale; UNDER_PRIMARY_REVIEW.
- AI-028/#99: HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`; CI #48509437529 SUCCESS; artifact #16385234157. Compact scroll and teardown findings addressed; recreation still requires test or evidence-based non-applicability; report stale; CHANGES_REQUIRED.
- KH-004/#137: HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`; CI #48510909204 SUCCESS; artifact #16386357729. Code review positive; report/PR body stale; UNDER_PRIMARY_REVIEW.
- KH-003/#136 remains CHANGES_REQUIRED; pause MainActivity edits until KH-004 is finalized due shared-file overlap, then sync current main and fix query/filter, IME and 14dp findings.
- PR #140 28 ahead / 9 behind; preserve historical PR #134/#135 and #71/#83/#113/#122. Prompt 17 NOT_STARTED; live device/SAF/OpenList/install/upgrade QA NOT_RUN. No code PR accepted/merged; Salem retains final authority.


---

## تصحيح الحالة الحية — 2026-12-10 (بعد مراجعة سالم الساعة 09:30 UTC)

**المرجع التشغيلي:** main = `9f9d9814ebe724eaa01df1dfc320c6437568d034`. CI بعد دمج PR #142، run [48507248753](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48507248753)، SUCCESS: Lint وUnit/Robolectric وDebug APK وSigned Release APK. لا يوجد تغيير على main منذ ذلك التحقق.

### علي — المراجعة والتسليم
- **AI-021 / Prompt 10 / PR #145:** فرع `ai/ali/prompt-10-analytics-accuracy-lifecycle`، أحدث HEAD مرصود `148c150e1ffc49cbc44772008af2b7dbc61cde25`. CI [48516390393](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48516390393) IN_PROGRESS على هذا الرأس؛ لا تسجل PASS قبل اكتماله. آخر مراجعة سالم للكود إيجابية، والـ diff اختبار + تقرير فقط. تم توثيق تسوية AI-020/Prompt 9 مع PR #108 التاريخي (AI-016/Prompt 9)، مع الحفاظ على أرقام السجل التاريخية. يبقى AI-021 SUBMITTED / UNDER_PRIMARY_REVIEW حتى نجاح CI على أحدث تقرير.
- **AI-027 / PR #91:** HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`، CI [48509430396](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48509430396) SUCCESS، Artifact #16385551643. المراجعة البرمجية إيجابية لشريحة اختبارات قاعدة البيانات؛ لا قبول بعد لأن تقرير علي ووصف PR يحتاجان تحديثاً يثبتان run/artifact النهائيين ثم CI على exact report-bearing HEAD.
- **AI-028 / PR #99:** HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`، CI [48509437529](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48509437529) SUCCESS، Artifact #16385234157. تم إثبات scroll range والتفاعل وظهور Footer ومعالجة teardown وpause/resume؛ لا يوجد اختبار Activity recreation حتى الآن. الحالة CHANGES_REQUIRED حتى إضافة اختبار أو تبرير موثق مبني على دليل، وتحديث التقرير/PR وCI على الرأس النهائي.
- **AI-019 report correction / PR #144:** تقرير فقط، HEAD `d2168872d46fc03348855951d3a8065e1a2047df`، CI [48511023694](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48511023694) SUCCESS، Artifact #16387206167. يبقى التحقق من أن التقرير ووصف PR يعكسان نتيجة CI الصحيحة على exact HEAD؛ لا تغيير في كود Prompt 8 بهذا PR.

### خالد — حدود الملكية والمراجعة
- **KH-004 / Prompt 7 / PR #137:** HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`، CI [48510909204](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48510909204) SUCCESS، Artifact #16386357729. المراجعة البرمجية إيجابية لحارس active scan الذري وحالات TEMP/Paused/Interrupted وعزل الحسابات؛ يلزم التأكد من تطابق التقرير ووصف PR مع HEAD/run/artifact الحالي قبل قرار القبول.
- **KH-003 / PR #136:** CHANGES_REQUIRED. تبقى اختبارات query/filter الفعلية وIME submit واستعادة 14dp spacing وتحديث التقرير/PR. تعديلات MainActivity متوقفة حتى إنهاء KH-004 لتجنب تداخل الملكية؛ لا يبدأ KH-005 قبل قرار سالم.

### توثيق سالم وبوابات المشروع
- **PR #143:** فرع سالم `ai/salem/prompt-0-status-audit-2026-12-10`، HEAD السابق `bdae8af29b0a2398b26989eb5e038d0005d2ed46`، 14 ملفاً توثيقياً، CI [48513928148](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48513928148) SUCCESS على ذلك الرأس، Artifact #16389180158. أُضيف هذا التصحيح اللاحق بسبب تحديثات علي بعد ذلك؛ يلزم CI جديد على HEAD الناتج قبل الدمج.
- PR #140 و#134/#135 و#71/#83/#113/#122 تبقى محفوظة حتى تسوية المحتوى الفريد؛ لا حذف للفروع أو التقارير التاريخية ولا دمج snapshots قديمة.
- **Prompt 17: NOT STARTED.** اختبار هاتف فعلي وSAF provider حي وOpenList live والترقية/الاستعادة الواقعية ومشغل خارجي: NOT_RUN/DEFERRED. لا يعتبر CI أو Robolectric بديلاً عنها.
- لا يوجد قبول أو دمج لأي PR برمجي ضمن هذا التحديث. سالم يحتفظ بقرار ACCEPTED / CHANGES_REQUIRED / REJECTED والدمج النهائي.


---

## تصحيح مرجع Artifact لتشغيل توثيق سالم — 2026-12-10

[VERIFIED] اكتمل CI #48516914490 بنجاح على exact HEAD `0c362ac465ec403c1b14d0c7465a94ffbafe00df`: Android scope guard وLint وUnit/Robolectric وDebug APK ورفع artifact PASS؛ Signed Release SKIPPED لأن الحدث pull_request.
- **Artifact الصحيح:** #16391466868، الاسم `samavod-debug-58e6188961d991ec43b59a6a1afd5cdead8c8739`، الحجم 3,854,777 bytes.
- أي رقم Artifact مختلف أُدرج في ملحق هذه المراجعة قبل التحقق من API كان غير صحيح؛ هذا التصحيح هو المرجع المعتمد ولا يحذف السجل التاريخي.
- أُضيف هذا الملحق التوثيقي بعد تشغيل CI، ولذلك يلزم CI جديد على exact report-bearing HEAD الناتج قبل الدمج.


---

## تصحيح مرجع Artifact لتشغيل توثيق سالم — 2026-12-10

[VERIFIED] CI #48516914490 SUCCESS على exact HEAD `0c362ac465ec403c1b14d0c7465a94ffbafe00df`: Android scope guard وLint وUnit/Robolectric وDebug APK ورفع artifact PASS؛ Signed Release SKIPPED لحدث pull_request.
- Artifact الصحيح: #16391466868، الاسم `samavod-debug-58e6188961d991ec43b59a6a1afd5cdead8c8739`، الحجم 3,854,777 bytes.
- أي رقم Artifact مختلف في ملحق سابق كان غير صحيح؛ هذا التصحيح هو المرجع المعتمد ويحافظ على السجل التاريخي.
- هذا الملحق يغير التقرير؛ يلزم CI جديد على exact report-bearing HEAD الناتج قبل الدمج.

## أحدث الحالة التشغيلية بعد دمج KH-004 — 2026-12-10

### main والدمج
- main الحالي: af8588652b978bac1f13c7e2c2750d7350774871.
- KH-004 / PR #137: ACCEPTED وMERGED في af8588652b978bac1f13c7e2c2750d7350774871 بعد مراجعة سالم المستقلة. أضاف حذفاً ذرياً لفهرس الحساب وسجلات الفحص مع منع الحذف أثناء Running/Paused/Interrupted، بما في ذلك TEMP.
- Main CI #48521640724 SUCCESS على exact merge SHA؛ Android Lint وUnit/Robolectric وDebug APK وSigned Release APK PASS. Debug artifact #16391998792 (3,854,429 bytes)، Release artifact #16392361648 (2,673,198 bytes).

### المهام النشطة
- KH-003 / PR #136: HEAD 8fa5d7a9dce77957d76e415ed5091c603faac568؛ CI #48519779227 SUCCESS، artifact #16390799479. المراجعة البرمجية الأولية إيجابية: query/filter results وIME submit once و14dp spacing وRTL/LTR. الفرع ما زال قديماً بالنسبة إلى main الجديد؛ خالد مطالب بدمج main af858865 بدمج عادي، والحفاظ على تغييرات KH-004 في MainActivity، ثم تحديث التقرير وتشغيل CI على الرأس النهائي. الحالة UNDER_PRIMARY_REVIEW.
- KH-005 / PR #146: تحليل Prompt 9 فقط، HEAD 7d3df41289bae18187e1689db1e31ee9264d8c1c؛ CI #48521623851 SUCCESS، artifact #16393421050 (3,851,483 bytes). التقرير يحدد فجوات thumbnail rendering وبحث/فرز حلقات المسلسل ودلالة modified مقابل addedAt واختبارات التشغيل. يجب تحديث التحليل بعد main الجديد. لا كود ولا ملكية MainActivity مفوضة.
- AI-021 / PR #145: HEAD 12b5974355953f145c73a0add34d52114cc2b1b2؛ CI #48521120535 SUCCESS، artifact #16392965933 (3,854,475 bytes). مراجعة اختبارات Analytics/lifecycle إيجابية مبدئياً؛ يلزم مزامنة الفرع مع main الجديد ثم CI نهائي.
- AI-027 / PR #91: HEAD c1498de00f904e724986fc0d683385e6f3575a67؛ CI #48521133747 SUCCESS، artifact #16391701983 (3,855,526 bytes). مراجعة اختبارات Favorites/Recent DB إيجابية مبدئياً؛ يلزم مزامنة main ثم CI نهائي.
- AI-028 / PR #99: HEAD b234d71668f8548fe644a30780648f66f94beacd؛ CI #48521142286 SUCCESS، artifact #16393210586 (3,870,957 bytes). الاختبارات تشمل compact scrolling/footer وpause/resume وActivity recreation؛ المراجعة إيجابية مبدئياً؛ يلزم مزامنة main ثم CI نهائي.
- AI-019 report correction / PR #144: تقرير ما بعد دمج AI-019/PR #127، HEAD d2168872d46fc03348855951d3a8065e1a2047df، CI #48511023694 SUCCESS، artifact #16387206167. PR توثيقي فقط، Draft/Open، محفوظ للمراجعة.

### بوابات وتعارضات
- لا قبول نهائي لـKH-003 أو AI-021/027/028 حتى مزامنة current main وCI على exact final HEAD ومراجعة سالم.
- KH-003 وKH-005 لا يملكان حالياً حق تعديل MainActivity بالتوازي؛ لا يبدأ تنفيذ KH-005 حتى تثبيت ملكية الملفات بقرار سالم.
- Prompt 9 ما زال مفتوحاً: Grid موجود، لكن thumbnails المتاحة لا تُعرض؛ تفاصيل المسلسل لا توفر بحثاً/فرزاً داخلياً؛ addedAt غير موجود في نموذج البيانات؛ اختبار التشغيل الحي مؤجل.
- Prompt 17 NOT STARTED. هاتف فعلي وSAF provider وOpenList live وتشغيل وسائط حقيقية والترقية/الاستعادة على جهاز NOT_RUN/DEFERRED.
- PR #140/#134/#135/#122/#113/#83/#71 محفوظة ولا تُحذف؛ تتم تسوية المحتوى الفريد لاحقاً.

## AI-022 — Prompt 11 / Account comparison isolation

- PR #147، HEAD 44bd7f8cc6337e01a5eea4446bc0862b26a20cd3، current main af8588652b978bac1f13c7e2c2750d7350774871، 4 ahead / 0 behind.
- CI #48524030568 SUCCESS: scope guard، Lint، Unit/Robolectric، Debug APK/artifact؛ artifact #16394212570، 3,855,888 bytes؛ Signed Release skipped في PR workflow.
- يملك AI-022 ملفي AccountComparisonIndexPolicyTest.kt وAccountComparisonOperationOwnershipTest.kt وتقرير AI-022. لا تغييرات production أو DB أو MainActivity.
- بعد تحديث التقرير بنتيجة CI، يشغّل علي CI على exact report-bearing HEAD ثم يسلّم لسالم. لا merge ذاتي.
- عند وصول خالد إلى KH-009، نطاقه UI/state فقط في ملفات منفصلة؛ لا يلمس ملفات AI-022.

## تصحيح الحالة بعد مزامنة فروع علي وفتح AI-022 — 2026-12-10

### الحالة المؤكدة
- main = af8588652b978bac1f13c7e2c2750d7350774871؛ main CI #48521640724 SUCCESS (Lint، Unit/Robolectric، Debug APK، Signed Release APK).
- KH-004/#137 ACCEPTED وMERGED عند af8588652b978bac1f13c7e2c2750d7350774871.
- AI-021/#145: synchronized HEAD 8d85b7028cdc90597afbd93a8a4b27b1538a6473، 11 ahead / 0 behind، CI #48523996658 SUCCESS، artifact #16394217189 (3,859,191 bytes).
- AI-027/#91: synchronized HEAD d55e854335b93755e9eb776e632c7956e55e42f6، 29 ahead / 0 behind، CI #48524007600 SUCCESS، artifact #16393917874 (3,857,636 bytes).
- AI-028/#99: synchronized HEAD f406360a513e39b92581ed8a7b77e29ca9fae5a9، 37 ahead / 0 behind، CI #48524017418 SUCCESS، artifact #16394042226 (3,873,586 bytes).
- AI-022/#147: HEAD 44bd7f8cc6337e01a5eea4446bc0862b26a20cd3، 4 ahead / 0 behind، CI #48524030568 SUCCESS، artifact #16394212570 (3,855,888 bytes). Test-only/report-only.
- تقارير علي الثلاثة AI-021/027/028 تحتاج ملحقاً يربط merge commit الحالي ونتيجة CI/artifact، ثم CI على exact report-bearing HEAD النهائي؛ لا تغييرات production مطلوبة حالياً. AI-022 يحتاج تحديث تقريره بنتيجة CI ثم CI على report-bearing HEAD.
- KH-003/#136 ما زال على HEAD 8fa5d7a9... المبني على main السابق؛ CI #48519779227 SUCCESS على الرأس القديم. يجب دمج main الحالي بدمج عادي وحفظ تغييري KH-004 وKH-003 في MainActivity، ثم تحديث التقرير وCI.
- KH-005/#146 تحليل Prompt 9 فقط، CI #48521623851 SUCCESS على HEAD 7d3df412... المبني على main السابق. يلزم تحديث التحليل على main بعد KH-004؛ لا كود ولا ملكية ملفات ممنوحة.
- PR #144 تقرير AI-019 بعد الدمج: CI #48511023694 SUCCESS على HEAD d2168872...، artifact #16387206167؛ يبقى Draft/Open للمراجعة.
- PR #143 توثيق سالم: HEAD f8d88ea6ffc715782c625f60f7df852e04f6edce، CI #48524156934 SUCCESS، artifact #16394272524 (3,858,991 bytes). هذا CI يخص الرأس السابق قبل ملحق AI-022 التالي؛ يلزم CI جديد على الرأس الناتج.
 
### تثبيت ملكية Prompt 11
- AI-022 / PR #147 يملك حصرياً ملفي AccountComparisonIndexPolicyTest.kt وAccountComparisonOperationOwnershipTest.kt وتقرير AI-022. اختبارات العملية متعددة الحسابات وunknown scope وحالات الفهرس partial/cancelled/unknown.
- KH-009 لاحقاً يقتصر على فجوات UI/state في ملفات اختبار منفصلة، ولا يحرر الملفين أو يعيد هذه assertions. لا كتابة متزامنة.
 
### Prompt 9 وتصحيح سجل المطابقة
- Grid والبحث/الفرز العام للأفلام والمسلسلات موجودة. FileItem.thumbnail يقرأ من OpenList لكنه لا يُعرض في بطاقات Grid؛ تفاصيل المسلسل لا توفر بحثاً/فرزاً داخلياً؛ FileItem/RemoteEntry لا يحتويان addedAt، والفرز الزمني يعتمد modified؛ اختبار التشغيل الحقيقي وفشل الاتصال غير مكتمل.
- Prompt 17 NOT STARTED؛ هاتف فعلي وSAF provider وOpenList live وتشغيل الوسائط والترقية/الاستعادة NOT_RUN/DEFERRED.
- لا دمج لأي PR من أعمال علي أو خالد في هذا التحديث. سالم وحده يقرر القبول والدمج.

## طابور علي بعد مزامنة main — 2026-12-10

- AI-021/#145: 8d85b702... CI #48523996658 SUCCESS؛ تقرير/PR correction مطلوب.
- AI-027/#91: d55e8543... CI #48524007600 SUCCESS؛ تقرير/PR correction مطلوب.
- AI-028/#99: f406360a... CI #48524017418 SUCCESS؛ تقرير/PR correction مطلوب.
- AI-022/#147: 44bd7f8c... CI #48524030568 SUCCESS؛ append result to report and run CI on new report-bearing HEAD.
- لا merge ذاتي. لا commit إضافي بعد CI النهائي لمجرد تكرار حلقة CI؛ استخدم PR body لتوثيق آخر exact-head run.

## تصحيح ما بعد دمج PR #143 — 2026-12-10

### main ونتائج الدمج
- main الحالي: 3613e524bb9fc75a39d989f581ad8a15e7880df0.
- PR #143 (توثيق سالم) MERGED عند SHA أعلاه: 21 ملفاً توثيقياً، 2,060 إضافة، صفر حذف.
- Main CI بعد الدمج: #48526302431 SUCCESS على exact main SHA؛ Android Lint وUnit/Robolectric وDebug APK وSigned Release APK PASS.
- Debug artifact #16398435246 (3,857,062 bytes)، Release artifact #16395481596 (2,673,194 bytes).
- KH-004 / PR #137 مدمج عند af8588652b978bac1f13c7e2c2750d7350774871؛ main CI #48521640724 SUCCESS.

### مهام علي
- AI-021/#145: HEAD 8d85b7028cdc90597afbd93a8a4b27b1538a6473، CI #48523996658 SUCCESS، artifact #16394217189. 11 ahead / 0 behind. التقرير ووصف PR يحتاجان تصحيحاً نهائياً بعد المزامنة.
- AI-027/#91: HEAD d55e854335b93755e9eb776e632c7956e55e42f6، CI #48524007600 SUCCESS، artifact #16393917874. 29 ahead / 0 behind. التقرير ووصف PR يحتاجان تصحيحاً نهائياً.
- AI-028/#99: HEAD f406360a513e39b92581ed8a7b77e29ca9fae5a9، CI #48524017418 SUCCESS، artifact #16394042226. 37 ahead / 0 behind. التقرير ووصف PR يحتاجان تصحيحاً نهائياً.
- AI-022/#147: HEAD 44bd7f8cc6337e01a5eea4446bc0862b26a20cd3، CI #48524030568 SUCCESS، artifact #16394212570. اختبار فقط؛ التقرير يحتاج تسجيل نتيجة CI ثم CI على report-bearing HEAD الجديد.
- جميع نتائج CI أعلاه تخص الرؤوس المذكورة؛ لا تعني ACCEPTED أو MERGED. لا تغييرات production مطلوبة في هذه الشرائح الحالية.
- ملكية AI-022: حصرياً AccountComparisonIndexPolicyTest.kt وAccountComparisonOperationOwnershipTest.kt وتقرير AI-022. KH-009 لخالد لاحقاً UI/state فقط بملفات منفصلة؛ يمنع تعديل ملفات AI-022 أو تكرار assertions.

### مهام خالد
- KH-003/#136: HEAD 8fa5d7a9dce77957d76e415ed5091c603faac568، CI #48519779227 SUCCESS على main السابق. لم تتم مزامنة الفرع بعد مع main الحالي 3613؛ التقرير أيضاً يحتاج تصحيحاً. المطلوب merge عادي لـmain الحالي، حل MainActivity مع الحفاظ على KH-004 وKH-003، تحديث التقرير وPR، ثم CI exact-head.
- KH-005/#146: تحليل Prompt 9 فقط، HEAD 7d3df41289bae18187e1689db1e31ee9264d8c1c، CI #48521623851 SUCCESS على main السابق. سالم تحقق أن findings لا تزال صحيحة على main الجديد: thumbnails تُقرأ ولا تُعرض، تفاصيل المسلسل بلا بحث/فرز داخلي، ولا يوجد addedAt في FileItem/RemoteEntry. أضف ملحقاً يؤكد post-KH-004 main ويصحح تداخل PR #137 إلى MERGED؛ لا تنفيذ كود أو ملكية MainActivity حتى قرار سالم.
- لا تعديل متزامن على MainActivity بين خالد وعلي. لا تبدأ KH-009 قبل احترام ملكية AI-022 المحددة أعلاه.

### AI-019 والتاريخ
- AI-019 / PR #127 ACCEPTED/MERGED عند 6dfe80a596744859dbf2abd08cd03e43a439f9fd.
- PR #144 تصحيح تقرير فقط، HEAD d2168872d46fc03348855951d3a8065e1a2047df، CI #48511023694 SUCCESS، artifact #16387206167؛ التقرير نفسه ما زال يحتاج ملحقاً نهائياً يسجل هذا التشغيل قبل المراجعة/الدمج.

### Prompt 9 وPrompt 17
- Prompt 9: Grid والبحث/الفرز العام موجودة؛ FileItem.thumbnail متاح من OpenList لكنه غير معروض؛ تفاصيل المسلسل بلا بحث/فرز داخلي؛ FileItem/RemoteEntry لا يحتويان addedAt والفرز الزمني يعتمد modified؛ اختبار تشغيل حقيقي وفشل الاتصال غير مكتمل.
- Prompt 17 NOT STARTED؛ جهاز فعلي وSAF provider وOpenList live وتشغيل وسائط وترقية/استعادة APK NOT_RUN/DEFERRED.
- PR #140/#135/#134/#122/#113/#83/#71 محفوظة للمحتوى الفريد؛ لا حذف ولا دمج snapshots قديمة.
- سالم وحده يقرر ACCEPTED / CHANGES_REQUIRED / REJECTED والدمج النهائي.

---

## تصحيح AI-023 بعد مراجعة PR #107 وAI-027 — 2026-12-10
- [VERIFIED] لا يبدأ علي AI-023 كتنفيذ UI مكرر: PR #107 المدمج يغطي Favorites/Recent search/sort/type/empty states/remove/clear/account isolation/RTL/LTR/unavailable-path actions؛ وAI-027/#91 المدمج يغطي DB duplicate/update/account scope/clear/recreation/stale path.
- PR #149 هو تقرير تسوية فقط. لا يُعتمد ادعاء اكتمال Prompt 14 كله: تبقى لـKH-010 فجوتان محددتان، اختبار UI لإضافة favorite لملف ومجلد، واختبار عرض Recent row لحقول label/kind/account/path/opened.
- AI-024/Prompt 15 وAI-025/Prompt 16 يتداخلان مع KH-011/KH-012؛ AI-026/Prompt 0 يتداخل مع KH-003. لا يبدأ علي أياً منها دون قرار ملكية جديد. إذا لم يوجد تكليف مستقل، يبقى على تقارير التسوية والمراجعة فقط.
- لا يُسجل Prompt 14 مغلقاً بالكامل قبل معالجة KH-010 للفجوتين وPrompt 17 للـ live QA.

---

## أحدث main وقرار AI-023 — 2026-12-10
- Latest main `457de715207c760617cf7ee84ca19a62804aaa6e`; Main CI #48538432883 SUCCESS.
- PR #149 retry CI #48536576626 SUCCESS على HEAD السابق `f52a687fecf60d72351549537f5690cd2b2845b1`, artifact #16402761756. لا قبول بعد: يجب تعديل التقرير حسب ملاحظات سالم، مزامنة main 457de بدمج عادي، ثم CI exact-head جديد.
- AI-023 كتطبيق مستقل لعلي متجاوز بالتغطية الموجودة في PR #107 وAI-027/#91. فجوتا KH-010 فقط: UI Add Favorite للملف/المجلد، وRecent row metadata display. لا يبدأ علي AI-024/025/026 المتداخلة.


## تحديث طابور علي — 2026-12-10

- AI-023 / PR #149 تقرير reconciliation بدأ بالفعل؛ أكمله حتى تصحيح التقرير، مزامنة main الحالي، وCI exact-head. لا تبدأ AI-024..AI-026 القديمة؛ أصبحت PAUSED / SUPERSEDED FOR SEQUENCING.
- الطابور الجديد بعد إغلاق AI-023: AI-029 Prompt 1 Dashboard UI → AI-030 Prompt 2 File Manager interactions → AI-031 Prompt 4 Operations UI. الفروع والتقارير والاعتماديات موضحة في `docs/AI_WORK_ASSIGNMENTS.md` وIssue #77.
- لا تبدأ UI قبل تسليم عقد البيانات/الواجهة من خالد أو عقد OpenList من سالم حسب المهمة. لا تلمس ملفات خالد/سالم المحجوزة.
- استمر في automated CI tests/Lint/build كحاجز PR؛ لا تنفذ real-device/SAF/OpenList-live/playback/upgrade/restore QA قبل Prompt 17.
