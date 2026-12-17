# SAMAVOD — مخطط قاعدة البيانات وترحيلاتها

## تصحيح حالي — 2026-12-16
- **إصدار مخطط SQLite في الكود: 22** (لا 19/20/21 كما في لقطات أقدم أدناه)؛ رُفع في PR #237 مع تصفير `sources.token`. مرجع التنفيذ `ScanDatabase.kt` على `main` عند `a9b38b9`.
- 25 جدولًا، بلا مفاتيح أجنبية وبلا WAL حاليًا؛ هوية الحساب نص URL؛ مثيلات متعددة بلا مالك واحد — تحسينات مرحلة المخاطر، لا ادعاء إصلاح.
- عمود `sources.token` ما زال في مخطط schema 22 لكنه مصفّر وميت وظيفيًا منذ PR #237؛ إزالته النهائية بترحيل لاحق، وrollback لا يجب أن يعيد كتابته.
---


- **مرجع اللقطة:** main عند commit ‏2e6d7a9b6c32a5b89d7a0800206fce2c97336222.
- **ملف التنفيذ المرجعي:** app/src/main/java/com/samavod/vod/ScanDatabase.kt.
- **اسم القاعدة:** samavod.db.
- **SQLiteOpenHelper version:** 20.
- **تحذير:** هذه وثيقة جرد بنيوي ووظيفي. تعريف SQL في ScanDatabase.kt هو المرجع النهائي لأي عمود أو قيد أو فهرس؛ حدّث هذه الوثيقة في PR أي Migration.

## 1. مجموعات الجداول

| الجدول | الغرض | أعمدة/مفاتيح مهمة |
|---|---|---|
| media | فهرس ملفات الجهاز | id، name، uri UNIQUE، size، mime، modified، hash، scanned |
| operations | سجل النشاط | id، action، detail، time |
| sources | تعريف حساب OpenList | id، url UNIQUE، token legacy column، path، synced، account_name، tier، protected، active |
| favorites | المفضلة السحابية | account_url، path، label، kind؛ UNIQUE(account_url,path) |
| recent_locations | المسارات المفتوحة حديثاً | account_url، path، opened؛ UNIQUE(account_url,path) |
| recent_files | الملفات المفتوحة حديثاً | account_url، path، opened؛ UNIQUE(account_url,path) |
| operation_queue | طابور عمليات الملفات | id، type، source، target، total، completed، status، error، created، updated، resume_payload، account_scope_known |
| operation_accounts | الحسابات المرتبطة بالعملية | operation_id، account_url؛ المفتاح المركب |
| remote_inventory | الجرد السحابي المعتمد | account_url، path؛ المفتاح المركب، مع name/is_dir/size/modified/mime/hash/scanned |
| scan_runs | سجل عمليات الفحص | account_url، mode، started، finished، item_count، status، error، added_count، modified_count، deleted_count، requests_made، folders_skipped، requests_avoided، retry_count، current_path |
| app_clipboard | حافظة النسخ/القص | ترتيب العنصر، حساب المصدر، المسار، العملية، الاسم والبيانات الوصفية |
| saved_batch_commands | أوامر جماعية محفوظة | name، mode، first_arg، second_arg، created |
| automation_rules | قواعد التنظيم | شروط الامتداد والنص والحجم والتاريخ والمسار والحساب، target_path، move، enabled، priority، last_run_at، last_result |
| automation_rule_item_results | نتائج كل عنصر في تنفيذ القاعدة | rule_id، operation_id، item_path، status، error، updated_at؛ UNIQUE(operation_id,item_path) |
| batch_workflows | سير عمل جماعي محفوظ | شروط المطابقة، rename_mode، first_arg، second_arg، action، target_path، created |
| scan_stage | نتائج فحص مرحلية | account_url، path، بيانات الملف؛ مفتاح مركب |
| inventory_fingerprints | بصمات الجرد المعتمد | account_url، path، fingerprint، algorithm، created |
| backup_history | سجل النسخ الاحتياطي | backup_id، created، size، sha256، destination، status |
| remote_scan_checkpoint | نقطة استئناف الفحص السحابي | run_id، account_url، mode، root، created، active_path، next_page، page_total، first_page_fingerprint |
| remote_scan_pending | مجلدات تنتظر الفحص | run_id، path، id |
| remote_scan_visited | المجلدات التي تمت زيارتها | run_id، path؛ مفتاح مركب |
| remote_scan_items | عناصر الفحص المؤقتة | run_id، path، بيانات الملف؛ مفتاح مركب |
| remote_scan_fingerprints | بصمات الفحص المؤقت | run_id، path، fingerprint |
| remote_scan_page_items | عناصر الصفحات المحفوظة | run_id، folder_path، page_num، item_path؛ مفتاح مركب |
| temporary_scan | فهرس/نتيجة مؤقتة للفحص | account_url، path، بيانات الملف، root، created؛ مفتاح مركب |

## 2. ملاحظات ملكية البيانات

