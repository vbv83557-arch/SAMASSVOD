# خطة إغلاق فجوات Prompts 0–16 قبل Prompt 17

**تاريخ القرار:** 2026-12-07  
**المستودع:** [SACM871/SAMASSVOD](https://github.com/SACM871/SAMASSVOD)  
**الفرع المرجعي عند إعداد الخطة:** `main` — `66889b2deef652128bfe326e567bee42e2ffbc18`  
**قناة التنسيق:** [Issue #77](https://github.com/SACM871/SAMASSVOD/issues/77)  
**القرار:** لا يبدأ Prompt 17 حتى تُغلق جميع الفجوات البرمجية والاختبارات الآلية والتوثيقية المطلوبة في Prompts 0–16، وتراجع أدلتها. لا يُعد نجاح CI أو وجود PR مفتوح دليلاً كافياً لإغلاق Prompt.

## 1. قرار تأجيل الاختبارات الواقعية

بناءً على توجيه مالك المشروع، يُوقف حالياً مسار Android Instrumentation/Emulator، ويؤجل مع اختبار الهاتف الحقيقي إلى آخر مرحلة تحضيرية مباشرة قبل Prompt 17.

- AI-006 / PR #82 أُغلق دون دمج، مع الاحتفاظ بالفرع `ai/ali/p0-instrumentation-smoke` والكود الموجود عليه للرجوع إليه.
- آخر HEAD محفوظ: `8121314e4a58b7071686fb60f57b045c8aacdcbe`.
- آخر CI run: [47804479546](https://github.com/SACM871/SAMASSVOD/actions/runs/47804479546)، وانتهى بعد إغلاق PR بحالة `completed / cancelled`.
- هذه النتيجة **ليست نجاحاً ولا فشلاً للاختبار**؛ لم نحصل على نتيجة Instrumentation نهائية ولا تقرير اختبار. الحالة الصحيحة: `DEFERRED / NOT_RUN`.
- لا يُعاد تشغيل Emulator CI ولا يُعدّل اختبار Dashboard حالياً. لا يُنقل كود PR #82 إلى `main` في هذه المرحلة.
- في نهاية Prompts 0–16، وقبل Prompt 17 مباشرة، يعاد تقييم اختبار Instrumentation ويشغّل على Emulator إذا كانت بيئته مستقرة، ثم ينفذ اختبار الهاتف الحقيقي وOpenList/SAF الحي ضمن خطة QA النهائية.
- يجب تسجيل كل اختبار بوضوح: PASS / FAIL / BLOCKED / NOT_RUN. لا تُحوّل الحالة إلى PASS بمجرد نجاح build أو Unit Tests.

## 2. قواعد تنفيذ المهام العشر

1. لكل مهمة Owner واحد فقط، ومراجع مستقل، وفرع مستقل وPR مستقل.
2. علي ينفذ المهام الخمس المسندة إليه فقط، ويكتب تقارير `SUBMITTED` في `docs/ai-reports/ali/`. سالم يراجع ويقرر الاعتماد.
3. سالم ينفذ المهام الخمس المسندة إليه في فروع `ai/salem/`، ويراجع diff وCI بنفسه.
4. لا كتابة متزامنة على الملف نفسه. إذا تداخلت الملفات، تنفذ المهام بالتتابع ويُعلن قفل الملف قبل بدء المهمة التالية.
5. لا تعديل مباشر على `main`، ولا دمج PR دون قرار سالم بعد مراجعة مستقلة. لا تغيير على هوية التطبيق أو OpenList أو مفاتيح التوقيع أو بيانات المستخدم.
6. استخدم Unit/Robolectric/Repository/Database tests حيث تناسب. لا تنشئ أو تعِد تشغيل Android Instrumentation ضمن هذه المهام؛ هذا الاختبار مؤجل.
7. اختبارات OpenList الحي وSAF الفعلي والهاتف الحقيقي تبقى مؤجلة إلى المرحلة النهائية قبل Prompt 17. استخدم fakes/local test server/fixtures للاختبارات الآلية دون بيانات اعتماد حقيقية.
8. كل مهمة يجب أن تحدّث تقريرها، وقائمة الميزات، وسجل المشاكل، وحالة المشروع بما يطابق الأدلة، لا بما يصفه المنفذ فقط.

## 3. المهام العشر وتوزيع الملكية

### مهام علي — خمس مهام

#### AI-007 — إغلاق فجوات Prompt 16: Settings
- **Owner:** علي. **Reviewer:** سالم.
- **الفرع/PR الحالي:** `ai/ali/prompt-16-settings` / [PR #80](https://github.com/SACM871/SAMASSVOD/pull/80).
- **الحالة الحالية:** PR مفتوح، وCI [47790313469](https://github.com/SACM871/SAMASSVOD/actions/runs/47790313469) نجح في Lint وUnit Tests وDebug APK ورفع artifacts؛ هذا لا يثبت اكتمال كل إعدادات Prompt 16.
- **النطاق:** مراجعة البنود المتبقية 134–139 في Master Checklist: System Default theme، إعدادات العرض/الفرز/التاريخ، Cache والتخزين والتنزيلات، العمليات والإشعارات والعمل بالخلفية، الخصوصية والسلوك، وحفظ الإعدادات واستعادتها وتأثيرها الفعلي.
- **الملفات المسموحة:** ملفات Settings الحالية ومواردها واختباراتها فقط، بما فيها `SettingsRepository.kt` وملفات الاختبار المرتبطة. لا توسّع التغيير إلى إعادة هيكلة MainActivity.
- **القبول:** كل خيار ظاهر له أثر حقيقي أو يزال إن كان غير مدعوم؛ قيم غير صالحة تُطبّع بأمان؛ الإعدادات تستمر بعد إعادة إنشاء Activity؛ لا مسح Cache يمس الحسابات أو إعدادات التطبيق؛ Unit/Robolectric tests تغطي القيم الافتراضية والترحيل من المفاتيح القديمة.
- **التسليم:** تحديث AI-005 أو تقرير متابعة واضح، HEAD/PR/CI/Artifacts، قائمة البنود المنجزة والمتبقية.

#### AI-008 — إغلاق فجوات Prompt 13: Transfer conflict and partial outcomes
- **Owner:** علي. **Reviewer:** سالم.
- **فرع جديد:** `ai/ali/prompt-13-transfer-edge-cases`.
- **النطاق:** بنود 113–116: سياسات التعارض (replace/skip/rename/cancel) حسب المواصفات، التحقق من parent paths للعناصر المتداخلة، منع الوجهات الدائرية أو داخل المصدر، نتائج كل عنصر في العمليات الجماعية، الفشل الجزئي والإلغاء وعدم فقد المصدر.
- **الملفات المسموحة:** transfer preflight/policy/engine وملفات الاختبار التابعة لها. لا تعديل على UI أو MainActivity أو OpenList endpoint.
- **القبول:** اختبارات Unit/Robolectric للحالات الحدّية، إثبات أن preflight يمنع mutation غير الآمن، وأن كل عنصر يسجل Completed/Failed/Not attempted بدقة، وأن إلغاء Move لا يحذف المصدر قبل اكتمال مرحلة النسخ وفق العقد الحالي.
- **مؤجل:** الاختبار الفعلي على OpenList وحسابين حقيقيين إلى المرحلة النهائية قبل Prompt 17.

#### AI-009 — إكمال Prompt 14: Favorites & Recent
- **Owner:** علي. **Reviewer:** سالم.
- **فرع جديد:** `ai/ali/prompt-14-favorites-recent-gaps`.
- **النطاق:** البنود 119–122: البحث والفرز داخل المفضلة، إضافة/إزالة/إدارة المفضلة، إدارة ومسح سجل الملفات والمجلدات الحديثة، عزل الحسابات، والتعامل مع المسارات المتغيرة أو العناصر المحذوفة/غير المتاحة.
- **الملفات المسموحة:** repository/queries/renderers وموارد Favorites/Recent واختباراتها. لا تعدّل Settings أو Help Center في هذه المهمة.
- **القبول:** اختبارات deduplication وعزل الحسابات والفرز والبحث والمسح وعدم حذف ملفات الخادم عند إزالة عنصر من المفضلة/السجل؛ حالات empty/error واضحة؛ العربية والإنجليزية محفوظتان.
- **مؤجل:** التحقق البصري على الهاتف وفتح ملفات حقيقية إلى QA النهائي.

#### AI-010 — إكمال Prompt 15: Help Center
- **Owner:** علي. **Reviewer:** سالم.
- **فرع جديد:** `ai/ali/prompt-15-help-center-gaps`.
- **النطاق:** البنود 123–127: تغطية كل مواضيع المساعدة، الأسئلة الشائعة وإجاباتها، خطوات الاستخدام والأمثلة والتحذيرات، البحث والتنقل، ومراجعة العربية/الإنجليزية وRTL/LTR.
- **الملفات المسموحة:** مصادر محتوى Help Center وموارده وطبقة البحث/التنقل واختباراتها. لا تعديل على Favorites أو Settings.
- **القبول:** كل موضوع مرتبط بسلوك موجود فعلياً؛ لا تعليمات مختلقة أو أزرار وهمية؛ البحث يعيد نتائج صحيحة؛ الروابط الداخلية لا تؤدي إلى وجهات مفقودة؛ اختبار تغطية المحتوى واللغة.

#### AI-011 — اختبارات Dashboard وMore غير المعتمدة على Emulator
- **Owner:** علي. **Reviewer:** سالم.
- **فرع جديد:** `ai/ali/prompt-1-5-dashboard-more-tests`.
- **النطاق:** سد فجوات Prompt 1 وPrompt 5 التي يمكن اختبارها آلياً دون Android Instrumentation: حالات Dashboard (loading/empty/error/offline/partial/session expired)، تحديث البيانات ومصادر القيم، وجهات More وثباتها وعدم تكرارها، واختبارات منطقية/Presentation باستخدام Robolectric أو Unit tests.
- **الملفات المسموحة:** Dashboard/More state/presentation helpers وملفات الاختبار. لا تضف `androidTest` ولا Emulator workflow ولا تغيّر سلوك الاتصال.
- **القبول:** لا قيم إحصائية وهمية، لا روابط شكلية، جميع الوجهات المعلنة مرتبطة بوجهات موجودة، واختبارات للحالات السلبية والتبديل بين اللغتين.
- **مؤجل:** اختبار UI/Instrumentation الفعلي على الهاتف إلى المرحلة النهائية.

### مهام سالم — خمس مهام

#### AI-012 — إغلاق فجوات Prompt 0: Architecture and MainActivity decomposition
- **Owner:** سالم. **Reviewer:** علي (مراجعة قراءة فقط إذا توفرت؛ وإلا توثّق مراجعة ذاتية مستقلة).
- **فرع:** `ai/salem/prompt-0-mainactivity-decomposition`.
- **النطاق:** تنفيذ استخراج تدريجي منخفض المخاطر وفق `docs/MAINACTIVITY_EXTRACTION_ROADMAP_AR.md`: characterization tests أولاً، ثم فصل وحدة/عارض قراءة واحدة في كل PR، مع الحفاظ على السلوك وعقود callbacks. لا إعادة كتابة شاملة.
- **الملفات المسموحة:** وحدة الاستخراج المحددة في كل PR وملفات الاختبار والتقرير. لا تعديل على Settings/Favorites/Help أثناء امتلاك علي لهذه الملفات.
- **القبول:** لا تغيير في OpenList requests أو authentication أو SQLite schema أو signing أو applicationId؛ اختبارات قبل/بعد تثبت نفس النتائج؛ build وLint ناجحان.

#### AI-013 — تدقيق Android Lint وإغلاق التحذيرات ذات الأولوية
- **Owner:** سالم. **Reviewer:** علي (قراءة فقط).
- **فرع:** `ai/salem/prompt-0-lint-baseline`.
- **النطاق:** استخراج baseline حديث من main؛ تصنيف التحذيرات حسب الخطورة، ثم إصلاح RTL والترجمات والموارد غير المستخدمة ومشكلات API/الأمان ذات الأثر. لا تحديث شامل للمكتبات أو SDK لمجرد اقتراح Lint.
- **الملفات المسموحة:** موارد XML/values وملفات Gradle/Manifest ذات الصلة وإصلاحات صغيرة محددة؛ لا تعدّل الملفات المحجوزة في مهام علي.
- **القبول:** تقرير قبل/بعد بالأعداد والفئات، لا regressions، Android Lint وUnit Tests وDebug APK ناجحة، وتوثيق أي تحذير مقبول مع سبب.

#### AI-014 — استكمال Prompt 2: File Manager state, pagination and search correctness
- **Owner:** سالم. **Reviewer:** علي (قراءة فقط).
- **فرع:** `ai/salem/prompt-2-file-manager-state`.
- **النطاق:** فصل/تثبيت حالة المتصفح والصفحات والبحث والفرز، إلغاء البحث القديم ومنع النتائج المتأخرة من استبدال النتائج الأحدث، pagination بأحجام 50/100/200، وحالات Unauthorized/Large Directory/Partial Results.
- **الملفات المسموحة:** file browser state/controller/repository وملفات الاختبار التابعة؛ لا تغيّر OpenList API أو HTTP semantics أو واجهة Settings/Favorites/Help.
- **القبول:** اختبارات للصفحات بلا تكرار/تخطي، نتائج بحث متزامنة، إلغاء الطلبات، أسماء عربية وطويلة، أخطاء 401/403/429/5xx، ونجاح build.

#### AI-015 — إغلاق فجوات Prompts 3–4: Duplicate Finder and Operations Center
- **Owner:** سالم. **Reviewer:** علي (قراءة فقط).
- **فرع:** `ai/salem/prompt-3-4-duplicate-operations`.
- **النطاق:** مراجعة DuplicateCleanupPolicy/Engine وحماية النسخة الأخيرة، وOperationQueue لاستعادة العمليات، منع التكرار، الفشل الجزئي، الإلغاء وإعادة المحاولة واستمرار الحالة بعد process recreation عبر اختبارات JVM/Robolectric.
- **الملفات المسموحة:** duplicate cleanup وoperation queue/recovery helpers وملفات اختبارها. لا تغيّر مسارات OpenList أو شاشة النقل التي يملكها AI-008.
- **القبول:** اختبارات تحتفظ بنسخة محمية محلياً وسحابياً، وتثبت الحالات terminal/non-terminal، عدم تكرار العملية، وعدم فقد حالة العملية عند الاستعادة. لا اختبار حذف حي.

#### AI-016 — استكمال Prompts 6–11: Scan, Offline Index, Backup/Restore, Media, Analytics, Account Comparison
- **Owner:** سالم. **Reviewer:** علي (قراءة فقط).
- **فرع:** `ai/salem/prompt-6-11-data-and-analytics`.
- **النطاق:** مراجعة فجوات الوظائف والاختبارات في SAF scan وoffline index وFull/Incremental backup/restore وmedia library وanalytics وaccount comparison؛ إعطاء الأولوية لسلامة البيانات وrollback وaccount scoping وchecksum وعدم تسريب الأسرار.
- **الملفات المسموحة:** scan/index/backup/media/analytics/comparison data/domain helpers وملفات اختبارها. لا تعديل على Settings/Favorites/Help أو transfer engine.
- **القبول:** اختبارات fakes/Robolectric للمسح الملغى والفاشل، stale index، Full→Incremental→Restore، rollback عند تلف/فقد جزء، metadata للوسائط، حساب التحليلات من بيانات حقيقية فقط، وN/A للحسابات غير المتاحة. لا أسرار أو بيانات حقيقية في fixtures/logs.
- **مؤجل:** SAF provider الفعلي وOpenList الحي واختبارات الهاتف إلى المرحلة النهائية.

## 4. ترتيب التنفيذ وبوابات الانتقال

- يبدأ علي أولاً بإغلاق PR #80 / AI-007 لأنه العمل المفتوح الحالي، مع إبقاء PR مفتوحاً للمراجعة وعدم الدمج تلقائياً.
- بعد ذلك تُنفذ فجوات Prompts 13 ثم 14 ثم 15، ثم اختبارات Dashboard/More القديمة حسب توفر الملفات وعدم التعارض.
- ينفذ سالم مهامه على فروع مستقلة؛ يمكن أن تتوازى فقط إذا كانت ملفات الملكية منفصلة تماماً. أي ملف مشترك، خصوصاً MainActivity، له مالك واحد في كل وقت.
- لا تُعتبر أي مهمة مقبولة قبل مراجعة diff والاختبارات وCI على آخر HEAD وتحديث التقرير والوثائق.
- بعد إغلاق AI-007 إلى AI-016، يجري سالم تدقيق مطابقة شامل لـ Prompts 0–16 مقابل المواصفات وقائمة الميزات وسجل المشاكل.
- إذا بقيت فجوة برمجية أو اختبار آلي مطلوب، تفتح مهمة إصلاح إضافية قبل Prompt 17؛ لا نبدأ Prompt 17 لمجرد انتهاء المهام العشر.
- عند اكتمال جميع الفجوات، تنفذ المرحلة المؤجلة: Android Instrumentation/Emulator، ثم اختبار الهاتف الحقيقي، وOpenList/SAF live QA، والترقية والنسخ والاستعادة. بعدها فقط يبدأ Prompt 17 رسمياً.

## 5. معيار إغلاق Prompts 0–16

لا يغلق أي Prompt إلا بعد ربط كل معيار قبول بأحد الأدلة التالية:
- commit/PR مدمج ومراجع.
- Unit/Robolectric/Repository/Database test ناجح على آخر HEAD.
- CI ناجح على آخر HEAD مع Lint وDebug APK.
- توثيق صريح لأي بند غير قابل للاختبار آلياً وموعد اختباره الواقعي.

تظل الاختبارات الواقعية المؤجلة بحالة NOT_RUN حتى تنفيذها. لا يُسمح بتغييرها إلى PASS في التقارير أو قوائم الميزات قبل وجود دليل مباشر.
