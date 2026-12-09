# خطة إغلاق Prompts 0–16 قبل Prompt 17

**تاريخ التحديث:** 2026-12-08  
**المستودع:** [vbv83557-arch/SAMASSVOD](https://github.com/vbv83557-arch/SAMASSVOD)  
**main المرجعي:** `37cc5d06b3c53fda67fa376aaf438b93b57763ed`  
**المالك التنفيذي الحالي:** سالم  
**قناة الحالة:** [Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77)

## 1. قرار الاختبارات الواقعية

لا يبدأ Prompt 17 الآن. Android Instrumentation/Emulator والهاتف الحقيقي وSAF الفعلي وOpenList الحي واختبار المشغل الخارجي وRelease signing/install QA كلها `DEFERRED / NOT_RUN` حتى المرحلة النهائية مباشرة قبل Prompt 17. لا تعتبر Unit/Robolectric أو Debug APK دليلاً على هذه الاختبارات.

## 2. الطلبات الحالية

| PR | النطاق | الدليل الحالي | الخطوة التالية |
|---:|---|---|---|
| #99 | Dashboard/More UI tests | CI #610 SUCCESS؛ 239 tests، 9/9 DashboardMoreUiTest | مراجعة test-only diff |
| #105 | SideDrawer RTL/LTR | CI #607 SUCCESS؛ direct view RTL/LTR test | مراجعة production fix مع #109 |
| #91 | Favorites/Recent DB tests | CI #602 SUCCESS؛ 238 tests، 8/8 DB | مراجعة DB coverage |
| #107 | Favorites/Recent UI tests | CI #598 SUCCESS؛ 242 tests | مراجعة UI acceptance |
| #108 | Movies/Series | CI #601 SUCCESS؛ 245 tests | مراجعة التصنيف والتشغيل والحدود |
| #109 | Help Center + supportsRtl | CI #603 SUCCESS | مراجعة المحتوى والتنقل وManifest |
| #110 | File Manager cancellation/pagination | CI #605 SUCCESS | مراجعة epochs/cancellation/page gate |
| #111 | Settings | CI #613 قيد التنفيذ على HEAD `05b023262a4beff4252519fdc8748bd7257a3c8a` | إغلاق CI وإصلاح أي فشل |
| #112 | File Manager presentation edge tests | CI #611 قيد التنفيذ | مراجعة الحدود والرسائل واختبارات 401/403 |
| #113 | تحديث الوثائق والحالة | CI #612 قيد التنفيذ | مراجعة الاتساق مع الأدلة |

كل PR أعلاه مفتوح وغير مدمج عند تاريخ إعداد هذه الخطة. لا تعدّ PR مفتوحاً إنجازاً مدمجاً.

## 3. الطلبات القديمة المستبدلة

- #80 Settings القديم يستبدله #111 المبني على current main.
- #86 File Manager القديم يستبدله #110.
- #92 Help Center القديم يستبدله #109.
- #94 Movies/Series القديم يستبدله #108.
- #98 Favorites/Recent UI القديم يستبدله #107.
- #101 SideDrawer المكرر يستبدله #105.
- #71 و#83 توثيق تاريخي متقادم يستبدله #113 بعد نجاح CI والمراجعة.

## 4. ترتيب الإغلاق

1. إنهاء CI الحالي على #99 و#105 و#111 و#112 و#113، وتوثيق exact HEAD لكل نتيجة.
2. مراجعة كل diff على حدة، مع مراجعة مستقلة لطبقات DB/UI وعدم دمج PRs المتداخلة معاً دون ترتيب واضح.
3. إغلاق الطلبات القديمة فقط عندما يكون البديل الحديث موجوداً وCI أخضر، مع تعليق يشرح سبب الاستبدال.
4. مطابقة كل معيار في Prompts 0–16 مع ملف/اختبار/CI أو دليل جهاز، وتسجيل ما هو IMPLEMENTED / PARTIAL / BLOCKED / DEFERRED.
5. تحديث سجل المشاكل وخارطة الطريق وتقرير المطابقة النهائي على أحدث main.
6. بعد إغلاق Prompts 0–16، تنفيذ Prompt 17: Emulator Instrumentation، هاتف فعلي، SAF، OpenList حي، المشغل الخارجي، Release موقّع، اختبار التثبيت والتحديث فوق نسخة سابقة، وفحص package/version/signature.

## 5. قواعد التنفيذ

- سالم يتولى التنفيذ والمراجعة المباشرة؛ لا تنتظر تسليمات من منفذ آخر.
- لا تعديل مباشر على main، ولا دمج قبل مراجعة diff وCI أخضر على exact HEAD.
- لا تغيّر package/applicationId أو مفاتيح التوقيع أو schema أو OpenList contract دون ضرورة واختبارات.
- لا تستخدم أسرار أو بيانات اعتماد حقيقية في تقارير CI أو screenshots.
- لا تُسجل PASS لأي اختبار لم يُنفذ فعلياً.

**الحالة:** العمل البرمجي/الآلي قيد الإغلاق. Prompt 17 مؤجل.


---

## 6. تحديث الحالة بعد نقل الملكية ودمج PR #126 — 2026-12-09

هذه الإضافة هي المرجع التشغيلي الحالي؛ الأقسام السابقة تحفظ لقطة تاريخية بتاريخ 2026-12-08 ولا تعكس حالة PRs الحالية.

### حالة main وCI

- آخر commit على `main`: `87abeadfe35472e189c89063164918445b4e5706` (دمج توثيق PR #126).
- PR #126 دمج بعد نجاح CI [48284585936](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48284585936) على exact head `519dfc222f098b41a09bb33f6663209c25c48d87`؛ شمل Android Lint وUnit/Robolectric وDebug APK/artifact upload. Signed Release skipped لأن الحدث pull_request.
- لم يظهر CI run على merge commit نفسه عند إعداد هذا التحديث؛ لا نسجل CI main بعد الدمج PASS دون run مستقل.

### بوابات AI-018 وAI-019

| المهمة | الحالة الحالية | الدليل / المطلوب |
|---|---|---|
| AI-018 / Prompt 6 / PR #124 | UNDER_PRIMARY_REVIEW — لا دمج بعد | HEAD `5a3176f891d877d41b329ded2714f867024cbff9`؛ CI [48278297997](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48278297997) SUCCESS على exact HEAD. الكود اجتاز مراجعة سالم للـ iterative SAF traversal وcombined-state والـ atomic writer وScheduledBackupService. المطلوب تحديث تقرير علي بنتيجة CI/artifact ثم CI جديد على exact report-bearing HEAD. |
| AI-019 / Prompt 8 / PR #127 | PAUSED / CHANGES_REQUIRED | HEAD `01bff4c0b0d5b4296fa4e59916e68ba5b2067544`. لا commits جديدة قبل إعادة تفعيل سالم. findings: account metadata update مع حفظ token، rule IDs في Incremental restore، stale automation_rule_item_results، recent_files label/kind، insert failure handling، appVersion/compatibility، encryption/password tests، وrollback بعد settings apply. إصلاح baseline atomic writer موجود في AI-018 وسيأتي عبر دمجه. |

### PRs التي تنتظر التسوية بعد إغلاق AI-018

- **#91 — AI-009 Favorites/Recent:** HEAD `00094e9c2d087d762efbc73c6b4f3fd96e328513`، base `37cc5d06b3c53fda67fa376aaf438b93b57763ed`؛ 8 commits ahead / 9 behind current main عند آخر compare. CI السابق [48015001850](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48015001850) FAILURE على HEAD قديم. الاختبار فريد وغير موجود في main. بعد AI-018: دمج main إلى الفرع دون force-push/rebase/cherry-pick، ثم CI جديد ومراجعة exact HEAD.
- **#99 — AI-011 Dashboard/More:** HEAD `8e7814a16245537dc8d5c1de7515b813704040b9`، base `37cc5d06b3c53fda67fa376aaf438b93b57763ed`؛ 20 ahead / 9 behind current main. CI السابق [48014995198](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48014995198) FAILURE على HEAD قديم. الاختبارات التسعة فريدة. بعد AI-018: دمج main إلى الفرع دون force-push/rebase/cherry-pick، نقل التقرير من المسار التاريخي `docs/ai-reports/secondary-chatgpt/` إلى `docs/ai-reports/ali/` مع حفظ المحتوى، ثم CI جديد ومراجعة.
- **#122:** يبقى مفتوحاً حتى إتمام مقارنة المحتوى الفريد بعد دمج #126؛ لا حذف لفرعه أو سجله.
- **#113 و#83:** يحتويان هذه الخطة ومقاطع حالة تاريخية. هذا الملف حُفظ الآن في main عبر PR سالم مستقل؛ لا تغلقهما قبل مقارنة بقية الملفات والتأكد من عدم فقد محتوى فريد.
- **#71:** لا يغلق قبل إكمال مقارنة الوثائق وحفظ أي محتوى فريد.

### شروط بدء Prompt 17

لا يبدأ Prompt 17 حتى إغلاق Prompts 0–16 بمراجعة مستقلة لكل PR وCI على exact HEAD، مع توثيق العناصر غير القابلة للاختبار آلياً. يظل Android Instrumentation/Emulator والهاتف الحقيقي وSAF provider الفعلي وOpenList live والمشغل الخارجي وترقية APK فوق نسخة مثبتة `DEFERRED / NOT_RUN` حتى المرحلة النهائية، ولا تُحوّل إلى PASS بناءً على CI أو Robolectric.

### قاعدة حفظ الوثائق

هذه الخطة كانت موجودة في PR #113 وPR #83 ولم تكن ضمن PR #126 المدمج؛ لذلك نُقلت كملف مستقل دون إسقاط محتواها التاريخي. لا يُغلق #113 أو #83 لمجرد وجود هذا الملف؛ يجب مقارنة بقية التغييرات والاحتفاظ بكل سجل أو معلومة فريدة.


## 7. تحديث حاكم بعد إعادة توزيع الفريق — 2026-12-09

هذه الإضافة تتجاوز اللقطات التاريخية أعلاه.

- Current main: `eaf514d98a35ae51e69c3882c90e7285f99805da`; CI #48320914450 SUCCESS.
- سعود PAUSED مؤقتاً؛ لا SD tasks أو commits أو PRs جديدة حتى إعادة التفعيل.
- خالد يملك KH-003..KH-012 (10 مهام)، بالترتيب حسب Prompt: 0، 7، 9، 10، 11، 12، 13، 14، 15، 16. يبدأ بـ KH-003 تحليل Prompt 0 وخطة الاختبارات والملفات دون كود قبل موافقة سالم.
- علي يملك AI-019/#127 فقط. HEAD `a40ba8e799bbb2e031db9ec0ae06b9c716bef47f`; CI #48331712846 SUCCESS، لكن rollback للحسابات المضافة خلال Full/Incremental restore الفاشل ما زال finding مفتوحاً. لا AI-020.
- سالم يراجع AI-019 وPR #135، ثم يراجع #91/#99 الفريدين بعد مزامنة current main. لا merge لأي PR قبل مراجعة diff وCI على exact final HEAD.
- PR #135 HEAD `c63de7d9c5cfb716974ed610743953181dae6ae7`; CI #48336466035 IN_PROGRESS وقت التحديث. تغييرات توثيقية فقط.
- Prompt 17 يبقى NOT_STARTED حتى إغلاق Prompts 0–16. الهاتف الحقيقي، Emulator/Instrumentation، SAF provider، OpenList live، مشغل الفيديو، الترقية/الاستعادة الفعلية، وتوقيع/تثبيت Release: DEFERRED / NOT_RUN.
