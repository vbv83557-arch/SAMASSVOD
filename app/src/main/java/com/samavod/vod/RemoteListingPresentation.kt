package com.samavod.vod

internal data class RemoteListingFailurePresentation(
    val state: ConnectionState,
    val message: String
)

internal object RemoteListingFailurePresentationMapper {
    fun resolve(error: Throwable, arabic: Boolean): RemoteListingFailurePresentation {
        val kind = AppErrorMapper.classify(error)
        val state = when (kind) {
            AppErrorKind.INTERNET_UNAVAILABLE,
            AppErrorKind.OPENLIST_UNAVAILABLE,
            AppErrorKind.REQUEST_TIMEOUT -> ConnectionState.OFFLINE
            else -> ConnectionState.ERROR
        }
        return RemoteListingFailurePresentation(state, AppErrorMapper.userMessage(kind, arabic))
    }
}

internal data class RemoteDirectoryPresentation(
    val loaded: Int,
    val total: Int,
    val hasMore: Boolean,
    val isLarge: Boolean
) {
    fun message(arabic: Boolean): String = if (arabic) {
        "مجلد كبير: تم تحميل $loaded من $total عنصرًا. استخدم «تحميل المزيد» للمتابعة تدريجيًا."
    } else {
        "Large directory: loaded $loaded of $total ${EnglishPlural.items(total)}. Use Load more to continue in pages."
    }

    companion object {
        fun from(loaded: Int, total: Int, pageSize: Int): RemoteDirectoryPresentation {
            val safeTotal = total.coerceAtLeast(0)
            val safeLoaded = loaded.coerceAtLeast(0).coerceAtMost(safeTotal)
            val threshold = (pageSize.coerceAtLeast(1) * 5).coerceAtLeast(500)
            return RemoteDirectoryPresentation(
                loaded = safeLoaded,
                total = safeTotal,
                hasMore = safeLoaded < safeTotal,
                isLarge = safeTotal >= threshold
            )
        }
    }
}
