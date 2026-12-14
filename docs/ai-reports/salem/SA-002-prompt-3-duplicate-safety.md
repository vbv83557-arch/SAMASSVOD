# SA-002 — Prompt 3: Duplicate cleanup safety

## الحالة
ACCEPTED / MERGED — PR #162 merged at 254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23; exact report-bearing CI and post-merge main CI passed.

## الأساس والملكية
- Owner: Salem
- Initial base main SHA: `fb6b6756399bdef864a46080d22e61e81a2d6d9f`
- Branch: `ai/salem/prompt-3-duplicate-safety`
- Allowlist:
  - `DuplicateCleanupPolicy.kt`
  - `DuplicateCleanupEngine.kt`
  - `CloudDuplicateCleanupPolicy.kt`
  - `FileOps.kt` (تحقق وجود عنصر SAF قبل الحذف)
  - `MainActivity.kt` (عرض المسارات، التأكيد، revalidation، تقرير النتيجة)
  - `DuplicateCleanupPolicyTest.kt`
  - `DuplicateCleanupEngineTest.kt`
  - `CloudDuplicateCleanupPolicyTest.kt`
  - هذا التقرير.
- KH-015 لا يحرر هذه الملفات؛ ملكيته discovery/orchestration/grouping/cancellation تبقى منفصلة.

## Findings على main قبل التعديل
1. local duplicate cards تعرض الاسم والحجم فقط، ولا تعرض URI/locator الكامل للعنصر.
2. local duplicate delete يستخدم `safeSelection` لمنع حذف آخر نسخة عند اختيار المجموعة كاملة، لكنه لا يقصر duplicate cleanup على العناصر التي ما زالت ضمن مجموعة hash مكررة وقت التنفيذ؛ stale selection قد تستمر بعد تغير المجموعة.
3. `DuplicateCleanupEngine.remove` لا يتحقق من وجود مستند SAF قبل محاولة الحذف، ويعيد عدداً فقط؛ لا يقدم تفصيلاً للعناصر المحذوفة/الفاشلة/المتجاوزة.
4. Cloud cleanup يعرض المسارات في بطاقة المجموعة، لكن تأكيد الحذف لا يسرد المسارات المحددة كاملة. يتم فحص العناصر والنسخة المحتفظ بها مرة واحدة قبل سلسلة الحذف، لا مباشرة قبل كل حذف.
5. Cloud folder groups مبنية على تطابق الاسم فقط وتوصف بأنها review-only، لكن السياسة تسمح بإدراجها في خطة الحذف؛ هذا يتجاوز مستوى الدليل المتاح.

## خطة المعالجة
- فصل duplicate-only local cleanup عن الحذف العام في Library، مع خطة نقية تقصر الحذف على عناصر ما زالت ضمن مجموعات duplicates وتحتفظ بنسخة واحدة موثقة.
- إعادة فحص عضوية المجموعة ووجود مستند SAF قبل كل حذف؛ الإخفاق أو عدم القدرة على التحقق يؤدي إلى skip/failure لا إلى حذف متساهل.
- إرجاع نتيجة مفصلة لنجاح/فشل/تجاوز/نسخ محفوظة، وإظهار المسارات الكاملة قبل التأكيد وبعد التنفيذ.
- منع الحذف من duplicate suggestions لمجموعات المجلدات ذات تطابق الاسم فقط.
- في Cloud cleanup، إعادة التحقق من العنصر المراد حذفه والنسخة المحتفظ بها مباشرة قبل كل حذف، والتحقق من snapshot، واستخدام delete-if-present لتفسير الفشل بعد تحقق جديد.
- إضافة اختبارات سياسة regression دون تغيير اكتشاف المكررات أو عقد OpenList.

## القيود
- لا تغيير في اكتشاف المكررات أو hash/grouping؛ هذه ملكية KH-015.
- لا تعديل لقاعدة البيانات أو schema أو OpenList routes/auth.
- لا SAF provider حي أو هاتف حقيقي في هذه المهمة؛ هذه الاختبارات مؤجلة إلى Prompt 17.
- CI exact-head مطلوب بعد اكتمال التعديلات.


## التنفيذ الحالي — 2026-12-11

[VERIFIED] تم تنفيذ التغييرات التالية على الفرع المخصص:

### Local duplicate cleanup
- أضيفت `LocalDuplicateCleanupPlan` لتقسيم المحدد إلى deletable / retained / stale؛ أي URI لم يعد ضمن مجموعة Hash مكررة حالية لا يدخل خطة الحذف.
- أضيف `DuplicateCleanupEngine.removeDuplicates` منفصل عن الحذف العام في Library.
- قبل كل حذف، يعاد بناء مجموعات المكررات ويُتحقق من وجود مستند SAF عبر `FileOps.exists`. عند تعذر التحقق أو تغير المجموعة يتم التجاوز؛ لا يستمر الحذف اعتماداً على selection قديمة.
- النتيجة مفصلة إلى deleted / failed / skipped / retained، وتظهر المسارات/URIs الكاملة في شاشة النتائج.
- بطاقات المكررات المحلية تعرض URI الكامل، وحوار التأكيد يسرد العناصر المحددة والنسخ المحتفظ بها والعناصر stale.

### Cloud duplicate cleanup
- مجموعات المجلدات المبنية على تطابق الاسم فقط أصبحت review-only: لا تدخل في `olderKeys` أو deletable plan، ومربعات تحديدها معطلة.
- أضيف `matchesSnapshot` للتحقق من path/type/size/modified/hash قبل الحذف.
- حوار التأكيد يعرض المسارات الكاملة للحذف والاحتفاظ.
- أثناء تنفيذ العملية يعاد التحقق من النسخة المحتفظ بها والعنصر المراد حذفه مباشرة قبل كل حذف.
- يستخدم التنفيذ `deleteIfPresent`، وتُرفق المسارات برسائل الفشل؛ تقدم العملية يبقى محفوظاً في Operations Queue عند فشل عنصر لاحق.

