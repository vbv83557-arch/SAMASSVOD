package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteListingPresentationEdgeTest {
    @Test
    fun emptyDirectoryHasNoPendingPagesAndIsNotMarkedLarge() {
        val empty = RemoteDirectoryPresentation.from(loaded = 0, total = 0, pageSize = 100)

        assertEquals(0, empty.loaded)
        assertEquals(0, empty.total)
        assertFalse(empty.hasMore)
        assertFalse(empty.isLarge)
    }

    @Test
    fun largeDirectoryThresholdMatchesEverySupportedPageSize() {
        val thresholds = listOf(50 to 500, 100 to 500, 200 to 1_000)

        thresholds.forEach { (pageSize, threshold) ->
            assertFalse(
                "pageSize=$pageSize should remain below the large-directory threshold",
                RemoteDirectoryPresentation.from(0, threshold - 1, pageSize).isLarge
            )
            assertTrue(
                "pageSize=$pageSize should become large at the threshold",
                RemoteDirectoryPresentation.from(0, threshold, pageSize).isLarge
            )
        }
    }

    @Test
    fun largeDirectoryMessageKeepsLoadedAndTotalCountsInBothLanguages() {
        val presentation = RemoteDirectoryPresentation.from(50, 600, 50)

        assertTrue(presentation.isLarge)
        assertTrue(presentation.message(arabic = true).contains("50 من 600"))
        assertTrue(presentation.message(arabic = false).contains("50 of 600"))
    }

    @Test
    fun unauthorizedAndForbiddenResponsesRemainDistinctAndLocalized() {
        val expired = RemoteListingFailurePresentationMapper.resolve(
            OpenListApiException(401, "Request failed"),
            arabic = true
        )
        val forbidden = RemoteListingFailurePresentationMapper.resolve(
            OpenListApiException(403, "Request failed"),
            arabic = true
        )

        assertEquals(ConnectionState.ERROR, expired.state)
        assertEquals(ConnectionState.ERROR, forbidden.state)
        assertTrue(expired.message.contains("انتهت جلسة الدخول"))
        assertTrue(forbidden.message.contains("لا تملك صلاحية"))
        assertFalse(expired.message == forbidden.message)
    }
}
