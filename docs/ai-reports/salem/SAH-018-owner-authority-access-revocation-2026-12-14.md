# SAH-018 — Owner authority, reviewer-gate removal, and collaborator access audit

**Date:** 2026-12-14  
**Owner / decision authority:** Salem under explicit repository-owner instruction  
**Repository:** `vbv83557-arch/SAMASSVOD`  
**Branch:** `ai/salem/SAH-018-owner-authority-and-access-revocation`  
**Base production main:** `f220a7c7d758316bda40481f6758da02d12b3597`  
**Coordination:** [Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77)

## Owner decision
The repository owner explicitly instructed Salem to remove SACM871 as a required reviewer and remove SACM871's repository access, while making Salem the sole project acceptance and merge decision authority. Historical records, branches, reports, comments, and reviews must remain preserved.

## Verified GitHub state at audit time
- Production `main`: `f220a7c7d758316bda40481f6758da02d12b3597`.
- Repository visibility: Public.
- Open PR inventory: 22.
- Requested-reviewer scan across all 22 open PRs: no active request for `SACM871`.
- PR #223 specifically: `requested_reviewers=[]`; a historical `APPROVED` review by SACM871 is present in the review history.
- Collaborator permission lookup: `SACM871 = write`.

## Actions completed in this change
- Created a Salem-owned branch from current production main; no direct write to main.
- Added an append-only owner-authorized governance correction to AGENTS, startup guide, assignments, team roles, current handoff, execution status, roadmap, and issue register.
- The new policy removes SACM871 approval as a prerequisite for Salem's decisions and prohibits creating new SACM871 review requests.
- Preserves old approvals, review history, PRs, branches, reports, and all historical wording as historical evidence.
- Keeps full-diff review, exact-head CI, security/data/compatibility checks, main protection checks, sequential merge, and post-merge Main CI + Dynamic/CodeQL gates intact.
- Explicitly records that no collaborator removal has yet been completed; the GitHub connector available in this session exposes collaborator permission lookup but no collaborator DELETE/remove action. No false revocation claim is made.

## Required owner-side access revocation
The repository owner must remove `SACM871` from GitHub repository Settings → Collaborators (or People) → Remove access. Afterward, re-check effective access and any alternate paths such as organization/team membership, deploy keys, or separately installed GitHub Apps. Because the repository is Public, removal of write access does not remove public read access.

No credentials, PATs, 2FA codes, private SSH keys, or browser sessions were requested or shared. This policy does not grant any project participant access to the owner's personal GitHub account settings or credentials.

## Merge and validation status
This is documentation-only. It does not change application source, tests, workflows, package identity, namespace, signing, version, database/migrations, user data, OpenList/auth/session, localization, or teammate-owned branches. It is not merged. Exact-head Android PR, Android Push, and Dynamic/CodeQL CI must be checked on the final PR HEAD before Salem considers merge; after merge, Main CI and Dynamic/CodeQL must pass on the exact resulting main SHA before another PR is merged.

## Decision
**Policy change recorded in a reviewable PR; collaborator access revocation remains pending the repository owner's GitHub Settings action.** Historical records and branches remain untouched.
