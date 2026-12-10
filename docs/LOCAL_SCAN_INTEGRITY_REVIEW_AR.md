# إصلاح سلامة الفهرس المحلي ونتيجة الفحص

**التاريخ:** 2026-12-06  
**الفرع:** `fix/local-scan-index-reconciliation-dec06-chatgpt`

## المشكلة

كان الفحص المحلي يضيف أو يحدث العناصر في جدول `media`، لكنه لا يزيل سجلات الملفات التي حُذفت أو نُقلت من مجلد SAF. لذلك يمكن أن تبقى عناصر قديمة في نتائج البحث والإحصائيات والمكررات. كما كان `ScanEngine` يلتقط الاستثناء ويسجله ثم يستدعي callback بعدد العناصر فقط؛ واجهة التطبيق لا تستطيع التمييز بين فحص مكتمل وفحص فاشل أو ملغى. وأخيراً، إذا أعاد مزود SAF قيمة `null` من `ContentResolver.query` كان المسح يتعامل معها بصمت كأن المجلد فارغ.

## التغيير

1. أضيف `ScanDatabase.pruneLocalTree` لحذف سجلات الفهرس القديمة داخل شجرة SAF المختارة فقط، باستخدام بادئة URI محددة ومقارنة وقت المسح.
2. لا ينفذ التنظيف إلا بعد اجتياز الشجرة بالكامل دون إلغاء أو استثناء. الفحص الجزئي أو الملغى لا يحذف سجلات قد تكون صحيحة.
3. أصبحت نتيجة الفحص `LocalScanResult` وتحمل عدد العناصر، وحالة الإلغاء، ورسالة الخطأ، وعدد السجلات القديمة التي أزيلت.
4. أصبحت نتيجة `ContentResolver.query == null` خطأ صريحاً بدلاً من اعتباره مجلداً فارغاً.
5. تعرض الواجهة رسالة مختلفة للفشل والإلغاء والاكتمال، مع عدد السجلات القديمة التي أزيلت.

## الاختبارات

أضيف `LocalScanIndexPruningTest` ليتحقق من:
- حذف السجلات القديمة ضمن شجرة SAF المحددة بعد نجاح المسح.
- الاحتفاظ بالعناصر التي حدثت أثناء المسح.
- عدم المساس بسجلات شجرة أخرى.

لم يتم تشغيل Gradle محلياً؛ يلزم CI قبل اعتماد الإصلاح.

## حدود الاختبار

هذه اختبارات قاعدة بيانات آلية، ولا تثبت بعد سلوك كل مزود SAF على هاتف فعلي. يلزم اختبار حذف/نقل ملف فعلياً ثم إعادة الفحص، واختبار رفض صلاحية المجلد وانقطاع الفحص، ضمن QA الجهاز في Prompt 17.


## نتيجة الدمج والتحقق — 2026-12-06