- بيانات الجرد السحابي في remote_inventory مرتبطة بالحساب عبر account_url.
- المفضلة والمسارات الحديثة والملفات الحديثة مرتبطة أيضاً بـ account_url.
- operation_accounts تربط العملية بحساب واحد أو أكثر، وتدعم معرفة نطاق الحساب. الحقل account_scope_known يميز النطاق المعروف من السجلات القديمة التي لم يكن لها نطاق محفوظ.
- scan_stage وinventory_fingerprints وtemporary_scan مرتبطة بالحساب والمسار.
- جداول remote_scan_* مرتبطة بـ run_id، ويجب تنظيفها عند انتهاء أو استبدال الفحص وفق وظائف ScanDatabase.
- لا تخلط بين قاعدة البيانات الدائمة وبيانات الفحص المرحلية أو المؤقتة.

## 3. تسلسل الترحيلات

| الانتقال | التغيير المسجل في الكود |
|---|---|
| 1 → 2 | إضافة بيانات الحساب account_name/tier/protected/active، وإنشاء favorites وrecent_locations وoperation_queue |
| 2 → 3 | إنشاء remote_inventory |
| 3 → 4 | إنشاء scan_runs |
| 4 → 5 | إنشاء app_clipboard |
| 5 → 6 | إنشاء saved_batch_commands |
| 6 → 7 | إنشاء automation_rules الأساسية |
| 7 → 8 | إضافة resume_payload إلى operation_queue |
| 8 → 9 | إنشاء recent_files |
| 9 → 10 | إنشاء batch_workflows |
| 10 → 11 | إنشاء scan_stage وinventory_fingerprints وbackup_history والفهارس المرتبطة |
| 11 → 12 | إضافة added_count وmodified_count وdeleted_count إلى scan_runs |
| 12 → 13 | إنشاء جداول استئناف الفحص السحابي: checkpoint/pending/visited/items/fingerprints |
| 13 → 14 | إضافة حالة الصفحة إلى checkpoint وإنشاء remote_scan_page_items |
| 14 → 15 | إضافة حقول telemetry إلى scan_runs: requests_made وfolders_skipped وrequests_avoided وretry_count وcurrent_path |
| 15 → 16 | استدعاء createScanTelemetrySupport مرة أخرى؛ الدالة تتحقق من وجود الأعمدة قبل الإضافة، فلا تضيف الأعمدة المكررة |
| 16 → 17 | إنشاء temporary_scan |
| 17 → 18 | إضافة account_scope_known وإنشاء operation_accounts وفهرس الحساب ثم backfill للسجلات القديمة |
| 18 → 19 | إضافة enabled وpriority وشروط الحجم والتاريخ والمسار والحساب وبيانات آخر تشغيل إلى automation_rules |

ملاحظة: onCreate ينشئ البنية الحالية مباشرة، بينما onUpgrade ينفذ سلسلة الترحيلات على قواعد البيانات الأقدم. لا تستنتج من جدول الترحيلات أن كل حالة بيانات قديمة اختُبرت على جهاز فعلي؛ اختبارات الترحيل الآلية لا تغني عن اختبار ترقية نسخة مثبتة.

## 4. الفهارس المعرّفة صراحة

- idx_operation_accounts_account على operation_accounts(account_url).
- idx_remote_account_dir على remote_inventory(account_url,is_dir).
- idx_scan_runs_account على scan_runs(account_url,started).
- idx_scan_pending_run على remote_scan_pending(run_id,id).

راجع المصدر قبل إضافة فهرس جديد أو تغيير ترتيب أعمدة مفتاح مركب.

## 5. علاقة نسخة SQLite بصيغة النسخ الاحتياطي

هناك رقمان مستقلان يجب عدم الخلط بينهما:
- SQLiteOpenHelper schema version في main: 19.
- BackupManager يكتب schemaVersion: 16 في ملف النسخ الاحتياطي.

رقم النسخة داخل ملف النسخ الاحتياطي يصف تنسيق الملف، وليس إصدار SQLite. أي تغيير في بنية قاعدة البيانات لا يفرض تلقائياً تغيير صيغة النسخ، والعكس صحيح. يجب مراجعة BackupManager واختبارات التوافق قبل تغيير أي منهما.

## 6. سياسة إضافة Migration

1. ارفع رقم SQLiteOpenHelper بمقدار واحد فقط.
2. أضف ترحيلاً متسلسلاً داخل onUpgrade، مع مراعاة قاعدة قديمة جداً تمر بجميع الانتقالات.
3. اجعل إنشاء الجداول والفهارس آمناً عند إعادة الاستدعاء عند الحاجة باستخدام IF NOT EXISTS أو فحص PRAGMA.
4. لا تحذف أو تعيد تسمية عمود/جدول دون خطة نقل بيانات واضحة.
5. أضف اختبارات من إصدارات سابقة متعددة، لا من الإصدار السابق فقط.
6. أضف اختبار حفظ واستعادة النسخة الاحتياطية إذا تأثرت المجموعة.
7. حدّث هذه الوثيقة وسجل المشكلات وقائمة QA.
8. لا تعتبر الاختبار ناجحاً إلا إذا أرفق CI نتيجته الفعلية.

