# SA-003 — Cloudflare push webhook relay for public Android CI

**Owner:** Salem  
**Date:** 2026-12-11  
**Status:** IMPLEMENTATION_SUBMITTED / REVIEW_PENDING  
**Source repository baseline:** `vbv83557-arch/SAMASSVOD` main `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`  
**Controller repository baseline:** `vbv83557-arch/SAMASSVOD_CI` main `f704956d93467c836c9d299bafe89dbe4f27cfb9`

## Objective

Provide event-driven exact-SHA Android CI dispatch from private repository push events without starting a GitHub Actions job in the private source repository. The existing public controller workflow already accepts a required `source_ref` input and checks out that source revision.

## Repository and team-state review

Before implementation, current GitHub state was inspected:

- Source main at the baseline above; latest dated handoff file available in docs is `STATUS_HANDOFF_2026-12-10_AR.md`. No 2026-12-11 handoff file exists in docs at this inspection.
- Open source PRs observed: #160 (Salem documentation reconciliation), #171 (Ali AI-032), #172 (Khaled KH-014), and #174 (Salem CI polling documentation). These remain untouched.
- Open controller PR #3 proposes five-minute polling and remains untouched/unmerged.
- Controller main contains the scheduled ten-minute branch poller and the exact `workflow_dispatch.inputs.source_ref` path. Workflow path: `.github/workflows/private-source-android-ci.yml`.
- Controller recent workflow runs include successful manual exact-source dispatch runs, but these do not prove that the new Worker is deployed or that webhook delivery works.
- The existing private signed-release workflow was not modified.

## Implementation

Controller PR: https://github.com/vbv83557-arch/SAMASSVOD_CI/pull/4  
Branch: `ai/salem/webhook-ci-relay-2026-12-11`  
Latest controller branch HEAD: `1ec81b389404b07ea87380a18fcabf92f73254e5`

Files added in controller repository:

1. `cloudflare-worker/src/index.js`
   - HMAC-SHA256 validation against the raw request body.
   - Constant-time string comparison for the supplied signature.
   - Exact source repository check.
   - Push-event-only handling.
   - Allowlist: `main`, `ai/ali/**`, `ai/khaled/**`, `ai/saud/**`, `ai/salem/**`.
   - Deleted branch, malformed ref, and invalid 40-hex SHA rejection.
   - Dispatches `private-source-android-ci.yml` on controller `main` with the exact pushed SHA as `inputs.source_ref`.
   - Does not log raw payloads or secrets.
   - Uses a Cloudflare KV binding named `DELIVERIES` to retain delivery IDs for 24 hours and suppress ordinary retries. This is best-effort deduplication, not a transactional lock against simultaneous deliveries.
   - GET health response reports only whether configuration items are present.

2. `cloudflare-worker/README_AR.md`
   - Arabic deployment, Worker Secrets, KV binding, webhook, and operational instructions.

3. `cloudflare-worker/package.json`
   - Dependency-free Node test command.

4. `cloudflare-worker/test/worker.test.js`
   - Test cases for health response, invalid signature, branch allowlist, exact-SHA dispatch, duplicate delivery, repository restriction, non-push events, and deleted branches.

5. `.github/workflows/cloudflare-relay-tests.yml`
   - Runs the dependency-free Node test suite on PR changes and on this isolated implementation branch.

## Security configuration

Required Cloudflare Worker Secrets:

- `WEBHOOK_SECRET`
- `CI_DISPATCH_TOKEN`

Required KV binding:

- Binding name: `DELIVERIES`

The owner reported creating the Worker and adding both secret names in Cloudflare. This report does not verify their stored values or the live Worker configuration.

**Important rotation requirement:** the five candidate webhook-secret strings previously displayed in the conversation are exposed and have very low selection entropy. Do not use any of them in production. Replace the current `WEBHOOK_SECRET` with a fresh, high-entropy random value generated privately on the owner's device/password manager, then use that same private value when configuring the GitHub webhook. Never share it in chat, issues, PRs, logs, or screenshots.

## Verification status

