package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Gap 29 (named extension after map 262's six): the precedence and
 * substring edges of [AccountConnectionFailureClassifier], which decides
 * how a failed account connection is presented (re-authenticate, ask for
 * permission, or treat as a network problem). The existing tests pin
 * only the three happy paths (apiCode 401, apiCode 403, a bare timeout).
 * These tests pin the current behaviour exactly as it is, including two
 * documented quirks that are NOT fixed in this slice:
 *  - the message substring check runs in the same branch as the apiCode
 *    check, so a "401" anywhere in the message outranks a real apiCode
 *    403, and any other apiCode with "403" in its message reads as a
 *    permission failure;
 *  - the substring is not word-bounded, so ordinary numbers that merely
 *    contain 401/403 (a byte count, a port) classify as auth/permission.
 */
class AccountConnectionFailureClassifierDeepTest {

    @Test
    fun message401OutranksRealApiCode403() {
        // Documented quirk: the first branch matches on the message alone,
        // so the structured 403 never gets consulted.
        assertEquals(
            AccountConnectionFailure.AUTHENTICATION,
            AccountConnectionFailureClassifier.classify(
                OpenListApiException(403, "upstream said 401")
            )
        )
        assertEquals(
            AccountConnectionFailure.AUTHENTICATION,
            AccountConnectionFailureClassifier.classify(
                OpenListApiException(401, "403 forbidden")
            )
        )
    }

    @Test
    fun otherApiCodesFallThroughToTheMessageSubstring() {
        assertEquals(
            AccountConnectionFailure.PERMISSION,
            AccountConnectionFailureClassifier.classify(
                OpenListApiException(500, "proxy returned 403")
            )
        )
        assertEquals(
            AccountConnectionFailure.AUTHENTICATION,
            AccountConnectionFailureClassifier.classify(
                OpenListApiException(500, "proxy returned 401")
            )
        )
        assertEquals(
            AccountConnectionFailure.NETWORK,
            AccountConnectionFailureClassifier.classify(
                OpenListApiException(404, "not found")
            )
        )
        assertEquals(
            AccountConnectionFailure.NETWORK,
            AccountConnectionFailureClassifier.classify(
                OpenListApiException(0, "")
            )
        )
        assertEquals(
            AccountConnectionFailure.NETWORK,
            AccountConnectionFailureClassifier.classify(
                OpenListApiException(-401, "negative code")
            )
        )
    }

    @Test
    fun bothCodesInMessageResolveToAuthenticationRegardlessOfOrder() {
        assertEquals(
            AccountConnectionFailure.AUTHENTICATION,
            AccountConnectionFailureClassifier.classify(
                RuntimeException("403 then 401")
            )
        )
        assertEquals(
            AccountConnectionFailure.AUTHENTICATION,
            AccountConnectionFailureClassifier.classify(
                RuntimeException("401 then 403")
            )
        )
    }

    @Test
    fun substringIsNotWordBounded() {
        // Documented quirk: digits that merely contain the code classify
        // as that failure, even in an unrelated transport message.
        assertEquals(
            AccountConnectionFailure.AUTHENTICATION,
            AccountConnectionFailureClassifier.classify(
                RuntimeException("downloaded 4010 bytes then stalled")
            )
        )
        assertEquals(
            AccountConnectionFailure.PERMISSION,
            AccountConnectionFailureClassifier.classify(
                RuntimeException("connect to port 1403 refused")
            )
        )
        assertEquals(
            AccountConnectionFailure.AUTHENTICATION,
            AccountConnectionFailureClassifier.classify(
                RuntimeException("file 24013.mkv is locked")
            )
        )
    }

    @Test
    fun plainTextAndNonAsciiDigitsStayNetwork() {
        assertEquals(
            AccountConnectionFailure.NETWORK,
            AccountConnectionFailureClassifier.classify(
                RuntimeException("Unauthorized")
            )
        )
        assertEquals(
            AccountConnectionFailure.NETWORK,
            AccountConnectionFailureClassifier.classify(
                RuntimeException("Forbidden")
            )
        )
        // Only the ASCII digit shapes match.
        assertEquals(
            AccountConnectionFailure.NETWORK,
            AccountConnectionFailureClassifier.classify(
                RuntimeException("HTTP ٤٠١")
            )
        )
        assertEquals(
            AccountConnectionFailure.NETWORK,
            AccountConnectionFailureClassifier.classify(
                RuntimeException("HTTP 404")
            )
        )
    }

    @Test
    fun nullMessageAndWrappedCauseAreNotInspected() {
        assertEquals(
            AccountConnectionFailure.NETWORK,
            AccountConnectionFailureClassifier.classify(RuntimeException())
        )
        // Only the outer error's own type/message count; a wrapped 401
        // cause does not turn the wrapper into an auth failure.
        assertEquals(
            AccountConnectionFailure.NETWORK,
            AccountConnectionFailureClassifier.classify(
                RuntimeException(
                    "connection check failed",
                    OpenListApiException(401, "Unauthorized")
                )
            )
        )
    }
}
