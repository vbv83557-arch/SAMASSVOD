# تقرير سالم — إصلاح مرجع Gradle Action في Android CI

**التاريخ:** 2026-12-12  
**المستودع:** vbv83557-arch/SAMASSVOD  
**PR:** #190  
**الفرع:** `ai/salem/android-ci-team-branches-2026-12-12`

## السبب المثبت
كان ملف `.github/workflows/android-ci.yml` يشير إلى:

`gradle/actions/setup-gradle@0b6dd653ba04f4f93bf581ec31e66cbd7dcb644d`

المرجع طوله 40 خانة، لكنه غير موجود كـ commit في مستودع `gradle/actions` (GitHub API أعاد `No commit found for SHA`). لذلك كان المرجع غير صالح، رغم أن اسم الـ Action موجود ضمن قائمة السماح.

## الإصلاح
استبدال المرجع فقط بـ commit صالح ومثبت بالكامل:

`gradle/actions/setup-gradle@e8fca55a592a1b6a1217db26eec54c8faaf5aceb`

تم التحقق من GitHub API أن هذا هو commit الخاص بإصدار `gradle/actions v6.5.0`، وأن الملف `setup-gradle/action.yml` موجود في ذلك المرجع. لم تتغير خطوات Android أو إصدار Gradle المحدد أو triggers أو إعدادات التوقيع.

## التغيير في هذا التسليم
- `c6489d25003e1ce2dda41c7f2e9ef7c5a9189b61` — إصلاح مرجع setup-gradle.
- يبقى توسيع push trigger إلى `main` و`ai/**` كما هو في PR #190.
- تبقى pull_request إلى main وworkflow_dispatch كما هما.

## التحقق
- [x] التحقق من أن SHA القديم غير موجود في مستودع Gradle.
- [x] التحقق من أن SHA الجديد موجود كـ commit كامل.
- [x] التحقق من وجود تعريف Action في SHA الجديد.
- [ ] CI على HEAD النهائي بعد إضافة هذا التقرير — بانتظار GitHub Actions.
- [ ] مراجعة نتيجة Lint وUnit/Robolectric وDebug APK؛ لا يُدّعى نجاحها قبل ظهور نتيجة فعلية.

## القرار
لا دمج قبل نجاح CI على exact final HEAD ومراجعة نتيجة التشغيل. لا تغيير في كود التطبيق أو قاعدة البيانات أو التوقيع أو OpenList.


---

## ملحق تحقق لاحق — 2026-12-12 / exact HEAD بعد إصلاح Gradle SHA

هذا الملحق يصحح حالة الانتظار أعلاه؛ لم تُحذف الملاحظات التاريخية.

