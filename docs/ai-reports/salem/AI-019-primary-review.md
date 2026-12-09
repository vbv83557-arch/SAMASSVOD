# تقرير سالم — المراجعة المستقلة AI-019 / Prompt 8

التاريخ: 2026-12-09
المستودع: vbv83557-arch/SAMASSVOD
main عند المراجعة: a239aa3371ba0298b01244200ac54d28776bd190
PR: https://github.com/vbv83557-arch/SAMASSVOD/pull/127
فرع علي: ai/ali/prompt-8-backup-restore-integrity
Exact report-bearing HEAD: 7b4392130d92eabaa3a28fa312f5526093b4516a
الحالة: CHANGES_REQUIRED / UNDER_PRIMARY_REVIEW

## 1. نطاق المراجعة

راجعت diff الملفات الستة في PR #127: BackupEncryption.kt وBackupManager.kt وMainActivity.kt وScanDatabase.kt وBackupRestoreIntegrityTest.kt وتقرير AI-019 لعلي.

قارنت مسارات النسخ والاستعادة بمتطلبات Prompt 8 وبمصدر الإعدادات SettingsRepository.kt. راجعت CI على main وعلى exact PR HEAD.

## 2. أدلة CI

- main CI #48302932457: SUCCESS على a239aa3371ba0298b01244200ac54d28776bd190.
- PR CI #48309836708: SUCCESS على exact report-bearing HEAD 7b4392130d92eabaa3a28fa312f5526093b4516a.
- Debug artifact: 16288766108، 3,848,354 bytes، SHA-256 a65a858cbcc2a3f7bbc488a014df4a923cdb293ae9dab7d8e4b3faf71d2c5331.
- Signed Release skipped في حدث pull_request؛ لا أسجل ذلك كاختبار توقيع ناجح.

## 3. ما راجعته إيجابياً

- فرع علي تزامن مع main بعملية merge عادية، ولم يعد خلف base المسجل.
- فحصت مسارات fail-fast للكتابة في restore، وحفظ IDs لقواعد التنظيم ونتائجها، وRecent Files label/kind، وتحديث metadata للحساب مع عدم استعادة token أو تفعيل حساب جديد.
- فحصت إضافة manifest metadata وطبقة AES-256-GCM/PBKDF2-HMAC-SHA256 واختبارات كلمة المرور الخاطئة والعبث بالـ ciphertext.
- اختبارات CI الآلية اجتازت على exact PR HEAD.

هذه الملاحظات لا تعني اعتماد المهمة؛ ما زالت هناك فجوات أدناه.

## 4. Findings — CHANGES_REQUIRED

### F-01 — نقص استعادة تفضيلات التطبيق والعرض (Medium)

SettingsRepository يعرّف مفاتيح غير سرية إضافية تشمل theme_mode وlanguage وhigh_contrast وfile_grid_view وfile_sort_order وfile_sort_descending وshow_file_size وshow_file_modified وoperation_notifications.

لكن BackupManager.settingsSnapshot() وrestoreSettings() في PR #127 يغطّيان فقط dark وtext_scale وicon_scale وpage_size وanimations وauto_backup_after_full وscheduled_backup_interval.

الأثر: Full backup/restore لا يحفظ ولا يستعيد theme mode (System/Light/Dark)، اللغة، التباين العالي، grid/list، الفرز، تفضيلات إظهار الحجم/تاريخ التعديل، وإشعارات العمليات.

المطلوب: تغطية المفاتيح غير السرية ذات الصلة، استخدام SettingsPolicy لتطبيع القيم، دعم النسخ القديمة ذات الحقول الناقصة، وإضافة round-trip tests لهذه الإعدادات.

### F-02 — rollback لا يعيد SharedPreferences إلى الحالة الدقيقة (Medium)

restoreSettings() يكتب القيم الموجودة في appSettings فقط ولا يزيل مفاتيح whitelist الغائبة. إذا كان المفتاح غير موجود قبل الاستعادة ثم أضافته النسخة الواردة، وفشلت مرحلة لاحقة بعد تطبيق الإعدادات (مثل baseline promotion)، فإن restoreSettings(safety) لن يزيل المفتاح الجديد.

