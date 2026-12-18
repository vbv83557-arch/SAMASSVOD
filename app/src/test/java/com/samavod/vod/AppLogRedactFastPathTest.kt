package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLogRedactFastPathTest {
    @Test fun plainMessagesSkipRegexAndReturnSameInstance() {
        val plain = "scan finished: 42 items in 3 folders"
        assertFalse(AppLog.hasRedactionTrigger(plain))
        assertSame(plain, AppLog.redact(plain))
        val error = "OpenList error 500"
        assertSame(error, AppLog.redact(error))
    }

    @Test fun keywordWithoutAssignmentIsUnchanged() {
        // Triggers present, so the original pipeline runs and matches nothing.
        assertTrue(AppLog.hasRedactionTrigger("token refreshed for account"))
        assertEquals("token refreshed for account", AppLog.redact("token refreshed for account"))
        assertEquals("sign in completed", AppLog.redact("sign in completed"))
    }

    @Test fun secretsAreStillRedacted() {
        assertFalse(AppLog.redact("Authorization: Bearer abc.def").contains("abc.def"))
        assertFalse(AppLog.redact("PASSWORD=hunter2").contains("hunter2"))
        assertFalse(AppLog.redact("TOKEN: xyz123").contains("xyz123"))
        assertFalse(AppLog.redact("Set-Cookie: sid=secretvalue; Path=/").contains("secretvalue"))
        assertFalse(AppLog.redact("https://user:pass123@host/d").contains("pass123"))
        assertFalse(AppLog.redact("https://host/d?api_key=key123&x=1").contains("key123"))
        assertFalse(AppLog.redact("https://host/d?signature=sig123").contains("sig123"))
        assertFalse(AppLog.redact("{\"access_token\": \"tok123\"}").contains("tok123"))
    }

    @Test fun triggerDetectionCoversEveryPatternFamily() {
        assertTrue(AppLog.hasRedactionTrigger("https://host/d"))
        assertTrue(AppLog.hasRedactionTrigger("Api-Key: v"))
        assertTrue(AppLog.hasRedactionTrigger("a SECRET thing"))
        assertFalse(AppLog.hasRedactionTrigger("GET /fs/list 200"))
        assertFalse(AppLog.hasRedactionTrigger(""))
    }

    // The fast path is only safe if every current redaction family trips
    // the trigger scan; one representative per family (keyword and
    // keyword-less alike) must never slip through to the early return.
    @Test fun everyCurrentRedactionFamilyTripsTheTrigger() {
        val examples = listOf(
            "-----BEGIN PRIVATE KEY----- abc -----END PRIVATE KEY-----",
            "ghp_" + "A".repeat(36), "github_pat_" + "A".repeat(22),
            "AKIA" + "1".repeat(16), "ABIA" + "1".repeat(16),
            "AIza" + "A".repeat(35), "xoxb-" + "1".repeat(12),
            "sign=abc123", "{\"raw_url\":\"https://h/x\"}",
            "Basic dXNlcjpwYXNz123=",
            "Authorization: Digest username=\"u\", response=\"r\"",
            "nonce=\"abc\"", "opaque=\"abc\"", "Bearer abcdefgh1234",
            "aa:bb:cc:dd:ee:ff", "aa-bb-cc-dd-ee-ff", "aabb.ccdd.eeff",
            "token=abc", "aws_secret_access_key=abc", "secret_key=abc",
            "PHPSESSID=abc", "connect.sid=abc", "_csrf=abc", "xsrf-token=abc",
            "Cookie: sid=abc", "https://user:pass@host/d",
            "https://my-nas.local:5244/d",
            "Unable to resolve host \"my-nas.local\"",
            "Failed to connect to my-nas.local/192.0.2.1:5244",
            "fe80::1", "2001:db8:0:0:0:0:0:1", "192.168.1.10",
            "https://h/d?refresh_token=abc", "https://h/d?awsaccesskeyid=abc",
            "otp=123456", "totp=123456", "one_time_code=123",
            "verification_code=123456", "auth_code=123", "mfa_code=123",
            "2fa_code=123456", "security_code=123",
            "https://h/cb?code=abc123",
            "eyJabcdefgh.abcdefgh.abcdefgh",
            "{\"username\":\"sama\"}", "login_name=abc",
            "{\"full_name\":\"x y\"}", "surname=abc",
            "mail me at user@example.com", "call +962790000000",
            "dob=1990-01-01", "birth_date=1990-01-01",
            "passport_number=X123", "national_id=123", "id_card=123",
            "imei=123", "imsi=123", "meid=123", "iccid=123",
            "android_id=abc", "device_id=abc", "advertising_id=abc",
            "serial_number=abc", "license_key=abc", "licence_key=abc",
            "activation_code=abc", "product_key=abc", "subscription_key=abc",
            "31.9539, 35.9106", "lat=31.9539", "latitude=31.9539",
            "lng=35.9106", "longitude=35.9106",
            "aws_access_key_id=abc", "credential=abc",
            "sk_live_" + "A".repeat(24), "rk_test_" + "A".repeat(24),
            "whsec_" + "A".repeat(24), "sk-proj-" + "A".repeat(24),
            "sk-ant-" + "A".repeat(24), "glpat-" + "A".repeat(22),
            "gldt-" + "A".repeat(22), "glsoat-" + "A".repeat(22),
            "npm_" + "A".repeat(36), "wallet_address=0x123",
            "eth_address=0x123", "0x" + "a".repeat(40), "bc1" + "q".repeat(20),
            "550e8400-e29b-41d4-a716-446655440000",
            "4111 1111 1111 1111", "DE89370400440532013000",
            "private_key=abc", "passphrase=abc", "api-key=abc",
            // Aliases/variants of the current main families, re-derived
            // from AppLog.kt on main: AWS id prefixes, GitHub token
            // prefixes, password aliases, session/CSRF names, OTP names,
            // named-geo and identity/wallet label variants, compound
            // signed assignments.
            "ASIA" + "1".repeat(16), "ACCA" + "1".repeat(16),
            "gho_" + "A".repeat(36), "ghu_" + "A".repeat(36),
            "ghs_" + "A".repeat(36), "ghr_" + "A".repeat(36),
            "passwd=abc", "passcode=abc", "session_id=abc",
            "JSESSIONID=abc", "asp.net_sessionid=abc", "csrf_token=abc",
            "authorization_code=abc", "one_time_password=abc",
            "lon=35.9106", "identity_number=123", "id_card_no=123",
            "btc_address=abc", "download_sign=abc123",
            "set-cookie: sid=abc", "xoxp-" + "1".repeat(12)
        )
        for (example in examples) {
            assertTrue(example, AppLog.hasRedactionTrigger(example))
        }
    }

    @Test fun keywordLessFamiliesAreStillRedacted() {
        assertFalse(AppLog.redact("user@example.com").contains("user@"))
        assertFalse(AppLog.redact("host 192.168.1.10 down").contains("192.168.1.10"))
        assertFalse(AppLog.redact("id 550e8400-e29b-41d4-a716-446655440000").contains("550e8400"))
        assertFalse(AppLog.redact("mac aa:bb:cc:dd:ee:ff").contains("aa:bb"))
        assertFalse(AppLog.redact("call +962790000000").contains("962790000000"))
        assertFalse(AppLog.redact("at 31.9539, 35.9106").contains("31.9539"))
        assertFalse(AppLog.redact("card 4111 1111 1111 1111").contains("4111"))
        assertFalse(AppLog.redact("iban DE89370400440532013000").contains("DE893704"))
        assertFalse(AppLog.redact("jwt eyJabcdefgh.abcdefgh.abcdefgh").contains("eyJabcdefgh"))
    }
}
