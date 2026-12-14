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


---

## Live execution status — 2026-12-10 (after PR #142)

### Main
- Main HEAD: 9f9d9814ebe724eaa01df1dfc320c6437568d034.
- PR #142 merged successfully at 9f9d9814ebe724eaa01df1dfc320c6437568d034. It adds only the Salem review archive link to docs/README.md.
- Pre-PR-142 main retry #48504076983 completed SUCCESS after rerunning its failed Unit/Debug job. The first attempt had 122/347 Robolectric tests fail while MavenArtifactFetcher raised dependency-download IOExceptions; the retry passed.
- Post-merge main CI #48507248753 is IN_PROGRESS on the new main HEAD. Signed Release job passed; Android Lint and Unit/Debug job were still running at the latest check. Do not record post-merge PASS until the run completes.

### Ali
- AI-027 / PR #91: test-only code review is positive. Eight database regression tests were reviewed; deterministic timestamp sentinel replaces sleep/clock manipulation. Final report-bearing HEAD 21e295fd831a8f4a3589cea8ef06617240be3f32; CI #48506354204 SUCCESS (Lint, Unit/Robolectric, Debug APK/artifact). Artifact 16383522420, 3,853,244 bytes, SHA-256 260494e2f8bd04224e741840a0dfbb2a4de55c5b72da69ef93d4535e11c34ad5. The report still contains a stale sentence saying its documentation-only CI is pending; Salem requested a dated correction and another exact-head CI. State: UNDER_PRIMARY_REVIEW, not ACCEPTED.
- AI-028 / PR #99 remains CHANGES_REQUIRED on HEAD 60868200c635d63dbeaa20b67e285265f392effb. Open findings: prove actual compact-layout scroll range and scrolling; add a lifecycle/recreation test or a justified non-applicability explanation; make teardown failures observable. Ali is authorized to continue after AI-027 and must keep the work test-only/report-only.

### Khaled
- KH-003 / PR #136 remains CHANGES_REQUIRED on HEAD ca0ca859e341390a711b3a2c8011b43fe1ef7219. Findings: actual query/filter result assertions and IME submit callback behavior, restore 14dp card bottom spacing, and update report/PR metadata.
- KH-004 / PR #137 current HEAD 2c6ebd56c3e1fcd003f231426d260b97276aab44. Code now contains account-local transactional cleanup, all-mode active-scan guard (including TEMP/Paused/Interrupted), bilingual UI rejection, and TEMP-running/cancel-then-delete coverage with account A/B isolation. CI #48506122613 FAILED: 350 tests completed, one failed in clearingOneAccountIndexDoesNotDeleteAnotherAccountOrScanHistory at line 118. The test fixture leaves checkpointA active before attempting deletion; the guard correctly rejects it. Salem requested the fixture correction while preserving checkpoint child rows and keeping account B active. Report and PR body are stale and must be refreshed on the final report-bearing HEAD. No acceptance or merge.

### Documentation and release gates
- PR #140 remains divergent from current main (28 ahead / 7 behind; merge base 6dfe80a596744859dbf2abd08cd03e43a439f9fd). It must be reconciled against current main and all status documents reviewed before any merge.
- PRs #134/#135 and historical PRs #71/#83/#113/#122 remain preserved pending unique-content reconciliation; do not merge stale snapshots or delete historical branches.
- Prompt 17 is NOT STARTED. No physical-device, live SAF-provider, live OpenList, upgrade/install, or external-player QA is claimed.


---

## Live status correction — 2026-12-10 (after exact-head CI completion)

- Main remains `9f9d9814ebe724eaa01df1dfc320c6437568d034`; post-PR-142 main CI #48507248753 is **SUCCESS**. Debug artifact #16385117534 (3,854,848 bytes; SHA-256 8b70cd0babb6489ce06b40b73b530d5127b78c6a9a9753ffe806ad6596e3e043); Signed Release artifact #16384047458 (2,671,911 bytes; SHA-256 f1606bea3c32d96764b50b6b9267950d6c78ac3cb07dab45a6212b6ebfdae61b).
- AI-027 / PR #91: report correction HEAD `1c574766e781a303dd864ce5bd367a1ff76a607a`; CI #48508201743 **SUCCESS** (Lint, Unit/Robolectric, Debug APK/artifact). Artifact #16384658309 (3,858,690 bytes; SHA-256 2ac8308b20cebeafe1677af16318b6a7ac6133d501c90d0003843d6fa2f62660). Branch remains 22 ahead / 2 behind main; merge-base 0c800f4. Ali must merge current main 9f9d981 normally, update report/PR metadata and run CI on the synchronized final HEAD. Status UNDER_PRIMARY_REVIEW.
- KH-004 / PR #137: report-bearing HEAD `7263acbde8250a822701f7b2d1d08fb602783762`; CI #48508293946 **SUCCESS** (Lint, Unit/Robolectric, Debug APK/artifact). Artifact #16384839781 (3,855,514 bytes; SHA-256 611bc1de6d52f2811e376d209452a187cff3b4d7861e907278711ea149d18ea2). Branch remains 11 ahead / 2 behind main; merge-base 0c800f4. Khaled must merge current main 9f9d981 normally, update report/PR metadata and run CI on the synchronized final report-bearing HEAD. Status UNDER_PRIMARY_REVIEW, not accepted.
- PR #143 docs refresh: CI #48508471555 **SUCCESS** on exact HEAD `00b138c3048ed48db268177fc3a830da408e70e9`; artifact #16383529569 (3,855,331 bytes; SHA-256 a37502f80eac4d2f203c3ba9e18825045bc81800077791506820ba8a1af4ebcd). This CI validates the prior docs snapshot; a further dated delta update is being added now.
- Branch divergence recheck against main 9f9d981: KH-003 #136 = 6 ahead / 9 behind; AI-028 #99 = 28 ahead / 2 behind; PR #140 = 28 ahead / 9 behind; historical PR #134 = 52 ahead / 57 behind; PR #135 = 64 ahead / 53 behind. Preserve all historical branches and unique content.
- Prompt 17 remains NOT STARTED; no live device/SAF/OpenList QA is claimed.


---

## Latest live-state correction — 2026-12-10 (supersedes earlier dated snapshots)

### Verified base and main
- Current `main`: `9f9d9814ebe724eaa01df1dfc320c6437568d034`.
- Post-PR-142 main CI #48507248753: SUCCESS (Lint, Unit/Robolectric, Debug APK and Signed Release APK).
- The entries below are PR-head checks; Signed Release is skipped in Draft PR workflows and is not claimed as passing there.

### Ali — Favorites/Recent and Dashboard/More
- **AI-027 / PR #91:** synchronized report-bearing HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`, 24 commits ahead / 0 behind main. CI #48509430396 SUCCESS on that exact HEAD; Android scope guard, Lint, Unit/Robolectric, Debug APK and artifact upload PASS; Signed Release SKIPPED. Artifact #16385551643 (3,857,925 bytes). Code review is positive and test-only. However, the report still ends with a stale pending-CI statement and does not record this run/artifact. Status **UNDER_PRIMARY_REVIEW** until Ali corrects the report and PR body and CI passes on the resulting final report-bearing HEAD.
- **AI-028 / PR #99:** synchronized report-bearing HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`, 30 ahead / 0 behind. CI #48509437529 SUCCESS on exact HEAD; scope guard, Lint, Unit/Robolectric, Debug APK and artifact upload PASS; Signed Release SKIPPED. Artifact #16385234157 (3,869,147 bytes). Actual compact Dashboard/drawer scroll range and scroll interaction, Footer visibility, and observable teardown failures are now covered. Activity pause/resume is covered, but recreation is not; Ali must add recreation coverage or document evidence-based non-applicability. Report/PR metadata also need current run/artifact correction. Status **CHANGES_REQUIRED**.
- **AI-019 report correction / PR #144:** one documentation file only, HEAD `d2168872d46fc03348855951d3a8065e1a2047df`. CI #48511023694 was IN_PROGRESS at this snapshot. It appends the accepted/merged PR #127 decision and CI evidence without deleting the old historical block. Wait for exact-head CI, then record its outcome and rerun CI on the final report-bearing HEAD if the report changes.

