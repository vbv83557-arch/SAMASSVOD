package com.samavod.vod

internal enum class LocalScanUiState {
    SUCCESS,
    PARTIAL,
    ERROR,
    CANCELLED
}

internal data class LocalScanUiMessage(
    val state: LocalScanUiState,
    val message: String
)

/** Keeps partial content-read failures visible without masking traversal errors or cancellation. */
internal object LocalScanResultPresenter {
    fun present(result: LocalScanResult, arabic: Boolean): LocalScanUiMessage {
        val unreadable = result.unreadableCount.coerceAtLeast(0)
        return when {
            result.error != null -> LocalScanUiMessage(
                LocalScanUiState.ERROR,
                if (arabic) {
                    val partial = if (unreadable > 0) "؛ وتعذرت قراءة محتويات $unreadable ملف" else ""
                    "فشل الفحص بعد ${result.count} ملف$partial: ${result.error}"
                } else {
                    val partial = if (unreadable > 0) "; content could not be read for $unreadable files" else ""
                    "Scan failed after ${result.count} files$partial: ${result.error}"
                }
            )
            result.cancelled -> LocalScanUiMessage(
                LocalScanUiState.CANCELLED,
                if (arabic) "تم إلغاء الفحص بعد ${result.count} ملف"
                else "Scan cancelled after ${result.count} files"
            )
            result.isPartial -> LocalScanUiMessage(
                LocalScanUiState.PARTIAL,
                if (arabic) {
                    "اكتمل الفحص جزئياً: ${result.count} ملف؛ وتعذرت قراءة محتويات $unreadable ملف"
                } else {
                    "Scan partially complete: ${result.count} files; content could not be read for $unreadable files"
                }
            )
            else -> LocalScanUiMessage(
                LocalScanUiState.SUCCESS,
                if (arabic) {
                    "اكتمل الفحص: ${result.count} ملف، وحُذفت ${result.staleEntriesRemoved} سجلات قديمة"
                } else {
                    "Scan complete: ${result.count} files; removed ${result.staleEntriesRemoved} stale entries"
                }
            )
        }
    }
}
