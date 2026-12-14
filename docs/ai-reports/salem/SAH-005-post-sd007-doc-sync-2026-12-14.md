# SAH-005 — توحيد الحالة بعد دمج SD-007

- **المالك:** سالم
- **التاريخ:** 2026-12-14
- **الفرع:** `ai/salem/SAH-005-post-sd007-doc-sync`
- **PR:** #204
- **المستودع:** `vbv83557-arch/SAMASSVOD`
- **مصدر الحقيقة:** GitHub الحالي؛ لا تعتمد هذه المراجعة على ZIP أو Project Sources قديمة.

## 1. خط الأساس

- `main`: `668ec83928a0dcf7e522b9e0d98eae6942281d70`.
- PR #199 / SD-007 دُمج في main بهذا SHA.
- Android Main CI #49157585166 = SUCCESS.
- Dynamic/CodeQL #49157583962 = SUCCESS.
- لا يوجد دمج جديد في دورة المراجعة الحالية.

## 2. اكتمال طوابير الفريق

- علي: QUEUE_COMPLETE في Issue #77 comment 7647411679.
- خالد: QUEUE_COMPLETE في Issue #77 comment 7647487867.
- سعود: إغلاق الطابور مسجل في comment 7670610251 من حساب مالك المستودع؛ لا يُنسب كتأكيد شخصي موثق من حساب سعود دون تأكيد مستقل.

## 3. قرارات المراجعة

| PR | المهمة | القرار الحالي | السبب / الإجراء |
|---|---|---|---|
| #171 | AI-032 | ACCEPTED — presentation component only | يحتاج normal sync إلى main وexact-head CI قبل الدمج |
| #176 | KH-015 | ACCEPTED | الكود لم يتغير بعد القبول؛ يحتاج sync وCI |
| #177 | KH-016 | ACCEPTED | الكود لم يتغير بعد القبول؛ يحتاج sync وCI |
| #178 | KH-017 | CHANGES_REQUIRED | بعد دمج #171 يجب استهلاك عقد/renderer AI-032 أو تقديم قرار معماري يزيل بقاء المكوّن orphaned |
| #200 | SD-008 | UNDER_PRIMARY_REVIEW | مراجعة الكود إيجابية؛ PR body/report metadata قديمة وتحتاج تحديثاً وCI جديداً |
| #201 | SD-006 | UNDER_PRIMARY_REVIEW | مراجعة الكود والاختبارات إيجابية؛ يلزم sync إلى main وCI جديد |
| #203 | SAH-004 | CHANGES_REQUIRED | retry الحالي يشمل كل فشل اختبارات؛ يجب قصره على MavenArtifactFetcher + IOException/dependency-fetch |
| #204 | SAH-005 | UNDER_PRIMARY_REVIEW | تحديث وثائق append-only؛ CI على exact final HEAD مطلوب |

## 4. أدلة CI على الرؤوس التي تمت مراجعتها

- #171 HEAD `eb522392d3abf73ce6a4d70415d7eb85e7368ca2`: PR #49151928576، Push #49151922726، Dynamic #49151922811 — SUCCESS.
- #176 HEAD `347ec5a98d222495ab81da9cc14f45dceb13bb11`: PR #49151903699، Push #49151898631، Dynamic #49151898805 — SUCCESS.
- #177 HEAD `0e0f635e5190d945c8469da25905e9f3c6e06b4d`: PR #49151917875، Push #49151911408، Dynamic #49151911689 — SUCCESS.
- #178 HEAD `b0ada755e9d39cd51885c50a1f9034993984220b`: PR #49166292685، Push #49166286013، Dynamic #49166286397 — SUCCESS.
- #200 HEAD `ddaaac808f97449183eca5b4d887f6b51692c163`: PR #49166132855، Push #49166128701، Dynamic #49166128668 — SUCCESS.
- #201 HEAD `bdf23974fc684a5231b1e789f1a654d58c480750`: PR #49166520528، Push #49166513402، Dynamic #49166514171 — SUCCESS.
- #203 HEAD `a553915da61512a7e21d8c58b1e08b2c045e7281`: PR #49166081643، Push #49166076826، Dynamic #49166076758 — SUCCESS.

