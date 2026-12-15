# MAHER — Prompt 9: استكمال طبقة مكتبة الوسائط المستقلة (بند 79)

- **الفرع:** `ai/maher/prompt-9-media-library`
- **الأساس:** `main` عند `a80c07b` (حسب تكليف المنسق)
- **الحالة:** SUBMITTED — بانتظار مراجعة سالم/المنسق وCI على رأس الفرع. لا دمج من المنفذ.
- **قيد صارم محترم:** لم يُلمس `MainActivity.kt` نهائياً، ولا تغيير في DB schema، ولا أي كتابة GitHub من هذه الشريحة (المنسق ماهر يتولى push/PR).

## الفجوات المؤكدة بالفحص

1. **Thumbnails لا تُعرض:** `FileItem.thumbnail` موجود ويُملأ من OpenList (`thumb` في `OpenListRepository`/`OpenListApi.getFileInfo`)، لكن لا مستهلك له في أي مكان — بحث `thumbnail` في `app/src` لا يعيد سوى تعريف الحقل ومصدرَي تعبئته.
2. **تفاصيل المسلسل بلا بحث/فرز داخلي:** `showSeriesDetails` في `MainActivity` يعرض المواسم/الحلقات مرتبة برقم الحلقة فقط، دون حقل بحث أو خيارات فرز أو فلتر موسم.
3. **`addedAt` غير موجود:** لا في `FileItem` ولا `RemoteEntry` ولا جدول `remote_inventory` (فيه `modified` و`scanned` فقط). الفرز الزمني الحالي يعتمد `modified`، وواجهة الأفلام توضح ذلك للمستخدم أصلاً. لم يُخترع أي `addedAt` بديل (لا من وقت الفحص ولا من ترتيب الملفات).

## ما نُفذ (طبقة نقية مستقلة عن UI)

ملف جديد: `app/src/main/java/com/samavod/vod/VodMediaLibraryPolicy.kt`

### `VodEpisodeBrowser` — بحث/فرز حلقات داخل مسلسل
- `rows(card)` / `rows(report, episodes)`: صفوف حلقات منزوعة التكرار بالمسار؛ الحلقة بلا ملف مفهرس تبقى صفاً بـ`file = null` (`isPlayableCandidate = false`) بدل اختفائها أو ادعاء قابليتها للتشغيل. الحلقات دون موسم مكتشف تبقى `season = null` — لا يُخترع رقم موسم.
- `browse(rows|card, query, sort, seasonFilter)`:
  - بحث عربي/إنجليزي: تجاهل حالة الأحرف والتشكيل والتطويل، طيّ ة/ه وي/ى وأ/إ/آ/ا، وقراءة الأرقام العربية المشرقية والمغربية (٠١٢٣/۰۱۲۳) كأرقام غربية، ودلالة AND بين الكلمات.
  - استعلامات بنيوية رقمية: `S01E02` و`s1e2` و`season 1 episode 2` و`الموسم 1 الحلقة 2` و`حلقة 2`/`episode 2` تطابق بالموسم/الحلقة عددياً لا نصياً.
  - فلتر موسم: رقم موسم، أو `UNSEASONED (-1)` للحلقات دون موسم فقط، أو `null` للكل.
  - فرز: موسم/حلقة صاعداً أو هابطاً (دون موسم أخيراً دائماً)، آخر تعديل (الأحدث أولاً، والتواريخ المفقودة/غير القابلة للتحليل أخيراً)، الحجم (الأكبر أولاً، وبلا ملف أخيراً)، الاسم.
- `groupBySeason`: تجميع للعرض المقطعي مع الحفاظ على ترتيب الصفوف داخل كل موسم (لا يُلغى فرز اختاره المستخدم بصمت)، والمجموعة دون موسم أخيراً.
- `seasons` / `hasUnseasoned` لبناء عناصر فلتر الموسم في UI لاحقاً.
- `normalize` للبحث فقط؛ لا تُعرض صورتها المطوية كعنوان حقيقي.

