package com.samavod.vod

internal enum class DashboardConnectionStatus {
    CONNECTED,
    CONNECTING,
    OFFLINE,
    SESSION_EXPIRED,
    ERROR
}

internal object DashboardConnectionPresentation {
    fun resolve(state: ConnectionState, error: String?): DashboardConnectionStatus = when (state) {
        ConnectionState.CONNECTED -> DashboardConnectionStatus.CONNECTED
        ConnectionState.CONNECTING -> DashboardConnectionStatus.CONNECTING
        ConnectionState.OFFLINE -> DashboardConnectionStatus.OFFLINE
        ConnectionState.ERROR -> if (
            AppErrorMapper.classify(IllegalStateException(error.orEmpty())) == AppErrorKind.SESSION_EXPIRED
        ) DashboardConnectionStatus.SESSION_EXPIRED else DashboardConnectionStatus.ERROR
    }
}