هذه النتائج لا تنتقل إلى أي SHA جديد بعد sync أو report update. Signed Release في PR workflows = SKIPPED وفق السياسة، ولا أسجله PASS.

## 5. مراجعة الثوابت والمخاطر

- #200 يستخدم `AtomicBackupFileWriter.write()` لكتابة Pre-Restore snapshot؛ الاختبارات تتحقق من snapshot كامل وصالح بعد نجاح restore وبعد فشل restore المحقون. لم يظهر في diff تغيير DB schema أو applicationId/namespace أو signing أو OpenList.
- #201 يهيئ run generation قبل نشر scanner، ويحفظ pending cancel/pause في ScanControlGate ثم يطبقها عند attach ويمسحها عند detach؛ الاختبارات تغطي التحكم قبل النشر وبعده وعدم التسرب إلى run تالٍ.
- #178 يحصر الوجهات الحالية في SEARCH وLIBRARY بعد معالجة alias CLEANUP/DUPLICATES؛ تكامل renderer مع AI-032 ما زال نقطة المراجعة المفتوحة.
- #203 فصل Lint وassembleDebug عن retry، لكن retry غير المشروط قد يخفي اختباراً متذبذباً ينجح بالمحاولة الثانية؛ المطلوب retry فقط عند توقيع فشل تنزيل Robolectric المعروف.
- لم يُنفذ سالم build محلياً ولا اختبار هاتف/SAF/OpenList حي في هذه المراجعة.

## 6. قرارات التنسيق

تم تسجيل طلبات محددة لأصحاب المهام في PR comments:
- #171: #7680993919
- #176: #7680994371
- #177: #7680994839
- #178: #7680995312
- #200: #7680995767
- #201: #7680996351
- #203: #7680996727
- #204: #7680997209

كما سُجل ملخص الحالة في Issue #77 comment 7681013313.

## 7. بوابة الدمج والاختبارات المؤجلة

لا merge قبل إغلاق findings، مراجعة كل diff كاملاً، تطابق وصف PR والتقرير مع exact HEAD، ونجاح Android PR/Push/CodeQL على ذلك الرأس. بعد فتح البوابة، يُدمج PR واحد فقط في كل مرة، وينتظر نجاح Main CI على SHA الناتج قبل PR التالي.

Prompt 17 ما زال NOT STARTED. Android device، live SAF، live OpenList، playback، install/upgrade، وbackup/restore الواقعي = NOT_RUN. لا أدعي تنفيذها.

 
---

## ملحق 2 — متابعة تسوية الفروع وCI (2026-12-14)

تمت إضافة متابعة append-only بعد المزامنة:

- #171 AI-032: `3fa7dfe0e8ba3a907b06ef1ce04826d88dd0d33e` — normal main merge + report update؛ CI قيد التنفيذ/الانتظار.
- #176 KH-015: `ceea153be03e14b40f19e1130bf338303665e274` — normal main merge + report update؛ CI قيد التنفيذ/الانتظار.
- #177 KH-016: `fe66b254f484fb2e3ffb5461ba4d465297552e00` — normal main merge + report update؛ CI قيد التنفيذ/الانتظار.
- #200 SD-008: `4b593b6bb17585865683195d5eaf1ded6a65cfd1` — التقرير والوصف متطابقان مع الرأس؛ CI قيد التنفيذ/الانتظار.
- #201 SD-006: `9acc6eef63b0d4ccd729b8869218834d4351dd01` — normal main merge + report update؛ CI قيد التنفيذ/الانتظار.
- #202 SAH-003: `eab169bf6172fe89ccb5fd770b92929a3c4684bd` — normal main merge + report update؛ CI قيد التنفيذ/الانتظار.
- #203 SAH-004: `130bacf75cce1b2fb53551d30e4f412886e7132f` — retry مشروط بتوقيع MavenArtifactFetcher/IOException، وnormal main merge مكتمل؛ CI قيد التنفيذ.

لم يحدث merge إلى main. #178 يبقى تابعاً لتكامل #171. لا ندعي نجاح CI قبل إغلاق التشغيلات على الرؤوس الدقيقة أعلاه، ولا ندعي تنفيذ اختبارات Prompt 17 الواقعية.