### Khaled — Offline Index and Logs extraction
- **KH-004 / PR #137:** synchronized HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`, 14 ahead / 0 behind main. CI #48510909204 SUCCESS on exact HEAD; Lint, Unit/Robolectric, Debug APK and artifact upload PASS; Signed Release SKIPPED. Artifact #16386357729 (3,856,472 bytes). Independent code review is positive: active-scan guard covers Running/Paused/Interrupted including TEMP; deletion checks again inside the SQLite transaction; child rows are removed by run_id; account isolation and bilingual UI are tested. The KH-004 report still records the previous CI/HEAD and PR body still describes INDEXING-only behavior. Khaled must update report and PR body to exact current HEAD/run/artifact and precise active states, then run CI on the final report-bearing HEAD. Status **UNDER_PRIMARY_REVIEW**, not accepted.
- **KH-003 / PR #136:** still **CHANGES_REQUIRED**, 6 ahead / 9 behind main. Findings remain real query/filter result assertions, IME submit callback, restoring 14dp bottom spacing, and report/PR synchronization. KH-003 and KH-004 both touch MainActivity.kt; Khaled was instructed to pause new KH-003 MainActivity edits until KH-004 is finalized to avoid shared-file overlap. After KH-004 merge, sync current main normally and continue KH-003. No rebase/force-push.

### Salem documentation and historical branches
- **PR #143:** docs-only, 14 files, 27 commits at HEAD `a6c863d955a74bba9125daface31e8ba3d9d3f7d`; compare main: 27 ahead / 0 behind. CI #48510065392 SUCCESS on that exact HEAD (scope guard, Lint, Unit/Robolectric, Debug APK/artifact); artifact #16385761060 (3,851,660 bytes). This addendum creates a new docs HEAD, so CI must run again on the final PR head before merge.
- PR #140 remains 28 ahead / 9 behind; historical PR #134/#135 and branches #71/#83/#113/#122 remain preserved for unique-content reconciliation. Do not merge stale snapshots or delete historical refs.
- **Prompt 17 remains NOT STARTED.** Physical Android device, live SAF provider, live OpenList, install/upgrade/restore and external-player QA remain **NOT_RUN**.

### Review authority
- Green CI is necessary but not sufficient. No code PR is ACCEPTED or MERGED by this status update.
- Salem retains independent review, acceptance and merge authority. Preserve historical entries; this dated correction is the current operational reference.


---

## Latest live-state correction — 2026-12-10 (supersedes earlier dated snapshots)

- Current main: `9f9d9814ebe724eaa01df1dfc320c6437568d034`; post-PR-142 main CI #48507248753 SUCCESS (Lint, Unit/Robolectric, Debug APK and Signed Release APK).
- AI-027 / PR #91: synchronized HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`, 24 ahead / 0 behind. CI #48509430396 SUCCESS on exact HEAD; scope guard, Lint, Unit/Robolectric, Debug APK/artifact PASS; Signed Release skipped. Artifact #16385551643 (3,857,925 bytes). Code review positive/test-only, but report still says exact-head CI pending and does not record this run/artifact. Status UNDER_PRIMARY_REVIEW until report + PR body correction and new exact report-bearing HEAD CI.
- AI-028 / PR #99: synchronized HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`, 30 ahead / 0 behind. CI #48509437529 SUCCESS; scope guard, Lint, Unit/Robolectric, Debug APK/artifact PASS; Signed Release skipped. Artifact #16385234157 (3,869,147 bytes). Compact Dashboard/drawer scroll range and interaction, Footer visibility, and observable teardown failures are covered. Pause/resume is covered, but Activity recreation is not; add recreation coverage or evidence-based non-applicability. Report/PR metadata stale. Status CHANGES_REQUIRED.
- AI-019 report correction / PR #144: docs-only one-file update, HEAD `d2168872d46fc03348855951d3a8065e1a2047df`; CI #48511023694 was IN_PROGRESS at this snapshot. Wait for exact-head CI; if report updated with its result, rerun CI on the final report-bearing HEAD.
- KH-004 / PR #137: synchronized HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`, 14 ahead / 0 behind. CI #48510909204 SUCCESS; Lint, Unit/Robolectric, Debug artifact PASS; Signed Release skipped. Artifact #16386357729 (3,856,472 bytes). Code review positive: Running/Paused/Interrupted incl. TEMP guard, transaction recheck, run_id child cleanup, account isolation and bilingual UI. Report still cites earlier CI/HEAD and PR body says INDEXING-only; update both to exact current HEAD/run/artifact and run CI on final report-bearing HEAD. Status UNDER_PRIMARY_REVIEW.
- KH-003 / PR #136: CHANGES_REQUIRED, 6 ahead / 9 behind. Remaining: real query/filter result assertions, IME submit callback, restore 14dp bottom spacing, report/PR sync. KH-003 and KH-004 both touch MainActivity.kt; pause new KH-003 MainActivity edits until KH-004 is finalized. Then sync main normally and continue KH-003.
- PR #143 docs-only: 14 files, 27 commits, HEAD `a6c863d955a74bba9125daface31e8ba3d9d3f7d`, 27 ahead / 0 behind. CI #48510065392 SUCCESS on exact HEAD; artifact #16385761060 (3,851,660 bytes). This new addendum creates a new HEAD and requires fresh exact-head CI before merge.
- PR #140 remains 28 ahead / 9 behind; preserve PR #134/#135 and #71/#83/#113/#122 pending unique-content reconciliation. Do not merge stale snapshots or delete historical refs.
- Prompt 17 NOT STARTED. Physical Android device, live SAF provider, live OpenList, install/upgrade/restore and external-player QA remain NOT_RUN.
- No code PR is ACCEPTED or MERGED in this update. Salem retains independent review, acceptance and merge authority.


---

## Newest verified CI and autonomous-task correction — 2026-12-10

- PR #143 previous docs HEAD `ff3e5820c3ff284e4c4d62103b2076ada7c6d1fd`: CI #48512731229 SUCCESS (scope guard, Lint, Unit/Robolectric, Debug APK/artifact); artifact #16385927932, 3,855,031 bytes, ZIP SHA-256 `192637f3ae0bfd6f45fdb9e4d823b6ff049201de8bbaf8bc52bf8fd88eb2da3c`. This new addendum makes another docs HEAD and requires a fresh exact-head CI.
- AI-021 / PR #145 / Prompt 10: exact HEAD `f0ea45cca52bba9451fc0519709732a33f730356`; CI #48511982263 SUCCESS (scope guard, Lint, Unit/Robolectric, Debug APK/artifact); artifact #16387667052, 3,853,126 bytes, ZIP SHA-256 `335b501ba5d8203c61e03d4294fb1082f9efa2350975f1db572994051d490921`. Test-only diff, 3 ahead / 0 behind; code review positive. AI-021 report still says CI pending and must record the run/artifact, then exact report-bearing CI. It also needs to reconcile why PR #108 (historically labelled AI-016 / Prompt 9) is counted as satisfying queue item AI-020 / Prompt 9; preserve historical IDs and map criteria explicitly. Do not silently skip AI-020.
- AI-019 report correction / PR #144: exact HEAD `d2168872d46fc03348855951d3a8065e1a2047df`; CI #48511023694 SUCCESS, artifact #16387206167 (3,855,337 bytes; SHA-256 `018eaa0347547afb62879f63a49ae7b3975db2b5105c95672292a24b0adcb5b6`). PR body records success; report still records the prior run and requires an exact correction plus new CI.
- AI-027 / PR #91 remains UNDER_PRIMARY_REVIEW: HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`, CI #48509430396 SUCCESS, artifact #16385551643; report still has stale pending-CI ending.
- AI-028 / PR #99 remains CHANGES_REQUIRED: HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`, CI #48509437529 SUCCESS, artifact #16385234157; compact scrolling and teardown coverage pass review, but Activity recreation must be tested or excluded with evidence; report remains stale.
- KH-004 / PR #137 remains UNDER_PRIMARY_REVIEW: HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`, CI #48510909204 SUCCESS, artifact #16386357729; code review positive, but report/PR metadata need exact CI/HEAD correction and new CI.
- KH-003 / PR #136 remains CHANGES_REQUIRED; pause MainActivity edits until KH-004 is finalized due shared-file overlap. Then sync main and close query/filter, IME, 14dp and report findings.
- PR #140 remains 28 ahead / 9 behind; preserve historical #134/#135 and #71/#83/#113/#122.
- Prompt 17 NOT_STARTED; physical-device, SAF-provider, OpenList-live, install/upgrade and external-player QA remain NOT_RUN. No code PR accepted or merged in this update; Salem retains final authority.


