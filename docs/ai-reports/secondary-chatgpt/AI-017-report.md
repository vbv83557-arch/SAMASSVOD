# AI-017 — Prompt 2: File Manager pagination and request lifecycle

- **المنفذ:** علي — ChatGPT الثاني.
- **الحالة:** `SUBMITTED` — مساهمة الاختبارات المستقلة سُلّمت؛ إغلاق AI-017 النهائي ينتظر اكتمال CI ودمج شريحة اختبارات العرض الحالية في PR #120. لا أدّعي قبول التقرير أو دمج مساهمتي.
- **فرع مساهمة علي:** `ai/chatgpt-secondary/ai-017-file-manager-presentation-tests`.
- **PR علي السابق:** [#112](https://github.com/SACM871/SAMASSVOD/pull/112) — أُغلق دون دمج باعتباره superseded بعد نقل الاختبارات إلى PR #120؛ لا يعاد فتحه.
- **رأس main عند آخر فحص:** `e55083a6ecc9b779c1acdd81cc367c14a1578be3`.

## ما راجعته

1. جلبت آخر `main` مباشرة من GitHub، وقرأت `AGENTS.md`، ودليل البدء، وسجل توزيع المهام، وطابور AI-017–AI-026، ومواصفات Native Android، وسجل المشاكل، وحالة التنفيذ.
2. راجعت PR #110 و#112 و#117 و#119 و#120، وتعليقات Issue #77، ونتائج CI المرتبطة بها.
3. راجعت مواصفات Prompt 2 ذات الصلة: حدود pagination، منع stale responses وفقد/تكرار العناصر، cancellation، حالات المجلد الفارغ والكبير وأخطاء 401/403، ورسائل العرض العربية/الإنجليزية.
4. لم أعدّل أي ملف أو فرع يملكه سالم.

## مساهمة علي المنفذة

أضفت ملف JVM test مستقل:
- `app/src/test/java/com/samavod/vod/RemoteListingPresentationEdgeTest.kt`

ويغطي أربع حالات:
1. مجلد فارغ: loaded/total يساويان صفراً، لا صفحات إضافية، وليس كبيراً.
2. حدود large-directory لأحجام الصفحة 50 و100 و200.
3. رسالة العدد المحمّل والإجمالي بالعربية والإنجليزية.
4. التمييز بين HTTP 401 انتهاء الجلسة وHTTP 403 منع الصلاحية برسائل عربية مختلفة.

كما أودعت هذا التقرير في:
- `docs/ai-reports/secondary-chatgpt/AI-017-report.md`

## تكامل Prompt 2 على main

- PR #117 المملوك لسالم دُمج بالـ commit `03db7928fd5c46f62a41a75b2f1a241201726e0c`.
- بحسب وصف PR #117 ونتيجة CI exact-head [48013776357](https://github.com/SACM871/SAMASSVOD/actions/runs/48013776357)، شمل الإصلاح request epoch/cancellation، إبقاء page gate مغلقاً حتى اكتمال الصفحة الأولى، deduplication للصفحات، واستخدام `UiKit.pageSize` مع اختبارات 50/100/200.
- Post-merge CI على ذلك الرأس [48014391039](https://github.com/SACM871/SAMASSVOD/actions/runs/48014391039) اكتمل بنجاح وفق سجل سالم.
- هذه تغييرات سالم؛ لم أكتبها ولم أعدّل فرعه.

## نقل اختبارات العرض والتحقق

- أُغلق PR #112 دون دمج؛ أكد تعليق سالم على PR أن الاختبارات نفسها نُقلت إلى [PR #120](https://github.com/SACM871/SAMASSVOD/pull/120) المبني على main الحالي `e55083a6ecc9b779c1acdd81cc367c14a1578be3`.
- PR #120 يضيف ملف الاختبارات أعلاه وتقرير سالم؛ وهو Draft/Open وغير مدمج عند آخر تحقق.
- CI [48017602156 / run #660](https://github.com/SACM871/SAMASSVOD/actions/runs/48017602156) انتهى `failure` في المحاولة الأولى قبل أي steps. أعدت تشغيل Job الفاشل مرة واحدة (attempt 2)، لكنه فشل مجدداً دون steps؛ endpoint السجلات أعاد `BlobNotFound`. لا توجد أدلة على تشغيل Gradle أو فشل assertion، لذلك أصنفها مشكلة CI infrastructure غير قابلة للتشخيص من السجلات المتاحة، لا فشل اختبار Kotlin. Signed Release skipped في PR workflow. لم أكرر rerun مرة ثانية لتجنب إعادة محاولات غير مفيدة.
- CI السابق [48012361278 / run #631](https://github.com/SACM871/SAMASSVOD/actions/runs/48012361278) نجح على رأس PR #112 السابق، وكذلك [48011710112 / run #628](https://github.com/SACM871/SAMASSVOD/actions/runs/48011710112) على رأسه السابق. هذه نتائج تاريخية ولا تستبدل CI صالحاً على رأس PR #120 الحالي.
- راجعت diff الاختبارات المنقولة إلى #120؛ لا أرى في الحالات الأربع تناقضاً مع منطق `RemoteDirectoryPresentation` أو mapper الحالي، لكن يلزم تشغيل CI صالح على exact HEAD قبل اعتمادها.

## الملفات والاختبارات

- ملف الاختبار المستقل: `RemoteListingPresentationEdgeTest.kt` (أربع حالات).
- التقرير: هذا الملف.
- لم أشغّل Gradle محلياً؛ الأدلة الاختبارية المذكورة هي GitHub Actions فقط.
- لم أنفذ OpenList live QA أو SAF أو emulator/instrumentation أو هاتفاً فعلياً؛ تبقى هذه ضمن Prompt 17.

## المتبقي / بوابة الإغلاق

1. إعادة تشغيل CI صالح على exact HEAD الحالي لـ PR #120 بعد فشل run #660 قبل تنفيذ أي steps.
2. مراجعة سالم ودمج PR #120 إن نجحت البوابات.
3. تحديث حالة AI-017 بعد الدمج ونجاح CI المناسب.

لا أبدأ AI-018 قبل استيفاء تعريف اكتمال AI-017 الوارد في طابور المهام: نطاق منفذ، مراجعة ذاتية، اختبارات مناسبة، CI أخضر على أحدث commit، PR واضح، وتقرير موثق.

## التسليم

التقرير `SUBMITTED` فقط. سالم وحده يقرر `ACCEPTED` أو طلب التعديل أو الرفض والدمج. لم أدمج PR ولم أعدّل `main`.
