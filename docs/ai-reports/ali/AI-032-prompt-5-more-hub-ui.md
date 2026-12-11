# AI-032 — Prompt 5 More Hub UI presentation

[ALI → SALEM] **Status: SUBMITTED — implementation isolated; exact-head CI and independent review pending.**

## 1. Task and Prompt
- Task: AI-032.
- Prompt: 5 — More / More Hub UI presentation and renderer.
- Assignment: Issue #77 comment [7619058062](https://github.com/vbv83557-arch/SAMASSVOD/issues/77#issuecomment-7619058062); availability clarification comment [7619195814](https://github.com/vbv83557-arch/SAMASSVOD/issues/77#issuecomment-7619195814).
- Repository: `vbv83557-arch/SAMASSVOD`.

## 2. Preflight checks
- Confirmed `main` is exactly `719722c945a7e838eb55bc7cff4f19c31be400a5`; compare `719722c... ` to `main` returned identical (0 ahead / 0 behind).
- Main CI #1184 / run [48769750152](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48769750152): SUCCESS on that exact main SHA.
- Read current `AGENTS.md`, `docs/AI_AGENT_START_HERE_AR.md`, `docs/AI_WORK_ASSIGNMENTS.md`, `docs/ALI_AUTONOMOUS_TASK_QUEUE_AR.md`, Prompt specification, roadmap, issue register, execution status and Issue #77 assignment/clarifications.
- Inspected current `SideDrawer.kt`, `SideDrawerNavigation.kt`, `Sections.kt`, `UiKit.kt`, and existing isolated Dashboard presentation/renderer tests for project conventions.
- Existing SideDrawer groups are Home, Library, Library tools, Organize, Index & backup, and System. Its navigation remains untouched.
- Confirmed the new branch name did not exist before creation; preserved the unrelated historical `ai/ali/prompt-5-sidedrawer-rtl-fix` branch as instructed.
- Confirmed no existing AI-032 PR/report existed before this work.

## 3. Scope and implementation
- Base: `719722c945a7e838eb55bc7cff4f19c31be400a5`.
- Branch: `ai/ali/prompt-5-more-hub-ui`.
- Source/test implementation commits: initial `a6006ffdd08b02bd5b871f5f9bc3dc9aed662f4a`; duplicate-ID policy `44206491b9940c853b0c5ae50ef979567e3a009a`; duplicate-ID regression test `f264bf4bea65ed7dce154491574cc7fb22ad420d`; LTR renderer test `c279a1f3e2d4df896bbb79d6fe935e5b0c4af340` (latest source/test commit).
- More Hub is a host-consumable presentation/renderer component. It does not own navigation, network, repository, database, or feature execution.
- Categories are ordered: File tools, Scan tools, Organization, Backup, Analytics, Accounts, Help, Settings.
- Availability is host-driven. AVAILABLE entries require a host callback. UNAVAILABLE entries are included only when the host explicitly supplies a localized reason; they render disabled and their callback is discarded. Absent features are not synthesized.
- Invalid entries (blank ID/title/description, missing callback for AVAILABLE, or missing reason for UNAVAILABLE) are omitted. Duplicate IDs are rejected as a group: every occurrence of a duplicated ID is omitted, while unrelated unique entries remain.
- English/Arabic labels and descriptions are provided by host input; renderer applies RTL/LTR direction, accessibility descriptions, focusability only for actionable cards, and a minimum 76dp touch surface.
- Empty hub renders a localized empty state without placeholder controls.
- No static production feature catalogue or fake destination was introduced.

## 4. Changed files — allowlist only
1. `app/src/main/java/com/samavod/vod/MoreHubUiPresentation.kt`
2. `app/src/main/java/com/samavod/vod/MoreHubUiRenderer.kt`
3. `app/src/test/java/com/samavod/vod/MoreHubUiPresentationTest.kt`
4. `app/src/test/java/com/samavod/vod/MoreHubUiRendererTest.kt`
5. `docs/ai-reports/ali/AI-032-prompt-5-more-hub-ui.md`

No changes to `MainActivity.kt`, `Sections.kt`, `SideDrawer.kt`, `SideDrawerNavigation.kt`, KH-017 files, repositories/APIs/database/operations, Gradle, Manifest, application ID, namespace, version or signing.

## 5. Tests and validation
- Presentation JVM tests: 8 targeted cases (category order/stability, required callback, unavailable filtering/reason, empty state, duplicate-ID rejection without affecting unique entries, Arabic localization, invalid inputs).
- Renderer Robolectric tests: 10 targeted cases (host callback dispatch, unavailable no-action, category headings/order, empty state/no placeholders, RTL and LTR, long localized text/accessibility, focus/accessibility, invalid unavailable entry).
- Total targeted test cases: 18.
- Local Gradle/Lint: NOT_RUN in this environment; no local repository checkout/Gradle wrapper is available here.
- CI #48776527154 on preceding HEAD `c576ec8950819375f163d298082c56bdbe552869` was CANCELLED before test steps; it does not validate this revision. CI #48776691401 on report HEAD `e538e24e2a8b8c39135d7102b1ddb8d3d3ff7056` was also CANCELLED before test steps. Neither run is a test pass. A fresh exact-head CI run is required after this report correction.
- Physical Android device, live SAF/OpenList, and production navigation integration: NOT_RUN / OUT OF SCOPE (Prompt 17 or separately authorized host integration).

## 6. Branch / PR / commit
- Branch: `ai/ali/prompt-5-more-hub-ui`.
- PR: [#171 — More Hub UI presentation](https://github.com/vbv83557-arch/SAMASSVOD/pull/171) (Draft/Open).
- Latest source/test commit: `c279a1f3e2d4df896bbb79d6fe935e5b0c4af340`.
- Latest source/test commit SHA: `c279a1f3e2d4df896bbb79d6fe935e5b0c4af340`. Earlier report-bearing HEAD before this review pass: `c576ec8950819375f163d298082c56bdbe552869`.

## 7. CI
- Main baseline CI #1184: SUCCESS on `719722c945a7e838eb55bc7cff4f19c31be400a5`.
- AI-032 exact report-bearing CI on the final HEAD after this report correction: PENDING.
- PR Signed Release job, if skipped under the normal pull_request workflow, will be reported as SKIPPED rather than PASS.

## 8. Risks and remaining work
- This is a presentation/renderer slice only. It does not wire the More destination into the production Activity or modify the existing SideDrawer.
- KH-017 remains Khaled-owned. This PR does not transfer ownership or claim Prompt 5 is complete.
- Salem's independent full-diff review and acceptance remain pending.
- Exact-head CI must pass on the final report-bearing HEAD. Any report update after CI requires another exact-head run.
- Live device and live-service behavior remain unverified and are not claimed.

## 9. Next step
PR #171 is already open as Draft. Await Android scope guard/Lint/Unit-Robolectric/Debug APK CI on the exact final report-bearing HEAD; review the result before handoff. No self-approval or merge.
