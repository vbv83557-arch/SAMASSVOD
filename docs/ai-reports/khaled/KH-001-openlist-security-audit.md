# KH-001 — تدقيق مستقل لأمان OpenList والحسابات (KH-001 — Independent OpenList and Account Security Audit)

## الحالة (Status)

SUBMITTED

## النسخة المراجعة (Reviewed revision)

- **Commit SHA:** `a239aa3371ba0298b01244200ac54d28776bd190`
- **Reviewed at:** 2026-12-09 UTC
- **Branch:** `ai/khaled/kh-001-openlist-security-audit`
- **Scope:** OpenList transport and API calls, account/token storage, session/error handling, account isolation, cache/database/backup paths, logging, TLS/cleartext configuration, and related Android manifest permissions.
- **Source of truth:** authenticated GitHub `main`; no Project Source archive was used.

## الملخص التنفيذي (Executive summary)

The current implementation has several positive controls: remote URLs are restricted to HTTPS except loopback development endpoints, cross-origin API redirects are blocked, upload redirects are not replayed, account tokens are normally stored through an Android Keystore-backed AES-GCM vault, backup exports omit account credentials, and focused tests cover several of these controls.

The audit also found one confirmed account-isolation defect with a practical reproduction: the vault key is derived from `String.hashCode()` of the normalized account URL, so two distinct valid URLs with the same Java hash overwrite and read the same token. This can cause a token for one saved account to be used against another account's endpoint. A second confirmed issue is a legacy plaintext token column that remains in the SQLite schema and is not migrated or cleared; the current `AccountRepository` writes an empty value there, but an upgraded database can retain old plaintext values. Error bodies are also copied into exceptions and persisted through the application log after only pattern-based redaction. Finally, the manifest does not declare an explicit Android backup exclusion policy, so backup behavior for app data and encrypted vault records is not directly controlled by the repository.

No production code was changed by this audit.

## النتائج (Findings)

### [عالية] مفتاح خزنة الرموز يعتمد على Java `String.hashCode()` ويمكن أن يتصادم بين حسابات مختلفة ([High] Token vault key is based on Java `String.hashCode()` and can collide across distinct accounts)

- **Classification:** Confirmed defect
- **Evidence:** `app/src/main/java/com/samavod/vod/AccountRepository.kt:7-9`; `app/src/main/java/com/samavod/vod/ScanDatabase.kt:167`; `app/src/main/java/com/samavod/vod/SecureStore.kt:14-15`.
- **Impact:** Account tokens are not isolated by the full normalized URL. Two different valid account URLs with the same Java string hash receive the same vault key. Saving the second token replaces the first; later reads return the same token for both accounts. If the user connects to either endpoint, the wrong bearer value can be sent to that endpoint, potentially disclosing one account's credential to another server or causing authentication against the wrong account.
- **Reproduction/reasoning:** Java's `String.hashCode()` has known collisions such as the equal-hash suffixes `FB` and `Ea`. With a shared valid prefix, for example `https://example.com/FB` and `https://example.com/Ea`, the generated `openlist_<hash>` key is identical. `AccountRepository.save()` calls `vault.put(key, token)` and `AccountRepository.token()` later reads the account's derived `tokenKey`; neither operation retains the full URL as the key namespace.
- **Recommendation:** Derive the vault key from a collision-resistant digest such as SHA-256 of the normalized URL, or use a database-generated per-account random identifier. Add a migration/compatibility plan that does not silently lose existing tokens, and add a JVM test proving distinct colliding URLs remain isolated.

### [High] عمود SQLite القديم `sources.token` يمكن أن يحتفظ ببيانات اعتماد الحساب بنص عادي ([High] Legacy SQLite `sources.token` column can retain plaintext account credentials)

- **Classification:** Confirmed residual exposure / migration risk
- **Evidence:** `app/src/main/java/com/samavod/vod/ScanDatabase.kt:22` defines `sources.token TEXT`; `ScanDatabase.kt:123` upgrades versions through 21 without removing, encrypting, or clearing that column; `ScanDatabase.kt:165-166` still provides plaintext write/read methods; `AccountRepository.kt:7` currently writes an empty database token and stores the real token separately in `SecureStore`.
- **Impact:** A database created by an older build can retain a plaintext OpenList token after upgrade. The value is in the app database rather than the Keystore-backed vault, and the public database accessor can return it. Any local database extraction, backup mechanism added later, diagnostic tooling, or compromised device access can expose a live credential. The current backup exporter does not include the column, which limits one exposure path but does not remove the at-rest plaintext value.
- **Reproduction/reasoning:** Start with a database containing a non-empty `sources.token`, upgrade it to schema 21, and query `sources`. The upgrade path contains no `UPDATE sources SET token=''`, column removal, or encrypted migration. The column remains present and `sources()` selects it directly.
- **Recommendation:** Define and test a one-time migration that moves any recoverable legacy token into the Keystore vault using a stable account identifier, then clears the plaintext column. If legacy tokens cannot safely be migrated, clear them and require re-entry. Remove or restrict plaintext `saveSource`/`sources` APIs after migration, and add a migration test asserting no plaintext token remains.

