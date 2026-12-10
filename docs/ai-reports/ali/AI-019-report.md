# AI-019 — تقرير Prompt 8: سلامة النسخ والاستعادة والتوافق

**المنفذ:** علي  
**الحالة:** SUBMITTED — إصلاحات الجولة الثالثة مكتملة؛ HEAD `5b1bb204ce10c98bf94873c74036947c235ed717` اجتاز CI بنجاح، والـ PR ما زال Draft/Open بانتظار مراجعة سالم المستقلة.  
**المهمة:** AI-019 / Prompt 8 — Backup & Restore Integrity  
**الفرع:** `ai/ali/prompt-8-backup-restore-integrity`  
**Base:** `main` عند `eaf514d98a35ae51e69c3882c90e7285f99805da`  
**Merge commit لمزامنة main:** `323abeddc5a748a11d9b617663d139eed1556e5e`  
**آخر HEAD اجتاز CI:** `5b1bb204ce10c98bf94873c74036947c235ed717`  
**PR:** [#127](https://github.com/vbv83557-arch/SAMASSVOD/pull/127) — Draft / Open  
**CI:** [Run #48345306768](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48345306768) — SUCCESS على exact code HEAD `5b1bb204ce10c98bf94873c74036947c235ed717`؛ commit التقرير اللاحق توثيقي فقط ولا يغير كود التطبيق.

## 1. المهمة وPrompt

- **رقم المهمة:** AI-019
- **Prompt:** 8 — Backup & Restore Integrity.
- **الهدف:** ضمان رفض النسخ التالفة أو غير المتوافقة، وعدم قبول استعادة جزئية بصمت، والحفاظ على اتساق البيانات عند فشل الاستعادة أو ترقية baseline، ودعم نسخة محمية بكلمة مرور.

## 2. ما فُحص قبل التنفيذ

- قرأت آخر حالة من `docs/ALI_AUTONOMOUS_TASK_QUEUE_AR.md` و`docs/AI_WORK_ASSIGNMENTS.md` وتعليمات Prompt 8.
- راجعت التعليقات السابقة على PR #127 وملاحظات سالم التي تطلب fail-fast لكل إدخالات الاستعادة، وتمييز تعارض `CONFLICT_IGNORE` المقصود عن فشل الإدخال الحقيقي، واختبارات fault-injection وrollback.
- تحققت من `main` الحالي `a239aa3371ba0298b01244200ac54d28776bd190` ومن نجاح CI بعد دمج PR #131: [#48302932457](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48302932457) — SUCCESS على SHA نفسه.
- فحصت PRs والفروع المفتوحة لتجنب نطاق سالم. لم أعدّل `main` أو فرع سالم أو ملفات PR #129/#130/#131.
- دمجت `main` إلى فرع المهمة بعملية merge عادية، دون rebase أو force-push، في commit `f6e4854a1adeda9e0d588341621dd79cb2eaacf6`. تحقق المقارنة أن الفرع ليس behind عن base الحالي.

## 3. المشاكل التي عولجت

1. بعض إدخالات SQLite في مسارات الاستعادة كانت قد تعيد `-1` من دون exception، ما يسمح للمعاملة بالنجاح مع فقد صفوف.
2. مسار incremental restore لم يكن يضمن استبدال جميع بيانات المجموعات المختارة؛ ومن ذلك نتائج قواعد الأتمتة وسجل النشاط.
3. كان استيراد الحسابات يحتاج إلى تحديث metadata للحساب الموجود مع الحفاظ على بيانات الجلسة المحلية، وعدم خفض الحماية أو تفعيل حساب جديد من ملف النسخة.
4. كان مسار Recent Files يحتاج إلى حفظ `label` و`kind`، لا المسار ووقت الفتح فقط.
5. كان يلزم اختبار rollback بعد تطبيق الإعدادات وفشل ترقية baseline، في مساري Full وIncremental.
6. لم يكن هناك تنسيق تصدير مشفر بكلمة مرور مع تحقق من صحة كلمة المرور وسلامة ciphertext.

## 4. ما أُنجز

### 4.1 إدخالات الاستعادة والمعاملات

- أضفت مسار `insertRestoreRow` الذي يفحص rowId ويرمي exception عند فشل الإدخال، مع السماح الصريح بسياسات `CONFLICT_REPLACE` حيث يلزم.
- استخدمت `insertOrThrow` للصفوف المطلوبة في saved commands وautomation rules وautomation item results وbatch workflows وscan runs وactivity.
- أضفت التحقق من إدخال media وremote inventory، بما في ذلك مسار incremental remote inventory.
- في `sources`، يظل `CONFLICT_IGNORE` مسموحاً لتعارض URL المقصود فقط؛ بعد `-1` يتحقق الكود من وجود الصف فعلاً، وإلا يرمي exception.
- يتحقق تحديث metadata للحساب الموجود من تحديث صف واحد، وإلا تفشل الاستعادة.
- استبدال بيانات activity في incremental restore أصبح يحذف اللقطات القديمة قبل إدخال snapshot الوارد.

### 4.2 قواعد الأتمتة وبيانات Recent

- يحفظ incremental restore معرّفات automation rule الأصلية.
- يحذف نتائج القواعد القديمة قبل استيراد نتائج النسخة الجديدة، حتى لا تبقى نتائج stale.
- فشل إدخال أي نتيجة ضمن المجموعة يعيد transaction القواعد والنتائج السابقة بالكامل.
- يُصدّر ويُستورد Recent Files مع `label` و`kind` ووقت الفتح؛ وتوجد قيم افتراضية للنسخ الأقدم التي لا تحتوي الحقول.

### 4.3 سلامة الحسابات والجلسات

- يصدّر metadata غير السرية للحساب: الاسم والرابط والخطة وحالة الحماية.
- لا يصدّر `active` ولا token أو بيانات اعتماد.
- الحساب الموجود يحتفظ بحالة active المحلية وtoken وpath وsynced؛ وتُحدّث حقول metadata فقط.
- لا تُخفض قيمة الحماية الموجودة: الحماية الحالية أو الواردة أو المشتقة من AccountSafety تبقى فعالة.
- الحساب الجديد الذي يُنشأ من النسخة يكون inactive وبلا token؛ لا يحدث تفعيل ضمني.

### 4.4 Manifest والتوافق

- أضيف `appVersion` وحقول `compatibility` إلى Full وIncremental manifests.
- يرفض preview schema الأحدث أو `minReaderSchemaVersion` الذي يتطلب قارئاً أحدث.
- تبقى النسخ القديمة التي لا تحتوي حقول التوافق مقروءة وفق defaults المتوافقة.

### 4.5 التشفير بكلمة مرور

- أضيف `BackupEncryption.kt` لتشفير ملفات Full backup المحمولة باستخدام:
  - AES-256-GCM مع 128-bit authentication tag.
  - PBKDF2-HMAC-SHA256 بعدد 210,000 iteration.
  - Salt عشوائي 16-byte وnonce عشوائي 12-byte.
  - مصادقة manifest fields عبر GCM AAD.
- لا يُخزّن password أو derived key في الملف أو SharedPreferences.
- أضيفت واجهة إنشاء نسخة مشفرة مع تأكيد كلمة المرور، وواجهة فتح نسخة مشفرة تطلب كلمة المرور قبل المعاينة والاستعادة.
- كلمة المرور لا تُستعاد إذا فُقدت؛ هذا موضح للمستخدم في الواجهة.
- بقي تصدير JSON العادي متاحاً، وأضيف تنبيه واضح بأنه غير مشفر؛ خيار النسخة المحمية مخصص للملفات المحمولة الحساسة.

### 4.6 rollback وbaseline

- أصبح حفظ الإعدادات في restore متزامناً عبر `commit()`؛ فشل حفظها يطلق exception بدلاً من استمرار الاستعادة.
- أضيف seam لحقن فشل baseline writer في الاختبارات.
- اختبارات Full وIncremental تثبت أن فشل ترقية baseline بعد تطبيق الإعدادات يعيد بيانات المكتبة والإعدادات وملف baseline السابق.
- يستمر استخدام `AtomicBackupFileWriter` للترقية الذرية؛ لم أضف fallback يكتب مباشرة إلى الملف النهائي.

## 5. الملفات المتغيرة

1. `app/src/main/java/com/samavod/vod/BackupEncryption.kt` — تشفير وفك تشفير النسخ المحمولة.
2. `app/src/main/java/com/samavod/vod/BackupManager.kt` — manifest، compatibility، APIs للتشفير، rollback/settings.
3. `app/src/main/java/com/samavod/vod/MainActivity.kt` — إنشاء النسخة المشفرة وطلب كلمة المرور عند الاستعادة والتنبيه بشأن JSON العادي.
4. `app/src/main/java/com/samavod/vod/ScanDatabase.kt` — fail-fast، account/session metadata، recent files، automation results، activity replacement.
5. `app/src/test/java/com/samavod/vod/BackupRestoreIntegrityTest.kt` — 24 اختبار Robolectric في هذا الملف بعد الجولة الثالثة.
6. `docs/ai-reports/ali/AI-019-report.md` — هذا التقرير.

لم تتغير database schema أو migrations أو إعدادات التوقيع.

## 6. الاختبارات ونتائج CI

### اختبارات BackupRestoreIntegrityTest (24 اختباراً بعد الجولة الثالثة)

- رفض schema مستقبلي وreader compatibility غير مدعوم.
- وجود appVersion وcompatibility في manifest.
- رفض JSON المبتور وchecksum غير المطابق دون تعديل المكتبة.
- توافق legacy version 1 دون حقول manifest الجديدة.
- Full restore round-trip للبيانات وmetadata.
- تحديث حساب موجود مع الحفاظ على token/path/synced/session.
- عدم خفض الحماية وعدم تفعيل حساب جديد.
- الحفاظ على rule IDs واستبدال item results وRecent Files وactivity في incremental restore.
- حقن فشل إدخال remote inventory وautomation rules وautomation item results والتحقق من rollback.
- rollback لبيانات المكتبة والإعدادات وbaseline عند فشل ترقية baseline في Full وIncremental.
- encrypted backup round-trip، ورفض كلمة مرور خاطئة أو ciphertext معدل قبل تعديل البيانات.

### CI على HEAD البرمجي النهائي

- **Run:** [48328641316](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48328641316)
- **Exact report-bearing HEAD:** `71e5d89a89855693a80d2e2f0c9354fbe3f42bcd`
- Android scope guard: SUCCESS
- Android Lint: SUCCESS
- Unit tests + Robolectric + Debug APK: SUCCESS
- Artifact upload: SUCCESS
- Signed Release APK: SKIPPED لأن الحدث pull_request، وليس نجاحاً لتوقيع Release.
- **Artifact ID:** `16296878991`
- **Artifact name:** `samavod-debug-b96bb2e76344a48893947983c35f3cffe9851d20`
- **Artifact size:** 3,849,975 bytes
- Artifact SHA-256: لم أستخرجه من ملف ZIP؛ لا أضع قيمة غير متحقق منها.

ظهر فشل CI سابق [#48307810847](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48307810847) بسبب فاصل Kotlin مفقود في `onActivityResult`. حُدد السبب من سجل Gradle وأُصلح قبل HEAD النهائي؛ CI #48308756849 اجتاز Lint والاختبارات والبناء على HEAD النهائي.

- لم أشغّل Gradle محلياً؛ النجاح المعلن أعلاه من GitHub Actions فقط.
- لم أختبر هاتف Android حقيقياً أو SAF حياً أو OpenList حياً.

## 7. الفرع وPR والـ commits

- الفرع: [ai/ali/prompt-8-backup-restore-integrity](https://github.com/vbv83557-arch/SAMASSVOD/tree/ai/ali/prompt-8-backup-restore-integrity)
- PR: [#127](https://github.com/vbv83557-arch/SAMASSVOD/pull/127) — Draft / Open، لم يُدمج.
- Merge commit لمزامنة main: `f6e4854a1adeda9e0d588341621dd79cb2eaacf6`.
- آخر report-bearing HEAD اجتاز CI: `71e5d89a89855693a80d2e2f0c9354fbe3f42bcd`.
- CI النهائي: [#48328641316](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48328641316).

## 8. المخاطر والمتبقي

- ملفات JSON العادية ما زالت غير مشفرة؛ أضيف تحذير واضح وخيار Full backup مشفر. التشفير بكلمة مرور لا يغطي incremental exports حالياً.
- النسخ الداخلية المجدولة وملف baseline المحلي يظلان ضمن التخزين الخاص بالتطبيق بصيغتهما الداخلية الحالية؛ لم أغيّر تصميم التخزين المحلي/Keystore في هذه المهمة.
- كلمة مرور النسخة المشفرة لا يمكن استعادتها عند فقدانها.
- لا يوجد اختبار جهاز حقيقي أو SAF/OpenList حي.
- Signed Release غير منفذ في حدث pull_request.
- PR لا يزال بحاجة إلى مراجعة سالم واعتماده ودمجه؛ لم أدمجه بنفسي.

## 9. الخطوة التالية

مراجعة سالم المستقلة لـ PR #127، وتقرير ما إذا كانت حدود التشفير للنسخ الداخلية وIncremental exports تحتاج إلى تكليف متابعة. أبقي PR مفتوحاً Draft ولا أبدأ AI-020 قبل إغلاق AI-019 وفق الطابور.

 
## 10. استجابة مراجعة سالم — الجولة الثانية (2026-12-09)

### مزامنة main
- دمجت أحدث `main` عند `eaf514d98a35ae51e69c3882c90e7285f99805da` إلى فرع AI-019 بعملية merge عادية في `323abeddc5a748a11d9b617663d139eed1556e5e`.
- تحقق compare بعد الدمج: `behind_by = 0` بالنسبة إلى main، دون rebase أو force-push.
- بقي PR #127 والفرع الأصلي كما هما؛ لم أنشئ PR بديلاً ولم ألمس فروع سالم أو خالد.

### إغلاق ملاحظات الجولة الثانية
- أضيفت مفاتيح SettingsRepository غير السرية إلى Full/Incremental metadata: `theme_mode`, `language`, `high_contrast`, `file_grid_view`, `file_sort_order`, `file_sort_descending`, `show_file_size`, `show_file_modified`, `operation_notifications`.
- بقيت مفاتيح التوافق السابقة: `dark`, `text_scale`, `icon_scale`, `page_size`, `animations`, `auto_backup_after_full`, و`scheduled_backup_interval`.
- تطبّع القيم عبر `SettingsPolicy` و`ThemeMode.parse`، وتبقى النسخ القديمة التي لا تتضمن المفاتيح الجديدة قابلة للقراءة مع defaults المتوافقة.
- أصبح الاسترجاع يحذف مفاتيح whitelist الغائبة عن النسخة، ولا يغيّر أي SharedPreferences خارج whitelist؛ وهذا يجعل استعادة snapshot السابق دقيقة عند rollback.
- أضيف اختبار round-trip شامل لإعدادات ThemeMode.SYSTEM واللغة والتباين وGrid/Sort وإظهار الحجم/التاريخ وإشعارات العمليات.
- أضيف fault-injection بعد تطبيق الإعدادات وقبل ترقية baseline؛ يتحقق الاختبار من استرجاع الإعدادات وDB وbaseline وحذف مفتاح whitelist لم يكن موجوداً قبل الاستعادة، مع الحفاظ على مفتاح خارج whitelist.

### التحقق
- Commit التغييرات البرمجية: `da88643d838bd012293d77c75aba5576666973ed`.
- CI [48327961797](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48327961797) أُلغي بعد أن أضاف commit التقرير إلى الفرع؛ لم يُحتسب نجاحاً.
- CI النهائي [48328641316](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48328641316) اكتمل SUCCESS على exact report-bearing HEAD `71e5d89a89855693a80d2e2f0c9354fbe3f42bcd`.
- لم أشغّل Gradle محلياً؛ لا توجد بيئة Gradle محلية متاحة في هذه الجلسة. لم يُجر اختبار هاتف حقيقي أو SAF provider حي أو OpenList live.
- لا يزال التقرير `SUBMITTED`، والقرار النهائي لسالم وحده.


## 11. تحقق CI بعد إصلاحات الجولة الثانية — 2026-12-09

- **[VERIFIED]** PR #127 الحالي على exact HEAD `71e5d89a89855693a80d2e2f0c9354fbe3f42bcd`.
- GitHub Actions run [48328641316](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48328641316): SUCCESS على الحدث `pull_request` وهذا الـ SHA نفسه.
- Android scope guard: SUCCESS؛ Android Lint: SUCCESS؛ Unit tests + Robolectric + Debug APK: SUCCESS؛ Artifact upload: SUCCESS.
- Signed Release APK: SKIPPED وفق تصميم workflow لأحداث pull_request؛ لا يُسجل كاختبار توقيع ناجح.
- Artifact: `16296878991`، الاسم `samavod-debug-b96bb2e76344a48893947983c35f3cffe9851d20`، الحجم 3,849,975 bytes.
- تمت مراجعة diff الخاص بتوسيع settings whitelist وتطبيع القيم وrollback واختباري round-trip/fault-injection؛ التغيير محصور في `BackupManager.kt` و`BackupRestoreIntegrityTest.kt` ضمن commit `da88643d838bd012293d77c75aba5576666973ed`، مع تحديث التقرير.
- PR #127 يبقى Draft/Open وغير مدمج؛ القرار النهائي لسالم. لم يُنفذ Gradle محلياً أو اختبار هاتف حقيقي أو SAF/OpenList حي.

## 12. استجابة مراجعة سالم — الجولة الثالثة وإغلاق فجوات الاستعادة (2026-12-09)

### معالجة rollback للحسابات المحلية

- **[VERIFIED]** أصبحت restoreAccountMetadata تعيد معرّفات صفوف الحسابات التي أُنشئت فعلياً، وتُمرّرها مسارات Full وIncremental عبر restoreSnapshot وrestoreSnapshotReplacing وreplaceBackupCollections.
- أضيف accountRestoreSnapshot لالتقاط الحالة المحلية الدقيقة للحسابات في الذاكرة فقط: URL وtoken وpath وsynced وaccount name وtier وprotected وactive. هذه البيانات لا تُكتب في ملف النسخة الاحتياطية ولا تُسجّل في logs.
- عند فشل الاستعادة، يحذف rollback صفوف الحسابات التي أضافتها العملية الفاشلة فقط إذا بقيت في الحالة المحلية الافتراضية التي أنشأها الاستيراد، ثم يعيد الحقول الأصلية للحسابات السابقة دون حذفها أو تغيير token/path/synced/active/protection.
- أضيف اختباران مستقلان لفشل Full وIncremental بعد تطبيق metadata وقبل نجاح ترقية baseline. يتحقق الاختباران من إزالة الحساب المستورد والمحافظة على حالة الحساب المحلي السابقة.

### إغلاق فجوة Incremental automation metadata

- أضيف automationRuleItemResults إلى metadata التي يصدرها exportIncremental، وإلى مفاتيح مقارنة baseline في matchesBaselineState.
- أصبح Incremental round-trip يختبر فعلياً استبدال النتائج القديمة، والحفاظ على automation_rule IDs، وربط النتائج الجديدة بالـ rule ID الصحيح.
- الاختبار نفسه يتحقق من استعادة Recent Files مع label وkind المخصصين، لا المسار فقط.
- أضيف اختبار يحفظ timestamp الأصلي لنتيجة baseline عند إعادة بناء حالة الأساس؛ المقارنة الآن تتحقق من snapshot متطابق بدلاً من إعادة إنشاء timestamp مختلف.

### إغلاق توافق manifest

- أصبح preview يتحقق من schemaVersion المدعوم ومن أن إصدار القارئ الحالي 16 يقع داخل نطاق minReaderSchemaVersion وmaxReaderSchemaVersion.
- النسخ القديمة التي لا تحتوي كائن compatibility تظل مقبولة وفق default reader compatibility؛ أما النسخة التي تحدد maxReaderSchemaVersion أقل من 16 فتُرفض قبل أي تعديل للبيانات.
- أضيف اختبار يثبت رفض backup لا يشمل إصدار القارئ الحالي مع بقاء المكتبة دون تغيير.

### الملفات والاختبارات

- app/src/main/java/com/samavod/vod/ScanDatabase.kt — account snapshot محلي مؤقت، تتبع IDs للحسابات الجديدة، rollback دقيق.
- app/src/main/java/com/samavod/vod/BackupManager.kt — ربط rollback بالحسابات، تضمين نتائج automation في Incremental metadata/baseline comparison، والتحقق من compatibility bounds.
- app/src/test/java/com/samavod/vod/BackupRestoreIntegrityTest.kt — أصبح الملف يحتوي 24 اختباراً.
- docs/ai-reports/ali/AI-019-report.md — تحديث هذا التقرير.

### CI وArtifacts على آخر HEAD برمجي

- **[VERIFIED]** HEAD: `5b1bb204ce10c98bf94873c74036947c235ed717`.
- GitHub Actions [Run #48345306768](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48345306768): **SUCCESS** على SHA أعلاه.
- Android scope guard: SUCCESS.
- Android Lint: SUCCESS.
- Unit tests + Robolectric + Debug APK: SUCCESS.
- نتيجة الاختبارات: **347 tests, 0 failures, 0 skipped**.
- ضمنها BackupRestoreIntegrityTest: **24 tests, 0 failures, 0 skipped**.
- Artifact ID: `16305767418`.
- Artifact name: `samavod-debug-50bb7107c9384f8d115ef360b16c480a33b8c8bb`.
- Artifact size: `3,852,621 bytes`.
- Artifact ZIP SHA-256: `daca6eb78a380c8decf80b94ec8bcb21620e3ae2cdca2cdbdda373d59670d49b`.
- Debug APK SHA-256: لم أستخرج digest منفصلاً للـ APK من هذا التشغيل؛ المتاح والمتحقق هو SHA-256 لأرشيف artifact أعلاه.
- Signed Release APK: SKIPPED في حدث pull_request؛ لا أصفه بأنه build أو signing ناجح.
- CI سابق [#48342208899](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48342208899) كشف أن fault-injection tests الجديدة لم تُفعّل بسبب الاعتماد على مطابقة URL داخل JSON. عُدّل الاختبار لاستخدام marker نصي ثابت، ثم اجتاز HEAD أعلاه كامل الاختبارات.

### حدود التحقق والمتبقي

- لم أشغّل Gradle محلياً؛ نتائج البناء والاختبارات المذكورة من GitHub Actions.
- لم أختبر هاتف Android حقيقياً أو SAF provider حياً أو OpenList live.
- لم تتغير database schema أو migrations.
- PR #127 ما زال Draft/Open وغير مدمج؛ لم أطلب اعتماد التقرير نيابة عن سالم ولم أدمج PR.
- تم التحقق من run #48345306768 على exact HEAD الذي يحتوي التقرير الحالي؛ تفاصيل النتيجة والـ artifact أعلاه. PR #127 يبقى Draft/Open وغير مدمج، والقرار النهائي لسالم.



## تصحيح ما بعد الدمج — AI-019 / PR #127 (2026-12-10)

**[VERIFIED] الحالة النهائية:** ACCEPTED / MERGED بواسطة سالم. هذا الملحق يصحح الحالة التاريخية السابقة التي كانت تصف PR بأنه Draft/Open، ويحافظ على السجل القديم دون حذفه.

### الدمج والمراجعة
- PR: https://github.com/vbv83557-arch/SAMASSVOD/pull/127
- Merge commit على main: `6dfe80a596744859dbf2abd08cd03e43a439f9fd`.
- Exact accepted report-bearing PR HEAD: `5f3dbfca04080ec4096c624cd0c9d80a18d872bd`.
- قرار سالم المستقل: **ACCEPTED** بعد مراجعة تغييرات Backup/Restore وrollback والحسابات وincremental metadata والتوافق والإعدادات.

### CI على PR head المقبول
- GitHub Actions [#48346939235](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48346939235): **SUCCESS** على exact accepted HEAD أعلاه.
- Android scope guard: PASS؛ Android Lint: PASS؛ Unit/Robolectric + Debug APK: PASS؛ artifact upload: PASS.
- الاختبارات: **347 passed, 0 failures, 0 skipped**؛ منها BackupRestoreIntegrityTest: **24 passed, 0 failures, 0 skipped**.
- Debug artifact `16305937218`، الاسم `samavod-debug-4b5d26269644932e7f3b33a6dd2ccda5fb8bed6d`، الحجم 3,854,711 bytes، SHA-256 `c19eb518e937d3384246f67d0b86303a00d7fa448a5bb9fcdd7c2df6d9cac455`.
- Signed Release APK: SKIPPED في pull_request workflow؛ لا يُنسب نجاح توقيع إلى هذا التشغيل.

### CI بعد الدمج على main
- GitHub Actions [#48350627529](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48350627529): **SUCCESS** على merge SHA `6dfe80a596744859dbf2abd08cd03e43a439f9fd`.
- Android Lint، Unit/Robolectric، Debug APK، وSigned Release APK: PASS.
- Debug artifact `16307774521`، 3,853,500 bytes، SHA-256 `ce745dbe43594e325a6a488e129a2d1bc4e1a541c55195948f86c3013464b201`.
- Signed Release artifact `16307838861`، 2,671,905 bytes، SHA-256 `f77e0974842ad65298df8e2c6a3ad67a23eb09ce18c6f39e5e467b869282c9c3`.

### الحدود المتبقية
- لا تشغيل Gradle محلياً في هذه البيئة.
- لا اختبار هاتف Android فعلي أو SAF provider حي أو OpenList live؛ تبقى هذه البنود ضمن Prompt 17.
- النسخ Full المشفرة مدعومة؛ incremental portable exports ليست ضمن تغطية التشفير، كما أوضح قرار المراجعة.
- لا تغييرات schema/migrations ضمن هذا العمل.

**SUBMITTED — documentation-only post-merge correction.**


## تحقق CI لتصحيح ما بعد الدمج — 2026-12-10

**[VERIFIED]** اكتمل تشغيل CI الخاص بتحديث التقرير فقط على HEAD السابق `2c4ff1f249ad5cf373c76e8d59f9cf5b0749fc26`:

- GitHub Actions [Run #48509946867](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48509946867): **SUCCESS** على exact HEAD أعلاه.
- Android scope guard: PASS.
- Android Lint: PASS.
- Unit tests + Robolectric + Debug APK build: PASS.
- Artifact upload: PASS.
- Signed Release APK: **SKIPPED** في pull_request workflow؛ لا يُسجل كنجاح لتوقيع Release.
- Debug artifact ID: `16386081429`.
- Artifact name: `samavod-debug-3b4b59f3414932175fb97f6a9c67b9cf72b81487`.
- ZIP size: `3,853,511 bytes`.
- Artifact ZIP SHA-256: `90a4b6350ca218517fdd324de082e60a8808be109752d2c6353358994cb8133f`.
- Artifact expires: `2027-01-09T09:04:10Z`.

هذا التشغيل يثبت نجاح HEAD السابق الذي احتوى تصحيح التقرير. إضافة هذا الملحق تنشئ commit توثيقياً جديداً؛ لذلك يلزم CI جديد على exact report-bearing HEAD الناتج قبل اعتبار التسليم الحالي متحققاً بالكامل.

**حدود التحقق:** لم يُشغّل Gradle محلياً، ولم يُختبر جهاز Android حقيقي أو SAF provider حي أو OpenList live. PR #144 يبقى Draft/Open وغير مدمج، والقرار النهائي لسالم.
