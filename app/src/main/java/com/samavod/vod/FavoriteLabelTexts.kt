package com.samavod.vod

/**
 * Prompt 14 wording for renaming a favorite, outside MainActivity. The
 * long-press on a favorite only offered removal; these strings back the
 * rename entry next to it. Renaming changes the shown name only — the
 * dialog says so, because users must not fear it renames the real file.
 */
internal object FavoriteLabelTexts {
    fun renameLabel(arabic: Boolean): String =
        if (arabic) "إعادة تسمية" else "Rename"

    fun dialogTitle(arabic: Boolean): String =
        if (arabic) "اسم المفضلة" else "Favorite name"

    fun dialogMessage(arabic: Boolean): String =
        if (arabic) "يغيّر الاسم المعروض في المفضلة فقط، ولا يغيّر اسم الملف أو المجلد الحقيقي."
        else "Changes the name shown in favorites only; the real file or folder name is untouched."

    fun hint(arabic: Boolean): String =
        if (arabic) "الاسم الجديد" else "New name"

    fun blankError(arabic: Boolean): String =
        if (arabic) "أدخل اسمًا غير فارغ." else "Enter a non-blank name."

    fun saved(arabic: Boolean): String =
        if (arabic) "تم تحديث اسم المفضلة" else "Favorite name updated"

    fun notFound(arabic: Boolean): String =
        if (arabic) "لم تعد هذه المفضلة موجودة." else "This favorite no longer exists."
}
