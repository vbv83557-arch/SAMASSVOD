# Prompt 18 — ملحق مطابقة main الحالي (Prompt 18 — Current-main reconciliation addendum)

**Date:** 2026-12-14  
**Production baseline:** `f83148e9f110ecc2365bcb1b9ce40eb0385ac2dc`  
**Supersedes historical operational snapshots in:** `SA-PUBLIC-READINESS-2026-12-12.md` (ملف غير موجود في المستودع؛ ذُكر هنا كمرجع تاريخي فقط)
**Decision:** CHANGES_REQUIRED — no merge or public release authorization.

## الحقائق الحالية (Current facts)

- PR #187 is merged at `f83148e9f110ecc2365bcb1b9ce40eb0385ac2dc`. Its post-merge Android CI #49302440141 and Dynamic/CodeQL #49302438395 both succeeded on that exact SHA. The merge only adds preventive ignore rules; it does not certify Git history or rotate credentials.
- The earlier PR #188 branch was based on `e73fa2e2ff26929c93de28d26a4d71dececdebb7`, 6 commits ahead / 19 behind current main and diverged. Its head `85b0cfdedda7e2574850898934c286cf9a32980e` had no independent review.
- Android CI #48989498545 failed before runner allocation (`runner_id: 0`, no steps/logs). Root cause remains NOT ESTABLISHED; this is not a diagnosed Android test/build failure, and no passing Android result is claimed for that head.
- Repository visibility remains PRIVATE. Public readiness remains NOT READY.

## المطابقة المنفذة في هذا الفرع (Reconciliation performed in this branch)

This branch starts directly from the current production main and changes only `.github/workflows/android-ci.yml` plus this report. It preserves main's CI reliability features while layering in Prompt 18's security controls:

- Preserves `push` triggers for `main` and `ai/**`.
- Preserves Robolectric Maven artifact caching.
- Preserves separate Lint, Debug APK, and Robolectric test steps.
- Preserves the bounded retry only for the documented `MavenArtifactFetcher.java:129` IOException signature; all other failures remain fatal.
- Pins checkout v5, setup-java v5, Gradle setup v4.4.3, and upload-artifact v5 to immutable full commit SHAs.
- Sets workflow-level permissions to empty and grants only `contents: read` to the build and release jobs.
- Sets `persist-credentials: false` for both checkout steps.
- Prevents debug/test artifact upload for fork-originated pull requests and reduces debug artifact retention to 7 days.
- Removes the ephemeral release keystore under `if: always()`.

## التحقق والبوابات المتبقية (Validation and remaining gates)

- This is a new current-main-based candidate; it requires fresh exact-head Android CI and independent full-diff review. No test result is claimed until observed.
- No LICENSE, SECURITY.md reporting contact, or CODEOWNERS ownership is invented; owner decisions remain required.
- Full-history/all-refs secret scanning remains NOT RUN. No history rewrite or credential rotation is claimed.
- External CircleCI project/webhook disconnect remains NOT VERIFIED.
- Prompt 17 physical-device, live SAF/OpenList/auth/session, playback, install/upgrade and real backup/restore checks remain NOT_RUN.
- Keep repository PRIVATE. Do not merge until review and exact-head CI pass; after any merge, wait for Main CI on the exact merge SHA before another merge.

Coordination: [Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77).


## التحقق من CI للـHEAD الدقيق — 2026-12-14 (Exact-head CI verification — 2026-12-14)

The initial report-bearing candidate HEAD `e294a41a4d9ac43f1fe87b718cc4cad330ac040c` completed all observed automated checks successfully:
- Android PR run #49305507089: SUCCESS. Android scope guard, JDK/SDK/Gradle setup, Robolectric Maven cache, Android Lint, Debug APK build, Robolectric unit tests, and debug/test report upload all completed successfully. Signed Release was SKIPPED under pull-request policy.
- Android Push run #49305457418: SUCCESS. Lint, Debug APK, and Robolectric tests passed; Signed Release was SKIPPED because this was not a push to main.
- Dynamic/CodeQL run #49305498316: SUCCESS. Both Analyze (actions) and Analyze (java-kotlin) passed.
- GitHub compare confirms this candidate was 2 commits ahead and 0 behind its exact production base `f83148e9f110ecc2365bcb1b9ce40eb0385ac2dc`.

These results apply only to the exact HEAD above. The report update that records these results creates a new HEAD and therefore requires fresh exact-head CI. No independent review is recorded yet; this remains a blocking merge gate. The repository remains PRIVATE and Prompt 17/live-device checks remain NOT_RUN.


## تصحيح قرار المالك — ظهور المستودع (2026-12-14) (Owner decision correction — repository visibility (2026-12-14))

