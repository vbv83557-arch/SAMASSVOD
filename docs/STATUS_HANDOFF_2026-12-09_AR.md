# تقرير التسليم والحالة الحالية — SAMASSVOD

**التاريخ:** 2026-12-09  
**المستودع:** `vbv83557-arch/SAMASSVOD`  
**آخر main:** `6860614ff9e7e2fda201aa5d4310609c935e4375`  
**حالة CI main:** SUCCESS — [run 48263147169](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48263147169)

## 1. ما تم اعتماده ودمجه

### AI-017 — Prompt 2 (شريحة اختبارات presentation edge)
- PR #125 مدمج في main بالـ commit أعلاه.
- CI على exact PR HEAD [48262155170](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48262155170) نجح في Android Lint وUnit/Robolectric وDebug APK ورفع artifact.
- CI بعد الدمج [48263147169](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48263147169) نجح في Lint وUnit/Robolectric وDebug APK وSigned Release APK.
- يغطي: empty directory، حدود large-directory لأحجام 50/100/200، رسائل ar/en، والتمييز بين HTTP 401 و403.
- PR #120 أغلق superseded؛ الفرع القديم محفوظ.
- **الحد:** هذا لا يغلق Prompt 2 بالكامل.

## 2. المهمة التي تحتاج تصحيحاً

### AI-018 — Prompt 6 / PR #124
- الحالة: Draft/Open — CHANGES_REQUIRED.
- HEAD: `d155107697a0bda58c8204341ecb206c52a8eae5`.
- CI [48257988072](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/48257988072): Android Lint نجح، لكن 309 tests completed و2 failed في AtomicBackupFileWriterTest (assertThrows عند السطرين 39 و66). Debug APK بُني ورُفع، لكن workflow فشل بسبب الاختبارات.
- المطلوب: إصلاح حقن فشل الكتابة، partial UI ar/en واختبار success/error/cancelled/partial، streaming SAF traversal، فشل promotion/rename، ScheduledBackupService integration، وفصل DB checkpoint tests عن remote scanner end-to-end.
- لا دمج قبل exact-head CI أخضر ومراجعة مستقلة للكود والبيانات.

## 3. طلبات السحب المفتوحة التي تحتاج متابعة

| PR | الحالة | الإجراء |
|---|---|---|
| #124 | AI-018 / CHANGES_REQUIRED | انتظار إصلاح علي وإعادة CI |
| #91 | AI-009 / base قديم | إعادة reconciliation وCI؛ DB tests لا تغلق UI |
| #99 | AI-011 / base قديم | إعادة reconciliation وCI ونقل التقرير إلى مسار ali |
| #122 | توثيق Draft / base e550 قديم | تحديثه على main الحالي |
| #113 | توثيق قديم | لا يدمج؛ superseded عند اعتماد تحديث موحد |
| #71 | توثيق قديم | لا يدمج؛ superseded عند اعتماد تحديث موحد |
| #83 | خطة قديمة | لا يدمج؛ superseded عند اعتماد تحديث موحد |

## 4. قواعد العمل الحالية

- تقارير علي القديمة والجديدة تحت `docs/ai-reports/ali/`; المسار `docs/ai-reports/secondary-chatgpt/` متوقف.
- تقارير سالم تحت `docs/ai-reports/salem/` فقط.
- لا تعديل على فروع علي من سالم؛ التنسيق عبر [Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77).
- لا حذف لفروع أو تقارير تاريخية؛ أغلق PR متقادماً فقط بعد دمج بديله وتوثيق سبب الإغلاق.
- لا تعتبر CI/Robolectric دليلاً على اختبار هاتف أو SAF أو OpenList حي.

## 5. ما لم يُنفذ

- Prompt 17 لم يبدأ.
- هاتف حقيقي، SAF provider حي، OpenList live، اختبار ترقية/استعادة على جهاز، وتحقق release install/update: DEFERRED / NOT_RUN.
- لا يوجد ادعاء بأن التطبيق اكتمل أو أن كل Prompts 0–16 مغلقة بالكامل.
