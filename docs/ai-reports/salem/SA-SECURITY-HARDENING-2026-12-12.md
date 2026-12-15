# سالم — متابعة تقوية الأمان (2026-12-12) (Salem — Security Hardening Follow-up (2026-12-12))

## النطاق (Scope)
A narrowly scoped repository hygiene change based on current `main` at `e73fa2e2ff26929c93de28d26a4d71dececdebb7`. No application code, signing configuration, database, migrations, account data, OpenList integration, authentication, or session behavior was changed.

## التغيير (Change)
Updated `.gitignore` to exclude local signing containers and credential files:
- `*.jks`, `*.keystore`, `*.p12`, `*.pfx`
- `key.properties`
- `.env` and `.env.*`, while allowing the explicitly named `.env.example`

This is preventive hygiene only. It does not remove already tracked files, scrub Git history, rotate credentials, or prove that secrets are absent.

## أدلة CI المتحقق منها (Verified CI evidence)
The separate private-source CI repository successfully checked out the exact source revisions and passed Android Lint, unit/Robolectric tests, and Debug APK assembly for:
- SD-008 PR #179: `e0b131e1d6843ac38d55c122bacf83de996b6ad1`, run [48960951343](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48960951343), artifact #16611197753.
- SD-006 PR #180: `fe07495dd3c85d55fbe794f4efd55684b0e5fee0`, run [48960950884](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48960950884), artifact #16611521230.
- SD-007 PR #181: `21fe117f8b72b95a857534cd510992273efe3a66`, run [48960951802](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48960951802), artifact #16611541782.

These CI results validate those exact source heads only; they are not Salem acceptance or merge approval.

## بوابات الأمان المتبقية (Outstanding security gates)
1. Main branch protection is not enabled according to the branch listing (`protected=false`). Ruleset reads return HTTP 403 because GitHub says this private repository requires GitHub Pro or public visibility for that feature. No protection change was made.
2. A complete Gitleaks/TruffleHog scan over all branches and Git history has not been run in this environment. No claim of secret-free history is made. Run an approved full-history scanner, remediate findings, and rotate any exposed credentials.
3. No LICENSE was selected or added; that is a repository-owner legal decision. Repository remains private.
4. No SECURITY.md or CODEOWNERS was added because no verified vulnerability-reporting contact or owner/reviewer mapping was available.
5. Main relay run [48969668572](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48969668572) failed, but the separate SAMASSVOD_CI run [48969668849](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48969668849) independently checked out exact main SHA `e73fa2e2ff26929c93de28d26a4d71dececdebb7`, passed Lint, unit/Robolectric tests and Debug APK assembly, and uploaded artifact #16614614576. The relay job did not expose usable step logs through the current integration, so its failure cause remains unproven.
6. Prompt 17 real-device, SAF, live OpenList, playback, install/upgrade and restore checks remain outside CI and must not be marked complete.

## القرار (Decision)
This PR is a low-risk preventive change only. Do not merge it automatically. Salem must review its diff and exact-head CI, and preserve the project-wide no-merge-before-team-queue-completion gate.


## مزامنة main الحالي وتصحيح الحماية — 2026-12-14 (Current-main synchronization and protection correction — 2026-12-14)

- The task branch was based on `e73fa2e2ff26929c93de28d26a4d71dececdebb7`; production `main` has since advanced to `7c8246fd998f5ddb3ec4ae9a9bc49dde4196ae7c`.
- Main CI after documentation PR #214 is verified on that exact main SHA: Android CI #49294076509 SUCCESS; Dynamic/CodeQL #49294075636 SUCCESS.
- PR #187 is synchronized to current main by a normal two-parent merge commit. No rebase, force-push, or direct write to main is used. The exact synchronization commit and resulting report-bearing HEAD are recorded in the PR/Issue #77 update after creation.
- **Correction to historical item 1 under “Outstanding security gates”:** the earlier `protected=false` observation is superseded. Current GitHub branch metadata reports `main.protected=true`; active repository ruleset `main-protection` (#29369687) targets `refs/heads/main`. The readable ruleset requires one approving review, approval of the latest push, and resolved review threads; it prohibits branch deletion and non-fast-forward updates, and allows squash/rebase PR merges. The legacy protection subresource reports `enabled=false`, so the active ruleset—not legacy branch-protection settings—is the evidence for the current protection state. The older observation is retained as historical, not silently rewritten.
- No full-history/all-refs Gitleaks or TruffleHog scan has been performed. This report makes no claim that Git history is secret-free, that previously tracked files were removed, or that credentials were rotated.
- Owner/legal selection of LICENSE, a verified vulnerability-reporting contact for SECURITY.md, and reviewer ownership for CODEOWNERS remain OPEN. Repository visibility remains PRIVATE; no visibility change is proposed.
- Exact-head Android PR + Android Push + Dynamic/CodeQL checks for the synchronized/report-bearing PR #187 HEAD remain REQUIRED and are not claimed PASS in this addendum.
- Prompt 17 physical-device, live SAF/OpenList/auth/session, playback, install/upgrade, and real backup/restore checks remain NOT_RUN.


## نتيجة CI الدقيقة على HEAD المتزامن — 2026-12-14 (Exact synchronized-head CI result — 2026-12-14)

The report-bearing synchronized PR head is `b24e9632a49eba0a664620b058b28254d3958c7b`. All required automated PR checks completed successfully on this exact SHA:
- Android PR run #49296181639: SUCCESS (Lint, Debug APK build, Unit/Robolectric tests and artifact upload passed).
- Android Push run #49296169049: SUCCESS (Lint, Debug APK build, Unit/Robolectric tests and artifact upload passed).
- Dynamic/CodeQL run #49296167483: SUCCESS (Analyze/actions and Analyze/java-kotlin both passed).
- Signed Release APK job was SKIPPED under pull-request policy; no signed release build or signing verification is claimed.

The exact PR diff remains limited to `.gitignore` and this report (2 files, 53 additions, 0 deletions). GitHub currently reports no review threads and no submitted PR reviews. The active main ruleset requires one approving review, including approval of the latest push; therefore the CI results do not by themselves authorize merge. PR #187 remains open pending required approval and the final Salem merge gate.

This CI result does not perform a full-history/all-refs secret scan, prove tracked secrets absent, rotate credentials, or satisfy Prompt 17 physical-device/live-service QA. Those gates remain OPEN / NOT_RUN as applicable.