[VERIFIED] The repository owner explicitly confirmed that changing SAMASSVOD to **Public** was intentional. GitHub's repository API reports `private=false` / `visibility=public`; this matches the owner's decision. Any earlier statement in this document saying the repository remains PRIVATE is superseded by this correction.

This visibility decision does **not** mean public-release readiness is complete. Full-history/all-refs secret scanning remains NOT RUN; LICENSE ownership/selection, verified SECURITY.md reporting contact, CODEOWNERS mapping, and external CircleCI disconnect verification remain open or not verified. Prompt 17 physical-device and live-service QA remains NOT_RUN. Do not claim these gates passed based only on repository visibility or CI.


---

## تصحيح تشغيلي لاحق — main الحالي والرؤية المؤكدة من المالك (2026-12-14) (Superseding operational correction — current main and owner-confirmed visibility (2026-12-14))

**This section supersedes the earlier operational statements in this report that the repository remains PRIVATE or that it should be kept PRIVATE.** Those statements were historical and are not current instructions.

- The repository owner explicitly confirmed that Public visibility is intentional. GitHub repository metadata confirms `private=false` and `visibility=public`.
- Production `main` is `4625926cd33ad3d0b1f60d31ffbc06297e418539`, the squash merge of PR #215. Android CI #49316914454 and Dynamic/CodeQL #49316911308 both completed SUCCESS on that exact merge SHA.
- PR #216 branch `ai/salem/prompt-18-current-main-reconcile` was synchronized with that exact main using a normal two-parent merge commit `a29e302d6878bdb43d40fd0d63920cb89159e1df`. The merge preserved the Prompt 18 workflow and this report while incorporating current-main documentation. No rebase, force-push, or direct write to main was used.
- The workflow hardening remains a candidate only. Fresh Android pull_request, Android push, and Dynamic/CodeQL checks are required on the final report-bearing HEAD after this correction; no result is claimed here until observed.
- Public repository visibility is distinct from public-release readiness. Public-release readiness remains **NOT READY** pending: full-history/all-refs secret scanning; owner decisions for LICENSE and CODEOWNERS; a verified SECURITY.md reporting contact; and verification that external CircleCI projects/webhooks are disconnected.
- Prompt 17 remains NOT_STARTED. Physical-device Android, live SAF provider, live OpenList/auth/session, real playback, install/upgrade, and real backup/restore remain NOT_RUN. CI/Robolectric does not substitute for those checks.
- The old PR #188 snapshot remains a historical, non-current candidate; preserve its branch and records. PR #216 is the current Prompt 18 workflow-hardening candidate and must receive fresh independent approval on its final HEAD.

No application identity, namespace, signing configuration, version, database schema/migrations, user data, OpenList/auth/session contract, or localization behavior was changed by this documentation correction or the merge synchronization.


---

## التحقق الآلي عند exact-head وبوابة المراجعة المستقلة — 2026-12-14 (Exact-head automated validation and independent-review gate — 2026-12-14)

The report-bearing candidate HEAD `33fe3fbb4ce01b9931ecc1ddcf041b5813a610a4` completed the following checks successfully:

- Android pull_request run [#49321376945](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49321376945): SUCCESS. Scope guard, JDK/SDK/Gradle setup, Robolectric Maven cache, Android Lint, Debug APK, Robolectric unit tests, and same-repository debug/test artifact upload passed.
- Android push run [#49321357033](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49321357033): SUCCESS. Lint, Debug APK, and Robolectric unit tests passed.
- Dynamic/CodeQL run [#49321359857](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49321359857): SUCCESS. Both Actions and Java/Kotlin analysis jobs passed.
- Signed Release was SKIPPED on both non-main events by workflow policy; no signed-release build is claimed.
- GitHub compare confirms the branch is 6 commits ahead and 0 behind production main `4625926cd33ad3d0b1f60d31ffbc06297e418539`.

These results apply only to HEAD `33fe3fbb4ce01b9931ecc1ddcf041b5813a610a4`. This report update itself creates a new commit, so all required exact-head checks must run again on the resulting final HEAD.

SACM871's earlier APPROVED review was attached to the superseded HEAD `619b916a945892d950fb530cc2bcc084df81b141` and is now DISMISSED for the updated candidate. A fresh independent approval is still required on the final report-bearing HEAD. Review threads are currently empty. Salem's final acceptance decision and main-ruleset checks remain mandatory.

No physical-device, live SAF/OpenList/auth/session, playback, install/upgrade, or real backup/restore test is represented by these CI results. Public-release readiness remains NOT READY pending full-history/all-refs secret scanning, owner decisions for LICENSE and CODEOWNERS, a verified SECURITY.md reporting contact, and external CircleCI disconnect verification.
