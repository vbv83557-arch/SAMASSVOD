package com.samavod.vod

import java.text.Normalizer
import java.util.Locale

/**
 * Destination-name matching for cross-account transfer (Prompt 13, item 113).
 *
 * The same visible name can arrive in two Unicode spellings: composed
 * (NFC, "caf\u00E9.mkv") or decomposed (NFD, "cafe\u0301.mkv"). String
 * equality — even case-insensitive — treats them as different names, so the
 * destination check missed an existing item whose name differed only in
 * normalization. The upload then landed on a server or filesystem that
 * normalizes names (or a later client that does) and silently overwrote
 * that item without any conflict decision, and a move deleted the source
 * against a destination nobody confirmed replacing.
 *
 * Matching therefore compares NFC-normalized names case-insensitively.
 * This only widens *detection*: a normalized match goes through the normal
 * conflict path (skip / rename / confirmed replace), it never overwrites
 * by itself. Names that differ in actual characters still do not match.
 */
internal object TransferNameNormalizationPolicy {
    fun normalized(name: String): String =
        Normalizer.normalize(name, Normalizer.Form.NFC)

    fun matches(candidate: String, targetName: String): Boolean =
        normalized(candidate).lowercase(Locale.ROOT) ==
            normalized(targetName).lowercase(Locale.ROOT)
}
