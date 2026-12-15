# AI-013 — خط أساس Android Lint والتنظيف حسب الأولوية (AI-013 — Android Lint baseline and prioritized cleanup)

**Owner:** Salem  
**Prompt:** 0 — Lint baseline / cleanup  
**Branch:** `ai/salem/prompt-0-lint-baseline`  
**Status:** CI SUCCESS — 82 warnings / 0 errors; independent review pending

## أدلة خط الأساس (Baseline evidence)

Baseline was extracted from the full Android Lint text/SARIF reports uploaded by CI run `47807684790` for PR #83 (commit `10bdc96336f99d0592a906d15a723ea7f0a9fd20`).

- Total: **90 warnings**
- Errors: **0**
- Fatal issues: **0**

| Lint issue | Count | Initial disposition |
|---|---:|---|
| UseKtx | 48 | Defer broad mechanical migration; review transaction boundaries and Java/Kotlin API semantics before changing database calls |
| RtlHardcoded | 14 | Fix logical alignment where behavior is unambiguous; preserve intentional physical alignment only with justification |
| UnusedResources | 8 | Verify references including resource-qualified/dynamic access before removal |
| SetTextI18n | 7 | Review user-visible strings and add resources/placeholders only with correct Arabic/English translations |
| ObsoleteSdkInt | 6 | Review against minSdk 26; remove redundant guards only where all code paths are equivalent |
| GradleDependency | 2 | No automatic upgrades; SDK/dependency changes require compatibility and regression review |
| OldTargetApi | 1 | No SDK increase based only on Lint recommendation |
| UnusedAttribute | 1 | Preserve API 33 behavior; consider version-qualified manifest handling rather than dropping it globally |
| AppBundleLocaleChanges | 1 | Confirm bundle locale split policy before changing packaging configuration |
| NewerVersionAvailable | 1 | Informational; no Robolectric update in this task |
| DiscouragedApi | 1 | Review platform alert-title lookup replacement before changing dialog behavior |

## التغييرات في هذا الفرع (Changes in this branch)

- `UiKit.text`: replaced conditional physical RIGHT/LEFT gravity with logical `Gravity.START`.
- `SideDrawer`: replaced conditional physical RIGHT/LEFT gravity with logical `Gravity.START`.

These changes preserve logical leading-edge alignment and allow Android's layout direction to select the physical side. They do not change navigation, account, database, or network behavior.

## الضوابط الحاكمة (Guardrails)

- No SDK, Gradle plugin, AndroidX, or Robolectric upgrades.
- No SQLite transaction refactor under the 48 UseKtx findings.
- No broad MainActivity edits (AI-012 owns an isolated branch touching that file).
- No security suppressions or blanket lint disables.
- CI must report the new warning count before a before/after reduction is claimed.

## التحقق (Verification)

CI run [47810101875](https://github.com/SACM871/SAMASSVOD/actions/runs/47810101875) completed **success** on code head `63410237798b769d096f8e2c544a936182cfaa03`: Android Lint, Unit Tests, Debug APK build, and artifact upload passed. Signed Release APK was skipped by the PR workflow.

The uploaded SARIF report was inspected directly:
- Before: **90 warnings / 0 errors**.
- After: **82 warnings / 0 errors**.
- `RtlHardcoded`: **14 → 6** (8 fewer findings).
- All other issue-category counts remained unchanged in this focused patch.

This establishes an 8-warning reduction attributable to the two logical-gravity corrections. The remaining 6 `RtlHardcoded` findings and other categories remain open/deferred for targeted review. The report-only follow-up commit does not alter application code; latest-head CI must still be checked after that commit.

No claim is made about visual device QA; that remains deferred to the final device stage.
