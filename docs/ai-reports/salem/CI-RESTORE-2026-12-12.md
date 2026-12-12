# CI restore handoff — 2026-12-12

## Owner
Salem — project lead and final review authority.

## Purpose
Restore the historical exact-source-SHA Android CI relay so the project lead and authorized team branches can receive automated Android validation without relying on the currently failing local Actions startup path.

## Historical paths
- Source trigger: `.github/workflows/dispatch-private-source-ci.yml` in `vbv83557-arch/SAMASSVOD`.
- CI receiver: `.github/workflows/private-source-android-ci.yml` in `vbv83557-arch/SAMASSVOD_CI`.

## Evidence checked
- Source repository is public and `main` is its default branch.
- Current source main at preparation: `d1edfd446921fc94b4d33803af8e941351798714`.
- The source relay was removed by commit `d1edfd446921fc94b4d33803af8e941351798714`.
- The receiver workflow was removed by commit `4ce42b054abf286ed4287b1a7a12bbfd35afa07f`.
- Receiver run `48992251823` completed successfully for source SHA `43f7cf335d7f39c52716c35467fbc5b4f62c8357`; exact source checkout, Android Lint, unit tests, Debug APK build and artifact upload all passed.
- Source-local Android CI runs `48996849223` and `48997727576` ended in `startup_failure` before jobs/steps started.
- Historical source relay and receiver definitions were recovered from their respective parent commits and restored without embedding credentials.

## Security boundaries
- The source relay skips fork-originated pull requests and only dispatches a 40-character source SHA.
- The source repository secret `SAMASSVOD_CI_DISPATCH_TOKEN` must remain a secret and must be scoped to the CI receiver repository with only the required dispatch permission. Its current configured state and scope were not inspectable from this review.
- The receiver requires `SAMASSVOD_READ_TOKEN` to enumerate and checkout source branches. Since the source is now public, consider replacing this with unauthenticated read access in a separate reviewed change; do not expose or log token values.
- No credentials were added to source files, commits, or reports.
- CI receiver restoration and source trigger restoration are separate PRs. The source trigger depends on the receiver being restored and enabled.

## Validation status
- Historical receiver implementation previously completed a successful exact-SHA Android CI run.
- New PR validation and a fresh dispatch against the current source HEAD remain pending.
- No merge, production acceptance, or CI success on the current HEAD is claimed.
- Preserve all existing team branches and PRs; this workflow is intended to cover `main` and authorized `ai/**` branches through push/PR triggers and the receiver's scheduled branch scan.
