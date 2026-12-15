# مراجعة سالم الأساسية — تدقيق أمان KH-001 (Salem primary review — KH-001 security audit)

Date: 2026-12-09
Reviewed source commit: a239aa3371ba0298b01244200ac54d28776bd190
Report PR: #132
Report commit: 7e708d62ec40048e3374f0d33f0b145ea1c004bd
Merge commit: a91072028f9a6d779b0990797cff4a3912d5532b
Exact PR CI: #48318165864 SUCCESS
Decision: ACCEPTED — audit report only; production findings remain OPEN.

## التحقق المستقل (Independent verification)

1. SecureStore key collision — confirmed. AccountRepository.save derives the vault entry name from normalized URL String.hashCode(); ScanDatabase.accounts reconstructs tokenKey using the same hash. Distinct URLs with equal Java hashes share one SharedPreferences entry, so tokens overwrite and reads cross account boundaries.
2. Legacy plaintext sources.token — confirmed residual migration risk. The schema retains the TEXT column and sources()/saveSource() expose it. Current AccountRepository writes an empty value for new saves, but onUpgrade contains no clearing or migration of historical values.
3. HTTP error body logging — confirmed path. Connection.request embeds the response body in an exception; OpenListApi.call logs that exception; AppLog persists it after regex redaction that does not reliably match quoted JSON field names such as "access_token".
4. Android backup policy — confirmed configuration gap, not confirmed data extraction. Manifest omits explicit allowBackup/dataExtractionRules/fullBackupContent. Actual platform inclusion behavior was not tested.
5. 429/5xx — confirmed classification gap: account classifier maps non-401/403 responses to NETWORK; account-check path does not honor Retry-After.

## الحدود (Limits)

No Gradle tests were run by Khaled; his focused test command was blocked by missing wrapper/system Gradle. No live OpenList, device, TLS endpoint, Android backup execution, or legacy DB migration was tested. The PR changed only the audit report.