- **Exact source HEAD:** `b072a66cbfd14b8112af09e48e89bb48be820f1b`.
- **Android CI Push:** [run #49002041273](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49002041273) — SUCCESS. اجتازت خطوات checkout وscope guard وJDK 21 وAndroid SDK وSet up Gradle ثم Android Lint + Unit/Robolectric + Debug APK ورفع التقارير/Artifact.
- **Android CI Pull Request:** [run #49002046564](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49002046564) — SUCCESS على SHA نفسه؛ اجتازت خطوات Lint + Unit/Robolectric + Debug APK ورفع Artifact.
- **CodeQL / PR checks:** اكتمل Analyze (actions) وAnalyze (java-kotlin) وCodeQL بنجاح على SHA نفسه.
- **Debug artifact:** #16628836566، `samavod-debug-b072a66cbfd14b8112af09e48e89bb48be820f1b`، الحجم 3,968,461 bytes.
- **Signed Release في PR:** SKIPPED حسب شرط workflow الذي يقصر التوقيع على main؛ لا يُعد هذا فشلاً.
- **Current main baseline:** `d1edfd446921fc94b4d33803af8e941351798714` اجتاز [workflow_dispatch run #49001748738](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49001748738)، بما في ذلك Signed Release APK. Debug artifact #16628387357 (3,963,804 bytes)، Signed Release artifact #16628403033 (2,722,137 bytes).

**تصحيح دقة:** التغيير في هذا PR لا يقتصر على Gradle SHA؛ فهو أيضاً يوسع push trigger إلى `main` و`ai/**`. لم تتغير خطوات البناء أو إصدار Gradle أو شروط التوقيع. لذلك فإن عبارة «لم تتغير triggers» في القسم التاريخي أعلاه غير دقيقة، ويُقرأ هذا الملحق كتوضيح حاكم.

هذه النتائج تثبت نجاح Android CI على exact HEAD المذكور، لكنها لا تعني قبول PR #190 أو دمجه. PR ما زال Draft/Open؛ لا دمج قبل اكتمال طوابير علي وخالد وسعود ومراجعة سالم المستقلة للدفعة.


---

## التحقق المستقل وتوضيح سببية CI — 2026-12-13 (Independent verification and CI-causality clarification — 2026-12-13)

This addendum refines the earlier root-cause wording without deleting historical evidence.

- **Current PR #190 HEAD:** `e875db6bf36367a74e312ca06945b7b1c2c3410f`.
- **Android CI:** run #49003240269 SUCCESS on that exact HEAD; Unit tests and Debug APK job passed. Signed Release was SKIPPED under the pull_request policy.
- **CodeQL:** Analyze(actions) and Analyze(java-kotlin) both SUCCESS on that exact HEAD.
- **New Gradle Action pin:** `e8fca55a592a1b6a1217db26eec54c8faaf5aceb` was independently fetched from upstream `gradle/actions`; `setup-gradle/action.yml` exists at that exact commit.
- **Main baseline:** main remains `d1edfd446921fc94b4d33803af8e941351798714`. Android workflow_dispatch run #49001748738 SUCCESS on that exact SHA, including Signed Release; dynamic run #48996848015 also SUCCESS on the same SHA. Push run #48996849223 ended `startup_failure`.
- **Causality correction:** the old Gradle SHA `0b6dd653ba04f4f93bf581ec31e66cbd7dcb644d` currently fails upstream commit lookup, but the successful workflow_dispatch and dynamic runs on the same main SHA mean the push-event `startup_failure` is **not proven** to have been caused by that reference. No runner/job evidence establishes that causal link. The defensible finding is that the old action pin is currently unresolvable by the upstream commit API and should be replaced; the root cause of run #48996849223 remains unconfirmed.
- **Trigger-scope clarification:** PR #190 changes two things: (1) the setup-gradle action pin, and (2) the push trigger to include `ai/**`. The second change may produce a push CI run as well as the pull_request CI run for the same commit once a team branch has an open PR. This is intentional only if pre-PR branch validation is required; otherwise it is duplicate pipeline work and should be evaluated separately. No app code, Gradle version, signing condition, or secrets were changed.
- **Decision:** PR #190 remains OPEN/DRAFT and unmerged. Its exact-head CI is green, but that is not acceptance. The team batch gate remains closed until all owner queues and review findings are closed; after that, review the full workflow diff and verify Main CI after any eventual merge.


---

## التحقق الدقيق من HEAD الحامل للتقرير — 2026-12-13 (إلحاق فقط) (Exact report-bearing HEAD verification — 2026-12-13 (append-only))

The following evidence supersedes the earlier PR-head references above; historical entries are retained.

- **Exact source / report-bearing HEAD:** `83a95747a0ac4ea73a208875da77b8dd9aa7f432` on `ai/salem/android-ci-team-branches-2026-12-12`.
- **Android PR CI:** [run #49098494392](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49098494392) — SUCCESS on this exact SHA. Checkout, standalone-scope guard, JDK 21, Android SDK, Gradle setup, Android Lint, Unit/Robolectric tests, Debug APK build and artifact upload all succeeded.
- **Android push CI:** [run #49098490127](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49098490127) — SUCCESS on the same exact SHA.
- **Android dynamic CI:** [run #49098490118](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49098490118) — SUCCESS on the same exact SHA.
- **CodeQL:** both Analyze (actions) and Analyze (java-kotlin) succeeded on the same exact SHA (associated with run #49098490118 / PR checks).
- **Debug artifact:** #16669761165, `samavod-debug-58a54137086d3adf8a459ec98e4c98adcd736f6e`, 3,968,015 bytes; not expired at verification time.
- **Signed Release:** SKIPPED for pull_request and team-branch push events by design. This is not recorded as PASS.
- **Scope:** the PR diff remains limited to `.github/workflows/android-ci.yml` and this Salem report. No application source, tests, database/migrations, signing identity/configuration, OpenList, authentication, sessions, or user data changed.
- **Main baseline:** `d1edfd446921fc94b4d33803af8e941351798714`. Its push run #48996849223 remains `startup_failure`; successful workflow_dispatch evidence on the same SHA does not establish the cause of that push startup failure.

This addendum itself creates a new report-bearing HEAD. Therefore the above CI evidence is for the predecessor source HEAD `83a95747...` only; fresh Android CI and CodeQL on the new report-bearing HEAD are required before this PR can be marked ready or accepted. PR #190 remains Draft/Open/unmerged pending that exact-head verification and the project batch review gate.


---

## تصحيح إضافي حاسم — 2026-12-13 / مراجعة سجل Runner وملف علي الفعلي

هذا الملحق يصحح الاستنتاج السابق حول مرجع Gradle، ويحدد بدقة سبب فشل AI-032. لا تُحذف الملاحظات التاريخية، لكن هذا التصحيح هو المرجع الحاكم عند التعارض.

### 1) مرجع Gradle القديم
- سجل Runner في Android CI [#49099111686](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49099111686)، على main SHA `d1edfd446921fc94b4d33803af8e941351798714`، يعرض صراحةً:
  `Download action repository 'gradle/actions@0b6dd653ba04f4f93bf581ec31e66cbd7dcb644d'`
  ثم يكمل إعداد Gradle ويشغّل مهام Android.
- لذلك أسحب الادعاء السابق بأن SHA هذا غير موجود/غير قابل للتنزيل؛ سجل Runner الفعلي يثبت أنه تم تنزيله واستخدامه. نتيجة استعلام API السابقة كانت غير كافية/مضللة.
- استبداله في هذا PR بـ`e8fca55a592a1b6a1217db26eec54c8faaf5aceb` تحديث إلى مرجع مثبت آخر، لكنه **ليس السبب المثبت** لفشل startup في AI-032.

### 2) سبب AI-032 المثبت من مصدر الفرع
- ملف `.github/workflows/android-ci.yml` على فرع علي الحالي `ai/ali/prompt-5-more-hub-ui`، HEAD `db4e88ebb7d2ef7268a0ff8a7f06d249f1d6ffa9`، يحتوي فعلياً على أربعة مراجع Tags:
  - `actions/checkout@v4`
  - `actions/setup-java@v4`
  - `gradle/actions/setup-gradle@v4`
  - `actions/upload-artifact@v4`
- هذه المراجع لا تحقق سياسة المستودع التي تشترط pin كامل SHA. هذا يطابق رسالة startup policy المرفقة في متابعة المالك، ويفسر فشل Android CI #49103666759 قبل إنشاء أي Jobs.
- Dynamic/CodeQL run [#49103660736](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49103660736) نجح على نفس SHA، لكنه لا يشغّل Android build ولا يعوض Android CI الفاشل.
- PR #190 يحدّث workflow المشترك إلى SHA pins كاملة، ويضيف push trigger لفروع `ai/**`. بعد دمجه فقط، على علي مزامنة main إلى فرعه بدمج عادي، والتحقق من workflow الفعلي، ثم تشغيل Android CI على exact final HEAD.

### 3) حالة PR #190 بعد إعادة المحاولة
- PR #190 HEAD: `3293227339d00330513827003aa2f35e9974772c`.
- Android PR CI #49099045732: SUCCESS.
- Android Push CI #49099040264 attempt 2: SUCCESS على نفس HEAD. Signed Release = SKIPPED وفق سياسة branch event، وليس PASS.
- لا يزال PR #190 Draft/Open وغير مدمج. يلزم exact-head CodeQL reconciliation والمراجعة الكاملة وبوابة الدفعة قبل قرار القبول أو الدمج.

### القرار
لا أزعم أن تغيير Gradle SHA هو السبب الجذري. السبب المحدد لفشل AI-032 الحالي هو استخدام Tags `@v4` في workflow فرع علي. PR #190 يعالج workflow المشترك ويتيح CI على فروع الفريق. لا تغييرات تطبيقية أو DB أو توقيع أو بيانات مستخدم في هذا الإصلاح.


---

## التحقق الدقيق من HEAD الحالي الحامل للتقرير — 2026-12-13 (إضافة فقط) (Exact current report-bearing HEAD verification — 2026-12-13 (append-only))

- **Exact HEAD immediately before this supplement:** `6ba647e91ef3cec9752ab58d2ddcc17b92410647`.
- **Android PR CI:** [#49108733093](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49108733093) — SUCCESS on this exact SHA. Lint, Unit/Robolectric, Debug APK and artifact upload succeeded; Signed Release was SKIPPED as expected for pull_request.
- **Android Push CI:** [#49108729109](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49108729109), attempt 2 — SUCCESS on the same exact SHA. Attempt 1 failed during Gradle dependency resolution with many unresolved artifacts; the log did not establish an HTTP status, so it is not attributed to 429. Attempt 2 passed without source/test changes.
- **Push Debug artifact:** #16674292170, `samavod-debug-6ba647e91ef3cec9752ab58d2ddcc17b92410647`, 3,964,016 bytes, SHA-256 `8f5555a0b86f7d598a8ebaba635449e7bce0909be137eabb3aa8a3a77d3aaf98`.
- **Dynamic / CodeQL:** [#49108728807](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49108728807) — SUCCESS; Analyze(actions) and Analyze(java-kotlin) both succeeded on the same SHA. The CodeQL summary check also reports SUCCESS on this SHA.
- **Causal correction remains binding:** the old main Gradle SHA `0b6dd653ba04f4f93bf581ec31e66cbd7dcb644d` was downloaded and Gradle setup completed in Runner #49099111686. Do not call it invalid. AI-032's verified policy violation is its four floating `@v4` action refs; PR #190 provides the shared SHA-pinned workflow for team branches.
- **Scope:** the PR still changes only `.github/workflows/android-ci.yml` and this Salem report. Push `ai/**` plus PR triggers cause both workflows to run for commits on an open PR branch; this is a deliberate additional pre-PR branch-validation path but doubles CI for open PR updates. Revisit only if the owner chooses to remove redundant push validation; no app behavior is affected.
- **This supplement creates a new report-bearing HEAD.** The CI above is for predecessor `6ba647e...` only. Fresh Android CI and CodeQL are required on the resulting HEAD. PR #190 remains Draft/Open/unmerged pending that exact-head run and full batch review.
