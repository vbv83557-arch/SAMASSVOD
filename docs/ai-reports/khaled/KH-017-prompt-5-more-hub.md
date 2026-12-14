# KH-017 — Prompt 5 More Hub Production Integration

## Status
SUBMITTED / IMPLEMENTED_UNVERIFIED / [BLOCKED]

## Reviewed revision
- Base SHA: `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`
- Branch: `ai/khaled/prompt-5-more-hub`
- Allowlist used: new `MoreHubProductionRoutes.kt`, its focused test, and this report.
- Denylist respected: `MainActivity.kt`, `Sections.kt`, `SideDrawer.kt`, `SideDrawerNavigation.kt`, AI-032 presentation/renderer files, OpenList/auth/database/OperationQueue files, and other owners' files.

## Executive summary
فحصت واجهة More Hub الحالية وcontract واجهة AI-032. أُضيف catalog إنتاجي مستقل يربط الوظائف المنفذة فعلياً بمعرّفات `Sections` الموجودة، مع أسماء وأوصاف عربية/إنجليزية، ومنع وجهات placeholder. أُضيفت اختبارات uniqueness وlookup.

نقطة الربط المرئي بقيت محجوبة عمداً: جعل UI AI-032 يستدعي `section=...; renderSection()` يتطلب تعديل `MainActivity.kt` أو ملفات التنقل المحمية/المتداخلة. لذلك لا أصف More Hub المرئي بأنه integrated حتى يحرر سالم نقطة الربط أو يحدد allowlist صريحاً.

## Files changed
- `app/src/main/java/com/samavod/vod/MoreHubProductionRoutes.kt`
- `app/src/test/java/com/samavod/vod/MoreHubProductionRoutesTest.kt`
- هذا التقرير

## Tests
- Not Tested: local Gradle/Android tests؛ لا يوجد Gradle wrapper أو executable Gradle في Sandbox.
- Required CI: Lint, Unit/Robolectric, Debug APK على exact final HEAD.
- Device/OpenList/SAF live tests: NOT_RUN؛ مؤجلة إلى Prompt 17.

## Handoff
- Related issue: #77
- Draft PR: سيُضاف بعد commit/push
- Decision owner: Salem
- Required next action: تحديد مالك/ملف نقطة الربط مع AI-032 ثم تحديث catalog/host adapter واختبار كل وجهة.

## تصحيح أدلة CI — 2026-12-11

[VERIFIED] implementation HEAD `37af5ad9fb3d1ed2b6a6e04487d9c1c2c1cc9e5f` اجتاز relay CI run [48863507030](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48863507030): Lint، Unit/Robolectric، Debug APK وartifact upload PASS. Artifact الصحيح: `16565236170`، `samavod-debug-37af5ad9fb3d1ed2b6a6e04487d9c1c2c1cc9e5f`، حجم `3,628,715` بايت.

إضافة هذا التصحيح تُنشئ رأس تقرير جديداً، لذلك يلزم CI جديد على الرأس النهائي قبل اعتبار التقرير متحققاً نهائياً. تبقى نقطة الربط المرئي محجوبة كما هو موضح أعلاه؛ لا أصف المهمة مكتملة وظيفياً ولا أعلن ACCEPTED.

### exact-head CI بعد تصحيح التقرير

[VERIFIED] report-bearing predecessor `ce5bea800fcb088f47c6f348d1efba4bed52f8bd` اجتاز CI run [48864544424](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48864544424): Lint، Unit/Robolectric، Debug APK وartifact upload PASS. Artifact: `16566504931`، الحجم المسجل في run، وSigned Release غير مطلوب في relay PR validation.

### تصحيح artifact الأخير

المرجع الصحيح من API للـrun `48864544424` هو artifact `16565400504`، باسم `samavod-debug-ce5bea800fcb088f47c6f348d1efba4bed52f8bd` وحجم `3,628,719` بايت. الرقم السابق `16566504931` غير صحيح ولا يُعتمد.

## [BLOCKED] CI migration dispatch note — 2026-12-12