---

## تصحيح الحالة الحية — 2026-12-10 (بعد مراجعة سالم الساعة 09:30 UTC)

**المرجع التشغيلي:** main = `9f9d9814ebe724eaa01df1dfc320c6437568d034`. CI بعد دمج PR #142، run [48507248753](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48507248753)، SUCCESS: Lint وUnit/Robolectric وDebug APK وSigned Release APK. لا يوجد تغيير على main منذ ذلك التحقق.

### علي — المراجعة والتسليم
- **AI-021 / Prompt 10 / PR #145:** فرع `ai/ali/prompt-10-analytics-accuracy-lifecycle`، أحدث HEAD مرصود `148c150e1ffc49cbc44772008af2b7dbc61cde25`. CI [48516390393](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48516390393) IN_PROGRESS على هذا الرأس؛ لا تسجل PASS قبل اكتماله. آخر مراجعة سالم للكود إيجابية، والـ diff اختبار + تقرير فقط. تم توثيق تسوية AI-020/Prompt 9 مع PR #108 التاريخي (AI-016/Prompt 9)، مع الحفاظ على أرقام السجل التاريخية. يبقى AI-021 SUBMITTED / UNDER_PRIMARY_REVIEW حتى نجاح CI على أحدث تقرير.
- **AI-027 / PR #91:** HEAD `a6b4d987c663b763bd435c3d89a1fcf05ec4beb0`، CI [48509430396](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48509430396) SUCCESS، Artifact #16385551643. المراجعة البرمجية إيجابية لشريحة اختبارات قاعدة البيانات؛ لا قبول بعد لأن تقرير علي ووصف PR يحتاجان تحديثاً يثبتان run/artifact النهائيين ثم CI على exact report-bearing HEAD.
- **AI-028 / PR #99:** HEAD `88e6bae7cb23831c6e4746b7a41bf441e0fdea77`، CI [48509437529](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48509437529) SUCCESS، Artifact #16385234157. تم إثبات scroll range والتفاعل وظهور Footer ومعالجة teardown وpause/resume؛ لا يوجد اختبار Activity recreation حتى الآن. الحالة CHANGES_REQUIRED حتى إضافة اختبار أو تبرير موثق مبني على دليل، وتحديث التقرير/PR وCI على الرأس النهائي.
- **AI-019 report correction / PR #144:** تقرير فقط، HEAD `d2168872d46fc03348855951d3a8065e1a2047df`، CI [48511023694](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48511023694) SUCCESS، Artifact #16387206167. يبقى التحقق من أن التقرير ووصف PR يعكسان نتيجة CI الصحيحة على exact HEAD؛ لا تغيير في كود Prompt 8 بهذا PR.

### خالد — حدود الملكية والمراجعة
- **KH-004 / Prompt 7 / PR #137:** HEAD `9e59464f9ef357ef3e8f508ab51363cc9e975d0f`، CI [48510909204](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48510909204) SUCCESS، Artifact #16386357729. المراجعة البرمجية إيجابية لحارس active scan الذري وحالات TEMP/Paused/Interrupted وعزل الحسابات؛ يلزم التأكد من تطابق التقرير ووصف PR مع HEAD/run/artifact الحالي قبل قرار القبول.
- **KH-003 / PR #136:** CHANGES_REQUIRED. تبقى اختبارات query/filter الفعلية وIME submit واستعادة 14dp spacing وتحديث التقرير/PR. تعديلات MainActivity متوقفة حتى إنهاء KH-004 لتجنب تداخل الملكية؛ لا يبدأ KH-005 قبل قرار سالم.

### توثيق سالم وبوابات المشروع
- **PR #143:** فرع سالم `ai/salem/prompt-0-status-audit-2026-12-10`، HEAD السابق `bdae8af29b0a2398b26989eb5e038d0005d2ed46`، 14 ملفاً توثيقياً، CI [48513928148](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48513928148) SUCCESS على ذلك الرأس، Artifact #16389180158. أُضيف هذا التصحيح اللاحق بسبب تحديثات علي بعد ذلك؛ يلزم CI جديد على HEAD الناتج قبل الدمج.
- PR #140 و#134/#135 و#71/#83/#113/#122 تبقى محفوظة حتى تسوية المحتوى الفريد؛ لا حذف للفروع أو التقارير التاريخية ولا دمج snapshots قديمة.
- **Prompt 17: NOT STARTED.** اختبار هاتف فعلي وSAF provider حي وOpenList live والترقية/الاستعادة الواقعية ومشغل خارجي: NOT_RUN/DEFERRED. لا يعتبر CI أو Robolectric بديلاً عنها.
- لا يوجد قبول أو دمج لأي PR برمجي ضمن هذا التحديث. سالم يحتفظ بقرار ACCEPTED / CHANGES_REQUIRED / REJECTED والدمج النهائي.


---

## تصحيح مرجع Artifact لتشغيل توثيق سالم — 2026-12-10

[VERIFIED] اكتمل CI #48516914490 بنجاح على exact HEAD `0c362ac465ec403c1b14d0c7465a94ffbafe00df`: Android scope guard وLint وUnit/Robolectric وDebug APK ورفع artifact PASS؛ Signed Release SKIPPED لأن الحدث pull_request.
- **Artifact الصحيح:** #16391466868، الاسم `samavod-debug-58e6188961d991ec43b59a6a1afd5cdead8c8739`، الحجم 3,854,777 bytes.
- أي رقم Artifact مختلف أُدرج في ملحق هذه المراجعة قبل التحقق من API كان غير صحيح؛ هذا التصحيح هو المرجع المعتمد ولا يحذف السجل التاريخي.
- أُضيف هذا الملحق التوثيقي بعد تشغيل CI، ولذلك يلزم CI جديد على exact report-bearing HEAD الناتج قبل الدمج.


---

## تصحيح مرجع Artifact لتشغيل توثيق سالم — 2026-12-10

[VERIFIED] CI #48516914490 SUCCESS على exact HEAD `0c362ac465ec403c1b14d0c7465a94ffbafe00df`: Android scope guard وLint وUnit/Robolectric وDebug APK ورفع artifact PASS؛ Signed Release SKIPPED لحدث pull_request.
- Artifact الصحيح: #16391466868، الاسم `samavod-debug-58e6188961d991ec43b59a6a1afd5cdead8c8739`، الحجم 3,854,777 bytes.
- أي رقم Artifact مختلف في ملحق سابق كان غير صحيح؛ هذا التصحيح هو المرجع المعتمد ويحافظ على السجل التاريخي.
- هذا الملحق يغير التقرير؛ يلزم CI جديد على exact report-bearing HEAD الناتج قبل الدمج.

## أحدث الحالة التشغيلية بعد دمج KH-004 — 2026-12-10

