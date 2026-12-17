package com.samavod.vod

/** Bilingual notification wording; the app language decides, not the system locale. */
internal object NotificationTexts {
    fun operationsChannel(arabic: Boolean) = if (arabic) "عمليات الملفات" else "File operations"

    fun operationTitle(arabic: Boolean, status: String, type: String, completed: Int = 0, total: Int = 0): String = when (status) {
        // Completion keeps the operation type and counters in both languages.
        "Completed" -> {
            val counters = if (total > 0) " ($completed/$total)" else ""
            when {
                type.isBlank() -> if (arabic) "اكتملت العملية بنجاح$counters" else "Operation completed successfully$counters"
                arabic -> "اكتملت عملية $type بنجاح$counters"
                else -> "$type completed successfully$counters"
            }
        }
        "Failed" -> if (arabic) "فشلت العملية" else "Operation failed"
        "Cancelled" -> if (arabic) "أُلغيت العملية" else "Operation cancelled"
        "Paused" -> if (arabic) "العملية متوقفة مؤقتًا" else "Operation paused"
        else -> type
    }

    fun scanChannel(arabic: Boolean) = if (arabic) "فحص المكتبة" else "Library scan"

    fun scanChannelDescription(arabic: Boolean) =
        if (arabic) "يعرض تقدم فحص OpenList الجاري" else "Shows ongoing OpenList scan progress"

    fun scanTitle(arabic: Boolean) = if (arabic) "SAMAVOD • فحص OpenList" else "SAMAVOD • OpenList scan"

    fun scanPreparing(arabic: Boolean) = if (arabic) "جارٍ تجهيز الفحص…" else "Preparing scan…"

    fun scanProgress(arabic: Boolean, mode: String, count: Int, path: String): String {
        val modeLabel = when (mode) {
            "FULL" -> if (arabic) "فحص كامل" else "Full scan"
            "UPDATE" -> if (arabic) "فحص تحديثي" else "Update scan"
            "SMART" -> if (arabic) "فحص ذكي" else "Smart scan"
            "TEMP" -> if (arabic) "فحص مؤقت" else "Temporary scan"
            else -> mode
        }
        val items = if (arabic) itemsAr(count) else "$count ${EnglishPlural.items(count)}"
        return "$modeLabel • $items • $path"
    }

    /** Arabic counted-noun forms: singular, dual, 3–10 plural, 11+ accusative singular. */
    private fun itemsAr(count: Int): String = when {
        count == 1 -> "عنصر واحد"
        count == 2 -> "عنصران"
        count in 3..10 -> "$count عناصر"
        count == 0 -> "0 عنصر"
        else -> "$count عنصرًا"
    }

    fun cancel(arabic: Boolean) = if (arabic) "إلغاء" else "Cancel"
}