| Check | Result | Evidence |
|---|---|---|
| Controller workflow supports exact `source_ref` | PASS | Current main workflow reviewed |
| Existing scheduled poller preserved | PASS | No workflow change in PR #4 |
| Private signed-release workflow preserved | PASS | No private repo workflow change |
| Worker source and Arabic setup guide committed | PASS | Controller PR #4 |
| Node test definitions added | PASS (definitions only) | `cloudflare-worker/test/worker.test.js` |
| Node test workflow added | PASS (definition only) | `.github/workflows/cloudflare-relay-tests.yml` |
| Node test workflow run | PASS | Run 48840796889 on exact HEAD `1ec81b389404b07ea87380a18fcabf92f73254e5`; 7 passed, 0 failed, 0 skipped |
| Cloudflare Worker deployed with this source | NOT RUN | User-created deployment currently predates this PR |
| KV namespace created and bound | NOT RUN | Requires owner dashboard action |
| GitHub Webhook created | NOT RUN | Deliberately deferred |
| End-to-end push → Worker → CI dispatch | NOT RUN | Requires reviewed deployment and webhook setup |

Do not treat the test definitions, a queued/in-progress test run, prior manual workflow_dispatch successes, or Cloudflare's earlier empty invocation metrics as proof of end-to-end relay operation.

## Owner actions after review

1. Replace the exposed candidate webhook secret with a fresh private random secret in Cloudflare Worker Secrets.
2. Create a Cloudflare KV namespace and bind it to this Worker as `DELIVERIES`.
3. After PR review and deployment of the reviewed Worker source, verify the root health response reports all three configuration flags as true.
4. Only then create the GitHub webhook in the private source repository using the Worker URL, JSON content type, the same private webhook secret, and **Just the push event**.
5. Send a controlled push to an allowlisted test branch and verify the Worker delivery and controller workflow run against the exact pushed SHA.

## Scope and decision

This is an implementation proposal only. No source application files, team-owned branches, controller main, scheduled poller, signed-release workflow, or GitHub webhook settings were changed. PR #3 remains open and unmerged. No production relay activation is claimed. Salem retains review, acceptance, and merge authority.


## Exact-head test correction and result — 2026-12-11

The first test run, 48840671138, failed in the test harness before any test case ran because the test attempted to assign to Node 22's read-only global `crypto` property. This was a harness setup defect, not evidence of a Worker behavior failure.

Removed the unnecessary Web Crypto import/global assignment; Node 22 already provides the required Web Crypto API. The corrected exact-head run:

- Run: [48840796889](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48840796889)
- Exact controller HEAD: `1ec81b389404b07ea87380a18fcabf92f73254e5`
- Result: SUCCESS
- Node tests: 7 passed, 0 failed, 0 skipped.
- Coverage: health flags without secret exposure, invalid signature rejection, branch allowlist, exact-SHA dispatch and delivery deduplication, repository restriction, non-push event rejection, and deleted-branch handling.

This is unit-test evidence only. It does not verify a deployed Cloudflare Worker, live KV binding, actual GitHub webhook signature delivery, token authorization in Cloudflare, or end-to-end CI dispatch.


## Final controller review and merge — 2026-12-11

**Decision:** `ACCEPTED` for controller PR #4 only, under the owner's explicit limited exception to unblock the team's CI path.

- PR: https://github.com/vbv83557-arch/SAMASSVOD_CI/pull/4
- Reviewed branch HEAD: `1ec81b389404b07ea87380a18fcabf92f73254e5`
- Full diff reviewed: 5 files, 472 additions, 0 deletions.
- Exact-head Worker test run `48840805078`: SUCCESS; all workflow steps passed. The Node suite contains 7 passing tests.
- The controller workflow on main was checked to confirm `workflow_dispatch` accepts `source_ref` and checks out the exact requested private source revision.
- GitHub disallows approving one's own PR. Salem therefore recorded the administrative ACCEPTED decision in the PR conversation rather than claiming a GitHub APPROVE review.
- PR #4 was marked ready and merged using a normal merge commit. Merge commit: `3f58f46fb4f209643dcb61bf53ab8808aa0138dd`.
- Controller main now contains the relay source. This merge did not modify the private Android application, any Ali/Khaled/Saud branch, PR #3, the scheduled polling configuration, or the private signed-release workflow.