### main والدمج
- main الحالي: af8588652b978bac1f13c7e2c2750d7350774871.
- KH-004 / PR #137: ACCEPTED وMERGED في af8588652b978bac1f13c7e2c2750d7350774871 بعد مراجعة سالم المستقلة. أضاف حذفاً ذرياً لفهرس الحساب وسجلات الفحص مع منع الحذف أثناء Running/Paused/Interrupted، بما في ذلك TEMP.
- Main CI #48521640724 SUCCESS على exact merge SHA؛ Android Lint وUnit/Robolectric وDebug APK وSigned Release APK PASS. Debug artifact #16391998792 (3,854,429 bytes)، Release artifact #16392361648 (2,673,198 bytes).

### المهام النشطة
- KH-003 / PR #136: HEAD 8fa5d7a9dce77957d76e415ed5091c603faac568؛ CI #48519779227 SUCCESS، artifact #16390799479. المراجعة البرمجية الأولية إيجابية: query/filter results وIME submit once و14dp spacing وRTL/LTR. الفرع ما زال قديماً بالنسبة إلى main الجديد؛ خالد مطالب بدمج main af858865 بدمج عادي، والحفاظ على تغييرات KH-004 في MainActivity، ثم تحديث التقرير وتشغيل CI على الرأس النهائي. الحالة UNDER_PRIMARY_REVIEW.
- KH-005 / PR #146: تحليل Prompt 9 فقط، HEAD 7d3df41289bae18187e1689db1e31ee9264d8c1c؛ CI #48521623851 SUCCESS، artifact #16393421050 (3,851,483 bytes). التقرير يحدد فجوات thumbnail rendering وبحث/فرز حلقات المسلسل ودلالة modified مقابل addedAt واختبارات التشغيل. يجب تحديث التحليل بعد main الجديد. لا كود ولا ملكية MainActivity مفوضة.
- AI-021 / PR #145: HEAD 12b5974355953f145c73a0add34d52114cc2b1b2؛ CI #48521120535 SUCCESS، artifact #16392965933 (3,854,475 bytes). مراجعة اختبارات Analytics/lifecycle إيجابية مبدئياً؛ يلزم مزامنة الفرع مع main الجديد ثم CI نهائي.
- AI-027 / PR #91: HEAD c1498de00f904e724986fc0d683385e6f3575a67؛ CI #48521133747 SUCCESS، artifact #16391701983 (3,855,526 bytes). مراجعة اختبارات Favorites/Recent DB إيجابية مبدئياً؛ يلزم مزامنة main ثم CI نهائي.
- AI-028 / PR #99: HEAD b234d71668f8548fe644a30780648f66f94beacd؛ CI #48521142286 SUCCESS، artifact #16393210586 (3,870,957 bytes). الاختبارات تشمل compact scrolling/footer وpause/resume وActivity recreation؛ المراجعة إيجابية مبدئياً؛ يلزم مزامنة main ثم CI نهائي.
- AI-019 report correction / PR #144: تقرير ما بعد دمج AI-019/PR #127، HEAD d2168872d46fc03348855951d3a8065e1a2047df، CI #48511023694 SUCCESS، artifact #16387206167. PR توثيقي فقط، Draft/Open، محفوظ للمراجعة.

### بوابات وتعارضات
- لا قبول نهائي لـKH-003 أو AI-021/027/028 حتى مزامنة current main وCI على exact final HEAD ومراجعة سالم.
- KH-003 وKH-005 لا يملكان حالياً حق تعديل MainActivity بالتوازي؛ لا يبدأ تنفيذ KH-005 حتى تثبيت ملكية الملفات بقرار سالم.
- Prompt 9 ما زال مفتوحاً: Grid موجود، لكن thumbnails المتاحة لا تُعرض؛ تفاصيل المسلسل لا توفر بحثاً/فرزاً داخلياً؛ addedAt غير موجود في نموذج البيانات؛ اختبار التشغيل الحي مؤجل.
- Prompt 17 NOT STARTED. هاتف فعلي وSAF provider وOpenList live وتشغيل وسائط حقيقية والترقية/الاستعادة على جهاز NOT_RUN/DEFERRED.
- PR #140/#134/#135/#122/#113/#83/#71 محفوظة ولا تُحذف؛ تتم تسوية المحتوى الفريد لاحقاً.

## تصحيح الحالة بعد مزامنة فروع علي وفتح AI-022 — 2026-12-10

### الحالة المؤكدة
- main = af8588652b978bac1f13c7e2c2750d7350774871؛ main CI #48521640724 SUCCESS (Lint، Unit/Robolectric، Debug APK، Signed Release APK).
- KH-004/#137 ACCEPTED وMERGED عند af8588652b978bac1f13c7e2c2750d7350774871.
- AI-021/#145: synchronized HEAD 8d85b7028cdc90597afbd93a8a4b27b1538a6473، 11 ahead / 0 behind، CI #48523996658 SUCCESS، artifact #16394217189 (3,859,191 bytes).
- AI-027/#91: synchronized HEAD d55e854335b93755e9eb776e632c7956e55e42f6، 29 ahead / 0 behind، CI #48524007600 SUCCESS، artifact #16393917874 (3,857,636 bytes).
- AI-028/#99: synchronized HEAD f406360a513e39b92581ed8a7b77e29ca9fae5a9، 37 ahead / 0 behind، CI #48524017418 SUCCESS، artifact #16394042226 (3,873,586 bytes).
- AI-022/#147: HEAD 44bd7f8cc6337e01a5eea4446bc0862b26a20cd3، 4 ahead / 0 behind، CI #48524030568 SUCCESS، artifact #16394212570 (3,855,888 bytes). Test-only/report-only.
- تقارير علي الثلاثة AI-021/027/028 تحتاج ملحقاً يربط merge commit الحالي ونتيجة CI/artifact، ثم CI على exact report-bearing HEAD النهائي؛ لا تغييرات production مطلوبة حالياً. AI-022 يحتاج تحديث تقريره بنتيجة CI ثم CI على report-bearing HEAD.
- KH-003/#136 ما زال على HEAD 8fa5d7a9... المبني على main السابق؛ CI #48519779227 SUCCESS على الرأس القديم. يجب دمج main الحالي بدمج عادي وحفظ تغييري KH-004 وKH-003 في MainActivity، ثم تحديث التقرير وCI.
- KH-005/#146 تحليل Prompt 9 فقط، CI #48521623851 SUCCESS على HEAD 7d3df412... المبني على main السابق. يلزم تحديث التحليل على main بعد KH-004؛ لا كود ولا ملكية ملفات ممنوحة.
- PR #144 تقرير AI-019 بعد الدمج: CI #48511023694 SUCCESS على HEAD d2168872...، artifact #16387206167؛ يبقى Draft/Open للمراجعة.
- PR #143 توثيق سالم: HEAD f8d88ea6ffc715782c625f60f7df852e04f6edce، CI #48524156934 SUCCESS، artifact #16394272524 (3,858,991 bytes). هذا CI يخص الرأس السابق قبل ملحق AI-022 التالي؛ يلزم CI جديد على الرأس الناتج.
 
### تثبيت ملكية Prompt 11
- AI-022 / PR #147 يملك حصرياً ملفي AccountComparisonIndexPolicyTest.kt وAccountComparisonOperationOwnershipTest.kt وتقرير AI-022. اختبارات العملية متعددة الحسابات وunknown scope وحالات الفهرس partial/cancelled/unknown.
- KH-009 لاحقاً يقتصر على فجوات UI/state في ملفات اختبار منفصلة، ولا يحرر الملفين أو يعيد هذه assertions. لا كتابة متزامنة.
 
### Prompt 9 وتصحيح سجل المطابقة
- Grid والبحث/الفرز العام للأفلام والمسلسلات موجودة. FileItem.thumbnail يقرأ من OpenList لكنه لا يُعرض في بطاقات Grid؛ تفاصيل المسلسل لا توفر بحثاً/فرزاً داخلياً؛ FileItem/RemoteEntry لا يحتويان addedAt، والفرز الزمني يعتمد modified؛ اختبار التشغيل الحقيقي وفشل الاتصال غير مكتمل.
- Prompt 17 NOT STARTED؛ هاتف فعلي وSAF provider وOpenList live وتشغيل الوسائط والترقية/الاستعادة NOT_RUN/DEFERRED.
- لا دمج لأي PR من أعمال علي أو خالد في هذا التحديث. سالم وحده يقرر القبول والدمج.


