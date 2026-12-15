# KH-004 — Prompt 7: الفهرس دون اتصال (KH-004 — Prompt 7: Offline Index)

## الحالة (Status)

SUBMITTED

## النسخة المراجعة (Reviewed revision)

- Base: `9f9d9814ebe724eaa01df1dfc320c6437568d034` (`origin/main`, merged into the task branch with a normal merge)
- Final implementation commit before this report update: `b7fdfc46bff31ba6a43906806e97d8bcfdf35d89`
- Synchronization merge: `40cb208` (no rebase or force-push)
- Branch: `ai/khaled/kh-004-prompt-7-offline-index`
- Scope: شاشة Offline Index، سياسة freshness، قاعدة بيانات الجرد، واختبارات الفهرس

## الملخص التنفيذي (Executive summary)

كان ربط `OfflineIndexFreshnessPolicy` بالشاشة موجوداً جزئياً على `main`. الشاشة تستخدم `lastIndexedScan` و`lastSuccessfulIndexedScan` بدلاً من `lastScan` لبيانات الفهرس، وتعرض حالات الحساب الست والتحذير عند قدم البيانات. أُكمل المسار الناقص بإضافة حذف صريح للفهرس المحلي لكل حساب مع تأكيد المستخدم، ومنع الحذف أثناء أي فحص نشط، بما فيه `TEMP`.

عملية الحذف الجديدة تمسح جرد الحساب وسجل فحوصات الفهرس، وبيانات `scan_stage` و`inventory_fingerprints` و`temporary_scan`، وجميع صفوف الاستئناف التابعة لـ`run_id` داخل معاملة SQLite واحدة. تفحص المعاملة وجود `Running` أو `Paused` أو `Interrupted` غير منتهٍ قبل أي حذف، وترفض العملية مع rollback ورسالة واضحة ثنائية اللغة. لا تمس حساباً آخر، ولا تغيّر مخطط قاعدة البيانات، ولا تدّعي وجود مزامنة تفاضلية أو اتصال حي أثناء الاختبارات.

## النتائج والتغييرات (Findings and changes)

### [Medium] حذف الجرد وحده يترك حالة فهرس ناجحة

- Classification: Confirmed defect in the existing UI flow
- Evidence: `MainActivity.offlineIndex()` and `ScanDatabase.clearRemoteInventory()`
- Impact: حذف `remote_inventory` مع إبقاء سجل `Completed` يجعل سياسة freshness ترى عملية فهرسة ناجحة، رغم عدم وجود بيانات فهرس محلية.
- Remediation: أضيف `ScanDatabase.clearRemoteIndex(account)` ليحدد `run_id` الخاص بالحساب، ويحذف الصفوف التابعة ثم checkpoints وسجل `scan_runs`، إضافة إلى الجداول keyed by `account_url`، في معاملة واحدة. زر الواجهة يستخدم العملية الجديدة بعد تأكيد صريح.

### [Medium] سباق حذف `TEMP` أثناء فحص جارٍ

- Classification: Confirmed defect in the existing UI and data flow
- Evidence: بطاقات الحساب في `MainActivity.offlineIndex()` لا تستنتج نشاط `TEMP` من freshness، و`ScanDatabase.clearRemoteIndex(account)` هو حد الحذف المشترك.
- Impact: كان يمكن للحذف أن يتجاوز حالة `TEMP Running`، فيحذف checkpoint وhistory وبيانات مؤقتة بينما ما زال الفحص يعمل.
- Remediation: أضيف `hasActiveScan(account)` لإخفاء الزر أثناء الفحص، وأضاف `clearRemoteIndex()` فحصاً داخل المعاملة يمنع الحذف الذري أثناء `Running` أو `Paused` أو `Interrupted`. عند السباق تظهر رسالة عربية/إنجليزية ولا تزال البيانات محفوظة.

## الملفات المنفذة (Implemented files)

- `app/src/main/java/com/samavod/vod/MainActivity.kt`
  - زر حذف الفهرس المحلي لكل حساب.
  - تأكيد ثنائي اللغة.
  - منع الحذف أثناء أي فحص نشط، بما فيه `TEMP`.
