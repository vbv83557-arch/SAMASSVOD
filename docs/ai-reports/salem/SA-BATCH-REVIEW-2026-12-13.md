# SA — Batch Review Follow-up (2026-12-13)

- **Owner:** Salem
- **Repository:** `vbv83557-arch/SAMASSVOD`
- **Base:** `main` at `d1edfd446921fc94b4d33803af8e941351798714`
- **Branch:** `ai/salem/prompt-0-5-batch-review-followup`
- **Coordination:** [Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77)
- **Status:** REVIEW_FOLLOW_UP / BATCH_MERGE_BLOCKED

## 1. Verified main baseline

Compared `d1edfd446921fc94b4d33803af8e941351798714` with `main`: identical (0 ahead / 0 behind). The current main SHA is therefore `d1edfd446921fc94b4d33803af8e941351798714`.

The current `.github/workflows/android-ci.yml` on main still references `gradle/actions/setup-gradle@0b6dd653ba04f4f93bf581ec31e66cbd7dcb644d`. The separate Salem PR #190 replaces this with verified commit `e8fca55a592a1b6a1217db26eec54c8faaf5aceb` and enables `ai/**` push triggers. PR #190 remains OPEN/DRAFT and unmerged. Its Android CI run #49003240269 succeeded on PR HEAD `e875db6bf36367a74e312ca06945b7b1c2c3410f`. Do not transfer that result to main before merge and post-merge verification.

## 2. Team queue and outstanding corrections

### Ali — AI-032 / PR #171

- Current PR HEAD: `023e0bbbae618153c6081ba85297dc14a1f8167e`.
- Android CI #49009283794: SUCCESS on the exact PR commit selected for the run.
- Full current patch inspection still shows `.github/workflows/android-ci.yml` in the PR, outside the five-file AI-032 allowlist. It pins the unresolvable Gradle action SHA `0b6dd653ba04f4f93bf581ec31e66cbd7dcb644d`.
- Salem review #6315286479 is CHANGES_REQUIRED. Ali must remove the workflow file from the PR, retain only the five authorized presentation files, update report/PR metadata, and obtain CI on the new exact report-bearing HEAD.
- Ali's earlier QUEUE_COMPLETE announcement predates this review finding; the task follow-up remains open.

### Khaled — KH-014..KH-017

- KH-014 / PR #172: HEAD `962a35a81413b4ea510f2fc74fddf7dde9b107bb`; Android CI #49088499443 SUCCESS; CodeQL #49088494790 SUCCESS. The current PR description still says exact-head CI is pending and cites predecessor runs. It needs metadata correction to the final HEAD and runs.
- KH-015 / PR #176: HEAD `23c60f4a737b99f02d5cefb120645f5bcc004e7b`; Android CI #49088502033 SUCCESS; CodeQL #49088497421 SUCCESS. The current PR description still says exact-head CI is pending and cites predecessor runs. It needs metadata correction.
- KH-016 / PR #177: Salem's terminal-task race finding was addressed in HEAD `bdabd5404bc6901834a1d1f80751f9f69a67fc14`; deterministic regression test added; Android CI #49088504128 and CodeQL #49088500499 SUCCESS on that HEAD. PR description reflects the correction.
- KH-017 / PR #178: HEAD `d2af71b75787bd930a79106dfc5b699c34fafdb5`; Android CI #49017204226 and CodeQL evidence recorded as successful. Full diff checkpoint found no additional code blocker; this is not ACCEPTED.
- Khaled announced QUEUE_COMPLETE. Only KH-014/#172 and KH-015/#176 PR/report metadata corrections remain requested; no code rework is requested at this checkpoint.

### Saud — SD-006..SD-008 audit PRs

- SD-006 / PR #182: current HEAD `a09f263ef02c28c46878f984c52cde64a453571c`; Android CI #49087911355 SUCCESS.
- SD-007 / PR #183: current HEAD `c9f531e5609623c8c7f3f8bfdb0c77808ff7b070`; Android CI #49087938525 SUCCESS.
- SD-008 / PR #184: current HEAD `89e9773caee8e10c1753da7904e963fbe656970a`; Android CI #49087938823 SUCCESS.
- Current PR descriptions still identify earlier heads (`c139e04...`, `05ac561...`, `ec5b072...`). The audit reports' latest visible metadata supplements identify predecessor heads and explicitly require a fresh run on the new supplement HEAD.
- Required closeout: append exact current HEAD/run metadata to each report, update each PR body, and post explicit `[SAUD → SALEM] QUEUE_COMPLETE` with confirmation that no other authorized tasks remain. The generic Issue #77 closeout note is not a substitute for reconciling these stale PR/report fields.

