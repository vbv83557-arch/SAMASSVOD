# AI-019 — تقرير Prompt 8: سلامة النسخ والاستعادة والتوافق

**المنفذ:** علي  
**الحالة:** SUBMITTED — إصلاح CI مضاف؛ التحقق النهائي من CI على HEAD الأحدث قيد الانتظار ومراجعة سالم مطلوبة.  
**الفرع:** `ai/ali/prompt-8-backup-restore-integrity`  
**Base:** `main` عند `6860614ff9e7e2fda201aa5d4310609c935e4375`  
**PR:** [#127](https://github.com/vbv83557-arch/SAMASSVOD/pull/127) (Draft / Open)  
**آخر Commit إنتاجي:** `f8827de19b145fc7cd2ba8bed79e976f21a7a19c`  
**CI بعد إصلاح السبب:** [Run #48274142972](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48274142972) — قيد التنفيذ عند تحديث التقرير.

## 1. المهمة وPrompt

- **رقم المهمة:** AI-019
- **Prompt:** 8 — Backup & Restore integrity.
- **الهدف:** تقوية التحقق من سلامة ملفات النسخ الاحتياطي، توافق الإصدارات القديمة، وصحة التراجع عند فشل الاستعادة.

## 2. ما فُحص قبل التنفيذ

- آخر `main` الموثق: `6860614ff9e7e2fda201aa5d4310609c935e4375`.
- `docs/ALI_AUTONOMOUS_TASK_QUEUE_AR.md` و`docs/AI_WORK_ASSIGNMENTS.md`، Prompt 8 وسجل Prompts 0–17.
- `BackupManager.kt`, `ScanDatabase.kt`, واختبارات `BackupManagerRegressionTest` و`BackupManagerIncrementalTest`.
- الفروع وPRs المفتوحة. PR #124 (AI-018) وPR #126 التابع لسالم لم يتم تعديلهما، ولم يتم تعديل أي ملف من نطاقهما.
- راجعت مسار format/schemaVersion/checksum/recordCounts، واستبدال snapshot، وrollback، واستبعاد account access tokens من التصدير.

## 3. المشاكل المكتشفة

### المشكلة الأولى — فشل اختبار التراجع في CI

- CI السابق [#48272436333](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48272436333) اكتمل بـ **309 tests, 1 failure**.
- Android Lint نجح، لكن الاختبار `failedFullRestoreRollsBackLocalFavoritesAndRulesTogether` فشل عند السطر 220.
- تقرير Gradle التفصيلي أثبت: `expected java.lang.IllegalStateException to be thrown, but nothing was thrown`.
- سبب الفشل: مسار `restoreSnapshot` كان يستخدم `SQLiteDatabase.insert()` لإدخال صفوف النسخة. هذه الدالة قد تعيد `-1` عند فشل الإدخال بدلاً من رمي استثناء؛ لذلك لم يصل فشل إدخال قاعدة الأتمتة المحقون بالـ trigger إلى طبقة الاستعادة، ولم يبدأ rollback كما يتوقع الاختبار.

### المشكلة الثانية — احتمال قبول استعادة جزئية بصمت

- ليست مجرد مشكلة في الاختبار؛ استخدام `insert()` داخل معاملة الاستعادة يسمح بإخفاء فشل إدخال صفوف من مجموعات النسخة، وقد ينتج عنه استيراد ناقص يبدو ناجحاً.
- هذا يهدد اتساق بيانات النسخة الاحتياطية، خصوصاً القواعد وسجلات المسح وسجلات النشاط والأوامر وسير العمل.

### حدود إضافية لم يثبتها التنفيذ الحالي

- لم يثبت الفحص وجود دعم تشفير أرشيف النسخ أو كلمة مرور؛ لذلك لا أدعي دعم أو اختبار هذه الميزات.
- اختبار legacy هو payload version 1 مبسط مولّد من export الحالي بعد إزالة الحقول الأحدث، وليس ملفاً تاريخياً أصلياً من إصدار منشور.
- الاختبارات الآلية لا تغني عن اختبار ترقية واستعادة على جهاز Android حقيقي أو SAF أو OpenList حي؛ هذه تبقى ضمن Prompt 17.

## 4. ما أُنجز والإصلاح

أضيف ملف Robolectric جديد يضم ستة اختبارات:

1. `futureFormatVersionIsRejectedBeforeExistingLibraryChanges` — رفض schema مستقبلي حتى مع checksum صحيح، مع حماية البيانات الحالية.
2. `truncatedBackupIsRejectedWithoutMutatingExistingLibrary` — رفض JSON المبتور قبل تعديل الفهرس.
3. `checksumMismatchIsRejectedBeforeExistingLibraryChanges` — رفض بيانات تم العبث بها دون SHA-256 مطابق.
4. `legacyVersionOneBackupWithoutNewerManifestFieldsRemainsReadable` — التوافق مع payload قديم يفتقد حقول manifest الأحدث.
5. `fullRestoreRoundTripPreservesFavoritesRulesIndexAndMetadata` — التحقق من استعادة الفهرس وhash والمخزون البعيد والحسابات دون credentials والمفضلة والمسارات الحديثة وقواعد التنظيم ونتائجها وfingerprints وscan runs وإعدادات العرض المسموح بها.
6. `failedFullRestoreRollsBackLocalFavoritesAndRulesTogether` — حقن فشل SQLite والتحقق من عودة الملفات والمفضلة وقواعد التنظيم إلى الحالة السابقة.

**الإصلاح الإنتاجي بعد فشل CI:**
- استبدلت `insert()` بـ `insertOrThrow()` في مساري استعادة البيانات:
  - `replaceBackupCollections`
  - `restoreSnapshot`
- شمل ذلك صفوف saved batch commands وautomation rules وbatch workflows وscan runs وactivity.
- أصبح فشل إدخال أي صف ضمن هذه المسارات مرئياً للمعاملة؛ وبذلك يمكن لمسار الاستعادة التقاطه وتنفيذ rollback بدلاً من قبول استعادة جزئية بصمت.
- لم أغيّر database schema أو migrations.

## 5. الملفات المتغيرة

1. `app/src/test/java/com/samavod/vod/BackupRestoreIntegrityTest.kt` — ستة اختبارات جديدة.
2. `app/src/main/java/com/samavod/vod/ScanDatabase.kt` — جعل فشل إدخال صفوف الاستعادة يرمي استثناءً في مساري الاستعادة.
3. `docs/ai-reports/ali/AI-019-report.md` — التقرير الحالي.

## 6. الاختبارات ونتائجها

- **CI القديم:** Android Lint SUCCESS؛ Unit tests FAILED بسبب اختبار rollback واحد؛ 309 tests completed / 1 failed. تم تنزيل artifact وقراءة تقرير Gradle HTML للتحقق من نص الاستثناء، وليس الاعتماد على تخمين من stack trace.
- **بعد الإصلاح:** CI [#48274381397](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48274381397) اكتمل بنجاح على HEAD `7ee8f76d759fcd9d4918635aed2e7ebe859c4753` المطابق لرأس PR وقت التحقق. Android Lint وUnit/Robolectric وDebug APK build ورفع التقارير كلها SUCCESS. هذا يؤكد نجاح الاختبار الذي كان يفشل سابقاً ضمن مجموعة الاختبارات على هذا الـ HEAD.
- **تشغيل محلي:** لم أشغّل Gradle محلياً، ولا أدعي ذلك.
- **Signed Release:** skipped في حدث pull_request، وليس دليلاً على نجاح توقيع Release.
- **جهاز حقيقي / SAF / OpenList حي:** لم يتم اختبارها.

## 7. رابط الفرع وPR وCommit

- الفرع: [ai/ali/prompt-8-backup-restore-integrity](https://github.com/vbv83557-arch/SAMASSVOD/tree/ai/ali/prompt-8-backup-restore-integrity)
- PR: [#127](https://github.com/vbv83557-arch/SAMASSVOD/pull/127)
- Commit إصلاح الإنتاج: [f8827de19b145fc7cd2ba8bed79e976f21a7a19c](https://github.com/vbv83557-arch/SAMASSVOD/commit/f8827de19b145fc7cd2ba8bed79e976f21a7a19c)
- HEAD الذي نجح عليه CI: [7ee8f76d759fcd9d4918635aed2e7ebe859c4753](https://github.com/vbv83557-arch/SAMASSVOD/commit/7ee8f76d759fcd9d4918635aed2e7ebe859c4753)
- CI الناجح: [#48274381397](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48274381397). تحديث التقرير الحالي سيولد commit وCI جديدين؛ يجب انتظار ذلك الـ CI للتحقق من أحدث HEAD.

## 8. المخاطر والمتبقي

- تأكد نجاح اختبار trigger والتراجع ضمن CI #48274381397 على HEAD `7ee8f76d759fcd9d4918635aed2e7ebe859c4753`. تحديث التقرير ينتج HEAD أحدث ويتطلب تحقق CI جديد.
- تحويل إدخالات مجموعات الاستعادة إلى `insertOrThrow` يجعل أخطاء الكتابة مرئية، لكنه لا يمثل تغطية لكل فشل محتمل في كل طبقات التخزين.
- التشفير/كلمة المرور غير مثبتين ولم تتم إضافتهما.
- اختبار Android الحقيقي وSAF وOpenList الحي ما زال متبقياً.
- لا تعديل على `main`، ولا دمج أو اعتماد PR، ولا حذف فروع أو تقارير تاريخية، ولا تعديل لملفات سالم.

## 9. الخطوة التالية

CI #48274381397 نجح على HEAD `7ee8f76d759fcd9d4918635aed2e7ebe859c4753`. بعد حفظ هذا التحديث، أتحقق من CI الناتج على HEAD الجديد؛ ثم أرسل حالة التسليم النهائية إلى Issue #77 وأترك PR مفتوحاً لمراجعة سالم المستقلة. لا أبدأ AI-020 قبل إغلاق AI-019 وفق الطابور.
