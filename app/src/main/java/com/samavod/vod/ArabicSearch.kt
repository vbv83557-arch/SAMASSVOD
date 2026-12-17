package com.samavod.vod

/**
 * Shared Arabic-tolerant token matching for the favorites and recent
 * screens (Prompt 14), outside MainActivity.
 *
 * Both screens used to filter with a raw case-insensitive `contains`, so
 * an Arabic query typed the way people actually type it — «مدرسه» for
 * «مدرسة», «الاحد» for «الأحد», with diacritics or tatweel, or
 * Arabic-Indic digits — found nothing, and searching by the account name
 * shown on the row (rather than its URL) never matched at all. The VOD
 * library search already solved the Arabic folding; this reuses
 * [VodMediaLibraryPolicy.normalize] instead of growing a second,
 * divergent normaliser.
 *
 * Every whitespace-separated token must match (AND semantics), and a
 * token may match any field, so «مسلسل حسابي» narrows by title and
 * account together. A blank query matches everything.
 */
internal object ArabicSearch {

    /** Query tokens after Arabic folding; empty for a blank query. */
    fun tokens(query: String): List<String> =
        VodMediaLibraryPolicy.normalize(query).split(' ').filter { it.isNotBlank() }

    /** Whether every token appears in some field; blank queries match. */
    fun matches(query: String, vararg fields: String?): Boolean {
        val tokens = tokens(query)
        return tokens.isEmpty() || matches(tokens, fields)
    }

    /** [matches] with pre-split [tokens], for filtering a whole list. */
    fun matches(tokens: List<String>, fields: Array<out String?>): Boolean {
        if (tokens.isEmpty()) return true
        val haystack = VodMediaLibraryPolicy.normalize(
            fields.filterNotNull().joinToString(" ")
        )
        return tokens.all { token -> haystack.contains(token) }
    }
}
