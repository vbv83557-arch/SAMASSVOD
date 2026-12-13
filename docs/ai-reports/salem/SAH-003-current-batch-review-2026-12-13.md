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


## 7. تصحيح حي بعد استكمال مراجعة exact-head — 2026-12-13

هذا الملحق append-only ويصحح نقاط الحالة التي تغيرت بعد إصدار التقرير الأول. لا يحتوي تغييرات تطبيقية أو اختبارات، ولا يغير أي قرار قبول سابق.

### 7.1 إثبات CI على الرؤوس النهائية

تحققت من بيانات GitHub Actions لكل تشغيل، بما فيها `head_sha`، ولم أكتفِ بحالة التشغيل أو رابط PR:

| PR | Exact final HEAD | Android PR | Android push | Dynamic / CodeQL | النتيجة |
|---|---|---:|---:|---:|---|
| #171 | `eb0aee58fb865def6e0c68a911da95e3a19eb8cb` | #49145430263 | #49145422927 | #49145423239 | الثلاثة SUCCESS على exact SHA |
| #176 | `7d48f4cff5ec23e379479a0a65acbf30a488f116` | #49145413418 | #49145407587 | #49145407183 | الثلاثة SUCCESS على exact SHA |
| #177 | `5e79254712d32d329d85513975c9f5f6e214fe6a` | #49145420835 | #49145415674 | #49145415561 | الثلاثة SUCCESS على exact SHA |
| #178 | `cc20a5fa08820ff9e127ecb5320442357080c58f` | #49145435727 | #49145431232 | #49145431051 | الثلاثة SUCCESS على exact SHA |
| #199 | `42ae7d2dd824109b609e5b59463e8f09483dc8cb` | #49146922412 | #49146917885 | #49146918183 | الثلاثة SUCCESS على exact SHA |
| #200 | `96474246738de07ca18db962812816fb3b639532` | #49146937457 | #49146933793 | #49146933778 | الثلاثة SUCCESS على exact SHA |
| #201 | `792aba5264e4166df9235e0bf2f0f0447b852a38` | #49146930359 | #49146926016 | #49146926340 | الثلاثة SUCCESS على exact SHA |

ملاحظة: Signed Release APK في PR/push workflows بقي SKIPPED وفق سياسة المشروع؛ لا أدعي Release PASS لأي من هذه PRs.

### 7.2 تحديث القرارات بعد مراجعة المصدر

- **#176 / KH-015:** مراجعة diff لا تظهر blocker وظيفياً إضافياً؛ هوية account+path والاختبارات موجودة. يبقى التقرير ووصف PR بحاجة إلى ملحق يطابق exact final HEAD أعلاه قبل القرار النهائي. أرسلت الطلب في PR comment #7678107067.
- **#177 / KH-016:** مراجعة diff لا تظهر blocker وظيفياً إضافياً؛ نتيجة retry المتزامنة واختبار العامل السريع موجودان. يبقى reconciliation التقرير والوصف مطلوباً. أرسلت الطلب في #7678107474.
- **#171 / AI-032:** طبقة العرض مستقلة وسليمة مبدئياً، لكن تقرير علي لا يزال يثبت الرأس السابق `f875089...`، ولا يوجد host production caller. طلبت reconciliation على exact final HEAD أعلاه في #7678106566. التكامل مع #178 لم يُحسم.
- **#178 / KH-017 — CHANGES_REQUIRED:** نص Prompt 5 يطلب مركزاً للوظائف الإضافية غير الظاهرة في التنقل الرئيسي. التنفيذ الحالي يضيف hub أسفل SideDrawer ويعيد نشر معظم الأقسام الموجودة أصلاً في `SideDrawerNavigation.groups()` (File Manager, Sources, Favorites, Recent, Operations, Duplicates, Series, Movies, Analytics, Scan, Offline Index, Logs, Settings, Help). هذا تكرار فعلي للوجهات وليس More hub للوظائف الإضافية. كما أن renderer الإنتاجي لا يستهلك عقد AI-032. طلب الإصلاح والاختبار في PR comment #7678105604.
- **#199 / SD-007:** لا blocker وظيفياً إضافياً ظهر في مراجعة diff الحالي. CI الثلاثي ناجح على exact HEAD أعلاه. وصف PR والتقرير ما زالا يحملان معلومات predecessor/حالة قديمة؛ طلبت reconciliation في #7678107896.
- **#200 / SD-008 — BLOCKED BY #199:** جميع تشغيلات Android PR/push وDynamic الآن SUCCESS على exact HEAD أعلاه، خلافاً لحالة IN_PROGRESS القديمة في القسم السابق. لكن التبعية لم تتغير: فحص طول الملف في `AtomicBackupFileWriter` مصدره #199. لا merge قبل #199 وMain CI على SHA الدمج، ثم normal sync لـ#200 وإعادة CI/CodeQL على exact final HEAD. سجلت ذلك في #7678108435.
- **#201 / SD-006 — CHANGES_REQUIRED:** مراجعة كود المصدر تثبت أن `RemoteScanService` ينشر `activeScanner` قبل `scan()`، بينما `scan()` يأخذ `entryCancelCount` قبل reset. إذا وصل ACTION_CANCEL بعد النشر وقبل snapshot، تُقرأ الزيادة قبل reset ثم تُمحى حالة الإلغاء بلا تغير لاحق في العداد. الاختبار الحالي يحقن cancel بعد snapshot فقط ولا يغطي هذه النافذة. أضفت ملاحظة تفصيلية في #7678106083؛ CI الأخضر لا يغلق finding التزامن.

