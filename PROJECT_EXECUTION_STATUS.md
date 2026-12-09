# مرجع تشغيلي حالي — 2026-12-09

**المستودع المعتمد:** `vbv83557-arch/SAMASSVOD` — https://github.com/vbv83557-arch/SAMASSVOD  
**قناة التنسيق:** https://github.com/vbv83557-arch/SAMASSVOD/issues/77  
**main عند إعداد هذا الملحق:** `7912ac24c87f084a723353a4fd11c0f4c5e85a50`  
**CI main:** [48287767152](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48287767152) — SUCCESS.

هذا الملحق يحدد المستودع التشغيلي الحالي فقط. الأقسام الأقدم أدناه لقطات زمنية تاريخية، وبعضها يحتوي روابط `SACM871/SAMASSVOD` لأنها كانت وجهة الأحداث وقت تسجيلها. تُحفظ هذه الروابط ولا تُعامل كروابط تشغيلية جديدة. جميع التكليفات والروابط الجديدة تستخدم `vbv83557-arch/SAMASSVOD`.

---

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

## توثيق متطلبات الميزات التطويرية المستقبلية — 2026-12-07

- أُنشئت [مواصفات الميزات التطويرية المستقبلية](docs/FUTURE_PRODUCT_FEATURES_SPEC_AR.md) لتثبيت طلبات مالك المشروع ومنع ضياعها.
- شملت: مكتبة موحدة ومكتبات فرعية حسب مصادر OpenList، اكتشاف المصدر تلقائياً مع مراجعة/تعديل المستخدم، TMDB، حفظ البيانات والصور محلياً والعمل دون إنترنت، نسخ كامل/تزايدي واستعادة، مركز إدارة OpenList ولوحة إحصاءات فعلية، Developer Mode والسجلات ومركز المشكلات وTest Center.
- **الحالة:** موثقة؛ التنفيذ الكامل مؤجل لما بعد إغلاق ومراجعة Prompts 0–16 وQA النهائي للنطاق الحالي. لا تُحسب هذه الميزات منفذة بمجرد توثيقها.
- **قرارات المالك:** مكتبة موحدة مع مكتبات فرعية لكل مصدر؛ اكتشاف تلقائي مع مراجعة المستخدم وتعديله. بيانات TMDB والصور تحفظ محلياً، لكن ملفات الفيديو تبقى على OpenList/التخزين المحلي الفعلي.
- README الرئيسي وفهرس docs وخارطة الطريق تشير إلى الوثيقة الجديدة. التغيير توثيقي فقط ولا يعدّل كود التطبيق أو قاعدة البيانات أو `main`.

## تحديث تشغيلي موحد — 2026-12-07 (بعد PR #89)

> هذا الملحق هو الحالة الأحدث ويعلو على أي وصف تاريخي أقدم في هذا الملف. لا تساوي عبارة «مُدمج» اكتمال Prompt بكامل معايير القبول؛ الإغلاق النهائي يتطلب الاختبارات المناسبة، ومراجعة الأدلة، وQA الواقعي حيث ينطبق.

