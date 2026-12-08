package com.samavod.vod

import android.app.Activity
import android.app.AlertDialog

/**
 * Renders the recoverable UI for a remote path that cannot be opened.
 * The caller owns the account-scoped history mutations; this helper performs no I/O.
 */
internal object RecentPathUnavailableDialog {
    fun show(
        activity: Activity,
        path: String,
        onRemoveFavorite: () -> Unit,
        onRemoveRecent: () -> Unit
    ): AlertDialog {
        val arabic = LanguageManager.rtl(activity)
        return AlertDialog.Builder(activity)
            .setTitle(if (arabic) "تعذر الوصول إلى الملف" else "File unavailable")
            .setMessage(
                (if (arabic) "لم نتمكن من فتح هذا المسار: " else "Could not open this path: ") +
                    path + "\n" +
                    (if (arabic) {
                        "قد يكون الملف نُقل أو حُذف، أو قد تكون هناك مشكلة اتصال أو صلاحيات. لم نحذف السجل تلقائياً."
                    } else {
                        "The file may have been moved or deleted, or the server connection/permissions may be unavailable. The history entry was not removed automatically."
                    })
            )
            .setNegativeButton(Tr.text(activity, "done"), null)
            .setNeutralButton(if (arabic) "إزالة من المفضلة" else "Remove favorite") { _, _ ->
                onRemoveFavorite()
            }
            .setPositiveButton(if (arabic) "إزالة من السجل" else "Remove from history") { _, _ ->
                onRemoveRecent()
            }
            .show()
    }
}
