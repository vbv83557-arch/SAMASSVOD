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
    @Test
    fun localStructuredSearchPagesRespectConfiguredSizesWithoutGapsOrDuplicates() {
        val entries = (0 until 250).map { index -> RemoteEntry("file-$index.mp4", "/$index.mp4", false, index.toLong(), "") }
        listOf(50, 100, 200).forEach { pageSize ->
            val first = RemotePagination.page(entries, 0, pageSize)
            val second = RemotePagination.page(entries, first.size, pageSize)
            assertEquals(pageSize, first.size)
            assertEquals(pageSize, second.size)
            assertEquals((0 until pageSize).map { "/$it.mp4" }, first.map { it.path })
            assertEquals((pageSize until pageSize * 2).map { "/$it.mp4" }, second.map { it.path })
            assertEquals(first.size + second.size, (first + second).distinctBy { it.path }.size)
        }
    }
}