## 7. نقاط تحتاج تدقيقاً مستقبلياً

- العمود token ما زال موجوداً في sources لأسباب توافقية؛ AccountRepository الحالي يخزن الرمز في SecureStore ويستدعي db.saveSource(normalized,"")، لكن ينبغي اختبار/معالجة أي قيمة قديمة باقية في العمود من إصدارات سابقة.
- راجع سياسة الاحتفاظ بسجلات العمليات والبيانات المؤقتة.
- راجع الفهارس على الجداول الكبيرة مع أحجام بيانات واقعية.
- راجع سيناريوهات استعادة قاعدة قديمة مع عمليات وفحوصات غير مكتملة.
- لا تحذف جداول أو أعمدة قديمة لمجرد أنها غير ظاهرة في الواجهة قبل التأكد من عدم استخدامها في التصدير أو الاستعادة.

## 8. المصدر

ScanDatabase.kt هو المرجع الوحيد لتعريف الجداول والترحيلات. اختبارات ScanDatabaseMigrationTest.kt تغطي حالات ترحيل آلية، ويجب إضافة أي حالة جديدة إلى الاختبار نفسه أو ملف اختبار متخصص.


## تحديث مخطط قاعدة البيانات بعد PR #72 — 2026-12-06

- **SQLiteOpenHelper version الحالي:** 20.
- **Migration 19→20:** إنشاء جدول `automation_rule_item_results` وفهرسه.
- **الجدول الجديد:**

| العمود | النوع | الغرض |
|---|---|---|
| id | INTEGER PRIMARY KEY AUTOINCREMENT | معرّف سجل النتيجة |
| rule_id | INTEGER NOT NULL | القاعدة التي نفذت العنصر |
| operation_id | INTEGER NOT NULL | العملية المرتبطة |
| item_path | TEXT NOT NULL | مسار العنصر |
| status | TEXT NOT NULL | Completed / Failed / Not attempted |
| error | TEXT NOT NULL DEFAULT '' | تفاصيل الخطأ أو سبب عدم المحاولة |
| updated_at | INTEGER NOT NULL | وقت تسجيل النتيجة |

- قيد UNIQUE على `(operation_id,item_path)`، وفهرس `idx_rule_item_results_rule(rule_id,operation_id)`.
- تصدير saved snapshot يتضمن نتائج العناصر، والاستعادة تعيدها بعد استبدال القواعد؛ اختبار `backupAndRestorePreserveAdvancedAutomationRuleSettings` يغطي ذلك.
- لا توجد تغييرات على applicationId أو إصدار التطبيق أو إعدادات التوقيع.
- المرجع النهائي لتعريف SQL والترحيل هو `ScanDatabase.kt`، واختبارات `ScanDatabaseMigrationTest.kt`.



## تحديث مرجع قاعدة البيانات — 2026-12-09 (main بعد PR #125)

- المرجع الحالي: `6860614ff9e7e2fda201aa5d4310609c935e4375`.
- تحقق مباشر من `ScanDatabase.kt`: قيمة `SQLiteOpenHelper` في main هي **21**، وMigration 20→21 تنفذ `upgradeRecentFiles(db)` وتضيف `label` و`kind` إلى `recent_files` عند غيابهما.
- PR #125 أضاف اختباراً فقط ولم يغير schema أو migration.
- تعديلات `ScanDatabase.kt` في PR #127 (فحص أخطاء إدخال restore) غير مدمجة؛ لا تعتبرها جزءاً من مخطط main.
- لا توجد migration جديدة ضمن تحديث التوثيق الحالي.

## تحديث بعد KH-004 / PR #137 — 2026-12-10

- دمج KH-004 في main commit af8588652b978bac1f13c7e2c2750d7350774871.
- التغيير حذف بيانات الفهرس وسجل الفحص والحالات التابعة للحساب داخل transaction؛ لا يغير schema أو SQLiteOpenHelper version 21 ولا يضيف migration.
- الحماية من حذف فهرس أثناء Running/Paused/Interrupted scan، بما في ذلك TEMP، تتم داخل المعاملة قبل أي DELETE.
- main CI #48521640724 SUCCESS: Lint وUnit/Robolectric وDebug APK وSigned Release APK.
- يبقى المرجع لتعريف الجداول والترحيلات ScanDatabase.kt واختبارات ScanDatabaseMigrationTest.kt.


## قيد التغيير ضمن Prompts 1–5 وPrompt 17 — 2026-12-10

المهام الجديدة لا تمنح إذناً تلقائياً لتغيير schema أو migrations. يجب على المالك إثبات الحاجة، تحديد ملف/ترحيل محدد في allowlist، توثيق التوافق مع بيانات المستخدم، وإضافة اختبارات آلية مناسبة ضمن PR. لا حذف أو إعادة إنشاء قاعدة بيانات ولا reset لبيانات المستخدم. Prompt 17 يتحقق من migrations/upgrade/restore/data preservation فقط؛ لا يكتب schema أو production code فيه.