### [Medium] تُحفظ نصوص أخطاء HTTP الخام في سجل التطبيق بعد تنقيح غير مكتمل ([Medium] Raw HTTP error bodies are persisted in the application log after incomplete redaction)

- **Classification:** Confirmed information-disclosure risk in the error/logging path
- **Evidence:** `app/src/main/java/com/samavod/vod/Connection.kt:83-86` reads the full error stream and includes up to 300 characters in an exception; `OpenListApi.kt:23` logs that exception through `AppLog.error`; `AppLog.kt:7-13` redacts only selected assignment/query patterns; `ScanDatabase.kt:161-164` persists operation details and exposes them through the in-app log screen.
- **Impact:** An OpenList proxy or server response can place sensitive data, internal URLs, identifiers, or an unrecognized credential field in the first 300 response characters. That content is copied into persistent local logs and can be exported/shared by the user. The redaction rules do not cover all credential names and are pattern-dependent; for example, JSON fields such as `access_token` or `refresh_token` are not covered by the assignment pattern that only names `token`.
- **Reproduction/reasoning:** Return a non-2xx response whose body contains a credential-like JSON field not matched by `AppLog.secrets`. `Connection.request()` throws `HTTP <code>: <body-prefix>`, `OpenListApi.call()` catches and logs it, and `AppLog.info()` stores the redacted-but-not-guaranteed-safe message in SQLite.
- **Recommendation:** Do not persist raw remote response bodies. Log only a bounded, structured status/category and a locally generated correlation ID. If diagnostic detail is required, parse and allowlist safe fields; expand tests for JSON credential names and arbitrary response bodies. Keep the user-facing message localized and generic.

### [متوسطة] سياسة نسخ Android الاحتياطي غير صريحة لبيانات التطبيق الخاصة وسجلات الخزنة المشفرة ([Medium] Android backup policy is not explicit for app-private data and encrypted vault records)

- **Classification:** Risk / configuration gap
- **Evidence:** `app/src/main/AndroidManifest.xml:8-14` declares no `android:allowBackup`, `android:dataExtractionRules`, or `android:fullBackupContent`; `SecureStore.kt:14-15` stores ciphertext in the `vault` SharedPreferences file; `AccountRepository.kt:7-9` stores the token only in that vault; `app/build.gradle.kts:16-24` targets SDK 36.
- **Impact:** The repository does not explicitly control whether Android cloud/device-transfer backup includes the database, `vault` preferences, logs, cache, or other app-private files. Keystore-backed ciphertext is not equivalent to a portable credential backup: the key may not be recoverable on another device, while metadata and encrypted blobs may still be copied. This creates an unclear privacy boundary and can cause stale encrypted account records to be retained in backup systems.
- **Recommendation:** Define Android backup/data-extraction rules appropriate to the product's threat model. Explicitly exclude `vault`, databases containing historical credentials, logs, and caches unless a reviewed encrypted migration scheme is intended. Add manifest/configuration verification and a restore/upgrade test; document that users must re-enter tokens after device restoration if that remains the policy.

### [منخفض] أخطاء 429 و5xx لا تُميَّز في مصنّف الفحص الحي للحساب ولا توجد معالجة `Retry-After`/التراجع التدريجي ([Low] 429 and 5xx errors are not distinguished in the account live-check classifier and have no `Retry-After`/backoff handling)

- **Classification:** Confirmed error-handling gap
- **Evidence:** `app/src/main/java/com/samavod/vod/AccountConnectionFailureClassifier.kt:9-17` maps only 401 and 403 explicitly and maps all other errors, including 429 and 5xx, to `NETWORK`; `MainActivity.kt:1241-1246` presents that result as a generic server-connection failure. `Connection.kt:70-87` returns status/body as an exception but does not parse `Retry-After`; only `RemoteLibraryScanner.kt:25-41` retries selected transport exceptions, not HTTP 429/5xx responses.
- **Impact:** Rate limiting is presented as a network failure and the live account check does not apply server-directed retry timing. Repeated user retries can worsen throttling, while server failures are not distinguished from connectivity failures. This is primarily availability and diagnosability rather than credential disclosure.
- **Recommendation:** Preserve the numeric status and optional `Retry-After` separately from the user message. Classify 429 as rate-limited and 5xx as server failure, apply bounded exponential backoff only where safe, and add tests for the live-check path—not only the generic `AppErrorMapper`.

## الضوابط الموثّقة والملاحظات الإيجابية (Verified controls and positive observations)

