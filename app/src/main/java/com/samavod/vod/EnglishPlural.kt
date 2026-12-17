package com.samavod.vod

/** English count labels: singular only for exactly one ("1 file", "0 files", "2 files"). */
internal object EnglishPlural {
    fun noun(count: Int, singular: String, plural: String): String =
        if (count == 1) singular else plural

    fun files(count: Int): String = noun(count, "file", "files")

    fun items(count: Int): String = noun(count, "item", "items")

    fun staleEntries(count: Int): String = noun(count, "stale entry", "stale entries")
}