- `app/src/main/java/com/samavod/vod/ScanDatabase.kt`
  - `clearRemoteIndex(account)` ذرياً لكل بيانات الفهرسة والاستئناف التابعة للحساب.
- `app/src/test/java/com/samavod/vod/OfflineIndexFreshnessDatabaseTest.kt`
  - حذف حساب واحد مع الحفاظ على الحساب الآخر.
  - بقاء الحساب الآخر وسجلّه وcheckpoint الخاص به.
  - إزالة `scan_stage` و`inventory_fingerprints` و`temporary_scan` وصفوف الاستئناف التابعة للحساب المحذوف.
  - إعادة الفهرسة واستبعاد `TEMP` من آخر فهرس ناجح.
  - رفض حذف `TEMP Running` مع بقاء inventory وtemporary scan وcheckpoint وchild rows وhistory للحساب A، ثم السماح بالحذف بعد `Cancelled` مع بقاء الحساب B.
  - assertion مباشر على خلو `scan_runs` للحساب A بعد الحذف.
- `app/src/test/java/com/samavod/vod/OfflineIndexFreshnessPolicyTest.kt`
  - لم يتغير منطق الحالات السابق؛ الاختبارات القائمة تغطي `Empty`, `Indexing`, `Up To Date`, `Outdated`, `Sync Failed`, و`Offline`.
- `docs/ai-reports/khaled/KH-004-prompt-7-offline-index.md`
  - تقرير التسليم.

## تغطية الاختبارات (Test coverage)

- Tested: `git diff --check`.
- Tested by code inspection: عزل الحسابات في `remote_inventory` والجداول keyed by `account_url`، إزالة child rows لكل `run_id`، استبعاد `TEMP` عبر `lastIndexedScan`، حفظ آخر فهرس ناجح بعد فشل لاحق، وعدم عرض الحذف أثناء أي فحص نشط.
- Blocked: تشغيل Gradle محلياً؛ `gradlew` غير موجود ولا توجد أداة `gradle` نظامية في بيئة التنفيذ.
- CI الأول على guard run [48506122613](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48506122613) فشل لأن اختبار العزل القائم كان يحذف حساب A مع `checkpointA` في حالة `Running`؛ لم يكن فشل compile أو guard.
- CI على الإصلاح النهائي run [48507070218](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48507070218) نجح على implementation HEAD `b7fdfc46bff31ba6a43906806e97d8bcfdf35d89`: Android Lint، اختبارات الوحدة/Robolectric، وبناء Debug APK. Signed release متخطى لأن PR Draft.
- بعد ذلك تمت مزامنة الفرع مع `main` الحالي `9f9d9814ebe724eaa01df1dfc320c6437568d034` بدمج عادي في `40cb208`. CI بعد المزامنة run [48509899821](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48509899821) نجح في Android Lint، اختبارات الوحدة/Robolectric، وDebug APK. Signed release متخطى لأن PR Draft. Artifact `16385404535`، الحجم 3,854,210 bytes، وبصمة ZIP `0fa1bd3625a9f7d80db782c7c6fef3a515cb4a1902c110603f2232c97482b97c`.
- Not Tested: جهاز Android فعلي، Instrumentation، مزود SAF حقيقي، أو خادم OpenList حي.

## تغطية الحسابات واللغات (Account and language coverage)

- الحسابات: الحذف يستخدم `account_url` في جميع عمليات SQLite، ولا يزيل جرد حساب آخر.
- العربية والإنجليزية: نص الزر والتأكيد والحالات الموجودة في الشاشة ثنائية اللغة.
- RTL/LTR: الشاشة الحالية تتبع اتجاه التطبيق عبر `LanguageManager` و`UiKit`.
- TEMP: لا يُحتسب ضمن الفهرس الناجح عبر الاستعلامات القائمة.

## التسليم (Handoff)

- Related issue: Issue #77
- Draft PR: [#137](https://github.com/vbv83557-arch/SAMASSVOD/pull/137)
- Decision owner: Salem
- Delivery state: SUBMITTED فقط؛ لا قبول أو دمج ذاتي.