### 7.3 حالة تقرير هذه المراجعة والوثائق المرجعية

- PR #202 / هذا التقرير: exact report-bearing HEAD قبل هذا الملحق `7a336aa4ef9290add70a4fbc2b652431f3400176`. Android PR #49147720244 وPush #49147704212 وDynamic #49147717351 SUCCESS، وقد تحققت أن الثلاثة تشير إلى هذا SHA حرفياً.
- أحدث Status Handoff الموجود على `main` لا يزال `docs/STATUS_HANDOFF_2026-12-10_AR.md`. ملف `docs/STATUS_HANDOFF_2026-12-13_AR.md` موجود في فرع PR #197 المفتوح، وليس على main. لذلك لا أصف وثائق main بأنها محدثة حتى يتم قبول وتسوية تحديث التوثيق على رأس main حديث.
- PR #187: ACCEPTED سابقاً ضمن نطاق .gitignore الوقائي فقط، NOT MERGED.
- PR #188 / Prompt 18: NOT READY حسب checkpoint السابق؛ لا يثبت CI المتعذر قبل runner allocation نجاح بناء أو اختبار، وتبقى مخاطر الجاهزية العامة مفتوحة.
- PR #198: ACCEPTED كتقرير إداري فقط، لا كقبول لأي PR تنفيذي. PR #197 تحديث توثيقي أقدم يحتاج مراجعة/تسوية مع الحالة الحالية قبل الدمج.
- PRs #179/#180/#181 تبقى تاريخية وغير مرشحة للدمج؛ لا حذف للفروع أو التقارير.

### 7.4 القرار والحدود

لا يوجد PR تنفيذي جديد مقبول للدمج في هذه المراجعة. أعيدت الملاحظات إلى أصحاب النطاقات عبر PR comments، دون تعديل فروع أو تقارير علي أو خالد أو Buffy. #200 يبقى تابعاً لـ#199. لا merge في هذه الدورة.

لم ينفذ سالم build أو unit tests محلياً. الأدلة المذكورة GitHub Actions فقط. تبقى اختبارات Android device وSAF provider وOpenList live وplayback وinstall/upgrade وbackup/restore الواقعية NOT_RUN حتى Prompt 17.


## 8. إعادة مراجعة تسليمات الفريق بعد إصلاحات 2026-12-13 (append-only)

### 8.1 الرؤوس النهائية وCI

تم التحقق من GitHub commit/check-runs API على SHA الكامل لكل رأس، وليس من نصوص التسليم فقط. كل صف أدناه يثبت Android PR + Android push + CodeQL على نفس exact HEAD؛ Signed Release بقي SKIPPED وفق سياسة PR.

