package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardConnectionPresentationTest {
    @Test fun presentsConnectedAndConnectingStates() {
        assertEquals(DashboardConnectionStatus.CONNECTED,
            DashboardConnectionPresentation.resolve(ConnectionState.CONNECTED, null))
        assertEquals(DashboardConnectionStatus.CONNECTING,
            DashboardConnectionPresentation.resolve(ConnectionState.CONNECTING, null))
    }

    @Test fun presentsOfflineAndGenericErrorStates() {
        assertEquals(DashboardConnectionStatus.OFFLINE,
            DashboardConnectionPresentation.resolve(ConnectionState.OFFLINE, null))
        assertEquals(DashboardConnectionStatus.ERROR,
            DashboardConnectionPresentation.resolve(ConnectionState.ERROR, "Server unreachable"))
    }

    @Test fun distinguishesExpiredSessionFromOtherConnectionErrors() {
        assertEquals(DashboardConnectionStatus.SESSION_EXPIRED,
            DashboardConnectionPresentation.resolve(ConnectionState.ERROR, "HTTP 401 Unauthorized"))
        assertEquals(DashboardConnectionStatus.ERROR,
            DashboardConnectionPresentation.resolve(ConnectionState.ERROR, "HTTP 500 Server error"))
    }
}