- آخر commit على `main`: `060c693d93664804377dd6a2edd4e89d243efb95` (دمج PR #89 — Offline Index freshness).
- CI على `main` بعد PR #89: [47871918046](https://github.com/SACM871/SAMASSVOD/actions/runs/47871918046) — **success**.
- PRs المدمجة حديثاً: #84 (استخراج LogEntryFilter واختباراته)، #85 (إصلاح RTL lint)، #87 (Duplicate Finder وOperations Center hardening)، #88 (تدقيق Prompts 6–11)، #89 (حالات حداثة Offline Index)، #90 (حالات Rename/Copy/Move)، #96 (مواصفات الميزات المستقبلية). راجع كل PR لمعرفة حدود ما أُنجز؛ لا يعني دمج تقرير تدقيق أن كل متطلبات Prompt نُفذت.
- Prompt 0: أساس هندسي وتعديلات فصل محدودة مدمجة؛ ما زال فصل MainActivity والتدقيق النهائي للتوافق/الأداء وQA الجهاز ضمن المتبقي.
- Prompts 3 و4 و7 و12 و13: توجد أعمال برمجية أساسية مدمجة واختبارات CI، لكنها ليست إغلاقاً نهائياً شاملاً؛ تبقى اختبارات OpenList/SAF والجهاز ضمن Prompt 17.
- PR #93 Analytics، #80 Settings، #86 File Manager: مفتوحة وتحتاج إعادة فحص أحدث head/base وCI وقابلية الدمج بعد تحديث main.
- PR #91 Favorites/Recent: اختبارات DB موجودة، لكن تغطية UI البحث/الفرز وحالات الملف المنقول/المحذوف وفتح المسار تحتاج استكمالاً.
- PR #92 Help Center: ما زال Draft؛ أحدث إصلاح RTL/CI يجب التحقق منه على head الحالي قبل القبول.
- PR #94 Movies & Series: لا يُقبل قبل إصلاح فشل Kotlin compilation السابق وإعادة CI على head الإصلاح ومراجعة النتائج.
- PR #83 وثائق خطة التنفيذ: لا تدمج قبل حل التعارض وإعادة CI.
- AI-006 instrumentation/emulator: **DEFERRED / NOT_RUN** بقرار المالك. لا تعِد تشغيل اختبارات emulator/instrumentation الآن؛ تُنفذ في Prompt 17. كذلك OpenList live وSAF والجهاز الحقيقي مؤجلة إلى QA النهائي.
- الميزات المستقبلية في [FUTURE_PRODUCT_FEATURES_SPEC_AR.md](docs/FUTURE_PRODUCT_FEATURES_SPEC_AR.md) موثقة فقط وليست ضمن التنفيذ الجاري.

### تصنيف Prompts 0–17

| Prompt | الحالة الدقيقة في هذه اللقطة |
|---|---|
| 0 | أساس مدمج جزئياً؛ استخراج معماري وتدقيق جودة وQA نهائي متبقٍ |
| 1 | Dashboard موجودة؛ اختبارات واجهة/حالات وانحدار متبقية ضمن AI-011 ثم QA النهائي |
| 2 | File Manager موجود؛ PR #86 مفتوح، وpagination/live QA متبقي |
| 3 | أساس Duplicate Finder وتحسينات الحماية مدمجة؛ حذف حي آمن مؤجل لـ17 |
| 4 | Operations Center وتحسينات الاستعادة/retry مدمجة؛ process-death/live QA مؤجل لـ17 |
| 5 | More والتنقل موجودان؛ اختبارات إضافية ضمن AI-011 وQA النهائي |
| 6 | Scan/Backup أساس موجود؛ تغطية SAF ودورة جهاز/خادم حية متبقية |
| 7 | Offline Index freshness مدمج في #89؛ أداء/حجم كبير وQA حي متبقٍ |
| 8 | Backup/Restore موجود؛ استعادة جهاز وترقية فعلية واختبار SAF متبقية |
| 9 | أساس مكتبة VOD في PR #94 غير مدمج بعد؛ إصلاح البناء والمراجعة ثم QA الوسائط |
| 10 | تحسين Analytics في PR #93 مفتوح؛ CI/دمج واختبارات واجهة متبقية |
| 11 | عزل ومقارنة الحسابات فيهما أعمال مدمجة؛ استكمال تدقيق/اختبارات UI وQA حي |
| 12 | محرك وقواعد التنظيم الأساسية مدمجة؛ بعض QA الواقعي مؤجل لـ17 |
| 13 | Rename/Copy/Move الأساسي وتحسينات الحواف مدمجة؛ QA حي شامل مؤجل لـ17 |
| 14 | PR #91 مفتوح؛ اختبارات UI وحالات moved/deleted تحتاج استكمالاً |
| 15 | PR #92 مفتوح؛ فشل RTL السابق يحتاج إثبات إصلاح CI ومراجعة المحتوى والتنقل |
| 16 | PR #80 مفتوح؛ استكمال المتطلبات والدمج والتحقق |
| 17 | لم يبدأ؛ مرحلة التكامل والاختبارات النهائية وإصدار APK بعد إغلاق 0–16 |

**قاعدة العد:** لا نعلن أي Prompt «مكتمل بالكامل» لمجرد دمج جزء منه أو نجاح CI. استخدم حالات IMPLEMENTED / PARTIAL / BLOCKED / DEFERRED / VERIFIED مع دليل محدد لكل معيار.


## أحدث تحديث تشغيلي — 2026-12-09 (بعد دمج PR #125)

> هذا الملحق هو الحالة التشغيلية الأحدث ويعلو على اللقطات التاريخية السابقة في هذا الملف.

- **آخر main:** `6860614ff9e7e2fda201aa5d4310609c935e4375` — دمج اختبارات AI-017 عبر PR #125.
- **CI على main بعد الدمج:** [48263147169](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48263147169) — SUCCESS؛ Android Lint وUnit/Robolectric وDebug APK وSigned Release APK ورفع artifacts.
- Artifacts: Debug ID `16264465924` (3,829,746 bytes)، Release ID `16263623975` (2,658,054 bytes).
- **PR #125 مدمج:** اختبار-only على `RemoteListingPresentationEdgeTest.kt`: empty directory، حدود large-directory لأحجام 50/100/200، رسائل العدد ar/en، والتمييز بين HTTP 401 و403. exact PR HEAD `efef56dde03d730d205a10f174338ec625b90d71`، CI [48262155170](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48262155170) — Lint/Unit/Debug/artifact PASS.
- **PR #120 مغلق كـ superseded بواسطة #125**؛ الفرع والـ commits التاريخية محفوظة. دمج هذه الشريحة لا يغلق Prompt 2 بالكامل ولا يثبت QA OpenList/SAF الحي.
- **AI-018 / PR #124:** ما زال Draft/Open وCHANGES_REQUIRED، HEAD `d155107697a0bda58c8204341ecb206c52a8eae5` على base `23380e158b9a79eb0f985449b402299584dfb9a0`. CI [48257988072](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48257988072) نفذ lint وUnit Tests؛ 309 tests completed / 2 failed في AtomicBackupFileWriterTest (السطور 39 و66 عند assertThrows). Debug APK أُنشئ ورُفع لكن run فشل بسبب الاختبارات. لا تعتبره فشل بنية تحتية أو PASS.
- متبقي AI-018: إصلاح حقن فشل الكتابة والاختبارين، إظهار partial scan في MainActivity ar/en واختبار الحالات الأربع، منع تجميع كامل أبناء مجلد SAF في List (streaming)، اختبار فشل promotion/rename، اختبار ScheduledBackupService، وتحديد أن remote checkpoint tests الحالية DB-level وليست end-to-end scanner resume.
- **PR #91 / AI-009:** مفتوح على قاعدة قديمة `37cc5d06b3c53fda67fa376aaf438b93b57763ed`؛ المقارنة مع main الحالية diverged 8 ahead / 8 behind. أحدث run `48015001850` انتهى قبل steps (لا يثبت فشل كود ولا نجاحه). الاختبارات الثمانية DB-only ولا تغلق متطلبات UI في Prompt 14.
- **PR #99 / AI-011:** مفتوح على قاعدة `37cc5d06b3c53fda67fa376aaf438b93b57763ed`؛ 20 ahead / 8 behind. أحدث run `48014995198` انتهى قبل steps. التقرير ما زال في المسار التاريخي المتوقف secondary-chatgpt ويجب نقله إلى ali مع الحفاظ على السجل.
- **PR #122:** توثيق Draft على base قديم `e55083a6ecc9b779c1acdd81cc367c14a1578be3` ومحتواه لا يعكس PR #125 ونتيجة #124 الجديدة؛ لا يدمج كما هو.
- **PR #113 و#71 و#83:** فروع توثيق قديمة ومتباعدة عن main؛ تبقى محفوظة إلى أن يستبدلها تحديث توثيق current-main موحد.
- **PR #119:** مغلق وغير مدمج؛ لا يوجد تعارض نشط يمنع تعديل MainActivity بعد إعادة فحص main.
- **Prompt 17:** لم يبدأ. هاتف حقيقي وSAF حي وOpenList live وترقية/استعادة على جهاز فعلي تبقى DEFERRED / NOT_RUN. لا تعتبر CI أو Robolectric بديلاً عنها.

### ترتيب المتابعة

1. انتظار علي لإصلاح AI-018 وإعادة CI على exact HEAD؛ ثم مراجعة diff والكود والاختبارات مستقلاً.
2. تسوية PR #91 و#99 على main الحالي دون تعديل فروع علي مباشرة أو حذف تاريخها.
3. استبدال PRs التوثيق المتقادمة بتحديث current-main موحد، ثم إغلاق القديمة كـ superseded بعد الدمج.
4. لا يبدأ Prompt 17 قبل إغلاق Prompts 0–16 ومعاييرها، مع إبقاء اختبارات الجهاز/الخادم الحية موثقة كمتبقية.


## تصحيح الحالة بعد تحديث علي لـ AI-018 — 2026-12-09 (لقطة 09:05 UTC)

هذا الملحق أحدث من لقطة 08:57 السابقة أعلاه، ويعلو عليها عند التعارض:

- main لا يزال عند 6860614ff9e7e2fda201aa5d4310609c935e4375، وCI main 48263147169 SUCCESS.
- PR #124 / AI-018: HEAD الحالي 013744ac3a52dc4e021a04034f13963e9266d823، والـ base هو main الحالي 6860614ff9e7e2fda201aa5d4310609c935e4375، الحالة Draft/Open وCHANGES_REQUIRED.
- التقدم في HEAD الجديد: BackupOutput injection seam واختبارات partial write، اختبار فشل promotion، وSAF cursor streaming عبر forEachChild مع cancellation وclose.
- CI على هذا HEAD، run 48266500079، انتهى cancelled أثناء Android Lint؛ Unit/Robolectric لم تبدأ. لا يصنف فشل كود ولا PASS.
- ما زال مطلوباً: partial-result UI في MainActivity ar/en؛ اختبارات mapping لحالات success/error/cancelled/partial بما فيها error + unreadableCount؛ اختبار يثبت أن ScheduledBackupService لا يسجل backup قبل اكتمال التحقق والكتابة؛ تحديث تقرير علي برقم base/head/CI الحالي؛ ثم CI أخضر على exact final HEAD.
- PR #119 مغلق وغير مدمج، لذلك لم يعد سبباً لتأجيل تعديل MainActivity.
- PR #91 و#99 ما زالا على base قديم 37cc5d06b3c53fda67fa376aaf438b93b57763ed، والـ PR metadata يظهر mergeable=false؛ لم يتم اعتماد أو دمج أي منهما.
- PR #126 توثيق فقط؛ CI 48265242116 SUCCESS في Android Lint وUnit/Robolectric وDebug APK/artifact upload، Signed Release skipped بسبب طبيعة PR التوثيقي. HEAD 841212c7751b63db49f84dcc18521fbb9f41999d؛ يحتاج إعادة تحديث هذه اللقطة ثم CI جديد قبل الدمج.

### الإجراء التالي
1. علي يكمل AI-018 على فرعه الحالي ويعيد CI.
2. سالم يراجع exact final diff/CI ويفصل قبول AI-018 عن قبول Prompt 6 كاملاً.
3. تسوية #91 و#99 على current main مع الحفاظ على الملكية التاريخية للفروع.
4. تحديث ودمج توثيق current-main ثم إغلاق نسخ التوثيق المتقادمة بعد التأكد من عدم وجود محتوى فريد غير منقول.



## متابعة المراجعة المستقلة — 2026-12-09 (الحالة بعد إعادة الفحص)

هذه اللقطة هي المرجع الأحدث بعد إعادة قراءة الفروع وPRs وCI على GitHub:

- **main:** آخر commit مؤكد ما زال `6860614ff9e7e2fda201aa5d4310609c935e4375`. CI main [48263147169](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48263147169) — SUCCESS في Android Lint وUnit/Robolectric وDebug APK وSigned Release APK.
- **AI-018 / PR #124:** Draft/Open، HEAD `4a5c71b6fdf2d14dbe1f2b8ae33e2b93d63b74c3`، base main أعلاه. CI [48269240991](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48269240991) — SUCCESS على هذا HEAD، لكنه لا يحتوي الاختبار المركب المطلوب. `LocalScanResultPresenterTest` ما زال يختبر error/cancelled/unreadableCount بصورة منفصلة ولا يجمع `cancelled=true + error="Provider failed" + unreadableCount=2`. كذلك `ScanEngine.walk()` يستدعي traversal للمجلد الابن داخل callback بينما Cursor الأب مفتوح؛ يلزم traversal iterative أو تأجيل معالجة المجلدات الفرعية حتى إغلاق Cursor الأب، مع الحفاظ على streaming للملفات واختبار عمق/cancellation. الحالة: CHANGES_REQUIRED.
- **AI-019 / PR #127:** Draft/Open، HEAD `01bff4c0b0d5b4296fa4e59916e68ba5b2067544`. CI [48275336202](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48275336202) — SUCCESS على exact HEAD؛ Android Lint وUnit/Robolectric وDebug APK/artifact upload نجحت، وSigned Release skipped في pull_request. لا يعني ذلك قبول المهمة: لا تزال عمليات `insertWithOnConflict` في `replaceBackupCollections()` و`restoreSnapshot()` غير مفحوصة في مجموعات منها favorites/recent/remote_inventory/automation_rule_item_results/fingerprints. يلزم تمييز تعارضات IGNORE المتوقعة عن فشل الكتابة الحقيقي، وإضافة fault-injection tests لمسارات غير مغطاة، واختبار rollback لإعدادات التطبيق وincremental baseline. الحالة: CHANGES_REQUIRED / UNDER_PRIMARY_REVIEW.
- **PR #91 و#99:** ما زالا على base أقدم `37cc5d06b3c53fda67fa376aaf438b93b57763ed`، وتقارير CI الحالية قديمة بالنسبة إلى main. لا تُغلق أو تحذف؛ يلزم تحديثهما إلى main بعد استقرار الأعمال ذات الأولوية ومراجعة التغييرات الفريدة.
- **PR #126:** هذا التحديث التوثيقي ما زال مفتوحاً؛ يجب انتظار CI على HEAD النهائي بعد هذا التحديث قبل طلب الدمج.
- **PR #122/#113/#83/#71:** تبقى محفوظة حتى مقارنة محتواها الفريد وتسوية التوثيق؛ لا تغلق لمجرد تباعد الفروع.
- **Prompt 17:** لم يبدأ. هاتف فعلي وSAF provider حي وOpenList live والترقية/الاستعادة على جهاز فعلي تبقى DEFERRED / NOT_RUN.

### ترتيب الإغلاق

1. علي يصلح AI-018 أولاً ويقدم combined-state test واختبار traversal لا يفتح Cursors متداخلة، ثم CI على exact final HEAD.
2. بعد ذلك يعاد تفعيل AI-019 لإغلاق جميع مسارات insert الفاشلة واختبارات rollback/settings/baseline، ثم CI على exact final HEAD.
3. سالم يعيد المراجعة المستقلة لكل diff ونتيجة CI؛ لا قبول أو دمج اعتماداً على CI وحده.
4. بعد استقرار ذلك، تتم تسوية PR #91/#99 والوثائق القديمة مع الحفاظ على الاختبارات والتقارير والتاريخ.



## تصحيح متابعة AI-018 — 2026-12-09 (بعد الإصلاح التكراري)

- PR #124 الحالي HEAD `5a3176f891d877d41b329ded2714f867024cbff9` على main `6860614ff9e7e2fda201aa5d4310609c935e4375`.
- CI [48278297997](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48278297997) — SUCCESS على exact HEAD: Android Lint، Unit/Robolectric، Debug APK وartifact upload. Artifact ID `16269384443`. Signed Release skipped في pull_request.
- راجعت الكود: traversal iterative مع عدم تداخل Cursors، اختبار depth 1,200، cancellation للـ queued directories، combined-state presenter test، atomic write/No space/promotion tests، وScheduledBackupService ordering tests.
- المراجعة البرمجية لهذه الملاحظات ناجحة مبدئياً. المتبقي لتسليم AI-018: تحديث تقرير علي بالـ SHA/run/artifact ثم CI جديد على exact report-bearing HEAD. لا ACCEPTED أو merge حتى هذا التحقق الأخير.
- AI-019/#127 يبقى CHANGES_REQUIRED / PAUSED على HEAD `01bff4c0b0d5b4296fa4e59916e68ba5b2067544`؛ CI [48275336202](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48275336202) SUCCESS لكن مراجعة restore insert paths وrollback settings/baseline لم تُغلق.
- PR #126 قبل هذا التحديث HEAD `f146875717d91e694ff6239e155d3b84abcf9fe1`، CI [48278613728](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48278613728) SUCCESS. هذا التحديث سيولد HEAD جديداً ويحتاج CI جديداً.



## أحدث متابعة سالم — 2026-12-09، بعد فحص PR #126

- **main:** آخر base مؤكد للـ PRs النشطة `6860614ff9e7e2fda201aa5d4310609c935e4375`. لم يظهر main commit أحدث في بيانات PRs الحالية.
- **AI-018 / #124:** HEAD `5a3176f891d877d41b329ded2714f867024cbff9`، CI `48278297997` SUCCESS على exact HEAD. راجع سالم الكود والاختبارات وأغلق ملاحظات combined-state وcursor lifecycle وatomic writer/ScheduledBackupService على مستوى الكود. المتبقي: تحديث تقرير علي بنتيجة CI/artifact ثم CI جديد على exact report-bearing HEAD. الحالة UNDER_PRIMARY_REVIEW، لا ACCEPTED.
- **AI-019 / #127:** HEAD `01bff4c0b0d5b4296fa4e59916e68ba5b2067544`؛ PAUSED / CHANGES_REQUIRED. أضيفت findings مستقلة: full restore يجب تحديث account_name/tier للحساب الموجود مع حفظ token المحلي، اختبار round-trip للـ account metadata، incremental restore يجب استبدال `automation_rule_item_results` دون stale rows، fault injection بعد تطبيق settings لإثبات rollback الفعلي لـ SharedPreferences وbaseline وDB، وفحص insert error paths. لا commits جديدة أو إعادة تفعيل قبل قرار سالم.
- **توثيق سالم / #126:** HEAD `d38281b28053a0b2429c2c844ac1eb4762363a9c`؛ CI `48283579735` ما زال IN_PROGRESS عند آخر تحقق، وSigned Release skipped في pull_request. لا دمج حتى مراجعة diff ونجاح CI على exact HEAD.
- **#91 و#99:** ما زالا PRs مفتوحة وفريدة؛ لا تغلقهما أو تعيد كتابة نطاقهما. يلزم التحقق من HEAD/CI ومزامنة current main بعد إغلاق AI-018.
- **#122 و#113 و#83 و#71:** احتفظ بمحتواها الفريد وسجلاتها التاريخية. لا إغلاق قبل مقارنة نهائية مع ما سيدخل main عبر #126 والوثائق الأخرى.
- **لا يوجد QA حي مثبت:** جهاز Android فعلي، SAF provider حقيقي، وOpenList live تبقى NOT_RUN حتى Prompt 17.



## أحدث حالة موحدة بعد PR #128 — 2026-12-09

- **آخر main:** `7912ac24c87f084a723353a4fd11c0f4c5e85a50`.
- **PR #126:** مدمج بالـ commit `87abeadfe35472e189c89063164918445b4e5706`. CI [48284585936](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48284585936) نجح على exact PR HEAD `519dfc222f098b41a09bb33f6663209c25c48d87` (Lint/Unit-Robolectric/Debug APK/artifact). Signed Release skipped.
- **PR #128:** مدمج بالـ commit أعلاه. CI [48286882357](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48286882357) نجح على exact PR HEAD `3007b601b2c7427fe80568c4d39223ca3b69fcda` (Lint/Unit-Robolectric/Debug APK/artifact). Signed Release skipped.
- لا يوجد run مستقل ظاهر على merge commit `7912ac24...`؛ لا نسجل post-merge main CI PASS.
- **AI-018/#124:** HEAD `5a3176f891d877d41b329ded2714f867024cbff9`; CI [48278297997](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48278297997) SUCCESS على exact HEAD. code review من سالم اجتاز الملاحظات الحالية. بقي تحديث تقرير علي بنتيجة CI/artifact ثم CI جديد على exact report-bearing HEAD. الحالة UNDER_PRIMARY_REVIEW، غير مقبول وغير مدمج.
- **AI-019/#127:** HEAD `01bff4c0b0d5b4296fa4e59916e68ba5b2067544`; PAUSED / CHANGES_REQUIRED. findings: account metadata replacement مع حفظ token، Incremental rule IDs/results، recent_files label/kind، insertWithOnConflict return-value failures، appVersion/compatibility، encrypted backup/wrong-password tests، rollback بعد settings apply. atomic baseline writer سيأتي من AI-018؛ لا تكرر تنفيذه.
- **#91:** 8 ahead / 9 behind current main عند آخر compare؛ CI القديم [48015001850](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48015001850) FAILURE على HEAD قديم.
- **#99:** 20 ahead / 9 behind current main؛ CI القديم [48014995198](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48014995198) FAILURE على HEAD قديم. كلا الاختبارين فريدان ولا يغلقان؛ يسوّيان بعد AI-018.
- **#122/#113/#83/#71:** تبقى مفتوحة لحفظ التاريخ حتى المقارنة النهائية. #126 غطى مسارات #122، و#128 حفظ نسختي خطة #113/#83 منفصلتين.
- QA الهاتف الحقيقي وSAF provider وOpenList live وexternal player وinstall/update تبقى NOT_RUN حتى Prompt 17.

## Latest verified operational status — 2026-12-09 (after AI-018 merge)

- **Current main:** `69452b7cb7910d7f64a606de5212f37616b71c10`.
- **Main CI:** [48300036401](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48300036401) — SUCCESS: Android Lint, Unit/Robolectric, Debug APK, Signed Release APK, and artifact uploads.
- **Main artifacts:** Debug `16282677598` (3,837,831 bytes; SHA-256 `bf0a1cb55c4c05aae15ae013d2727b58d365a22e5fc9c92d2a5588c980b5a7e4`); Release `16283465713` (2,663,328 bytes; SHA-256 `242a12e4234a072de9fbe87f49ac03451e181c383ffb5c6a23011b9ade552de2`).
- **AI-018 / Prompt 6 / PR #124:** ACCEPTED and merged at `69452b7cb7910d7f64a606de5212f37616b71c10`. Exact report-bearing PR HEAD `b23b014d110c5b220b1ccb02c39f741a449529f1`; CI [48298139712](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48298139712) SUCCESS (Lint, Unit/Robolectric, Debug APK/artifact). Artifact `16280083294`, 3,839,995 bytes, SHA-256 `78fa766b8e8c9b81ec29a695a92eb80a106248d5db21a02a42dc7db48971590f`. Signed Release was skipped on the PR; signed Release is verified separately by main CI above.
- Prompt 6 remains **PARTIAL**: remote scanner/service end-to-end resume and real-device/SAF/OpenList QA are not proven by this PR; live QA remains in Prompt 17.
- **AI-019 / Prompt 8 / PR #127:** reactivated as **ACTIVE / CHANGES_REQUIRED** after AI-018 acceptance. Ali owns branch `ai/ali/prompt-8-backup-restore-integrity`, current submitted HEAD `01bff4c0b0d5b4296fa4e59916e68ba5b2067544`, old base `6860614ff9e7e2fda201aa5d4310609c935e4375`. It is 9 commits ahead / 5 behind current main and must merge latest main after CI success; no rebase/force-push. Findings include account metadata/token preservation, automation rule IDs/results, recent_files label/kind, unchecked restore insert failures, manifest appVersion/compatibility, encrypted backup/wrong-password handling, and rollback after settings application.
- PR #91 and #99 remain open, unique Ali-owned test work awaiting current-main reconciliation after higher-priority backup/restore work. Preserve both branches and reports.
- Prompt 17 has **NOT STARTED**. No physical Android device, live SAF provider, live OpenList, upgrade/restore on a real device, or external-player QA is claimed.


## تحديث الحالة بعد مراجعة سالم المستقلة لـ AI-019 — 2026-12-09

- main: a239aa3371ba0298b01244200ac54d28776bd190؛ CI #48302932457 SUCCESS.
- AI-019 / PR #127: Draft/Open، الفرع ai/ali/prompt-8-backup-restore-integrity، exact report-bearing HEAD 7b4392130d92eabaa3a28fa312f5526093b4516a.
- CI #48309836708 SUCCESS على exact HEAD، artifact 16288766108 (3,848,354 bytes؛ SHA-256 a65a858cbcc2a3f7bbc488a014df4a923cdb293ae9dab7d8e4b3faf71d2c5331). Signed Release skipped on pull_request.
- قرار سالم: CHANGES_REQUIRED / UNDER_PRIMARY_REVIEW. Findings في PR comment 7553378671: (1) backup/restore لا يشمل جميع تفضيلات SettingsRepository؛ (2) rollback لا يزيل مفتاح whitelist أضافته النسخة إذا لم يكن موجوداً في snapshot السابق.
- التكليف التصحيحي لعلي على نفس الفرع/PR في Issue #77 comment 7553416178. لا يبدأ AI-020 قبل القبول والدمج.
- خالد (Manus) سلّم KH-001 الأمن في PR #132 وKH-002 اللغة/RTL في PR #133 كتقارير READ-ONLY؛ قبل سالم التقريرين ودُمجا. انظر التحديث اللاحق في هذا الملف.
- PR #91 و#99 والطلبات التوثيقية القديمة تبقى محفوظة ولا تُحذف؛ تراجع بعد AI-019 وفق ترتيب الخطة.
- Prompt 17 ما زال NOT STARTED؛ اختبار الهاتف وSAF/OpenList الحي لم ينفذ.


## تحديث بعد قبول تقريري KH-001 وKH-002 — 2026-12-09

- Latest main: eaf514d98a35ae51e69c3882c90e7285f99805da (دمج تقريري خالد). Main CI #48320914450 كان IN_PROGRESS وقت التحديث.
- KH-001 / PR #132: report-only، ACCEPTED and merged at a91072028f9a6d779b0990797cff4a3912d5532b؛ exact PR CI #48318165864 SUCCESS.
- KH-002 / PR #133: report-only، ACCEPTED and merged at eaf514d98a35ae51e69c3882c90e7285f99805da؛ exact PR CI #48319113122 SUCCESS.
- لم يتغير application source أو tests أو Gradle أو Manifest في PR #132/#133. تقارير التدقيق مقبولة؛ findings التطبيق تبقى OPEN وليست fixed.
- خالد أكمل KH-001 وKH-002؛ status WAITING_FOR_ASSIGNMENT ولا يبدأ مهمة جديدة دون توجيه سالم.
- AI-019 / PR #127 ما زال CHANGES_REQUIRED؛ علي يملك إصلاح الملاحظتين المسجلتين في Issue #77 comment 7553416178. AI-020 محجوب.
- KH-001 security backlog: تصادم SecureStore tokenKey بسبب String.hashCode (High)، legacy plaintext sources.token (High)، HTTP error-body logging/redaction (Medium)، Android backup policy (Medium Risk)، 429/5xx classifier/backoff (Low).
- KH-002 localization/accessibility backlog: Activity logs English strings (Medium)، bulk rename hints (Medium)، missing contentDescription (Medium)، stale About version heading (Low). Input-direction and localization-coverage observations remain risks pending device/automated verification.
- لا يوجد اختبار جهاز أو TalkBack أو OpenList حي أو Android Backup فعلي في هذه المراجعات.


## جرد PRs المفتوحة بعد مراجعة جميع الفروع — 2026-12-09

**main:** eaf514d98a35ae51e69c3882c90e7285f99805da؛ main CI #48320914450 SUCCESS.

| PR | النطاق | حالة الفرع مقابل main | آخر CI على HEAD المذكور | القرار الحالي |
|---|---|---|---|---|
| #71 | توثيق تاريخي Prompt 12 | 22 ahead / 39 behind؛ base قديم | #47683598648 SUCCESS على HEAD قديم | محفوظ؛ لا دمج قبل مقارنة المحتوى التاريخي |
| #83 | خطة Prompts 0–16 / Prompt 17 | 14 ahead / 28 behind | #47822999597 SUCCESS على HEAD قديم | محفوظ؛ لا دمج تلقائي |
| #91 | DB tests للمفضلة/الحديث + تقرير AI-009 | 8 ahead / 19 behind | #48015001850 FAILURE؛ job بلا step summaries، فلا يمكن نسبته لفشل اختبار/compile | فريد ومفيد؛ يحتاج current-main merge وCI جديد ومراجعة تغطية Prompt 14 |
| #99 | Dashboard/More UI tests + تقرير تاريخي | 20 ahead / 19 behind | #48014995198 FAILURE؛ job بلا step summaries، فلا يمكن نسبته لفشل اختبار/compile | محفوظ؛ يحتاج current-main merge وCI جديد ومراجعة diff كاملة |
| #113 | مزامنة توثيق التنفيذ وسجل المشاكل | 13 ahead / 19 behind | #48008246866 SUCCESS على HEAD قديم | محفوظ؛ لا دمج بسبب تقادم base وتداخل التوثيق |
| #122 | مزامنة handoff/status docs | 1 ahead / 12 behind | #48245237386 FAILURE؛ job بلا step summaries | محفوظ؛ يلزم مقارنة التغييرات الفريدة مع تحديثات التوثيق الحالية |
| #127 | AI-019 / Prompt 8 | 31 ahead / 4 behind | #48309836708 SUCCESS على exact report-bearing HEAD | CHANGES_REQUIRED؛ إصلاحات علي مطلوبة، لا دمج |
| #134 | تحديث تعليمات وتقارير سالم | 23 ahead / 4 behind قبل آخر تحديث توثيقي | #48322191752 كان IN_PROGRESS قبل آخر commit | Draft؛ ينتظر CI على exact final HEAD ومراجعة diff |

- PR #132 و#133 أُدمجا كتقارير تدقيق فقط؛ PR #124 و#131 مدمجان كما في سجل الحالة.
- لم تُحذف أي فروع أو تقارير تاريخية. لا تعني mergeable=true أن PR آمن للدمج؛ يجب مزامنة base ومراجعة diff وCI على الرأس النهائي.


## نقطة الحالة النهائية بعد تحديث الوثائق — 2026-12-09

- main الحالي eaf514d98a35ae51e69c3882c90e7285f99805da؛ CI #48320914450 SUCCESS.
- AI-019 / PR #127 لم يتغير منذ مراجعة سالم: HEAD 7b4392130d92eabaa3a28fa312f5526093b4516a، CI #48309836708 SUCCESS، الحالة CHANGES_REQUIRED، المالك علي، لا دمج ولا AI-020 حتى إغلاق الملاحظتين.
- PR #132/#133 مدمجان كتقارير تدقيق فقط؛ لا إصلاحات تطبيق. خالد WAITING_FOR_ASSIGNMENT.
- PR #134 هو توثيق سالم فقط؛ آخر head قبل هذا التحديث a30c06fb290efe7bd4f6c5b5a7b4aa5c61d70a10، وCI #48324609799 كان قيد التنفيذ عند تسجيل هذه النقطة. لا يعتمد أو يدمج قبل نتيجة CI على exact final HEAD.
\n\n## تحديث فريق التنفيذ والتكليفات — 2026-12-09\n\n- main الحالي `eaf514d98a35ae51e69c3882c90e7285f99805da`؛ CI #48320914450 SUCCESS.\n- علي يملك AI-019/#127 على HEAD `7b4392130d92eabaa3a28fa312f5526093b4516a`؛ CI #48309836708 SUCCESS، لكن الحالة CHANGES_REQUIRED بسبب settings snapshot/restore وSharedPreferences rollback. لا دمج ولا AI-020.\n- خالد أُسندت إليه KH-003..KH-007 (Prompts 0,7,9,12,13) كتسلسل مهام صعبة؛ أولها تدقيق Prompt 0 وخطة الملفات.\n- سعود أُسندت إليه SD-001..SD-005 (Prompts 10,11,14,15,16)؛ أولها تحليل Prompt 10 وخطة الاختبارات.\n- PR #134 توثيقي؛ CI #48324979964 SUCCESS على exact HEAD db0598a2a6e6fb93e392c62fa51870350529cea0؛ تتم إضافة ملحق الفريق إليه.\n- لا تنفيذ لPrompt 9+ قبل استيفاء بوابات المراحل السابقة. Prompt 17 وQA الهاتف/SAF/OpenList الحي NOT_RUN. التفاصيل في `docs/AI_TEAM_ROLES_AND_TASKS_AR.md` وIssue #77.\n

## تصحيح حالة AI-019 بعد تسليم علي — 2026-12-09

- علي دمج main `eaf514d98a35ae51e69c3882c90e7285f99805da` في فرع AI-019 بعملية merge عادية، وأصبح الفرع 0 commits behind.
- كود الإصلاحات المقدم: `da88643d838bd012293d77c75aba5576666973ed`.
- التغييرات المبلغ عنها: استكمال whitelist غير السرية من SettingsRepository في backup/restore، التطبيع عبر SettingsPolicy، إزالة مفاتيح whitelist غير الموجودة في snapshot لضمان rollback دقيق، واختبارات round-trip وfault injection بعد تطبيق settings تشمل DB/baseline/SharedPreferences.
- CI #48327961797 على exact HEAD أعلاه كان IN_PROGRESS عند تحديث هذه اللقطة؛ Unit/Robolectric وDebug APK لم تكن قد بدأت. لا تسجل PASS قبل إعادة الفحص.
- الحالة SUBMITTED / UNDER_PRIMARY_REVIEW مبدئياً، وليست ACCEPTED. سالم يعيد مراجعة diff والاختبارات بعد اكتمال CI. لا merge ولا AI-020 حتى قرار القبول النهائي.
- لا يغيّر ذلك طابور سعود وخالد: التحليل وخطط الاختبار مسموحة، والتنفيذ البرمجي يظل تابعاً لترتيب Prompts وتثبيت ملكية الملفات.


## تصحيح CI بعد تسليم AI-019 — 2026-12-09

- علي سلّم الإصلاحات على HEAD `da88643d838bd012293d77c75aba5576666973ed` بعد دمج main؛ لكن CI #48327961797 انتهى `CANCELLED` أثناء Android Lint، ولم تبدأ Unit/Robolectric وDebug APK (SKIPPED).
- طلب سالم من علي إعادة CI كاملاً على exact HEAD أو رأس نهائي جديد. لا يُسجل AI-019 PASS أو ACCEPTED، ولا merge ولا AI-020 حتى نجاح CI ومراجعة سالم المستقلة.
- سعود وخالد يستمران في التحليل وخطط الاختبار؛ أي تنفيذ كود يبقى مشروطاً بترتيب Prompts وتحديد ملكية الملفات. لا يلمس أي منهما ملفات AI-019.
- PR #135 / فريق سعود وخالد: HEAD `78ad45ae510aba446c708ef8627b299d30d7173b`، CI #48329136359 IN_PROGRESS عند آخر تحقق؛ المقارنة مع main `eaf514d98a35ae51e69c3882c90e7285f99805da` أظهرت 13 ملفاً توثيقياً/تقارير فقط، ahead 13 / behind 0.


## مراجعة سالم المستقلة — تحديث AI-019 / 2026-12-09 (الجولة الثالثة)

- أحدث main وقت المراجعة: `eaf514d98a35ae51e69c3882c90e7285f99805da`؛ main CI #48320914450 SUCCESS.
- PR #127 / AI-019 / Prompt 8، مالكه علي، report-bearing HEAD: `71e5d89a89855693a80d2e2f0c9354fbe3f42bcd`.
- exact-head CI #48328641316 SUCCESS، وDebug artifact #16296878991. نجاح CI لا يثبت سلامة rollback وحده.
- راجع سالم diff الملفات الستة واختبارات الإعدادات؛ إصلاح SettingsRepository round-trip وSharedPreferences whitelist rollback يبدو موجوداً في HEAD الحالي.
- Finding جديد: rollback لا يزيل account metadata rows التي أضافها restore الفاشل؛ restoreAccountMetadata يضيف حساباً جديداً inactive/tokenless، بينما restoreSnapshotReplacing يعيد upsert للحسابات السابقة دون حذف الحساب المضاف. ينطبق الخطر على Full وIncremental restore.
- القرار: CHANGES_REQUIRED / UNDER_PRIMARY_REVIEW. التكليف التصحيحي لعلي في Issue #77 comment 7555470430. يجب اختبار rollback للحسابات في Full وIncremental مع الحفاظ على token/path/synced/active للحسابات السابقة.
- لا merge ولا AI-020 حتى إصلاح finding ومراجعة سالم للـ exact final report-bearing HEAD ونجاح CI.
- لا اختبار جهاز فعلي أو SAF/OpenList حي؛ Prompt 17 لم يبدأ.


## قرار إعادة توزيع الفريق — 2026-12-09 (الأحدث)

- سعود: PAUSED مؤقتاً بقرار المالك؛ لا تكليفات أو commits أو PRs جديدة حتى إعادة التفعيل. تحفظ كل الفروع والتقارير والتعليقات السابقة.
- خالد: استلم نطاق SD-001..SD-005 وأصبح لديه عشر مهام تنفيذية KH-003..KH-012. الربط الجديد: KH-008/Prompt 10، KH-009/Prompt 11، KH-010/Prompt 14، KH-011/Prompt 15، KH-012/Prompt 16. التفاصيل في `docs/AI_TEAM_ROLES_AND_TASKS_AR.md`.
- تحليل سعود لـ SD-001 محفوظ في Issue #77 comment 7555637859؛ اكتشافه أن worker/generation guard لـ Analytics مدمج عبر PR #93 يجب احترامه. نطاق KH-008 هو reconciliation واختبارات التغطية والفلاتر، لا إعادة تنفيذ PR #93.
- ترتيب خالد حسب Prompt: KH-003 → KH-004 → KH-005 → KH-008 → KH-009 → KH-006 → KH-007 → KH-010 → KH-011 → KH-012. لا تجاوز للبوابات، وKH-012 code مؤجل حتى دمج AI-019 وموافقة سالم.
- علي ما زال يملك AI-019/#127 فقط؛ لا يبدأ AI-020 قبل قرار سالم. أحدث PR head عند هذا التحديث: `a40ba8e799bbb2e031db9ec0ae06b9c716bef47f`; exact-head CI #48331712846 SUCCESS. هذا لا يثبت إغلاق finding account rollback الذي سجله سالم في Issue #77 comment 7555470430؛ يلزم مراجعة الكود والاختبارات على هذا الرأس.
- PR #135 توثيق إعادة توزيع الفريق: CI #48332788586 SUCCESS على HEAD السابق `bc4f94478b916f775a2683668587b57fbbde8f71`. تعديل نقل الملكية الحالي يولد HEAD جديداً ويحتاج CI جديداً على exact final HEAD.


## إعادة فحص AI-019 على أحدث HEAD علي — 2026-12-09

- أحدث PR #127 report-bearing HEAD: `a40ba8e799bbb2e031db9ec0ae06b9c716bef47f`; CI #48331712846 SUCCESS.
- [VERIFIED] فحص سالم على هذا الرأس يؤكد أن finding الحسابات لم يُصلح: `restoreAccountMetadata()` ما زالت تضيف صفاً جديداً إلى `sources`، و`replaceBackupCollections()` لا تزيل الصفوف التي أضيفت أثناء العملية؛ Full وIncremental catch ما زالا يستدعيان `restoreSnapshotReplacing(safety, groups)` دون تنظيف الحسابات الجديدة.
- لا توجد في `BackupRestoreIntegrityTest.kt` اختبارات fault injection لمساري Full وIncremental تثبت حذف الحساب الجديد بعد فشل الاستعادة. نهاية الملف الحالية تتضمن اختبارات rollback للإعدادات فقط.
- سالم سجل الملاحظة في PR #127 comment 7556074993 وIssue #77 comment 7556076015. الحالة CHANGES_REQUIRED / UNDER_PRIMARY_REVIEW؛ لا merge ولا AI-020.
