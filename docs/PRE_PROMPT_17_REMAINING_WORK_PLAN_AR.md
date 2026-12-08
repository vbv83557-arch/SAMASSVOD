# خطة إغلاق Prompts 0–16 قبل Prompt 17

**تاريخ التحديث:** 2026-12-08  
**المستودع:** [SACM871/SAMASSVOD](https://github.com/SACM871/SAMASSVOD)  
**main المرجعي:** `37cc5d06b3c53fda67fa376aaf438b93b57763ed`  
**المالك التنفيذي الحالي:** سالم  
**قناة الحالة:** [Issue #77](https://github.com/SACM871/SAMASSVOD/issues/77)

## 1. قرار الاختبارات الواقعية

لا يبدأ Prompt 17 الآن. Android Instrumentation/Emulator والهاتف الحقيقي وSAF الفعلي وOpenList الحي واختبار المشغل الخارجي وRelease signing/install QA كلها `DEFERRED / NOT_RUN` حتى المرحلة النهائية مباشرة قبل Prompt 17. لا تعتبر Unit/Robolectric أو Debug APK دليلاً على هذه الاختبارات.

## 2. الطلبات الحالية

| PR | النطاق | الدليل الحالي | الخطوة التالية |
|---:|---|---|---|
| #99 | Dashboard/More UI tests | CI #610 SUCCESS؛ 239 tests، 9/9 DashboardMoreUiTest | مراجعة test-only diff |
| #105 | SideDrawer RTL/LTR | CI #607 SUCCESS؛ direct view RTL/LTR test | مراجعة production fix مع #109 |
| #91 | Favorites/Recent DB tests | CI #602 SUCCESS؛ 238 tests، 8/8 DB | مراجعة DB coverage |
| #107 | Favorites/Recent UI tests | CI #598 SUCCESS؛ 242 tests | مراجعة UI acceptance |
| #108 | Movies/Series | CI #601 SUCCESS؛ 245 tests | مراجعة التصنيف والتشغيل والحدود |
| #109 | Help Center + supportsRtl | CI #603 SUCCESS | مراجعة المحتوى والتنقل وManifest |
| #110 | File Manager cancellation/pagination | CI #605 SUCCESS | مراجعة epochs/cancellation/page gate |
| #111 | Settings | CI #613 قيد التنفيذ على HEAD `05b023262a4beff4252519fdc8748bd7257a3c8a` | إغلاق CI وإصلاح أي فشل |
| #112 | File Manager presentation edge tests | CI #611 قيد التنفيذ | مراجعة الحدود والرسائل واختبارات 401/403 |
| #113 | تحديث الوثائق والحالة | CI #612 قيد التنفيذ | مراجعة الاتساق مع الأدلة |

كل PR أعلاه مفتوح وغير مدمج عند تاريخ إعداد هذه الخطة. لا تعدّ PR مفتوحاً إنجازاً مدمجاً.

## 3. الطلبات القديمة المستبدلة

- #80 Settings القديم يستبدله #111 المبني على current main.
- #86 File Manager القديم يستبدله #110.
- #92 Help Center القديم يستبدله #109.
- #94 Movies/Series القديم يستبدله #108.
- #98 Favorites/Recent UI القديم يستبدله #107.
- #101 SideDrawer المكرر يستبدله #105.
- #71 و#83 توثيق تاريخي متقادم يستبدله #113 بعد نجاح CI والمراجعة.

## 4. ترتيب الإغلاق

1. إنهاء CI الحالي على #99 و#105 و#111 و#112 و#113، وتوثيق exact HEAD لكل نتيجة.
2. مراجعة كل diff على حدة، مع مراجعة مستقلة لطبقات DB/UI وعدم دمج PRs المتداخلة معاً دون ترتيب واضح.
3. إغلاق الطلبات القديمة فقط عندما يكون البديل الحديث موجوداً وCI أخضر، مع تعليق يشرح سبب الاستبدال.
4. مطابقة كل معيار في Prompts 0–16 مع ملف/اختبار/CI أو دليل جهاز، وتسجيل ما هو IMPLEMENTED / PARTIAL / BLOCKED / DEFERRED.
5. تحديث سجل المشاكل وخارطة الطريق وتقرير المطابقة النهائي على أحدث main.
6. بعد إغلاق Prompts 0–16، تنفيذ Prompt 17: Emulator Instrumentation، هاتف فعلي، SAF، OpenList حي، المشغل الخارجي، Release موقّع، اختبار التثبيت والتحديث فوق نسخة سابقة، وفحص package/version/signature.

## 5. قواعد التنفيذ

- سالم يتولى التنفيذ والمراجعة المباشرة؛ لا تنتظر تسليمات من منفذ آخر.
- لا تعديل مباشر على main، ولا دمج قبل مراجعة diff وCI أخضر على exact HEAD.
- لا تغيّر package/applicationId أو مفاتيح التوقيع أو schema أو OpenList contract دون ضرورة واختبارات.
- لا تستخدم أسرار أو بيانات اعتماد حقيقية في تقارير CI أو screenshots.
- لا تُسجل PASS لأي اختبار لم يُنفذ فعلياً.

**الحالة:** العمل البرمجي/الآلي قيد الإغلاق. Prompt 17 مؤجل.
