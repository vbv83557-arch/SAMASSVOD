# Salem — Security Hardening Follow-up (2026-12-12)

## Scope
A narrowly scoped repository hygiene change based on current `main` at `e73fa2e2ff26929c93de28d26a4d71dececdebb7`. No application code, signing configuration, database, migrations, account data, OpenList integration, authentication, or session behavior was changed.

## Change
Updated `.gitignore` to exclude local signing containers and credential files:
- `*.jks`, `*.keystore`, `*.p12`, `*.pfx`
- `key.properties`
- `.env` and `.env.*`, while allowing the explicitly named `.env.example`

This is preventive hygiene only. It does not remove already tracked files, scrub Git history, rotate credentials, or prove that secrets are absent.

## Verified CI evidence
The separate private-source CI repository successfully checked out the exact source revisions and passed Android Lint, unit/Robolectric tests, and Debug APK assembly for:
- SD-008 PR #179: `e0b131e1d6843ac38d55c122bacf83de996b6ad1`, run [48960951343](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48960951343), artifact #16611197753.
- SD-006 PR #180: `fe07495dd3c85d55fbe794f4efd55684b0e5fee0`, run [48960950884](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48960950884), artifact #16611521230.
- SD-007 PR #181: `21fe117f8b72b95a857534cd510992273efe3a66`, run [48960951802](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48960951802), artifact #16611541782.

These CI results validate those exact source heads only; they are not Salem acceptance or merge approval.

## Outstanding security gates
1. Main branch protection is not enabled according to the branch listing (`protected=false`). Ruleset reads return HTTP 403 because GitHub says this private repository requires GitHub Pro or public visibility for that feature. No protection change was made.
2. A complete Gitleaks/TruffleHog scan over all branches and Git history has not been run in this environment. No claim of secret-free history is made. Run an approved full-history scanner, remediate findings, and rotate any exposed credentials.
3. No LICENSE was selected or added; that is a repository-owner legal decision. Repository remains private.
4. No SECURITY.md or CODEOWNERS was added because no verified vulnerability-reporting contact or owner/reviewer mapping was available.
5. Main relay run [48969668572](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48969668572) failed, but the separate SAMASSVOD_CI run [48969668849](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48969668849) independently checked out exact main SHA `e73fa2e2ff26929c93de28d26a4d71dececdebb7`, passed Lint, unit/Robolectric tests and Debug APK assembly, and uploaded artifact #16614614576. The relay job did not expose usable step logs through the current integration, so its failure cause remains unproven.
6. Prompt 17 real-device, SAF, live OpenList, playback, install/upgrade and restore checks remain outside CI and must not be marked complete.

## Decision
This PR is a low-risk preventive change only. Do not merge it automatically. Salem must review its diff and exact-head CI, and preserve the project-wide no-merge-before-team-queue-completion gate.
