package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLogRedactionTest {
    @Test fun authorizationHeaderIsRedacted() {
        val out = AppLog.redact("Authorization: Bearer abc.def.ghi")
        assertFalse(out.contains("abc.def.ghi"))
        assertTrue(out.contains("[redacted]"))
    }

    @Test fun passwordAssignmentIsRedacted() {
        assertFalse(AppLog.redact("password=hunter2").contains("hunter2"))
    }

    @Test fun tokenInQueryStringIsRedactedButOtherParametersSurvive() {
        val out = AppLog.redact("https://host/d/file?sign=keepme&token=xyz123")
        assertFalse(out.contains("xyz123"))
        assertFalse(out.contains("keepme"))
    }

    @Test fun cookieHeaderIsRedacted() {
        assertFalse(AppLog.redact("Set-Cookie: sid=secretvalue; Path=/").contains("secretvalue"))
    }

    @Test fun userinfoAndJsonSecretsAreRedacted() {
        assertFalse(AppLog.redact("https://user:pass123@host/d").contains("pass123"))
        assertFalse(AppLog.redact("{\"token\": \"abc123\"}").contains("abc123"))
    }

    @Test fun ordinaryMessagesAreUnchanged() {
        assertEquals("GET /api/fs/list", AppLog.redact("GET /api/fs/list"))
        assertEquals("OpenList error 500", AppLog.redact("OpenList error 500"))
    }

    @Test fun aiProviderKeysAreRedacted() {
        // Built with repeat() so no key-shaped literal sits in source.
        val openAi = "sk-proj-" + "A".repeat(40)
        val anthropic = "sk-ant-api03-" + "b1-_".repeat(10)
        val out = AppLog.redact("openai $openAi / anthropic $anthropic failed")
        assertFalse(out.contains(openAi))
        assertFalse(out.contains(anthropic))
        assertTrue(out.contains("openai [redacted] / anthropic [redacted] failed"))
    }

    @Test fun aiProviderKeyLookalikesSurvive() {
        // Short and prefixed lookalikes keep diagnostics readable.
        val keep = "keep sk-proj-short and xsk-proj-" + "A".repeat(40)
        assertEquals(keep, AppLog.redact(keep))
    }
    @Test fun basicAuthorizationCredentialIsRedactedNotJustTheScheme() {
        val out = AppLog.redact("Authorization: Basic dXNlcjpwYXNz1234")
        assertFalse(out.contains("dXNlcjpwYXNz1234"))
        assertTrue(out.contains("[redacted]"))
    }

    @Test fun bareBasicCredentialIsRedacted() {
        val out = AppLog.redact("request failed with Basic dXNlcjpwYXNz1234 retrying")
        assertFalse(out.contains("dXNlcjpwYXNz1234"))
        assertTrue(out.contains("Basic [redacted]"))
        assertEquals("Basic authentication failed", AppLog.redact("Basic authentication failed"))
    }

    @Test fun digestHeaderAndParametersAreRedacted() {
        val header = AppLog.redact(
            "Authorization: Digest username=\"sama\", realm=\"openlist\", " +
                "nonce=\"abc123nonce\", response=\"deadbeefcafe\"")
        assertFalse(header.contains("sama"))
        assertFalse(header.contains("abc123nonce"))
        assertFalse(header.contains("deadbeefcafe"))
        val bare = AppLog.redact("digest response=\"deadbeefcafe\" nonce=\"abc123nonce\"")
        assertFalse(bare.contains("deadbeefcafe"))
        assertFalse(bare.contains("abc123nonce"))
    }


    @Test fun awsCredentialsAreRedacted() {
        val named = AppLog.redact("aws_access_key_id=AKIAEXAMPLE123456789 region=eu-west-1")
        assertFalse(named.contains("AKIAEXAMPLE123456789"))
        assertTrue(named.contains("aws_access_key_id=[redacted]"))
        assertTrue(named.contains("region=eu-west-1"))
        val json = AppLog.redact("{\"aws_secret_access_key\": \"fakeSecretValue123\"}")
        assertFalse(json.contains("fakeSecretValue123"))
        val bare = AppLog.redact("creds AKIAEXAMPLE123456789 expired, ASIAEXAMPLE123456789 too")
        assertFalse(bare.contains("AKIAEXAMPLE123456789"))
        assertFalse(bare.contains("ASIAEXAMPLE123456789"))
    }

    @Test fun awsLookalikesSurvive() {
        val keep = "keep AKIA123 short, AKIAEXAMPLE123456789X longer, my_aws_access_key_id_note=keep"
        assertEquals(keep, AppLog.redact(keep))
    }

    @Test fun labelledBirthDatesAreRedacted() {
        assertEquals(
            "{\"date_of_birth\":[redacted],\"name\":\"ep.mkv\"}",
            AppLog.redact("{\"date_of_birth\":\"1990-01-02\",\"name\":\"ep.mkv\"}")
        )
        assertEquals("dob=[redacted] path=/tv", AppLog.redact("dob=1990-01-02 path=/tv"))
        assertEquals("birth-date: [redacted]", AppLog.redact("birth-date: 02/01/1990"))
        assertEquals(
            "birthday=[redacted] birth_date=[redacted]",
            AppLog.redact("birthday='Jan 2' birth_date=1990-01-02")
        )
    }

    @Test fun birthDateLookalikeLabelsAndOrdinaryDatesSurvive() {
        assertEquals(
            "dob_count=2 mydob=keepme birth_date_count=3 file_dob=ep.mkv released=2024-01-02",
            AppLog.redact("dob_count=2 mydob=keepme birth_date_count=3 file_dob=ep.mkv released=2024-01-02")
        )
    }

    @Test fun paymentCardNumbersAreRedactedButOrdinaryNumbersSurvive() {
        // Luhn-valid test numbers, grouped and ungrouped.
        assertFalse(AppLog.redact("card 4242 4242 4242 4242 declined").contains("4242"))
        assertFalse(AppLog.redact("card 378282246310005 declined").contains("378282246310005"))
        // Same shape but Luhn-invalid: an ordinary long id/size stays readable.
        assertEquals("file id 4242 4242 4242 4241", AppLog.redact("file id 4242 4242 4242 4241"))
        assertEquals("size 123456789012", AppLog.redact("size 123456789012"))
    }
    @Test fun compoundCredentialKeysOutsideQueryAreRedacted() {
        val json = AppLog.redact("{\"aws_secret_access_key\": \"fakeawssecretvalue\", \"name\":\"movie.mkv\"}")
        assertFalse(json.contains("fakeawssecretvalue"))
        assertTrue(json.contains("movie.mkv"))
        val form = AppLog.redact("secret_key=abc123&path=/movies")
        assertFalse(form.contains("abc123"))
        assertTrue(form.contains("path=/movies"))
        assertFalse(AppLog.redact("password_hash: hunter2hash").contains("hunter2hash"))
        assertFalse(AppLog.redact("{\"token_value\":\"xyz789\"}").contains("xyz789"))
    }

    @Test fun innocentCompoundKeysAreUnchanged() {
        assertEquals("secretary_name=alice", AppLog.redact("secretary_name=alice"))
        assertEquals("design=blue signal=strong", AppLog.redact("design=blue signal=strong"))
        assertEquals("mysecret_key=keepme", AppLog.redact("mysecret_key=keepme"))
    }


    @Test fun credentialAliasesAreRedactedButInnocentLookalikesSurvive() {
        // Driver/config echoes use passwd/passphrase/passcode, not password.
        val json = AppLog.redact("{\"passwd\":\"hunter2\",\"name\":\"movie.mkv\"}")
        assertFalse(json.contains("hunter2"))
        assertTrue(json.contains("movie.mkv"))
        assertFalse(AppLog.redact("passphrase=\"correct horse battery\"").contains("correct horse"))
        val form = AppLog.redact("passcode=123456; path=/movies")
        assertFalse(form.contains("123456"))
        assertTrue(form.contains("/movies"))
        // Innocent lookalikes without a credential assignment stay readable.
        assertEquals("passage=hello", AppLog.redact("passage=hello"))
        assertEquals("compasscode_hint=blue", AppLog.redact("compasscode_hint=blue"))
    }

    @Test fun labelledDeviceIdentifiersAreRedacted() {
        assertEquals("imei=[redacted] path=/tv", AppLog.redact("imei=356938035643809 path=/tv"))
        assertEquals(
            "{\"android_id\":[redacted],\"name\":\"ep.mkv\"}",
            AppLog.redact("{\"android_id\":\"a1b2c3d4e5f6a7b8\",\"name\":\"ep.mkv\"}")
        )
        assertEquals("device-id: [redacted]", AppLog.redact("device-id: 9f2c-44aa"))
        assertEquals(
            "serial_number=[redacted] ok",
            AppLog.redact("serial_number=\"R5CX123ABC\" ok")
        )
        assertEquals(
            "advertising_id=[redacted]",
            AppLog.redact("advertising_id=38400000-8cf0-11bd-b23e-10b96e40000d")
        )
    }

    @Test fun deviceLookalikeLabelsSurvive() {
        assertEquals(
            "device_name=Galaxy serial=episode-3 device_id_count=2 myimei=keepme",
            AppLog.redact("device_name=Galaxy serial=episode-3 device_id_count=2 myimei=keepme")
        )
    }

    @Test fun emailLocalPartIsRedactedButDomainSurvives() {
        val out = AppLog.redact("login failed for ahmad.sama+vod@example.co.uk, retrying")
        assertFalse(out.contains("ahmad.sama"))
        assertTrue(out.contains("[redacted]@example.co.uk"))
        assertTrue(out.contains("retrying"))
    }

    @Test fun mediaNamesWithAtSignAreUnchanged() {
        assertEquals("GET /d/movie@2024.mkv", AppLog.redact("GET /d/movie@2024.mkv"))
        assertEquals("GET /d/ep@1080p.mkv", AppLog.redact("GET /d/ep@1080p.mkv"))
        assertEquals("user@host path", AppLog.redact("user@host path"))
    }
    @Test fun fragmentAndCompoundKeySecretsAreRedacted() {
        val fragment = AppLog.redact("redirect https://host/cb#access_token=fragvalue1&expires_in=3600")
        assertFalse(fragment.contains("fragvalue1"))
        assertTrue(fragment.contains("expires_in=3600"))
        assertFalse(AppLog.redact("https://host/d?refresh_token=refreshvalue2&page=2").contains("refreshvalue2"))
        assertFalse(AppLog.redact("https://host/d;session-secret=matrixvalue3").contains("matrixvalue3"))
    }

    @Test fun ordinaryFragmentAndLookalikeKeysSurvive() {
        assertEquals(
            "https://[redacted]/watch#t=30&design=blue&signal=strong",
            AppLog.redact("https://host/watch#t=30&design=blue&signal=strong")
        )
    }


    @Test fun preciseGeoCoordinatesAreRedacted() {
        assertEquals("geo:[redacted]", AppLog.redact("geo:31.9539,35.9106"))
        assertEquals("at [redacted] done", AppLog.redact("at 31.95390, 35.91060 done"))
        assertEquals("[redacted]", AppLog.redact("-33.8688,151.2093"))
        assertEquals("[redacted]", AppLog.redact("90.0000,180.0000"))
        assertEquals("[redacted]", AppLog.redact("31.9539;35.9106"))
    }

    @Test fun coarseOrOutOfRangeNumberPairsSurvive() {
        // City-level precision (2 decimals) is not a home location.
        assertEquals("31.95,35.91", AppLog.redact("31.95,35.91"))
        // Outside latitude/longitude ranges: not coordinates.
        assertEquals("91.0000,35.9106", AppLog.redact("91.0000,35.9106"))
        assertEquals("31.9539,181.0000", AppLog.redact("31.9539,181.0000"))
        assertEquals("1920.1080,1080.7200", AppLog.redact("1920.1080,1080.7200"))
        assertEquals("version 3.1415, build 2.7182", AppLog.redact("version 3.1415, build 2.7182"))
    }

    @Test fun gitlabAndNpmTokensAreRedacted() {
        // Built with repeat() so no token-shaped literal sits in source.
        val gitlab = "glpat-" + "A".repeat(20)
        val deploy = "gldt-" + "b1-_".repeat(6)
        val npm = "npm_" + "d".repeat(36)
        val out = AppLog.redact("gitlab $gitlab / deploy $deploy / npm $npm failed")
        assertFalse(out.contains(gitlab))
        assertFalse(out.contains(deploy))
        assertFalse(out.contains(npm))
        assertTrue(out.contains("gitlab [redacted] / deploy [redacted] / npm [redacted] failed"))
    }

    @Test fun gitlabAndNpmLookalikesSurvive() {
        // Short and prefixed lookalikes keep diagnostics readable.
        val keep = "keep glpat-short and xglpat-" + "A".repeat(20) + " and npm_" + "d".repeat(35)
        assertEquals(keep, AppLog.redact(keep))
    }
    @Test fun validIbanIsRedactedGroupedOrContiguousButInvalidChecksumSurvives() {
        // Well-known published test IBAN, not a real account.
        assertFalse(AppLog.redact("pay DE89 3704 0044 0532 0130 00 now").contains("3704"))
        assertFalse(AppLog.redact("pay DE89370400440532013000 now").contains("37040044"))
        assertTrue(AppLog.redact("ref DE89 3704 0044 0532 0130 01").contains("3704"))
        assertEquals("file DE2024 episode 1080p", AppLog.redact("file DE2024 episode 1080p"))
    }


    @Test fun labelledIdentityDocumentNumbersAreRedacted() {
        assertEquals(
            "{\"passport_number\":[redacted],\"name\":\"ep.mkv\"}",
            AppLog.redact("{\"passport_number\":\"X1234567\",\"name\":\"ep.mkv\"}")
        )
        assertEquals("national_id=[redacted] path=/tv", AppLog.redact("national_id=9876543210 path=/tv"))
        assertEquals("identity-number: [redacted]", AppLog.redact("identity-number: AB12345"))
        assertEquals(
            "id_card_no=[redacted] passport=[redacted]",
            AppLog.redact("id_card_no='ZZ-99' passport=X1234567")
        )
    }

    @Test fun identityDocumentLookalikeLabelsAndOrdinaryIdsSurvive() {
        assertEquals(
            "passport_count=2 my_passport=keepme passport_expiry=2030-01-01 file_id=keep123",
            AppLog.redact("passport_count=2 my_passport=keepme passport_expiry=2030-01-01 file_id=keep123")
        )
    }
    @Test fun ipAddressesAreRedactedButTimesAndVersionsSurvive() {
        // Invented sample addresses only.
        assertEquals(
            "connect http://[redacted]:5244/d failed",
            AppLog.redact("connect http://192.168.1.20:5244/d failed")
        )
        assertEquals("host [redacted].", AppLog.redact("host 10.0.0.5."))
        assertEquals("v6 [redacted] end", AppLog.redact("v6 2001:db8::1 end"))
        assertEquals(
            "v6 [redacted] end",
            AppLog.redact("v6 2001:0db8:85a3:0000:0000:8a2e:0370:7334 end")
        )
        assertEquals("loopback [redacted] refused", AppLog.redact("loopback ::1 refused"))
        assertEquals("link [redacted] down", AppLog.redact("link fe80::1%eth0 down"))
        assertEquals("mapped [redacted] x", AppLog.redact("mapped ::ffff:192.0.2.1 x"))
        assertEquals("failed [redacted]: timeout", AppLog.redact("failed 2001:db8::1: timeout"))
        // Not addresses: invalid octet, three-part version, date, time, ratio.
        assertEquals("invalid 999.1.1.1 stays", AppLog.redact("invalid 999.1.1.1 stays"))
        assertEquals(
            "version 1.2.3 on 2026-12-16 at 12:34:56 ratio 16:9",
            AppLog.redact("version 1.2.3 on 2026-12-16 at 12:34:56 ratio 16:9")
        )
    }

    @Test fun bareJwtInErrorTextIsRedacted() {
        val jwt = "eyJhbGciOiJIUzI1NiJ9.eyJ1c2VybmFtZSI6ImFkbWluIn0.c2lnbmF0dXJlLXZhbHVl"
        val out = AppLog.redact("OpenList rejected session $jwt retrying")
        assertFalse(out.contains(jwt))
        assertFalse(out.contains("eyJ1c2VybmFtZSI6ImFkbWluIn0"))
        assertTrue(out.contains("[redacted]"))
        assertTrue(out.contains("retrying"))
    }

    @Test fun bareJwtRedactionIsIdempotentAndLeavesDottedNamesAlone() {
        val jwt = "eyJhbGciOiJIUzI1NiJ9.eyJleHAiOjE5MDAwMDAwMDB9.c2lnbmF0dXJlLXZhbHVl"
        val once = AppLog.redact("token expired: $jwt")
        assertEquals(once, AppLog.redact(once))
        assertEquals("file.name.mkv version 1.2.3", AppLog.redact("file.name.mkv version 1.2.3"))
        assertEquals("eyJ short.dotted.value", AppLog.redact("eyJ short.dotted.value"))
    }


    @Test fun labelledLicenseAndActivationKeysAreRedacted() {
        assertEquals(
            "{\"license_key\":[redacted],\"name\":\"ep.mkv\"}",
            AppLog.redact("{\"license_key\":\"ABCD-1234\",\"name\":\"ep.mkv\"}")
        )
        assertEquals("activation_code=[redacted] path=/tv", AppLog.redact("activation_code=XY99-88 path=/tv"))
        assertEquals("product-key: [redacted]", AppLog.redact("product-key: PK-7777"))
        assertEquals(
            "subscription_key=[redacted] licence_code=[redacted]",
            AppLog.redact("subscription_key='SK-1' licence_code=LC-2")
        )
    }

    @Test fun licenseLookalikeLabelsAndBareKeySurvive() {
        assertEquals(
            "license=MIT license_count=2 my_license_key=keepme activation=on product=keep123 key=keep456",
            AppLog.redact("license=MIT license_count=2 my_license_key=keepme activation=on product=keep123 key=keep456")
        )
    }
    @Test fun macAddressIsRedactedButTimesAndDatesSurvive() {
        assertFalse(AppLog.redact("nic 3C:7A:9F:12:34:56 down").contains("3C:7A"))
        assertFalse(AppLog.redact("nic 3c-7a-9f-12-34-56 down").contains("3c-7a"))
        assertFalse(AppLog.redact("nic 3c7a.9f12.3456 down").contains("3c7a"))
        assertEquals("at 12:34:56 on 2026-12-16", AppLog.redact("at 12:34:56 on 2026-12-16"))
        assertEquals("ratio 16:9 file ep12", AppLog.redact("ratio 16:9 file ep12"))
    }


    @Test fun namedPreciseCoordinatesAreRedacted() {
        assertEquals("lat=[redacted] lng=[redacted]", AppLog.redact("lat=31.9539 lng=35.9106"))
        assertEquals(
            "latitude: [redacted], longitude: [redacted]",
            AppLog.redact("latitude: -33.8688, longitude: 151.2093")
        )
        assertEquals(
            "\"lat\": [redacted], \"lng\": [redacted]",
            AppLog.redact("\"lat\": 31.9539, \"lng\": 35.9106")
        )
        assertEquals("lat=[redacted] lng=[redacted]", AppLog.redact("lat=90.0000 lng=180.0000"))
        assertEquals("lon=[redacted]", AppLog.redact("lon=-0.1276"))
    }

    @Test fun coarseOutOfRangeAndLookalikeLabelsSurvive() {
        // City-level precision is not a home location.
        assertEquals("lat=31.95 lng=35.91", AppLog.redact("lat=31.95 lng=35.91"))
        // Outside latitude/longitude ranges: not coordinates.
        assertEquals("lat=91.0000 lng=181.0000", AppLog.redact("lat=91.0000 lng=181.0000"))
        // Labels that merely contain lat/lon are not coordinates.
        assertEquals(
            "latency=1234.5678 relative=31.9539 platform=35.9106",
            AppLog.redact("latency=1234.5678 relative=31.9539 platform=35.9106")
        )
    }
    @Test fun oneTimeAndVerificationCodesAreRedacted() {
        val json = AppLog.redact("{\"otp\":\"123456\",\"name\":\"movie.mkv\"}")
        assertFalse(json.contains("123456"))
        assertTrue(json.contains("movie.mkv"))
        assertFalse(AppLog.redact("verification_code=654321&path=/movies").contains("654321"))
        assertTrue(AppLog.redact("verification_code=654321&path=/movies").contains("/movies"))
        assertFalse(AppLog.redact("totp: 111222").contains("111222"))
        assertFalse(AppLog.redact("one_time_code=999888").contains("999888"))
        val callback = AppLog.redact("https://host/callback?code=authcode123&state=xyz")
        assertFalse(callback.contains("authcode123"))
        assertTrue(callback.contains("state=xyz"))
    }

    @Test fun ordinaryCodeFieldsSurviveRedaction() {
        assertEquals(
            "status_code=200 error_code=500 country_code=JO",
            AppLog.redact("status_code=200 error_code=500 country_code=JO")
        )
    }

    @Test fun pemPrivateKeyBlockIsRedactedButSurroundingTextSurvives() {
        val pem = "-----BEGIN RSA PRIVATE KEY-----\nFAKEBODY123456\n-----END RSA PRIVATE KEY-----"
        val out = AppLog.redact("key load failed: $pem retrying")
        assertFalse(out.contains("FAKEBODY123456"))
        assertTrue(out.contains("key load failed:"))
        assertTrue(out.contains("retrying"))
    }

    @Test fun truncatedPemAndPrivateKeyAssignmentAreRedacted() {
        // Log truncation can lose the END line; fail closed to end of text.
        assertFalse(AppLog.redact("-----BEGIN PRIVATE KEY-----\nFAKEBODY123456").contains("FAKEBODY123456"))
        assertFalse(AppLog.redact("{\"private_key\": \"FAKEBODY123456\"}").contains("FAKEBODY123456"))
        // A public certificate is not a secret and stays readable.
        assertTrue(AppLog.redact("-----BEGIN CERTIFICATE-----").contains("CERTIFICATE"))
    }


    @Test fun labelledPersonNamesAreRedacted() {
        assertEquals("full_name=[redacted] path=/tv", AppLog.redact("full_name='Sama Admin' path=/tv"))
        assertEquals(
            "{\"first_name\":[redacted],\"name\":\"ep.mkv\"}",
            AppLog.redact("{\"first_name\":\"Sama\",\"name\":\"ep.mkv\"}")
        )
        assertEquals("last-name: [redacted]", AppLog.redact("last-name: Admin"))
        assertEquals(
            "given_name=[redacted] family_name=[redacted] surname=[redacted] real_name=[redacted]",
            AppLog.redact("given_name=Sama family_name=Admin surname=Admin real_name=Sama")
        )
    }

    @Test fun personNameLookalikeLabelsSurvive() {
        assertEquals(
            "file_name=ep.mkv full_name_count=2 myfull_name=keepme name=ep.mkv",
            AppLog.redact("file_name=ep.mkv full_name_count=2 myfull_name=keepme name=ep.mkv")
        )
    }
    @Test fun internationalPhoneNumbersAreRedacted() {
        assertEquals("login failed for [redacted-phone] retry", AppLog.redact("login failed for +962 79 123 4567 retry"))
        assertEquals("phone [redacted-phone] ok", AppLog.redact("phone +1 (415) 555-0132 ok"))
        assertFalse(AppLog.redact("contiguous +962791234567 end").contains("962791234567"))
    }

    @Test fun ordinaryNumbersAreNotPhones() {
        assertEquals("movie 2024 1080p", AppLog.redact("movie 2024 1080p"))
        assertEquals("size +1234567 bytes", AppLog.redact("size +1234567 bytes"))
        assertEquals("version +3.2.1 ep +12", AppLog.redact("version +3.2.1 ep +12"))
    }


    @Test fun bareProviderTokensAreRedacted() {
        // Built with repeat() so no token-shaped literal sits in the source.
        val samples = listOf(
            "ghp_" + "A".repeat(36),
            "github_pat_" + "B".repeat(30),
            "AKIA" + "C".repeat(16),
            "AIza" + "D".repeat(35),
            "xoxb-" + "1".repeat(12)
        )
        for (sample in samples) {
            val out = AppLog.redact("request failed with $sample attached")
            assertFalse(out.contains(sample))
            assertTrue(out.contains("[redacted]"))
        }
    }

    @Test fun shortLookalikesAreUnchanged() {
        assertEquals("ghp_short note", AppLog.redact("ghp_short note"))
        assertEquals("AKIA is a prefix", AppLog.redact("AKIA is a prefix"))
    }
    @Test fun sessionCookiePairsOutsideCookieHeaderAreRedacted() {
        val form = AppLog.redact("retry sessionid=abc123secret; path=/movies")
        assertFalse(form.contains("abc123secret"))
        assertTrue(form.contains("path=/movies"))
        val json = AppLog.redact("{\"PHPSESSID\": \"phpsecretvalue\", \"name\": \"movie.mkv\"}")
        assertFalse(json.contains("phpsecretvalue"))
        assertTrue(json.contains("movie.mkv"))
        assertFalse(AppLog.redact("JSESSIONID=java-secret&path=/x").contains("java-secret"))
        assertFalse(AppLog.redact("connect.sid=s%3Aexpress-secret; Path=/").contains("express-secret"))
        assertFalse(AppLog.redact("ASP.NET_SessionId=asp-secret").contains("asp-secret"))
        assertFalse(AppLog.redact("csrftoken=django-secret next").contains("django-secret"))
        assertFalse(AppLog.redact("_csrf=form-secret&name=movie").contains("form-secret"))
    }

    @Test fun sessionLookalikeKeysAreUnchanged() {
        val text = "session_duration=30 csrf_enabled=true session_count=3"
        assertEquals(text, AppLog.redact(text))
    }


    @Test fun signedFieldsOutsideQueryStringAreRedacted() {
        val json = AppLog.redact("{\"name\":\"movie.mkv\",\"sign\":\"abc123:1700000000\"}")
        assertFalse(json.contains("abc123"))
        assertTrue(json.contains("movie.mkv"))
        val form = AppLog.redact("sign=abc123&path=/movies")
        assertFalse(form.contains("abc123"))
        assertTrue(form.contains("path=/movies"))
        assertFalse(AppLog.redact("signature: abc123").contains("abc123"))
        val raw = AppLog.redact("{\"raw_url\":\"https://host/d/movie.mkv?sign=abc123\"}")
        assertFalse(raw.contains("abc123"))
        assertFalse(raw.contains("host/d"))
    }

    @Test fun lookalikeKeysStayUntouched() {
        assertEquals("design=dark signal=strong assigned=team", AppLog.redact("design=dark signal=strong assigned=team"))
    }

    @Test fun stripeSecretKeysAreRedacted() {
        // Built with repeat() so no key-shaped literal sits in source.
        val secret = "sk_live_" + "A".repeat(24)
        val restricted = "rk_test_" + "b1".repeat(16)
        val webhook = "whsec_" + "C".repeat(32)
        val out = AppLog.redact("stripe $secret / $restricted / $webhook failed")
        assertFalse(out.contains(secret))
        assertFalse(out.contains(restricted))
        assertFalse(out.contains(webhook))
        assertTrue(out.contains("stripe [redacted] / [redacted] / [redacted] failed"))
    }

    @Test fun stripeLookalikesSurvive() {
        // Publishable keys are not secrets; short and prefixed
        // lookalikes keep ordinary diagnostics readable.
        val publishable = "pk_live_" + "A".repeat(24)
        val keep = "keep $publishable and sk_live_short and xsk_live_" + "A".repeat(24)
        assertEquals(keep, AppLog.redact(keep))
    }
    @Test fun urlHostIsRedactedButPortAndPathSurvive() {
        assertEquals(
            "GET https://[redacted]:5244/api/fs/list",
            AppLog.redact("GET https://my-nas.local:5244/api/fs/list")
        )
        assertEquals(
            "https://[redacted]@[redacted]/d/file.mkv",
            AppLog.redact("https://user:pass123@myserver.example-ddns.net/d/file.mkv")
        )
        assertEquals(
            "http://[redacted]:5244/d",
            AppLog.redact("http://[2001:db8::1]:5244/d")
        )
        // An @ inside the path is a filename, not userinfo or a new host.
        assertEquals(
            "https://[redacted]:8080/d/user@file.mkv",
            AppLog.redact("https://host:8080/d/user@file.mkv")
        )
    }

    @Test fun hostNamedInConnectionErrorsIsRedacted() {
        assertEquals(
            "Unable to resolve host \"[redacted]\": No address associated with hostname",
            AppLog.redact("Unable to resolve host \"my-nas.local\": No address associated with hostname")
        )
        assertEquals(
            "Failed to connect to [redacted]/[redacted]:5244",
            AppLog.redact("Failed to connect to my-nas.local/192.0.2.1:5244")
        )
        // A bare filename that merely looks like a domain stays readable.
        assertEquals(
            "OpenList error 500 for episode.mkv",
            AppLog.redact("OpenList error 500 for episode.mkv")
        )
    }

    @Test fun nonHttpUserinfoCredentialsAreRedacted() {
        // Storage-driver/DSN errors echo connection URLs for schemes other
        // than http(s); the password must not survive into the log/export.
        assertEquals(
            "ftp://[redacted]@ftp.example.com:21/dir",
            AppLog.redact("ftp://user:fakePass1@ftp.example.com:21/dir")
        )
        assertFalse(AppLog.redact("smb://user:fakePass2@nas/share").contains("fakePass2"))
        assertFalse(
            AppLog.redact("webdav+https://user:fakePass3@dav.example.com/remote.php")
                .contains("fakePass3")
        )
        assertFalse(
            AppLog.redact("postgres://svc:fakePass4@db.internal:5432/openlist")
                .contains("fakePass4")
        )
    }

    @Test fun urlsWithoutUserinfoAreUnchanged() {
        // Bundle interaction: the url-host slice redacts the host even
        // without userinfo; the @ in the path stays a filename.
        assertEquals(
            "https://[redacted]:8080/d/user@file.mkv",
            AppLog.redact("https://host:8080/d/user@file.mkv")
        )
        assertEquals(
            "file:///storage/emulated/0/movie@home.mkv",
            AppLog.redact("file:///storage/emulated/0/movie@home.mkv")
        )
        assertEquals("mailto:[redacted]@example.com", AppLog.redact("mailto:user@example.com"))
    }


    @Test fun labelledAccountNamesAreRedacted() {
        assertEquals("username=[redacted] path=/tv", AppLog.redact("username=sama_admin path=/tv"))
        assertEquals(
            "{\"username\":[redacted],\"name\":\"ep.mkv\"}",
            AppLog.redact("{\"username\":\"sama_admin\",\"name\":\"ep.mkv\"}")
        )
        assertEquals("login-name: [redacted]", AppLog.redact("login-name: sama_admin"))
        assertEquals("user_name=[redacted] ok", AppLog.redact("user_name='sama admin' ok"))
    }

    @Test fun accountNameLookalikeLabelsSurvive() {
        assertEquals(
            "user_agent=Mozilla/5.0 username_count=2 myusername=keepme user_name_hint=blue",
            AppLog.redact("user_agent=Mozilla/5.0 username_count=2 myusername=keepme user_name_hint=blue")
        )
    }
    @Test fun uuidIdentifiersAreRedactedWhereverTheyAppear() {
        val id = "550e8400-e29b-41d4-a716-446655440000"
        assertEquals("account [redacted] failed", AppLog.redact("account $id failed"))
        assertEquals("{[redacted]}", AppLog.redact("{$id}"))
        assertEquals("urn:uuid:[redacted]", AppLog.redact("urn:uuid:$id"))
        assertEquals(
            ".samavod-backup-[redacted]",
            AppLog.redact(".samavod-backup-${id.uppercase()}")
        )
        assertEquals("file_[redacted]_x.mkv", AppLog.redact("file_${id}_x.mkv"))
        assertFalse(AppLog.redact("id=$id.").contains(id))
    }

    @Test fun nonUuidHexAndDatesSurvive() {
        // Short hex, a longer hex/dash token, a date, and a version are not
        // UUIDs and stay readable for diagnosis.
        assertEquals("short 550e8400-e29b-41d4", AppLog.redact("short 550e8400-e29b-41d4"))
        assertEquals(
            "token 550e8400-e29b-41d4-a716-4466554400000",
            AppLog.redact("token 550e8400-e29b-41d4-a716-4466554400000")
        )
        assertEquals("date 2026-12-16 version 3.3.1", AppLog.redact("date 2026-12-16 version 3.3.1"))
    }


    @Test fun labelledAndBareWalletAddressesAreRedacted() {
        assertEquals(
            "{\"wallet_address\":[redacted],\"name\":\"ep.mkv\"}",
            AppLog.redact("{\"wallet_address\":\"1BoatSLRHtKNngkdXEeobR76b53LETtpyT\",\"name\":\"ep.mkv\"}")
        )
        assertEquals(
            "eth_address=[redacted] path=/tv",
            AppLog.redact("eth_address=0xa1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1 path=/tv")
        )
        assertEquals(
            "paid to [redacted] ok",
            AppLog.redact("paid to 0xa1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1 ok")
        )
        assertEquals(
            "addr [redacted] done",
            AppLog.redact("addr bc1q" + "q".repeat(38) + " done")
        )
    }

    @Test fun walletLookalikesAndTransactionHashSurvive() {
        val txHash = "0x" + "b2".repeat(32)
        assertEquals(
            "wallet=keep1 my_wallet_address=keep2 address=keep3 bc1qshort 0x1234 tx $txHash",
            AppLog.redact("wallet=keep1 my_wallet_address=keep2 address=keep3 bc1qshort 0x1234 tx $txHash")
        )
    }
}