- **الحالة:** مدمج في `main` عبر PR #60، commit `5ac84e77be64f5ea1dbf701a7fb4e031cda6eb5a`.
- **CI على PR:** [47665980809](https://github.com/SACM871/SAMASSVOD/actions/runs/47665980809) — success: Android Lint وUnit Tests وDebug APK.
- **CI على main بعد الدمج:** [47682294833](https://github.com/SACM871/SAMASSVOD/actions/runs/47682294833) — success: Lint وUnit Tests وDebug APK وSigned Release APK.
- لم يُشغّل Gradle محلياً في جلسة إعداد PR؛ دليل التنفيذ المتاح هو CI أعلاه.
- لا تزال اختبارات مزود SAF الحقيقي مطلوبة: حذف/نقل ملف فعلياً ثم إعادة الفحص، رفض صلاحية الشجرة، انقطاع المسح/إلغاؤه، والتأكد من بقاء السجلات القديمة عند الفشل أو الإلغاء. لا يعتبر نجاح CI اختبار جهاز.


## حالة الدمج والتكامل اللاحق

- PR #60 الذي طبق reconciliation للفهرس المحلي وفحص scan completion مدمج في main.
- PR #72 دمج لاحقاً فوق main بعد PR #60 و#70؛ حافظ على منطق SAF وأكمل تكامل Prompt 12 دون إعادة كتابة آلية الفحص المحلي.
- مرجع main بعد PR #72: `2e6d7a9b6c32a5b89d7a0800206fce2c97336222`.
- الاختبار اليدوي لمزود SAF على جهاز فعلي لا يزال ضمن Prompt 17، ولا يُعتبر منجزاً من CI.


## مراجعة AI-018 الأولية — 2026-12-09 (لقطة تاريخية تم تجاوزها)

- **ملاحظة تاريخية أُغلقت:** في هذه اللقطة كان `AndroidLocalScanSource.children` يجمع أبناء المجلد، وكان مطلوباً streaming traversal. أصلح علي ذلك لاحقاً في HEAD `5a3176f891d877d41b329ded2714f867024cbff9` باستخدام iterative traversal وإغلاق Cursor قبل استعلام المجلد التالي؛ راجع نتيجة المراجعة أدناه.
- LocalScanResult يحتوي unreadableCount/isPartial، لكن MainActivity.startScan لا يعرض partial للمستخدم بعد. يلزم رسالة ar/en وعدد الملفات، واختبارات منفصلة success/error/cancelled/partial وحالة error مع unreadableCount.
- **نتيجة CI تاريخية على HEAD سابق:** run `48257988072` سجل فشل اختبارين من 309 في `AtomicBackupFileWriterTest`. عولجت مشكلة seam لاحقاً؛ لا تنسب هذه النتيجة إلى HEAD الحالي.
- اختبارات RemoteScanCheckpointRecovery الحالية DB-level فقط؛ لا تثبت استئناف RemoteLibraryScanner end-to-end.
- لا يوجد دليل جهاز SAF فعلي أو OpenList live؛ لا تغير حالة QA إلى PASS قبل الاختبار الحي.


## متابعة مراجعة AI-018 — 2026-12-09، 09:05 UTC

- في HEAD الجديد 013744ac3a52dc4e021a04034f13963e9266d823، استبدل علي تجميع قائمة الأطفال بواجهة forEachChild التي تستهلك Cursor تدريجياً وتغلقه بـ use وتفحص cancellation أثناء iteration؛ ملاحظة الذاكرة السابقة معالجة في الكود.
- أضاف BackupOutput seam واختبار فشل كتابة جزئية، واختبار فشل promotion مع الحفاظ على النسخة السابقة وإزالة temp.
- ما زالت نتيجة isPartial/unreadableCount لا تصل إلى MainActivity؛ فرع startScan يعرض النجاح الكامل لكل نتيجة لا تحمل error/cancelled. يلزم إصلاح UI واختبار الحالات الأربع، بما فيها error مع unreadableCount.
- لا يوجد اختبار ScheduledBackupService يثبت ترتيب التحقق/الكتابة قبل DB record.
- CI 48266500079 cancelled أثناء lint ولم يبدأ Unit tests؛ لا يعتبر PASS أو code failure.
- اختبارات RemoteScanCheckpointRecovery ما زالت DB-level ولا تثبت استئناف RemoteLibraryScanner end-to-end.



## نتيجة مراجعة AI-018 بعد الإصلاح — 2026-12-09

- HEAD PR #124: `5a3176f891d877d41b329ded2714f867024cbff9`.
- تم استبدال recursion داخل callback بـ iterative traversal باستخدام `ArrayDeque`; يتم إغلاق Cursor الحالي قبل فتح مجلد آخر، وتُعالج بيانات الملفات أثناء streaming.
- اختبار depth 1,200 يقيس عدم تداخل Cursors، واختبار cancellation يثبت عدم زيارة المجلدات المتبقية بعد الإلغاء.
- أضيف Presenter يربط SUCCESS/PARTIAL/ERROR/CANCELLED برسائل عربية وإنجليزية، واختبار combined-state يثبت أولوية ERROR عند اجتماع cancelled وProvider failed وunreadableCount.
- CI [48278297997](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48278297997) SUCCESS على exact HEAD؛ artifact `16269384443`.
- المراجعة البرمجية لهذه الملاحظات اجتازت فحص سالم. يبقى تحديث تقرير علي بالـ SHA/CI/artifact ثم CI جديد على exact report-bearing HEAD قبل ACCEPTED/merge.
- لا تزال اختبارات SAF provider الحقيقي وOpenList live والهاتف الفعلي مؤجلة إلى Prompt 17؛ لا يثبتها اختبار fake أو CI.



## الحالة الحالية بعد المراجعة المستقلة — 2026-12-09

- HEAD الذي راجعه سالم: `5a3176f891d877d41b329ded2714f867024cbff9`.
- اجتاز الكود مراجعة iterative traversal، واختبار عمق 1,200 مستوى وعدم تداخل Cursors، واختبار cancellation، وcombined-state presenter بالعربية والإنجليزية، واختبارات atomic write/promotion وScheduledBackupService.
- CI `48278297997` نجح على exact HEAD: Android Lint وUnit/Robolectric وDebug APK/artifact upload؛ artifact `16269384443`. Signed Release skipped في pull_request.
- لا يزال AI-018 ينتظر تحديث تقرير علي بنتيجة CI/artifact ثم CI جديد على exact report-bearing HEAD. الحالة UNDER_PRIMARY_REVIEW وليست ACCEPTED.
- لا يثبت ذلك اختبار SAF provider حقيقي أو هاتف أو OpenList live؛ تبقى هذه NOT_RUN إلى Prompt 17.

## تحديث سلامة الفهرس بعد دمج KH-004 — 2026-12-10

- PR #137 / KH-004 مدمج في main عند af8588652b978bac1f13c7e2c2750d7350774871.
- clearRemoteIndex(account) ينفذ حذف بيانات الحساب في SQLite transaction واحدة، ويتحقق داخل المعاملة من عدم وجود scan غير منتهٍ بحالة Running/Paused/Interrupted؛ يشمل ذلك TEMP.
- تتم إزالة checkpoint child rows حسب run_id، مع مسح remote_inventory وscan_stage وinventory_fingerprints وtemporary_scan وscan_runs للحساب المحدد فقط.
- الاختبارات تثبت بقاء حساب B وcheckpoint الخاص به عند حذف A، ورفض الحذف أثناء TEMP النشط، ثم نجاحه بعد Cancelled.
- CI PR #48510909204 SUCCESS على exact KH-004 HEAD؛ main CI #48521640724 SUCCESS على merge SHA بما فيه Signed Release.
- لا schema version أو migration جديدة؛ لا تغيير في إصدار SQLiteOpenHelper (21). لم يجر اختبار جهاز أو SAF/OpenList live.

## حالة ما بعد دمج KH-004 — 2026-12-10

- KH-004/#137 merged في main؛ حذف فهرس الحساب transactionally مع إعادة التحقق من active scan داخل المعاملة.
- حالات Running/Paused/Interrupted وTEMP تمنع الحذف؛ child rows تزال حسب run_id؛ عزل الحسابات مثبت بالاختبارات.
- Main CI #48521640724 SUCCESS بعد دمج KH-004، ثم main CI #48526302431 SUCCESS بعد PR #143 docs merge.
- لا device/SAF/OpenList live QA مثبت.

---

## ملاحظة ما بعد دمج اختبارات علي — 2026-12-10
- AI-021/#145 وAI-022/#147 وAI-027/#91 وAI-028/#99 لا تغير أي كود إنتاجي أو مسار فهرسة/حذف/ترحيل؛ إضافات اختبارية وتقارير فقط.
- Main CI #48536320448 SUCCESS على `43cd331e2ebbc9623bee20d01f958f6a92824cc1`. لا يستبدل ذلك اختبار Local Scan/SAF على جهاز فعلي أو فحص بيانات حية؛ تبقى تلك البنود ضمن Prompt 17.
