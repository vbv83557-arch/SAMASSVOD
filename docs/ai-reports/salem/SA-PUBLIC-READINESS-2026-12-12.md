# SAMASSVOD Public Readiness — Salem Execution Report

**Date:** 2026-12-12  
**Owner:** Salem  
**Baseline main SHA:** `e73fa2e2ff26929c93de28d26a4d71dececdebb7`  
**Execution branch:** `ai/salem/prompt-18-public-readiness`  
**Status:** NOT READY — SECURITY RISKS REMAIN  
**Coordination:** [Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77)

## Executive result

This execution closes a bounded set of preventable workflow and artifact-exposure risks. It does **not** establish that every Git object and historical ref is secret-free, does not choose a software license, does not enable branch protection, and does not supply an owner-approved vulnerability disclosure contact or code-review ownership map. The repository remains PRIVATE.

The previously accepted preventive `.gitignore` change is recorded separately in [PR #187](https://github.com/vbv83557-arch/SAMASSVOD/pull/187), exact HEAD `3c5e1b97c92366f5e3098488035d5573c180e406`. It is accepted for its narrow hygiene scope and intentionally remains unmerged. This PR does not duplicate that change.

## 1. Repository baseline and team coordination

- Repository visibility observed: **Private**.
- Default branch: `main`.
- Baseline: `e73fa2e2ff26929c93de28d26a4d71dececdebb7`.
- The newest handoff file present in the current `main` tree is `docs/STATUS_HANDOFF_2026-12-10_AR.md`; there is no 2026-12-11 or 2026-12-12 handoff file in the tree. Newer operating facts were cross-checked against Issue #77 comments and current PR/run APIs.
- Open work at inspection included Ali PR #171, Khaled PRs #172/#176/#177/#178, Saud PRs #179/#180/#181 and audit PRs #182–184, plus Salem PR #187.
- The team queue is not closed: Saud had not posted a current `QUEUE_COMPLETE` after the latest scope/CI updates; #179 had exhausted its bounded CI retry with Maven Central HTTP 429; Ali's exact-head relay retry was still in progress; Khaled's #178 host/UI wiring remained blocked on shared `MainActivity.kt` ownership.
- Accordingly, this PR is independent and will not be merged until the project-wide batch gate opens.

## 2. Required repository policy files

| File | Current-main state | Decision |
|---|---|---|
| `LICENSE` | Absent | Not created. License selection is a legal decision for the project owner. |
| `LICENSE.md` | Absent | Not created; no duplicate or conflicting license notice is introduced. |
| `SECURITY.md` | Absent | Not created. A verified, owner-approved private vulnerability reporting route is still missing. |
| `CODEOWNERS` | Absent | Not created pending owner/reviewer mapping approval. |
| `.github/CODEOWNERS` | Absent | Not created for the same reason. |

No legal license text, security email, or reviewer identity has been invented. Owner decisions required: (1) choose and approve the license; (2) nominate the vulnerability disclosure route/contact; (3) confirm the GitHub users/teams that should own code review.

## 3. GitHub Actions review and changes

### Workflow ownership boundary

- `.github/workflows/android-ci.yml` is updated in this branch because it is the Android build/release workflow in Salem's security-readiness scope.
- `.github/workflows/dispatch-private-source-ci.yml` was inspected but not modified. It is the private-source CI relay, contains no external `uses:` actions to pin, and its operation is coupled to the separate SAMASSVOD_CI control repository and Saud's relay work. No ownership transfer was made.

### Pinned external actions

The Android workflow now uses immutable full commit SHAs, with the upstream release shown inline:

| Action | Pinned SHA | Upstream release evidence |
|---|---|---|
| `actions/checkout` | `fbc6f3992d24b796d5a048ff273f7fcc4a7b6c09` | v5 tag resolves to this commit; commit signature verified by GitHub. |
| `actions/setup-java` | `b6effb05e454b25005698d916606bdc6ffcbf961` | v5 tag resolves to this commit; commit signature verified by GitHub. |
| `gradle/actions/setup-gradle` | `ed408507eac070d1f99cc633dbcf757c94c7933a` | Signed v4.4.3 tag object resolves to this commit. |
| `actions/upload-artifact` | `330a01c490aca151604b8cf639adc76d48f6c5d4` | v5 tag resolves to this commit; commit signature verified by GitHub. |

### Permissions, PRs, and credentials

- Workflow-level permissions default to empty; both jobs explicitly request only `contents: read`.
- Checkout has `persist-credentials: false`; the workflow does not need a persisted GitHub credential.
- The debug artifact upload is skipped for fork-originated pull requests. Trusted same-repository PRs and main builds retain their test/debug evidence.
- Debug artifact retention is reduced from 30 days to 7 days.
- Release signing remains limited to a push or manual dispatch on `main`; fork PRs cannot enter the release job.
- The release keystore is decoded only into the ephemeral runner temp directory, passed to the Gradle release task through environment variables, then explicitly removed in an `always()` cleanup step. The keystore and passwords are not included in artifact paths.
- The relay workflow still uses `SAMASSVOD_CI_DISPATCH_TOKEN` to dispatch an exact source SHA to the separate CI repository. The workflow checks same-repository PR origin before exposing the secret; the relay was not modified in this task.

## 4. Artifact inspection — downloaded and examined samples

Both ZIPs were downloaded from the repository's Actions artifact API and inspected locally, including their nested APK ZIP contents. The checks below are bounded inspection results, not a guarantee against every possible secret format.

### Debug + test/lint reports

- Artifact ID: `16526395771`
- Name: `samavod-debug-54b17e424b7089fcc133caf1e73ba03fedd6bf50`
- Source run: `48790313062`; source SHA: `0ec02b6170d9ece8674cb640e6f8a35825db538d` (Salem status-reconcile branch, not main).
- Downloaded ZIP: 3,965,641 bytes; SHA-256: `6bd7550903008fd4b4704d4d77bfe4d32d8bf5afd3b1bc08e8ede107a7ce1bac`.
- Contents: one debug APK (3,689,046 bytes), Android Lint HTML/SARIF/text/XML outputs, and Gradle unit-test HTML reports.
- The archive and nested APK were checked for keystore/container files, local properties, environment files, database/backup paths, PEM private-key headers, common GitHub/AWS/Google key markers, and generic quoted secret assignments. No matching high-confidence secret marker or sensitive file path was found.
- The test report tree contains test class/method names and build diagnostics. That is useful for maintainers but is still internal build metadata; fork PR artifact upload is therefore now disabled.

### Signed release APK

- Artifact ID: `16521920589`
- Name: `samavod-release-254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`
- Source run: `48780177959`; source SHA: `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23` (main at that run).
- Downloaded ZIP: 2,721,131 bytes; SHA-256: `883c569eafdb62b2aece4943bb3576ffa481f190b40adce7e3198272911f7397`.
- Contents: only `app-release.apk` (2,783,317 bytes).
- The archive and nested APK were checked for keystore/container files, local properties, environment files, database/backup paths, PEM private-key headers, common GitHub/AWS/Google key markers, and generic quoted secret assignments. No matching high-confidence marker or sensitive file path was found.
- The APK is signed distribution output, not a signing-key backup. Its public availability after a visibility change should be intentional; the current workflow uploads it for main pushes/manual main dispatches.

## 5. Current tracked files and Git history

- The recursive current-main tree contains no tracked paths matching `*.jks`, `*.keystore`, `*.p12`, `*.pfx`, `*.pem`, `*.key`, `key.properties`, `local.properties`, `.env`, `*.db`, or `*.sqlite`.
- GitHub code-search queries against current repository content returned zero matches for `ghp_`, `github_pat_`, `AKIA`, `BEGIN PRIVATE KEY`, and `key.properties`.
- PR #187 adds preventive ignore rules for local signing containers, `key.properties`, and `.env*` files. It does not remove previously tracked content.
- **Full Git-history/all-refs secret scan: NOT RUN.** The available GitHub connector does not provide a local clone or binary/history scanner. No Gitleaks/TruffleHog result is claimed; no history rewrite, historical deletion, or credential rotation was attempted.
- Current-main code search and tree inspection are bounded checks only. They do not establish that every historical commit, branch, tag, release, or artifact is secret-free.

## 6. Workflow/CI status and tests

- Upstream action tag/commit identity was checked against GitHub API refs; the pinned commits were confirmed as upstream commits, with GitHub signature verification available for the commits/tags described above.
- YAML structure and workflow expressions were reviewed in the edited file. A full local `actionlint`/GitHub workflow parser result is not yet available.
- Android Lint, Unit/Robolectric tests, Debug APK build, and Release build have **not yet been run on this branch's new HEAD**. They must be evaluated by exact-head CI after this PR is opened; do not transfer a previous run's result to this commit.
- Main's latest relay attempt #48982942310 failed during Robolectric remote artifact fetching with repeated `MavenArtifactFetcher.java:129` / `IOException`; the available log did not establish an HTTP status. It is not classified as an application regression or HTTP 429.
- Salem PR #187's GitHub Actions run #48982955708 failed in the Android CI job, but the alternate private-source run #48982949765 passed Lint, Unit/Robolectric and Debug APK on exact #187 HEAD `3c5e1b97c92366f5e3098488035d5573c180e406`. That success applies only to #187's HEAD, not this branch.
- No test or build is marked PASS for this branch until the exact new HEAD's run is complete and inspected.

## 7. Other security gates

- Main branch listing reports `protected=false`. Branch-protection/ruleset reads returned 403 under the current integration/plan. No branch protection was enabled.
- CircleCI configuration files are absent from current main and the inspected historical branches; external CircleCI project/Webhook/OAuth disconnection remains **NOT VERIFIED**.
- The private-source relay workflow has recent failures; root cause remains unverified unless a specific run's step logs establish it.
- No artifact was deleted, no branch or historical report was deleted, no Git history was rewritten, and no credential was rotated.
- Application code, `applicationId`, `namespace`, signing identity/configuration, app version, database schema/migrations, user data, OpenList, authentication/session behavior, Arabic/English, and RTL behavior were not changed.

## 8. Owner decisions required before Public

1. Select and approve the software license; then add the exact owner-approved license text.
2. Approve a private vulnerability disclosure contact/route for `SECURITY.md`.
3. Approve the code-review owner/team mapping for both CODEOWNERS paths.
4. Enable and verify branch protection / required checks on `main` through repository settings or an eligible GitHub plan.
5. Arrange a full-history/all-refs Gitleaks or TruffleHog scan in a trusted environment; review findings and rotate only confirmed exposed credentials through the owner-controlled secret store.
6. Confirm that signed Release APK artifacts from main pushes are intended to be downloadable once the repository is public.
7. Verify CircleCI external project and webhook disconnection from CircleCI settings, if the old integration is no longer intended.

## 9. Final recommendation

**NOT READY — SECURITY RISKS REMAIN**

The workflow hardening and two artifact samples reduce specific risks, but unresolved legal, disclosure, ownership, branch-protection, full-history scanning, external integration, and exact-head CI gates remain. Keep the repository PRIVATE. Do not change visibility until owner decisions are recorded and the remaining evidence is complete.


## 10. Exact-head CI and relay status addendum — 2026-12-12

- GitHub Actions run [#48989101953](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48989101953) was triggered for exact PR HEAD `796e1a3ff696fd08fd40b568cf4aff7c0eeb0eef`. The run concluded **FAILURE**.
- The job API returned `runner_id: 0`, an empty `steps` array, and no job log was retrievable (the log endpoint returned BlobNotFound). The release job was skipped as expected for a pull-request event.
- Therefore, the failure occurred before any recorded Android Lint, Unit/Robolectric, Debug APK or Release build step. Its root cause is **NOT ESTABLISHED**. No code regression, action SHA failure, YAML failure, runner quota issue, or other cause is asserted without evidence.
- The private-source relay workflow `.github/workflows/dispatch-private-source-ci.yml` is currently reported by GitHub as `disabled_manually`. It was not re-enabled or modified because it is the separate CI relay owned/coordinated by Saud. Its current disabled state means no relay run was triggered for this PR.
- This exact-head failure supersedes the earlier “pending” wording in section 6. No Android test/build is PASS for this PR HEAD. Obtain a usable runner/job log or owner-authorized CI relay execution, then rerun on the exact final HEAD before considering acceptance.


## 11. Repeated exact-head CI attempt — 2026-12-12

- After the report addendum commit, GitHub Actions run [#48989231053](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48989231053) was triggered for exact HEAD `546581fdf4d671f26426fe17a3b9b08573bc0f3e`.
- It also concluded **FAILURE** before any recorded job steps: `runner_id: 0`, empty steps, and no retrievable runner log. Release was skipped for the PR event.
- This is a repeated pre-runner failure, not evidence that Android Lint, Unit/Robolectric, or Gradle build failed. The cause remains **NOT ESTABLISHED**.
- The current PR branch is 2 commits ahead / 0 behind its recorded base. The next report-bearing commit will itself require exact-head verification; no green CI is claimed.


## 12. Bounded retry of the exact-head runner failure

- The current workflow head at this check was `ba96d2d62c1d19182bc71a9a1bc5f0d254267497`.
- Run [#48989360393](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48989360393) attempt 1 failed before runner allocation (`runner_id: 0`, no steps/logs).
- I retried only the failed Android job once, as a bounded infrastructure retry. Attempt 2 also completed as FAILURE with `runner_id: 0`, an empty steps array, and no runner log.
- The repeated pre-runner failure is now confirmed on the same exact HEAD after one retry. The underlying cause remains **NOT ESTABLISHED**. No Android Lint, Unit/Robolectric, Debug APK, or Release build result is available for this branch.
- Do not keep retrying this run indefinitely. The owner/administrator must inspect GitHub Actions runner availability, account/plan limits, and repository Actions settings or provide an authorized alternative exact-source CI route. The separate relay workflow remains manually disabled and was not re-enabled by Salem.


## 13. Exact-head run after the bounded retry — 2026-12-12

- GitHub Actions run [#48989444307](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48989444307) targeted exact HEAD `d9ff6185176354d5ffc101109d6b981e1b0ffee2` and concluded FAILURE before runner allocation (`runner_id: 0`, no steps, no retrievable logs).
- This confirms the same pre-runner failure pattern on a later exact HEAD. It still does not identify the underlying cause and does not represent an Android build/test failure.
- The final report update creates a new HEAD; CI for that new report-bearing SHA must be checked separately. No PASS is claimed.