| PR | HEAD النهائي | Android PR | Push | CodeQL | الحالة الفنية |
|---|---|---:|---:|---:|---|
| #171 AI-032 | `eb522392d3abf73ce6a4d70415d7eb85e7368ca2` | #49151928576 SUCCESS | #49151922726 SUCCESS | #151200677813 SUCCESS | report-only addendum بعد مراجعة مكوّن العرض |
| #176 KH-015 | `347ec5a98d222495ab81da9cc14f45dceb13bb11` | #49151903699 SUCCESS | #49151898631 SUCCESS | #151200635473 SUCCESS | report-only addendum بعد مراجعة محرك التكرار |
| #177 KH-016 | `0e0f635e5190d945c8469da25905e9f3c6e06b4d` | #49151917875 SUCCESS | #49151911408 SUCCESS | #151200684726 SUCCESS | report-only addendum بعد مراجعة طابور العمليات |
| #178 KH-017 | `ee38468dba6df0e0e93fe244f7a3b2adc109aaf2` | #49151841103 SUCCESS | #49151834562 SUCCESS | #151200428083 SUCCESS | تعديل وظيفي + اختبارات؛ finding جديد أدناه |
| #199 SD-007 | `a519e84d79681193f9f5b1c07d882f3ac42de025` | #49151944177 SUCCESS | #49151938739 SUCCESS | #151200808597 SUCCESS | report-only addendum؛ مقبول فنياً |
| #200 SD-008 | `2bc921e0d42b1ecb5b64824d05c20ffd9300446f` | #49151957175 SUCCESS | #49151952415 SUCCESS | #151200894747 SUCCESS | report-only addendum؛ BLOCKED BY #199 |
| #201 SD-006 | `f90c3b2e31a54ca0f299a4f04b74af5969be539f` | #49151585498 SUCCESS | #49151580143 SUCCESS | #151199578819 SUCCESS | تعديل وظيفي + اختبارات؛ تغطية service pending controls ناقصة |

PR #202 / هذا التقرير: exact HEAD السابق `cbce1f195a3107efb1bb343a9f6de58295e8ec3d` اجتاز Android PR #49149028505 وPush #49149023348 وCodeQL #151191514232، وكلها SUCCESS على SHA نفسه. Signed Release SKIPPED.

### 8.2 قرارات سالم الحالية

- **#171 / AI-032 — ACCEPTED ضمن نطاق presentation component فقط.** راجعت presentation model/renderer والاختبارات والملحق الإداري. هذا لا يعني اكتمال Prompt 5 الإنتاجي؛ التكامل بالـhost يبقى تابعاً لـ#178. القرار موثق في PR comment #7679383714.
- **#176 / KH-015 — ACCEPTED.** مراجعة هوية account+baseUrl+path وربط المالك واختبارات الحسابات المتعددة لم تكشف blocker إضافياً. القرار في #7679384157.
- **#177 / KH-016 — ACCEPTED.** مراجعة active-key dedup وretry association والتنظيف النهائي واختبار العامل السريع لم تكشف blocker إضافياً. القرار في #7679384626.
- **#199 / SD-007 — ACCEPTED.** مراجعة atomic short-write guard وpromotion وscheduled-run lifecycle لم تكشف blocker إضافياً. القرار في #7679385251. هو المرشح الأول لترتيب الدمج، لكن لم يُدمج.
- **#178 / KH-017 — CHANGES_REQUIRED.** الإصلاح الجديد أزال التكرار الظاهر لمعظم أقسام SideDrawer، لكنه نشر `Sections.CLEANUP` بينما `MainActivity.renderSection()` يوجه كلاً من `CLEANUP` و`DUPLICATES` إلى نفس `duplicates()` screen، وSideDrawer تعرض `DUPLICATES`. اختبار التقاطع يقارن enum values فقط ويفوته هذا alias الدلالي. المطلوب إزالة CLEANUP حتى توجد وجهة مستقلة أو إنشاء شاشة مختلفة، وإضافة اختبار يقارن mapping الفعلي إلى renderer. القرار في #7679385702.
- **#200 / SD-008 — BLOCKED BY #199.** تحققت أن `AtomicBackupFileWriter.kt` موجود على main لكن نسخته الحالية لا تقارن `temporary.length()` مع `bytes.size`; هذا السلوك موجود في #199 فقط. بعد دمج #199 ونجاح Main CI، يلزم normal sync لـ#200 ثم CI جديد على exact HEAD. القرار في #7679386573.
- **#201 / SD-006 — CHANGES_REQUIRED.** beginRun/pending control implementation يعالج نافذة reset، لكن اختبارات PR لا تختبر فرعي `pendingCancel` و`pendingPause` في RemoteScanService قبل نشر scanner. اختبار pause يعتمد `Thread.sleep(400)` و`isAlive` دون latch يثبت وصول العامل إلى checkpoint. المطلوب اختبار coordinator/service حتمي للـpending cancel/pause وعدم تسربها إلى run لاحق، واستخدام latch/barrier. القرار في #7679386123.

