# SAH-012 — Post-PR #215 Main CI and PR #216 review

**Date:** 2026-12-14  
**Production main:** `4625926cd33ad3d0b1f60d31ffbc06297e418539`  
**Branch:** `ai/salem/sah-012-post-pr215-main-ci-status`

## PR #215 — accepted and merged

PR #215 was accepted after independent scope review and merged by squash at `4625926cd33ad3d0b1f60d31ffbc06297e418539`. The PR was documentation-only. Main was confirmed to point at the exact merge SHA after CI completed:

- Android CI #49316914454: SUCCESS — [run](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49316914454)
- Dynamic/CodeQL #49316911308: SUCCESS — [run](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49316911308)

## PR #216 — CHANGES_REQUIRED

Reviewed files: `.github/workflows/android-ci.yml` and `docs/ai-reports/salem/SA-PUBLIC-READINESS-ADDENDUM-2026-12-14.md`.

Positive findings:
- Workflow pins third-party Actions to full commit SHAs.
- Workflow-level permissions are empty; build/release jobs receive only `contents: read`.
- Checkout uses `persist-credentials: false`.
- Fork-originated PRs do not upload debug/test artifacts; debug artifact retention is 7 days.
- Existing Robolectric cache, separate Lint/Debug/Robolectric steps, and bounded retry only for the documented MavenArtifactFetcher IOException are preserved.
- Release keystore cleanup runs under `if: always()`.
- SACM871 approval is recorded on exact PR HEAD `619b916a945892d950fb530cc2bcc084df81b141`; no review threads are open.
- Exact-head Android PR #49312287195, Android Push #49312275653, and Dynamic/CodeQL #49312276237 are SUCCESS.

Blocking findings:
1. Compared with current main `4625926cd33ad3d0b1f60d31ffbc06297e418539`, PR branch is DIVERGED: 4 ahead / 1 behind. PR base metadata still points to `f83148e9f110ecc2365bcb1b9ce40eb0385ac2dc`.
2. The readiness addendum contains stale claims/commands that repository visibility remains PRIVATE, including `Keep repository PRIVATE`, while repository API reports `visibility=public` and the owner explicitly confirmed that public visibility is intentional. A later correction paragraph does not sufficiently reconcile the earlier contradictory operational statements.
3. The addendum's production baseline and PR metadata need to be refreshed against current main and the latest exact-head CI after synchronization.

Decision: **CHANGES_REQUIRED — do not merge**. Comments were recorded on PR #216 and Issue #77. The PR author must synchronize the branch with current main, append a clear superseding correction without deleting history, update PR metadata, rerun Android PR + Push + Dynamic/CodeQL on the exact new HEAD, and obtain a fresh SACM871 approval on that HEAD. GitHub does not permit a PR author to submit REQUEST_CHANGES against their own PR; the decision is therefore recorded in the PR conversation and coordination issue.

## Team and remaining gates

- Ali: QUEUE_COMPLETE.
- Khaled: QUEUE_COMPLETE.
- Saud SD-006..SD-008 scope: closed under Salem owner delegation; not represented as Saud's personal declaration.
- Prompt 17: NOT_STARTED. Physical-device Android, live SAF, live OpenList/auth/session, real playback, install/upgrade, and real backup/restore: NOT_RUN.
- Repository visibility is Public by owner decision; Public-release readiness remains NOT READY. Full-history/all-refs secret scan NOT RUN; LICENSE ownership/selection, verified SECURITY.md reporting contact, CODEOWNERS mapping, and external CircleCI disconnect verification remain open/not verified.
- Historical branches and reports remain preserved. No team-owned branch or file was modified.

## Scope and safety

No direct write to main. No changes to Ali/Khaled/Saud branches. No changes to applicationId, namespace, signing, version, database schema/migrations, user data, OpenList/auth/session, or localization were made in this documentation-only synchronization.
