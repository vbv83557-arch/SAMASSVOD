# تقرير سالم — أتمتة CI المشترك للفريق

- التاريخ: 2026-12-11
- المهمة: CI-AUTO-DISPATCH
- الحالة: IMPLEMENTED_UNVERIFIED
- الفرع: `ai/salem/ci-auto-dispatch-2026-12-11`
- Base SHA: `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`

## الهدف

ربط أحداث push لفروع الفريق وpull_request إلى main بمستودع CI العام `vbv83557-arch/SAMASSVOD_CI`، مع تمرير exact source commit SHA إلى workflow `Private Source Android CI`.

## التغييرات

1. `.github/workflows/source-ci-signal.yml`: إشارة آمنة بلا أسرار عند push إلى main أو `ai/**`، وعند pull_request إلى main.
2. `.github/workflows/dispatch-public-ci.yml`: يستقبل `workflow_run` بعد نجاح إشارة المصدر، ويتحقق من المستودع والفرع و40-character SHA، ثم يرسل workflow_dispatch إلى مستودع CI العام على controller ref `main` مع `source_ref=<exact SHA>`.
3. لا يتم checkout أو تنفيذ كود التطبيق في dispatcher ذي الصلاحية؛ ولا تُحمّل أسرار إلى source-signal workflow. لا يُرسل source tree أو test reports أو مفاتيح توقيع إلى المستودع العام.

## إعداد المالك المطلوب قبل التفعيل

أنشئ Fine-grained Personal Access Token محدوداً إلى المستودع العام `vbv83557-arch/SAMASSVOD_CI` بصلاحية Repository permissions → Actions: Read and write فقط (مع Metadata: Read الافتراضية)، ثم أضفه في المستودع الخاص `SAMASSVOD` كـ Actions Secret بالاسم:

`SAMASSVOD_CI_DISPATCH_TOKEN`

لا ترسل قيمة الرمز في Issue أو محادثة. لا تستخدم `SAMASSVOD_READ_TOKEN` لهذا الغرض؛ يبقى رمز القراءة في المستودع العام مخصصاً لقراءة المصدر الخاص.

## التحقق المطلوب بعد الدمج والإعداد

- دفع commit إلى فرع من `ai/ali/*` و`ai/khaled/*` و`ai/saud/*` و`ai/salem/*` ثم التأكد من ظهور تشغيل في SAMASSVOD_CI على exact SHA.
- فتح/تحديث PR إلى main والتأكد من اختيار PR head SHA من payload.
- فحص checkout log وLint وUnit/Robolectric وDebug APK وartifact.
- عدم اعتبار نجاح source-signal وحده نجاحاً لاختبارات Android.
- يبقى CI الخاص القديم كما هو لتوقيع Signed Release APK؛ لا تُنقل signing secrets إلى المستودع العام ولا يُوقف القديم.

## حدود التنفيذ الحالي

لم يُختبر dispatch فعلياً بعد. صلاحية GitHub integration الحالية لا تسمح بتشغيل workflow_dispatch على المستودع العام (محاولة خالد أعادت HTTP 403)، كما لا يمكن لهذه الأدوات إنشاء Actions Secret. لذلك يظل هذا التغيير PR للمراجعة، ويحتاج إعداد المالك أعلاه ثم تشغيل تحقق فعلي قبل إعلان PASS.
