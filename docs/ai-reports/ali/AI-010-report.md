# تقرير AI-010 — Prompt 15: مركز التعليمات

**المساعد:** علي  
**الحالة:** SUBMITTED  
**حالة التنفيذ:** IMPLEMENTED_UNVERIFIED — بانتظار نتيجة CI على آخر commit  
**الفرع:** `ai/ali/prompt-15-help-center`  
**Pull Request:** [#92 — Feature: add navigable Help Center topic pages](https://github.com/SACM871/SAMASSVOD/pull/92)  
**آخر Commit برمجي وقت إعداد التقرير:** `f8f0ea0328d077a8c097c75c5e38b7be3c982c52`

## ما تمت مراجعته

- جلبت أحدث `main` قبل التنفيذ؛ كان HEAD هو `66889b2deef652128bfe326e567bee42e2ffbc18`.
- قرأت `AGENTS.md` و`docs/AI_AGENT_START_HERE_AR.md` و`docs/AI_WORK_ASSIGNMENTS.md` ومواصفات Prompt 15 وسجل المشاكل وحالة التنفيذ المتاحة.
- راجعت تكليف سالم في Issue #77 وتعليق تحديد ملكية `MainActivity.helpCenter()`، والتزمت بحصر التغيير في جسم هذه الدالة فقط.
- راجعت PR #92 ونتائج CI السابقة، وبالأخص run `47841048248` الذي فشل في اختبار اتجاه الحوار العربي.
- تحققت من أن PR #92 يغيّر ستة ملفات ضمن Help Center والاختبارات، وأن تعديل MainActivity محصور في نقطة الربط المصرح بها. لم أعدل ملفات PR #86 أو فروع سالم.

## ما تم تنفيذه

- توسيع كتالوج التعليمات ثنائي اللغة بموضوعات وروابط داخلية وأيقونات.
- إنشاء فهرس قابل للبحث وصفحات تفاصيل منفصلة مع خطوات وأمثلة وتحذيرات ومواضيع ذات صلة.
- إضافة مكدس تنقل داخلي وعودة إلى الموضوع السابق ثم الفهرس، مع رفض معرفات المواضيع غير المعروفة.
- إضافة قيود أبعاد متجاوبة ومحتوى قابل للتمرير.
- ربط `MainActivity.helpCenter()` بالحوار الجديد وفق التفويض المحدد.
- معالجة اتجاه العرض: تعيين RTL/LTR للجذر والعنوان والبحث والتمرير والمحتوى، ثم إعادة تطبيق الاتجاه بعد إرفاق الحوار في `OnShowListener`.
- تحسين اختبار RTL/LTR ليتحقق من تفضيل اللغة المحفوظ ويعرض القيم الفعلية والمتوقعة ونوع الجذر عند الفشل.

## الملفات المتغيرة

- `app/src/main/java/com/samavod/vod/HelpCenterCatalog.kt`
- `app/src/main/java/com/samavod/vod/HelpCenterDialog.kt`
- `app/src/main/java/com/samavod/vod/HelpCenterNavigation.kt`
- `app/src/main/java/com/samavod/vod/MainActivity.kt` — جسم `helpCenter()` فقط.
- `app/src/test/java/com/samavod/vod/HelpCenterDialogTest.kt`
- `app/src/test/java/com/samavod/vod/HelpCenterNavigationTest.kt`
- `docs/ai-reports/ali/AI-010-report.md` — هذا التقرير.

## الاختبارات وCI

- CI السابق على HEAD `53648f0b54db16a5b0889b4311a3b9a7414e5000`، run [47841048248](https://github.com/SACM871/SAMASSVOD/actions/runs/47841048248)، فشل في `dialogRendersArabicRtlAndEnglishLtr` مع الرسالة `Dialog direction must match ar`. لم أعتبر التعديل السابق على helper حلاً.
- أُرسل التعديل التشخيصي/الإصلاحي إلى PR #92، ثم شُغّل CI على HEAD `1aa34d8a1ecaa8a1a8e2e79e3327ac712027cdc3`: run [47852354920](https://github.com/SACM871/SAMASSVOD/actions/runs/47852354920).
- عند آخر مراجعة، run `47852807536` ما زال قيد التنفيذ في إعداد Gradle؛ لم تظهر بعد نتيجة Android Lint أو Unit Tests أو Debug APK. Signed Release APK skipped وفق إعداد CI لطلبات السحب.
- لم أشغّل Gradle محلياً في بيئة تنفيذ متاحة لهذا الفرع؛ الاعتماد الحالي على CI.
- لم يُنفذ Emulator/Instrumentation أو اختبار هاتف فعلي أو اتصال حي بـ OpenList، وهذه ليست ادعاءات ضمن هذا التسليم.

## المتبقي والمخاطر

1. انتظار نتيجة CI على exact HEAD `1aa34d8a1ecaa8a1e2e79e3327ac712027cdc3`.
2. إذا فشل اختبار RTL مجدداً، مراجعة القيم التشخيصية الجديدة من تقرير الاختبار قبل أي تعديل إضافي.
3. إذا نجح CI، يبقى PR Draft/Open بانتظار مراجعة سالم وقراره؛ لا أدمج PR ولا أعتمد التقرير.
4. اختبارات الجهاز وOpenList الحي مؤجلة إلى Prompt 17 وفق تعليمات المشروع.

**القرار المطلوب من سالم:** مراجعة PR #92 والتقرير بعد ظهور نتيجة CI، ثم تحديد القبول أو طلب التعديل. لا يبدأ AI-011 قبل إغلاق AI-010 بقرار سالم.
