# SAH-007 — Prompt 5 تولي تكامل More Hub في الإنتاج (SAH-007 — Prompt 5 production More Hub integration takeover)

- **Owner:** Salem (owner-delegated team queue takeover).
- **Source task:** KH-017 / PR #178; historical source branch remains untouched.
- **Replacement branch:** `ai/salem/SAH-007-prompt5-production-integration`
- **Base:** main `bf68cdb8b092b1fc4d506e9f42041d128d14c947`, which already contains AI-032 / PR #171.
- **Scope:** production route adapter and drawer integration only. The AI-032 presentation model is consumed from main; it is not copied or duplicated.

## خطة التنفيذ والنقل (Implementation plan and port)

- Keep the production destination catalogue restricted to `SEARCH` and `LIBRARY`, both real rendered screens not already exposed by the drawer.
- Exclude `CLEANUP`: `SectionScreens.screenOf(CLEANUP)` resolves to the same `DUPLICATES` screen already reachable from the drawer.
- Make `SectionScreens` the single mapping from navigation enum to rendered screen, and route `MainActivity.renderSection` through that mapping.
- Add a production adapter that maps real route metadata and callbacks into the merged `MoreHubUiPresentation` / `MoreHubUiRenderer` API.
- Attach the More Hub content to the existing drawer scroll content. Detach the shared renderer's inner `LinearLayout` from its temporary `ScrollView` before embedding it in the drawer to prevent Android's "child already has a parent" crash.
- Give card roots a dedicated `more-hub-card-` tag namespace; retain `more-hub-feature-title/description/status-` for child elements. Keep tests aligned to the distinct tags.

## الملفات في هذا الاستبدال (Files in this replacement)

- `MainActivity.kt`
- `MoreHubUiRenderer.kt` and `MoreHubUiRendererTest.kt` (small tag-contract integration adjustment to the already merged AI-032 component)
- `MoreHubProductionRenderer.kt`
- `MoreHubProductionRoutes.kt`
- `SectionScreens.kt`
- `MoreHubProductionRendererTest.kt`
- `MoreHubProductionRoutesTest.kt`
- This report.

## حدود التحقق (Validation boundary)

- Source code was ported from the reviewed KH-017/#178 snapshot, then isolated on a Salem branch based on the post-#171 main.
- No local Gradle/JDK execution is claimed.
- Android PR, Android Push, and Dynamic/CodeQL must all complete on the exact final report-bearing HEAD before review acceptance.
- Prompt 17 physical-device, live SAF/OpenList, playback, install/upgrade, and backup/restore checks remain NOT_RUN.
- No changes to applicationId, namespace, signing, version, database schema/migrations, user data, OpenList endpoints, authentication, sessions, or RTL/language policy are intended.


## ملحق تغطية التكامل (Integration coverage addendum)

- Added `MoreHubProductionIntegrationTest` against a real Robolectric `MainActivity` and its actual `SideDrawer` popup, not only the renderer adapter.
- The tests assert that Search and Library cards are mounted in the drawer, Cleanup is absent, tapping each card navigates to the matching section and closes the popup, and Arabic preference propagates RTL direction and localized accessibility text to the real drawer card.
- This is automated Robolectric coverage only; it is not a physical-device or live provider test.

- Test teardown restores the original ApplicationInfo flags after the Arabic RTL integration case, preventing cross-test contamination.


## مزامنة main — 2026-12-14 (Main synchronization — 2026-12-14)

- Normal merge commit: `7a44011e16376a010ed33e487c60baaabf3317dd`.
- Second parent/current main at sync: `1934bc77aa715a62f837a688f66c8a18d1c67d6e` (includes #171, #176, #203).
- No rebase or force-push; branch is now synchronized with main before final CI.
- Exact report-bearing HEAD after this append will be revalidated by Android PR/Push and Dynamic/CodeQL; previous CI is not carried forward.


## مزامنة main بعد دمج KH-016 — 2026-12-14 (Main synchronization after KH-016 merge — 2026-12-14)

- Normal merge commit: `d706e54b9abe4e1ca01e97e5682d1d968a4bfd20`.
- Second parent/current main: `0eab76c9ce406228c735803b593e8453aa3ac837` (includes KH-016 deterministic retry regression via #208).
- No rebase or force-push. Exact-head CI below must be refreshed on the report-bearing HEAD.