### الملفات المتغيرة
- `DuplicateCleanupPolicy.kt`
- `DuplicateCleanupEngine.kt`
- `CloudDuplicateCleanupPolicy.kt`
- `FileOps.kt`
- `MainActivity.kt`
- `DuplicateCleanupPolicyTest.kt`
- `CloudDuplicateCleanupPolicyTest.kt`
- هذا التقرير.

### اختبارات regression المضافة/المحدثة
- Local policy: stale selection خارج المجموعات، نسخة واحدة متبقية، تحديد كامل، تحديد جزئي، مجموعات متعددة.
- Cloud policy: منع حذف folder name-only، عدم auto-select للمجلدات، الاحتفاظ بنسخة لكل مجموعة، timestamp parsing، ورفض snapshot متغير (path/type/size/modified/hash).
- العدد السابق: 7 اختبارات local policy و6 اختبارات cloud policy. أضيف الآن 6 اختبارات لمحرك التنظيف المحلي واختبار cloud timestamps إضافي.
- Local Gradle/Lint: NOT_RUN لعدم توفر checkout محلي وGradle wrapper في بيئة التنفيذ.
- CI exact-head: PENDING؛ لم يُنشأ PR بعد في لحظة هذا التحديث.
- SAF provider حي / هاتف فعلي / OpenList live: NOT_RUN، مؤجل إلى Prompt 17.

### مراجعة ذاتية أولية وملاحظات
- لم تتغير قاعدة البيانات أو schema أو OpenList routes/auth أو اكتشاف المكررات.
- الحذف العام من Library بقي على المسار القديم؛ التغيير الأكثر صرامة محصور في زر Duplicate cleanup المحلي.
- يجب مراجعة MainActivity diff بعناية بسبب حجم الملف، والتحقق من أن عدم القدرة على query لمستند SAF يؤدي إلى skip لا حذف.
- لا أعتبر المهمة ACCEPTED قبل CI exact final HEAD ومراجعة diff كاملة واختبارات CI.

## مراجعة سالم التكميلية — 2026-12-11

[VERIFIED] أُغلقت فجوات إضافية أثناء المراجعة المستقلة:

### Local safety
- خطة التنظيف تعرض كل النسخ غير المحددة التي ستبقى، وليس نسخة واحدة فقط.
- أصبح DuplicateCleanupEngine قابلاً للاختبار بحقن مصادر المجموعات والعناصر ودوال التحقق والحذف، مع بقاء constructor الإنتاجي موصولاً بـ ScanDatabase وFileOps.
- إعادة التحقق من مجموعة Hash ووجود SAF تتم قبل كل حذف. أي URI لا يعود ضمن مجموعة مكررات قابلة للتحقق يُسجل skipped.
- زر التحديد التلقائي لا يختار ملفات بوصفها أقدم إذا كانت أوقات التعديل مجهولة أو متساوية؛ يتطلب تواريخ موجبة قابلة للمقارنة ووجود عنصر أقدم فعلياً.
- أضيف DuplicateCleanupEngineTest.kt بخمسة اختبارات تغطي stale selection، حماية نسخة، تعذر التحقق من SAF، استمرار المعالجة بعد فشل عنصر، ورفض auto-select عند غياب دليل زمني.

### Cloud safety
- زر تحديد النسخ الأقدم لا يختار تلقائياً أي عنصر إذا كان تاريخ عنصر واحد على الأقل غير قابل للتحليل أو كانت كل التواريخ متساوية.
- فشل حذف عنصر سحابي لا يوقف محاولة بقية العناصر الآمنة؛ تجمع أسماء الحسابات والمسارات وأسباب الفشل في رسالة الخطأ النهائية، مع تحديث progress لكل عنصر.
- أضيف اختبار يثبت عدم auto-select للتواريخ المجهولة أو المتساوية.

### قائمة التحقق المحدثة
- Local policy: 7 اختبارات.
- Local engine: 6 اختبارات.
- Cloud policy: 7 اختبارات.
- إجمالي الاختبارات المخصصة لهذه الشريحة: 20 اختباراً.
- لم يُشغّل Gradle محلياً؛ التحقق التنفيذي المطلوب هو CI على exact final report-bearing HEAD.
- لا يوجد اختبار SAF provider حي أو هاتف فعلي أو OpenList حي؛ هذه غير منفذة ومؤجلة إلى Prompt 17.
- الحالة لا تزال IN_PROGRESS / UNDER_PRIMARY_REVIEW؛ لا قبول ولا دمج قبل CI ومراجعة diff النهائية.


### تحسين أداء revalidation — 2026-12-11
- بعد مراجعة self-review، خُفّضت كلفة تحقق SAF: تُفحص عضوية/وجود عناصر مجموعات التكرار مرة واحدة عند بدء التنفيذ، ثم يعاد التحقق من العنصر والنسخة المحتفظ بها فقط قبل كل حذف، بدلاً من إعادة الاستعلام عن جميع المجموعات بعد كل عنصر.
- إذا اختفت النسخة المختارة للاحتفاظ، يحاول المحرك ترقية نسخة أخرى ما زالت موجودة وإزالتها من قائمة الحذف؛ وإذا لم يجد نسخة بديلة، يتجاوز الحذف.
- لا يتغير المبدأ الأمني: لا حذف دون عنصر مرشح موجود ونسخة أخرى تم التحقق من وجودها مباشرة قبل الحذف.
- آخر commit كود قبل هذا الملحق: `ba81be1f7b36ae81cbae001c969ac803410d9a70`.
- تم عكس تعديل غير متعلق في نص Dashboard ظهر عرضاً أثناء تعديل الأسطر؛ compare الحالي محصور في الملفات الثمانية المعلنة ولا يتضمن ذلك التعديل.
- CI النهائي على report-bearing HEAD الناتج من هذا الملحق: PENDING. لا توجد نتيجة محلية أو live SAF.