وفق قرار سالم في Issue #77، أصبح `SAMASSVOD_CI` المرجع الوحيد للتحقق من Android PRs. محاولة تشغيل `private-source-android-ci.yml` يدوياً على الرأس السابق `8365c7808626c953af28d481f5702cff809a9d2c` رُفضت من GitHub بـHTTP 403: `Resource not accessible by integration`. هذا الملحق توثيقي فقط ولا يغير host wiring أو `MainActivity.kt` أو ملفات التنقل المشتركة.

سيتم استخدام push webhook على هذا الفرع للتحقق من الرأس التقريرّي الناتج. يبقى host/UI wiring `[BLOCKED]` حتى تحديد ملكية `MainActivity.kt` وتسلسل الدمج.

## [BLOCKED] CI run 48960655245 — dependency throttling — 2026-12-12

تم تشغيل `SAMASSVOD_CI` على exact source ref `4f28c49fa32da093c1e4bd2bca6dbf93c25e10cc` عبر push webhook. تحقق workflow من checkout ثم وصل إلى Gradle، لكنه فشل قبل اكتمال Lint/Unit/Robolectric/assembleDebug بسبب `HTTP 429 Too Many Requests` من Maven Central أثناء تنزيل dependency. لا يوجد assertion أو compile أو lint failure مثبت، ولم يُرفع APK artifact. محاولة rerun المباشر رُفضت بـHTTP 403 `Resource not accessible by integration`؛ ستتم إعادة المحاولة عبر push webhook على هذا التقرير التوثيقي فقط.

## [VERIFIED] Host/UI wiring authorization and implementation — 2026-12-12

- قرار سالم الموثق في Issue #77 منح KH-017 ملكية حصرية لجزء host/UI wiring في `MainActivity.kt` على فرع KH-017، بعد تثبيت KH-014 كمجمّد للتعديلات على الملف.
- تمت مزامنة الفرع بدمج عادي لـ `origin/main` الحالي `d1edfd446921fc94b4d33803af8e941351798714`، دون rebase أو force-push أو تعديل فروع أخرى.
- أضيف قسم More Hub داخل drawer المضيف من خلال `MoreHubProductionRoutes.available()` فقط.
- كل بطاقة تستخدم `Sections` حقيقية وتنفذ `section=...; renderSection()` بعد إغلاق popup؛ لا توجد وجهات placeholder أو أزرار شكلية.
- حافظ التنفيذ على `SideDrawer.kt` و`SideDrawerNavigation.kt` وملفات AI-032 دون تعديل، وحافظ على drawer القديم واختباراته.
- أضيف اختبار يثبت أن جميع الوجهات المنشورة في catalog تطابق أقساماً إنتاجية منفذة.

### Scope

- Allowlist: `MainActivity.kt`, `MoreHubProductionRoutes.kt`, `MoreHubProductionRoutesTest.kt`, هذا التقرير.
- Denylist respected: KH-014/KH-015/KH-016 files and branches, `OpenListApi`, `Connection`, `AccountRepository`, `CacheManager`, database/migrations, AI-032 files, `Sections.kt`, `SideDrawer.kt`, `SideDrawerNavigation.kt`, and other owners' files.

### Tests

- `git diff --check`: PASS.
- `./gradlew :app:testDebugUnitTest --tests com.samavod.vod.MoreHubProductionRoutesTest`: BLOCKED — repository has no `gradlew` wrapper and no system `gradle` executable in Sandbox.
- Android CI, Lint, Robolectric, Debug APK, device QA, and live OpenList QA: NOT RUN in this local environment; CI must validate the exact pushed HEAD.

### Handoff

- Status: SUBMITTED / IMPLEMENTED_UNVERIFIED pending exact-head CI and Salem review.
- Decision owner: Salem.
- No merge or self-approval performed.

## [BLOCKED] Remote handoff authentication — 2026-12-12

- Implementation commit before report correction: `381e07d283cb8d72a953562701119d48bc28655f`; the final delivery commit is recorded below after this report correction.
- `git diff --check`: PASS before commit; worktree is clean after commit.
- Initial push was blocked by missing credentials, then completed after GitHub was reconnected.
- PR #178 is open on `ai/khaled/prompt-5-more-hub`; exact pushed HEAD at verification was `162d566c3c31a029b7dc8565dd33741159dcd03f`.
- Android CI and CodeQL were queued for that exact HEAD; release APK check was skipped by workflow policy.
- Final handoff remains SUBMITTED; Salem retains review, approval, and merge authority.

