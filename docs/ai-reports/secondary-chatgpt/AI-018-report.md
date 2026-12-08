# AI-018 — Prompt 6: Scan & Backup reliability coverage

- **المنفذ:** علي (ChatGPT الثاني)
- **الحالة:** SUBMITTED — PARTIAL / BLOCKED بانتظار CI صالح ومراجعة سالم
- **الفرع:** `ai/chatgpt-secondary/ai-018-backup-atomic-write`
- **PR:** https://github.com/SACM871/SAMASSVOD/pull/121
- **Base:** `e55083a6ecc9b779c1acdd81cc367c14a1578be3`
- **HEAD عند فتح PR:** `7fe3e245d71fe567e6fba913725ac960681cc4c8`

## ما فُحص

- جلبت أحدث `main` وقرأت تعليمات الوكلاء، نقطة البداية، سجل توزيع المهام، طابور AI-017–AI-026، مواصفات Prompt 6 وسجل المشاكل.
- تحققت من PRs المفتوحة. PR #120 الخاص بـ AI-017 مستقل ومملوك لسالم؛ لم أعدّل فرعه أو ملفاته.
- راجعت `ScanDatabase` و`RemoteLibraryScanner` و`RemoteScanService` و`ScanEngine` و`BackupManager` و`ScheduledBackupService` والاختبارات الحالية ذات الصلة.

## ما نُفّذ

1. إضافة `AtomicBackupFileWriter`: يكتب إلى ملف مؤقت بجوار الوجهة، ينفذ flush عبر `fd.sync()`، ثم يرقّي الملف المكتمل إلى الوجهة. عند فشل الكتابة يحذف المؤقت ويترك النسخة السابقة كما هي.
2. تعديل النسخ المجدول للتحقق من صحة JSON/checksum عبر `BackupManager.preview` قبل الحفظ، ثم استخدام الكتابة الذرية.
3. استخدام الكاتب الذري لحفظ incremental full-baseline بدلاً من fallback يكتب مباشرة فوق baseline عند فشل rename.
4. إضافة اختبارات للكتابة الناجحة، واستبدال نسخة موجودة، وفشل/انقطاع الكتابة ومحاكاة امتلاء التخزين، والتحقق من بقاء النسخة السابقة وعدم ترك ملف نهائي ناقص.
5. إضافة اختبارات Robolectric لاستعادة مؤشر صفحة الفحص بعد interruption، والاحتفاظ بالمخزون المنشور عند وجود checkpoint جزئي، وتنظيف checkpoint عند الإلغاء دون نشر عناصر جزئية.

## الملفات المتغيرة

- `app/src/main/java/com/samavod/vod/AtomicBackupFileWriter.kt` — جديد.
- `app/src/main/java/com/samavod/vod/ScheduledBackupService.kt`.
- `app/src/main/java/com/samavod/vod/BackupManager.kt`.
- `app/src/test/java/com/samavod/vod/AtomicBackupFileWriterTest.kt` — جديد.
- `app/src/test/java/com/samavod/vod/RemoteScanCheckpointRecoveryTest.kt` — جديد.

## الاختبارات وCI

- أُضيفت 6 حالات اختبار جديدة: 3 لسلامة الكتابة الذرية و3 لاستعادة checkpoint والإلغاء وحماية المخزون السابق.
- **لم أتمكن من تشغيل Gradle محلياً ضمن بيئة GitHub المتاحة لهذه الجلسة.**
- CI PR #121: run #48019033691 على HEAD أعلاه.
  - المحاولة الأولى: فشل job الاختبارات قبل تنفيذ أي steps؛ `steps=null`.
  - أُعيد تشغيل الوظيفة الفاشلة مرة واحدة؛ المحاولة الثانية فشلت بالطريقة نفسها قبل steps.
  - تنزيل logs أعاد `BlobNotFound`، ولا توجد مخرجات Gradle أو test report يمكن منها إثبات فشل برمجي أو نجاح.
  - Signed Release APK تم تخطيه في سياق PR.
- **النتيجة:** CI غير صالح للتحقق؛ لا أحتسبه PASS ولا أستنتج منه فشل الاختبارات.

## ما لم يُغطَّ بعد / الحدود

- لم تُضف بعد اختبارات فعلية لـ SAF storage-permission denial أو partial content-read failures في `ScanEngine`، ولا تحقق شامل من progress/result UI؛ هذه فجوات متبقية ضمن AI-018 وتحتاج توسعة منفصلة.
- لم يُنفّذ SAF فعلي أو OpenList حي أو اختبار هاتف/Emulator. الاختبارات الحية مؤجلة إلى Prompt 17.
- لا توجد تغييرات في schema أو migrations أو OpenList API أو credentials.
- PR #121 يبقى Draft/Open وغير مدمج. يلزم تشغيل CI صالح على HEAD حديث ومراجعة diff من سالم قبل القبول أو الدمج.

## الخطوة التالية

إصلاح/استكمال تغطية SAF permission وpartial-read/progress ضمن نطاق AI-018، ثم إعادة CI على آخر commit صالح. تبقى الحالة SUBMITTED ولا يوجد ادعاء بالاكتمال أو الاعتماد.
