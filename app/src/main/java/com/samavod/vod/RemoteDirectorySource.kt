package com.samavod.vod

/** Testable boundary for remote directory scans; production uses OpenListRepository. */
interface RemoteDirectorySource {
    fun list(
        path: String = "/",
        page: Int = 1,
        limit: Int = 100,
        refresh: Boolean = false,
        cancellation: RequestCancellation? = null
    ): ApiResult<DirectoryPage>
}