## [BLOCKED] Exact-head CI result — 2026-12-12

- Exact implementation HEAD tested: `8fd2e9daab5f4889db71ca97290067e388bf0365`.
- CodeQL `Analyze (actions)`: PASS.
- CodeQL `Analyze (java-kotlin)`: BLOCKED/FAILED at CodeQL `Autobuild`; GitHub reported that automatic build detection could not build the Android project and recommended custom build steps. This is an infrastructure/workflow build-mode failure, not a reported test assertion or source diagnostic in KH-017.
- No production source change was made in response; Salem/CI owners may adjust CodeQL build configuration separately.
- PR #178 remains OPEN/DRAFT and SUBMITTED; no merge or self-approval performed.

## [VERIFIED] Kotlin compile fix from Salem CI — 2026-12-12

- Salem سجل في Issue #77 أن Android CI على الرأس `599da7136cbf6cb5323a5d731e7977ce930bc360` فشل عند `MainActivity.kt:144` بسبب تمرير قيمة `View` إلى دالة كانت تتطلب `ScrollView`.
- أصلحت ضمن allowlist KH-017 فقط توقيع `addMoreHubProductionSection` ليقبل `View` الناتج من `SideDrawer.view()`، ثم يجري cast آمناً إلى `ScrollView` قبل الوصول إلى child content.
- لم يتغير مسار More Hub أو route catalog أو ملفات المالكين الآخرين.
- `git diff --check`: PASS. الاختبار المحلي/Debug APK: BLOCKED لعدم توفر Gradle executable في Sandbox.
- يلزم Android CI الرسمي على الرأس الجديد للتحقق من compile وLint وUnit/Robolectric وDebug APK.

## [VERIFIED] Dashboard drawer regression fix — 2026-12-12

- Android CI run `49009381282` على `0ee4f880622300c797d1357660204f01e4dc6977` تجاوز Kotlin compilation وLint وassembleDebug، لكنه سجل فشل اختبار واحد: `DashboardMoreUiTest.moreFooterOpensLocalizedDrawerWithEveryDestinationAndSupportsNavigationAndBack` عند السطر 299.
- السبب المثبت: إدراج More Hub عند child index 2 جعل selector الاختبار الذي يبحث عن Settings يلتقط بطاقة More Hub قبل وجهة Settings الأصلية.
- أصلحت ضمن `MainActivity.kt` فقط بإضافة More Hub في نهاية محتوى drawer (`content.addView(hub)`)، مع إبقاء عناصر SideDrawer الأصلية وترتيبها واختباراتها كما هي.
- `git diff --check`: PASS. الاختبار المحلي: BLOCKED لعدم توفر Gradle executable؛ يلزم إعادة Android CI على الرأس الجديد.

## [VERIFIED] Exact-head CI success after fixes — 2026-12-12

- Implementation HEAD tested: `3c5cc29edfadfc0441dbe316bfbf08596f7ebc3c`.
- Android CI run [49009808166](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49009808166): SUCCESS. Lint, 463 unit/Robolectric tests, Debug APK assembly, and artifact upload passed; Signed Release was SKIPPED because this was a pull request.
- Debug artifact: ID `16632365559`, name `samavod-debug-7d3f2ce382be8902900455d0920befbe3d6e808c`, size `3,973,307` bytes.
- CodeQL run [49009801963](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49009801963): SUCCESS. Actions and Java/Kotlin analysis, including Autobuild, passed.
- The compile-type error and the drawer destination regression were corrected within the KH-017 allowlist. No device, live OpenList, or live SAF test was performed.
- This report addendum creates a new report-bearing HEAD; Android CI and CodeQL must be checked again on that final documentation HEAD.

## [VERIFIED] Final report-bearing CI result — 2026-12-12

- Report-bearing implementation HEAD tested: `c3cf5a0905411c89fa4520cc612cd2e141ade49b`.
- Android CI [49010315797](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49010315797): SUCCESS — Android scope guard, Lint, 463 unit/Robolectric tests, Debug APK assembly, and artifact upload all passed. Signed Release: SKIPPED for pull_request.
- CodeQL [49010310236](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49010310236): SUCCESS — Actions and Java/Kotlin analysis including Autobuild passed.
- This addendum is documentation-only and creates the next final report-bearing HEAD; exact-head CI must be checked once more on that resulting commit.

