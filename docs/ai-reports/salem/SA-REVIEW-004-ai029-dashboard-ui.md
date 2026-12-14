# SA-REVIEW-004 — مراجعة واعتماد شريحة AI-029 / Dashboard UI

**التاريخ:** 2026-12-11  
**المراجع والمالك:** سالم  
**المستودع:** `vbv83557-arch/SAMASSVOD`  
**PR المنفذ:** https://github.com/vbv83557-arch/SAMASSVOD/pull/156  
**قناة القرار:** https://github.com/vbv83557-arch/SAMASSVOD/issues/77

## القرار

[VERIFIED] **ACCEPTED / MERGED — ضمن نطاق واجهة العرض المستقلة فقط.**

لا يعني هذا القرار اكتمال Prompt 1 أو ربط Dashboard بمصادر الإنتاج. عقد البيانات KH-013 مدمج بصورة منفصلة، لكن Activity/adapter wiring ما زال خارج نطاق PR #156 ويحتاج تكليفاً وallowlist مستقلين من سالم.

## نقطة الأساس والفرع

- Base main قبل الدمج: `6e070508a82e29e970ce4ff3181ba72a1c2f9656`.
- Branch: `ai/ali/prompt-1-dashboard-ui`.
- Exact report-bearing HEAD: `ab7c7121a4f341ed7653c16300dbd28fdddf4f61`.
- Compare قبل الدمج: 39 ahead / 0 behind.
- الملفات المتغيرة: خمسة ملفات فقط، كما يلي:
  1. `app/src/main/java/com/samavod/vod/DashboardUiPresentation.kt`
  2. `app/src/main/java/com/samavod/vod/DashboardUiRenderer.kt`
  3. `app/src/test/java/com/samavod/vod/DashboardUiPresentationTest.kt`
  4. `app/src/test/java/com/samavod/vod/DashboardUiRendererTest.kt`
  5. `docs/ai-reports/ali/AI-029-prompt-1-dashboard-ui.md`

لم يتغير `MainActivity.kt` أو adapter أو `DashboardData.kt` أو أي ملف مملوك لخالد/سالم.

## المراجعة المستقلة

### عقد المقاييس

- Active Operations يجمع Running + Waiting + Paused فقط عندما تكون القيم الثلاث معروفة وغير سالبة؛ وإلا يعرض Unavailable.
- العدادات الثلاثة تبقى مستقلة ولا تتحول القيم المجهولة إلى صفر.
- Duplicate groups مقياس UI host-owned عبر `duplicateGroupCount: Int?` فقط؛ لم يُضف إلى KH-013 / `DashboardData` ولم يضف المكوّن query أو repository أو adapter.
- الاختبارات تغطي duplicate known/zero/unavailable، وActive Operations aggregation، والحالات null/negative.

### Renderer

- يرسم metrics وshortcuts فقط.
- لا يعيد رسم Dashboard header/refresh أو status/account summary أو Operations Center card المملوكة للـhost.
- اختبارات Robolectric تتحقق من غياب هذه العناصر، وتتحقق من callbacks للمقاييس والاختصارات واتجاه RTL/LTR.
- refresh decision وحالات الاتصال/البيانات تظل في presentation model للاستهلاك المستقبلي؛ لم يُدّعِ renderer امتلاكها أو تنفيذ Activity navigation.

### أخطاء CI التي صُححت

- CI `48766172367` فشل على predecessor بسبب enum `DUPLICATE_GROUPS` غير الموجود؛ أضيف enum member.
- CI `48767730049` فشل على predecessor بسبب import `assertNull` غير الموجود في Renderer test؛ أضيف import صريح.
- لم تُخفَ نتائج التشغيلين الفاشلين؛ بقيت مسجلة في تقرير علي وPR body كأدلة تاريخية على predecessor heads.

## الاختبارات وCI

- Presentation JVM: 13 tests.
- Renderer Robolectric: 4 tests.
- الإجمالي: **17 اختباراً مستهدفاً**.
- Exact report-bearing HEAD CI #1260 / run `48768724423`: **SUCCESS**.
- Android scope guard: PASS.
- Android Lint: PASS.
- Unit/Robolectric: PASS.
- Debug APK + artifact upload: PASS.
- Debug artifact #16513873390، `samavod-debug-ba5c0cf2ffb6f40f681921dd6a00900bab309760`، 3,942,225 bytes.
- Signed Release في pull_request: SKIPPED، ولا أسجله PASS.
- Gradle محلياً: NOT_RUN.
- هاتف Android فعلي وOpenList/SAF live وتشغيل وسائط: NOT_RUN؛ مؤجلة إلى Prompt 17.

## الدمج والتحقق على main

