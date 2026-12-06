package com.samavod.vod

import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppErrorMapperTest {
    @Test fun mapsInternetAndOpenListConnectivityFailures() {
        assertEquals(AppErrorKind.INTERNET_UNAVAILABLE,AppErrorMapper.classify(UnknownHostException("host")))
        assertEquals(AppErrorKind.OPENLIST_UNAVAILABLE,AppErrorMapper.classify(ConnectException("Connection refused")))
    }

    @Test fun mapsSessionAndAuthenticationFailures() {
        assertEquals(AppErrorKind.SESSION_EXPIRED,AppErrorMapper.classify(IllegalStateException("HTTP 401")))
        assertEquals(AppErrorKind.SESSION_EXPIRED,AppErrorMapper.classify(IllegalStateException("session expired")))
        assertEquals(AppErrorKind.AUTHENTICATION_FAILED,AppErrorMapper.classify(IllegalStateException("HTTP 403 Forbidden")))
    }

    @Test fun mapsTimeoutAndServerFailures() {
        assertEquals(AppErrorKind.REQUEST_TIMEOUT,AppErrorMapper.classify(SocketTimeoutException("Read timed out")))
        assertEquals(AppErrorKind.SERVER_ERROR,AppErrorMapper.classify(IllegalStateException("HTTP 503")))
    }

    @Test fun mapsLocalStorageAndDiskSpaceFailures() {
        assertEquals(AppErrorKind.LOCAL_STORAGE_ERROR,AppErrorMapper.classify(IllegalStateException("SQLite database is locked")))
        assertEquals(AppErrorKind.INSUFFICIENT_STORAGE,AppErrorMapper.classify(IllegalStateException("ENOSPC: No space left on device")))
    }

    @Test fun mapsFileOperationAndUnknownFailures() {
        assertEquals(AppErrorKind.FILE_OPERATION_FAILED,AppErrorMapper.classify(IllegalStateException("Permission denied"),fileOperation=true))
        assertEquals(AppErrorKind.UNKNOWN,AppErrorMapper.classify(IllegalStateException("Unexpected")))
    }

    @Test fun mapsTypedOpenListCodesWithoutDependingOnServerMessageText() {
        assertEquals(AppErrorKind.SESSION_EXPIRED,AppErrorMapper.classify(OpenListApiException(401,"Request failed")))
        assertEquals(AppErrorKind.AUTHENTICATION_FAILED,AppErrorMapper.classify(OpenListApiException(403,"Request failed")))
        assertEquals(AppErrorKind.SERVER_ERROR,AppErrorMapper.classify(OpenListApiException(500,"Internal error")))
        assertEquals(AppErrorKind.SERVER_ERROR,AppErrorMapper.classify(OpenListApiException(429,"Rate limited")))
    }

    @Test fun messagesAreLocalizedAndDoNotExposeTechnicalExceptionText() {
        val arabic=AppErrorMapper.userMessage(AppErrorKind.SESSION_EXPIRED,true)
        val english=AppErrorMapper.userMessage(AppErrorKind.SESSION_EXPIRED,false)
        assertTrue(arabic.contains("انتهت"))
        assertTrue(english.contains("expired"))
        assertTrue(!english.contains("HTTP 401"))
    }
}
