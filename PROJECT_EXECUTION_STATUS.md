# SAMAVOD 3.3 — حالة التنفيذ والتحقق

**تاريخ التحديث:** 2026-12-07  
**المستودع:** [SACM871/SAMASSVOD](https://github.com/SACM871/SAMASSVOD)


## تحديث الحالة المعتمد — 2026-12-07 (بعد PR #78)

> هذا القسم هو المرجع الأحدث للحالة الحالية، ويعلو على أي ملاحظة تاريخية أدناه تتعارض معه.

- **آخر تحديث توثيقي:** PR #78 مدمج في `main` بالـ commit `6be0a0894c63e71214bc2fd7a3d793d76620fbaf`. حدّث أسماء الأدوار إلى سالم وعلي، وثبّت Issue #77 كقناة تنسيق مشتركة، وحدث مسارات الفروع والتقارير. CI الخاص بـ PR #78، run [47778060272](https://github.com/SACM871/SAMASSVOD/actions/runs/47778060272)، نجح على head `0fc0be59a50ffa8abad84dac7319264cf427128a`؛ Unit tests and debug APK نجحا، وSigned release job كان skipped لأن التغيير توثيقي.
- **Prompt 14:** PR #75 مدمج في `main` بالـ commit `ab7044f361164aef437270c292ba406ef13ce81e`. CI PR [47775394756](https://github.com/SACM871/SAMASSVOD/actions/runs/47775394756) نجح.
- **Prompt 15:** PR #48 مدمج في `main` بالـ commit `ad03b64731e81ff7573973ee3cb691dc0cba611c`. CI PR [47775345079](https://github.com/SACM871/SAMASSVOD/actions/runs/47775345079) نجح.
- **CI على main بعد دمج Prompt 14 و15:** run [47776149041](https://github.com/SACM871/SAMASSVOD/actions/runs/47776149041) نجح، وشمل Unit Tests وDebug APK وSigned Release APK. Artifacts المسجلة: `samavod-debug-ad03b64731e81ff7573973ee3cb691dc0cba611c` و`samavod-release-ad03b64731e81ff7573973ee3cb691dc0cba611c`.
- **PR #76:** تحديث التسليم المؤرخ مدمج بالـ commit `6a8f25ab8549d337153e9030ac056c8e54aeac54`؛ CI [47776205983](https://github.com/SACM871/SAMASSVOD/actions/runs/47776205983) نجح.
- **PR #78:** مدمج؛ لا يبقى مفتوحاً. لا حاجة لإعادة نسخ تعليمات الأدوار يدوياً إلى مصادر المشروع؛ يجب على أي نسخة محلية تنفيذ `git pull` أو قراءة الملفات من GitHub.
- **المرحلة التالية:** Prompt 16 — Settings، وفق التكليف المسجل في [Issue #77 comment 7475981284](https://github.com/SACM871/SAMASSVOD/issues/77#issuecomment-7475981284). شرط البدء هو قراءة أحدث تعليمات `main` وفحص الفروع وPRs والملفات، ثم تنفيذ المراحل العشر بالتتابع في فرع `ai/ali/prompt-16-settings` بعد دمج هذا التحديث.
- **حدود الاختبار:** لا يوجد ضمن الأدلة الحالية اختبار جديد على هاتف Android فعلي أو اتصال حي بخادم OpenList. لا تعتبر نجاحات CI إثباتاً لذلك؛ تبقى اختبارات الجهاز وOpenList الحي ضمن Prompt 17.


## الحالة الحالية

- PR #74 — Prompt 13 (Rename / Copy / Paste / Move) مدمج بالـ commit `f4b0e5cd6afb39cb38f582f61f29e0bf5dd422d8`؛ CI PR [47765140315](https://github.com/SACM871/SAMASSVOD/actions/runs/47765140315) success، وCI على main بعد تحديث السجل [47766254988](https://github.com/SACM871/SAMASSVOD/actions/runs/47766254988) success.
- Prompt 14 — PR #75 [Feature: favorites and recent files](https://github.com/SACM871/SAMASSVOD/pull/75) مفتوح كـ Draft. يضيف البحث والفرز للمفضلة، البحث وإدارة سجل الملفات والمجلدات، نوع MIME للملف، ومسح السجل دون حذف البيانات؛ ويضيف ترحيلاً آمناً لـ SQLite 20→21 واختبارات deduplication وعزل الحسابات.
- CI الحالي لـ PR #75: [run 47766830812](https://github.com/SACM871/SAMASSVOD/actions/runs/47766830812) قيد التنفيذ؛ لا يُعلن Prompt 14 مكتملاً قبل نجاح CI والمراجعة.
- العناصر البعيدة التي لا يمكن الوصول إليها تُعرض كمسارات غير متاحة؛ لا يخمّن التطبيق موقع الملف بعد نقله، ويتيح إزالة المسار من السجل أو المفضلة يدوياً.

- آخر commit برمجي على `main`: `f4b0e5cd6afb39cb38f582f61f29e0bf5dd422d8` — دمج PR #74 (Prompt 13: Rename / Copy / Paste / Move).
- PR #74 [Feature: file rename copy paste and move](https://github.com/SACM871/SAMASSVOD/pull/74) — **مُدمج** بطريقة Squash؛ CI الخاص بالـ PR [47765140315](https://github.com/SACM871/SAMASSVOD/actions/runs/47765140315) — success: Android Lint وUnit Tests وDebug APK؛ Signed Release skipped وفق سياسة PR.
- Debug artifact الخاص باختبار PR #74: [samavod-debug-02a6b7a8f063e13473754f62927821046ea20157](https://github.com/SACM871/SAMASSVOD/actions/runs/47765140315/artifacts/16035697890). لا يُعد هذا إصدار Release موقّعاً.
- Prompt 13: IMPLEMENTED_UNVERIFIED بالنسبة لاختبار OpenList الحي وواجهة جهاز Android؛ لا ندّعي اختبار خادم أو جهاز فعلي. يُستكمل QA ضمن Prompt 17.

- آخر commit برمجي موثق على main: `2e6d7a9b6c32a5b89d7a0800206fce2c97336222` — PR #72 (إكمال Prompt 12).
- آخر commit توثيقي على main: `e763fb22fce2e720cc092072d80193c181fdcb27` — دمج تقرير AI-002 في PR #68.
- CI PR #66 [47678008658](https://github.com/SACM871/SAMASSVOD/actions/runs/47678008658) — success: Android Lint وUnit Tests وDebug APK؛ Signed Release skipped وفق سياسة PR.
- CI main بعد PR #66 [47678485131](https://github.com/SACM871/SAMASSVOD/actions/runs/47678485131) — success: Lint وUnit Tests وDebug APK وSigned Release APK.
- PR #60 و#70 و#72 مدمجة؛ PR #58 و#69 و#61 مغلقة كنسخ superseded؛ AI-002 مقبول عبر PR #68. CI PR #72 [47688011855](https://github.com/SACM871/SAMASSVOD/actions/runs/47688011855) success. CI main بعد PR #72 [47688559498](https://github.com/SACM871/SAMASSVOD/actions/runs/47688559498) — success في Unit Tests وDebug APK وSigned Release APK.

- PR #14 — استخراج `AnalyticsSnapshotBuilder`: **مُدمج** بعد نجاح اختبارات الوحدة وبناء Debug في CI run [47550722444](https://github.com/SACM871/SAMASSVOD/actions/runs/47550722444).
- CI بعد PR #14: [run 47551501853](https://github.com/SACM871/SAMASSVOD/actions/runs/47551501853) — success، اختبارات الوحدة وDebug وRelease الموقّع ورفع artifact.
- PR #15 — **مُدمج**؛ CI بعده [run 47564030390](https://github.com/SACM871/SAMASSVOD/actions/runs/47564030390) — success.
- PR #16 — **مُدمج**؛ CI [run 47565655275](https://github.com/SACM871/SAMASSVOD/actions/runs/47565655275) — success؛ Unit Tests وDebug APK وSigned Release APK وArtifacts.
- PR #17 — **مُدمج**؛ تقرير تدقيق البرومبت 0 وتحديث خارطة الطريق؛ CI [run 47566114544](https://github.com/SACM871/SAMASSVOD/actions/runs/47566114544) — success.
- PR #18 — **مُدمج**؛ أضاف 4 اختبارات Incremental Backup/Restore؛ CI [run 47566293600](https://github.com/SACM871/SAMASSVOD/actions/runs/47566293600) — success، مع Debug APK artifact.
- CI بعد دمج PR #18 على main: [run 47566491558](https://github.com/SACM871/SAMASSVOD/actions/runs/47566491558) — **success**؛ Unit Tests وDebug APK وSigned Release APK.
- PR #20 — **مُدمج**؛ أضاف Fault Injection يفشل كتابة `remote_inventory` عمداً ويتحقق من rollback المحلي والسحابي وبقاء Full baseline صالحاً.
- PR #23 — **مُدمج**؛ إصلاحات Dashboard لمصدر تاريخ آخر فحص وملخص الحسابات وآخر الملفات وتسميات قسم الفيديوهات؛ CI [47574785950](https://github.com/SACM871/SAMASSVOD/actions/runs/47574785950) — success.
- PR #24 — **مُدمج**؛ احترام إعداد Android العام لتقليل الحركة، وتصنيف الأخطاء برسائل عربية/إنجليزية، واختبارات MotionPolicy وAppErrorMapper، وجرد المكونات المشتركة.
- CI الخاص بـ PR #24: [run 47576087267](https://github.com/SACM871/SAMASSVOD/actions/runs/47576087267) — success؛ Unit Tests وDebug APK ورفع Artifacts. وظيفة Release الموقّع لم تعمل على PR بحسب إعداد workflow.
- CI بعد دمج PR #24 على main: [run 47576449040](https://github.com/SACM871/SAMASSVOD/actions/runs/47576449040) — success؛ Unit Tests وDebug APK وSigned Release APK ورفع Artifacts.
- PR #27 — مدمج: بطاقة تنزيلات Dashboard واختبارات DashboardDownloadPresentation وRemoteEntrySorter؛ CI PR [47624756413](https://github.com/SACM871/SAMASSVOD/actions/runs/47624756413) — success.
- CI بعد دمج PR #27 على main: [47625001967](https://github.com/SACM871/SAMASSVOD/actions/runs/47625001967) — success؛ Unit Tests وDebug APK وRelease APK الموقّع وArtifacts.
- PR #29 — مدمج: RemoteEntrySorter، اختبارات DuplicateManager وVodScanner، وأكبر الملفات في Analytics؛ CI PR [47625404137](https://github.com/SACM871/SAMASSVOD/actions/runs/47625404137) — success؛ 81 اختباراً وبناء Debug APK.
- CI بعد دمج PR #29 على main: [47625584822](https://github.com/SACM871/SAMASSVOD/actions/runs/47625584822) — success؛ Unit Tests وDebug APK وRelease APK الموقّع وArtifacts.
- PR #30 — مدمج: اختبارات OperationQueue للإكمال والتقدم وإعادة المحاولة الآمنة وإلغاء المهام المنتظرة؛ CI PR [47625719600](https://github.com/SACM871/SAMASSVOD/actions/runs/47625719600) — success.
- CI بعد دمج PR #30 على main: [47626083609](https://github.com/SACM871/SAMASSVOD/actions/runs/47626083609) — success.
- PR #31 — مدمج: فلاتر Analytics حسب الحساب والنوع والمسار وفترة التعديل، توزيع الأحجام والأنواع، نشاط العمليات الحديث، ووقت آخر تحديث؛ CI PR [47626152821](https://github.com/SACM871/SAMASSVOD/actions/runs/47626152821) — success؛ Unit Tests وDebug APK.
- CI بعد دمج PR #31 على main: [47626332839](https://github.com/SACM871/SAMASSVOD/actions/runs/47626332839) — success؛ Unit Tests وDebug APK وSigned Release APK ورفع Artifacts.
- PR #32 — مدمج: مزامنة توثيق Prompts 1–10 ومراجعاتها؛ توثيق فقط.
- PR #33 — مدمج: تصنيف OpenList 401/403/429/5xx وحالات الجلسة/الصلاحيات، وتنبيه Large Directory؛ CI PR [47627157697](https://github.com/SACM871/SAMASSVOD/actions/runs/47627157697) — success.
- PR #34 — مدمج: OfflineIndexSearch واختبارات البحث العربي وعزل الحسابات وحد 500 نتيجة؛ CI PR [47627507278](https://github.com/SACM871/SAMASSVOD/actions/runs/47627507278) — success.
- PR #35 — مدمج: اختبارات full inventory replacement وincremental preservation وعزل الحسابات؛ CI PR [47627867854](https://github.com/SACM871/SAMASSVOD/actions/runs/47627867854) — success.
- PR #36 — مدمج: اختبار مجموعات SideDrawer ووجود كل وجهة مرة واحدة وثبات الوجهات بين العربية والإنجليزية؛ CI PR [47628104211](https://github.com/SACM871/SAMASSVOD/actions/runs/47628104211) — success.
- PR #37 — مدمج: حماية أحدث نسخة عند تحديد مجموعة التكرار كاملة للحذف؛ CI PR [47628420235](https://github.com/SACM871/SAMASSVOD/actions/runs/47628420235) — success.
- PR #38 — مدمج: اختبار استعادة العمليات المنقطعة وإعادة المحاولة الآمنة بعد إعادة إنشاء قاعدة البيانات؛ CI PR [47628727928](https://github.com/SACM871/SAMASSVOD/actions/runs/47628727928) — success. CI main [47629354318](https://github.com/SACM871/SAMASSVOD/actions/runs/47629354318) — success؛ Unit Tests وDebug APK وSigned Release APK.
- CI بعد PR #20 على main: [run 47571365290](https://github.com/SACM871/SAMASSVOD/actions/runs/47571365290) — **success**؛ نجح Job اختبارات الوحدة وبناء Debug APK، وJob بناء Release الموقّع ورفع الـ Artifacts.
- Artifacts بعد PR #72 على main: [Debug APK ZIP](https://github.com/SACM871/SAMASSVOD/actions/runs/47688559498/artifacts/16004481375) (3,662,675 bytes، SHA-256 `a8b6e58a8b5971ab4603d10de34157adccd1ae57f8b601ca85386cf9cdd227c4`) و[Signed Release APK ZIP](https://github.com/SACM871/SAMASSVOD/actions/runs/47688559498/artifacts/16004016824) (2,590,040 bytes، SHA-256 `1b074643a697a51b3ba3994354589df2d13cc09ae8ec31e429ee4d9ae52f7fec`). هذه Artifacts من CI وليست توزيعاً عاماً.
- أحدث إصدار Release موثق التوقيع: CI run [47547676557](https://github.com/SACM871/SAMASSVOD/actions/runs/47547676557)، artifact `samavod-release-533a21e2d3274fda3b172b5cee59b8245ee9240e`.
- شهادة الإصدار التي تم فحصها: SHA-1 `979A752450D994F7F75AD117EF4CBEA068C98D8F`، SHA-256 `3D8DD5EC0259A1F35471CC01D0F88DD1B295F5076D3C6D6F6100E2032EFD9FC7`.
- نجاح CI يثبت الاختبارات والبناء/التوقيع التي نفذها workflow فقط؛ لا يثبت التثبيت على هاتف المستخدم أو التوافق مع شهادة نسخة قديمة أو الاتصال بخادم OpenList حي.

## مواصفات المالك

- أضيفت ودمجت الوثيقة المرجعية [برومبتات SAMAVOD الاحترافية — Native Android (0–17)](docs/SAMAVOD_NATIVE_ANDROID_PROMPTS_AR.md) عبر PR #16.
- الوثيقة تحدد التعليمات العامة، ثوابت المشروع، طريقة العمل، الاختبارات، تقرير كل مرحلة، مواصفات كل قسم 0–17، ومعايير القبول.
- **حالة التنفيذ الحالية:** Prompt 0 مكتمل في التدقيق والتأسيس واختبارات CI، مع تأجيل QA الواقعي إلى Prompt 17. أُضيفت تغطية واختبارات لـ Prompts 1–10 عبر PRs #27 و#29–#38، بما يشمل تصنيف أخطاء مدير الملفات والقوائم الكبيرة، البحث العربي وعزل الحسابات في Offline Index، معاملات inventory، تنقل More، حماية النسخة الأخيرة للمكررات، واستعادة العمليات بعد إعادة التشغيل. ما زالت اختبارات UI/Instrumentation والجهاز وOpenList الحي مطلوبة؛ نجاح CI لا يغلق كل معايير القبول.
- مواصفات 0–17 هي هدف المنتج؛ لا تعني أن كل ميزة غير موجودة. يجب فحص التنفيذ والاختبارات قبل إعادة العمل.

### تحديث Prompt 11 — 2026-12-06

- PR #53 مدمج توثيقياً بالـ commit `36a348c6cd93939d5767072c2816ee8e5d0b648f`؛ تم توحيد حالة PR #52 في سجل المشاكل والخارطة وحالة التنفيذ.
- PR #55 مدمج برمجياً بالـ commit `f9e3ed842dd823e6feaa68173a44507f2066cba9`؛ يمنع مقارنة الحسابين قبل اكتمال آخر فهرس غير مؤقت لكل منهما. CI PR [47662288227](https://github.com/SACM871/SAMASSVOD/actions/runs/47662288227) — success؛ CI main بعد الدمج [47663326773](https://github.com/SACM871/SAMASSVOD/actions/runs/47663326773) قيد التنفيذ عند آخر تحديث.

- PR #49 مدمج: أساس بطاقات مقارنة الحسابات وunknown-safe snapshot وفحص الاتصال عند الطلب. CI PR [47652207981](https://github.com/SACM871/SAMASSVOD/actions/runs/47652207981) وCI main بعد الدمج [47652857069](https://github.com/SACM871/SAMASSVOD/actions/runs/47652857069) نجحا.
- PR #50 مدمج: [سجل المشاكل الموحد Prompts 0–17](docs/ISSUE_REGISTER_PROMPTS_0_TO_17_AR.md). CI PR [47653079578](https://github.com/SACM871/SAMASSVOD/actions/runs/47653079578) وCI main [47653403338](https://github.com/SACM871/SAMASSVOD/actions/runs/47653403338) success.
- PR #51 مدمج: فلاتر إدراج/استبعاد الحسابات دون حذفها. CI PR [47653800994](https://github.com/SACM871/SAMASSVOD/actions/runs/47653800994) success؛ اختبار الواجهة على الجهاز مؤجل إلى Prompt 17.
- PR #52 مدمج: Full scan للحساب المختار دون تغيير الحساب النشط، وملكية العمليات عبر `operation_accounts` و`account_scope_known`، وترحيل SQLite 17→18، مع parser مستقل عن JSONObject. CI PR وCI main بعد الدمج [47659963048](https://github.com/SACM871/SAMASSVOD/actions/runs/47659963048) — success. العمليات القديمة بلا بيانات حساب صريحة تبقى مجهولة. Prompt 11 ما زال جزئياً حتى استكمال تدقيق المواصفات واختبارات الجهاز/OpenList الحي في Prompt 17.

### مراجعة إضافية لـ Prompt 11

- راجعت مسار المقارنة وحقول `lastIndexedScan`; ترتيب الحقول هو mode, started, item_count, status, error...، لذا فحص الحالة من الموضع الرابع صحيح.
- راجعت جميع استدعاءات `operationQueue.enqueue` في `MainActivity.kt`؛ جميعها تمرر نطاق الحساب صراحةً عبر `accountUrls`، بما فيها التحويلات متعددة الحسابات ونسخ العناصر الناقصة.
- لا توجد نتيجة اختبار هاتف/خادم حي جديدة؛ تبقى هذه البنود مؤجلة إلى Prompt 17.

### بدء Prompt 12 — PR #57

- مدمج بالـ commit 761ebe5763324f50771bb133f78a80e6d36519e9؛ أضيف OrganizationRuleEngine مستقل لدعم الامتداد والاسم والحجم والتاريخ والمسار والحساب، مع التحقق من المسارات والمديات وترتيب الأولوية.
- schema 19 يحفظ enabled/priority/criteria/last-run metadata، مع اختبارات ترحيل وحفظ/استعادة backup.
- CI PR [47664949339](https://github.com/SACM871/SAMASSVOD/actions/runs/47664949339) — success؛ CI main [47665294956](https://github.com/SACM871/SAMASSVOD/actions/runs/47665294956) كان queued.
- واجهة القواعد الحالية لم تُربط بعد بكل حقول المحرك؛ edit/toggle/priority/last-run، ومعاينة كل صفحات المجلد، ونتائج كل عنصر ومنع تكرار التنفيذ ما زالت أعمال Prompt 12 المفتوحة.

## هوية التطبيق والبيئة

- Android أصلي: Kotlin + Android Views.
- `applicationId` و`namespace`: `com.samavod.vod`.
- `versionName = 3.3`، `versionCode = 8`.
- `minSdk = 26`، `compileSdk = 36`، `targetSdk = 36`.
- SQLite schema version على main: 19؛ PR #52 أضاف ترحيلاً آمناً من 17 إلى 18 لملكية العمليات، وPR #57 أضاف ترحيلاً آمناً من 18 إلى 19 لقواعد التنظيم.
- CI: JDK 21، Gradle 9.9.3، Android SDK 36، Build Tools 36.0.0.

## الإنجازات المثبتة في المستودع

- PR #3: حماية تمرير بيانات اعتماد OpenList وسياسة HTTPS/loopback.
- PR #4 و#5: اختبارات ترحيل SQLite والنسخ الاحتياطي/الاستعادة وسلامة checksum.
- PR #6: تحسين إعادة محاولة الحذف وتجميع التحليلات في الخلفية مع generation guard.
- PR #7 و#8: توثيق الخطة وقائمة QA العربية.
- PR #9 و#10: حواجز المراجعة وخطة استخراج MainActivity.
- PR #11 و#12: توقيع Release دائم وعزل أسرار التوقيع عن PR builds.
- PR #13: توثيق التحقق من Release run #43.
- PR #14: استخراج تجميع عدادات التحليلات إلى `AnalyticsSnapshotBuilder` وإضافة اختبارات له.
- PR #15: تحديث README والخارطة وتعليمات المشروع وتنظيف ملفات قديمة غير مطلوبة.
- PR #20: اختبار Fault Injection لسلامة rollback في Incremental Restore؛ لا تعديل على كود الإنتاج.

## نتيجة البرومبت 0 والخطوة التالية

- [x] اكتمل التدقيق التوثيقي وجرد بنية المشروع ووظائفه وGradle وManifest وOpenList وDB والتخزين والصلاحيات والتنقل والثيم والتوقيع وCI.
- [x] توثيق الوضع الحالي والمخاطر وخطة المعمارية التدريجية ونظام التصميم والمكونات المشتركة وإدارة الأخطاء.
- [x] إضافة اختبارات Incremental Backup/Restore الأساسية عبر PR #18.
- [x] إضافة Fault Injection للتحقق من rollback المحلي والسحابي عند فشل الكتابة أثناء Incremental Restore عبر PR #20.
- [x] نجاح CI على `main` بعد PR #20، بما يشمل Unit Tests وDebug APK وSigned Release APK ورفع Artifacts.
- [x] إكمال البرومبت 0: التدقيق والتوثيق، اختبارات النسخ والاستعادة وFault Injection، سياسة Reduce Motion، وتصنيف الأخطاء؛ PR #24 وCI ناجح.
- [x] تنفيذ إصلاحات Dashboard المحددة في PR #23 ونجاح CI.
- [ ] إغلاق Prompt 1 بعد UI/Instrumentation tests والتحقق على جهاز Android؛ لا إعادة بناء Dashboard من الصفر.
- [x] معالجة Unauthorized وLarge Directory برمجياً واختبارهما عبر PR #33؛ تبقى UI/Instrumentation وOpenList live QA.
- [x] اختبارات Prompts 3 و4 و9 عبر PRs #29/#30، وحماية النسخة الأخيرة للمكررات PR #37، واستعادة العمليات المنقطعة PR #38.
- [x] إضافة فلاتر وتوزيعات Analytics واختباراتها عبر PR #31؛ إغلاق Prompt 10 ما زال مشروطاً بالتحقق من الواجهة والبيانات على الجهاز.

**تفويض التنفيذ الحالي:** فوّض المالك تنفيذ العمل الهندسي واتخاذ القرارات والدمج دون طلب موافقة متكررة. يجوز دمج PR بعد مراجعة diff كاملة، ونجاح CI، وعدم وجود تعارض أو مخاطرة عالية غير محلولة. لا تعديل مباشر على `main`، ولا تغيير لثوابت الهوية أو التوقيع أو بيانات المستخدم. لا تنفذ عمليات حذف/نقل سحابية مدمرة خارج التطبيق دون تأكيد مناسب.

## QA والإصدار — ما زال مطلوباً

- [ ] اختبار واجهة على جهاز Android: عربي/إنجليزي، RTL/LTR، داكن/فاتح، شاشات صغيرة، القائمة الجانبية والرجوع.
- [ ] اختبار OpenList حي باستخدام حساب/بيانات اختبار: اتصال، تصفح، بحث، pagination، رفع/تنزيل، نقل/نسخ وحذف.
- [ ] اختبار دورة Full ثم Incremental ثم restore ومقارنة النتائج.
- [ ] اختبار فشل checksum وmanifest وrollback.
- [ ] التحقق من التوافق عند ترقية النسخة المثبتة.

**تحذير الترقية:** النسخة القديمة لدى المستخدم قد تكون موقّعة بشهادة مختلفة. Android لن يسمح بتحديثها فوقها إذا اختلف التوقيع. لا تحذف النسخة القديمة قبل تصدير البيانات والتحقق من النسخة الاحتياطية. رمز وصول OpenList لا يُحفظ في النسخة الاحتياطية ويجب إدخاله مجدداً بعد الاستعادة عند الحاجة.

## تعريف الحالات

- `PASS`: نتيجة CI أو اختبار محدد ناجح ومرفق بدليله.
- `IMPLEMENTED_UNVERIFIED`: الكود موجود لكن الاختبار المطلوب لم يكتمل.
- `NOT_RUN`: لم يُنفذ الاختبار.
- `BLOCKED`: يعتمد على خادم/جهاز/صلاحية غير متاحة.
- لا ترفع الحالة إلى PASS اعتماداً على وجود الكود أو نجاح اختبار مختلف.


## سجل إنجاز Prompts 1–10 — 2026-12-06

- Prompt 1 — Dashboard: تحديث حالات الاتصال والتحديث والبيانات الجزئية عبر PR #26، وبطاقة التنزيلات النشطة عبر PR #27. ما زالت اختبارات الواجهة والجهاز غير منفذة.
- Prompt 2 — File Manager: فرز مستقل واتجاهان، وتصنيف 401/403/429/5xx وحالات الجلسة/الصلاحيات، وتنبيه Large Directory — PRs #27/#29/#33. المتبقي UI/Instrumentation وOpenList live.
- Prompt 3 — Duplicate Finder: اختبارات hash match القوي وweak candidate واختلاف الحجم والمجلدات — PR #29؛ وحماية أحدث نسخة عند تحديد المجموعة كاملة للحذف مع اختبارات subset/multiple groups — PR #37. حذف مزود حي غير مختبر.
- Prompt 4 — Operations Center: اختبارات completion/progress/retry/cancel — PR #30، واختبار إعادة فتح قاعدة البيانات بعد انقطاع Running وتحويلها إلى Failed ثم retry آمن — PR #38. process death الحقيقي ونقل الملفات على OpenList حي ما زالا مطلوبين.
- Prompt 5 — More: SideDrawer groups حقيقية ودعم RTL؛ PR #36 استخرج تعريف المجموعات واختبر ظهور كل Section مرة واحدة وثبات الوجهات عبر اللغتين. UI/accessibility والجهاز ما زالت مطلوبة.
- Prompt 6 — Scan & Backup: مسح SAF وRemoteLibraryScanner وFull/Incremental؛ اختبارات Incremental/Fault Injection — PRs #18/#20، ومعاملات inventory الكامل والتدريجي وعزل الحسابات — PR #35. QA SAF/OpenList الحي ما زال مطلوباً.
- Prompt 7 — Offline Index: بحث metadata محلي محدود بـ500 نتيجة؛ PR #34 اختبر البحث العربي والاسم/المسار واسم الحساب وعزل الحسابات، وPR #35 اختبر عزل inventory. stale-index/performance على جهاز فعلي ما زالت مطلوبة.
- Prompt 8 — Backup & Restore: تحقق checksum ورفض العبث وrollback وFull/Incremental baseline موجودة ومغطاة باختبارات؛ ترقية النسخة المثبتة والاستعادة على جهاز فعلي مؤجلتان إلى Prompt 17.
- Prompt 9 — Movies & Series: تصنيف فيديوهات وفصول/حلقات وترجمات وفجوات الحلقات والتكرارات من بيانات الفهرس، مع اختبارات PR #29؛ اختبار مشغل Android على ملفات فعلية ما زال مطلوباً.
- Prompt 10 — Analytics: أكبر الملفات عبر PR #29، وفلاتر الحساب/النوع/المسار/فترة التعديل وتوزيع الحجم والنوع ونشاط آخر 7 أيام عند وجود تاريخ حقيقي ووقت آخر تحديث عبر PR #31.

لا تعتبر أي من اختبارات CI اختباراً على هاتف المستخدم أو خادم OpenList حي. PR #33 أغلق فجوتي Unauthorized وLarge Directory برمجياً؛ المتبقي UI والجهاز والخادم.


**مرجع المواصفات:** تمت استعادة النص الكامل المعدّل لملف المالك «برومبتات SAMAVOD – بناء واختبار APK chatgpt.md» إلى `docs/SAMAVOD_NATIVE_ANDROID_PROMPTS_AR.md` عبر PR #42. يحافظ الملف على تفاصيل الأقسام 0–17 ويطبق تعديلات التفويض المعتمدة وموضع اختبار الهاتف في Prompt 17؛ النسخة الحالية 2,107 أسطر و40,222 حرفاً.

## سجل التحديث — 2026-12-06 (PR #42 وما قبله)

### حالة المستودع وCI
- PR #39 مدمج في `main`، commit: `d431a0fb8554459323f4260fdae4835d3161691a`.
- CI بعد الدمج: [47630466319](https://github.com/SACM871/SAMASSVOD/actions/runs/47630466319) — نجاح اختبارات الوحدة وبناء Debug APK وSigned Release APK ورفع Artifacts.
- PR #39 حدّث سجل التنفيذ والخارطة ومراجعات Prompts 2 و3–10 ووثيقة المواصفات الحالية لتتوافق مع التفويض التنفيذي الحالي.

### توثيق استعادة المواصفات الكاملة — PR #42
- PR #42 مدمج في `main` بالالتزام `478118531b49736d48ce1e8db9b2a565b6848c2e`، واستعاد النص الكامل المعدّل لبرومبتات Native Android من 0 إلى 17 في `docs/SAMAVOD_NATIVE_ANDROID_PROMPTS_AR.md`.
- النسخة في المستودع: 2,107 أسطر و40,222 حرفاً، وتحتوي العناوين الـ18 من Prompt 0 إلى Prompt 17. أُجريت تعديلات التفويض المعتمدة فقط، وأُبقي اختبار الجهاز الحقيقي في المرحلة 12 من Prompt 17 قبل التقرير النهائي في المرحلة 13.
- PR #42 توثيقي فقط؛ لا يضيف وظائف تطبيق جديدة ولا يغيّر حالة الإنجاز البرمجي المثبتة حتى PR #39.
- CI الخاص بالـ PR [47635806171](https://github.com/SACM871/SAMASSVOD/actions/runs/47635806171) — success؛ Unit Tests وDebug APK، وSigned Release job skipped.

### الإنجازات الموثقة حتى PR #38
- PR #33: أخطاء OpenList المصنفة 401/403/429/5xx وحالة Large Directory.
- PR #34 و#35: بحث Offline Index بالعربية عبر الاسم والمسار والحساب، عزل الحسابات، حد النتائج، واختبارات استبدال الجرد الكامل والحفاظ على بيانات الجرد التفاضلي.
- PR #36: تجميع SideDrawer واختبارات ظهور الأقسام مرة واحدة وثبات الوجهات بالعربية والإنجليزية.
- PR #37: سياسة تنظيف المكررات تحمي أحدث نسخة عند تحديد المجموعة كاملة.
- PR #38: اختبارات استعادة العمليات المنقطعة وإعادة المحاولة الآمنة بعد إعادة إنشاء قاعدة البيانات.
- PR #39: مزامنة توثيق Prompts 1–10 مع نتائج PRs #33–#38 وتصحيح تعليمات الاستمرار التلقائي.

### حدود التحقق المفتوحة
- لم يثبت اختبار التطبيق على هاتف Android فعلي، ولم يثبت الاتصال بخادم OpenList حي أو اختبار الترقية الفعلية فوق تثبيت قائم.
- نجاح CI وبناء APK لا يثبت سلوك الجهاز أو توافق شهادة التوقيع مع النسخة المثبتة.
- البرومبتات 0–17 تظل مواصفات المالك؛ لا توضع علامة اكتمال لقسم إلا بوجود أدلة تنفيذ واختبارات مناسبة.
- تمت مزامنة المواصفات الكاملة المعدّلة إلى `docs/SAMAVOD_NATIVE_ANDROID_PROMPTS_AR.md` عبر PR #42. حافظت النسخة على تفاصيل الأصل (2,079 سطراً) مع إضافات التفويض المعتمد وضبط موضع QA النهائي، فأصبحت 2,107 أسطر و40,222 حرفاً. لا تُعد هذه المزامنة دليلاً على اكتمال الميزات البرمجية.


## ملحق التدقيق الشامل ومطابقة المواصفات — 2026-12-06

- أُنجز تدقيق فعلي مقابل ملف المالك الأصلي Prompts 0–17، وليس مراجعة أسماء الشاشات فقط. التقرير التفصيلي: [FULL_PROMPT_COMPLIANCE_AUDIT_AR.md](docs/FULL_PROMPT_COMPLIANCE_AUDIT_AR.md).
- الحكم: **المشروع غير مكتمل بعد**؛ Prompts 0–16 فيها وظائف منفذة بدرجات متفاوتة لكنها جزئية وفق معايير القبول الكاملة، وPrompt 17 غير مكتمل بسبب غياب QA الجهاز وOpenList الحي واختبار الترقية الفعلي.
- جرد main بعد PR #44: 51 ملف Kotlin إنتاجي، 30 ملف اختبار وحدة، ولا توجد ملفات Android Instrumentation Tests.
- PR #44 مدمج بالـ commit `428a87eea3f4b45fbbd87738fb5a9dc332bf0518`: حماية حذف المكررات المحلية والسحابية، اختيار أقدم النسخ بوقت تعديل parsed، إصلاح page-size pagination، حماية مسارات النقل/النسخ، إزالة تكامل AppMama، وإضافة Android Lint إلى CI.
- CI PR #44 [47641482693](https://github.com/SACM871/SAMASSVOD/actions/runs/47641482693): 113 اختباراً، صفر فشل وصفر skipped؛ Lint success مع 88 Warning؛ Debug APK success. Artifact ZIP [15984277544](https://api.github.com/repos/SACM871/SAMASSVOD/actions/artifacts/15984277544/zip).
- لا يعتبر هذا الملحق إثباتاً لاختبار هاتف فعلي أو OpenList حي أو ترقية مثبتة. تبقى هذه البنود في Prompt 17.


## تحديث QA وإصلاح التحليلات — 2026-12-06

- أفاد مالك المشروع بأنه اختبر التطبيق على هاتفه فوق نسخة مثبتة مسبقاً؛ نجح التثبيت/التحديث، والتوقيع متوافق، ولم يلاحظ مشكلات في هذا الاختبار. سُجلت النتيجة كاختبار مالك ناجح ضمن النطاق الذي ذكره، دون افتراض طراز الجهاز أو إصدار Android أو إصدار APK.
- نطاق اختبار المالك كان محلياً دون اتصال بخادم OpenList حي. لذلك لا يُعد اختباراً للاتصال أو عمليات الملفات السحابية، ولا يغلق Prompt 17.
- كشف فحص صور الاختبار ومصدر `MainActivity.kt` عن عيب مؤكد في Analytics: شاشة التحميل تُضاف إلى `body`، ثم تُضاف شاشة النتائج فوقها؛ كما أن `APPLY` و«مسح الفلاتر» يعيدان استدعاء `renderAnalyticsContent` التي كانت تضيف ScrollView جديداً دون إزالة السابق. هذا يفسر تكرار عناوين التحليلات والبطاقات بعد التصفية.
- أضيف `AnalyticsPageHost` ليزيل المحتوى السابق قبل عرض الصفحة الجديدة، واستُخدم في عرض النتائج وحالة فشل التحميل. أضيف اختبار Robolectric يكرر الاستبدال ثلاث مرات ويتحقق من بقاء صفحة واحدة فقط.
- PR الإصلاح: [#47](https://github.com/SACM871/SAMASSVOD/pull/47) (فرع `fix/analytics-page-duplication-device-qa`). لا تسجل حالة الإصلاح كمكتملة قبل نجاح CI ومراجعة PR.
- أضيفت إلى قائمة QA خطوات تحقق Analytics: فتح الشاشة، تعديل الفلاتر بـ APPLY، مسح الفلاتر، وتكرار العمليتين؛ يجب أن تبقى صفحة واحدة دون تكرار. يلزم إعادة الاختبار على الهاتف بعد تثبيت APK يتضمن الإصلاح.
- OpenList live QA وبقية اختبارات Prompt 17 ما زالت غير منفذة. اختبار المالك المبلغ عنه لا يثبتها.



## تحديث حالة Prompt 11 بعد PR #52 — 2026-12-06

- PR #52 مدمج في `main` بالـ commit `2cc4d14defee57f23e5e068fe75565276dc139ae`.
- CI على `main` [47659963048](https://github.com/SACM871/SAMASSVOD/actions/runs/47659963048) — success.
- يشمل التغيير ملكية العمليات حسب حساب OpenList، ترحيل SQLite 17→18، Full scan مستقل للحساب، snapshots معزولة، وتصنيف أخطاء المصادقة والصلاحيات والشبكة.
- parser نطاق الحساب الصريح أصبح مستقلاً عن Android JSONObject؛ القيم غير الصريحة أو غير النصية لا تُنسب بالتخمين.
- **حدود الإنجاز:** Prompt 11 لم يغلق بالكامل. اختبار UI على الهاتف وOpenList live QA مؤجلان إلى Prompt 17، ويجب استكمال مطابقة بقية معايير Prompt 11 قبل Prompt 12.
## تدقيق التوثيق التقني — 2026-12-06

- أُنشئت دفعة توثيق تقني مستقلة في الفرع docs/technical-documentation-audit-dec06 انطلاقاً من main commit 5f68b4172fc4c6b16c10c7b845cfa75b19ebe0a6؛ لم تُدمج بعد في main عند كتابة هذا السجل.
- الوثائق الجديدة: فهرس docs، نظرة البنية المعمارية، مخطط قاعدة البيانات والترحيلات، عقد OpenList API، الأمن والخصوصية، استراتيجية الاختبار والتغطية، دليل التطوير واستكشاف الأخطاء، وCHANGELOG.
- جرد اللقطة المرجعية: 58 ملف Kotlin إنتاجي، و37 ملف اختبار وحدة، ولا يوجد app/src/androidTest.
- SQLite schema version = 19، بينما BackupManager يكتب backup schemaVersion = 16؛ الرقمان مستقلان ويجب عدم الخلط بينهما.
- تمت إضافة ملاحظات أمنية تحتاج قراراً واختباراً: سياسة Android Auto Backup غير محددة صراحة في manifest، وعمود sources.token تاريخي ما زال موجوداً رغم أن AccountRepository الحالي يخزن الرمز عبر SecureStore ويمرر قيمة فارغة إلى db.saveSource.
- طلبات السحب #48 و#58 و#60 و#61 و#62 كانت مفتوحة وقت إعداد هذه اللقطة؛ لا تعتبر تغييراتها مدمجة في main.
- هذا التحديث توثيقي فقط ولا يثبت تنفيذ اختبارات جهاز أو خادم OpenList حي، ولا يغير حالة اكتمال Prompts 0–17.


## تحديث نموذج الوكلاء وحالة Prompt 12 — 2026-12-06

- **PR #66 مدمج:** commit `d5e5769ae7fd80e810d29936e615a7a099efcf8e`. تم تحديث `AGENTS.md` و`docs/AI_AGENT_START_HERE_AR.md` و`docs/AI_WORK_ASSIGNMENTS.md` لتثبيت نموذج ChatGPT الرئيسي والثاني.
- ChatGPT الرئيسي يوزع المهام ويراجع تقارير الثاني ويملك الاعتماد والدمج النهائي. ChatGPT الثاني ينفذ التكليف المحدد فقط، ويجري self-review، ويرفع PR وتقريراً بحالة SUBMITTED، ولا يدمج أو يعتمد.
- قبل كل مهمة يجب جلب آخر commit ونسخ الملفات المرجعية من GitHub `main`. ملفات Project Sources المرفوعة ليست مزامنة تلقائية.
- CI PR #66 [47678008658](https://github.com/SACM871/SAMASSVOD/actions/runs/47678008658) — success في Lint وUnit Tests وDebug APK. CI main [47678485131](https://github.com/SACM871/SAMASSVOD/actions/runs/47678485131) — success في Lint وUnit Tests وDebug APK وSigned Release APK.
- **حالة تاريخية قبل PR #72:** كان PR #61 Draft وكانت PR #58 و#60 مفتوحة؛ أُغلقت هذه الحالة لاحقاً بدمج PR #60 و#70 و#72 وإغلاق PR #58 و#61.



## تحديث الحالة بعد دمج PR #60 ومراجعة Prompt 12 — 2026-12-06

- **آخر main:** `5ac84e77be64f5ea1dbf701a7fb4e031cda6eb5a` — دمج PR #60 (إصلاح stale SAF index وإظهار نتيجة المسح).
- **PR #60 مدمج:** CI PR [47665980809](https://github.com/SACM871/SAMASSVOD/actions/runs/47665980809) — success في Android Lint وUnit Tests وDebug APK؛ CI main بعد الدمج [47682294833](https://github.com/SACM871/SAMASSVOD/actions/runs/47682294833) — success في Lint وUnit Tests وDebug APK وSigned Release APK.
- التغيير يزيل سجلات الفهرس القديمة داخل شجرة SAF المحددة فقط وبعد traversal مكتمل؛ الفشل أو الإلغاء يمنع التنظيف. أصبح null cursor خطأ صريحاً، وتعرض الواجهة نتيجة منفصلة للاكتمال/الفشل/الإلغاء.
- **إلغاء upload/download:** PR #58 اجتاز CI [47665820956](https://github.com/SACM871/SAMASSVOD/actions/runs/47665820956) لكنه أصبح غير قابل للدمج بعد تقدم main. نُقلت التغييرات إلى PR #70 المبني على main بعد PR #60؛ CI [47682648309](https://github.com/SACM871/SAMASSVOD/actions/runs/47682648309) كان قيد التنفيذ عند هذا التحديث. PR #69 فرع وسيط متجاوز. لا يُغلق #58/#69 قبل دمج البديل #70.
- **سجل تاريخي لمراجعة PR #61:** CI [47668285674](https://github.com/SACM871/SAMASSVOD/actions/runs/47668285674) كشف فشل Backup/Restore؛ عولجت الفجوة في PR #72، وقُبل تقرير AI-002 في PR #68.
- **الترتيب:** Prompt 12 ما زال مفتوحاً. لا يبدأ Prompt 13 قبل إغلاقه. QA جهاز SAF وOpenList الحي يبقى مؤجلاً إلى Prompt 17.


## تحديث الحالة بعد دمج PR #70 — 2026-12-06

- **آخر main:** `6285eb034e4d3b6eaa0a50d099bd70e3011afe8d` — PR #70 مدمج لإيقاف upload/download HTTP فعلياً عند الإلغاء.
- CI PR #70 [47682648309](https://github.com/SACM871/SAMASSVOD/actions/runs/47682648309) — success في Android Lint وUnit Tests وDebug APK؛ Signed Release skipped على PR.
- PR #58 وPR #69 أُغلقا باعتبارهما superseded بواسطة PR #70.
- CI main بعد PR #70 [47683384047](https://github.com/SACM871/SAMASSVOD/actions/runs/47683384047) كان قيد التنفيذ عند آخر تحديث.
- الإلغاء أصبح موصولاً بمسارات الرفع والتنزيل التفاعلية والاستعادة، لكن اختبار HTTP النشط المضاف يغطي التنزيل فقط؛ يلزم اختبار رفع نشط وQA على SAF/OpenList حي ضمن Prompt 17.
- هذه الحالة تاريخية قبل قبول AI-002 ودمج PR #72؛ Prompt 12 أُغلق برمجياً بعد نجاح CI PR وmain.


## تحديث تكامل Prompt 12 ومراجعة AI-002 — 2026-12-06

- **AI-002:** التقرير في PR #68 قُبل من ChatGPT الرئيسي ودُمج في main؛ القبول يخص التقرير وليس اعتماد كود Prompt 12.
- **PR #72:** فرع تكامل جديد مبني على main بعد PR #60 و#70، ويجمع تغييرات PR #61 مع إصلاح F-01–F-04 وتحديثات الإلغاء والاختبارات. الرابط: https://github.com/SACM871/SAMASSVOD/pull/72
- CI على head `8c865ed351ad2b838ffd17e38e3810fbb8b1b66b` أكمل Android Lint وبناء Debug لكنه فشل في اختبار واحد من 165: اختبار إلغاء mutation النشط لم يصل إلى الخادم بسبب استدعاء Android AppLog في JVM test. عُدّل الاختبار إلى اختبار Connection.request مباشرة.
- أحدث head: `b541823973e13a66d2203add395f4c97a56749a6`; CI [47688011855](https://github.com/SACM871/SAMASSVOD/actions/runs/47688011855) قيد التنفيذ. لا دمج قبل نجاحه ومراجعة diff النهائية.
- PR #61 الأصلي لا يزال مفتوحاً؛ سيغلق كـ superseded فقط بعد نجاح ودمج PR #72.
- Prompt 12 لم يُغلق بعد؛ Prompt 13 ما زال محجوباً. اختبارات الجهاز وOpenList الحي تظل ضمن Prompt 17.


## إغلاق تنفيذ Prompt 12 — 2026-12-06

- **PR #72 مدمج:** commit `2e6d7a9b6c32a5b89d7a0800206fce2c97336222`، بعد نجاح CI PR [47688011855](https://github.com/SACM871/SAMASSVOD/actions/runs/47688011855) في Android Lint وUnit Tests وDebug APK.
- **PR #61 مغلق:** superseded بواسطة PR #72 بعد دمج التكامل على أحدث main.
- **AI-002 مكتمل ومقبول:** تقرير المراجعة المستقلة مدمج في PR #68.
- **تغييرات Prompt 12:** قواعد التنظيم والـ priority، محرك مستقل، preflight للتعارضات، منع تكرار المعاينة، إلغاء معاينة OpenList النشطة، عرض جميع المسارات والتعارضات، نتائج لكل عنصر، Backup/Restore لنتائج القواعد، وإلغاء HTTP في same-server/cross-server bulk transfers.
- **قاعدة البيانات:** SQLite schema version 20، إضافة automation_rule_item_results مع migration 19→20 واستعادة بيانات النتائج من snapshot.
- **CI main بعد الدمج:** run [47688559498](https://github.com/SACM871/SAMASSVOD/actions/runs/47688559498) — success، ويشمل Signed Release APK.
- **الحدود:** لا يوجد UI instrumentation أو QA جهاز/OpenList حي لهذه الميزات حتى الآن؛ هذه تبقى ضمن Prompt 17. لا يتم الادعاء بأن الاختبارات الآلية تثبت سلوك SAF/OpenList على جهاز حقيقي.
- **المرحلة التالية:** Prompt 12 منجز برمجياً وCI على PR ناجح؛ يبدأ Prompt 13 بعد نجاح CI على main.


## قرار المالك: إيقاف وتأجيل Android Instrumentation وخطة إغلاق Prompts 0–16 — 2026-12-07

- بناءً على طلب المالك، أُوقف العمل الحالي على Android Instrumentation/Emulator، وأُغلق PR #82 دون دمج. الفرع محفوظ للمراجعة المستقبلية.
- آخر HEAD للاختبار: `8121314e4a58b7071686fb60f57b045c8aacdcbe`. آخر CI run [47804479546](https://github.com/SACM871/SAMASSVOD/actions/runs/47804479546) انتهى `completed / cancelled` بعد إغلاق PR. لا توجد نتيجة اختبار Instrumentation؛ الحالة `DEFERRED / NOT_RUN` وليست PASS أو FAIL.
- لا يُعاد تشغيل Emulator CI ولا اختبار الهاتف الحقيقي الآن. كلاهما مع OpenList/SAF live QA يؤجل إلى آخر مرحلة مباشرة قبل Prompt 17.
- PR #80 الخاص بـ Settings ما زال مفتوحاً وغير مدمج؛ آخر HEAD معروف `8c3d08aa76ac2f0a14310d9a1c9d014f7ebedac7` وCI [47790313469](https://github.com/SACM871/SAMASSVOD/actions/runs/47790313469) نجح في Lint وUnit Tests وDebug APK ورفع Artifacts.
- تم اعتماد خطة عشر مهام موزعة بالتساوي بين سالم وعلي، موثقة في `docs/PRE_PROMPT_17_REMAINING_WORK_PLAN_AR.md` وملحق 15 في `docs/AI_WORK_ASSIGNMENTS.md`.
- لا يبدأ Prompt 17 قبل إغلاق كل فجوات Prompts 0–16، ومراجعة diff والاختبارات وCI والتوثيق على آخر commit لكل مهمة، ثم إجراء تدقيق مطابقة مستقل.


## تحديث حالة التكليفات AI-007 إلى AI-015 — 2026-12-07

- **AI-007 / Prompt 16 Settings — ACCEPTED تنفيذياً:** PR #80 مفتوح وغير مدمج. إصلاح اختبار دورة الحياة موثق؛ CI [47811284034](https://github.com/SACM871/SAMASSVOD/actions/runs/47811284034) نجح على رأس الكود: 196 اختباراً، 0 فشل، 0 skipped، مع Lint وDebug APK. CI للرأس التوثيقي الأخير [47812207974](https://github.com/SACM871/SAMASSVOD/actions/runs/47812207974) نجح أيضاً. لا يشمل ذلك QA جهاز/OpenList حي.
- **AI-012 / Prompt 0 MainActivity extraction — SELF-REVIEW + ALI REVIEW COMPLETE:** PR #84 مفتوح Draft وغير مدمج. CI [47809682102](https://github.com/SACM871/SAMASSVOD/actions/runs/47809682102) success؛ مراجعة علي المستقلة في Issue #77 comment 7480997213 لم تسجل ملاحظة مانعة.
- **AI-013 / Prompt 0 Lint — CODE + CI + ALI REVIEW COMPLETE:** PR #85 مفتوح Draft وغير مدمج. SARIF: 90 warnings → 82 warnings، 0 errors؛ RtlHardcoded من 14 إلى 6. CI النهائي [47812420629](https://github.com/SACM871/SAMASSVOD/actions/runs/47812420629) success، 180 اختباراً، 0 فشل، 0 skipped؛ مراجعة علي المستقلة comment 7480997213 دون مانع.
- **AI-014 / Prompt 2 File Manager — CORRECTIVE REVIEW IN PROGRESS:** PR #86 مفتوح Draft وغير مدمج. أول رأس كود/اختبارات [47812927353](https://github.com/SACM871/SAMASSVOD/actions/runs/47812927353) نجح (186/0/0)، لكن علي اكتشف مانعاً: تحميل الصفحة الثانية بعد البحث النصي كان محجوباً، كما لم يكن HTTP search يلغى فعلياً. تم إصلاح gate وإضافة cancellation عبر OpenListApi/Repository واختبار HTTP cancellation. CI على الرأس المعدل [47814716243](https://github.com/SACM871/SAMASSVOD/actions/runs/47814716243) جارٍ؛ مراجعة علي الثانية مطلوبة قبل القبول.
- **AI-015 / Prompts 3–4 Duplicate/Operations — CODE + INITIAL CI PASS:** PR #87 مفتوح Draft وغير مدمج. أضيف منع تكرار retry المتزامن وحماية إلغاء FutureTask قبل البدء واختبارات partial progress/active cancel/idempotent retry. CI على رأس الكود [47813800418](https://github.com/SACM871/SAMASSVOD/actions/runs/47813800418) success، 183 اختباراً، 0 فشل، 0 skipped؛ CI للرأس التوثيقي [47814879310](https://github.com/SACM871/SAMASSVOD/actions/runs/47814879310) جارٍ. مراجعة علي المستقلة مطلوبة.
- **الدمج:** لا PR من هذه المجموعة دُمج في هذا التحديث. لا تعديل مباشر على main.
- **الاختبارات المؤجلة:** Android Instrumentation/Emulator وQA الهاتف الحقيقي وOpenList/SAF live تظل DEFERRED / NOT_RUN حتى المرحلة النهائية قبل Prompt 17.
- **Prompt 17:** لم يبدأ. إنهاء التكليفات العشر وحده لا يكفي؛ يجب إغلاق كل فجوات المطابقة في Prompts 0–16 أولاً.


## تحديث متابعة إضافي — 2026-12-07 (بعد AI-014 corrective CI وبدء AI-016)

- **AI-014 / PR #86:** الكود المصحح اجتاز CI [47816685050](https://github.com/SACM871/SAMASSVOD/actions/runs/47816685050) على `ec8333ee401ac506bfd68e9787d623ff14ef264c`، ثم اجتاز CI الرأس التوثيقي الأخير [47818666851](https://github.com/SACM871/SAMASSVOD/actions/runs/47818666851) على `e6c16f5bb7be727174920481e3da34ec338a1b58`. مراجعة علي المستقلة الثانية ما زالت مطلوبة؛ لذلك الحالة CI PASS / REVIEW PENDING / NOT ACCEPTED.
- **AI-015 / PR #87:** CI الكود 183/0/0، وCI الرأس التوثيقي [47814879310](https://github.com/SACM871/SAMASSVOD/actions/runs/47814879310) success. مراجعة علي المستقلة لم تصل بعد؛ غير مقبول حالياً.
- **AI-016 / PR #88:** تدقيق Prompts 6–11 موثق في `docs/ai-reports/salem/AI-016-audit.md`. CI [47819201673](https://github.com/SACM871/SAMASSVOD/actions/runs/47819201673) success. PR توثيقي Draft ومفتوح.
- **AI-016 / PR #89:** أول شريحة تنفيذية لـ Prompt 7 تضيف `OfflineIndexFreshnessPolicy` وست حالات freshness مع 11 اختبار JVM. لم تربط بعد بواجهة MainActivity لتجنب تداخل الملكية مع PR #86. أحدث CI على الرأس الحالي [47819673647](https://github.com/SACM871/SAMASSVOD/actions/runs/47819673647) قيد التنفيذ عند آخر تحديث؛ لا قبول حتى ينجح CI وتكتمل مراجعة النطاق.
- **AI-008 / Prompt 13:** أُرسل التكليف إلى علي، ولم يصل بعد تأكيد فرع/PR أو حالة التنفيذ.
- **الدمج والاختبارات المؤجلة:** لا دمج إلى main. Android Instrumentation/Emulator وQA الهاتف وOpenList/SAF live تبقى DEFERRED / NOT_RUN إلى المرحلة النهائية. Prompt 17 لم يبدأ.


## تصحيح الحالة بعد فتح AI-008 ورفع اختبارات P7 — 2026-12-07

- **AI-008 / Prompt 13:** علي فتح PR #90 على الفرع `ai/ali/prompt-13-transfer-edge-cases`. أول CI [47820232901](https://github.com/SACM871/SAMASSVOD/actions/runs/47820232901) فشل في Kotlin compile بسبب public methods تكشف internal type `TransferConflictDecision` في `CrossAccountTransfer.kt` سطرَي 15 و18. أرسلت لعلي الخطأ الدقيق، إضافة إلى ملاحظتي المراجعة: الاحتفاظ بنسخة الوجهة القديمة عند partial replacement، وتنظيف/توصيف upload الجزئي. لا قبول حتى إصلاحها وCI ومراجعة سالم.
- **AI-016 / PR #89:** اتسع التنفيذ إلى 11 اختبار سياسة JVM + 3 اختبارات Robolectric لقراءة سجل الفهرسة الناجحة لكل حساب دون migration. أحدث رأس `d7ad91ed633d604fc022b0f269b4eaa29322225e`؛ CI [47820193877](https://github.com/SACM871/SAMASSVOD/actions/runs/47820193877) قيد التنفيذ. السياسة لم تُربط بالواجهة بعد لتجنب التداخل مع PR #86.
- **AI-016 / PR #88:** تدقيق Prompts 6–11؛ CI [47819201673](https://github.com/SACM871/SAMASSVOD/actions/runs/47819201673) success.
- **AI-014 / PR #86:** code CI [47816685050](https://github.com/SACM871/SAMASSVOD/actions/runs/47816685050) وlatest report-head CI [47818666851](https://github.com/SACM871/SAMASSVOD/actions/runs/47818666851) success؛ المراجعة المستقلة الثانية من علي لا تزال مطلوبة.
- **AI-015 / PR #87:** CI success؛ مراجعة علي المستقلة لم تصل.
- لا merge إلى main. الاختبارات الواقعية/Instrumentation/SAF/OpenList تبقى مؤجلة إلى Prompt 17.


## تحديث قرار القبول ومراجعة AI-008 — 2026-12-07

- **AI-014 / PR #86 — ACCEPTED BY SALEM (implementation + automated validation):** علي أنهى إعادة المراجعة المستقلة COMMENT #6221213194 دون مانع. CI الكود [47816685050](https://github.com/SACM871/SAMASSVOD/actions/runs/47816685050) وCI الرأس التوثيقي [47818666851](https://github.com/SACM871/SAMASSVOD/actions/runs/47818666851) success. PR مفتوح Draft وغير مدمج؛ OpenList live وEmulator/Instrumentation والهاتف الحقيقي مؤجلة، لذلك لا يعني قبول QA الجهاز.
- **AI-016 / PR #89 — CODE + CI PASS:** سياسة حالات Offline Index وDB query per-account. CI [47820193877](https://github.com/SACM871/SAMASSVOD/actions/runs/47820193877) success؛ 194 اختباراً، 0 فشل، 0 skipped، وDebug APK/artifact. لا تزال UI integration مع MainActivity متبقية.
- **AI-016 / PR #88 — AUDIT CI PASS:** CI [47821276933](https://github.com/SACM871/SAMASSVOD/actions/runs/47821276933) success. التدقيق أكد فجوات Movies/Series UI وحساب Analytics على UI thread، إضافة إلى stale-index.
- **AI-015 / PR #87 — CORRECTIVE FIX CI PENDING:** عالج سالم ملاحظتي علي: status دائم `Retried` بعد نجاح retry مع تحديث ذري للعمليتين، وإزالة retry guard حتى إذا فشل recovery resolver. CI الرأس `feca9d8...` [47821927066](https://github.com/SACM871/SAMASSVOD/actions/runs/47821927066) قيد التنفيذ؛ إعادة مراجعة علي مطلوبة.
- **AI-008 / PR #90 — REVIEW BLOCKED:** Ali fixed public/internal visibility. CI [47821229689](https://github.com/SACM871/SAMASSVOD/actions/runs/47821229689) failed in test compilation due Kotlin ConcurrentHashMap `contains()` warning at `CrossAccountTransferSafetyTest.kt:197`; also two safety findings remain unresolved: partial directory replacement deletes old backup, and first-time partial uploads need cleanup/explicit handling.
- لا دمج إلى main. Prompt 17 لم يبدأ. QA الحي/الجهاز/Instrumentation مؤجل للمرحلة النهائية.


## تحديث متابعة أخير — 2026-12-07

- **AI-015 / PR #87:** أضيفت معالجة ملاحظتي علي: بعد نجاح retry يُسجل الأصل `Retried` ذرياً مع مهمة retry، ويُحفظ هذا بعد إعادة تشغيل التطبيق؛ `canRetry()` لا يسمح بإعادة المحاولة إلا لحالة Failed/Cancelled، ويعالج استثناء recovery resolver دون تسريب guard أو إسقاط واجهة Retry. CI latest-head [47822405356](https://github.com/SACM871/SAMASSVOD/actions/runs/47822405356) قيد التنفيذ؛ إعادة مراجعة علي مطلوبة.
- **AI-008 / PR #90:** علي أصلح compile visibility وKotlin ConcurrentHashMap.contains warning، وأضاف rollback للوجهة القديمة عند partial directory replacement، وإظهار PARTIAL/CANCELLED عند upload غير مكتمل مع بقاء المصدر، واختبارات لذلك، ومقارنة hash عند توفره. CI latest-head [47822533271](https://github.com/SACM871/SAMASSVOD/actions/runs/47822533271) قيد التنفيذ. بقيت ملاحظة مراجعة عن مقارنة hash algorithms المشتركة إذا كانت مجموعة الخوارزميات مختلفة؛ لا قبول حتى حسمها ونجاح CI ومراجعة سالم.
- **AI-014 / PR #86:** Accepted by Salem بعد Ali second review؛ PR مفتوح غير مدمج.
- **AI-016 / PR #89:** CI success [47820193877](https://github.com/SACM871/SAMASSVOD/actions/runs/47820193877)، 194/0/0؛ الواجهة ما زالت غير مربوطة.
- **AI-016 / PR #88:** CI success [47821276933](https://github.com/SACM871/SAMASSVOD/actions/runs/47821276933)، وثق فجوات P9 وP10.
- لا merge إلى main؛ لا Emulator/Instrumentation أو OpenList/SAF live أو جهاز حقيقي قبل QA النهائي.