### تصحيح ومراجعة إضافية للمحرك المحلي — 2026-12-11
- تم إصلاح ربط دوال التحقق والحذف في المحرك لتستخدم injected callbacks نفسها المستخدمة في الاختبارات، مع إبقاء constructor الإنتاجي موصولاً بـ ScanDatabase وFileOps.
- تحقق SAF الأولي يحدد العناصر القابلة للتحقق؛ ثم يعاد تحديث مجموعة Hash الحالية لكل مرشح، ويُتحقق من وجود المرشح ونسخة احتياطية واحدة قبل كل حذف. لا يُنفذ الحذف إذا لم تعد العضوية أو النسخة قابلة للتحقق.
- إذا اختفت النسخة المفضلة، يمكن ترقية نسخة أخرى من المجموعة الأصلية ما زالت موجودة وإزالتها من قائمة الحذف؛ وإلا يتم تجاوز المرشح.
- أضيف اختبار سادس لمحرك التنظيف يغطي تغير عضوية المجموعة بين حذف عنصرين.
- CI على الرأس الوسيط السابق أُلغي بسبب تحديث الفرع أثناء التنفيذ؛ لا تُحتسب نتيجته. يلزم CI جديد على آخر report-bearing HEAD.


## مزامنة main وتصحيح المراجعة وCI — 2026-12-11