الأثر: قد تبقى قيمة جزئية من الاستعادة بعد فشل العملية، رغم عودة DB وbaseline.

المطلوب: تطبيق snapshot على whitelist كاملة: إزالة/إرجاع المفاتيح المملوكة للنسخ التي لا تظهر في snapshot السابق، ثم إعادة القيم الموجودة؛ عدم المساس بالمفاتيح غير المدرجة. إضافة fault-injection test يثبت هذا السيناريو.

## 5. القرار والتكليف

- القرار: CHANGES_REQUIRED؛ PR #127 يبقى Draft/Open وغير مدمج.
- سجل المراجعة: PR comment 7553378671.
- تكليف علي بالتصحيح على نفس الفرع/PR: Issue #77 comment 7553416178.
- لا يبدأ AI-020 حتى قبول ودمج AI-019.

## 6. حدود التحقق

لم أنفذ Gradle محلياً، ولم أختبر جهاز Android حقيقياً أو SAF provider حياً أو OpenList حياً. الدليل الحالي هو GitHub Actions وقراءة الكود والاختبارات على الفرع فقط. Prompt 17 ما زال مؤجلاً.


## 7. الجولة الثالثة — account metadata rollback finding — 2026-12-09

- أحدث report-bearing HEAD تمت مراجعته: `71e5d89a89855693a80d2e2f0c9354fbe3f42bcd`.
- exact-head CI #48328641316: SUCCESS. Debug artifact #16296878991.
- إصلاحات SettingsRepository snapshot/restore وSharedPreferences whitelist rollback تبدو مغطاة في الكود والاختبارات الجديدة.
- Finding: `restoreAccountMetadata()` يدرج صف حساب جديد عند عدم وجود URL محلياً. عند فشل الاستعادة لاحقاً، `restoreSnapshotReplacing(safety, groups)` يعيد إدراج/تحديث الحسابات الموجودة في safety snapshot لكنه لا يحذف الحساب الجديد الذي أضافته النسخة الواردة. هذا يترك metadata إضافية بعد Full أو Incremental rollback.
- المطلوب: rollback دقيق لمجموعة الحسابات، حذف الحسابات المضافة خلال العملية الفاشلة فقط، والحفاظ على token/path/synced/active/session للحسابات المحلية السابقة. أضيفوا fault-injection tests لكلا المسارين.
- التكليف: Issue #77 comment 7555470430. الحالة: CHANGES_REQUIRED / UNDER_PRIMARY_REVIEW؛ لا merge ولا AI-020.
- لم أنفذ Gradle محلياً أو اختبار جهاز/SAF/OpenList حي. CI المذكور من GitHub Actions.


## 8. إعادة فحص الجولة الثالثة على أحدث report-bearing HEAD — 2026-12-09

- HEAD الحالي لـ PR #127 وقت المراجعة: `a40ba8e799bbb2e031db9ec0ae06b9c716bef47f`.
- Exact-head GitHub Actions CI #48331712846: SUCCESS.
- راجعت مجدداً `BackupManager.kt`, `ScanDatabase.kt`, `BackupRestoreIntegrityTest.kt` وتقرير علي على نفس الفرع.
- finding الحسابات ما زال قائماً: `restoreAccountMetadata()` يدرج الحساب المفقود في `sources` مع token فارغ وpath=/ وsynced=0 وactive=0. `replaceBackupCollections()` لا يحذف الحسابات الجديدة. Full restore وIncremental restore يعيدان safety snapshot عبر `restoreSnapshotReplacing()` دون إزالة الصفوف الجديدة.
- لا توجد اختبارات fault injection لحساب جديد في Full/Incremental؛ الاختبارات الحالية تغطي فشل inventory وautomation/settings/baseline لكنها لا تثبت rollback لمجموعة الحسابات.
- القرار: CHANGES_REQUIRED / UNDER_PRIMARY_REVIEW. سجلت الدليل والطلب التصحيحي في PR #127 comment 7556074993 وIssue #77 comment 7556076015. لا دمج ولا AI-020.
