package com.samavod.vod

import java.net.SocketTimeoutException
import java.net.UnknownHostException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * Item 15, gap 4 (transfer conflicts and critical dialogs): the network /
 * session-expired dialog classification when the real failure is wrapped
 * in a cause chain, which is how the transfer engines surface it. The
 * dialogs themselves stay NOT_RUN on a device.
 */
class AppErrorMapperCauseChainTest {

    private fun wrap(depth: Int, innermost: Throwable): Throwable {
        var current = innermost
        repeat(depth) { current = IllegalStateException("wrapper $it", current) }
        return current
    }

    @Test
    fun typedApiCodeInTheCauseChainWinsOverOuterText() {
        // A timeout-looking wrapper around a typed 401 is a session dialog,
        // not a retry-the-network dialog.
        val wrapped = SocketTimeoutException("Read timed out").apply {
            initCause(OpenListApiException(401, "Request failed"))
        }
        assertEquals(AppErrorKind.SESSION_EXPIRED, AppErrorMapper.classify(wrapped))

        val wrappedConflict = IllegalStateException(
            "transfer failed",
            OpenListApiException(409, "Request failed")
        )
        assertEquals(
            AppErrorKind.ALREADY_EXISTS,
            AppErrorMapper.classify(wrappedConflict, fileOperation = true)
        )
    }

    @Test
    fun nestedCauseTypeAndTextAreClassifiedWithinTheWalk() {
        assertEquals(
            AppErrorKind.INTERNET_UNAVAILABLE,
            AppErrorMapper.classify(wrap(3, UnknownHostException("host")))
        )
        assertEquals(
            AppErrorKind.SESSION_EXPIRED,
            AppErrorMapper.classify(wrap(2, IllegalStateException("token expired")))
        )
        assertEquals(
            AppErrorKind.REQUEST_TIMEOUT,
            AppErrorMapper.classify(wrap(1, SocketTimeoutException("slow")))
        )
    }

    @Test
    fun causesBeyondTheWalkDepthDoNotChangeTheDialog() {
        // The walk is bounded at 8 levels: a 401 buried deeper than that
        // must not flip an otherwise unknown failure into a session dialog.
        assertEquals(
            AppErrorKind.SESSION_EXPIRED,
            AppErrorMapper.classify(wrap(7, OpenListApiException(401, "Request failed")))
        )
        assertEquals(
            AppErrorKind.UNKNOWN,
            AppErrorMapper.classify(wrap(8, OpenListApiException(401, "Request failed")))
        )
    }

    @Test
    fun statusCodesNeedDigitBoundaries() {
        // Numbers that merely contain a status code are not that code.
        for (text in listOf("HTTP 1401", "HTTP 4010", "HTTP 4030", "HTTP 1503", "id 40404")) {
            assertEquals(text, AppErrorKind.UNKNOWN, AppErrorMapper.classify(IllegalStateException(text)))
        }
        assertEquals(
            AppErrorKind.SESSION_EXPIRED,
            AppErrorMapper.classify(IllegalStateException("failed (401)"))
        )
        assertEquals(
            AppErrorKind.SERVER_ERROR,
            AppErrorMapper.classify(IllegalStateException("failed [503]"))
        )
    }

    @Test
    fun precedenceKeepsTheMostActionableDialog() {
        // Disk-full beats the timeout and auth text around it: freeing
        // space is the action, not signing in again.
        assertEquals(
            AppErrorKind.INSUFFICIENT_STORAGE,
            AppErrorMapper.classify(
                IllegalStateException("timeout writing: no space left on device (403)")
            )
        )
        // A timeout beats session text in the same chain.
        assertEquals(
            AppErrorKind.REQUEST_TIMEOUT,
            AppErrorMapper.classify(
                IllegalStateException("session expired", SocketTimeoutException("slow"))
            )
        )
        // Already-exists is reported before not-found when both appear, so
        // the conflict dialog wins over a stale-listing message.
        assertEquals(
            AppErrorKind.ALREADY_EXISTS,
            AppErrorMapper.classify(
                IllegalStateException("destination already exists; source not found")
            )
        )
    }

    @Test
    fun typedAuthCodeStaysAuthEvenForFileOperations() {
        // fileOperation only reclassifies permission text; a typed 403 is
        // still an authentication dialog.
        assertEquals(
            AppErrorKind.AUTHENTICATION_FAILED,
            AppErrorMapper.classify(
                OpenListApiException(403, "Request failed"),
                fileOperation = true
            )
        )
        assertEquals(
            AppErrorKind.FILE_OPERATION_FAILED,
            AppErrorMapper.classify(
                IllegalStateException("permission denied"),
                fileOperation = true
            )
        )
    }

    @Test
    fun storedRawErrorNeverLeaksIntoTheDialogMessage() {
        val marker = "raw-marker-61"
        val message = AppErrorMapper.userMessageFor(
            "HTTP 401 from provider, detail=$marker",
            arabic = false
        )
        assertFalse(message.contains(marker))
        assertFalse(message.contains("401"))
        assertEquals(AppErrorMapper.userMessage(AppErrorKind.SESSION_EXPIRED, false), message)
    }
}