### `VodThumbnailPolicy` — سياسة اختيار/تحقق thumbnail
- `validUrl(raw, baseUrl)`: يقبل http/https المطلقة فقط بعد تحليل `java.net.URI` والتحقق من scheme وhost صالح ومنفذ ضمن 1..65535 إن وُجد؛ يرفض authorities المشوهة (`https://`، host فارغ مع منفذ، منفذ غير رقمي/خارج النطاق، underscore host، IPv6 مكسور) وأي URI user-info مضمّن (`user@`/`user:pass@`/فارغ `@`) في رابط thumbnail المطلق وفي `baseUrl` على حد سواء — بيانات اعتماد مضمّنة قد تخفي المضيف الحقيقي (ملاحظة سالم الثانية 2026-12-15، MAHER-REVIEW-SUPPORT-01، مع اختبارات سلبية للصورتين) و`file:`/`data:`/`javascript:`/`content:` والقيم ذات المسافات/أحرف التحكم و`//host`؛ القيمة الجذرية النسبية (`/...`) تُضم إلى `baseUrl` يجتاز نفس التحقق وبلا query/fragment فقط، وإلا تُرفض بدل التخمين. (تصحيح ملاحظة سالم 2026-12-15 على PR #228.)
- `forFile(item, kind, baseUrl)`: قرار `Remote(url)` أو `Placeholder(kind, reason, initials)` مع تمييز `MISSING` عن `INVALID_URL` عن `DIRECTORY`.
- `forSeries(card, baseUrl)`: أول حلقة بترتيب الموسم/الحلقة تحمل thumbnail صالحاً تفوز (اختيار حتمي عبر التحديثات)؛ عند غياب أي صالح يكون placeholder من عنوان المسلسل الحقيقي.
- `initials(title)`: حرفا/حرفا بداية من العنوان الحقيقي فقط (عربي/لاتيني)، و`?` عند غياب حروف/أرقام — لا artwork أو metadata مخترعة.

### صدق الأساس الزمني
- `VodTimeSortBasis.LAST_MODIFIED_ONLY` يوثق برمجياً أن الفرز الزمني بآخر تعديل فقط، مع اختبار حارس يفشل إن أُضيف أساس `addedAt` دون بيانات حقيقية.

## الاختبارات

ملف جديد: `app/src/test/java/com/samavod/vod/VodMediaLibraryPolicyTest.kt` — 20 اختبار وحدة تغطي:
صفوف الحلقات دون موسم، الفرز الصاعد/الهابط/التعديل/الحجم، فلتر الموسم و`UNSEASONED`،
الاستعلامات البنيوية عربياً وإنجليزياً وبأرقام عربية، طيّ العربية (تشكيل/ة/أرقام)،
دلالة AND، التجميع بالمواسم مع حفظ الترتيب، الحلقة بلا ملف،
قبول/رفض روابط thumbnail، ضم المسار النسبي إلى base، قرارات فيلم/مسلسل/مجلد،
اختيار thumbnail المسلسل الحتمي، الأحرف الأولى، وحارس `LAST_MODIFIED_ONLY`.

**حالة التشغيل بصدق:** لم تُشغَّل الاختبارات محلياً — بيئة هذه الشريحة بلا JDK/Android SDK (`java: command not found`، `ANDROID_HOME` فارغ). التحقق المطلوب: CI الفرع (compile + Lint + Unit/Robolectric + Debug build) على رأس الفرع بعد push من المنسق. لا يُدعى أي نجاح محلي أو جهازي.

## المؤجل — يتطلب MainActivity أو جهازاً

| البند | السبب | الوجهة |
|---|---|---|
| رسم thumbnail فعلياً في بطاقات الأفلام/المسلسلات وتفاصيلها (تحميل صورة، cache، placeholder مرسوم) | كود العرض كله في `MainActivity.kt` المحظور في هذه الشريحة؛ السياسة النقية جاهزة للاستهلاك (`VodThumbnailPolicy`) | شريحة UI بملكية MainActivity |
| حقل بحث + Spinner فرز + فلتر موسم داخل `showSeriesDetails` وربطها بـ`VodEpisodeBrowser.browse/groupBySeason` | نفس سبب MainActivity؛ المنطق والاختبارات جاهزان | شريحة UI بملكية MainActivity |
| `addedAt` حقيقي وفرز «الأحدث إضافة» | يتطلب مصدر بيانات فعلياً (حقل خادم أو عمود DB جديد + migration + تعبئة تاريخية صادقة)؛ ممنوع اختراعه من `scanned`/`modified` | قرار schema/بيانات مستقل |
| عرض/تشغيل الوسائط على جهاز بملفات فعلية، thumbnails حية من OpenList، RTL/شبكة/ذاكرة صور (بندا 80/81) | اختبار جهاز/حي | Prompt 17 (NOT_RUN حتى الآن) |

## الملفات المعدلة

- `app/src/main/java/com/samavod/vod/VodMediaLibraryPolicy.kt` (جديد)
- `app/src/test/java/com/samavod/vod/VodMediaLibraryPolicyTest.kt` (جديد)
- `docs/ai-reports/maher/MAHER-P9-media-library.md` (هذا التقرير)

لا تعديل على `MainActivity.kt`، ولا `VodScanner.kt`/`VodLibraryPresentation.kt`/`VodPlaybackTargetResolver.kt`، ولا نماذج `FileItem`/`RemoteEntry`، ولا DB schema.