## [VERIFIED] Final documentation-head CI result — 2026-12-12

- Documentation/report HEAD tested: `8b3ebbdaf5a8eed53f24040528b9cf38170ec5a0`.
- Android CI [49010849576](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49010849576): SUCCESS — scope guard, Lint, unit/Robolectric tests, Debug APK build, and artifact upload passed; Signed Release SKIPPED for pull_request.
- CodeQL [49010844882](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49010844882): SUCCESS — Actions and Java/Kotlin analysis including Autobuild passed.
- This addendum is the final requested evidence update; the resulting report-bearing commit must receive its own exact-head CI check before closure.

## [VERIFIED] Scope clarification superseding stale blocked wording — 2026-12-12

راجعت ملاحظة سالم في PR #178 مقابل التكليف الحاكم في Issue #77 comment `7657682842`. يثبت التكليف صراحةً أن allowlist KH-017 هو: `MainActivity.kt`، `MoreHubProductionRoutes.kt`، اختبار المسارات، وهذا التقرير. لذلك كان تعديل `MainActivity.kt` الخاص بربط More Hub ضمن التفويض الصريح للمهمة، وليس تعدياً على ملكية KH-014 أو AI-032.

العبارات السابقة التي وصفت host/UI wiring بأنه `[BLOCKED]` كانت وصفاً مرحلياً قديماً قبل تحرير نقطة الربط، وقد أصبحت متقادمة بعد منح allowlist وتنفيذ الربط في هذا الفرع. لا توجد حاجة لإزالة تعديل `MainActivity.kt`؛ التصحيح هو توحيد التقرير ووصف PR مع التنفيذ الفعلي.

- `MainActivity.kt` بقي ضمن allowlist KH-017، ولم تُعدّل ملفات `SideDrawer.kt` أو `SideDrawerNavigation.kt` أو أي ملف AI-032.
- التنفيذ يعرض فقط `MoreHubProductionRoutes.available()`، ويربط كل بطاقة بقيمة `Sections` حقيقية عبر `renderSection()`، مع الحفاظ على وجهات drawer الأصلية.
- الحالة: `SUBMITTED / IMPLEMENTED_UNVERIFIED` إلى أن ينجح CI الجديد على رأس هذا التصحيح؛ سالم وحده يقرر المراجعة والقبول والدمج.

## [VERIFIED] Final exact-head metadata reconciliation — 2026-12-13