**Known limitation accepted temporarily:** KV delivery deduplication is best-effort and not an atomic lock against concurrent duplicate deliveries. It is documented in the README and must be monitored during initial operation.

**Still NOT RUN / NOT VERIFIED:**
- Deploying the reviewed Worker source to Cloudflare.
- Binding the existing KV namespace as `DELIVERIES`.
- Verifying the live Worker health endpoint reports all three configuration flags true.
- Creating the GitHub push webhook.
- End-to-end push → Worker → controller workflow dispatch on the exact pushed SHA.

The existing Cloudflare Worker deployment is not assumed to have updated merely because the repository PR merged. The owner must deploy the reviewed source and complete the documented dashboard configuration before webhook activation. Keep scheduled polling enabled as fallback until end-to-end reliability is demonstrated.


---

## تصحيح التشغيل الحي بعد النشر — 2026-12-11

هذا الملحق يعلو على أسطر NOT RUN السابقة التي كانت صحيحة وقت إعدادها، ويحدثها بناءً على أدلة لاحقة.

### إعداد Cloudflare وGitHub Webhook

- تم نشر Worker باسم `samassvod-ci-relay` على:
  `https://samassvod-ci-relay.soud1fisal.workers.dev/`
- أعاد health endpoint:
  `status: ready` وحقول التهيئة الثلاثة `webhookSecret` و`dispatchToken` و`deliveryStore` بقيمة true. لا يتضمن الرد قيم الأسرار.
- أكد المالك تدوير قيمة webhook secret التي ظهرت سابقاً في المحادثة؛ لا تُسجل القيمة الجديدة أو تُطلب في GitHub.
- GitHub Webhook على المستودع الخاص أصبح active، والحدث المحدد هو `push`، مع POST/JSON إلى Worker URL. Ping event عند إنشاء webhook أعاد `unsupported_event`، وهذا متوقع لأن Worker يقبل push فقط ولا يُعد اختبار push ناجحاً.

### Push end-to-end مثبت

- فرع smoke test: `ai/salem/webhook-smoke-test-2026-12-11`.
- Exact source SHA: `99145e2848003b0ae2a8a0f6375e23a623fb4a2b`.
- Controller run: [48860172347](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48860172347) — SUCCESS.
- عنوان التشغيل سجل الفرع وexact SHA بعد دمج Controller PR #5.
- نجح discovery وAndroid job، بما في ذلك exact-source checkout/SHA verification وLint وUnit/Robolectric وDebug APK ورفع artifact.
- Debug artifact #16561639290: `samavod-debug-99145e2848003b0ae2a8a0f6375e23a623fb4a2b`, 3,625,263 bytes.
- هذا يثبت push → Cloudflare Worker → workflow_dispatch → exact-SHA Android CI لهذا الاختبار المحدد. لا يعمم PASS على أي branch/SHA آخر.

### حالة Controller بعد آخر التحديثات

- Controller PR #4 مدمج عند `3f58f46fb4f209643dcb61bf53ab8808aa0138dd`.
- Controller PR #5 مدمج عند `bcec37de018d8e8a35813431180cab046f8ff740`؛ أضاف اسم فرع المصدر إلى run title.
- Polling في Controller main ما زال كل 10 دقائق. Controller PR #3 الذي يقترح 5 دقائق ما زال OPEN وغير مدمج. لم يظهر scheduled run في سجل التشغيلات عند آخر فحص؛ لذلك لا ندعي تحقق دورة polling مجدولة.
- Signed Release ما زال في CI الخاص بالمصدر؛ لا تغيير على مفاتيح التوقيع أو workflow الخاص.

### قيود ما زالت قائمة

- KV delivery deduplication best-effort وليس قفلاً transactionally exactly-once. يجب مراقبة التكرارات وعدم افتراض منع جميع concurrent duplicate deliveries.
- نجاح smoke test واحد لا يثبت توافر الخدمة أو عدم الفشل تحت كل ظروف الشبكة والتزامن.
- PR المصدر #175 ما زال مفتوحاً كتقرير؛ لا يُعلن merged. يحتاج هذا التقرير نفسه إلى CI على exact report-bearing HEAD بعد هذا الملحق.
