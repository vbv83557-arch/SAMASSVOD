# SAH-003 — مراجعة دفعة SAMASSVOD الحالية

- **المالك/المراجع:** Salem
- **التاريخ:** 2026-12-13
- **الحالة:** SUBMITTED / UNDER_PRIMARY_REVIEW
- **Base:** `bcfbe7d64b9d48583dc9bccc3fd0f42d23463959` (`main`)
- **الفرع:** `ai/salem/SAH-003-current-batch-review`
- **Issue التنسيق:** #77
- **النطاق:** مراجعة دمجات الدفعة السابقة وPRs المفتوحة ذات الصلة. هذا التقرير توثيقي فقط؛ لا يحتوي تغييرات إنتاجية ولا يدمج أي PR.

## 1. الحالة المرجعية

[VERIFIED] `main` عند `bcfbe7d64b9d48583dc9bccc3fd0f42d23463959`.

- Main Android CI: [#49145079815](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49145079815) — SUCCESS على exact main SHA.
- لا توجد في هذه المراجعة اختبارات محلية أو جهازية نفذها سالم.
- لا تُنقل نتائج CI بين رؤوس مختلفة؛ كل نتيجة أدناه مرتبطة بالـSHA المحدد فقط.

## 2. قرارات الدمجات السابقة

بعد مراجعة الفروقات والتقارير وأدلة exact-head CI، القرار بأثر رجعي هو ACCEPTED وعدم التراجع عن الدمجات التالية:

| PR | المهمة | Head قبل الدمج | Exact-head CI | نطاق الدمج |
|---|---|---|---|---|
| #172 | KH-014 File Manager | `ac6d3ee69e9cc914490059eff46562932dc8f42f` | Android PR #49123362072، Push #49123356816، Dynamic/CodeQL #49123356801 — SUCCESS | 7 ملفات: MainActivity، OpenListRepository، RemotePageLoadGate، 3 اختبارات، تقرير خالد |
| #182 | SD-006 audit | `36b6a1856724063bc8659c48b3e92c753013b6c9` | Android #49098062706، CodeQL #49098057544 — SUCCESS | تقرير سعود فقط |
| #183 | SD-007 audit | `38620302c670c921579e6352517ecee8a3cf6d2a` | Android #49098062233، CodeQL #49098057739 — SUCCESS | تقرير سعود فقط |
| #184 | SD-008 audit | `55840fe3bfcf52f31fcf95ae396a61d3e02421fd` | Android #49098062248، CodeQL #49098057927 — SUCCESS | تقرير سعود فقط |

### أساس قرار #172

- يعرض refresh الفاشل القائمة السابقة بدلاً من محوها.
- يسمح باستعمال stale cache المطابق للحساب والمسار والصفحة، مع تمييزه بوضوح.
- لا يقبل stale cache كدليل حي على نجاح تحقق الحذف.
- يوقف pagination عند صفحة فارغة/مكررة لا تضيف عناصر جديدة، ويعيد فتحها عند طلب جديد.
- أضيفت اختبارات regression لعزل الحساب، stale fallback، cancellation، وحالة pagination.
- لم يظهر في diff الذي راجعته تغيير في schema أو migrations أو applicationId أو namespace أو OpenList auth contract.

### أساس قرار #182–#184

هذه PRs تقارير READ-ONLY فقط ولا تغيّر الإنتاج. تقاريرها توثق فجوات حقيقية على main وقت التدقيق، مع إبقاء PRs التنفيذ التاريخية #179/#180/#181 محفوظة وغير مرشحة للدمج. لا يعني قبول تقارير التدقيق قبول تنفيذات #179/#180/#181.

التغطية النهائية للدمجات الأربعة مثبتة أيضاً بواسطة Main CI #49145079815 على `bcfbe7d6`. لا أدّعي نجاح Android CI الوسيط الذي أُلغي على بعض commits الدمج السابقة.

## 3. Ali / Khaled — PRs المفتوحة

### #176 — KH-015 Duplicate Detection

- Branch: `ai/khaled/prompt-3-duplicate-detection`
- Base: `bcfbe7d64b9d48583dc9bccc3fd0f42d23463959`
- Exact HEAD: `7d48f4cff5ec23e379479a0a65acbf30a488f116`
- Diff: 5 ملفات؛ إضافة محرك discovery-only، تعديل DuplicateManager، اختبارات المحرك ومدير التكرار، وتقرير خالد.
- Exact-head Android PR #49145413418، Push #49145407587، Dynamic/CodeQL #49145407183 — SUCCESS.
- تمت مراجعة canonical hash grouping ودرجات المطابقة، وهوية الحساب+المسار، واختبارات cross-account.
- لا blocker وظيفي إضافي ظهر في الكود الذي راجعته. يلزم إبقاء التقرير/الوصف متطابقين مع exact current HEAD، ثم قرار Salem النهائي.
- لا اختبار جهاز أو OpenList حي؛ NOT_RUN حتى Prompt 17.

### #177 — KH-016 Operations Lifecycle

- Branch: `ai/khaled/prompt-4-operations-lifecycle`
- Base: `bcfbe7d64b9d48583dc9bccc3fd0f42d23463959`
- Exact HEAD: `5e79254712d32d329d85513975c9f5f6e214fe6a`
- Diff: OperationQueue، OperationQueueTest، تقرير خالد.
- Exact-head Android PR #49145420835، Push #49145415674، Dynamic/CodeQL #49145415561 — SUCCESS.
- تمت مراجعة active-key dedup، terminal cleanup، cancel أثناء الانتظار، retry association، وحالات التزامن الحتمية.
- لا blocker وظيفي إضافي ظهر في diff الحالي. يلزم توحيد آخر exact-head metadata في التقرير/الوصف قبل القرار النهائي.
- لا اختبار جهاز أو OpenList/SAF حي؛ NOT_RUN حتى Prompt 17.

### #171 — AI-032 More Hub UI Presentation

- Branch: `ai/ali/prompt-5-more-hub-ui`
- Exact HEAD: `eb0aee58fb865def6e0c68a911da95e3a19eb8cb`
- Diff: 5 ملفات AI-032 فقط؛ MoreHubUiPresentation، MoreHubUiRenderer، اختبارات JVM/Robolectric، وتقرير علي.
- Exact-head Android PR #49145430263، Push #49145422927، Dynamic/CodeQL #49145423239 — SUCCESS.
- طبقة presentation والتوطين وحالات available/unavailable واختباراتها تبدو سليمة ضمن scope المصرح.
- **تكامل الإنتاج غير محسوم:** لا يوجد استدعاء من التطبيق لهذه الطبقة؛ PR #178 يضيف renderer إنتاجياً منفصلاً لا يستخدم AI-032.
- تقرير AI-032 آخر ملحق فيه يثبت SHA سابقاً `f875089...`، بينما PR body يثبت `eb0aee58...`. أُرسل طلب reconciliation append-only في PR comment #7677891063.
- لا قبول نهائي للميزة قبل حسم التكامل مع #178.

### #178 — KH-017 More Hub Production Routes

- Branch: `ai/khaled/prompt-5-more-hub`
- Exact HEAD: `cc20a5fa08820ff9e127ecb5320442357080c58f`
- Diff: MainActivity host wiring، MoreHubProductionRenderer، MoreHubProductionRoutes، اختباران، وتقرير خالد.
- Exact-head Android PR #49145435727، Push #49145431232، Dynamic/CodeQL #49145431051 — SUCCESS.
- **CHANGES_REQUIRED:** MainActivity يضيف hub أسفل SideDrawer الحالية. لكن SideDrawerNavigation تعرض مسبقاً الأقسام نفسها تقريباً التي يعيدها MoreHubProductionRoutes: File Manager, Operations, Duplicates, Scan, Offline Index, Movies, Series, Analytics, Sources, Favorites, Recent, Logs, Help, Settings. بذلك تظهر الوجهات مرتين داخل القائمة نفسها، بينما Prompt 5 يطلب مركزاً منظماً للوظائف الإضافية غير الموجودة في التنقل الرئيسي.
- الـrenderer الجديد لا يستخدم عقد AI-032، ما يترك renderer presentation ثانياً غير مستهلك.
- أُرسلت الملاحظات التفصيلية في PR comment #7677890371. لا merge حتى يعالج المالك التكرار ويثبت التكامل والوجهات الحقيقية باختبارات.

## 4. Buffy — PRs التنفيذ المرتبطة بتدقيق سعود

### #199 — SD-007 Atomic Backup / Scheduled Run

- Exact HEAD: `42ae7d2dd824109b609e5b59463e8f09483dc8cb`
- الملفات: AtomicBackupFileWriter، ScheduledBackupService، اختبارات الكاتب والخدمة، تقرير Buffy.
- Android PR #49146922412، Push #49146917885، Dynamic/CodeQL #49146918183 — SUCCESS على exact HEAD.
- التغييرات تتحقق من طول الملف المؤقت قبل الترقية، ومن الملف النهائي قبل كتابة history، وتضيف single-run coordinator لتفادي التكرار وضبط دلالة onStopJob/jobFinished.
- وصف PR كان يشير إلى predecessor `88c6cb86...`; طلبت تحديث الوصف/التقرير بالرأس الحالي وروابط CI/artifact في comment #7677891705.
- بعد تسوية metadata والمراجعة النهائية يصبح مرشحاً للمراجعة النهائية. لا merge لمجرد نجاح CI.

### #200 — SD-008 Pre-Restore Atomic Snapshot

- Exact HEAD: `96474246738de07ca18db962812816fb3b639532`
- الملفات: BackupManager، PreRestoreAtomicTest، تقرير Buffy.
- Push #49146933793 وDynamic/CodeQL #49146933778 — SUCCESS. Android PR #49146937457 كان IN_PROGRESS عند آخر قراءة.
- يعتمد على length verification في AtomicBackupFileWriter الذي يضيفه #199.
- **BLOCKED BY DEPENDENCY:** لا يدمج قبل #199. بعد دمج #199 ونجاح Main CI، يجب normal-sync لهذا الفرع مع main الجديد وإعادة Android CI/CodeQL على exact final HEAD.
- وصف PR ما زال يعرض predecessor `211df7a8...`; طلبت تحديثه في comment #7677892277.

### #201 — SD-006 Scanner State / Path Prune

- Exact HEAD: `792aba5264e4166df9235e0bf2f0f0447b852a38`
- الملفات: RemoteLibraryScanner، RemoteScanPathPruneTest، تقرير Buffy.
- Android PR #49146930359، Push #49146926016، Dynamic/CodeQL #49146926340 — SUCCESS على exact HEAD.
- **CHANGES_REQUIRED — cancel race:** `entryCancelCount` يُقرأ قبل reset. إذا وصل cancel بعد نشر `activeScanner` وقبل قراءة العداد، يكون العداد قد زاد بالفعل؛ يقرأ scan القيمة الجديدة ثم يصفر cancelled ويستبدل token، ولا يرى تغيراً أثناء reset. الاختبار الحالي يحقن cancel بعد snapshot داخل `afterRunStateReset` ولا يغطي النافذة السابقة للـsnapshot. كما أن RemoteScanService لا يحفظ pending cancel إذا وصل قبل تعيين activeScanner.
- المطلوب run-generation/pending-cancel contract واختبار حتمي قبل دخول scan، يثبت عدم فتح checkpoint أو نشر progress/rows. أرسلت التفصيل في comment #7677889818.

## 5. بوابة الدمج

- الدمجات السابقة #172/#182/#183/#184: ACCEPTED بأثر رجعي؛ لا revert.
- #176/#177: لا blocker وظيفي إضافي ظهر في diff، لكنهما لم يصلا إلى ACCEPTED بعد.
- #171/#178: التكامل الوظيفي لم يُحسم؛ #178 CHANGES_REQUIRED.
- #199: exact-head CI ناجح؛ تحديث metadata مطلوب قبل القرار.
- #200: dependency على #199 وAndroid PR CI على HEAD الحالي لم يكن قد اكتمل.
- #201: CHANGES_REQUIRED بسبب cancel race رغم CI الأخضر.

**لا merge جديد في هذه الدورة.** عند عودة الإصلاحات:
1. أراجع diff النهائي لكل PR على حدة.
2. أتحقق من CI/CodeQL على exact final HEAD.
3. أدمج PR واحداً فقط بعد ACCEPTED صريح.
4. أنتظر Main CI على SHA الناتج قبل الانتقال إلى PR التالي.

## 6. ما لم يُختبر

هذه المراجعة لا تتضمن تنفيذ build أو tests محلياً من سالم. أدلة النجاح المذكورة هي GitHub CI فقط.

تبقى جميع البنود التالية **NOT_RUN** حتى Prompt 17:
- جهاز Android فعلي.
- SAF provider حي.
- OpenList حي.
- playback واقعي.
- تثبيت/ترقية التطبيق.
- backup/restore واقعي والتحقق من حفظ بيانات المستخدم.
- فحص release signing وrelease artifact النهائي.

لا تُعتبر Android CI أو Robolectric بديلاً عن Prompt 17.