## أحدث حالة حاكمة — 2026-12-10

- Current main: `457de715207c760617cf7ee84ca19a62804aaa6e`; Main CI #48538432883 SUCCESS على exact SHA.
- KH-003/#136: active، HEAD `8fa5d7a9dce77957d76e415ed5091c603faac568`، CI #48519779227 SUCCESS على رأس سابق للمزامنة؛ يلزم normal merge لـmain الحالي ثم CI exact-head.
- KH-005/#146: active analysis-only، HEAD `1533f42b65d7b438315a67fcf4158591f7a6fcd7`، CI #48546258880 كان IN_PROGRESS.
- AI-023/#149: active report-only، HEAD `273f3c5bae6b56d8c859df06e09fa1a581ab9789`، CI #48546343962 SUCCESS؛ فجوتا KH-010 فقط موضحتان في التقرير.
- PR #148 محفوظ وغير مدمج بسبب divergence (65 ahead / 99 behind)؛ يجري استبدال مسار التوثيق بفرع نظيف على main دون حذف التاريخ.
- KH-006..012 وAI-024..026 القديمة غير المبدوءة PAUSED. لا حذف للفروع أو التقارير التاريخية.
- التكليف الجديد 10 مهام: KH-013..017، AI-029..031، SA-001..002. التنفيذ متسلسل P1 ثم P2 ثم P3 ثم P4 ثم P5 حسب `docs/AI_WORK_ASSIGNMENTS.md`.
- Prompt 17 QA-only. automated CI إلزامي لكل PR؛ real-device/SAF/OpenList-live/playback/install-upgrade-restore NOT_RUN حتى Prompt 17.


## تصحيح حالة AI-023 بعد الدمج — 2026-12-10

- PR #149 / AI-023 قُبل كتقرير تسوية فقط بعد مراجعة سالم ودمج بدمج عادي عند `6595b5e314e8abb80e4876390168b1b0b54f28ad`.
- Exact-head CI #48546343962 SUCCESS على `273f3c5bae6b56d8c859df06e09fa1a581ab9789`؛ Debug artifact #16405244872 (3,878,952 bytes). Signed Release SKIPPED في PR workflow.
- لا تغييرات تطبيقية في #149. تبقى فجوتا KH-010 فقط ضمن ملكية خالد: UI Add Favorite للملف/المجلد، وRecent row metadata assertions للـlabel/kind/account/path/opened timestamp.
- AI-023 لم يعد مهمة نشطة؛ لا يبدأ AI-029 قبل إغلاق KH-003/#136 وKH-005/#146 ومراجعة توثيقات سالم PR #151، ثم بوابة Prompt 1.
- آخر main بعد الدمج: `6595b5e314e8abb80e4876390168b1b0b54f28ad`؛ يجب إعادة التحقق من CI على هذا SHA قبل تسجيل main post-merge PASS.


## نتيجة Main CI بعد دمج AI-023 — 2026-12-10

[VERIFIED] Main SHA `6595b5e314e8abb80e4876390168b1b0b54f28ad` اجتاز CI #48548706061 بنجاح: Android scope guard، Lint، Unit/Robolectric، Debug APK، وSigned Release APK كلها PASS. Debug artifact #16407102470 (3,875,845 bytes)؛ Release artifact #16406142302 (2,673,193 bytes). هذه نتيجة main exact SHA وليست اختبار هاتف فعلي أو OpenList/SAF live؛ تبقى تلك الاختبارات NOT_RUN حتى Prompt 17.



## تصحيح حاكم — التنفيذ المتوازي بين علي وخالد (2026-12-10)

[VERIFIED] main `3be0aebb24138d923d5f5df991b2d7d2de3e9b99`; Main post-merge CI #1086 / run `48573652117` SUCCESS.

يلغي هذا الملحق أي تعليمات أقدم تجعل علي ينتظر اكتمال مهمة خالد أو تبقيه READ-ONLY حتى اكتمال KH-013. القرار المسجل في Issue #77 comment 7590368466 هو المرجع الحالي:

1. علي وخالد يعملان بالتوازي في المهام المستقلة ذات الملفات غير المتداخلة.
2. الاعتماد يحجب نقطة الدمج/التكامل التي تحتاج contract غير جاهز فقط، ولا يحجب بناء الواجهة أو fixtures أو الاختبارات أو التحليل المستقل.
3. يجوز استخدام fixtures/fakes موثقة ومحدودة للاختبار والعرض، ولا يجوز تقديمها كبيانات إنتاجية أو تكرار نموذج backend.
4. لا تعديل متزامن على ملف واحد. ينشر كل منفذ exact base SHA وملفات allowlist/denylist وخطة الاختبار والعقد في Issue #77.
5. عند تعارض عقد، يتوقف adapter المعني وحده ويستمر باقي العمل المستقل مع تسجيل [BLOCKED].
6. ترتيب Prompts ترتيب أولوية وتغطية، وليس قفلاً زمنياً شاملاً. يسمح ببدء أي مهمة مستقلة مستوفية لمتطلباتها.
7. سالم وحده يراجع ويقبل ويدمج بعد diff كامل وCI على exact HEAD وفحوص البيانات والأمان والتوافق.

**التفعيل:** خالد يواصل KH-013 في فرعه المخصص. علي يبدأ AI-029 الآن بالتوازي، على ملفات UI/presentation/tests منفصلة، باستخدام fixtures تمثل حالات العقد المقترح؛ لا يلمس DashboardData.kt أو مصادر البيانات أو MainActivity.kt المشترك دون تفويض. AI-030 وAI-031 يمكنهما أيضاً تنفيذ أجزاء UI المستقلة بfixtures بالتوازي مع KH-014/KH-016، بينما ينتظر الربط الفعلي العقود المعتمدة.

لا يعاد تفعيل أي مهمة PAUSED/SUPERSEDED بهذا القرار. تقارير علي في docs/ai-reports/ali/ وتقارير خالد في docs/ai-reports/khaled/ وتقارير سالم في docs/ai-reports/salem/.


## Salem post-merge reconciliation — 2026-12-13

- Production main: `668ec83928a0dcf7e522b9e0d98eae6942281d70`.
- PR #199 / SD-007: ACCEPTED and squash-merged. Main Android CI #49157585166 and Dynamic/CodeQL #49157583962 both SUCCESS on this exact SHA.
- PR #200 / SD-008: remains open on pre-merge base/head; its old green CI is not evidence for a post-merge synchronized branch. Buffy was asked to normal-merge current main, verify the short-write guard from #199, append the report update, and rerun Android PR/push/CodeQL on exact final HEAD.
- PR #176 KH-015 and #177 KH-016: ACCEPTED, not merged.
- PR #171 AI-032: ACCEPTED for presentation component only; Prompt 5 production integration remains incomplete.
- PR #178 KH-017: CHANGES_REQUIRED — CLEANUP and DUPLICATES map to the same duplicates screen; needs renderer-level coverage.
- PR #201 SD-006: CHANGES_REQUIRED — deterministic service/coordinator tests for pendingCancel/pendingPause before scanner publication and no leakage into next run; use latches/barriers.
- PR #203 SAH-004: CHANGES_REQUIRED — separate Lint, Unit/Robolectric and assembleDebug; retry only unit tests, never mask Lint/build failures.
- PR #202 SAH-003 report HEAD `8685eee3d920d46be93dd41017a383a65e5d7da1`: Android PR #49158436965, push #49158432325, Dynamic/CodeQL #49158432365 SUCCESS.
- Physical-device Android, live SAF, live OpenList, playback, install/upgrade and real restore remain NOT_RUN pending Prompt 17. No local Gradle build is claimed.


