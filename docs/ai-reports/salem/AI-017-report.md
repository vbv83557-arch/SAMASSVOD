# AI-017 — اختبارات الحالات الطرفية لعرض مدير الملفات (AI-017 — File Manager presentation edge tests)

- **الحالة:** ACCEPTED / MERGED.
- **المالك:** سالم.
- **PR:** [#125 — Test: verify File Manager presentation edge cases on current main](https://github.com/vbv83557-arch/SAMASSVOD/pull/125).
- **فرع التنفيذ:** `ai/salem/ai-017-presentation-edge-tests-current-main-v2`.
- **Exact PR HEAD:** `efef56dde03d730d205a10f174338ec625b90d71`.
- **Merge commit / current main at merge:** `6860614ff9e7e2fda201aa5d4310609c935e4375`.
- **PR CI:** [48262155170](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48262155170) — Android Lint PASS، Unit/Robolectric PASS، Debug APK PASS، artifact upload PASS. Signed Release skipped في PR workflow.
- **Post-merge main CI:** [48263147169](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48263147169) — SUCCESS في Android Lint وUnit/Robolectric وDebug APK وSigned Release APK.
- **Artifacts بعد الدمج:** Debug ID `16264465924` (3,829,746 bytes)، Release ID `16263623975` (2,658,054 bytes).

## التغطية المدمجة

1. المجلد الفارغ: صفر عناصر، لا صفحات إضافية، وليس كبيراً.
2. حدود المجلد الكبير لأحجام الصفحة 50 و100 و200.
3. بقاء loaded/total counts في الرسالة العربية والإنجليزية.
4. التمييز بين انتهاء الجلسة 401 ومنع الصلاحية 403 برسائل عربية مختلفة.

## حدود القبول

- التغيير test/report-only؛ لا تغييرات إنتاجية أو schema أو OpenList API أو بيانات المستخدم أو signing.
- PR #120 أغلق كـ superseded بعد دمج #125؛ الفرع والتاريخ محفوظان.
- هذه الشريحة لا تغلق Prompt 2 بالكامل؛ تبقى حالات pagination/request lifecycle وstale responses/cancellation وحالات UI الأخرى ضمن النطاق المتبقي.
- لا يوجد QA هاتف فعلي أو SAF provider حي أو OpenList live؛ هذه تبقى DEFERRED / NOT_RUN إلى Prompt 17.