- Current report-bearing/source HEAD before this append-only supplement: `d2af71b75787bd930a79106dfc5b699c34fafdb5` on `ai/khaled/prompt-5-more-hub`.
- Android CI [#49017204226](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49017204226): `SUCCESS` on that exact HEAD.
- CodeQL [#49011384938](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49011384938): `SUCCESS` on that exact HEAD.
- No application code or tests changed in this supplement; local Gradle remains `BLOCKED`, and device/OpenList/SAF live tests are `NOT_RUN` until Prompt 17. Signed Release is `SKIPPED` for pull_request.

إضافة هذا الملحق توثيقية append-only، وتحتاج CI جديداً على رأس التقرير الناتج قبل قرار Salem النهائي.

## [VERIFIED] Final exact-HEAD CI closure — 2026-12-13

- Final report-bearing HEAD before this evidence append: `704a1fbfe6a4248323ed0fdb194462284828829f`.
- Android CI [#49095864695](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49095864695): `SUCCESS` on exact HEAD; lint, unit/Robolectric tests, and Debug APK completed successfully. Signed Release was skipped by pull-request policy.
- CodeQL [#49095861981](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49095861981): `SUCCESS` on exact HEAD.
- This supplement is append-only documentation; no application code or tests changed.

حالة التسليم: `[KHALED → SALEM] [VERIFIED]`؛ PR remains OPEN/DRAFT/SUBMITTED pending Salem review and merge decision.

## [SUBMITTED] Report-bearing metadata reconciliation after review — 2026-12-13

- الرأس المصدر السابق قبل هذا الملحق: `a79dfed9f33f519c9a6e6c865f5d2dd9b7d295db` على `ai/khaled/prompt-5-more-hub`.
- Android CI [#49096333260](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49096333260) وCodeQL [#49096329544](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49096329544) نجحا على ذلك الرأس السابق، ولا تُنقل النتيجة تلقائياً إلى رأس التقرير الجديد.
- هذا الملحق توثيقي فقط؛ لا يغيّر More Hub أو route catalog أو اختبارات المسارات.
- بعد دفع هذا الملحق سيُتحقق من Android CI وCodeQL على exact final HEAD الناتج، مع إبقاء الحالة `SUBMITTED` وPR مفتوحاً/Draft ودون merge أو self-approval.

## [VERIFIED] Metadata-fix CI evidence — 2026-12-13

- Exact source HEAD: `f38135b55e86259934cd55a75623566e96a0d311`.
- Android CI [#49099976334](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49099976334): SUCCESS; Lint, Unit/Robolectric, Debug APK, and artifact upload passed.
- Debug artifact: [#16669989207](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49099976334/artifacts/16669989207), `samavod-debug-48a7b89166d709ebe880b9470a2caffc6d2e26d3`, 3,970,845 bytes.
- CodeQL [#49099973046](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49099973046): SUCCESS on the same HEAD. Signed Release: SKIPPED by pull-request policy.
- هذا الملحق توثيقي فقط؛ سيُتحقق مرة أخيرة من الرأس الناتج عن هذا الملحق نفسه.


## [VERIFIED] Salem review follow-up: main synchronization — 2026-12-13

[SALEM → KHALED] طلب Salem دمج `main` بدمج عادي في فرع KH-017، لأن الفرع كان متأخراً commit واحداً (19 ahead / 1 behind). تم الدمج بلا rebase وبلا force-push.

- رأس الفرع قبل الدمج: `bfceda81d864c63b820f267b4a8b8b8de7238ede`.
- `main` المدموج: `b7b1e70d73ba2af383fd479cef593a0d83f70a2a` (إصلاح workflow من PR #190).
- Commit الدمج: `635a8c1f3010536e4ddce4f50d72ce260aca522c` بوالدين.
- التغيير الوحيد القادم من main: `.github/workflows/android-ci.yml` وتقرير سالم `docs/ai-reports/salem/CI_GRADLE_ACTION_SHA_FIX_2026-12-12.md`. لا تغيير في route catalog أو MainActivity أو اختبارات المسارات.
- لم يُعدّل أي ملف مالك آخر، ولم تُضف مسارات أو أزرار غير حقيقية.

التحقق المحلي: `Blocked` — لا `gradlew` ولا Gradle ولا JDK في Sandbox. هذا الملحق يغيّر رأس التقرير؛ لذلك تُسجل نتيجة Android CI وCodeQL على exact final HEAD الناتج في وصف PR #178. الاختبارات الحية للجهاز وSAF وOpenList تبقى NOT_RUN حتى Prompt 17. الحالة `SUBMITTED`، ولا قبول أو دمج ذاتي.

## [SUBMITTED] Salem integration note: one production More Hub renderer — 2026-12-13

[SALEM → KHALED] طلب Salem في PR #178 (comment `7674167792`) حسم تكامل Prompt 5، لأن `MainActivity.addMoreHubProductionSection()` كانت تبني البطاقات يدوياً بجانب presentation/renderer من AI-032.

### القرار المعماري
- يوجد الآن **renderer إنتاجي واحد فقط** لمركز More في هذا الفرع: `MoreHubProductionRenderer`.
- `MainActivity` لم يعد يبني أي بطاقة أو عنوان تصنيف. يستدعي `MoreHubProductionRenderer.render(this, MoreHubProductionRoutes.available(), LanguageManager.rtl(this)) { section = it }` فقط.
- الـrenderer يرسم حصراً ما ينشره `MoreHubProductionRoutes`؛ لا وجهة placeholder، ولا مصدر بيانات ثانٍ، والنقر يعيد `Sections` للمضيف.
- ترتيب التصنيفات، نصوص العربية/الإنجليزية، اتجاه RTL/LTR، والوصف النصي للوصولية كلها في مكان واحد بدل نسختين.

### العلاقة بـAI-032
- `MoreHubUiPresentation` و`MoreHubUiRenderer` في PR #171 يبقيان طبقة العرض المعتمدة لنطاقهما (قائمة features مع available/unavailable وسبب عدم الإتاحة). لم يُنسخ أي ملف من فرع علي ولم يُعدّل.
- بعد دمج #171 في `main`، يصبح استبدال جسم `MoreHubProductionRenderer.render` بنداء إلى `MoreHubUiRenderer` تغييراً في ملف واحد، لأن `MainActivity` لم يعد يحمل أي منطق عرض. ذلك تسليم متابعة على `main`، وليس جزءاً من هذا الـdiff.

### الملفات المتغيرة في هذا الالتزام
```
app/src/main/java/com/samavod/vod/MoreHubProductionRenderer.kt   (جديد)
app/src/main/java/com/samavod/vod/MainActivity.kt                (حذف البناء اليدوي + التفويض)
app/src/test/java/com/samavod/vod/MoreHubProductionRendererTest.kt (جديد)
docs/ai-reports/khaled/KH-017-prompt-5-more-hub.md               (هذا الملحق)
```

### الاختبارات المضافة
```
- everyPublishedRouteRendersOneCardThatOpensItsOwnSection
- onlyCategoriesWithRoutesGetAHeading
- languageAndDirectionReachTheHubAndItsCards
```

### الحالة
- التحقق المحلي: `Blocked` — لا JDK ولا Gradle في الـSandbox، فلا بناء أو اختبار محلي ولا أدّعي نجاحاً.
- نتيجة Android CI وCodeQL على exact final HEAD تُسجل في وصف PR #178 وتعليق التسليم.
- جهاز فعلي، SAF حي، OpenList حي: `NOT_RUN` حتى Prompt 17. لا self-approval ولا merge؛ الحالة `SUBMITTED`.

---

## ملحق — إغلاق finding سالم على Prompt 5 (2026-12-13)

**الملاحظة (تعليق سالم 7678105604):** `addMoreHubProductionSection()` يضيف المركز أسفل Drawer، لكن `available()` كان ينشر 14 وجهة موجودة أصلاً في `SideDrawerNavigation.groups()`؛ وPrompt 5 يطلب وظائف **لا تظهر في التنقل الرئيسي**. كذلك ازدواج renderer مع AI-032.

**ما تغيّر:**
1. `MoreHubProductionRoutes.available()` صار ينشر فقط الوجهات الحقيقية غير الموجودة في التنقل الرئيسي: `SEARCH`، `CLEANUP`، `LIBRARY`. الثلاث لها renderer فعلي في `MainActivity` (`searchScreen()`، `duplicates()`، `library()`)، ولم تُنشأ وجهات وهمية.
2. اختبار جديد `hubPublishesOnlyDestinationsMissingFromTheMainNavigation` يقارن أقسام المركز بأقسام `SideDrawerNavigation.groups()` (العربية والإنجليزية) ويثبت أن التقاطع فارغ، مع تثبيت المجموعة المتوقعة.
3. اختبار `everyPublishedRouteRendersOneCardThatOpensItsOwnSection` يبقى يثبت أن كل بطاقة تفتح وجهة حقيقية عبر callback الـhost.
4. **قرار معماري موثّق (بديل توحيد renderer):** `MoreHubProductionRenderer` هو **الـrenderer الإنتاجي الوحيد**؛ لا يوجد renderer ثانٍ مستخدم في الإنتاج. عقد `MoreHubProductionRoute` يحمل نفس الحقول التي تحملها طبقة AI-032 (`id`, `section`, `category`, `title`/`description` بالعربية والإنجليزية)، فيصبح استهلاك `MoreHubUiPresentation`/`MoreHubUiRenderer` بعد دمج #171 تغييراً في ملف واحد داخل `MoreHubProductionRenderer` دون تعديل ملفات علي ودون ازدواج منطق تصنيف/لغة/وصولية. لا أعدّل فرع AI-032 ولا أكرر ملفاته هنا.

**حدود:** لا JDK/Gradle في الـSandbox ⇒ لا بناء محلي. Android CI وCodeQL على exact final HEAD يُسجَّلان في وصف PR #178 وتعليق التسليم. جهاز/SAF/OpenList حي: NOT_RUN حتى Prompt 17.

---

## ملحق 2 — إغلاق finding سالم (CHANGES_REQUIRED: CLEANUP وDUPLICATES يفتحان نفس الشاشة)

- **التعليق المرجعي:** 7679413197 — «`Sections.CLEANUP` و`Sections.DUPLICATES` يفتحان نفس `duplicates()` screen، واختبار enum-only لم يلتقط alias».
- **التشخيص:** الملاحظة صحيحة. في `MainActivity.renderSection` كان الفرع `Sections.DUPLICATES,Sections.CLEANUP->duplicates()`، بينما الاختبار كان يقارن **أسماء enum** فقط: `CLEANUP` ليست في `SideDrawerNavigation` فنجح الاختبار، مع أن الشاشة المعروضة هي نفسها شاشة `DUPLICATES` الموجودة في الـdrawer. أي أن الـhub كان يعيد تسمية وجهة موجودة.
- **الإصلاح (مصدر حقيقة واحد):**
  1. ملف إنتاجي جديد `SectionScreens.kt` يعرّف `Screens` و`SectionScreens.screenOf(section)` — الخريطة الوحيدة بين مدخل التنقّل والشاشة الفعلية، و`CLEANUP → Screens.DUPLICATES` موثّقة صراحة.
  2. `MainActivity.renderSection` صار يوزّع على `SectionScreens.screenOf(section)` بدل `section`، فلم يبقَ فرع مزدوج يمكن أن يخفي alias جديداً في المستقبل.
  3. أُزيل مسار `cleanup` من `MoreHubProductionRoutes.available()`: بطاقة "التنظيف" كانت تفتح شاشة الـdrawer نفسها. الـhub ينشر الآن `SEARCH` و`LIBRARY` فقط، وكلاهما شاشة لا يصلها الـdrawer.
- **الاختبارات (تحلّ محل اختبار enum-only):**
  - `hubPublishesOnlyScreensTheMainNavigationDoesNotReach` — يقارن **الشاشات المعروضة** لا الأسماء، بالعربية والإنجليزية؛ مع `CLEANUP` منشوراً كان سيفشل بـ`aliased = [DUPLICATES]`.
  - `cleanupIsDocumentedAsAnAliasOfTheDuplicatesScreen` — يثبّت أن `CLEANUP` غير موجودة في الـdrawer لكن شاشتها موجودة، أي الحالة التي فاتت الاختبار القديم.
  - `everySectionMapsToExactlyOneScreen` — يضمن أن كل `Sections` لها شاشة، وأن الحالة الوحيدة المشتركة هي زوج DUPLICATES/CLEANUP.
  - تحديث `everyPublishedRouteTargetsAnImplementedSection` إلى `{SEARCH, LIBRARY}` و`byId("cleanup") == null`.
- **لم يتغيّر:** `SideDrawerNavigation`، ولا التصميم، ولا أي شاشة إنتاجية أخرى؛ سلوك `CLEANUP` عند استدعائه برمجياً يبقى `duplicates()` عبر الخريطة الجديدة.
- **الحالة:** SUBMITTED — لا قبول ولا دمج مني؛ القرار لسالم.
- **NOT_RUN:** لا JDK/Gradle محلياً؛ التحقق عبر CI على exact final HEAD. جهاز/SAF/OpenList حي/playback: NOT_RUN حتى Prompt 17.

---

## ملحق 2 — تكامل renderer الإنتاجي مع AI-032 (2026-12-14)

- **Finding المرجعي:** PR #178 كان مقبولاً جزئياً فقط لأن MoreHubProductionRenderer كان يرسم البطاقات مستقلاً ولا يستهلك MoreHubUiPresentation / MoreHubUiRenderer من AI-032.
- **التغيير الإنتاجي:**
  1. أُضيفت ملفات AI-032 المعتمدة MoreHubUiPresentation.kt وMoreHubUiRenderer.kt إلى فرع KH-017 مع اختبارات presentation/renderer الخاصة بها، مع الحفاظ على نسخها الأصلية في فرع وPR AI-032.
  2. أصبح MoreHubProductionRenderer adapter يربط كل route بـMoreHubFeatureInput وcallback حقيقي إلى Sections، ثم يفوض grouping/localization/availability/accessibility/card rendering إلى الطبقة المشتركة.
  3. أزيلت ازدواجية رسم البطاقات من renderer الإنتاجي؛ لم يعد هناك renderer إنتاجي ثانٍ مستقل.
  4. بقي SectionScreens.screenOf هو مصدر الحقيقة لتحديد الشاشة الفعلية، وبقي CLEANUP alias لـDUPLICATES غير منشور كوجهة مستقلة.
- **الاختبارات:**
  - احتفظت باختبارات routes/rendering الحالية.
  - أضيفت assertions بأن بطاقة كل route تعرض حالة Available المولدة من presentation layer وأن callback يفتح وجهته الصحيحة.
  - أضيف اختبار empty state بالعربية عبر renderer المشترك.
  - اختبارات AI-032 presentation/renderer موجودة أيضاً على هذا الفرع؛ ملفاتها مطابقة لمحتوى فرع AI-032.
- **مزامنة main:** تم normal merge إلى الفرع؛ الفرع الآن مبني على main 668ec83928a0dcf7e522b9e0d98eae6942281d70 دون behind commits. تم الحفاظ على تحديثات MainActivity الحديثة ودمج إضافة More Hub فوقها.
- **Exact branch HEAD قبل تحديث التقرير:** 6551f7c70dce985a64a1cc91ed9dfa301b9fb413.
- **CI:** Android PR/Push وCodeQL على exact report-bearing HEAD قيد التشغيل/الانتظار؛ لا PASS مدعى.
- **Local build / Prompt 17:** لم ينفذ build محلي؛ اختبارات الجهاز وSAF/OpenList live وplayback/install/restore تبقى NOT_RUN.
- **الحالة:** SUBMITTED — بانتظار exact-head CI ومراجعة Salem.

---

## ملحق 3 — تصحيح compile test من CI (2026-12-14)

- Android PR run #49182463279 وPush run #49182456036 على predecessor HEAD 7dd5602ff6ff3869d80116318b803a4ed4ac1f3a كشفا compile error واحداً في اختبار empty state: لم يُمرر callback الإلزامي onOpen إلى MoreHubProductionRenderer.render.
- تم إصلاح الاختبار بإضافة callback فارغ؛ لم يتغير production code أو route behavior.
- Correction commit: 77440f2c10792d40e20219ba3cb83e592e64e3e2.
- يلزم Android PR/Push وDynamic/CodeQL جديد على exact report-bearing HEAD بعد هذا التصحيح؛ لا PASS مدعى.

## Salem temporary-takeover repair — 2026-12-14

- Fixed the drawer integration crash: `MoreHubProductionRenderer.render` now detaches the shared renderer's content LinearLayout from its ScrollView before returning it for embedding in the SideDrawer's own scroll container.
- Gave feature cards a dedicated `more-hub-card-` tag prefix. Child title/description/status tags retain their own `more-hub-feature-*` namespace, so card counting no longer counts descendants.
- Added a regression assertion that the returned production hub root has no existing parent. Existing DashboardMoreUiTest exercises the actual More drawer integration.
- Exact report-bearing HEAD: pending CI-triggered commit result below. Android PR/Push and CodeQL have not yet been re-run on this report-bearing HEAD.
- Local Gradle was not run; no local test success is claimed. Prompt 17 device/live QA remains NOT_RUN.

## Salem CI failure diagnosis and regression-test repair — 2026-12-14

- Android PR and Push CI both failed on exact HEAD `56d9b705b6c82c7318177c88a1beb7c6863ef6ce`; CodeQL passed. Inspection of the full test source found stale selectors in `MoreHubUiRendererTest`: card views were still queried with the former `more-hub-feature-*` prefix after production cards moved to the dedicated `more-hub-card-*` namespace. Child title/description/status tags intentionally remain `more-hub-feature-*`.
- Updated only the card selectors in the renderer tests to use `MoreHubUiRenderer.CARD_TAG_PREFIX`; child-view selectors were preserved. This keeps the unique card-tag fix and aligns tests with the production contract.
- Repair commit: `0b21a471517c545df1ad15221e51f4d5ed358143`.
- New exact-head Android PR/Push and CodeQL are required. No success is claimed until all finish.
- Local Gradle was not run. Device/live SAF/OpenList/playback/install/restore remain NOT_RUN for Prompt 17.