## ملحق الحالة التشغيلية — 2026-12-14 (append-only)

**Production main:** `668ec83928a0dcf7e522b9e0d98eae6942281d70`. Main Android CI #49157585166 وDynamic/CodeQL #49157583962 SUCCESS على exact SHA. لم يحدث دمج جديد بعد #199 في هذه الدورة.

### حالة الدفعة بعد إعادة مراجعة Salem

| PR | المهمة | الحالة | المطلوب قبل الدمج |
|---|---|---|---|
| #171 | AI-032 | ACCEPTED — presentation component only | normal sync مع main ثم Android PR/Push/CodeQL على exact HEAD |
| #176 | KH-015 | ACCEPTED | الكود لم يتغير بعد القبول؛ normal sync ثم exact-head CI |
| #177 | KH-016 | ACCEPTED | الكود لم يتغير بعد القبول؛ normal sync ثم exact-head CI |
| #178 | KH-017 | CHANGES_REQUIRED | بعد دمج #171، توحيد استهلاك MoreHubUiPresentation/MoreHubUiRenderer مع التكامل الإنتاجي؛ ثم sync وCI |
| #200 | SD-008 | UNDER_PRIMARY_REVIEW | الكود مراجع إيجابياً، لكن وصف PR/التقرير ما زالا يعرضان PENDING/base قديم؛ تحديث metadata وCI جديد |
| #201 | SD-006 | UNDER_PRIMARY_REVIEW | مراجعة الكود والاختبارات إيجابية؛ normal sync إلى main ثم تحديث التقرير وCI |
| #203 | SAH-004 | CHANGES_REQUIRED | قصر retry على MavenArtifactFetcher + IOException/dependency-fetch فقط؛ normal sync ثم CI |
| #202 | SAH-003 | Salem report | تقرير المراجعة append-only؛ CI الجديد قيد التنفيذ على HEAD 47dad13… |

Exact-head evidence at this checkpoint:
- #171: PR #49151928576 / Push #49151922726 / Dynamic #49151922811 — SUCCESS على `eb522392d3abf73ce6a4d70415d7eb85e7368ca2`.
- #176: PR #49151903699 / Push #49151898631 / Dynamic #49151898805 — SUCCESS على `347ec5a98d222495ab81da9cc14f45dceb13bb11`.
- #177: PR #49151917875 / Push #49151911408 / Dynamic #49151911689 — SUCCESS على `0e0f635e5190d945c8469da25905e9f3c6e06b4d`.
- #178: PR #49166292685 / Push #49166286013 / Dynamic #49166286397 — SUCCESS على `b0ada755e9d39cd51885c50a1f9034993984220b`.
- #200: PR #49166132855 / Push #49166128701 / Dynamic #49166128668 — SUCCESS على `ddaaac808f97449183eca5b4d887f6b51692c163`.
- #201: PR #49166520528 / Push #49166513402 / Dynamic #49166514171 — SUCCESS على `bdf23974fc684a5231b1e789f1a654d58c480750`.
- #203: PR #49166081643 / Push #49166076826 / Dynamic #49166076758 — SUCCESS على `a553915da61512a7e21d8c58b1e08b2c045e7281`; لا يزيل ذلك finding retry semantics.

علي وخالد أكدا QUEUE_COMPLETE في Issue #77 comments 7647411679 و7647487867. إغلاق طابور سعود مسجل في comment 7670610251 من حساب مالك المستودع؛ لا يُنسب كتأكيد شخصي موثق من حساب سعود دون تأكيد مستقل. لا merge حتى إغلاق findings ومراجعة كل diff وmetadata وexact-head CI. بعد فتح البوابة: PR واحد في كل مرة، Main CI على كل SHA ناتج قبل التالي.

Prompt 17 لا يزال NOT STARTED؛ Android device وSAF/OpenList live وplayback وinstall/upgrade وbackup/restore الواقعي NOT_RUN.


### SAH-005 report reference — 2026-12-14 (append-only)

تقرير سالم التفصيلي لهذه المراجعة: `docs/ai-reports/salem/SAH-005-post-sd007-doc-sync-2026-12-14.md`، على فرع `ai/salem/SAH-005-post-sd007-doc-sync` وضمن PR #204. لا تُنسب نتائج CI على predecessor إلى report-bearing HEAD أحدث.

 
## تحديث التنفيذ بعد تسوية الفروع — 2026-12-14 (append-only)

Production main لا يزال `668ec83928a0dcf7e522b9e0d98eae6942281d70`; لم يحدث merge جديد إلى main.

| PR | المهمة | Exact report-bearing HEAD | الحالة الحالية |
|---|---|---|---|
| #171 | AI-032 | `3fa7dfe0e8ba3a907b06ef1ce04826d88dd0d33e` | main sync مكتمل؛ CI PR/Push/CodeQL قيد التنفيذ؛ قبول presentation component فقط لا يعني تكامل Prompt 5 |
| #176 | KH-015 | `ceea153be03e14b40f19e1130bf338303665e274` | main sync مكتمل؛ CI PR/Push/CodeQL قيد الانتظار |
| #177 | KH-016 | `fe66b254f484fb2e3ffb5461ba4d465297552e00` | main sync مكتمل؛ CI PR/Push/CodeQL قيد الانتظار |
| #178 | KH-017 | `b0ada755e9d39cd51885c50a1f9034993984220b` | CHANGES_REQUIRED: تكامل renderer الإنتاجي مع AI-032 ينتظر بوابة دمج #171 |
| #200 | SD-008 | `4b593b6bb17585865683195d5eaf1ded6a65cfd1` | report reconciliation مكتمل؛ CI PR/Push/CodeQL قيد التنفيذ/الانتظار |
| #201 | SD-006 | `9acc6eef63b0d4ccd729b8869218834d4351dd01` | main sync وreport reconciliation مكتملان؛ CI PR/Push/CodeQL قيد الانتظار |
| #202 | SAH-003 | `eab169bf6172fe89ccb5fd770b92929a3c4684bd` | report synced؛ CI PR/Push/CodeQL قيد التنفيذ/الانتظار |
| #203 | SAH-004 | `130bacf75cce1b2fb53551d30e4f412886e7132f` | retry narrowed to known MavenArtifactFetcher IOException; main sync complete; CI in progress |

لا تُنقل نتائج CI من رؤوس سابقة إلى الرؤوس أعلاه. لا merge حتى اكتمال exact-head checks والمراجعة المستقلة. Prompt 17 live/device checks تبقى NOT_RUN.

 
## تصحيح حالة #178 وCI — 2026-12-14 (append-only; supersedes earlier pending-integration wording)