## 3. PR inventory at this checkpoint

All listed PRs remain OPEN and unmerged:

| PR | Task | Current HEAD | Android CI |
|---|---|---|---|
| #171 | AI-032 | `023e0bbbae618153c6081ba85297dc14a1f8167e` | #49009283794 SUCCESS |
| #172 | KH-014 | `962a35a81413b4ea510f2fc74fddf7dde9b107bb` | #49088499443 SUCCESS |
| #176 | KH-015 | `23c60f4a737b99f02d5cefb120645f5bcc004e7b` | #49088502033 SUCCESS |
| #177 | KH-016 | `bdabd5404bc6901834a1d1f80751f9f69a67fc14` | #49088504128 SUCCESS |
| #178 | KH-017 | `d2af71b75787bd930a79106dfc5b699c34fafdb5` | #49017204226 SUCCESS |
| #182 | SD-006 audit | `a09f263ef02c28c46878f984c52cde64a453571c` | #49087911355 SUCCESS |
| #183 | SD-007 audit | `c9f531e5609623c8c7f3f8bfdb0c77808ff7b070` | #49087938525 SUCCESS |
| #184 | SD-008 audit | `89e9773caee8e10c1753da7904e963fbe656970a` | #49087938823 SUCCESS |
| #190 | Salem Android CI repair | `e875db6bf36367a74e312ca06945b7b1c2c3410f` | #49003240269 SUCCESS |
| #197 | Salem status/docs refresh | `61d07d546fde10b5650824d9c7fc7d2ba927ef13` | #49023469985 SUCCESS |

Android CI results above are tied to the corresponding PR commit queried. Pull-request workflows skip Signed Release APK; skipped is not reported as PASS. CI success is not acceptance.

## 4. Salem coordination action

Posted review follow-up to Issue #77 in comment [#7669330969](https://github.com/vbv83557-arch/SAMASSVOD/issues/77#issuecomment-7669330969), assigning the exact metadata/scope corrections to Ali, Khaled, and Saud. No owner branch or report was edited.

## 5. Decision and gates

- **No PR merged.** Team queue gate remains closed pending Ali's AI-032 scope correction and Saud's formal closeout; Khaled's two metadata corrections are also requested.
- After the gate closes, Salem will review the complete diff of each PR independently, verify exact-head CI, inspect data/security/compatibility and project invariants, and issue ACCEPTED / CHANGES_REQUIRED / REJECTED.
- Merge only one PR at a time after acceptance; wait for successful Main CI on the resulting exact main SHA before the next merge.
- Preserve all historical branches, reports, PRs and comments. No force-push, rebase, or cross-owner edits.
- Real-device Android, live SAF/OpenList, playback, install/upgrade and backup/restore tests remain NOT_RUN until Prompt 17. Local Gradle execution by the agents was reported BLOCKED where noted; CI is not a substitute for device/live QA.


## Append-only correction — KH-016 cancellation race follow-up (2026-12-13)

After the initial checkpoint above, a further inspection of the final `OperationQueue.kt` patch identified a separate enqueue/cancel race:

- In the `Waiting` cancellation path, `cancel()` removes `activeKeys[key]` before it updates the persisted task to `Cancelled`.
- `cancel()` does not share the synchronization lock used by `enqueueInternal()`.
- An enqueue interleaving between those operations can miss the in-memory key, observe the old task still in `Waiting`, and return its ID. The cancellation then marks that task `Cancelled`, leaving the new caller with a terminal task ID.
- This is distinct from the already-fixed terminal-status-before-finally cleanup race.

Salem recorded the preliminary finding and requested Khaled to make the cancellation state transition and active-key index consistent relative to enqueue, add a deterministic regression test for this interleaving, update the report/PR, and rerun Android CI + CodeQL on the new exact report-bearing HEAD. Comment: [Issue #77 follow-up #7669348043](https://github.com/vbv83557-arch/SAMASSVOD/issues/77#issuecomment-7669348043).

**Correction to the earlier checkpoint:** KH-016 is not yet clear of review findings. Khaled's queue-complete announcement is superseded for KH-016 until this follow-up is resolved and verified. No change was made to Khaled's branch or report by Salem. PR #177 remains OPEN/DRAFT/SUBMITTED; no acceptance or merge decision has been issued.
