package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Gap 29 (named extension after map 262's six): the precedence and
 * substring edges of [AccountConnectionFailureClassifier], which decides
 * how a failed account connection is presented (re-authenticate, ask for
 * permission, or treat as a network problem). The existing tests pin
 * only the three happy paths (apiCode 401, apiCode 403, a bare timeout).
 * These tests originally pinned two documented quirks (a "401" anywhere
 * in the message outranking a real apiCode 403, and the substring not
 * being word-bounded so 4010 bytes / port 1403 classified as
 * auth/permission); they now pin the corrected behaviour: the structured
 * apiCode 401/403 decides alone and outranks the message, and the
 * message fallback requires the code to stand alone, not be part of a
 * longer number.
 */
class AccountConnectionFailureClassifierDeepTest {

    @Test
    fun structuredApiCodeOutranksMessageText() {
        // The structured apiCode decides alone: 403 stays PERMISSION
        // even with a standalone "401" in the message, and vice versa.
        assertEquals(
            AccountConnectionFailure.PERMISSION,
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
    fun otherApiCodesFallThroughToTheStandaloneMessageCode() {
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
    fun numbersMerelyContainingTheCodeStayNetwork() {
        // The message fallback requires the code to stand alone: digits
        // that merely contain 401/403 in an unrelated transport message
        // are not an auth/permission failure.
        assertEquals(
            AccountConnectionFailure.NETWORK,
            AccountConnectionFailureClassifier.classify(
                RuntimeException("downloaded 4010 bytes then stalled")
            )
        )
        assertEquals(
            AccountConnectionFailure.NETWORK,
            AccountConnectionFailureClassifier.classify(
                RuntimeException("connect to port 1403 refused")
            )
        )
        assertEquals(
            AccountConnectionFailure.NETWORK,
            AccountConnectionFailureClassifier.classify(
                RuntimeException("file 24013.mkv is locked")
            )
        )
        // A standalone code in the message still classifies, punctuation
        // around it included.
        assertEquals(
            AccountConnectionFailure.AUTHENTICATION,
            AccountConnectionFailureClassifier.classify(
                RuntimeException("HTTP 401.")
            )
        )
        assertEquals(
            AccountConnectionFailure.PERMISSION,
            AccountConnectionFailureClassifier.classify(
                RuntimeException("(403) from proxy")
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
