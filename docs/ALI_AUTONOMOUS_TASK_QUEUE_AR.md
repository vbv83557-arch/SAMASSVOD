# طابور مهام علي المتتابع — SAMASSVOD

**تاريخ الإعداد:** 2026-12-07  
**المستودع:** [vbv83557-arch/SAMASSVOD](https://github.com/vbv83557-arch/SAMASSVOD)  
**الفرع الأساسي:** `main`  
**المنفذ:** علي  
**المرجع الحاكم:** [AI_WORK_ASSIGNMENTS.md](AI_WORK_ASSIGNMENTS.md)

## قواعد التشغيل

- يبدأ هذا الطابور بعد إغلاق علي تكليفاته الحالية AI-009 وAI-010 وAI-011 وتقديم PRs وتقاريرها.
- ينفذ علي المهام بالترتيب AI-017 ثم AI-018 ... AI-026. بعد اكتمال كل مهمة وفق تعريف الاكتمال أدناه، يبدأ التالية فوراً دون انتظار موافقة سالم أو المستخدم.
- تعريف الاكتمال: نطاق منفذ، مراجعة ذاتية، اختبارات مناسبة، CI أخضر على أحدث commit، PR إلى main، وتقرير يذكر النتائج والأدلة والمتبقي.
- إذا طلب سالم تعديلات على مهمة، علي هو المسؤول عن إصلاحها؛ لا ينتظر سالم ليصلحها نيابة عنه. لا يدمج PR فيه blocker، لكن يجوز مواصلة مهمة لاحقة مستقلة لا تتداخل ملفاتها.
- مهمة واحدة نشطة لعلي في كل مرة، مع السماح بإبقاء PR سابق مفتوحاً للمراجعة إذا كانت المهمة التالية مستقلة تماماً. لا تعدّل ملفات PR سابق دون تنسيق.
- لا تغيّر `applicationId = com.samavod.vod` أو OpenList auth/session أو signing أو بيانات المستخدم أو migrations دون حماية واختبارات.
- لا تشغيل لـ emulator/instrumentation المؤجل AI-006. كل QA حي (هاتف/SAF/OpenList) يظل Prompt 17.

## المهام العشر

### AI-017 — Prompt 2: File Manager pagination and request lifecycle
**الهدف:** إغلاق فجوات مدير الملفات بعد دمج PR #86 أو تسوية تغييره.  
**النطاق:** pagination boundary tests، منع فقد/تكرار العناصر، stale request/search/page response، cancellation، empty/error/unauthorized/large-directory states، RTL labels.  
**الحدود:** لا تعِد تنفيذ إصلاحات PR #86؛ افحص main أولاً. لا تغيّر OpenList API contract دون دليل.  
**القبول:** اختبارات JVM/Robolectric مناسبة + lint + unit tests + assembleDebug + CI أخضر. سجل live server QA كـ DEFERRED لـ17.

### AI-018 — Prompt 6: Scan & Backup reliability coverage
**الهدف:** سد فجوات الاختبارات الآلية لمسارات Scan & Backup الحالية.  
**النطاق:** scan cancellation/checkpoint/resume حيث مدعوم، partial read failures، storage permission denial، backup interrupted write، insufficient storage، truthful progress/result state.  
**الحدود:** لا تنفذ SAF أو OpenList الحقيقي على emulator؛ لا تضع credentials في backup أو logs.  
**القبول:** اختبارات deterministic مع fakes، تحقق عدم فساد النسخة السابقة، CI أخضر؛ SAF الفعلي مؤجل لـ17.

### AI-019 — Prompt 8: Backup & Restore integrity and migration
**الهدف:** تدقيق سلامة تنسيق النسخ والاستعادة والتوافق بين الإصدارات.  
**النطاق:** format version validation، checksum، malformed/truncated archives، unsupported future version، rollback عند فشل الاستعادة، preservation للمفضلة والقواعد والفهرس والصور/metadata إذا كانت ضمن النسخة الحالية.  
**الحدود:** لا تضمّن passwords/access tokens/API keys/signing secrets؛ لا تغيّر schema دون migration واختبار ترحيل.  
**القبول:** اختبارات استعادة/rollback/compatibility آلية وCI أخضر؛ اختبار الترقية على تثبيت حقيقي مؤجل لـ17.

### AI-020 — Prompt 9: Movies & Series scanner and library correctness
**الهدف:** مراجعة واستكمال أساس المكتبة بعد تسوية PR #94.  
**النطاق:** إصلاح أي compile/test defect، تصنيف movie/series/season/episode/unclassified من أسماء ومسارات فعلية، تجميع المواسم والحلقات، عدم اختراع عناوين/سنوات/ملصقات، وحفظ OpenList كمرجع المسار والملف.  
**الحدود:** TMDB وsource discovery والمكتبة الموحدة الموسعة موثقة كميزات مستقبلية ولا تدخل هنا؛ لا fake production metadata.  
**القبول:** اختبارات عربية/تركية/إنجليزية، ambiguous/unclassified، multiple seasons، playback target resolution، CI أخضر.

### AI-021 — Prompt 10: Analytics accuracy and lifecycle
**الهدف:** إغلاق فجوات الدقة والأداء في التحليلات بعد تسوية PR #93.  
**النطاق:** حسابات من بيانات فعلية فقط، empty/partial/stale states، filters والperiod snapshot، stale response rejection، عدم تنفيذ aggregation على Main Thread، دورة حياة الشاشة.  
**الحدود:** لا تنشئ أرقاماً تاريخية أو capacity غير موجودة في مصدر موثوق.  
**القبول:** اختبارات request generation/filtering وsnapshot accuracy وthreading policy، CI أخضر.

### AI-022 — Prompt 11: Account comparison isolation and unknown states
**الهدف:** تدقيق المقارنة والعزل بين الحسابات.  
**النطاق:** حسابان/أكثر، فهرس ناقص أو قديم، unknown connectivity/authentication، exclusion filters، عمليات قديمة ذات owner مجهول، منع تسرب بيانات أو خلط paths/results.  
**الحدود:** لا تحول unknown إلى offline أو authenticated دون دليل؛ لا تنفذ اتصالاً حياً تلقائياً.  
**القبول:** اختبارات عزل متعددة الحسابات وحالات N/A وpartial index وoperation ownership، CI أخضر.

### AI-023 — Prompt 14: Favorites & Recent UI behavior
**الهدف:** إكمال النواقص التي رصدتها مراجعة PR #91.  
**النطاق:** UI-level tests للبحث والفرز، empty states، remove/clear، الملف المنقول أو المحذوف، فتح عنصر ذي path غير متاح، رسائل واضحة دون تخمين مسار جديد.  
**الحدود:** لا تمسح ملفات OpenList عند مسح سجل Recent؛ إزالة السجل ليست حذفاً للمصدر.  
**القبول:** اختبارات UI مناسبة دون instrumentation مؤجل، account-scoping، CI أخضر.

### AI-024 — Prompt 15: Help Center content and RTL completion
**الهدف:** إكمال مركز التعليمات بعد حل ملاحظات PR #92.  
**النطاق:** تصحيح RTL الحقيقي لحقل البحث/العناصر، العربية والإنجليزية، topic navigation، search results/empty result، back navigation، الروابط الداخلية، دقة التعليمات مقابل الوظائف الموجودة.  
**الحدود:** لا تضع خطوات لميزة غير منفذة أو API غير مثبت؛ لا تضعف/تحذف اختبار RTL لإجباره على النجاح.  
**القبول:** اختبارات الاتجاه والبحث والتنقل والمحتوى، CI أخضر على أحدث head.

### AI-025 — Prompt 16: Settings requirements completion
**الهدف:** استكمال إعدادات التطبيق وفق المواصفات بعد تسوية PR #80.  
**النطاق:** جرد الإعدادات الموجودة مقابل المواصفات؛ تحديد النواقص الفعلية مثل System Default theme، cache/download/background/privacy preferences إن كانت لازمة وغير موجودة؛ persistence، reset/defaults، validation، language/theme recreation.  
**الحدود:** لا تضف toggle شكلياً؛ لا تضف إعداداً غير مدعوم بسلوك حقيقي؛ لا تمسح cache أو بيانات المستخدم دون تأكيد.  
**القبول:** اختبارات persistence/default/migration/RTL/English، CI أخضر.

### AI-026 — Prompt 0: Architecture and quality debt closure
**الهدف:** إغلاق الدين الهندسي المتبقي من Prompt 0 دون إعادة كتابة شاملة.  
**النطاق:** تحديد فرص استخراج مستقلة من MainActivity، قياس lint الحالي، إصلاح التحذيرات ذات الأثر العالي فقط، توثيق الحدود المعمارية، إضافة اختبارات للطبقات المستخرجة.  
**الحدود:** لا refactor واسع، لا تغيير UI stack، لا تغيير applicationId/namespace/signing/OpenList contract، ولا لمس ملفات عليها PR نشط دون تنسيق.  
**القبول:** diff صغير ومبرر، tests/lint/assembleDebug/CI أخضر، تقرير قبل/بعد وأثر المخاطر.

## بعد AI-026

يرفع علي تقرير إغلاق جامعاً يوضح حالة كل Prompt من 0–16 مع روابط PRs وCI، ويحدد البنود التي لا يمكن إلا اختبارها على الجهاز أو OpenList/SAF الحي. بعدها تبدأ مرحلة Prompt 17: QA شامل على جهاز حقيقي وخادم اختبار، فحص التوقيع والتحديث والبيانات، Debug/Release APK، artifacts، وتقرير إصدار نهائي. لا تسجل أي اختبار مؤجل PASS قبل تنفيذه.



## تصحيح الطابور بعد دمج AI-017 ومراجعة AI-018 — 2026-12-09

- **AI-017:** الشريحة الاختبارية انتقلت إلى PR #125 ودُمجت في main عند `6860614ff9e7e2fda201aa5d4310609c935e4375`. PR #120 أصبح تاريخياً/مستبدلاً؛ احتفظ بفرعه وسجله.
- **AI-018 / Prompt 6:** المهمة الحالية على PR #124، وليست PR #121. HEAD `5a3176f891d877d41b329ded2714f867024cbff9`، وCI [48278297997](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48278297997) SUCCESS على exact HEAD. الكود اجتاز مراجعة سالم لهذه الجولة؛ المتبقي تحديث تقرير AI-018 بالـ SHA/CI/artifact ثم CI على exact report-bearing HEAD.
- **AI-019 / Prompt 8:** PR #127 موجود لكنه متوقف مؤقتاً وفق قرار سالم حتى إغلاق AI-018. CI [48275336202](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48275336202) SUCCESS على HEAD التقرير الحالي، لكن توجد ملاحظات مفتوحة على restore insert paths واختبارات fault injection وrollback settings/baseline.
- بعد إغلاق AI-018، يعاد تفعيل AI-019 لمعالجة الملاحظات ثم CI ومراجعة مستقلة. لا يبدأ AI-020 قبل قرار سالم بإغلاق AI-019.
- QA الهاتف الحقيقي وSAF provider الحي وOpenList live تبقى ضمن Prompt 17 ولا تُسجل PASS من CI.



## أولوية قرار سالم على التنفيذ التلقائي — 2026-12-09

**استثناء تشغيلي نافذ:** رغم أن الطابور ينص عموماً على الانتقال التلقائي بين المهام، فإن AI-019 / PR #127 متوقف حالياً بقرار سالم المسجل في PR #127 وIssue #77. لا يبدأ علي commits أو تعديلات إضافية على AI-019، ولا ينتقل إلى AI-020، حتى يصدر سالم إعادة تفعيل صريحة بعد قبول AI-018. هذا الاستثناء المحدد يعلو على قاعدة الاستمرار التلقائي العامة. لا يحذف PR #127 أو فرعه أو تقريره؛ تحفظ التغييرات للمراجعة.



## حالة الطابور بعد تحديث main — 2026-12-09

- main = `7912ac24c87f084a723353a4fd11c0f4c5e85a50`.
- AI-018/#124: لا يزال ينتظر تحديث تقرير علي بنتيجة CI [48278297997](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48278297997) وartifact ثم CI على exact report-bearing HEAD.
- AI-019/#127: PAUSED بقرار سالم. بعد إعادة التفعيل يجب معالجة findings المسجلة في PR #127 وIssue #77، ثم CI ومراجعة exact HEAD.
- لا يبدأ AI-020 حتى إغلاق AI-019 بقرار سالم. هذا الاستثناء المحدد يعلو على الانتقال التلقائي العام.

## Reactivation of AI-019 after AI-018 merge — 2026-12-09

- The prior AI-019 pause is superseded by Salem's explicit reactivation in [Issue #77 comment 7550781849](https://github.com/vbv83557-arch/SAMASSVOD/issues/77#issuecomment-7550781849).
- AI-018 / PR #124 is ACCEPTED and merged at `69452b7cb7910d7f64a606de5212f37616b71c10`; main CI [48300036401](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48300036401) SUCCESS.
- AI-019 / PR #127 is now ACTIVE / CHANGES_REQUIRED. Ali must merge latest main into `ai/ali/prompt-8-backup-restore-integrity` without rebase/force-push, then close the documented Prompt 8 findings. Preserve AI-018 AtomicBackupFileWriter and use it for baseline rollback.
- AI-019 requires account metadata/token preservation, automation rule IDs/results integrity, recent_files label/kind, checked restore insert results, appVersion/compatibility, encrypted backup/wrong-password/tamper coverage, and rollback after settings apply.
- AI-020 must not start until AI-019 is accepted and merged by Salem.


---

## الحالة التشغيلية المعتمدة — 2026-12-09، بعد دمج AI-019

- **main:** `6dfe80a596744859dbf2abd08cd03e43a439f9fd`، وهو merge commit لـ AI-019 / PR #127. CI main [#48350627529](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48350627529) SUCCESS: Android Lint وUnit/Robolectric وDebug APK وSigned Release APK ورفع artifacts.
- **AI-019 / PR #127:** ACCEPTED ومُدمج؛ merge commit أعلاه. آخر branch HEAD قبل الدمج `5f3dbfca04080ec4096c624cd0c9d80a18d872bd`. لا توجد مهام AI-019 مفتوحة.
- **AI-027 / PR #91:** تكليف علي الجديد لإكمال/تثبيت شريحة Favorites & Recent database tests (test-only). Issue [#138](https://github.com/vbv83557-arch/SAMASSVOD/issues/138)، PR [#91](https://github.com/vbv83557-arch/SAMASSVOD/pull/91)، HEAD عند التكليف `42467d57fe753930f2befe20f7429b0947cb92c4)، CI [#48358664030](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48358664030) SUCCESS على exact HEAD.
- **AI-028 / PR #99:** تكليف علي الجديد لإكمال/تثبيت Dashboard + More navigation UI tests (test-only). Issue [#139](https://github.com/vbv83557-arch/SAMASSVOD/issues/139)، PR [#99](https://github.com/vbv83557-arch/SAMASSVOD/pull/99)، HEAD عند التكليف `60868200c635d63dbeaa20b67e285265f392effb)، CI [#48358673191](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48358673191) SUCCESS على exact HEAD.
- **KH-003 / PR #136:** Draft/Open وCHANGES_REQUIRED. HEAD `ca0ca859e341390a711b3a2c8011b43fe1ef7219`، CI [#48356381826](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48356381826) SUCCESS على exact HEAD (Lint، 350 Unit/Robolectric tests، Debug APK/artifact). لم يُقبل بعد: يلزم assertions فعلية لنتائج query/filter وsubmit callback، استعادة 14dp bottom spacing، وتحديث تقرير KH-003 وPR body المتقادمَين. سالم وحده يقرر القبول والدمج.
- **KH-004** يجوز البدء به قبل قبول/دمج KH-003 إذا كان مستقلاً ولا يعتمد على كوده ولا يتداخل معه؛ إذا ظهرت dependency فعلية، يوثقها خالد ويواصل الأجزاء المستقلة فقط. بعده ترتيب خالد: KH-004 → KH-005 → KH-008 → KH-009 → KH-006 → KH-007 → KH-010 → KH-011 → KH-012.
- **PR #135** توثيق onboarding ما زال Draft/Open؛ compare مع main: 64 commits ahead / 44 behind، وملفاته توثيقية فقط. لا يُدمج كما هو؛ تتم تسوية محتواه الفريد مع هذا التحديث.
- **Prompt 17:** لم يبدأ. الهاتف الحقيقي وSAF provider الحي وOpenList live واختبار الترقية/الاستعادة على جهاز حقيقي تظل NOT_RUN/DEFERRED.

### توزيع الملكية الحالي

- **علي:** AI-027 ثم AI-028؛ لا يدمج ولا يعتمد عمله. الطابور القديم AI-020..AI-026 لا يبدأ تلقائياً الآن لأن نطاق Prompt 9–16 موزع على خالد في KH-005 وKH-008 وKH-009 وKH-006 وKH-007 وKH-010 وKH-011 وKH-012؛ يمنع التداخل حتى يصدر تكليف منفصل جديد.
- **سالم:** المراجعة المستقلة والقبول/الرفض والدمج، مراجعة KH-003، مراجعة PR #91 و#99، تحديث السجل والتنسيق، وحماية عدم تداخل النطاقات. لا يعدّل فروع أو ملفات تنفيذ علي/خالد.
- **خالد:** يصلح KH-003 ويسلمه، ويبدأ أي مهمة تالية مستقلة ومصرح بها دون انتظار قبول/دمج السابق؛ dependencies الفعلية وحدها تحجب النطاق المعتمد عليها. يتبع طابور KH-004..KH-012 ولا يدمج أو يقبل عمله بنفسه.


---

## تفويض الاستمرار التلقائي وتحديث التوثيق — 2026-12-09 (ملحق حاكم)

### قاعدة الاستمرار لعلي وخالد
- لا يحتاج المنفذ إلى أمر جديد من سالم أو المستخدم للانتقال بعد تسليم المهمة: يصلح ملاحظات المراجعة ضمن نطاقه، يعيد الاختبارات وCI على exact HEAD، يحدث تقريره وPR، ثم يبدأ المهمة التالية المصرح بها في طابوره.
- يظل كل PR منفصلاً ومفتوحاً للمراجعة؛ **ممنوع على علي وخالد الدمج أو اعتماد عملهما أو إغلاق PR باعتباره مقبولاً**. سالم وحده يراجع ويقبل/يرفض ويدمج.
- لا يتوقف المنفذ لمجرد انتظار مراجعة سالم إذا كانت المهمة التالية مستقلة ولا تتعارض مع ملفات/واجهات المهمة المفتوحة. يمكنه التحضير أو التنفيذ على فرع منفصل، مع عدم إدخال اعتماد على كود غير مدمج.
- إذا كانت المهمة التالية تعتمد فعلياً على كود المهمة السابقة، أو يوجد تعارض ملكية/ملفات، أو خطر على البيانات/الثوابت، يسجل BLOCKED مع السبب الدقيق ويواصل أي عمل مستقل مصرح به؛ لا يخترع نطاقاً جديداً ولا يتجاوز بوابة الاعتماد الفني.
- بعد كل ملاحظة من سالم: المنفذ نفسه يصلحها ويعيد CI والتقرير؛ لا ينتظر سالم ليصلحها نيابة عنه.

### ترتيب خالد
- المهمة النشطة: KH-003 / PR #136. أصلح البنود المفتوحة في أحدث مراجعة: assertions حقيقية لنتائج query/filter وsubmit callback، هامش البطاقة السفلي 14dp، تحديث تقرير KH-003 ووصف PR إلى HEAD الحالي. CI الناجح وحده لا يعني قبول المهمة.
- بعد تسليم KH-003، ابدأ KH-004 ثم KH-005 ثم KH-008 ثم KH-009 ثم KH-006 ثم KH-007 ثم KH-010 ثم KH-011 ثم KH-012 دون انتظار أمر جديد. لا تدمج أياً منها. احتفظ بفروع وPR منفصلة، واذكر الاعتماديات التقنية التي تمنع التنفيذ فقط.

### ترتيب علي
- نفذ AI-027 ثم AI-028، أصلح ملاحظات المراجعة، وحدّث تقريري AI-009 وAI-011 وPR bodies، ثم سلّم كل PR للمراجعة دون دمج.
- بعد AI-028، افحص الطابور والملكية الحالية قبل اختيار التالية. AI-020..AI-026 القديمة تتداخل مع نطاقات خالد KH-003..KH-012، ولذلك لا تنفذها بالتوازي أو تحت نفس الملفات. انتقل تلقائياً فقط إلى مهمة مستقلة سبق اعتماد نطاقها؛ إذا لم توجد، أنشئ تقرير اقتراحات/فجوات غير منفذ وارفعه لسالم دون بدء كود غير مكلف.

### سجل المشاكل والتوثيق — إلزامي بعد كل دمج
- بعد **كل** PR يدمجه سالم، يجب على المنفذ صاحب PR وسالم تحديث: `docs/ISSUE_REGISTER_PROMPTS_0_TO_17_AR.md`، `PROJECT_EXECUTION_STATUS.md`، `docs/PROJECT_ROADMAP_AR.md`، تقرير المساعد تحت `docs/ai-reports/<owner>/`، و`CHANGELOG.md` إذا كان الدمج يغير سلوك/ميزة/اختباراً معتمداً؛ وكذلك `README.md` و`docs/README.md` و`docs/STATUS_HANDOFF_2026-12-09_AR.md` و`docs/FULL_PROMPT_COMPLIANCE_AUDIT_AR.md` عندما يتغير الوضع العام أو حكم المطابقة.
- لا تسجل PR مفتوحاً على أنه ميزة مدمجة، ولا تغلق finding بمجرد تعديل الكود أو التوثيق. يلزم commit الدمج + CI main بعد الدمج + دليل الاختبار المناسب. سجّل SHA الدقيق، PR، CI، artifacts، نتائج الاختبارات، والقيود/NOT TESTED.
- يجب تحديث سجل المشاكل بعد كل دمج في نفس دورة التسليم، مع إبقاء التاريخ القديم وإضافة ملحق مؤرخ؛ لا تمحُ أو تعِد كتابة السجل التاريخي.
- قبل أي تسليم، افحص فهرس docs وجميع الملفات المرجعية ذات الصلة بحثاً عن SHA/PR/CI/حالة قديمة، وأضف ملحق تصحيح يوضح أي لقطة تاريخية أصبحت superseded.

### حدود القدرة التشغيلية
هذا التفويض قاعدة دائمة للمساعدين عند استلامهم/تشغيلهم للتكليف؛ لا يعني أن GitHub أو جلسة ChatGPT ستشغل جلسة وكيل في الخلفية تلقائياً إذا لم تكن آلية التشغيل الخارجية نشطة.

### الحالة المرجعية الحالية
- main: `6dfe80a596744859dbf2abd08cd03e43a439f9fd`; AI-019 / PR #127 merged؛ main CI #48350627529 SUCCESS.
- AI-027 / Issue #138 / PR #91: open draft؛ HEAD `42467d57fe753930f2befe20f7429b0947cb92c4`; CI #48358664030 SUCCESS على exact HEAD.
- AI-028 / Issue #139 / PR #99: open draft؛ HEAD `60868200c635d63dbeaa20b67e285265f392effb`; CI #48358673191 SUCCESS على exact HEAD.
- KH-003 / PR #136: open draft؛ HEAD `ca0ca859e341390a711b3a2c8011b43fe1ef7219`; CI #48356381826 SUCCESS على exact HEAD؛ الحالة CHANGES_REQUIRED حتى إصلاح الملاحظات أعلاه.
- Docs PR #140: open draft؛ HEAD `bfe68a3b888594ff74b846d57f9d1f675715fd71`; CI #48362723913 كان قيد التنفيذ عند آخر تحقق، فلا يُدمج قبل SUCCESS ومراجعة سالم.