### 8.3 SAH-004 / PR #203 — CI workflow review

- PR #203 exact HEAD عند الفحص: `9e14801a58b3777e54dda9bcf972b057269bc1f8`, base `bcfbe7d64b9d48583dc9bccc3fd0f42d23463959`.
- تعديل cache لـRobolectric معقول كفكرة، لكن command الحالي يلف `gradle lintDebug testDebugUnitTest assembleDebug ...` كله بـ`|| { gradle testDebugUnitTest ...; }`. نجاح إعادة unit tests يمكن أن يخفي فشل Lint أو assembleDebug في المحاولة الأولى. يجب فصل المهام وجعل retry مقتصراً على testDebugUnitTest (ويفضل ربطه بعلامة MavenArtifactFetcher المعروفة) مع إبقاء Lint وassemble failures قاتلة.
- Android PR/push ما زالا IN_PROGRESS عند القراءة، وCodeQL check نتيجته NEUTRAL، لا SUCCESS. CHANGES_REQUIRED موثق في #7679387083. لا merge.

### 8.4 PRs الإدارية/التاريخية والبوابة

- main لم يتغير: `bcfbe7d64b9d48583dc9bccc3fd0f42d23463959`; Main Android CI #49145079815 SUCCESS. لا merge حدث في هذه الدورة.
- PR #197 handoff/status refresh ما زال مبنياً على لقطة أقدم من أحدث إصلاحات #171/#176/#177/#178/#199/#200/#201؛ لا يدمج كمرجع حالي قبل تحديثه بعد القرارات أعلاه.
- PR #198 تقرير متابعة إداري فقط؛ لا يقبل أي كود تنفيذي.
- PR #187 مقبول سابقاً ضمن .gitignore preventive scope فقط؛ لا يثبت خلو Git history من الأسرار ولا يفعّل branch protection، وما زال NOT MERGED.
- PR #188 / Prompt 18 يبقى NOT READY؛ لا تغيير لخصوصية المستودع ولا ادعاء إغلاق متطلبات الجاهزية العامة.
- PR #203 CI workflow change جديد ومشترك؛ لا يدمج قبل إصلاح masking failure وإثبات exact-head CI.
- PRs القديمة #179/#180/#181 و#160/#175/#174/#158/#153/#134/#135/#140/#83/#113/#122/#71 تبقى محفوظة للتاريخ/التسوية؛ لا حذف لفروع أو تقارير ولا دمج snapshots قديمة دون مراجعة مستقلة.

### 8.5 قرار الدمج النهائي لهذه الدورة

لا merge في هذه الدورة. #171/#176/#177/#199 مقبولة ضمن النطاق الموضح؛ #178/#201/#203 تحتاج تغييرات؛ #200 تابع لـ#199. رغم اكتمال exact-head CI للسبعة، لا يُفتح الدمج قبل إغلاق findings ومراجعة كل PR المتبقي في الدفعة. بعد ذلك يكون الترتيب المقترح: #199 ثم Main CI؛ ثم إعادة مزامنة/اختبار #200؛ ثم #176/#177؛ ثم #171؛ ثم #178 بعد إزالة alias وتوحيد تكامله؛ ثم #201 بعد اختبارات pending controls؛ و#203 كمسار CI مستقل بعد إصلاحه. كل دمج منفرد مع انتظار Main CI بعد كل واحد.