- **KH-017 / PR #178:** تم تنفيذ تكامل production renderer مع AI-032 على فرع KH-017. أصبح MoreHubProductionRenderer adapter يستعمل MoreHubUiPresentation وMoreHubUiRenderer المشتركتين، مع route callbacks وحالات availability/accessibility، واختبار empty state عربي. Exact report-bearing HEAD `7dd5602ff6ff3869d80116318b803a4ed4ac1f3a`. Android PR #49182463279 وPush #49182456036 IN_PROGRESS، وDynamic #49182456284 QUEUED عند آخر تحقق. لذلك لم يعد التكامل نفسه BLOCKED؛ الباقي exact-head CI والمراجعة.
- **SAH-004 / PR #203:** exact HEAD `130bacf75cce1b2fb53551d30e4f412886e7132f` — Android PR #49181891969 SUCCESS، Push #49181888020 SUCCESS، Dynamic/CodeQL #49181887742 SUCCESS.
- **KH-015 / PR #176:** exact HEAD `ceea153be03e14b40f19e1130bf338303665e274` — Android PR #49182033515 SUCCESS، Push #49182029561 SUCCESS، Dynamic/CodeQL #49182029684 SUCCESS.
- **SD-008 / PR #200:** exact HEAD `4b593b6bb17585865683195d5eaf1ded6a65cfd1` — Android PR #49182042015 SUCCESS، Push #49182037138 SUCCESS، Dynamic #49182037595 ما زال IN_PROGRESS.
- **SD-006 / PR #201:** exact HEAD `9acc6eef63b0d4ccd729b8869218834d4351dd01` — Push #49182042054 SUCCESS، Dynamic #49182041732 SUCCESS، Android PR #49182046119 IN_PROGRESS.
- **SAH-003 / PR #202:** exact HEAD `eab169bf6172fe89ccb5fd770b92929a3c4684bd` — Push #49182047456 SUCCESS، Dynamic #49182046710 SUCCESS، Android PR #49182051844 IN_PROGRESS.
- **AI-032 / PR #171:** exact HEAD `3fa7dfe0e8ba3a907b06ef1ce04826d88dd0d33e` — Push #49182026320 SUCCESS، Dynamic #49182026700 SUCCESS، Android PR #49182032412 IN_PROGRESS.
- **KH-016 / PR #177:** exact HEAD `fe66b254f484fb2e3ffb5461ba4d465297552e00` — Android PR #49182037491 SUCCESS؛ Push #49182033702 وDynamic #49182034368 ما زالا قيد التنفيذ.
- **SAH-005 / PR #204:** أي تحديث في هذا الملحق يغيّر report-bearing HEAD ويستلزم CI جديداً على الرأس الناتج؛ لا تُنقل نتائج الرأس السابق.

لم يحدث merge إلى main. لا دمج قبل اكتمال الفحوص ومراجعة كل diff. Prompt 17 device/live tests تبقى NOT_RUN.

 
## تصحيح نهائي — KH-017 compile correction / 2026-12-14 (append-only)

- KH-017 / PR #178 predecessor report HEAD `7dd5602ff6ff3869d80116318b803a4ed4ac1f3a` فشل في compile لاختبار empty state فقط بسبب غياب callback إلزامي. تم إصلاح الاستدعاء بإضافة callback فارغ في commit `77440f2c10792d40e20219ba3cb83e592e64e3e2`.
- Latest KH-017 report-bearing HEAD: `6afd35306961da34036f1cb2da1bf0ccb41cdce0`. Android PR #49182882229 وPush #49182877013 وDynamic #49182877289 كانت IN_PROGRESS/QUEUED عند آخر قراءة؛ لا PASS مدعى.
- SAH-005 docs predecessor HEAD `d60d73d6dda5b8d3277d85ad7132f1429dc004a9`: Android PR #49182691094 SUCCESS، Push #49182688876 SUCCESS، Dynamic #49182688959 IN_PROGRESS. هذا لا يثبت أي commit وثائقي لاحق.
- لا merge إلى main. جميع تقارير وفروع التاريخ محفوظة، وPrompt 17 live/device checks تبقى NOT_RUN.


## تحديث سالم — نتائج مراجعة الدفعة على exact HEADs (2026-12-14)

- خط الإنتاج لم يتغير: main `668ec83928a0dcf7e522b9e0d98eae6942281d70`؛ لا merge جديد.
- ACCEPTED: #171 (presentation فقط)، #176، #177، #200، #203. جميع تشغيلات Android PR/Push وDynamic/CodeQL على الرؤوس المذكورة في تقرير SAH-005 ناجحة.
- CHANGES_REQUIRED: #178 بسبب 6 Unit test failures موثقة في artifact #16704449241 (5 أخطاء child parent في drawer integration وواحد tag count assertion)؛ و#201 بسبب عدم اتساق inventory_fingerprints في مسار Path Scan وتأثيره المحتمل على SMART.
- #204: Android PR #49183170223 وPush #49183164022 فشلا على exact HEAD `647cb371e76d17235611e17f08d2d0d188187232` بسبب HTTP 429 من Maven Central؛ Dynamic #49183164263 SUCCESS. يلزم rerun بعد تفعيل SAH-004.
- #202 report-only exact HEAD `eab169bf6172fe89ccb5fd770b92929a3c4684bd`: Android PR/Push/Dynamic SUCCESS.
- إغلاق طابور علي وخالد موثق؛ تأكيد سعود الشخصي ما زال مطلوباً لأن سجل الإغلاق الحالي تحت حساب مالك المستودع.
- لا دمج حتى إغلاق findings وتأكيد الطوابير واكتمال CI على exact HEADs. Prompt 17 لم يبدأ؛ اختبارات الجهاز وSAF/OpenList الحية والوسائط والترقية/الاستعادة الواقعية NOT_RUN.


## تصحيح حالة الدفعة وبوابة الدمج — 2026-12-14 (append-only; supersedes earlier stale status)

**Production main:** `668ec83928a0dcf7e522b9e0d98eae6942281d70`. Main Android #49157585166 وDynamic/CodeQL #49157583962 SUCCESS على exact SHA. لا merge جديد حتى هذا التحديث.

### إغلاق طوابير الفريق
- علي: QUEUE_COMPLETE موثق في Issue #77 comment 7647411679.
- خالد: QUEUE_COMPLETE موثق في Issue #77 comment 7647487867.
- سعود: لا أنسب إليه تصريحاً شخصياً. بموجب تفويض المالك المباشر في Issue #77 comment 7693720973، تولّى سالم إغلاق نطاق SD-006..SD-008؛ الحالة الإدارية `SAUD_SCOPE_TAKEOVER_COMPLETE`. تدقيقات #182/#183/#184 مدمجة، التنفيذ الأحدث مغطى عبر #199 المدمج و#200/#201 المقبولين، والفروع التاريخية #179/#180/#181 محفوظة. هذا الاستلام المفوض يحسم نطاق العمل ولا يزعم أن سعود كتب تأكيداً شخصياً.

### قرارات المراجعة الحالية — exact report-bearing HEAD
| PR | المهمة | HEAD | القرار/الحالة | Android PR / Push / Dynamic-CodeQL |
|---|---|---|---|---|
| #171 | AI-032 | `3fa7dfe0e8ba3a907b06ef1ce04826d88dd0d33e` | ACCEPTED — presentation component فقط | #49182032412 / #49182026320 / #49182026700 SUCCESS |
| #176 | KH-015 | `ceea153be03e14b40f19e1130bf338303665e274` | ACCEPTED | #49182033515 / #49182029561 / #49182029684 SUCCESS |
| #177 | KH-016 | `fe66b254f484fb2e3ffb5461ba4d465297552e00` | ACCEPTED | #49182037491 / #49182033702 / #49182034368 SUCCESS |
| #178 | KH-017 | `232561f3255b1713b0862ea15b5d99277b8678a5` | ACCEPTED؛ الدمج بعد #171 | #49250419777 / #49250411513 / #49250411801 SUCCESS |
| #200 | SD-008 | `4b593b6bb17585865683195d5eaf1ded6a65cfd1` | ACCEPTED | #49182042015 / #49182037138 / #49182037595 SUCCESS |
| #201 | SD-006 | `664b7ae1503d34c1fd21bf053eba49dc5785a2dc` | ACCEPTED | #49250575271 / #49250566080 / #49250566337 SUCCESS |
| #202 | SAH-003 | `eab169bf6172fe89ccb5fd770b92929a3c4684bd` | تقرير سالم؛ report-only | #49182051844 / #49182047456 / #49182046710 SUCCESS |
| #203 | SAH-004 | `130bacf75cce1b2fb53551d30e4f412886e7132f` | ACCEPTED | #49181891969 / #49181888020 / #49181887742 SUCCESS |
| #204 | SAH-005 | `972f64f3687186a3df83de40d8b2262eace2f6de` | وثائق append-only؛ CI مكتمل | #49236592914 / #49236589399 / #49236590311 SUCCESS |
| #205 | SAH-006 | `c4007c913e2963b90e02f3c7214ac679719e2129` | تقرير استلام مؤقت؛ لا قبول بعد | #49252315873 / #49252304244 SUCCESS / Dynamic-CodeQL لم أتحقق من نتيجته بعد |

