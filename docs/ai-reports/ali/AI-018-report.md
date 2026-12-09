# AI-018 — تقرير Prompt 6: موثوقية Scan & Backup

**المنفذ:** علي  
**الحالة:** SUBMITTED  
**الفرع:** `ai/ali/prompt-6-scan-backup-reliability`  
**Base:** `23380e158b9a79eb0f985449b402299584dfb9a0`  
**PR:** [#124](https://github.com/vbv83557-arch/SAMASSVOD/pull/124)  
**Implementation commit:** `c33a2118c6ca590604f2e473456b808f22a276e3` (merge of latest main into isolated task branch)  
**النطاق:** تغطية deterministic لمسارات Scan & Backup دون اختبار SAF/OpenList حي.

## ما فُحص قبل التنفيذ

- آخر `main` المعروف قبل المهمة: `e55083a6ecc9b779c1acdd81cc367c14a1578be3`.
- PR #121 السابق وملفاته واختباراته؛ لم أعدل فرعه أو أعد استخدام تقريره التاريخي.
- PR #119 يملك تغييرات مفتوحة في `MainActivity.kt`، لذلك لم ألمس هذا الملف لتجنب تعارض نطاق سالم.
- `ScanEngine` و`ScanDatabase.pruneLocalTree` و`BackupManager` و`ScheduledBackupService` واختبارات checkpoint الحالية.
- وثيقة الطابور: AI-018 يتطلب تغطية cancellation/permission/partial reads وatomic backup failures، مع تأجيل QA الحي إلى Prompt 17.

## ما أُنجز

1. فصل مصدر بيانات المسح المحلي خلف `LocalScanSource` مع تطبيق Android افتراضي يستخدم `DocumentsContract` و`ContentResolver`، للسماح باختبارات deterministic دون SAF حي.
2. إضافة `unreadableCount` و`isPartial` إلى `LocalScanResult` حتى لا تختفي أخطاء قراءة المحتوى خلف نتيجة اكتمال عادية؛ تبقى metadata مفهرسة إذا تعذر فتح stream.
3. إضافة اختبارات Robolectric لمسارات:
   - رفض صلاحية الشجرة `SecurityException` مع الحفاظ على الفهرس السابق.
   - فشل قراءة محتوى ملف مع تسجيل metadata والإبلاغ عن partial result.
   - إلغاء المسح بعد أول عنصر مع عدم تنفيذ prune وحفظ السجل القديم.
   - قراءة محتوى ناجحة وحساب SHA-256.
4. احتفظت بتغييرات atomic backup writer واختباراته، والتحقق من scheduled backup قبل الحفظ، واختبارات استعادة remote scan checkpoint الموجودة في قاعدة الفرع. لم أغيّر ملفاتها في هذه الشريحة.

## الملفات المتغيرة في PR #124

- `app/src/main/java/com/samavod/vod/AtomicBackupFileWriter.kt`
- `app/src/main/java/com/samavod/vod/BackupManager.kt`
- `app/src/main/java/com/samavod/vod/ScanEngine.kt`
- `app/src/main/java/com/samavod/vod/ScheduledBackupService.kt`
- `app/src/test/java/com/samavod/vod/AtomicBackupFileWriterTest.kt`
- `app/src/test/java/com/samavod/vod/RemoteScanCheckpointRecoveryTest.kt`
- `app/src/test/java/com/samavod/vod/ScanEngineReliabilityTest.kt`
- `docs/ai-reports/ali/AI-018-report.md`

أُغلق PR #121 كنسخة superseded لصالح PR #124. لم أُبقِ تقرير AI-018 جديداً تحت مسار secondary-chatgpt؛ تقرير AI-002 التاريخي وحده محفوظ ضمن مجلد ali وفق تحديث main.

## الاختبارات والنتائج

- `ScanEngineReliabilityTest`: أضيفت 4 حالات Robolectric؛ **لم تُشغّل محلياً في هذه الجلسة**.
- `AtomicBackupFileWriterTest`: 3 حالات موجودة في قاعدة الفرع؛ يلزم تشغيل CI على HEAD النهائي.
- `RemoteScanCheckpointRecoveryTest`: 3 حالات موجودة في قاعدة الفرع؛ يلزم تشغيل CI على HEAD النهائي.
- CI السابق لـ PR #121 على HEAD `6ec3e51b9f755f1b76a2de1a4def161b0dcf0966` فشل قبل بدء أي steps؛ jobs بلا logs صالحة (`BlobNotFound`). لا أعدّه فشل كود أو نجاحاً.
- CI run [48257716546](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48257716546) بدأ على HEAD `0378aa5bd0df5650c658018ffe21bf680017ea94`، ثم أُلغي قبل تنفيذ Android Lint أو Unit/Robolectric أو Debug APK؛ لا توجد نتيجة اختبار صالحة. التشغيل التالي [48257826024](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48257826024) على HEAD التقرير انتهى cancelled دون jobs. Signed Release skipped في PR workflow. CI الأخضر على exact HEAD ما زال BLOCKED / NOT_VERIFIED.
- لم أنفذ `assembleDebug` أو Android Lint محلياً لعدم توفر checkout/بيئة Gradle ضمن أدوات هذه الجلسة.

## المراجعة الذاتية والقيود

- لم ألمس `main` أو فروع سالم.
- لم أغيّر schema أو OpenList contract أو credentials أو signing.
- فشل قراءة المحتوى اختياري: تبقى metadata مفهرسة ويظهر العدد الجزئي في النتيجة.
- **متبقٍ:** ربط حالة partial بواجهة المستخدم يتطلب تعديل `MainActivity.kt`، وهو ضمن نطاق PR #119 المفتوح لسالم حالياً؛ تجنبت تعارضه. يجب تنسيق هذا الربط لاحقاً أو تنفيذه بعد تحرير الملف.
- لا يوجد اختبار جهاز Android حقيقي أو SAF حي أو OpenList حي؛ مؤجل إلى Prompt 17.

## المخاطر والخطوة التالية

- يلزم CI أخضر على آخر HEAD، ومراجعة نتائج اختبارات Robolectric الفعلية قبل قبول المهمة.
- بعد إغلاق نطاق MainActivity المتعارض، يجب أن تعرض الواجهة أن بعض الملفات تعذرت قراءة محتواها بدلاً من صياغة نجاح كامل.
- تبقى النسخة الذرية السابقة محفوظة عند فشل الكتابة وفق الاختبارات الموجودة، على أن يثبت CI هذا السلوك على الفرع النهائي.

**التسليم:** SUBMITTED — المراجعة والاعتماد والدمج من صلاحية سالم فقط.
