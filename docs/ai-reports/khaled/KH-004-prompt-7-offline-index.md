# KH-004 — Prompt 7: Offline Index

## Status

SUBMITTED

## Reviewed revision

- Base: `6dfe80a596744859dbf2abd08cd03e43a439f9fd` (`origin/main`)
- Final implementation commit: `cf19904db201b51523e678956650a00525d25fdd`
- Branch: `ai/khaled/kh-004-prompt-7-offline-index`
- Scope: شاشة Offline Index، سياسة freshness، قاعدة بيانات الجرد، واختبارات الفهرس

## Executive summary

كان ربط `OfflineIndexFreshnessPolicy` بالشاشة موجوداً جزئياً على `main`. الشاشة تستخدم `lastIndexedScan` و`lastSuccessfulIndexedScan` بدلاً من `lastScan` لبيانات الفهرس، وتعرض حالات الحساب الست والتحذير عند قدم البيانات. أُكمل المسار الناقص بإضافة حذف صريح للفهرس المحلي لكل حساب مع تأكيد المستخدم، ومنع الحذف أثناء الفهرسة.

عملية الحذف الجديدة تمسح جرد الحساب وسجل فحوصات الفهرس، وبيانات `scan_stage` و`inventory_fingerprints` و`temporary_scan`، وجميع صفوف الاستئناف التابعة لـ`run_id` داخل معاملة SQLite واحدة. لا تمس حساباً آخر، ولا تغيّر مخطط قاعدة البيانات، ولا تدّعي وجود مزامنة تفاضلية أو اتصال حي أثناء الاختبارات.

## Findings and changes

### [Medium] حذف الجرد وحده يترك حالة فهرس ناجحة

- Classification: Confirmed defect in the existing UI flow
- Evidence: `MainActivity.offlineIndex()` and `ScanDatabase.clearRemoteInventory()`
- Impact: حذف `remote_inventory` مع إبقاء سجل `Completed` يجعل سياسة freshness ترى عملية فهرسة ناجحة، رغم عدم وجود بيانات فهرس محلية.
- Remediation: أضيف `ScanDatabase.clearRemoteIndex(account)` ليحدد `run_id` الخاص بالحساب، ويحذف الصفوف التابعة ثم checkpoints وسجل `scan_runs`، إضافة إلى الجداول keyed by `account_url`، في معاملة واحدة. زر الواجهة يستخدم العملية الجديدة بعد تأكيد صريح.

### [Low] إمكانية الحذف أثناء فحص جارٍ

- Classification: Confirmed UI risk
- Evidence: بطاقات الحساب في `MainActivity.offlineIndex()` كانت تعرض الإجراء دون تمييز حالة `INDEXING`.
- Impact: حذف سجل الفحص أثناء تشغيله قد يفصل عملية الفحص عن حالتها المحفوظة.
- Remediation: لا يظهر زر الحذف عندما تكون الحالة `INDEXING`.

## Implemented files

- `app/src/main/java/com/samavod/vod/MainActivity.kt`
  - زر حذف الفهرس المحلي لكل حساب.
  - تأكيد ثنائي اللغة.
  - منع الحذف أثناء `INDEXING`.
- `app/src/main/java/com/samavod/vod/ScanDatabase.kt`
  - `clearRemoteIndex(account)` ذرياً لكل بيانات الفهرسة والاستئناف التابعة للحساب.
- `app/src/test/java/com/samavod/vod/OfflineIndexFreshnessDatabaseTest.kt`
  - حذف حساب واحد مع الحفاظ على الحساب الآخر.
  - بقاء الحساب الآخر وسجلّه وcheckpoint الخاص به.
  - إزالة `scan_stage` و`inventory_fingerprints` و`temporary_scan` وصفوف الاستئناف التابعة للحساب المحذوف.
  - إعادة الفهرسة واستبعاد `TEMP` من آخر فهرس ناجح.
- `app/src/test/java/com/samavod/vod/OfflineIndexFreshnessPolicyTest.kt`
  - لم يتغير منطق الحالات السابق؛ الاختبارات القائمة تغطي `Empty`, `Indexing`, `Up To Date`, `Outdated`, `Sync Failed`, و`Offline`.
- `docs/ai-reports/khaled/KH-004-prompt-7-offline-index.md`
  - تقرير التسليم.

## Test coverage

- Tested: `git diff --check`.
- Tested by code inspection: عزل الحسابات في `remote_inventory` والجداول keyed by `account_url`، إزالة child rows لكل `run_id`، استبعاد `TEMP` عبر `lastIndexedScan`، حفظ آخر فهرس ناجح بعد فشل لاحق، وعدم عرض الحذف أثناء `INDEXING`.
- Blocked: تشغيل Gradle محلياً؛ `gradlew` غير موجود ولا توجد أداة `gradle` نظامية في بيئة التنفيذ.
- CI على إصلاح الكود: run [48504300117](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48504300117) نجح على exact implementation HEAD `cf19904db201b51523e678956650a00525d25fdd`. نجح Android Lint، واختبارات الوحدة/Robolectric، وبناء Debug APK. فشل run [48503612156](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48503612156) سابقاً بسبب import ناقص في الاختبار، ثم أُصلح وأُعيد التشغيل بنجاح.
- Not Tested: جهاز Android فعلي، Instrumentation، مزود SAF حقيقي، أو خادم OpenList حي.

## Account and language coverage

- الحسابات: الحذف يستخدم `account_url` في جميع عمليات SQLite، ولا يزيل جرد حساب آخر.
- العربية والإنجليزية: نص الزر والتأكيد والحالات الموجودة في الشاشة ثنائية اللغة.
- RTL/LTR: الشاشة الحالية تتبع اتجاه التطبيق عبر `LanguageManager` و`UiKit`.
- TEMP: لا يُحتسب ضمن الفهرس الناجح عبر الاستعلامات القائمة.

## Handoff

- Related issue: Issue #77
- Draft PR: [#137](https://github.com/vbv83557-arch/SAMASSVOD/pull/137)
- Decision owner: Salem
- Delivery state: SUBMITTED فقط؛ لا قبول أو دمج ذاتي.
