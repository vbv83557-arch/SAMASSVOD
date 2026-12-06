package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.SocketTimeoutException

class AccountConnectionFailureClassifierTest {
    @Test
    fun classifiesUnauthorizedAsAuthenticationFailure() {
        assertEquals(
            AccountConnectionFailure.AUTHENTICATION,
            AccountConnectionFailureClassifier.classify(OpenListApiException(401, "Unauthorized"))
        )
    }

    @Test
    fun classifiesForbiddenAsPermissionFailure() {
        assertEquals(
            AccountConnectionFailure.PERMISSION,
            AccountConnectionFailureClassifier.classify(OpenListApiException(403, "Forbidden"))
        )
    }

    @Test
    fun classifiesTransportErrorsAsNetworkFailures() {
        assertEquals(
            AccountConnectionFailure.NETWORK,
            AccountConnectionFailureClassifier.classify(SocketTimeoutException("Timed out"))
        )
    }
}