الاختبارات الواقعية لجهاز Android وSAF provider وOpenList live وplayback وinstall/upgrade وbackup/restore تبقى NOT_RUN حتى Prompt 17. لم ينفذ سالم بناءً محلياً في هذه الجولة؛ الأدلة هنا GitHub Actions فقط.


## 9. تصحيح ترقيم تشغيلات CI لتقرير SAH-003 (append-only)

تصحيح لفقرة CI الخاصة برأس التقرير السابق `69b0c05d30c5798ace3656151af48bde2309c880`: جرى التحقق من نوع الحدث عبر workflow-run API، والتعيين الصحيح هو:
- Android **pull_request**: #49157163237.
- Android **push**: #49157158242.
- Dynamic / CodeQL workflow: #49157158127.

كانت التشغيلات الثلاثة IN_PROGRESS عند القراءة؛ Signed Release SKIPPED. لا تنقل أسماء PR/push من ترتيب check-runs، ولا تعتبرها نجاحاً. هذا الملحق يصحح IDs فقط؛ لا يغيّر قرارات مراجعة PRs ولا حالة main.


## 10. استكمال حالة SAH-004 وCI لرأس التقرير (append-only)

- **PR #203 / SAH-004**: تحققت الآن من أن Android PR #49156540416 وAndroid push #49156516297 وCodeQL #151215452028 جميعها SUCCESS على exact HEAD `9e14801a58b3777e54dda9bcf972b057269bc1f8`; Signed Release SKIPPED. هذا يصحح وصف IN_PROGRESS/NEUTRAL وقت التعليق الأول. قرار CHANGES_REQUIRED لا يتغير لأن بنية shell قد تخفي فشل Lint أو assembleDebug حتى مع نجاح هذه التشغيلات.
- **PR #202 / report HEAD السابق**: على `69b0c05d30c5798ace3656151af48bde2309c880` التعيين الصحيح هو PR #49157163237، Push #49157158242، Dynamic #49157158127. جميعها كانت IN_PROGRESS عند آخر قراءة؛ CodeQL check-run neutral في لقطة check-runs.
- **PR #202 / current report HEAD**: `8e19031a109063fbb4528afe8f7cb6c2fd2e2ed7`. Android PR #49157337403 وDynamic #49157337854 ما زالا IN_PROGRESS عند الفحص، وSigned Release SKIPPED. لا يوجد ادعاء نجاح لهذه الرؤوس حتى تكتمل.


## 11. Post-merge gate and final report CI — 2026-12-13 (append-only)

- PR #199 / SD-007 was squash-merged as `668ec83928a0dcf7e522b9e0d98eae6942281d70`.
- Main CI completed successfully on that exact merge SHA: Android CI push run #49157585166 = SUCCESS; Dynamic/CodeQL run #49157583962 = SUCCESS. This opens the dependency gate for #200; it does not itself accept or merge #200.
- PR #200 remains open on exact HEAD `2bc921e0d42b1ecb5b64824d05c20ffd9300446f`, still based on the pre-merge main SHA `bcfbe7d64b9d48583dc9bccc3fd0f42d23463959` at the time of this check. Its prior PR CI #49151957175 succeeded on that older HEAD, but must not be reused as evidence for a post-sync head. Buffy was instructed in PR #200 to normal-merge current main, verify the writer's short-write length guard, update report/PR description, and rerun Android PR/Push/CodeQL on the exact resulting HEAD.
- PR #202 current report HEAD is `cd0b9f77611d6f90573a58f927a6be2c2699061c`; Android PR #49157401008, Android push #49157395999, and Dynamic/CodeQL #49157396143 all completed SUCCESS on this exact SHA. This supersedes the earlier pending/cancelled run notes for older report heads.
- The next merge remains blocked on Buffy delivering the post-sync #200 revision and Salem reviewing its complete diff and exact-head CI. Other findings remain: #178 CLEANUP/DUPLICATES semantic alias; #201 deterministic pendingCancel/pendingPause service tests; #203 shell fallback can mask Lint/assemble failures.
- No real-device Android, live SAF provider, live OpenList, playback, install/upgrade, or real restore test was performed in this cycle; these remain NOT_RUN pending Prompt 17. No local Gradle build is claimed.
