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

/** Keeps partial content-read failures visible; traversal errors show a safe mapped message, never raw text. */
internal object LocalScanResultPresenter {
    fun present(result: LocalScanResult, arabic: Boolean): LocalScanUiMessage {
        val unreadable = result.unreadableCount.coerceAtLeast(0)
        return when {
            result.error != null -> LocalScanUiMessage(
                LocalScanUiState.ERROR,
                if (arabic) {
                    val partial = if (unreadable > 0) "؛ وتعذرت قراءة محتويات ${filesAr(unreadable)}" else ""
                    "فشل الفحص بعد ${filesAr(result.count)}$partial. ${AppErrorMapper.userMessageFor(result.error, arabic = true, fileOperation = true)}"
                } else {
                    val partial = if (unreadable > 0) "; content could not be read for $unreadable ${EnglishPlural.files(unreadable)}" else ""
                    "Scan failed after ${result.count} ${EnglishPlural.files(result.count)}$partial. ${AppErrorMapper.userMessageFor(result.error, arabic = false, fileOperation = true)}"
                }
            )
            result.cancelled -> LocalScanUiMessage(
                LocalScanUiState.CANCELLED,
                if (arabic) "تم إلغاء الفحص بعد ${filesAr(result.count)}"
                else "Scan cancelled after ${result.count} ${EnglishPlural.files(result.count)}"
            )
            result.isPartial -> LocalScanUiMessage(
                LocalScanUiState.PARTIAL,
                if (arabic) {
                    "اكتمل الفحص جزئيًا: ${filesAr(result.count)}؛ وتعذرت قراءة محتويات ${filesAr(unreadable)}. تحقق من صلاحية الوصول ثم أعد الفحص."
                } else {
                    "Scan partially complete: ${result.count} ${EnglishPlural.files(result.count)}; content could not be read for $unreadable ${EnglishPlural.files(unreadable)}. Check access permission and scan again."
                }
            )
            else -> LocalScanUiMessage(
                LocalScanUiState.SUCCESS,
                if (arabic) {
                    if (result.staleEntriesRemoved > 0) {
                        "اكتمل الفحص بنجاح: ${filesAr(result.count)}، و${staleRemovedAr(result.staleEntriesRemoved)}"
                    } else {
                        "اكتمل الفحص بنجاح: ${filesAr(result.count)}، ولا سجلات قديمة لحذفها"
                    }
                } else {
                    if (result.staleEntriesRemoved > 0) {
                        "Scan completed successfully: ${result.count} ${EnglishPlural.files(result.count)}; removed ${result.staleEntriesRemoved} ${EnglishPlural.staleEntries(result.staleEntriesRemoved)}"
                    } else {
                        "Scan completed successfully: ${result.count} ${EnglishPlural.files(result.count)}; no stale entries to remove"
                    }
                }
            )
        }
    }

    /** Arabic counted-noun forms: singular, dual, 3–10 plural, 11+ accusative singular. */
    private fun filesAr(count: Int): String = when {
        count == 1 -> "ملف واحد"
        count == 2 -> "ملفان"
        count in 3..10 -> "$count ملفات"
        count == 0 -> "0 ملف"
        else -> "$count ملفًا"
    }

    private fun staleRemovedAr(count: Int): String = when {
        count == 1 -> "حُذف سجل قديم واحد"
        count == 2 -> "حُذف سجلان قديمان"
        count in 3..10 -> "حُذفت $count سجلات قديمة"
        count == 0 -> "لم يُحذف أي سجل قديم"
        else -> "حُذف $count سجلًا قديمًا"
    }
}