[VERIFIED] تمت مزامنة فرع SA-002 مع main الحالي بدمج عادي، دون rebase أو cherry-pick أو force-push:
- Current main: `fb6b6756399bdef864a46080d22e61e81a2d6d9f` (بعد دمج AI-031 / PR #161).
- Sync commit: `1d75b5d73aa06b83fe3e0368dd6bead57deb1d6f`.
- Compare against current main: 32 commits ahead / 0 behind؛ main الحالي هو merge-base، وملفات SA-002 التسعة المصرح بها فقط تظهر في diff.

[VERIFIED] أثناء مراجعة سالم اكتُشف تعديل جانبي غير مقصود في بطاقة Largest Files في `MainActivity.kt` حوّل newline إلى محارف `\\n` حرفية. أُعيد السطر إلى newline حقيقي في commit `4188d981ae6934609263fd4e93464ec17a30c5d7`، ثم دخل التصحيح في فرع المزامنة أعلاه. لا يوجد تغيير مقصود في عرض Largest Files.

### CI على رأس التنفيذ بعد المزامنة
- Exact code/sync HEAD: `1d75b5d73aa06b83fe3e0368dd6bead57deb1d6f`.
- GitHub Actions run `48755104638`: SUCCESS.
- Standalone scope guard: PASS.
- Android Lint + Unit/Robolectric + Debug APK: PASS.
- Artifact `16508105220`, `samavod-debug-95ba4ef1f3e379b6f1e367e92a288cadd40a6f05`, 3,928,835 bytes.
- Signed Release APK: SKIPPED في حدث pull_request، وليس PASS.
- Gradle/Lint محلياً: NOT_RUN.
- SAF provider حي / هاتف فعلي / OpenList حي: NOT_RUN، مؤجل إلى Prompt 17.

تحديث هذا التقرير يولد report-bearing commit جديداً؛ يلزم CI جديد على exact report-bearing HEAD قبل القبول. لا merge حالياً؛ الحالة UNDER_PRIMARY_REVIEW.


## مزامنة main وإغلاق ملاحظات CI والسلامة — 2026-12-11

### مزامنة الفرع
- تمت مزامنة main `fb6b6756399bdef864a46080d22e61e81a2d6d9f` بدمج عادي عبر PR sync #164، دون rebase أو cherry-pick أو force-push.
- Merge commit على فرع SA-002: `1d75b5d73aa06b83fe3e0368dd6bead57deb1d6f`؛ compare بعد المزامنة 32 ahead / 0 behind، وdiff بقي تسعة ملفات allowlist فقط.

### إصلاح compile failure
- CI #1174 / run `48751795525` فشل لأن دالتي `previewDuplicates` و`removeDuplicates` كانتا public وتكشفان return types من نوع internal.
- تم تغيير visibility إلى `internal` للدالتين؛ لا يتغير سلوك التنظيف أو API خارج module.
- أُعيد نص Largest Files غير المرتبط إلى صيغة main الأصلية؛ لا يبقى hunk تحليلات خارج نطاق SA-002.
- CI #1180 / run `48753430022` SUCCESS على predecessor head `d70373e915c7dd7d606316aa5db63912a972775d` بعد إصلاح compile. CI #1190 / run `48755104638` SUCCESS على exact synchronized head `1d75b5d73aa06b83fe3e0368dd6bead57deb1d6f`. كلاهما لا يغطي التعديلات اللاحقة أدناه.

### مراجعة إضافية لسلامة Cloud cleanup
- وُجد أن `olderKeys()` كان يمكنه auto-select نسخ أقدم في مجموعات `normalized name + size` ذات التواريخ المعروفة، رغم أنها احتمالية وليست تطابق Hash مؤكد.
- قُيّد auto-selection ليعمل فقط مع مجموعات `confidence == hash match`؛ مجموعات الاسم والحجم لا تُحدد تلقائياً وتظل بحاجة لاختيار يدوي.
- أضيف regression test صريح يثبت أن مجموعة name+size ذات timestamps صالحة لا تُضاف إلى auto-selected keys.
- تأكيد حذف Cloud يعرض الآن confidence لكل عنصر: hash match مؤكد أو possible match (name + size only; content is not verified)، حتى لا يضيع تحذير الاحتمالية في نافذة التأكيد.
- أصبح العدد المستهدف 21 اختباراً في تلك النسخة: 7 local policy + 6 local engine + 8 cloud policy. (استُكملت لاحقاً باختبارين إضافيين كما هو موثق أدناه.)

### حالة التحقق النهائية لهذه النسخة
- Current branch: `ai/salem/prompt-3-duplicate-safety`.
- هذا التحديث ينشئ exact report-bearing HEAD جديداً؛ CI على هذا الرأس مطلوب قبل أي قبول.
- Local Gradle/Lint: NOT_RUN في بيئة هذه الجولة.
- Physical device / live SAF provider / live OpenList: NOT_RUN، مؤجل إلى Prompt 17.
- Status: UNDER_PRIMARY_REVIEW؛ لا قبول أو دمج قبل CI exact-head ومراجعة سالم النهائية.


## إصلاح استمرار Cloud batch وإضافة regression tests — 2026-12-11

[VERIFIED] أثناء المراجعة المستقلة وجدت أن preflight loop الذي يتحقق من `retained + items` دفعة واحدة كان يمكن أن يرمي استثناءً قبل بدء حلقة الحذف؛ وبذلك قد يمنع معالجة كل العناصر الآمنة إذا فشل التحقق من عنصر واحد. أزيل هذا preflight المجمّع، واستُبدل بمساعد `CloudDuplicateCleanupExecutor` مستخدم فعلياً من `MainActivity`:
- يعالج كل مرشح على حدة.
- أخطاء إعادة التحقق أو الحذف تسجل كفشل لذلك المرشح وتستمر بقية العناصر.
- `InterruptedException` يظل إشارة إلغاء؛ يعاد رميه ويوقف الدفعة فوراً.
- يستمر التحقق من المرشح والنسخة المحتفظ بها مباشرة قبل كل حذف؛ لا حذف إذا فشل أي منهما.

### اختبارات التراجع
- `continuesAfterIndividualCloudCandidateFailure`: يثبت أن فشل revalidation وفشل الحذف لا يمنعان معالجة المرشح التالي، مع progress لكل عنصر.
- `cloudCleanupCancellationStopsFurtherCandidates`: يثبت أن الإلغاء يوقف بقية المرشحين ولا يسجل كفشل حذف عادي.
- إجمالي الاختبارات المخصصة الآن: **23** = 7 local policy + 6 local engine + 10 cloud policy.
- هذه التغييرات على فرع SA-002 فقط؛ لا تعديل على discovery/grouping أو KH-015 أو أي قاعدة بيانات.

- Code HEAD قبل تحديث التقرير: `0bafcbf9173035020729048e4b24b08ecfedb00a`.
- CI على هذا الرأس بعد إصلاح batch continuation: PENDING؛ يجب تسجيله على exact report-bearing HEAD النهائي.
- Local Gradle/Lint: NOT_RUN. Live SAF/OpenList/physical device: NOT_RUN، مؤجل إلى Prompt 17.
- الحالة: UNDER_PRIMARY_REVIEW؛ لا merge حتى CI exact-head ومراجعة diff النهائية.


## متابعة إلغاء CI وإعادة التشغيل — 2026-12-11

- CI #1212 / run `48756868276` على exact HEAD `c90b0d349f9ebe3470d93396cfac12cc953d74f4` انتهى بحالة CANCELLED أثناء خطوة Android Lint/Unit/Robolectric/Debug APK؛ لا يُحتسب PASS.
- أُرسل طلب rerun للـAndroid job، لكن آخر قراءة من GitHub ظلت تُظهر run #1212 بحالة CANCELLED؛ لذلك لا أدعي نجاح إعادة التشغيل.
- هذا التحديث يغيّر report-bearing HEAD؛ يجب انتظار CI جديد على exact HEAD الناتج. لا merge قبل SUCCESS كامل.


## تصحيح دقة تقرير النسخ المحفوظة — 2026-12-11

أثناء المراجعة المستقلة، وُجد أن المحرك كان يضيف `plan.retainedUris` إلى النتيجة قبل تنفيذ الحذف، وبالتالي قد يبلغ عن URI كنسخة محفوظة رغم اختفائها بالتزامن بعد فحص ما قبل الحذف. تم تصحيح ذلك:
- يعاد فحص عناصر المجموعة بعد محاولات الحذف، وتُبنى `retainedUris` من الملفات التي ما زالت موجودة فعلياً فقط.
- النسخ المخطط الاحتفاظ بها التي اختفت تُسجل ضمن skipped بدلاً من الإبلاغ عنها كنسخ محفوظة.
- النسخة المنفردة المحددة يعاد التحقق منها قبل إظهارها كنسخة محفوظة.
- أضيف اختبار يحاكي اختفاء النسخة المخطط الاحتفاظ بها أثناء حذف عنصر آخر، ويتأكد أن النتيجة لا تدعي بقاء نسخة غير موجودة.

أصبح إجمالي الاختبارات المستهدفة 22: 7 local policy + 7 local engine + 8 cloud policy.

CI #1219 / run `48757628609` كان يعمل على predecessor HEAD `140e562d0fb29d53bf9c10152337c596c906ed62` قبل هذه التغييرات؛ لا يغطيها. هذا التحديث ينشئ report-bearing HEAD جديداً، ويلزم CI كامل جديد عليه.


## جرد نهائي موحد للاختبارات — 2026-12-11

[VERIFIED] أُعيد عدّ `@Test` من الملفات الثلاثة الحالية مباشرة على الفرع، وتُعتمد الأعداد التالية بدلاً من الأعداد المرحلية السابقة (21/22/23):
- `DuplicateCleanupPolicyTest.kt`: 7.
- `DuplicateCleanupEngineTest.kt`: 7.
- `CloudDuplicateCleanupPolicyTest.kt`: 10.
- **الإجمالي الحالي: 24 اختباراً مخصصاً.**

تتضمن النسخة الحالية أيضاً `CloudDuplicateCleanupExecutor` الذي يعالج فشل كل عنصر على حدة، ويستمر بالعناصر الآمنة، ويعيد رمي `InterruptedException` لإيقاف الدفعة عند الإلغاء. ويشمل اختبارا الاستمرار والإلغاء. كما تتضمن قيد auto-select إلى hash-confirmed فقط، وتحذير confidence في نافذة التأكيد، وإعادة حساب retained URIs من الملفات التي ما زالت موجودة بعد محاولات الحذف.

- Code/report-bearing HEAD الحالي قبل هذا الملحق: `f486d503c2549195ed1e70633e790b95a64d314e`.
- CI #1227 / run `48758383163` كان IN_PROGRESS على هذا الرأس؛ لا يغطي الملحق الحالي.
- هذا الملحق ينشئ report-bearing HEAD جديداً؛ يلزم CI جديد على exact الرأس الناتج قبل أي قرار قبول.

## مراجعة الإلغاء السحابي ونتيجة CI على كود الحماية — 2026-12-11

[VERIFIED] أثناء المراجعة النهائية، لاحظت أن `OpenListRepository.details()` يحوّل `InterruptedException` إلى `ApiResult.Cancelled`. كان مسار `verifyCandidate` في SA-002 يعامل النتيجة غير الناجحة كفشل عنصر عادي، بدلاً من تمرير الإلغاء إلى محرك الدفعة. تم التصحيح كالتالي:
- إضافة `CloudDuplicateCleanupPolicy.throwIfCancelled()` لتمرير `ApiResult.Cancelled` على شكل `InterruptedException`.
- استدعاء helper قبل معالجة نتيجة snapshot verification في `MainActivity`، مع branch صريح لـ`ApiResult.Cancelled` و`ApiResult.Loading`.
- إضافة اختبار `cancelledCloudSnapshotVerificationPropagatesCancellation`؛ يثبت أن إلغاء فحص النسخة يوقف الدفعة بدلاً من اعتباره فشل عنصر يمكن تجاوزه.

### الجرد النهائي للاختبارات على كود هذا الرأس
- `DuplicateCleanupPolicyTest.kt`: 7.
- `DuplicateCleanupEngineTest.kt`: 7.
- `CloudDuplicateCleanupPolicyTest.kt`: 11.
- **الإجمالي: 25 اختباراً مخصصاً.**

### CI على exact code HEAD
- Code HEAD: `3ff6d9f33f92de118d2fb43785351f99ed230d1a`.
- GitHub Actions run `48765810159`: **SUCCESS** على هذا الرأس بالضبط.
- Standalone scope guard: PASS.
- Android Lint + Unit/Robolectric + Debug APK: PASS.
- Debug artifact `16513313712`, `samavod-debug-b15f62d1c61a7bf2ccb5c8cecba17c33c81243e4`, الحجم 3,943,791 bytes.
- Signed Release APK: SKIPPED في pull_request workflow؛ لا يُحتسب PASS.
- Local Gradle/Lint: NOT_RUN.
- Physical device / live SAF / live OpenList: NOT_RUN، مؤجل إلى Prompt 17.

هذا التحديث يغير report-bearing HEAD؛ يلزم CI جديد على exact الرأس الناتج قبل قرار القبول. لا دمج حتى نجاحه ومراجعة سالم النهائية.

## حماية نقطة الإلغاء قبل الحذف ونتيجة CI — 2026-12-11

[VERIFIED] أضافت المراجعة نقطة سباق أخرى محتملة: قد يطلب المستخدم إلغاء العملية أثناء طلب snapshot verification للمرشح الأخير؛ لذلك لا يكفي checkpoint الذي يسبق طلب التفاصيل. أصبح التنفيذ الآن:
- إعادة التحقق من snapshot للنسخة المحتفظ بها والمرشح المراد حذفه.
- استدعاء `CloudDuplicateCleanupExecutor.executeAfterVerification()` الذي ينفذ checkpoint جديداً بعد اكتمال التحقق مباشرة وقبل استدعاء الحذف.
- إذا وصل الإلغاء خلال التحقق، يرمي checkpoint `InterruptedException` قبل دخول delete lambda، فلا يبدأ حذف المرشح.
- اختبار `cancellationAfterCloudSnapshotVerificationPreventsDelete` يثبت أن التحقق اكتمل، وأن الإلغاء تم تمريره، وأن delete lambda لم تُستدعَ.

### جرد الاختبارات بعد هذا التصحيح
- Local policy: 7.
- Local engine: 7.
- Cloud policy/executor: 12.
- **الإجمالي: 26 اختباراً مستهدفاً.**

### CI على exact code HEAD
- Code HEAD: `b0752e5b2ff14ee3f798ed3a189562d1472faa49`.
- GitHub Actions run `48768247193`: **SUCCESS** على exact code HEAD.
- Standalone scope guard: PASS.
- Android Lint + Unit/Robolectric + Debug APK + artifact upload: PASS.
- Debug artifact `16515670278`, `samavod-debug-6d1f296dc0e721be2d0d47f24b3c46e9a50c9f59`, الحجم 3,944,123 bytes.
- Signed Release APK: SKIPPED في pull_request workflow؛ لا يُحسب PASS.
- Local Gradle/Lint: NOT_RUN.
- Physical device / live SAF / live OpenList: NOT_RUN؛ مؤجل إلى Prompt 17.

هذا الملحق يغير report-bearing HEAD؛ يجب تشغيل CI جديد على exact report-bearing HEAD الناتج قبل القبول أو الدمج.

## مزامنة main ونتيجة CI على الرأس المتزامن — 2026-12-11

[VERIFIED] تمت مزامنة فرع SA-002 مع main بعد دمج AI-029 عبر PR #169 بدمج عادي ثنائي الوالدين، دون rebase أو cherry-pick أو force-push:
- Main قبل المزامنة: `719722c945a7e838eb55bc7cff4f19c31be400a5`.
- Sync merge commit / synchronized code HEAD: `1c3707ce4771bc16b6c84f2ec3321413c84acea8`.
- Compare بعد المزامنة: 56 ahead / 0 behind.
- التغيير ما زال محصوراً في الملفات التسعة المصرح بها، ولا توجد ملفات إضافية في diff.

### exact synchronized-head CI
- GitHub Actions run `48770915717`: **SUCCESS** على `1c3707ce4771bc16b6c84f2ec3321413c84acea8`.
- Standalone scope guard: PASS.
- Android Lint + Unit/Robolectric + Debug APK + artifact upload: PASS.
- Debug artifact `16516761962`, `samavod-debug-b451159610932e08cc647e70a61d6ffd3c351254`, الحجم 3,964,931 bytes.
- Signed Release APK: SKIPPED في pull_request workflow؛ لا يُحسب PASS.
- هذا CI يغطي code HEAD بعد المزامنة، لكنه لا يغطي هذا الملحق الذي يغيّر التقرير.

### المراجعة النهائية بعد المزامنة
- راجعت patch الحالي للملفات التسعة، مع تركيز مستقل على MainActivity destructive flow، local duplicate engine، cloud snapshot/cancellation، والاختبارات.
- لا تغيير في database/schema أو OpenList routes/auth أو duplicate discovery/grouping أو applicationId/namespace/signing/version.
- الحذف العام في Library ما زال منفصلاً عن duplicate-only cleanup.
- حد تقني باقٍ: لا توفر SAF/OpenList conditional-delete transaction ذرية تربط التحقق بالحذف؛ التنفيذ يعيد التحقق مباشرة قبل الحذف ويحتفظ بالنسخة التي تحقق منها، لكن لا ندعي ضماناً ضد تغيير خارجي متزامن في النافذة الدقيقة بين التحقق والحذف. يلزم اختبار live SAF/OpenList ضمن Prompt 17.

هذا الملحق ينشئ report-bearing HEAD جديداً؛ يجب تشغيل CI على exact report-bearing HEAD قبل أي قبول أو دمج. Signed Release والهاتف الفعلي وSAF/OpenList live ما زالت NOT_RUN/DEFERRED حسب الخطة.

## نتيجة CI على report-bearing HEAD بعد المزامنة — 2026-12-11

[VERIFIED] اجتاز report-bearing HEAD `a1473cd3f95d16318cc5d5993d77c5b3d8f421c8` CI run `48772610178` بنجاح:
- Standalone scope guard: PASS.
- Android Lint + Unit/Robolectric + Debug APK + artifact upload: PASS.
- Debug artifact `16516948455`, `samavod-debug-9ce3b292dd31872a7796a3ce5b56b86b59709621`, الحجم 3,963,459 bytes.
- Signed Release APK: SKIPPED في pull_request workflow.
- اختبارات التنظيف المستهدفة: 26 (7 + 7 + 12).

هذا الملحق يوثق نتيجة CI ويغيّر report-bearing HEAD؛ لذلك يلزم CI نهائي جديد على الرأس الناتج بعد هذا التحديث قبل القبول والدمج. لم تُجرَ اختبارات Local Gradle أو جهاز فعلي أو SAF/OpenList حي؛ تبقى NOT_RUN/DEFERRED إلى Prompt 17.

## CI النهائي على report-bearing HEAD بعد تسجيل نتيجة المزامنة — 2026-12-11

[VERIFIED] اجتاز report-bearing HEAD `99e00e3dd4c37585ae3462eadb4b30c7fdc3c05f` GitHub Actions run `48773621051` بنجاح:
- Standalone scope guard: PASS.
- Android Lint + Unit/Robolectric + Debug APK + artifact upload: PASS.
- Debug artifact `16518201573`, `samavod-debug-f5438c15ac640e85ba4add3ee36517788cb4819b`, الحجم 3,962,632 bytes.
- Signed Release APK: SKIPPED في pull_request workflow.
- الاختبارات المستهدفة: 26 (7 local policy + 7 local engine + 12 cloud policy/executor).

إضافة هذا السجل تغيّر report-bearing HEAD مرة أخرى؛ يلزم CI نهائي جديد على exact HEAD الناتج قبل قرار ACCEPTED/merge. لا يُدعى نجاح Signed Release أو Local Gradle أو اختبار جهاز/SAF/OpenList حي؛ هذه NOT_RUN/DEFERRED إلى Prompt 17.

## تنقية diff النهائية قبل الاعتماد — 2026-12-11

[VERIFIED] أثناء مراجعة diff النهائي، ظهر تعديل تنسيقي جانبي غير متعلق بـSA-002 في سطر بطاقة Largest Files داخل `MainActivity.kt` (تغيير تمثيل newline). أعدت السطر حرفياً إلى نسخة main الأساسية `719722c945a7e838eb55bc7cff4f19c31be400a5`، وأكدت أن patch الحالي لـMainActivity يحتوي فقط على إضافة/تعديل تدفق duplicate cleanup ضمن النطاق. لا تتغير وظيفة التنظيف أو الاختبارات بسبب هذا التراجع.

- CI `48774644084` كان SUCCESS على predecessor `999b9d9efeb33d99f3197ac404d59988e03551be` قبل إعادة السطر الجانبي إلى base.
- هذا التنظيف ينشئ code/report-bearing HEAD جديداً؛ يلزم exact-head CI جديد على الرأس النهائي قبل القبول.
- ما زالت الملفات التسعة فقط ضمن allowlist؛ لا DB/schema أو OpenList routes/auth أو app identity/signing/version changes.

## Final result visibility correction — 2026-12-11

[VERIFIED] أثناء المراجعة النهائية لاحظت أن المحرك يعيد مجموعات URI منفصلة للأربع حالات، لكن نافذة النتيجة المحلية كانت تعرض URI للعناصر الفاشلة والمتجاوزة فقط، وتكتفي بعدّاد للعناصر المحذوفة والنسخ المحفوظة. تم تصحيح ذلك قبل القبول:
- تعرض نافذة النتيجة الآن الاسم وURI الكامل لكل عنصر محذوف، وفاشل، ومتجاوز/غير قابل للتحقق، ولكل نسخة بقيت محفوظة.
- أضيف اختبار محرك يثبت الفصل الصحيح بين `deletedUris`, `failedUris`, `skippedUris`, و`retainedUris` في سيناريو واحد مختلط.
- جرد الاختبارات الآن: 7 Local policy + 8 Local engine + 12 Cloud policy/executor = **27 اختباراً**.
- هذا التصحيح يغير MainActivity واختبار المحرك والتقرير؛ يتطلب CI جديداً على exact report-bearing HEAD. لا قبول أو دمج قبل نجاحه.

## مراجعة سلامة SAF النهائية — إعادة التحقق من metadata وSHA-256 قبل الحذف — 2026-12-11

[VERIFIED] وجدت مراجعة سالم المستقلة أن فحص `ContentResolver.query(...).moveToFirst()` وحده يثبت وجود URI فقط، ولا يثبت أن الملف ما زال هو النسخة التي فُهرست ضمن مجموعة hash. إذا تغير محتوى الملف بعد الفحص، فقد تبقى قيمة hash القديمة في قاعدة البيانات وتظل المجموعة تبدو مكررة رغم تغير الملف فعلياً.

### التصحيح
- أصبح `FileOps.exists(item)` في مسار duplicate-only SAF يتحقق من وجود المستند ثم يقرأ metadata الحالية: display name، MIME، size، last-modified.
- يعيد قراءة محتوى الملف وحساب SHA-256 قبل اعتباره نسخة صالحة؛ أي فشل في query أو فتح stream أو القراءة أو اختلاف metadata/hash يعيد false، وبالتالي يعامل المحرك الملف كغير قابل للتحقق ويمنع حذفه/اعتماده كنسخة محفوظة.
- أضيف `LocalDocumentSnapshot` و`DuplicateCleanupPolicy.matchesSnapshot()` كسياسة نقية قابلة للاختبار.
- الاختبارات الجديدة: `localSnapshotRequiresMatchingMetadataAndContentHash` و`localSnapshotRejectsChangedMetadataOrContentHash`، وتغطي تطابق snapshot ورفض تغير الاسم والحجم والتاريخ والبصمة.
- هذا يعالج stale indexed hash على مستوى المحتوى المقروء، مع بقاء قيد عدم ذرية conditional-delete بين آخر تحقق وطلب الحذف؛ لا ندعي منع تغيير خارجي متزامن في تلك النافذة. يجب اختبار SAF provider حي في Prompt 17.

### جرد الاختبارات بعد التصحيح
- Local policy: 9.
- Local engine: 7.
- Cloud policy/executor: 12.
- **الإجمالي: 28 اختباراً مخصصاً.**

### CI
- Code HEAD بعد هذا التصحيح: `e69a76ce31596b82e3b84fbdb59f3bafa7183daf`.
- CI `48775821248`: IN_PROGRESS عند إنشاء هذا الملحق؛ لا يحتسب PASS.
- بعد هذا الملحق يتغير report-bearing HEAD؛ يلزم CI ناجح على exact report-bearing HEAD قبل القبول والدمج.
- Signed Release في PR workflow يبقى SKIPPED؛ Local Gradle/Lint NOT_RUN؛ physical device/live SAF/OpenList NOT_RUN إلى Prompt 17.

## Local SAF snapshot verification and bounded hashing — 2026-12-11

[VERIFIED] تمت إضافة تحقق snapshot محلي حقيقي داخل `FileOps.exists` وليس مجرد اختبار سياسة معزول:
- يقرأ الاسم وMIME والحجم ووقت التعديل من SAF، ويرفض أي اختلاف عن سجل الفهرس قبل فتح stream.
- يحسب SHA-256 ويقارنه ببصمة الفهرس قبل اعتبار النسخة موجودة وصالحة للحذف.
- ScanEngine يخزن hash للملفات المحلية حتى 8 MiB فقط؛ لذلك أضيف حد صريح في FileOps لرفض الملفات الأكبر أو السجلات التي لا تحتوي hash، حتى لا يبدأ cleanup بقراءة ملف كبير بالكامل أو يعتبره صالحاً دون دليل hash.
- يظل فشل query/stream/metadata/hash تحققاً غير ناجح يؤدي إلى skip، وليس fallback إلى الحذف.
- سياسة `matchesSnapshot` مغطاة باختبار تطابق كامل واختبار رفض تغيّر الاسم/MIME/الحجم/التاريخ/hash.
- تحسين إضافي: يتم رفض اختلاف metadata قبل فتح stream وحساب SHA-256 لتجنب قراءة المحتوى عند فشل التحقق المبكر.

### جرد الاختبارات بعد إضافات snapshot ونتيجة العنصر
- Local policy: 9.
- Local engine: 8.
- Cloud policy/executor: 12.
- **الإجمالي: 29 اختباراً مستهدفاً.**

هذا التعديل يغيّر FileOps والتقرير ويستلزم exact report-bearing CI جديداً؛ لا قبول قبل نجاحه ومراجعة سالم النهائية. لا يوجد اختبار SAF provider حي أو هاتف فعلي؛ ذلك مؤجل إلى Prompt 17.

## تصحيح compile failure في SAF snapshot verifier — 2026-12-11

- CI run `48776263487` على predecessor report-bearing HEAD `b037fdf597449869cac1a703ce2bbfb263ecbaae` انتهى FAILURE في `compileDebugKotlin`.
- رسالة compiler الدقيقة: `FileOps.kt:16:56 Returns are prohibited for functions with an expression body. Use block body '{...}'.`
- السبب أن `exists()` احتوى returns مبكرة داخل try expression body. حُوّلت الدالة إلى block body مع الإبقاء على مسارات الرفض fail-closed.
- إصلاح compile: `90b129e816880631082a7900ded618d08ba26730`.
- لم تتغير allowlist ولا سياسة snapshot ولا الاختبارات (29 مستهدفاً).
- هذا التحديث يغيّر التقرير أيضاً؛ exact report-bearing CI مطلوب على HEAD الجديد. لا يحتسب CI السابق PASS.

## تصحيح فصل نتيجة الحذف الفاشل عن النسخ المحفوظة — 2026-12-11

[VERIFIED] أظهر اختبار `resultSeparatesDeletedFailedSkippedAndRetainedUris` أن URI الذي فشل حذفه يجب أن يبقى في `failedUris` وحدها، لا أن يظهر مرة ثانية ضمن `retainedUris`. عدّلت المحرك ليبني `retainedUris` من النسخ المخطط الاحتفاظ بها والتي ما زالت موجودة فقط، مع استبعاد المرشحين الذين سجلوا فشل حذف. هذا يجعل نتائج العنصر الأربع mutually exclusive ويمنع عرض العنصر الفاشل على أنه نسخة محفوظة بنجاح.

- لا يتغير ضمان الحماية: العناصر الفاشلة لا يعاد حذفها تلقائياً؛ تبقى ظاهرة باسمها وURI الكامل في قسم Failed.
- اختبار الفصل الموجود يثبت عدم تداخل deleted/failed/skipped/retained.
- الجرد المستهدف لا يزال 29 اختباراً: 9 Local policy + 8 Local engine + 12 Cloud policy/executor.
- commit المحرك: `c1cfada9e23a5cbdc119a2d85222fe917199fe2a`.
- هذا التغيير ينشئ report-bearing HEAD جديداً؛ يلزم exact-head CI جديد. لا يُحتسب تشغيل أقدم نجاحاً للرأس الجديد.


## تصحيح نهائي لتداخل skipped/retained — 2026-12-11

[VERIFIED] المراجعة المستقلة بعد تصحيح failed/retained كشفت مساراً آخر: قد يُتجاوز مرشح لأن عضويته لم تعد ضمن مجموعة المكررات، مع بقائه موجوداً في قاعدة البيانات؛ وكان حساب النسخ الباقية قد يعيده إلى `retainedUris` أيضاً.

- أصبح بناء `retainedUris` يستبعد أي URI سبق تصنيفه `failed` أو `skipped` أو `deleted`.
- أضيف اختبار `skippedCandidateThatStillExistsIsNotAlsoReportedAsRetained` لمحاكاة اختفاء عضوية المجموعة مع بقاء المرشح، ويثبت أن المرشح يظهر في skipped فقط وأن النسخة المحمية وحدها تظهر في retained.
- جرد الاختبارات: 9 Local policy + 9 Local engine + 12 Cloud policy/executor = **30 اختباراً مستهدفاً**.
- هذا التصحيح يغير محرك التنظيف واختباره والتقرير؛ exact report-bearing CI مطلوب على الرأس الناتج. لا قبول أو دمج قبل نجاحه.

## Exact code-head CI result after exclusive outcome-category fixes — 2026-12-11

[VERIFIED] CI run `48777845037` completed **SUCCESS** on exact code HEAD `f726a3b4f508d84f497e471076e106a1e5676409`.

- Standalone SAMASSVOD scope guard: PASS.
- Android Lint: PASS.
- Unit/Robolectric test suite: PASS.
- Debug APK build: PASS.
- Debug artifact upload: PASS — artifact `16518104659`, `samavod-debug-ad40e7a674fbbe83989ad15eeb6c9fb49d3e2e36`, 3,965,198 bytes.
- Signed Release APK: SKIPPED by the pull_request workflow; not claimed as PASS.
- Targeted duplicate-cleanup tests in this PR: 30 (9 local policy + 9 local engine + 12 cloud policy/executor).
- This run validates code HEAD `f726a3b...`; adding this report evidence creates a new report-bearing HEAD, which must receive its own exact-head CI before acceptance/merge.
- Local Gradle/Lint, live SAF/OpenList, physical Android device, playback and install/upgrade/restore remain NOT_RUN / DEFERRED to Prompt 17.


## قرار الاعتماد والدمج النهائي — 2026-12-11

[ACCEPTED] اكتملت المراجعة المستقلة، ونجح exact report-bearing CI run `48779135484` على HEAD `2231f32b11ffa0694404a75baf2b4250cb71d528`. تم دمج PR #162 بدمج عادي (merge commit، دون squash/rebase) عند `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`.

- Post-merge main CI run `48780177959` SUCCESS على `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`.
- Scope Guard، Android Lint، Unit/Robolectric، Debug APK وSigned Release APK: PASS.
- Debug artifact: `16521501294` (3,965,855 bytes).
- Signed Release artifact: `16521920589` (2,722,131 bytes).
- الاختبارات المستهدفة: 30 (9 local policy + 9 local engine + 12 cloud policy/executor).
- لا ادعاء باختبار SAF/OpenList حي أو جهاز فعلي؛ تبقى هذه NOT_RUN حتى Prompt 17.


## تصحيح الدمج والتحقق على main — 2026-12-11

[VERIFIED] PR #162 قُبل ودمج بدمج عادي عند `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`. Main CI #48780177959 SUCCESS على exact merge SHA؛ Scope Guard وAndroid Lint وUnit/Robolectric وDebug APK وSigned Release APK PASS. Artifacts: Debug #16521501294 (3,965,855 bytes)، Release #16521920589 (2,722,131 bytes). لا يعني ذلك تنفيذ live SAF/OpenList أو اختبار جهاز؛ تلك تبقى NOT_RUN حتى Prompt 17. KH-015 discovery/orchestration remains separate and open.
