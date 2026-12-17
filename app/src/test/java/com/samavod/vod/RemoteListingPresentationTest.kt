package com.samavod.vod

import java.net.UnknownHostException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteListingPresentationTest {
    @Test
    fun unauthorizedListingIsAnAuthenticationErrorAndExpiredSessionIsDistinctOnDashboard() {
        val expired = RemoteListingFailurePresentationMapper.resolve(
            OpenListApiException(401, "Request failed"),
            arabic = true
        )
        assertEquals(ConnectionState.ERROR, expired.state)
        assertTrue(expired.message.contains("انتهت"))
        assertEquals(
            DashboardConnectionStatus.SESSION_EXPIRED,
            DashboardConnectionPresentation.resolve(expired.state, expired.message)
        )

        val forbidden = RemoteListingFailurePresentationMapper.resolve(
            OpenListApiException(403, "Request failed"),
            arabic = false
        )
        assertEquals(ConnectionState.ERROR, forbidden.state)
        assertTrue(forbidden.message.contains("permission"))
    }

    @Test
    fun rateLimitAndServerErrorsRemainServerFailures() {
        listOf(429, 500, 503).forEach { status ->
            val result = RemoteListingFailurePresentationMapper.resolve(
                OpenListApiException(status, "Request failed"),
                arabic = false
            )
            assertEquals(ConnectionState.ERROR, result.state)
            assertTrue(result.message.contains("server"))
        }
    }

    @Test
    fun networkFailureRemainsOfflineRatherThanAuthenticationFailure() {
        val result = RemoteListingFailurePresentationMapper.resolve(UnknownHostException("host"), arabic = false)
        assertEquals(ConnectionState.OFFLINE, result.state)
        assertTrue(result.message.contains("internet"))
    }

    @Test
    fun largeDirectoryStateExplainsPaginationAndLoadedCount() {
        val large = RemoteDirectoryPresentation.from(100, 600, 100)
        assertTrue(large.isLarge)
        assertTrue(large.hasMore)
        assertEquals(100, large.loaded)
        assertEquals(600, large.total)
        assertTrue(large.message(false).contains("100 of 600"))
        assertTrue(large.message(true).contains("تم تحميل 100 من 600 عنصرًا"))

        val complete = RemoteDirectoryPresentation.from(200, 200, 100)
        assertFalse(complete.isLarge)
        assertFalse(complete.hasMore)
    }

    @Test
    fun directoryPresentationClampsInvalidCounts() {
        val state = RemoteDirectoryPresentation.from(900, 700, 100)
        assertEquals(700, state.loaded)
        assertEquals(700, state.total)
        assertFalse(state.hasMore)
    }
}