- `Connection.requireSecureUrl()` accepts HTTPS and loopback HTTP only: `Connection.kt:24-35`.
- API redirect handling disables automatic redirects, follows only same-origin redirects, and caps hops: `Connection.kt:43-91`.
- Download authorization is sent only when the download URL is same-origin: `Connection.kt:105-130`.
- Uploads reject redirects rather than replaying an input stream and authorization: `Connection.kt:134-165`.
- Manifest cleartext is disabled globally and network security configuration permits only `localhost` and `127.0.0.1`: `AndroidManifest.xml:8`, `res/xml/network_security_config.xml:2-7`.
- Current normal account save path stores the supplied token in `SecureStore` and passes an empty token to `ScanDatabase.saveSource()`: `AccountRepository.kt:5-9`.
- Backup export serializes account name, URL, and tier but not the token: `ScanDatabase.kt:301`; existing regression coverage checks that a token is absent from a full backup: `app/src/test/java/com/samavod/vod/BackupManagerRegressionTest.kt:35-66`.
- The manifest requests network, network-state, notification, foreground-service, data-sync, and boot permissions; no storage or broad external-data permission was found: `AndroidManifest.xml:1-14`.

## الملفات والأسطر المفحوصة (Files and lines inspected)

- `AGENTS.md`
- `docs/AI_AGENT_START_HERE_AR.md`
- `docs/AI_WORK_ASSIGNMENTS.md`
- `docs/SAMAVOD_NATIVE_ANDROID_PROMPTS_AR.md`
- `PROJECT_EXECUTION_STATUS.md`
- `docs/PROJECT_ROADMAP_AR.md`
- `docs/ISSUE_REGISTER_PROMPTS_0_TO_17_AR.md`
- `docs/SAMASSVOD_MASTER_FEATURE_CHECKLIST_AR.md`
- `app/src/main/AndroidManifest.xml:1-15`
- `app/src/main/res/xml/network_security_config.xml:1-8`
- `app/src/main/java/com/samavod/vod/AccountRepository.kt:1-12`
- `app/src/main/java/com/samavod/vod/SecureStore.kt:1-16`
- `app/src/main/java/com/samavod/vod/Connection.kt:1-166`
- `app/src/main/java/com/samavod/vod/OpenListApi.kt:1-24`
- `app/src/main/java/com/samavod/vod/OpenListRepository.kt:1-65`
- `app/src/main/java/com/samavod/vod/CacheManager.kt:1-15`
- `app/src/main/java/com/samavod/vod/AccountConnectionFailureClassifier.kt:1-19`
- `app/src/main/java/com/samavod/vod/AppErrorMapper.kt:1-81`
- `app/src/main/java/com/samavod/vod/AppLog.kt:1-16`
- `app/src/main/java/com/samavod/vod/ScanDatabase.kt:18-22, 123-180, 262-315`
- `app/src/main/java/com/samavod/vod/BackupManager.kt:10-61`
- `app/src/main/java/com/samavod/vod/MainActivity.kt:702-715, 1237-1252, 2551-2566`
- `app/src/main/java/com/samavod/vod/RemoteLibraryScanner.kt:25-41`
- Focused security-related tests under `app/src/test/java/com/samavod/vod/`

## الاختبارات (Tests)

- **Tested:** Static source inspection and focused call-path tracing were performed against the reviewed commit. Existing test source was inspected, including redaction, transport security, redirect, error mapping, account failure classification, and backup regression tests.
- **Blocked:** Attempted command: `./gradlew testDebugUnitTest --tests 'com.samavod.vod.AppLogRedactionTest' --tests 'com.samavod.vod.AccountConnectionFailureClassifierTest' --tests 'com.samavod.vod.AppErrorMapperTest' --tests 'com.samavod.vod.ConnectionTransportSecurityTest' --tests 'com.samavod.vod.ConnectionRedirectTest' --tests 'com.samavod.vod.BackupManagerRegressionTest'`. It did not start because the repository has no `gradlew` executable and no system `gradle` is installed in this environment.
- **Not Tested:** Android device behavior, instrumentation/UI tests, Android Auto Backup/device-transfer behavior, live OpenList server responses, TLS certificate validation against a real endpoint, rooted/debuggable-device extraction, and migration execution on a pre-existing database containing a legacy token.
- **Deferred:** No code fixes or new tests were added because KH-001 is audit-only and its authorized scope permits only this report.

## المخاطر والفجوات والأسئلة المفتوحة (Risks, gaps, and open questions)

1. The historical release(s) that first populated `sources.token` are not available in the reviewed `main` history segment; confirm whether production users can have non-empty legacy values before choosing a migration that preserves or clears them.
2. The exact OpenList deployment behavior for error bodies and redirect locations was not tested against a live server; the logging finding is based on the implemented generic HTTP path.
3. No proof was available in this environment for the platform-specific backup inclusion result on Android 12–16; the absence of explicit rules is confirmed, while the exact included-file set remains a platform/device question.
4. The repository has no Gradle wrapper executable, so the focused tests could not be executed locally. CI results were not treated as a substitute for this audit's blocked local run.

## التسليم (Handoff)

- **Related issue:** [Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77)
- **Assigned task:** KH-001 from Salem's Issue #77 comment
- **Draft PR:** To be opened after this report commit; it must remain Draft.
- **Decision owner:** Salem
- **Next allowed task:** KH-002 only after KH-001 is submitted in its independent Draft PR, unless Salem records a different instruction in Issue #77.
