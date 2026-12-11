

## ملحق 2026-12-11 — CI exact-head

- Report-bearing HEAD قبل هذا الملحق: `337ff11748b348f27c6344fd3639b2ae61f2f10c`.
- GitHub Actions run: [48814118350](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48814118350).
- النتيجة: `FAILURE / NOT STARTED`؛ لم يبدأ job التنفيذ فعلياً. Annotation GitHub يذكر: `The job was not started because recent account payments have failed or your spending limit needs to be increased.`
- لذلك لا أسجل Unit/Robolectric/Lint/Debug APK كـPASS، ولا يوجد artifact لهذا التشغيل. هذا عائق حسابي خارجي، وليس دليلاً على فشل الاختبارات أو نجاحها.
- التشغيل البديل `SAMASSVOD_CI#1` ما زال `OPEN / NOT MERGED / NOT RUNTIME-VERIFIED`، لذلك لا يمكن استخدامه كبديل exact-head حالياً.
- الحالة تبقى `SUBMITTED`، وتحتاج إعادة تشغيل CI بعد معالجة قيد billing أو دمج/تحقق مسار CI البديل ذي `source_ref`.