### Findings والإغلاق
- #178: أُغلقت أخطاء parent attachment وفصل card tags عن tags الأبناء؛ راجع سالم كامل النطاق وأصدر ACCEPTED على exact HEAD أعلاه (PR comment 7693469313).
- #201: أُغلقت مشكلة نشر/تنظيف fingerprints ضمن root في transaction واحدة، مع اختبارات nested SMART وحماية الجذور المجاورة؛ راجع سالم الملفات السبعة وأصدر ACCEPTED على exact HEAD أعلاه (PR comment 7693470053).
- #204: إعادة التحقق على exact HEAD الحالي تُظهر Android PR وPush وDynamic/CodeQL SUCCESS؛ HTTP 429 السابق لم يعد حالة CI الحالية لهذا الرأس.
- #205: Android PR وPush SUCCESS على exact HEAD الحالي؛ لا أدوّن Dynamic/CodeQL PASS قبل العثور على تشغيل يطابق هذا SHA.

### بوابة الدمج
لا دمج حتى مراجعة كل diff نهائياً والتحقق من CI على exact HEAD لكل PR، مع مراعاة اعتماد #178 على #171. بعد فتح البوابة: PR واحد في كل مرة، ثم انتظار Main CI SUCCESS على SHA الناتج قبل التالي. #205 يبقى خارج قرارات القبول/الدمج حتى توثيق Dynamic/CodeQL ومراجعة التقرير المحدّث.

Prompt 17 لم يبدأ: Android device، SAF provider حي، OpenList live، playback، install/upgrade، backup/restore الواقعي = NOT_RUN. لا اختبار محلي Gradle أو جهاز فعلي مدعى. لا تغيير على applicationId أو namespace أو signing أو version أو schema/migrations أو بيانات المستخدم أو OpenList/auth/session أو RTL/اللغتين.


---

## Current exact-head CI reconciliation — 2026-12-14 (append-only; supersedes older SAH-005 / SAH-006 rows)

**Production main remains** `668ec83928a0dcf7e522b9e0d98eae6942281d70`. No merge or direct main edit occurred.

### SAH-005 / PR #204
- Current report-bearing HEAD: `ab05e2b093b3c52ccec4bb052a7b45bd02fb9bac`.
- Android PR #49265965231: SUCCESS.
- Android Push #49265959904: SUCCESS.
- Signed Release: SKIPPED by PR workflow policy.
- Dynamic/CodeQL on this exact SHA: NOT_VERIFIED; do not carry predecessor evidence forward.

### SAH-006 / PR #205
- Current report-bearing HEAD: `b5f4280f6b2adb3902a1e0a43583c020c7918167`.
- Android PR #49270289219 and Push #49270280388: IN_PROGRESS at this update.
- The immediately preceding HEAD `e01b68a7e7be39c0041f36652391b3953183848a` had PR/Push runs #49270030684/#49270023901 cancelled after the report was updated; these are not PASS results.
- Dynamic/CodeQL on the current exact SHA: NOT_VERIFIED.

### CodeQL evidence boundary
The production repository's `.github/workflows` directory currently contains only `android-ci.yml`; no separate CodeQL workflow file was found. No exact-head CodeQL analysis for #204 or #205 could be confirmed from the connected GitHub run data. This is recorded as NOT_VERIFIED, not SUCCESS.

### Merge gate and deferred QA
No merge is authorized by this update. Complete exact-head CI and final independent diff review remain required; after the gate opens, merge one PR at a time and wait for Main CI SUCCESS after each resulting main SHA. Respect #171 before #178. Prompt 17 physical-device, live SAF/OpenList, playback, install/upgrade, and real backup/restore remain NOT_RUN.


---

## Live-state correction — 2026-12-14 (append-only; supersedes prior pending/not-verified rows)

**Production main:** `668ec83928a0dcf7e522b9e0d98eae6942281d70`. No PR has been merged in this checkpoint. Main Android CI #49157585166 and Dynamic/CodeQL #49157583962 are SUCCESS on this exact SHA. A later duplicate push run #49250852370 was cancelled; it does not erase the earlier successful exact-SHA evidence.

### Current batch — exact-head verification
| PR | HEAD | Android PR | Android Push | Dynamic/CodeQL |
|---|---|---:|---:|---:|
| #171 | `3fa7dfe0e8ba3a907b06ef1ce04826d88dd0d33e` | #49182032412 SUCCESS | #49182026320 SUCCESS | #49182026700 SUCCESS |
| #176 | `ceea153be03e14b40f19e1130bf338303665e274` | #49182033515 SUCCESS | #49182029561 SUCCESS | #49182029684 SUCCESS |
| #177 | `fe66b254f484fb2e3ffb5461ba4d465297552e00` | #49182037491 SUCCESS | #49182033702 SUCCESS | #49182034368 SUCCESS |
| #178 | `232561f3255b1713b0862ea15b5d99277b8678a5` | #49250419777 SUCCESS | #49250411513 SUCCESS | #49250411801 SUCCESS |
| #200 | `4b593b6bb17585865683195d5eaf1ded6a65cfd1` | #49182042015 SUCCESS | #49182037138 SUCCESS | #49182037595 SUCCESS |
| #201 | `664b7ae1503d34c1fd21bf053eba49dc5785a2dc` | #49250575271 SUCCESS | #49250566080 SUCCESS | #49250566337 SUCCESS |
| #202 | `eab169bf6172fe89ccb5fd770b92929a3c4684bd` | #49182051844 SUCCESS | #49182047456 SUCCESS | #49182046710 SUCCESS |
| #203 | `130bacf75cce1b2fb53551d30e4f412886e7132f` | #49181891969 SUCCESS | #49181888020 SUCCESS | #49181887742 SUCCESS |
| #204 | `453e0422905830c1e01ffff71b5b3c894dcf8cc0` | #49270868739 SUCCESS | #49270858322 SUCCESS | #49270858164 SUCCESS |
| #205 | `b5f4280f6b2adb3902a1e0a43583c020c7918167` | #49270289219 SUCCESS | #49270280388 SUCCESS | #49270280785 SUCCESS |

All ten PRs are current with main at the inspected base (compare reports `behind_by=0`). All Android PR/Push and Dynamic/CodeQL runs above identify the exact listed HEAD and completed SUCCESS. Signed Release is SKIPPED by pull_request policy; no Release PASS is claimed.

### Review decisions
- ACCEPTED: #171 (AI-032 presentation component only), #176 (KH-015), #177 (KH-016), #178 (KH-017), #200 (SD-008), #201 (SD-006), #203 (SAH-004).
- #202 is Salem's report-only SAH-003 record.
- #204 is Salem's append-only project documentation reconciliation.
- #205 is Salem's report-only temporary takeover record.
- #178 depends on #171; preserve merge order #171 first, then normal-sync #178 and rerun exact-head CI before considering its merge.
- No PR is merged or self-approved in this checkpoint. Review acceptance is not merge authorization.

### Team closure and remaining verification
- Ali QUEUE_COMPLETE: Issue #77 comment 7647411679.
- Khaled QUEUE_COMPLETE: Issue #77 comment 7647487867.
- Saud's scoped work was closed by owner-delegated takeover: Issue #77 comment 7693720973 (`SAUD_SCOPE_TAKEOVER_COMPLETE`; not a personal statement from Saud). Preserve historical branches #179/#180/#181.
- Prompt 17 real-device Android, live SAF provider, live OpenList, playback, install/upgrade, and real backup/restore remain NOT_RUN. No local Gradle/device run is claimed.
- Merge only after final batch diff/security/data/compatibility review; merge one PR at a time and require Main CI SUCCESS on each resulting main SHA before the next merge.


Operational interpretation: all submitted PR exact-head automated gates are green, but no merge has occurred. The next action is the ordered merge/revalidation cycle, not reopening completed team queues.