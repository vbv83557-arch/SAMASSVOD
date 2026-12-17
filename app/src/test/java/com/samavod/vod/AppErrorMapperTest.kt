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

    @Test fun mapsPermissionDeniedWithoutFileOperationContext() {
        assertEquals(AppErrorKind.AUTHENTICATION_FAILED,AppErrorMapper.classify(IllegalStateException("Permission denied")))
        assertEquals(AppErrorKind.AUTHENTICATION_FAILED,AppErrorMapper.classify(IllegalStateException("Access denied for this path")))
        // A caller that already knows it is a file operation keeps its category.
        assertEquals(AppErrorKind.FILE_OPERATION_FAILED,AppErrorMapper.classify(IllegalStateException("Permission denied"),fileOperation=true))
    }

    @Test fun mapsNotFoundAndAlreadyExistsByCodeAndMessage() {
        assertEquals(AppErrorKind.NOT_FOUND,AppErrorMapper.classify(OpenListApiException(404,"Request failed")))
        assertEquals(AppErrorKind.ALREADY_EXISTS,AppErrorMapper.classify(OpenListApiException(409,"Request failed")))
        assertEquals(AppErrorKind.NOT_FOUND,AppErrorMapper.classify(IllegalStateException("object not found")))
        assertEquals(AppErrorKind.ALREADY_EXISTS,AppErrorMapper.classify(IllegalStateException("Destination already contains movie.mkv; nothing was overwritten")))
        assertEquals(AppErrorKind.ALREADY_EXISTS,AppErrorMapper.classify(IllegalStateException("The chosen destination name already exists")))
    }

    @Test fun mapsDroppedAndTlsConnectionsToOpenListUnavailable() {
        assertEquals(AppErrorKind.OPENLIST_UNAVAILABLE,AppErrorMapper.classify(IllegalStateException("Connection reset")))
        assertEquals(AppErrorKind.OPENLIST_UNAVAILABLE,AppErrorMapper.classify(javax.net.ssl.SSLHandshakeException("handshake failed")))
    }

    @Test fun notFoundAndAlreadyExistsMessagesNameTheNextStepInBothLanguages() {
        assertTrue(AppErrorMapper.userMessage(AppErrorKind.NOT_FOUND,true).contains("حدّث"))
        assertTrue(AppErrorMapper.userMessage(AppErrorKind.NOT_FOUND,false).contains("Refresh"))
        assertTrue(AppErrorMapper.userMessage(AppErrorKind.ALREADY_EXISTS,true).contains("اختر اسمًا آخر"))
        assertTrue(AppErrorMapper.userMessage(AppErrorKind.ALREADY_EXISTS,false).contains("Choose another name"))
    }

    @Test fun storedRawErrorMapsToSafeLocalizedMessageWithoutRawText() {
        val raw="Provider failed token=secret-value at https://user:pass@host/path?sign=abc"
        val arabic=AppErrorMapper.userMessageFor(raw,true,fileOperation=true)
        val english=AppErrorMapper.userMessageFor(raw,false,fileOperation=true)
        assertTrue(arabic.contains("تعذر إكمال عملية الملف"))
        assertTrue(english.contains("file operation failed"))
        assertTrue(!arabic.contains("secret-value") && !english.contains("secret-value"))
        assertTrue(!arabic.contains("Provider failed") && !english.contains("Provider failed"))
        assertTrue(AppErrorMapper.userMessageFor("ENOSPC: No space left on device",true).contains("مساحة التخزين غير كافية"))
        assertTrue(AppErrorMapper.userMessageFor("HTTP 401",false).contains("session has expired"))
    }

    @Test fun messagesAreLocalizedAndDoNotExposeTechnicalExceptionText() {
        val arabic=AppErrorMapper.userMessage(AppErrorKind.SESSION_EXPIRED,true)
        val english=AppErrorMapper.userMessage(AppErrorKind.SESSION_EXPIRED,false)
        assertTrue(arabic.contains("انتهت"))
        assertTrue(english.contains("expired"))
        assertTrue(!english.contains("HTTP 401"))
    }

    @Test fun everyArabicMessageNamesANextStep() {
        val actions=listOf("تحقق","أعد","حاول","حرّر","راجع","نسخ")
        for(kind in AppErrorKind.values()) {
            val message=AppErrorMapper.userMessage(kind,true)
            assertTrue("$kind: $message",actions.any{message.contains(it)})
        }
    }
}