- PR #156 دُمج بدمج عادي.
- Merge SHA: `719722c945a7e838eb55bc7cff4f19c31be400a5`.
- Main post-merge CI #1184 / run `48769750152`: **SUCCESS** على exact merge SHA.
- Debug artifact #16515666919، `samavod-debug-719722c945a7e838eb55bc7cff4f19c31be400a5`, 3,945,368 bytes.
- Signed Release artifact #16517060004، `samavod-release-719722c945a7e838eb55bc7cff4f19c31be400a5`, 2,709,119 bytes.
- KH-013 / PR #155 كان مدمجاً قبل هذا الدمج؛ لا يخلط هذا القرار بين العقد والـUI adapter.

## المتبقي

1. تحديد adapter/Activity integration للـDashboard على أساس KH-013 المعتمد.
2. ربط refresh/navigation بالـhost الفعلي ضمن allowlist مستقلة.
3. اختبار التكامل على مستوى Activity/Robolectric عند تنفيذ التكامل.
4. Prompt 17 يبقى QA النهائي؛ لا ادعاء باختبار جهاز أو OpenList/SAF حي.

**الخلاصة:** قبل سالم AI-029 كطبقة presentation/renderer مستقلة بعد diff review و17 اختباراً وCI exact-head ناجح وmain post-merge CI ناجح. Prompt 1 الإنتاجي لا يزال مفتوحاً حتى اكتمال التكامل الفعلي.

## الحالة الحاكمة بعد دمج AI-029 — 2026-12-11 (تحديث 14:39 +03)

هذه اللقطة هي الأحدث في هذا الملف وتعلو على الحالات الأقدم. المرجع الحي هو GitHub وIssue #77.

- **main:** `719722c945a7e838eb55bc7cff4f19c31be400a5`; CI بعد الدمج `48769750152` SUCCESS على SHA نفسه، مع Debug وSigned Release artifacts.
- **KH-013 / PR #155:** MERGED؛ القبول يخص DashboardData contract فقط، ولا يثبت production adapter.
- **AI-029 / PR #156:** ACCEPTED / MERGED عند `719722c945a7e838eb55bc7cff4f19c31be400a5`؛ خمسة ملفات presentation/renderer/tests/report. Prompt 1 production integration ما زال OPEN.
- **SA-002 / PR #162:** Draft / UNDER_PRIMARY_REVIEW؛ الفرع `ai/salem/prompt-3-duplicate-safety`، report-bearing HEAD `09ebbca377d2cb4feff427b2903217308d92694f`، 61 ahead / 0 behind، وتسعة ملفات allowlist بالضبط. CI `48775481430` على exact HEAD كان IN_PROGRESS عند آخر فحص؛ CI السابق `48774644084` على predecessor `999b9d9efeb33d99f3197ac404d59988e03551be` SUCCESS (Scope Guard/Lint/Unit-Robolectric/Debug artifact PASS، Release SKIPPED). 26 targeted tests: 7 local policy + 7 local engine + 12 cloud policy/executor. لا قبول أو دمج قبل exact-head CI النهائي ومراجعة المخاطر.
- **KH-014 / Prompt 2:** read-only audit ACCEPTED؛ التنفيذ NOT_STARTED حتى دمج SA-002. الفجوات المعتمدة: refresh stale-cache fallback، pagination no-progress termination، وhost/controller integration coverage. كل حالات Prompt 2 الكاملة في Issue #77 comment 7618752640.
- **AI-032 / Prompt 5 UI slice:** ASSIGNED لعلي على فرع جديد `ai/ali/prompt-5-more-hub-ui`؛ حتى 14:39 لم يظهر الفرع بعد. النطاق خمسة ملفات presentation/renderer/tests/report فقط؛ لا MainActivity أو SideDrawer أو navigation wiring. KH-017 يبقى ملك خالد للتكامل؛ AI-032 لا يغلق Prompt 5.
- **SA-001 / PR #157، AI-030 / PR #159، AI-031 / PR #161:** MERGED ضمن النطاقات المحدودة فقط. AI-031 اختبار UI مستقل ولا يغلق KH-016/Prompt 4.
- **KH-015 / KH-016 / KH-017:** NOT_STARTED. **Prompt 17:** NOT_STARTED.
- **الاختبارات الحية:** جهاز فعلي، SAF/OpenList live، playback، install/upgrade/restore = NOT_RUN / DEFERRED إلى Prompt 17.
- **تقارير علي:** تبقى في `docs/ai-reports/ali/` ويملك علي محتواها؛ قرارات سالم تحفظ في `docs/ai-reports/salem/` وIssue #77.

لا merge لمجرد CI أخضر. سالم وحده يراجع diff وCI exact-head ومخاطر البيانات والأمان ويصدر قرار القبول والدمج. تحفظ الفروع والتقارير التاريخية.
